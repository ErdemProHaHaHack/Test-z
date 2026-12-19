package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiGenState
import com.example.data.ArenaMode
import com.example.data.ArenaRepository
import com.example.data.DataUiState
import com.example.data.GameSessionState
import com.example.data.GeminiQuizService
import com.example.data.JsonParseResult
import com.example.data.JsonQuizParser
import com.example.data.MatchRecord
import com.example.data.QuizDocument
import com.example.data.QuizPack
import com.example.data.Student
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ArenaViewModel"

class ArenaViewModel(
    private val userId: String,
    private val repository: ArenaRepository,
    private val geminiService: GeminiQuizService = GeminiQuizService(),
) : ViewModel() {

    val quizzesState: StateFlow<DataUiState<List<QuizPack>>> =
        repository.observeQuizzes(userId)
            .map<List<QuizPack>, DataUiState<List<QuizPack>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                emit(DataUiState.Error(rootError.localizedMessage ?: "Testler yüklenemedi."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val studentsState: StateFlow<DataUiState<List<Student>>> =
        repository.observeStudents(userId)
            .map<List<Student>, DataUiState<List<Student>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                emit(DataUiState.Error(rootError.localizedMessage ?: "Öğrenciler yüklenemedi."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val matchesState: StateFlow<DataUiState<List<MatchRecord>>> =
        repository.observeMatches(userId)
            .map<List<MatchRecord>, DataUiState<List<MatchRecord>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                emit(DataUiState.Error(rootError.localizedMessage ?: "Skor geçmişi yüklenemedi."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    private val _selectedQuiz = MutableStateFlow(JsonQuizParser.builtInQuizzes.first())
    val selectedQuiz: StateFlow<QuizDocument> = _selectedQuiz.asStateFlow()

    private val _selectedStudent = MutableStateFlow<Student?>(null)
    val selectedStudent: StateFlow<Student?> = _selectedStudent.asStateFlow()

    private val _selectedMode = MutableStateFlow(ArenaMode.CLASSROOM)
    val selectedMode: StateFlow<ArenaMode> = _selectedMode.asStateFlow()

    private val _aiGenState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val aiGenState: StateFlow<AiGenState> = _aiGenState.asStateFlow()

    private val _jsonEditorText = MutableStateFlow(
        JsonQuizParser.toPrettyJson(JsonQuizParser.builtInQuizzes.first())
    )
    val jsonEditorText: StateFlow<String> = _jsonEditorText.asStateFlow()

    private val _jsonValidation = MutableStateFlow<JsonParseResult>(
        JsonQuizParser.parseStrict(_jsonEditorText.value)
    )
    val jsonValidation: StateFlow<JsonParseResult> = _jsonValidation.asStateFlow()

    private val _gameState = MutableStateFlow(GameSessionState())
    val gameState: StateFlow<GameSessionState> = _gameState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _htmlPreviewQuiz = MutableStateFlow<QuizDocument?>(null)
    val htmlPreviewQuiz: StateFlow<QuizDocument?> = _htmlPreviewQuiz.asStateFlow()

    private val _generatedTeams = MutableStateFlow<List<List<Student>>>(emptyList())
    val generatedTeams: StateFlow<List<List<Student>>> = _generatedTeams.asStateFlow()

    private var timerJob: Job? = null
    private var aiJob: Job? = null

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectMode(mode: ArenaMode) {
        _selectedMode.value = mode
    }

    fun selectQuiz(quiz: QuizDocument) {
        _selectedQuiz.value = quiz
        val pretty = JsonQuizParser.toPrettyJson(quiz)
        _jsonEditorText.value = pretty
        _jsonValidation.value = JsonParseResult.Valid(quiz, pretty)
    }

    fun selectQuizPack(pack: QuizPack): Boolean {
        return when (val result = JsonQuizParser.parseStrict(pack.rawJson)) {
            is JsonParseResult.Valid -> {
                _selectedQuiz.value = result.quiz
                _jsonEditorText.value = result.formattedJson
                _jsonValidation.value = result
                true
            }
            is JsonParseResult.Invalid -> {
                _snackbarMessage.value = "Bu testin JSON verisi geçersiz: ${result.errorTitle}"
                false
            }
        }
    }

    fun selectStudent(student: Student?) {
        _selectedStudent.value = student
    }

    // --- JSON Editor ---

    fun updateJsonEditor(text: String) {
        _jsonEditorText.value = text
        _jsonValidation.value = JsonQuizParser.parseUserInput(text)
    }

    fun loadTemplateIntoEditor(quiz: QuizDocument) {
        val pretty = JsonQuizParser.toPrettyJson(quiz)
        _jsonEditorText.value = pretty
        _jsonValidation.value = JsonParseResult.Valid(quiz, pretty)
        _selectedQuiz.value = quiz
        _snackbarMessage.value = "\"${quiz.title}\" şablonu yüklendi."
    }

    fun formatEditorJson() {
        when (val parsed = JsonQuizParser.parseUserInput(_jsonEditorText.value)) {
            is JsonParseResult.Valid -> {
                _jsonEditorText.value = parsed.formattedJson
                _jsonValidation.value = parsed
                _snackbarMessage.value = "JSON biçimlendirildi."
            }
            is JsonParseResult.Invalid -> {
                _jsonValidation.value = parsed
                _snackbarMessage.value = "Biçimlendirmeden önce hatayı düzeltin."
            }
        }
    }

    fun saveEditorQuizToCloud(source: String = "import") {
        when (val parsed = JsonQuizParser.parseUserInput(_jsonEditorText.value)) {
            is JsonParseResult.Valid -> {
                _selectedQuiz.value = parsed.quiz
                viewModelScope.launch {
                    repository.saveQuiz(parsed.quiz, parsed.formattedJson, source)
                        .onSuccess {
                            _snackbarMessage.value = "\"${parsed.quiz.title}\" buluta kaydedildi."
                        }
                        .onFailure { e ->
                            _snackbarMessage.value = e.localizedMessage ?: "Test kaydedilemedi."
                        }
                }
            }
            is JsonParseResult.Invalid -> {
                _jsonValidation.value = parsed
                _snackbarMessage.value = "Önce geçerli bir JSON oluşturun: ${parsed.errorTitle}"
            }
        }
    }

    fun deleteQuizPack(quizId: String) {
        viewModelScope.launch {
            repository.deleteQuiz(quizId)
                .onSuccess { _snackbarMessage.value = "Test silindi." }
                .onFailure { e -> _snackbarMessage.value = e.localizedMessage ?: "Silme başarısız." }
        }
    }

    // --- Gemini AI JSON Generation ---

    fun generateQuizWithGemini(
        topic: String,
        questionCount: Int,
        difficulty: String,
        timePerQuestion: Int,
    ) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) {
            _aiGenState.value = AiGenState.Error("Lütfen bir konu başlığı yazın.")
            return
        }
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiGenState.value = AiGenState.Loading
            try {
                val rawJson = geminiService.generateQuizJson(
                    topic = cleanTopic,
                    questionCount = questionCount,
                    difficulty = difficulty,
                    timePerQuestion = timePerQuestion,
                    onStreamChunk = { partial ->
                        if (partial.isNotBlank()) {
                            _aiGenState.value = AiGenState.Streaming(partial)
                        }
                    }
                )
                if (rawJson.isBlank()) {
                    _aiGenState.value = AiGenState.Error("Gemini boş yanıt döndürdü. Tekrar deneyin.")
                    return@launch
                }
                when (val parsed = JsonQuizParser.parseStrict(rawJson)) {
                    is JsonParseResult.Valid -> {
                        _aiGenState.value = AiGenState.Success(parsed.quiz, parsed.formattedJson)
                        _jsonEditorText.value = parsed.formattedJson
                        _jsonValidation.value = parsed
                        _selectedQuiz.value = parsed.quiz
                        // Auto-save generated quiz pack to Firestore
                        repository.saveQuiz(parsed.quiz, parsed.formattedJson, "gemini")
                            .onSuccess {
                                _snackbarMessage.value = "Gemini testi üretildi ve buluta kaydedildi!"
                            }
                    }
                    is JsonParseResult.Invalid -> {
                        _aiGenState.value = AiGenState.Error(
                            "Üretilen JSON doğrulanamadı: ${parsed.errorTitle} (${parsed.errorDetail})"
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini quiz generation timed out", e)
                _aiGenState.value = AiGenState.Error("İstek zaman aşımına uğradı. Daha az soru ile tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini quiz generation failed", e)
                _aiGenState.value = AiGenState.Error(
                    e.localizedMessage ?: "Gemini ile test üretilirken hata oluştu."
                )
            }
        }
    }

    fun resetAiState() {
        _aiGenState.value = AiGenState.Idle
    }

    // --- HTML Preview ---

    fun openHtmlPreview(quiz: QuizDocument) {
        _htmlPreviewQuiz.value = quiz
    }

    fun closeHtmlPreview() {
        _htmlPreviewQuiz.value = null
    }

    // --- Student Roster Management ---

    fun addStudent(name: String, classGroup: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Lütfen öğrenci adını yazın."
            return
        }
        val colors = listOf("cyan", "coral", "amber", "mint", "violet", "rose", "teal", "orange")
        val existingCount = (studentsState.value as? DataUiState.Success)?.data?.size ?: 0
        val color = colors[existingCount % colors.size]
        viewModelScope.launch {
            repository.addStudent(cleanName, classGroup, color)
                .onSuccess { _snackbarMessage.value = "$cleanName sınıfa eklendi." }
                .onFailure { e -> _snackbarMessage.value = e.localizedMessage ?: "Öğrenci eklenemedi." }
        }
    }

    fun addStudentsBulk(rawText: String, classGroup: String) {
        val names = rawText
            .split(Regex("[,;\\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (names.isEmpty()) {
            _snackbarMessage.value = "En az bir öğrenci adı yapıştırın."
            return
        }
        viewModelScope.launch {
            repository.addStudentsBulk(names, classGroup)
                .onSuccess { count -> _snackbarMessage.value = "$count öğrenci topluca eklendi." }
                .onFailure { e -> _snackbarMessage.value = e.localizedMessage ?: "Toplu ekleme başarısız." }
        }
    }

    fun markStudentCalled(student: Student) {
        _selectedStudent.value = student
        viewModelScope.launch {
            repository.incrementStudentCall(student)
                .onFailure { e -> Log.w(TAG, "Failed to update call count: ${e.message}") }
        }
    }

    fun deleteStudent(student: Student) {
        if (_selectedStudent.value?.id == student.id) {
            _selectedStudent.value = null
        }
        viewModelScope.launch {
            repository.deleteStudent(student.id)
                .onSuccess { _snackbarMessage.value = "${student.name} listeden kaldırıldı." }
                .onFailure { e -> _snackbarMessage.value = e.localizedMessage ?: "Silme başarısız." }
        }
    }

    fun pickFairNextStudent(students: List<Student>): Student? {
        if (students.isEmpty()) return null
        val minCalls = students.minOf { it.callCount }
        val candidates = students.filter { it.callCount == minCalls }
        val picked = candidates.random()
        markStudentCalled(picked)
        return picked
    }

    fun buildBalancedTeams(students: List<Student>, teamCount: Int) {
        if (students.size < 2) {
            _snackbarMessage.value = "Takım kurmak için en az 2 öğrenci gerekli."
            return
        }
        val safeCount = teamCount.coerceIn(2, minOf(4, students.size))
        val shuffled = students.shuffled()
        val teams = MutableList(safeCount) { mutableListOf<Student>() }
        shuffled.forEachIndexed { idx, student ->
            teams[idx % safeCount].add(student)
        }
        _generatedTeams.value = teams
    }

    // --- 3-Life Competition Engine ---

    fun startArena(
        quiz: QuizDocument = _selectedQuiz.value,
        student: Student? = _selectedStudent.value,
        mode: ArenaMode = _selectedMode.value,
    ) {
        timerJob?.cancel()
        val questions = if (mode == ArenaMode.DUEL) quiz.questions.shuffled() else quiz.questions
        val timePerQ = if (mode == ArenaMode.DUEL) (quiz.timePerQuestion - 5).coerceAtLeast(10) else quiz.timePerQuestion
        _selectedQuiz.value = quiz
        _selectedMode.value = mode
        _gameState.value = GameSessionState(
            active = true,
            quizTitle = quiz.title,
            quizCategory = quiz.category,
            mode = mode,
            studentId = student?.id,
            studentName = student?.name ?: "Yarışmacı",
            questions = questions,
            currentIndex = 0,
            lives = 3,
            maxLives = 3,
            score = 0,
            streak = 0,
            maxStreak = 0,
            correctCount = 0,
            timePerQuestion = timePerQ,
            timeRemaining = timePerQ,
        )
        startCountdown()
    }

    fun exitArena() {
        timerJob?.cancel()
        _gameState.value = GameSessionState(active = false)
    }

    private fun startCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _gameState.value
                if (!current.active || current.finished || current.answerRevealed) break
                val nextTime = current.timeRemaining - 1
                if (nextTime <= 0) {
                    handleTimeout()
                    break
                } else {
                    _gameState.update { it.copy(timeRemaining = nextTime) }
                }
            }
        }
    }

    private fun handleTimeout() {
        _gameState.update { s ->
            val newLives = (s.lives - 1).coerceAtLeast(0)
            s.copy(
                timeRemaining = 0,
                lives = newLives,
                streak = 0,
                answerRevealed = true,
                lastAnswerCorrect = false,
                timedOut = true,
                lastScoreDelta = 0,
                lifeLostPulse = s.lifeLostPulse + 1,
            )
        }
    }

    fun submitAnswer(optionIndex: Int) {
        val current = _gameState.value
        if (!current.active || current.finished || current.answerRevealed) return
        if (optionIndex in current.eliminatedOptions) return
        val q = current.currentQuestion ?: return
        timerJob?.cancel()

        val isCorrect = optionIndex == q.correctIndex
        if (isCorrect) {
            val newStreak = current.streak + 1
            val multiplier = newStreak.coerceAtMost(4)
            val gain = (100 + current.timeRemaining * 5) * multiplier
            _gameState.update { s ->
                s.copy(
                    selectedOption = optionIndex,
                    answerRevealed = true,
                    lastAnswerCorrect = true,
                    timedOut = false,
                    streak = newStreak,
                    maxStreak = maxOf(s.maxStreak, newStreak),
                    correctCount = s.correctCount + 1,
                    score = s.score + gain,
                    lastScoreDelta = gain,
                )
            }
        } else {
            val newLives = (current.lives - 1).coerceAtLeast(0)
            _gameState.update { s ->
                s.copy(
                    selectedOption = optionIndex,
                    answerRevealed = true,
                    lastAnswerCorrect = false,
                    timedOut = false,
                    streak = 0,
                    lives = newLives,
                    lastScoreDelta = 0,
                    lifeLostPulse = s.lifeLostPulse + 1,
                )
            }
        }
    }

    fun useFiftyFifty() {
        val current = _gameState.value
        if (current.fiftyFiftyUsed || current.answerRevealed || current.finished) return
        val q = current.currentQuestion ?: return
        val wrongIndices = q.options.indices.filter { it != q.correctIndex }.shuffled().take(2).toSet()
        _gameState.update {
            it.copy(fiftyFiftyUsed = true, eliminatedOptions = wrongIndices)
        }
    }

    fun useExtraTime() {
        val current = _gameState.value
        if (current.extraTimeUsed || current.answerRevealed || current.finished) return
        _gameState.update {
            it.copy(extraTimeUsed = true, timeRemaining = it.timeRemaining + 15)
        }
    }

    fun useSkip() {
        val current = _gameState.value
        if (current.skipUsed || current.answerRevealed || current.finished) return
        timerJob?.cancel()
        _gameState.update { it.copy(skipUsed = true) }
        advanceToNextQuestion(fromSkip = true)
    }

    fun nextQuestion() {
        advanceToNextQuestion(fromSkip = false)
    }

    private fun advanceToNextQuestion(fromSkip: Boolean) {
        val current = _gameState.value
        val outOfLives = current.lives <= 0
        val lastQuestion = current.currentIndex >= current.questions.lastIndex

        if (outOfLives || lastQuestion) {
            timerJob?.cancel()
            val won = !outOfLives && (lastQuestion || fromSkip)
            _gameState.update {
                it.copy(
                    finished = true,
                    wonAllQuestions = won,
                    answerRevealed = false,
                )
            }
            persistMatchResult(_gameState.value)
        } else {
            _gameState.update {
                it.copy(
                    currentIndex = it.currentIndex + 1,
                    selectedOption = null,
                    answerRevealed = false,
                    lastAnswerCorrect = false,
                    timedOut = false,
                    eliminatedOptions = emptySet(),
                    timeRemaining = it.timePerQuestion,
                    lastScoreDelta = 0,
                )
            }
            startCountdown()
        }
    }

    private fun persistMatchResult(session: GameSessionState) {
        if (session.savedToCloud) return
        viewModelScope.launch {
            repository.saveMatch(
                quizTitle = session.quizTitle,
                studentName = session.studentName,
                score = session.score,
                correctCount = session.correctCount,
                totalQuestions = session.questions.size.coerceAtLeast(1),
                livesRemaining = session.lives,
                maxStreak = session.maxStreak,
                mode = session.mode,
            ).onSuccess {
                _gameState.update { it.copy(savedToCloud = true) }
            }

            // Also credit student score if playing as a saved roster student
            val targetId = session.studentId
            if (targetId != null) {
                val student = (studentsState.value as? DataUiState.Success)
                    ?.data?.firstOrNull { it.id == targetId }
                if (student != null && session.score > 0) {
                    repository.recordStudentScore(student, session.score)
                }
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        aiJob?.cancel()
        super.onCleared()
    }
}
