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
)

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

data class GameSessionState(
    val active: Boolean = false,
    val quizTitle: String = "",
    val quizCategory: String = "",
    val mode: ArenaMode = ArenaMode.INDIVIDUAL,
    val studentId: String? = null,
    val studentName: String = "Yarışmacı",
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
    val finished: Boolean = false,
    val wonAllQuestions: Boolean = false,
    val savedToCloud: Boolean = false,
    val lastScoreDelta: Int = 0,
    val lifeLostPulse: Int = 0,
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)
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
