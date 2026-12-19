package com.example.data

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
            "timePerQuestion" to Schema.integer(description = "Seconds per question between 10 and 45"),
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
                "kısa öğretici bir bilgi versin."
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
        val safeCount = questionCount.coerceIn(3, 15)
        val safeDiff = if (difficulty in listOf("kolay", "orta", "zor")) difficulty else "orta"
        val safeTime = timePerQuestion.coerceIn(10, 45)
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
}
