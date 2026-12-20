package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiQuizService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiQuizService {

    private val questionSchema = Schema.obj(
        properties = mapOf(
            "id" to Schema.integer(description = "Question number starting from 1"),
            "question" to Schema.string(description = "Clear Turkish question text"),
            "options" to Schema.array(
                items = Schema.string(),
                description = "Exactly 4 concise answer options in Turkish"
            ),
            "correctIndex" to Schema.integer(description = "Zero-based index of the correct option (0 to 3)"),
            "explanation" to Schema.string(description = "Brief educational explanation in Turkish"),
            "difficulty" to Schema.enumeration(
                values = listOf("kolay", "orta", "zor"),
                description = "Difficulty of this question"
            ),
            "topic" to Schema.string(description = "Short Turkish sub-topic name (2-4 words) for review tracking"),
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Engaging quiz title in Turkish"),
            "category" to Schema.string(description = "Short topic category in Turkish"),
            "difficulty" to Schema.enumeration(
                values = listOf("kolay", "orta", "zor"),
                description = "Overall quiz difficulty"
            ),
            "timePerQuestion" to Schema.integer(description = "Seconds per question between 5 and 120"),
            "questions" to Schema.array(
                items = questionSchema,
                description = "List of generated multiple-choice questions"
            ),
        )
    )

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemInstruction = content {
        text(
            "Sen uzman bir Türkçe eğitim tasarımcısı ve yarışma sorusu yazarısın. " +
                "Verilen konuya göre bilimsel olarak doğru, net, eğlenceli ve sınıf içi yarışmaya uygun " +
                "çoktan seçmeli testler üretirsin. Her soruda tam 4 şık olsun, şıklar birbirine yakın " +
                "kalitede olsun, correctIndex 0-3 aralığında doğru şıkkı göstersin ve explanation alanı " +
                "kısa öğretici bir bilgi versin ve topic alanı 2-4 kelimelik alt konuyu belirtsin."
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstruction,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateQuizJson(
        topic: String,
        questionCount: Int,
        difficulty: String,
        timePerQuestion: Int,
        onStreamChunk: (String) -> Unit,
    ): String {
        val safeCount = questionCount.coerceIn(1, 30)
        val safeDiff = if (difficulty in listOf("kolay", "orta", "zor")) difficulty else "orta"
        val safeTime = timePerQuestion.coerceIn(5, 120)
        val prompt = """
            Konu: $topic
            Soru Sayısı: $safeCount
            Zorluk: $safeDiff
            Soru Başına Süre: $safeTime saniye
            
            Bu konuda tam $safeCount adet özgün, Türkçe çoktan seçmeli soru üret.
            Doğru cevabı şıklar arasında dengeli dağıt (hep aynı index olmasın).
        """.trimIndent()

        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateQuizFromImageJson(
        bitmap: Bitmap,
        topicHint: String,
        questionCount: Int,
        difficulty: String,
        timePerQuestion: Int,
        onStreamChunk: (String) -> Unit,
    ): String {
        val safeCount = questionCount.coerceIn(1, 30)
        val safeDiff = if (difficulty in listOf("kolay", "orta", "zor")) difficulty else "orta"
        val safeTime = timePerQuestion.coerceIn(5, 120)
        val hintLine = if (topicHint.isNotBlank()) "Ek odak / başlık notu: $topicHint" else "Konuyu doğrudan görseldeki içerikten çıkar."
        val prompt = """
            Bu ders notu / kitap sayfası / tahta fotoğrafını dikkatle incele ve içeriğe birebir dayanan
            tam $safeCount adet özgün, Türkçe çoktan seçmeli soru üret.
            $hintLine
            Zorluk: $safeDiff
            Soru Başına Süre: $safeTime saniye
            Doğru cevabı şıklar arasında dengeli dağıt (hep aynı index olmasın).
            Her sorunun 'topic' alanında ilgili alt konuyu 2-4 kelimeyle belirt.
        """.trimIndent()
        val inputContent = content {
            image(bitmap)
            text(prompt)
        }

        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    private val topicReviewSectionSchema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.string(description = "Exact Turkish topic title from the prompt"),
            "summary" to Schema.string(description = "Clear 2-3 sentence Turkish mini lesson explaining the concept simply"),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 concise Turkish bullet points summarizing must-know facts"
            ),
            "commonMistake" to Schema.string(description = "1-2 sentences in Turkish explaining the common mistake students make"),
            "memoryTip" to Schema.string(description = "Short memorable Turkish tip, mnemonic, or analogy"),
        )
    )

    private val multiTopicReviewSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Engaging combined Turkish title for this review page"),
            "sections" to Schema.array(
                items = topicReviewSectionSchema,
                description = "One mini-lesson section per requested topic, ordered by most mistakes first"
            ),
            "questions" to Schema.array(
                items = questionSchema,
                description = "Brand new Turkish multiple-choice follow-up questions with each topic having its requested count"
            ),
        )
    )

    private fun createReviewConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = multiTopicReviewSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val reviewSystemInstruction = content {
        text(
            "Sen sabırlı, anlaşılır ve motive edici bir Türkçe öğretmensin. " +
                "Verilen her yanlış konu için tek bir sayfada okunabilecek kısa, net ve akılda kalıcı bir ders bölümü " +
                "hazırlarsın (summary, keyPoints, commonMistake, memoryTip). Ardından her konudan tam istenen sayı kadar " +
                "yepyeni, birbirinden farklı çoktan seçmeli pekiştirme sorusu üretirsin. Çok hata yapılan konulara daha " +
                "fazla soru verilir; her soruda tam 4 şık olsun, şıklar kaliteli ve correctIndex (0-3) dengeli dağıtılmış olsun."
        )
    }

    private val reviewPrimaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createReviewConfig(ThinkingLevel.LOW),
            systemInstruction = reviewSystemInstruction,
        )
    }

    private val reviewFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createReviewConfig(ThinkingLevel.MINIMAL),
            systemInstruction = reviewSystemInstruction,
        )
    }

    suspend fun generateCombinedTopicReview(
        requests: List<WeakTopicRequest>,
        category: String,
    ): TopicReviewLesson {
        require(requests.isNotEmpty()) { "En az bir konu gerekli." }
        val totalQuestions = requests.sumOf { it.targetQuestionCount }
        val topicBlock = requests.mapIndexed { idx, req ->
            val missedLines = req.missedQuestions.take(3).joinToString("\n") { q ->
                val ans = q.options.getOrNull(q.correctIndex).orEmpty()
                "  - Yanlış soru: ${q.question} (Doğru: $ans)"
            }
            """
            ${idx + 1}. Konu: "${req.topic}" | Hata Sayısı: ${req.wrongCount} | Üretilecek Yeni Soru Sayısı: ${req.targetQuestionCount}
            $missedLines
            """.trimIndent()
        }.joinToString("\n\n")

        val prompt = """
            Ana Kategori: ${category.ifBlank { requests.first().topic }}
            Toplam Yeni Soru Sayısı: $totalQuestions
            
            Aşağıdaki her konu için 'sections' listesinde AYRI bir konu özeti bölümü oluştur (en çok hata yapılan konu en üstte olsun).
            Ardından 'questions' listesinde her konu için belirtilen 'Üretilecek Yeni Soru Sayısı' kadar YEPYENİ Türkçe çoktan seçmeli soru üret (toplam TAM $totalQuestions soru).
            Her sorunun 'topic' alanı ilgili konunun adıyla birebir aynı olsun; eski soruları kopyalama.
            
            Konular:
            $topicBlock
        """.trimIndent()

        val rawJson = try {
            withTimeout(PRIMARY_TIMEOUT_MS + 10_000L) {
                reviewPrimaryModel.generateContent(prompt).text.orEmpty()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary review model timed out; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS + 10_000L) {
                reviewFallbackModel.generateContent(prompt).text.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary review model transient error; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS + 10_000L) {
                reviewFallbackModel.generateContent(prompt).text.orEmpty()
            }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Konu tekrarı boş döndü. Lütfen tekrar deneyin.")
        }
        return parseCombinedTopicReview(rawJson, requests, category)
    }

    private fun parseCombinedTopicReview(
        rawJson: String,
        requests: List<WeakTopicRequest>,
        category: String,
    ): TopicReviewLesson {
        val cleaned = rawJson
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleaned)
        val defaultTitle = if (requests.size == 1) {
            "${requests.first().topic} — Konu Tekrarı"
        } else {
            "Konu Tekrarı (${requests.size} Konu)"
        }
        val parsedTitle = obj.optString("title").trim().ifBlank { defaultTitle }

        val sectionsArr = obj.optJSONArray("sections") ?: JSONArray()
        val parsedSectionsRaw = (0 until sectionsArr.length()).mapNotNull { i ->
            sectionsArr.optJSONObject(i)
        }

        val sections = requests.mapIndexed { idx, req ->
            val matchedObj = parsedSectionsRaw.firstOrNull {
                it.optString("topic").trim().equals(req.topic, ignoreCase = true)
            } ?: parsedSectionsRaw.getOrNull(idx)

            val summary = matchedObj?.optString("summary")?.trim().orEmpty().ifBlank {
                req.missedQuestions.firstOrNull()?.explanation?.trim().orEmpty()
                    .ifBlank { "Bu konuda ${req.wrongCount} hata yapıldı. Aşağıdaki doğru cevapları inceleyip pekiştirme testine geçebilirsin." }
            }
            val kpArr = matchedObj?.optJSONArray("keyPoints") ?: JSONArray()
            val keyPoints = (0 until kpArr.length())
                .map { kpArr.optString(it).trim() }
                .filter { it.isNotBlank() }
            val commonMistake = matchedObj?.optString("commonMistake")?.trim().orEmpty()
            val memoryTip = matchedObj?.optString("memoryTip")?.trim().orEmpty()

            TopicReviewSection(
                topic = req.topic,
                wrongCount = req.wrongCount,
                targetQuestionCount = req.targetQuestionCount,
                summary = summary,
                keyPoints = keyPoints,
                commonMistake = commonMistake,
                memoryTip = memoryTip,
                missedQuestions = req.missedQuestions,
            )
        }

        val qArr = obj.optJSONArray("questions") ?: JSONArray()
        val parsedQuestions = mutableListOf<QuizQuestion>()
        for (i in 0 until qArr.length()) {
            val qObj = qArr.optJSONObject(i) ?: continue
            val qText = qObj.optString("question").trim()
            val optArr = qObj.optJSONArray("options") ?: continue
            val opts = (0 until optArr.length()).map { optArr.optString(it).trim() }.filter { it.isNotBlank() }
            if (qText.isBlank() || opts.size < 2) continue
            val cIdx = qObj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex)
            val fallbackTopic = requests.firstOrNull()?.topic ?: category.ifBlank { "Tekrar" }
            parsedQuestions.add(
                QuizQuestion(
                    id = i + 1,
                    question = qText,
                    options = opts,
                    correctIndex = cIdx,
                    explanation = qObj.optString("explanation").trim(),
                    difficulty = qObj.optString("difficulty").trim().ifBlank { "orta" },
                    topic = qObj.optString("topic").trim().ifBlank { fallbackTopic },
                )
            )
        }

        if (parsedQuestions.isEmpty()) {
            val fallbackQuestions = requests.flatMap { it.missedQuestions }
            fallbackQuestions.forEachIndexed { idx, q ->
                parsedQuestions.add(q.copy(id = idx + 1))
            }
        }
        if (parsedQuestions.isEmpty()) {
            throw IllegalStateException("Pekiştirme soruları üretilemedi.")
        }

        val finalQuestions = parsedQuestions.shuffled().mapIndexed { idx, q -> q.copy(id = idx + 1) }
        val quizTitle = if (requests.size == 1) {
            "${requests.first().topic} — ${finalQuestions.size} Soruluk Test"
        } else {
            "Karma Pekiştirme Testi (${finalQuestions.size} Soru)"
        }
        val followUpQuiz = QuizDocument(
            title = quizTitle,
            category = category.ifBlank { requests.first().topic },
            difficulty = "orta",
            timePerQuestion = 25,
            questions = finalQuestions,
        )
        return TopicReviewLesson(
            title = parsedTitle,
            sections = sections,
            totalWrongCount = requests.sumOf { it.wrongCount },
            followUpQuiz = followUpQuiz,
        )
    }
}
