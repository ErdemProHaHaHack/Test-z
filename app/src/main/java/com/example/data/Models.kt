package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- Firestore Persisted Models ---

@Keep
@IgnoreExtraProperties
data class QuizPack(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    val difficulty: String = "orta",
    val rawJson: String = "",
    val questionCount: Long = 0L,
    val timePerQuestion: Long = 20L,
    val source: String = "gemini",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val classGroup: String = "",
    val avatarColor: String = "cyan",
    val callCount: Long = 0L,
    val totalScore: Long = 0L,
    val bestScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quizTitle: String = "",
    val studentName: String = "",
    val score: Long = 0L,
    val correctCount: Long = 0L,
    val totalQuestions: Long = 0L,
    val livesRemaining: Long = 0L,
    val maxStreak: Long = 0L,
    val mode: String = "bireysel",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// --- Domain Models for Parsed JSON Quiz ---

data class QuizQuestion(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val difficulty: String = "orta",
    val topic: String = "",
)

data class StudentMatchStats(
    val studentId: String,
    val studentName: String,
    val avatarColor: String = "cyan",
    val classGroup: String = "",
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val score: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val missedQuestions: List<QuizQuestion> = emptyList(),
    val weakTopics: List<String> = emptyList(),
) {
    val accuracyPercent: Int
        get() = if (answeredCount <= 0) 0 else ((correctCount * 100f) / answeredCount).toInt()
}

data class QuizDocument(
    val title: String,
    val category: String,
    val difficulty: String,
    val timePerQuestion: Int,
    val questions: List<QuizQuestion>,
)

// --- UI State Sealed Types ---

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiGenState {
    data object Idle : AiGenState
    data object Loading : AiGenState
    data class Streaming(val partialText: String) : AiGenState
    data class Success(val quiz: QuizDocument, val formattedJson: String) : AiGenState
    data class Error(val message: String) : AiGenState
}

fun calculateReviewQuestionCount(wrongCount: Int): Int {
    return (wrongCount.coerceAtLeast(1) * 2).coerceIn(2, 6)
}

fun buildWeakTopicRequests(
    missedQuestions: List<QuizQuestion>,
    fallbackCategory: String,
    maxTotalQuestions: Int = 15,
): List<WeakTopicRequest> {
    if (missedQuestions.isEmpty()) return emptyList()
    val grouped = missedQuestions
        .distinctBy { it.question }
        .groupBy { q ->
            q.topic.trim().ifBlank { fallbackCategory.trim().ifBlank { "Genel Tekrar" } }
        }
        .entries
        .sortedByDescending { it.value.size }

    val raw = grouped.map { (topic, questions) ->
        WeakTopicRequest(
            topic = topic,
            wrongCount = questions.size,
            missedQuestions = questions,
            targetQuestionCount = calculateReviewQuestionCount(questions.size),
        )
    }

    val total = raw.sumOf { it.targetQuestionCount }
    if (total <= maxTotalQuestions) return raw

    // Proportionally trim down to maxTotalQuestions while keeping at least 1 question per topic
    val counts = raw.map { it.targetQuestionCount }.toMutableList()
    var excess = total - maxTotalQuestions
    while (excess > 0) {
        val idx = counts.indices
            .filter { counts[it] > 1 }
            .maxByOrNull { counts[it] } ?: break
        counts[idx] = counts[idx] - 1
        excess--
    }
    return raw.mapIndexed { idx, req -> req.copy(targetQuestionCount = counts[idx]) }
}

data class WeakTopicRequest(
    val topic: String,
    val wrongCount: Int,
    val missedQuestions: List<QuizQuestion>,
    val targetQuestionCount: Int,
)

data class TopicReviewSection(
    val topic: String,
    val wrongCount: Int,
    val targetQuestionCount: Int,
    val summary: String,
    val keyPoints: List<String>,
    val commonMistake: String,
    val memoryTip: String,
    val missedQuestions: List<QuizQuestion> = emptyList(),
)

data class TopicReviewLesson(
    val title: String,
    val sections: List<TopicReviewSection>,
    val totalWrongCount: Int,
    val followUpQuiz: QuizDocument,
)

sealed interface TopicReviewUiState {
    data object Hidden : TopicReviewUiState
    data class Loading(
        val requests: List<WeakTopicRequest>,
        val studentName: String,
    ) : TopicReviewUiState
    data class Studying(
        val lesson: TopicReviewLesson,
        val requests: List<WeakTopicRequest>,
        val studentName: String,
    ) : TopicReviewUiState
    data class Error(
        val requests: List<WeakTopicRequest>,
        val message: String,
        val studentName: String,
    ) : TopicReviewUiState
}

enum class ArenaMode(val key: String, val label: String) {
    INDIVIDUAL("bireysel", "Bireysel 3 Can"),
    CLASSROOM("sinif", "Sınıf Yarışması"),
    DUEL("duello", "Hızlı Seri"),
}

enum class CallingMode(val label: String) {
    WHEEL("Şans Çarkı"),
    CARD("Kart Çek"),
    FAIR_QUEUE("Adil Sıra"),
    TEAMS("Takım Kur"),
}

enum class SurpriseBonusType {
    SHIELD,
    EXTRA_TIME,
    DOUBLE_POINTS,
    BONUS_LIFE,
    SCORE_BOOST,
}

data class SurpriseBonus(
    val type: SurpriseBonusType,
    val title: String,
    val subtitle: String,
)

data class ArenaSettings(
    // Yardımcılar (Jokerler)
    val jokerFiftyFiftyEnabled: Boolean = true,
    val jokerExtraTimeEnabled: Boolean = true,
    val jokerHintEnabled: Boolean = true,
    val jokerSkipEnabled: Boolean = true,
    // Yarışma Özellikleri
    val goldQuestionsEnabled: Boolean = true,
    val classHeatEnabled: Boolean = true,
    val surpriseBonusesEnabled: Boolean = true,
    val turnHandoffEnabled: Boolean = true,
    val confettiEnabled: Boolean = true,
    val showExplanationsEnabled: Boolean = true,
) {
    val enabledJokerCount: Int
        get() = listOf(
            jokerFiftyFiftyEnabled,
            jokerExtraTimeEnabled,
            jokerHintEnabled,
            jokerSkipEnabled,
        ).count { it }

    val anyJokerEnabled: Boolean
        get() = enabledJokerCount > 0

    val enabledFeatureCount: Int
        get() = listOf(
            goldQuestionsEnabled,
            classHeatEnabled,
            surpriseBonusesEnabled,
            turnHandoffEnabled,
            confettiEnabled,
            showExplanationsEnabled,
        ).count { it }
}

data class GameSessionState(
    val active: Boolean = false,
    val quizTitle: String = "",
    val quizCategory: String = "",
    val mode: ArenaMode = ArenaMode.INDIVIDUAL,
    val studentId: String? = null,
    val studentName: String = "",
    val relayClassLabel: String = "",
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val score: Int = 0,
    val streak: Int = 0,
    val maxStreak: Int = 0,
    val correctCount: Int = 0,
    val timePerQuestion: Int = 20,
    val timeRemaining: Int = 20,
    val selectedOption: Int? = null,
    val answerRevealed: Boolean = false,
    val lastAnswerCorrect: Boolean = false,
    val timedOut: Boolean = false,
    val eliminatedOptions: Set<Int> = emptySet(),
    val fiftyFiftyUsed: Boolean = false,
    val extraTimeUsed: Boolean = false,
    val skipUsed: Boolean = false,
    val hintUsed: Boolean = false,
    val hintText: String? = null,
    val isPaused: Boolean = false,
    val soundEnabled: Boolean = true,
    val finished: Boolean = false,
    val wonAllQuestions: Boolean = false,
    val savedToCloud: Boolean = false,
    val lastScoreDelta: Int = 0,
    val lifeLostPulse: Int = 0,
    // Class Relay (Sınıf Yarıştırma) fair shuffled turn system
    val classRelayActive: Boolean = false,
    val relayQueue: List<Student> = emptyList(),
    val relayCursor: Int = 0,
    val relayRound: Int = 1,
    val studentStatsMap: Map<String, StudentMatchStats> = emptyMap(),
    // Special game-show twists: Altın Soru (2x) & Sınıf Ateşi (+1 Can)
    val isGoldQuestion: Boolean = false,
    val classHeat: Int = 0,
    val heatBonusPulse: Int = 0,
    // 3-second "Sıra Sende!" handoff screen + Surprise Bonus & Confetti
    val turnHandoffActive: Boolean = false,
    val turnHandoffSeconds: Int = 3,
    val activeSurpriseBonus: SurpriseBonus? = null,
    val turnShieldActive: Boolean = false,
    val shieldSavedLife: Boolean = false,
    val showConfetti: Boolean = false,
    val settings: ArenaSettings = ArenaSettings(),
    val missedQuestions: List<QuizQuestion> = emptyList(),
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)

    val currentRelayStudent: Student?
        get() = if (classRelayActive) relayQueue.getOrNull(relayCursor) else null

    val nextRelayStudent: Student?
        get() = if (classRelayActive && relayQueue.size >= 2) {
            relayQueue.getOrNull((relayCursor + 1) % relayQueue.size)
        } else null

    val rankedStudentStats: List<StudentMatchStats>
        get() = studentStatsMap.values
            .sortedWith(
                compareByDescending<StudentMatchStats> { it.score }
                    .thenByDescending { it.correctCount }
                    .thenByDescending { it.accuracyPercent }
            )

    val allMissedQuestions: List<QuizQuestion>
        get() = if (classRelayActive) {
            studentStatsMap.values
                .flatMap { it.missedQuestions }
                .ifEmpty { missedQuestions }
                .distinctBy { it.question }
        } else {
            missedQuestions.distinctBy { it.question }
        }

    val topWeakTopics: List<Pair<String, Int>>
        get() = allMissedQuestions
            .map { q ->
                q.topic.trim().ifBlank { quizCategory.ifBlank { "Genel Tekrar" } }
            }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
}

data class TutorialLesson(
    val id: String,
    val stepNumber: String,
    val title: String,
    val subtitle: String,
    val accentKey: String,
    val summary: String,
    val tips: List<String>,
    val codeSnippet: String,
    val codeLabel: String,
    val copyActionLabel: String? = null,
    val copyPayload: String? = null,
)
