package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiGenState
import com.example.data.ArenaMode
import com.example.data.ArenaRepository
import com.example.data.ArenaSettings
import com.example.data.DataUiState
import com.example.data.GameSessionState
import com.example.data.GeminiQuizService
import com.example.data.JsonParseResult
import com.example.data.JsonQuizParser
import com.example.data.MatchRecord
import com.example.data.QuizDocument
import com.example.data.QuizPack
import com.example.data.QuizQuestion
import com.example.data.SoundEffects
import com.example.data.Student
import com.example.data.StudentMatchStats
import com.example.data.SurpriseBonus
import com.example.data.SurpriseBonusType
import com.example.data.TopicReviewUiState
import com.example.data.WeakTopicRequest
import com.example.data.buildWeakTopicRequests
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext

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

    private val _selectedQuiz = MutableStateFlow<QuizDocument?>(null)
    val selectedQuiz: StateFlow<QuizDocument?> = _selectedQuiz.asStateFlow()

    private val _selectedQuizPackId = MutableStateFlow<String?>(null)
    val selectedQuizPackId: StateFlow<String?> = _selectedQuizPackId.asStateFlow()

    private val _selectedStudent = MutableStateFlow<Student?>(null)
    val selectedStudent: StateFlow<Student?> = _selectedStudent.asStateFlow()

    private val _selectedMode = MutableStateFlow(ArenaMode.CLASSROOM)
    val selectedMode: StateFlow<ArenaMode> = _selectedMode.asStateFlow()

    private val _aiGenState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val aiGenState: StateFlow<AiGenState> = _aiGenState.asStateFlow()

    private val _jsonEditorText = MutableStateFlow("")
    val jsonEditorText: StateFlow<String> = _jsonEditorText.asStateFlow()

    private val _jsonValidation = MutableStateFlow<JsonParseResult>(
        JsonQuizParser.parseUserInput("")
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

    private val _teamScores = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val teamScores: StateFlow<Map<Int, Int>> = _teamScores.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _shuffleQuestions = MutableStateFlow(false)
    val shuffleQuestions: StateFlow<Boolean> = _shuffleQuestions.asStateFlow()

    private val _startingLives = MutableStateFlow(3)
    val startingLives: StateFlow<Int> = _startingLives.asStateFlow()

    private val _arenaSettings = MutableStateFlow(ArenaSettings())
    val arenaSettings: StateFlow<ArenaSettings> = _arenaSettings.asStateFlow()

    private val _topicReviewState = MutableStateFlow<TopicReviewUiState>(TopicReviewUiState.Hidden)
    val topicReviewState: StateFlow<TopicReviewUiState> = _topicReviewState.asStateFlow()

    private var timerJob: Job? = null
    private var handoffJob: Job? = null
    private var aiJob: Job? = null
    private var reviewJob: Job? = null

    init {
        viewModelScope.launch {
            quizzesState.collect { state ->
                if (state is DataUiState.Success) {
                    val currentId = _selectedQuizPackId.value
                    val list = state.data
                    if (list.isEmpty()) {
                        if (currentId != null) {
                            _selectedQuizPackId.value = null
                            _selectedQuiz.value = null
                        }
                    } else if (_selectedQuiz.value == null || (currentId != null && list.none { it.id == currentId })) {
                        val firstValid = list.firstOrNull {
                            JsonQuizParser.parseStrict(it.rawJson) is JsonParseResult.Valid
                        }
                        if (firstValid != null) {
                            val parsed = JsonQuizParser.parseStrict(firstValid.rawJson) as? JsonParseResult.Valid
                            if (parsed != null) {
                                _selectedQuizPackId.value = firstValid.id
                                _selectedQuiz.value = parsed.quiz
                            }
                        }
                    }
                }
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectMode(mode: ArenaMode) {
        _selectedMode.value = mode
    }

    fun updateArenaSettings(transform: (ArenaSettings) -> ArenaSettings) {
        _arenaSettings.update(transform)
    }

    fun setAllJokersEnabled(enabled: Boolean) {
        _arenaSettings.update {
            it.copy(
                jokerFiftyFiftyEnabled = enabled,
                jokerExtraTimeEnabled = enabled,
                jokerHintEnabled = enabled,
                jokerSkipEnabled = enabled,
            )
        }
    }

    fun setAllFeaturesEnabled(enabled: Boolean) {
        _arenaSettings.update {
            it.copy(
                goldQuestionsEnabled = enabled,
                classHeatEnabled = enabled,
                surpriseBonusesEnabled = enabled,
                turnHandoffEnabled = enabled,
                confettiEnabled = enabled,
                showExplanationsEnabled = enabled,
            )
        }
    }

    fun selectQuiz(quiz: QuizDocument) {
        _selectedQuiz.value = quiz
        _selectedQuizPackId.value = null
        val pretty = JsonQuizParser.toPrettyJson(quiz)
        _jsonEditorText.value = pretty
        _jsonValidation.value = JsonParseResult.Valid(quiz, pretty)
    }

    fun selectQuizPack(pack: QuizPack, announce: Boolean = false): Boolean {
        return when (val result = JsonQuizParser.parseStrict(pack.rawJson)) {
            is JsonParseResult.Valid -> {
                _selectedQuizPackId.value = pack.id
                _selectedQuiz.value = result.quiz
                _jsonEditorText.value = result.formattedJson
                _jsonValidation.value = result
                if (announce) {
                    _snackbarMessage.value = "\"${result.quiz.title}\" seçildi! Yukarıdan başlatabilirsiniz."
                }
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
                .onSuccess {
                    if (_selectedQuizPackId.value == quizId) {
                        _selectedQuizPackId.value = null
                        _selectedQuiz.value = null
                    }
                    _snackbarMessage.value = "Test silindi."
                }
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
                        val appliedTime = timePerQuestion.coerceIn(5, 120)
                        val finalQuiz = parsed.quiz.copy(timePerQuestion = appliedTime)
                        val finalJson = JsonQuizParser.toPrettyJson(finalQuiz)
                        val finalResult = JsonParseResult.Valid(finalQuiz, finalJson)
                        _aiGenState.value = AiGenState.Success(finalQuiz, finalJson)
                        _jsonEditorText.value = finalJson
                        _jsonValidation.value = finalResult
                        _selectedQuiz.value = finalQuiz
                        // Auto-save generated quiz pack to Firestore
                        repository.saveQuiz(finalQuiz, finalJson, "gemini")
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

    fun generateQuizFromPhoto(
        context: Context,
        imageUri: Uri,
        topicHint: String,
        questionCount: Int,
        difficulty: String,
        timePerQuestion: Int,
    ) {
        val appContext = context.applicationContext
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiGenState.value = AiGenState.Loading
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    decodeScaledBitmap(appContext, imageUri, maxDimension = 1280)
                }
                if (bitmap == null) {
                    _aiGenState.value = AiGenState.Error("Fotoğraf okunamadı. Lütfen başka bir görsel seçin.")
                    return@launch
                }
                val rawJson = geminiService.generateQuizFromImageJson(
                    bitmap = bitmap,
                    topicHint = topicHint.trim(),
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
                    _aiGenState.value = AiGenState.Error("Fotoğraftan soru üretilemedi. Daha net bir görsel deneyin.")
                    return@launch
                }
                when (val parsed = JsonQuizParser.parseStrict(rawJson)) {
                    is JsonParseResult.Valid -> {
                        val appliedTime = timePerQuestion.coerceIn(5, 120)
                        val finalQuiz = parsed.quiz.copy(timePerQuestion = appliedTime)
                        val finalJson = JsonQuizParser.toPrettyJson(finalQuiz)
                        val finalResult = JsonParseResult.Valid(finalQuiz, finalJson)
                        _aiGenState.value = AiGenState.Success(finalQuiz, finalJson)
                        _jsonEditorText.value = finalJson
                        _jsonValidation.value = finalResult
                        _selectedQuiz.value = finalQuiz
                        repository.saveQuiz(finalQuiz, finalJson, "gemini")
                            .onSuccess {
                                _snackbarMessage.value = "Fotoğraftan test üretildi ve buluta kaydedildi!"
                            }
                    }
                    is JsonParseResult.Invalid -> {
                        _aiGenState.value = AiGenState.Error(
                            "Üretilen JSON doğrulanamadı: ${parsed.errorTitle} (${parsed.errorDetail})"
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Photo quiz generation timed out", e)
                _aiGenState.value = AiGenState.Error("Fotoğraf analizi zaman aşımına uğradı. Daha az soru ile tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo quiz generation failed", e)
                _aiGenState.value = AiGenState.Error(
                    e.localizedMessage ?: "Fotoğraftan test üretilirken hata oluştu."
                )
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val maxSide = maxOf(w, h)
                if (maxSide > maxDimension) {
                    val scale = maxDimension.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1),
                    )
                }
                decoder.isMutableRequired = false
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } ?: return null

        val w = rawBitmap.width
        val h = rawBitmap.height
        val maxSide = maxOf(w, h)
        if (maxSide <= maxDimension) return rawBitmap
        val scale = maxDimension.toFloat() / maxSide.toFloat()
        return Bitmap.createScaledBitmap(
            rawBitmap,
            (w * scale).toInt().coerceAtLeast(1),
            (h * scale).toInt().coerceAtLeast(1),
            true,
        )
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

    fun toggleSound() {
        val next = !_soundEnabled.value
        _soundEnabled.value = next
        _gameState.update { it.copy(soundEnabled = next) }
    }

    fun toggleShuffleQuestions() {
        _shuffleQuestions.update { !it }
    }

    fun selectStartingLives(lives: Int) {
        _startingLives.value = lives.coerceIn(1, 3)
    }

    fun adjustTeamScore(teamIndex: Int, delta: Int) {
        _teamScores.update { current ->
            val updated = current.toMutableMap()
            updated[teamIndex] = ((updated[teamIndex] ?: 0) + delta).coerceAtLeast(0)
            updated
        }
        if (delta > 0) SoundEffects.playCorrect(_soundEnabled.value)
    }

    fun resetTeamScores() {
        val count = _generatedTeams.value.size
        _teamScores.value = (0 until count).associateWith { 0 }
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
        _teamScores.value = (0 until safeCount).associateWith { 0 }
    }

    // --- 3-Life Competition & Fair Class Relay Engine ---

    private fun buildFairShuffledQueue(
        students: List<Student>,
        avoidFirstId: String? = null,
    ): List<Student> {
        if (students.isEmpty()) return emptyList()
        val ordered = students
            .groupBy { it.callCount }
            .toSortedMap()
            .values
            .flatMap { group -> group.shuffled() }
            .toMutableList()
        if (ordered.size >= 2 && avoidFirstId != null && ordered.first().id == avoidFirstId) {
            val swapIdx = (1 until ordered.size).random()
            val tmp = ordered[0]
            ordered[0] = ordered[swapIdx]
            ordered[swapIdx] = tmp
        }
        return ordered
    }

    private fun isGoldIndex(index: Int, total: Int): Boolean {
        return total >= 3 && (index + 1) % 3 == 0
    }

    private fun studentKey(student: Student): String {
        return student.id.ifBlank { student.name }
    }

    private fun rollSurpriseBonus(lives: Int, maxLives: Int, isGold: Boolean): SurpriseBonus? {
        val chance = if (isGold) 100 else 35
        if ((0 until 100).random() >= chance) return null
        val pool = mutableListOf(
            SurpriseBonus(
                type = SurpriseBonusType.SHIELD,
                title = "Sürpriz Kalkan!",
                subtitle = "Bu soruda yanlış yaparsan can gitmez.",
            ),
            SurpriseBonus(
                type = SurpriseBonusType.EXTRA_TIME,
                title = "+10 Saniye Hediyesi!",
                subtitle = "Sürene fazladan 10 saniye eklendi.",
            ),
            SurpriseBonus(
                type = SurpriseBonusType.DOUBLE_POINTS,
                title = "2x Şans Çarpanı!",
                subtitle = "Doğru cevapta ekstra 2 kat puan!",
            ),
            SurpriseBonus(
                type = SurpriseBonusType.SCORE_BOOST,
                title = "+150 Hediye Puan!",
                subtitle = "Süre başladığında anında hanene eklenir.",
            ),
        )
        if (lives < maxLives) {
            pool += SurpriseBonus(
                type = SurpriseBonusType.BONUS_LIFE,
                title = "+1 Sürpriz Can!",
                subtitle = "Takıma 1 can geri yüklendi!",
            )
        }
        return pool.random()
    }

    private fun startTurnHandoff() {
        timerJob?.cancel()
        handoffJob?.cancel()
        handoffJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                val cur = _gameState.value
                if (!cur.active || cur.finished || !cur.turnHandoffActive) return@launch
                _gameState.update { it.copy(turnHandoffSeconds = sec) }
                SoundEffects.playTick(cur.soundEnabled)
                delay(1000L)
            }
            finishTurnHandoffAndStartQuestion()
        }
    }

    fun skipTurnHandoff() {
        if (!_gameState.value.turnHandoffActive) return
        handoffJob?.cancel()
        finishTurnHandoffAndStartQuestion()
    }

    private fun finishTurnHandoffAndStartQuestion() {
        var playBonusChime = false
        _gameState.update { s ->
            if (!s.active || s.finished) return@update s
            val bonus = s.activeSurpriseBonus
            var nextTime = s.timePerQuestion
            var nextLives = s.lives
            var nextScore = s.score
            var shield = false
            when (bonus?.type) {
                SurpriseBonusType.SHIELD -> {
                    shield = true
                    playBonusChime = true
                }
                SurpriseBonusType.EXTRA_TIME -> {
                    nextTime += 10
                    playBonusChime = true
                }
                SurpriseBonusType.BONUS_LIFE -> {
                    if (nextLives < s.maxLives) nextLives += 1
                    playBonusChime = true
                }
                SurpriseBonusType.SCORE_BOOST -> {
                    nextScore += 150
                    playBonusChime = true
                }
                SurpriseBonusType.DOUBLE_POINTS -> {
                    playBonusChime = true
                }
                null -> Unit
            }
            s.copy(
                turnHandoffActive = false,
                turnHandoffSeconds = 0,
                timeRemaining = nextTime,
                lives = nextLives,
                score = nextScore,
                turnShieldActive = shield,
                shieldSavedLife = false,
            )
        }
        if (playBonusChime) {
            SoundEffects.playJoker(_gameState.value.soundEnabled)
        }
        startCountdown()
    }

    fun startClassRelay(
        quiz: QuizDocument? = _selectedQuiz.value,
        students: List<Student>,
        classLabel: String = "",
    ) {
        if (quiz == null) {
            _snackbarMessage.value = "Önce bir test seçin veya JSON Lab'de yeni test oluşturun."
            return
        }
        if (students.size < 2) {
            _snackbarMessage.value = "Sınıf yarıştırma için en az 2 öğrenci ekleyin."
            return
        }
        timerJob?.cancel()
        handoffJob?.cancel()
        val queue = buildFairShuffledQueue(students)
        val questions = if (_shuffleQuestions.value) quiz.questions.shuffled() else quiz.questions
        val timePerQ = quiz.timePerQuestion
        val lives = _startingLives.value.coerceIn(1, 3)
        val settings = _arenaSettings.value
        val firstStudent = queue.first()
        val isFirstGold = settings.goldQuestionsEnabled && isGoldIndex(0, questions.size)
        val initialBonus = if (settings.surpriseBonusesEnabled) {
            rollSurpriseBonus(lives, lives, isFirstGold)
        } else null
        val initialStats = queue.associate { student ->
            studentKey(student) to StudentMatchStats(
                studentId = student.id,
                studentName = student.name,
                avatarColor = student.avatarColor,
                classGroup = student.classGroup,
            )
        }
        _selectedQuiz.value = quiz
        _selectedMode.value = ArenaMode.CLASSROOM
        _gameState.value = GameSessionState(
            active = true,
            quizTitle = quiz.title,
            quizCategory = quiz.category,
            mode = ArenaMode.CLASSROOM,
            studentId = firstStudent.id,
            studentName = firstStudent.name,
            questions = questions,
            currentIndex = 0,
            lives = lives,
            maxLives = lives,
            score = 0,
            streak = 0,
            maxStreak = 0,
            correctCount = 0,
            timePerQuestion = timePerQ,
            timeRemaining = timePerQ,
            soundEnabled = _soundEnabled.value,
            classRelayActive = true,
            relayQueue = queue,
            relayCursor = 0,
            relayRound = 1,
            studentStatsMap = initialStats,
            isGoldQuestion = isFirstGold,
            classHeat = 0,
            turnHandoffActive = settings.turnHandoffEnabled,
            turnHandoffSeconds = if (settings.turnHandoffEnabled) 3 else 0,
            activeSurpriseBonus = initialBonus,
            turnShieldActive = false,
            shieldSavedLife = false,
            showConfetti = false,
            settings = settings,
            relayClassLabel = classLabel.trim(),
        )
        if (settings.turnHandoffEnabled) {
            startTurnHandoff()
        } else {
            finishTurnHandoffAndStartQuestion()
        }
    }

    fun startArena(
        quiz: QuizDocument? = _selectedQuiz.value,
        student: Student? = _selectedStudent.value,
        mode: ArenaMode = _selectedMode.value,
    ) {
        if (quiz == null) {
            _snackbarMessage.value = "Önce bir test seçin veya JSON Lab'de yeni test oluşturun."
            return
        }
        val roster = (studentsState.value as? DataUiState.Success)?.data.orEmpty()
        if (mode == ArenaMode.CLASSROOM && roster.size >= 2) {
            startClassRelay(quiz = quiz, students = roster)
            return
        }
        startSingleArena(quiz = quiz, student = student, mode = mode)
    }

    private fun isGenericPlayerName(name: String): Boolean {
        val normalized = name.trim().lowercase()
        return normalized.isBlank() ||
            normalized == "öğrenci" ||
            normalized == "ogrenci" ||
            normalized == "öğrenciler" ||
            normalized == "ogrenciler" ||
            normalized == "yarışmacı" ||
            normalized == "yarismaci"
    }

    fun startArenaWithCustomName(
        quiz: QuizDocument? = _selectedQuiz.value,
        name: String,
        mode: ArenaMode = _selectedMode.value,
    ) {
        if (quiz == null) {
            _snackbarMessage.value = "Önce bir test seçin veya JSON Lab'de yeni test oluşturun."
            return
        }
        val cleanName = name.trim()
        if (isGenericPlayerName(cleanName)) {
            _snackbarMessage.value = "Lütfen öğrencinin gerçek adını yazın."
            return
        }
        val targetMode = if (mode == ArenaMode.CLASSROOM) ArenaMode.INDIVIDUAL else mode
        val transientStudent = Student(id = "", name = cleanName)
        startSingleArena(quiz = quiz, student = transientStudent, mode = targetMode)
    }

    private fun startSingleArena(
        quiz: QuizDocument,
        student: Student?,
        mode: ArenaMode,
    ) {
        val safeName = student?.name?.trim().orEmpty()
        if (isGenericPlayerName(safeName)) {
            _snackbarMessage.value = "Lütfen önce bir öğrenci seçin veya adını yazın."
            return
        }
        timerJob?.cancel()
        handoffJob?.cancel()
        val shouldShuffle = _shuffleQuestions.value || mode == ArenaMode.DUEL
        val questions = if (shouldShuffle) quiz.questions.shuffled() else quiz.questions
        val timePerQ = if (mode == ArenaMode.DUEL) (quiz.timePerQuestion - 5).coerceAtLeast(10) else quiz.timePerQuestion
        val lives = _startingLives.value.coerceIn(1, 3)
        val settings = _arenaSettings.value
        _selectedQuiz.value = quiz
        _selectedMode.value = mode
        _gameState.value = GameSessionState(
            active = true,
            quizTitle = quiz.title,
            quizCategory = quiz.category,
            mode = mode,
            studentId = student?.id?.ifBlank { null },
            studentName = safeName,
            questions = questions,
            currentIndex = 0,
            lives = lives,
            maxLives = lives,
            score = 0,
            streak = 0,
            maxStreak = 0,
            correctCount = 0,
            timePerQuestion = timePerQ,
            timeRemaining = timePerQ,
            soundEnabled = _soundEnabled.value,
            isGoldQuestion = settings.goldQuestionsEnabled && isGoldIndex(0, questions.size),
            classHeat = 0,
            turnHandoffActive = false,
            activeSurpriseBonus = null,
            turnShieldActive = false,
            shieldSavedLife = false,
            showConfetti = false,
            settings = settings,
        )
        startCountdown()
    }

    fun startStudentReviewQuiz(stats: StudentMatchStats) {
        if (stats.missedQuestions.isEmpty()) {
            _snackbarMessage.value = "${stats.studentName} hiç hata yapmadı!"
            return
        }
        val reviewDoc = QuizDocument(
            title = "${stats.studentName} — Tekrar Testi",
            category = stats.weakTopics.firstOrNull() ?: _gameState.value.quizCategory.ifBlank { "Tekrar" },
            difficulty = "orta",
            timePerQuestion = _gameState.value.timePerQuestion.coerceIn(10, 60),
            questions = stats.missedQuestions.shuffled().mapIndexed { idx, q -> q.copy(id = idx + 1) },
        )
        val matchedStudent = (studentsState.value as? DataUiState.Success)
            ?.data?.firstOrNull { it.id == stats.studentId }
            ?: Student(id = stats.studentId, name = stats.studentName, avatarColor = stats.avatarColor, classGroup = stats.classGroup)
        _selectedStudent.value = matchedStudent
        startSingleArena(quiz = reviewDoc, student = matchedStudent, mode = ArenaMode.INDIVIDUAL)
    }

    fun startClassReviewQuiz() {
        val missed = _gameState.value.allMissedQuestions
        if (missed.isEmpty()) {
            _snackbarMessage.value = "Sınıf tüm soruları doğru yanıtladı!"
            return
        }
        val reviewDoc = QuizDocument(
            title = "Sınıf Tekrar Testi (${missed.size} Soru)",
            category = _gameState.value.topWeakTopics.firstOrNull()?.first ?: _gameState.value.quizCategory.ifBlank { "Tekrar" },
            difficulty = "orta",
            timePerQuestion = _gameState.value.timePerQuestion.coerceIn(10, 60),
            questions = missed.shuffled().mapIndexed { idx, q -> q.copy(id = idx + 1) },
        )
        val roster = (studentsState.value as? DataUiState.Success)?.data.orEmpty()
        if (roster.size >= 2) {
            startClassRelay(quiz = reviewDoc, students = roster)
        } else {
            startSingleArena(quiz = reviewDoc, student = _selectedStudent.value, mode = ArenaMode.INDIVIDUAL)
        }
    }

    fun saveReviewQuizToCloud(title: String, questions: List<QuizQuestion>, category: String) {
        if (questions.isEmpty()) return
        val doc = QuizDocument(
            title = title.take(120),
            category = category.ifBlank { "Tekrar" }.take(60),
            difficulty = "orta",
            timePerQuestion = _gameState.value.timePerQuestion.coerceIn(10, 60),
            questions = questions.mapIndexed { idx, q -> q.copy(id = idx + 1) },
        )
        val raw = JsonQuizParser.toPrettyJson(doc)
        viewModelScope.launch {
            repository.saveQuiz(doc, raw, "import")
                .onSuccess {
                    _snackbarMessage.value = "\"${doc.title}\" buluta kaydedildi!"
                }
                .onFailure { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Tekrar testi kaydedilemedi."
                }
        }
    }

    fun generateAiReviewForTopics(studentName: String?, topics: List<String>) {
        val cleanTopics = topics.filter { it.isNotBlank() }.distinct().take(3)
        val topicPrompt = if (cleanTopics.isEmpty()) {
            _gameState.value.quizTitle.ifBlank { "Genel Tekrar" }
        } else {
            cleanTopics.joinToString(", ")
        }
        val label = if (!studentName.isNullOrBlank()) "$studentName için tekrar: $topicPrompt" else "Sınıf tekrarı: $topicPrompt"
        exitArena()
        generateQuizWithGemini(
            topic = label,
            questionCount = 5,
            difficulty = "orta",
            timePerQuestion = 20,
        )
        _snackbarMessage.value = "Gemini '$topicPrompt' için tekrar testi hazırlıyor..."
    }

    fun openCombinedTopicReview(
        missedQuestions: List<QuizQuestion>,
        studentName: String = "",
    ) {
        val current = _gameState.value
        val sourceList = missedQuestions.ifEmpty { current.allMissedQuestions }
        val requests = buildWeakTopicRequests(
            missedQuestions = sourceList,
            fallbackCategory = current.quizCategory.ifBlank { current.quizTitle },
            maxTotalQuestions = 15,
        )
        if (requests.isEmpty()) {
            _snackbarMessage.value = "Tekrar edilecek yanlış soru bulunamadı."
            return
        }
        launchTopicReviewRequests(requests = requests, studentName = studentName)
    }

    fun openTopicReview(
        topic: String,
        sourceQuestion: QuizQuestion? = null,
        studentName: String = "",
    ) {
        val current = _gameState.value
        val cleanTopic = topic.trim()
            .ifBlank { sourceQuestion?.topic?.trim().orEmpty() }
            .ifBlank { current.quizCategory.trim() }
            .ifBlank { current.quizTitle.trim() }
            .ifBlank { "Konu Tekrarı" }
        val matchingMissed = current.allMissedQuestions.filter { q ->
            q.topic.trim().ifBlank { current.quizCategory.ifBlank { "Genel Tekrar" } }
                .equals(cleanTopic, ignoreCase = true)
        }
        val combinedMissed = buildList {
            addAll(matchingMissed)
            if (sourceQuestion != null && none { it.question == sourceQuestion.question }) {
                add(sourceQuestion)
            }
        }
        if (combinedMissed.isEmpty()) {
            _snackbarMessage.value = "Bu konu için yanlış soru bulunamadı."
            return
        }
        val requests = buildWeakTopicRequests(
            missedQuestions = combinedMissed.map { q ->
                if (q.topic.isBlank()) q.copy(topic = cleanTopic) else q
            },
            fallbackCategory = cleanTopic,
            maxTotalQuestions = 15,
        )
        launchTopicReviewRequests(requests = requests, studentName = studentName)
    }

    private fun launchTopicReviewRequests(
        requests: List<WeakTopicRequest>,
        studentName: String,
    ) {
        val current = _gameState.value
        val cleanStudent = studentName.trim().let {
            if (isGenericPlayerName(it)) {
                val activeName = if (current.classRelayActive) {
                    current.currentRelayStudent?.name.orEmpty()
                } else {
                    current.studentName
                }
                if (isGenericPlayerName(activeName)) "" else activeName
            } else it
        }

        reviewJob?.cancel()
        _topicReviewState.value = TopicReviewUiState.Loading(
            requests = requests,
            studentName = cleanStudent,
        )
        reviewJob = viewModelScope.launch {
            try {
                val lesson = geminiService.generateCombinedTopicReview(
                    requests = requests,
                    category = current.quizCategory,
                )
                _topicReviewState.value = TopicReviewUiState.Studying(
                    lesson = lesson,
                    requests = requests,
                    studentName = cleanStudent,
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Topic review timed out", e)
                _topicReviewState.value = TopicReviewUiState.Error(
                    requests = requests,
                    message = "İstek zaman aşımına uğradı. Tekrar deneyin.",
                    studentName = cleanStudent,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Topic review generation failed", e)
                _topicReviewState.value = TopicReviewUiState.Error(
                    requests = requests,
                    message = e.localizedMessage ?: "Konu tekrarı hazırlanırken bir hata oluştu.",
                    studentName = cleanStudent,
                )
            }
        }
    }

    fun retryTopicReview() {
        val currentReview = _topicReviewState.value
        if (currentReview is TopicReviewUiState.Error) {
            launchTopicReviewRequests(
                requests = currentReview.requests,
                studentName = currentReview.studentName,
            )
        }
    }

    fun closeTopicReview() {
        reviewJob?.cancel()
        _topicReviewState.value = TopicReviewUiState.Hidden
    }

    fun startFollowUpQuizFromReview() {
        val studying = _topicReviewState.value as? TopicReviewUiState.Studying ?: return
        val followUp = studying.lesson.followUpQuiz
        val name = studying.studentName.trim()
        val currentSession = _gameState.value
        _topicReviewState.value = TopicReviewUiState.Hidden

        if (name.isNotBlank() && !isGenericPlayerName(name)) {
            val matchedStudent = (studentsState.value as? DataUiState.Success)
                ?.data?.firstOrNull { it.name.equals(name, ignoreCase = true) }
            if (matchedStudent != null) {
                _selectedStudent.value = matchedStudent
                startSingleArena(quiz = followUp, student = matchedStudent, mode = ArenaMode.INDIVIDUAL)
            } else {
                startArenaWithCustomName(quiz = followUp, name = name, mode = ArenaMode.INDIVIDUAL)
            }
        } else if (currentSession.classRelayActive && currentSession.relayQueue.size >= 2) {
            startClassRelay(
                quiz = followUp,
                students = currentSession.relayQueue,
                classLabel = currentSession.relayClassLabel,
            )
        } else {
            val fallbackName = _selectedStudent.value?.name?.trim().orEmpty()
            if (!isGenericPlayerName(fallbackName)) {
                startSingleArena(quiz = followUp, student = _selectedStudent.value, mode = ArenaMode.INDIVIDUAL)
            } else {
                _snackbarMessage.value = "Pekiştirme testi hazır — başlamak için öğrenci adını seçin."
            }
        }
    }

    fun practiceMissedQuestionFallback() {
        val errorState = _topicReviewState.value as? TopicReviewUiState.Error ?: return
        val allMissed = errorState.requests.flatMap { it.missedQuestions }.distinctBy { it.question }
        if (allMissed.isEmpty()) return
        val name = errorState.studentName.trim()
        _topicReviewState.value = TopicReviewUiState.Hidden
        val doc = QuizDocument(
            title = "Yanlış Sorular Tekrarı (${allMissed.size} Soru)",
            category = errorState.requests.firstOrNull()?.topic ?: "Tekrar",
            difficulty = "orta",
            timePerQuestion = 25,
            questions = allMissed.shuffled().mapIndexed { idx, q -> q.copy(id = idx + 1) },
        )
        if (!isGenericPlayerName(name)) {
            val matched = (studentsState.value as? DataUiState.Success)
                ?.data?.firstOrNull { it.name.equals(name, ignoreCase = true) }
            if (matched != null) {
                startSingleArena(quiz = doc, student = matched, mode = ArenaMode.INDIVIDUAL)
            } else {
                startArenaWithCustomName(quiz = doc, name = name, mode = ArenaMode.INDIVIDUAL)
            }
        }
    }

    fun exitArena() {
        timerJob?.cancel()
        handoffJob?.cancel()
        reviewJob?.cancel()
        _topicReviewState.value = TopicReviewUiState.Hidden
        _gameState.value = GameSessionState(active = false)
    }

    fun togglePause() {
        val current = _gameState.value
        if (!current.active || current.finished || current.answerRevealed || current.turnHandoffActive) return
        val nextPaused = !current.isPaused
        _gameState.update { it.copy(isPaused = nextPaused) }
        if (nextPaused) {
            timerJob?.cancel()
        } else {
            startCountdown()
        }
    }

    private fun startCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _gameState.value
                if (!current.active || current.finished || current.answerRevealed || current.isPaused) break
                val nextTime = current.timeRemaining - 1
                if (nextTime <= 0) {
                    handleTimeout()
                    break
                } else {
                    if (nextTime <= 5) {
                        SoundEffects.playTick(current.soundEnabled)
                    }
                    _gameState.update { it.copy(timeRemaining = nextTime) }
                }
            }
        }
    }

    private fun updateRelayStatsForAnswer(
        state: GameSessionState,
        question: QuizQuestion,
        correct: Boolean,
        gainedScore: Int,
    ): Map<String, StudentMatchStats> {
        if (!state.classRelayActive) return state.studentStatsMap
        val activeStudent = state.currentRelayStudent ?: return state.studentStatsMap
        val key = studentKey(activeStudent)
        val existing = state.studentStatsMap[key] ?: StudentMatchStats(
            studentId = activeStudent.id,
            studentName = activeStudent.name,
            avatarColor = activeStudent.avatarColor,
            classGroup = activeStudent.classGroup,
        )
        val newStreak = if (correct) existing.currentStreak + 1 else 0
        val newMissed = if (correct) existing.missedQuestions else (existing.missedQuestions + question).distinctBy { it.question }
        val topicName = question.topic.trim().ifBlank { state.quizCategory.ifBlank { "Genel" } }
        val newWeakTopics = if (correct) existing.weakTopics else (existing.weakTopics + topicName).distinct()
        val updated = existing.copy(
            answeredCount = existing.answeredCount + 1,
            correctCount = existing.correctCount + if (correct) 1 else 0,
            wrongCount = existing.wrongCount + if (correct) 0 else 1,
            score = existing.score + gainedScore,
            currentStreak = newStreak,
            maxStreak = maxOf(existing.maxStreak, newStreak),
            missedQuestions = newMissed,
            weakTopics = newWeakTopics,
        )
        return state.studentStatsMap + (key to updated)
    }

    private fun handleTimeout() {
        val wasShielded = _gameState.value.turnShieldActive
        if (wasShielded) {
            SoundEffects.playJoker(_soundEnabled.value)
        } else {
            SoundEffects.playWrong(_soundEnabled.value)
        }
        _gameState.update { s ->
            val q = s.currentQuestion
            val updatedStats = if (q != null) updateRelayStatsForAnswer(s, q, correct = false, gainedScore = 0) else s.studentStatsMap
            val updatedMissed = if (q != null) (s.missedQuestions + q).distinctBy { it.question } else s.missedQuestions
            val newLives = if (s.turnShieldActive) s.lives else (s.lives - 1).coerceAtLeast(0)
            s.copy(
                timeRemaining = 0,
                lives = newLives,
                streak = 0,
                classHeat = 0,
                answerRevealed = true,
                lastAnswerCorrect = false,
                timedOut = true,
                isPaused = false,
                lastScoreDelta = 0,
                turnShieldActive = false,
                shieldSavedLife = s.turnShieldActive,
                lifeLostPulse = if (s.turnShieldActive) s.lifeLostPulse else s.lifeLostPulse + 1,
                studentStatsMap = updatedStats,
                missedQuestions = updatedMissed,
            )
        }
    }

    fun submitAnswer(optionIndex: Int) {
        val current = _gameState.value
        if (!current.active || current.finished || current.answerRevealed || current.turnHandoffActive) return
        if (optionIndex in current.eliminatedOptions) return
        val q = current.currentQuestion ?: return
        timerJob?.cancel()

        val isCorrect = optionIndex == q.correctIndex
        if (isCorrect) {
            val newStreak = current.streak + 1
            val multiplier = newStreak.coerceAtMost(4)
            val goldMultiplier = if (current.isGoldQuestion) 2 else 1
            val surpriseMultiplier = if (current.activeSurpriseBonus?.type == SurpriseBonusType.DOUBLE_POINTS) 2 else 1
            val gain = (100 + current.timeRemaining * 5) * multiplier * goldMultiplier * surpriseMultiplier

            var nextHeat = current.classHeat
            var nextLives = current.lives
            var heatPulse = current.heatBonusPulse
            if (current.settings.classHeatEnabled) {
                nextHeat = current.classHeat + 1
                if (nextHeat >= 3) {
                    nextHeat = 0
                    if (nextLives < current.maxLives) {
                        nextLives += 1
                    }
                    heatPulse += 1
                    SoundEffects.playVictory(current.soundEnabled)
                } else {
                    SoundEffects.playCorrect(current.soundEnabled)
                }
            } else {
                nextHeat = 0
                SoundEffects.playCorrect(current.soundEnabled)
            }

            _gameState.update { s ->
                val updatedStats = updateRelayStatsForAnswer(s, q, correct = true, gainedScore = gain)
                s.copy(
                    selectedOption = optionIndex,
                    answerRevealed = true,
                    lastAnswerCorrect = true,
                    timedOut = false,
                    isPaused = false,
                    streak = newStreak,
                    maxStreak = maxOf(s.maxStreak, newStreak),
                    correctCount = s.correctCount + 1,
                    score = s.score + gain,
                    lives = nextLives,
                    classHeat = nextHeat,
                    heatBonusPulse = heatPulse,
                    lastScoreDelta = gain,
                    turnShieldActive = false,
                    shieldSavedLife = false,
                    studentStatsMap = updatedStats,
                )
            }
        } else {
            val shielded = current.turnShieldActive
            if (shielded) {
                SoundEffects.playJoker(current.soundEnabled)
            } else {
                SoundEffects.playWrong(current.soundEnabled)
            }
            val newLives = if (shielded) current.lives else (current.lives - 1).coerceAtLeast(0)
            _gameState.update { s ->
                val updatedStats = updateRelayStatsForAnswer(s, q, correct = false, gainedScore = 0)
                val updatedMissed = (s.missedQuestions + q).distinctBy { it.question }
                s.copy(
                    selectedOption = optionIndex,
                    answerRevealed = true,
                    lastAnswerCorrect = false,
                    timedOut = false,
                    isPaused = false,
                    streak = 0,
                    classHeat = 0,
                    lives = newLives,
                    lastScoreDelta = 0,
                    turnShieldActive = false,
                    shieldSavedLife = shielded,
                    lifeLostPulse = if (shielded) s.lifeLostPulse else s.lifeLostPulse + 1,
                    studentStatsMap = updatedStats,
                    missedQuestions = updatedMissed,
                )
            }
        }
    }

    fun useFiftyFifty() {
        val current = _gameState.value
        if (!current.settings.jokerFiftyFiftyEnabled) return
        if (current.fiftyFiftyUsed || current.answerRevealed || current.finished || current.isPaused || current.turnHandoffActive) return
        val q = current.currentQuestion ?: return
        val wrongIndices = q.options.indices.filter { it != q.correctIndex }.shuffled().take(2).toSet()
        SoundEffects.playJoker(current.soundEnabled)
        _gameState.update {
            it.copy(fiftyFiftyUsed = true, eliminatedOptions = wrongIndices)
        }
    }

    fun useExtraTime() {
        val current = _gameState.value
        if (!current.settings.jokerExtraTimeEnabled) return
        if (current.extraTimeUsed || current.answerRevealed || current.finished || current.isPaused || current.turnHandoffActive) return
        SoundEffects.playJoker(current.soundEnabled)
        _gameState.update {
            it.copy(extraTimeUsed = true, timeRemaining = it.timeRemaining + 15)
        }
    }

    fun useHint() {
        val current = _gameState.value
        if (!current.settings.jokerHintEnabled) return
        if (current.hintUsed || current.answerRevealed || current.finished || current.isPaused || current.turnHandoffActive) return
        val q = current.currentQuestion ?: return
        val correctText = q.options.getOrNull(q.correctIndex).orEmpty()
        val rawHint = q.explanation.trim().ifBlank {
            "Doğru şık diğerlerinden belirgin şekilde ayrılıyor; sorudaki anahtar kelimeye odaklan!"
        }
        val masked = if (correctText.length >= 3) {
            rawHint.replace(Regex(Regex.escape(correctText), RegexOption.IGNORE_CASE), "___")
        } else {
            rawHint
        }
        val shortHint = masked.split(Regex("[.!?]")).firstOrNull { it.isNotBlank() }?.trim() ?: masked
        SoundEffects.playJoker(current.soundEnabled)
        _gameState.update {
            it.copy(hintUsed = true, hintText = "$shortHint.")
        }
    }

    fun useSkip() {
        val current = _gameState.value
        if (!current.settings.jokerSkipEnabled) return
        if (current.skipUsed || current.answerRevealed || current.finished || current.isPaused || current.turnHandoffActive) return
        timerJob?.cancel()
        SoundEffects.playJoker(current.soundEnabled)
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
            handoffJob?.cancel()
            val won = !outOfLives && (lastQuestion || fromSkip)
            if (won) SoundEffects.playVictory(current.soundEnabled)
            _gameState.update {
                it.copy(
                    finished = true,
                    wonAllQuestions = won,
                    answerRevealed = false,
                    isPaused = false,
                    turnHandoffActive = false,
                    activeSurpriseBonus = null,
                    turnShieldActive = false,
                    showConfetti = it.settings.confettiEnabled && (won || (it.classRelayActive && it.correctCount > 0)),
                )
            }
            persistMatchResult(_gameState.value)
        } else {
            val nextIdx = current.currentIndex + 1
            var nextQueue = current.relayQueue
            var nextCursor = current.relayCursor
            var nextRound = current.relayRound
            var nextStudentId = current.studentId
            var nextStudentName = current.studentName
            val nextIsGold = current.settings.goldQuestionsEnabled && isGoldIndex(nextIdx, current.questions.size)

            if (current.classRelayActive && current.relayQueue.isNotEmpty()) {
                val rawNext = current.relayCursor + 1
                if (rawNext >= current.relayQueue.size) {
                    val lastStudentId = current.relayQueue.lastOrNull()?.id
                    nextQueue = buildFairShuffledQueue(current.relayQueue, avoidFirstId = lastStudentId)
                    nextCursor = 0
                    nextRound = current.relayRound + 1
                } else {
                    nextCursor = rawNext
                }
                val active = nextQueue.getOrNull(nextCursor)
                if (active != null) {
                    nextStudentId = active.id
                    nextStudentName = active.name
                }
            }

            val nextBonus = if (current.classRelayActive && current.settings.surpriseBonusesEnabled) {
                rollSurpriseBonus(current.lives, current.maxLives, nextIsGold)
            } else null

            val shouldShowHandoff = current.classRelayActive && current.settings.turnHandoffEnabled
            _gameState.update {
                it.copy(
                    currentIndex = nextIdx,
                    selectedOption = null,
                    answerRevealed = false,
                    lastAnswerCorrect = false,
                    timedOut = false,
                    isPaused = false,
                    hintText = null,
                    eliminatedOptions = emptySet(),
                    timeRemaining = it.timePerQuestion,
                    lastScoreDelta = 0,
                    relayQueue = nextQueue,
                    relayCursor = nextCursor,
                    relayRound = nextRound,
                    studentId = nextStudentId,
                    studentName = nextStudentName,
                    isGoldQuestion = nextIsGold,
                    turnHandoffActive = shouldShowHandoff,
                    turnHandoffSeconds = if (shouldShowHandoff) 3 else 0,
                    activeSurpriseBonus = nextBonus,
                    turnShieldActive = false,
                    shieldSavedLife = false,
                )
            }
            if (shouldShowHandoff) {
                startTurnHandoff()
            } else if (current.classRelayActive && nextBonus != null) {
                finishTurnHandoffAndStartQuestion()
            } else {
                startCountdown()
            }
        }
    }

    private fun persistMatchResult(session: GameSessionState) {
        if (session.savedToCloud) return
        viewModelScope.launch {
            var anySaved = false
            if (session.classRelayActive) {
                val activeStats = session.studentStatsMap.values.filter { it.answeredCount > 0 }
                val groupPrefix = session.relayClassLabel.trim().ifBlank {
                    val groups = session.relayQueue.map { it.classGroup.trim() }.filter { it.isNotBlank() }.distinct()
                    if (groups.size == 1) groups.first() else "Sınıf"
                }
                val participantSource = activeStats.ifEmpty { session.studentStatsMap.values.toList() }
                val participantNames = participantSource
                    .map { it.studentName.trim() }
                    .filter { !isGenericPlayerName(it) }
                    .distinct()
                val namesText = if (participantNames.isNotEmpty()) {
                    val head = participantNames.take(4).joinToString(", ")
                    if (participantNames.size > 4) "$head +${participantNames.size - 4}" else head
                } else ""
                val classRecordName = if (namesText.isNotBlank()) {
                    "$groupPrefix • $namesText".take(80)
                } else {
                    groupPrefix.take(80)
                }
                repository.saveMatch(
                    quizTitle = session.quizTitle,
                    studentName = classRecordName,
                    score = session.score,
                    correctCount = session.correctCount,
                    totalQuestions = session.questions.size.coerceAtLeast(1),
                    livesRemaining = session.lives.coerceIn(0, 3),
                    maxStreak = session.maxStreak,
                    mode = ArenaMode.CLASSROOM,
                ).onSuccess { anySaved = true }

                activeStats.forEach { stats ->
                    val cleanStudentName = stats.studentName.trim()
                    if (!isGenericPlayerName(cleanStudentName)) {
                        repository.saveMatch(
                            quizTitle = session.quizTitle,
                            studentName = cleanStudentName,
                            score = stats.score,
                            correctCount = stats.correctCount,
                            totalQuestions = stats.answeredCount.coerceAtLeast(1),
                            livesRemaining = session.lives.coerceIn(0, 3),
                            maxStreak = stats.maxStreak,
                            mode = ArenaMode.INDIVIDUAL,
                        ).onSuccess { anySaved = true }
                    }
                }
            } else {
                val cleanName = session.studentName.trim()
                if (!isGenericPlayerName(cleanName)) {
                    repository.saveMatch(
                        quizTitle = session.quizTitle,
                        studentName = cleanName,
                        score = session.score,
                        correctCount = session.correctCount,
                        totalQuestions = session.questions.size.coerceAtLeast(1),
                        livesRemaining = session.lives.coerceIn(0, 3),
                        maxStreak = session.maxStreak,
                        mode = session.mode,
                    ).onSuccess { anySaved = true }
                }
            }

            if (anySaved) {
                _gameState.update { it.copy(savedToCloud = true) }
            }

            val allRoster = (studentsState.value as? DataUiState.Success)?.data.orEmpty()
            if (session.classRelayActive) {
                session.studentStatsMap.values.forEach { stats ->
                    if (stats.answeredCount > 0) {
                        val student = allRoster.firstOrNull { it.id == stats.studentId }
                        if (student != null) {
                            repository.incrementStudentCall(student)
                            if (stats.score > 0) {
                                repository.recordStudentScore(student, stats.score)
                            }
                        }
                    }
                }
            } else {
                val targetId = session.studentId
                if (targetId != null) {
                    val student = allRoster.firstOrNull { it.id == targetId }
                    if (student != null && session.score > 0) {
                        repository.recordStudentScore(student, session.score)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        handoffJob?.cancel()
        aiJob?.cancel()
        reviewJob?.cancel()
        super.onCleared()
    }
}
