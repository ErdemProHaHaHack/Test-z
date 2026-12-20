package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ArenaMode
import com.example.data.ArenaRepository
import com.example.data.DataUiState
import com.example.data.QuizDocument
import com.example.data.TopicReviewUiState
import com.example.ui.auth.signOutUser
import com.example.ui.components.ClassGroupPickerDialog
import com.example.ui.components.StudentPickerDialog
import com.example.ui.screens.ArenaGameScreen
import com.example.ui.screens.ArenaSettingsSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HtmlPreviewScreen
import com.example.ui.screens.JsonLabScreen
import com.example.ui.screens.StudentCallerScreen
import com.example.ui.screens.TopicReviewOverlay
import com.example.ui.screens.TutorialScreen
import com.example.ui.theme.LocalArenaAccents
import com.example.ui.viewmodel.ArenaViewModel

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Arena", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    CALLER("caller", "Öğrenci", Icons.Filled.Groups, Icons.Outlined.Groups),
    JSON_LAB("json_lab", "JSON Lab", Icons.Filled.Code, Icons.Outlined.Code),
    TUTORIALS("tutorials", "Rehber", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
}

@Composable
fun MainAppScaffold(
    currentUserId: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ArenaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                ArenaViewModel(
                    userId = currentUserId,
                    repository = ArenaRepository(context.applicationContext),
                )
            }
        }
    )

    val quizzesState by viewModel.quizzesState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val selectedQuiz by viewModel.selectedQuiz.collectAsStateWithLifecycle()
    val selectedQuizPackId by viewModel.selectedQuizPackId.collectAsStateWithLifecycle()
    val selectedStudent by viewModel.selectedStudent.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val aiGenState by viewModel.aiGenState.collectAsStateWithLifecycle()
    val editorText by viewModel.jsonEditorText.collectAsStateWithLifecycle()
    val validation by viewModel.jsonValidation.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val htmlPreviewQuiz by viewModel.htmlPreviewQuiz.collectAsStateWithLifecycle()
    val generatedTeams by viewModel.generatedTeams.collectAsStateWithLifecycle()
    val teamScores by viewModel.teamScores.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val shuffleQuestions by viewModel.shuffleQuestions.collectAsStateWithLifecycle()
    val startingLives by viewModel.startingLives.collectAsStateWithLifecycle()
    val arenaSettings by viewModel.arenaSettings.collectAsStateWithLifecycle()
    val topicReviewState by viewModel.topicReviewState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var pendingLaunchQuiz by remember { mutableStateOf<QuizDocument?>(null) }
    var showStudentPicker by remember { mutableStateOf(false) }
    var showClassPicker by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val accents = LocalArenaAccents.current
    val allStudents = (studentsState as? DataUiState.Success)?.data.orEmpty()

    fun launchWithPicker(quiz: QuizDocument?) {
        if (quiz == null) {
            viewModel.showMessage("Önce bir test seçin veya JSON Lab'de yeni test oluşturun.")
            return
        }
        pendingLaunchQuiz = quiz
        if (selectedMode == ArenaMode.CLASSROOM) {
            showClassPicker = true
        } else {
            showStudentPicker = true
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Sub-tab back navigation returns cleanly to Home tab
    if (currentTab != AppTab.HOME && !gameState.active && htmlPreviewQuiz == null) {
        BackHandler { currentTab = AppTab.HOME }
    }

    // Fullscreen overlay: Topic Review Lesson + Follow-up Quiz
    if (topicReviewState !is TopicReviewUiState.Hidden) {
        val hasFallbackQuestion = (topicReviewState as? TopicReviewUiState.Error)
            ?.requests?.any { it.missedQuestions.isNotEmpty() } == true
        TopicReviewOverlay(
            uiState = topicReviewState,
            onStartFollowUpQuiz = viewModel::startFollowUpQuizFromReview,
            onRetry = viewModel::retryTopicReview,
            onPracticeMissedOnly = if (hasFallbackQuestion) viewModel::practiceMissedQuestionFallback else null,
            onClose = viewModel::closeTopicReview,
        )
        return
    }

    // Fullscreen overlay: 3-Life Quiz Competition
    if (gameState.active) {
        ArenaGameScreen(
            state = gameState,
            onSubmitAnswer = viewModel::submitAnswer,
            onUseFiftyFifty = viewModel::useFiftyFifty,
            onUseExtraTime = viewModel::useExtraTime,
            onUseHint = viewModel::useHint,
            onUseSkip = viewModel::useSkip,
            onTogglePause = viewModel::togglePause,
            onToggleSound = viewModel::toggleSound,
            onNextQuestion = viewModel::nextQuestion,
            onRetry = {
                if (gameState.classRelayActive && gameState.relayQueue.size >= 2) {
                    viewModel.startClassRelay(
                        quiz = selectedQuiz,
                        students = gameState.relayQueue,
                        classLabel = gameState.relayClassLabel,
                    )
                } else if (selectedStudent != null) {
                    viewModel.startArena(
                        quiz = selectedQuiz,
                        student = selectedStudent,
                        mode = selectedMode,
                    )
                } else if (gameState.studentName.isNotBlank()) {
                    viewModel.startArenaWithCustomName(
                        quiz = selectedQuiz,
                        name = gameState.studentName,
                        mode = selectedMode,
                    )
                } else {
                    launchWithPicker(selectedQuiz)
                }
            },
            onSkipTurnHandoff = viewModel::skipTurnHandoff,
            onStartStudentReviewQuiz = viewModel::startStudentReviewQuiz,
            onStartClassReviewQuiz = viewModel::startClassReviewQuiz,
            onSaveClassReviewQuiz = {
                val missed = gameState.allMissedQuestions
                val topTopic = gameState.topWeakTopics.firstOrNull()?.first
                    ?: gameState.quizCategory.ifBlank { "Tekrar" }
                viewModel.saveReviewQuizToCloud(
                    title = "Sınıf Tekrar Testi (${missed.size} Soru)",
                    questions = missed,
                    category = topTopic,
                )
            },
            onGenerateAiReview = { studentName, topics ->
                viewModel.generateAiReviewForTopics(studentName, topics)
                currentTab = AppTab.JSON_LAB
            },
            onOpenTopicReview = viewModel::openTopicReview,
            onOpenCombinedTopicReview = viewModel::openCombinedTopicReview,
            onExit = viewModel::exitArena,
        )
        return
    }

    // Fullscreen overlay: Standalone HTML Live Preview & Share
    val previewQuiz = htmlPreviewQuiz
    if (previewQuiz != null) {
        val students = (studentsState as? DataUiState.Success)?.data.orEmpty()
        HtmlPreviewScreen(
            quiz = previewQuiz,
            students = students,
            onShareFeedback = viewModel::showMessage,
            onClose = viewModel::closeHtmlPreview,
        )
        return
    }

    if (showSettingsSheet) {
        ArenaSettingsSheet(
            settings = arenaSettings,
            shuffleQuestions = shuffleQuestions,
            soundEnabled = soundEnabled,
            onUpdateSettings = viewModel::updateArenaSettings,
            onSetAllJokers = viewModel::setAllJokersEnabled,
            onSetAllFeatures = viewModel::setAllFeaturesEnabled,
            onToggleShuffle = viewModel::toggleShuffleQuestions,
            onToggleSound = viewModel::toggleSound,
            onDismiss = { showSettingsSheet = false },
        )
        return
    }

    if (showStudentPicker) {
        StudentPickerDialog(
            students = allStudents,
            onDismiss = {
                showStudentPicker = false
                pendingLaunchQuiz = null
            },
            onSelectStudent = { student ->
                val quizToRun = pendingLaunchQuiz ?: selectedQuiz
                showStudentPicker = false
                pendingLaunchQuiz = null
                viewModel.selectStudent(student)
                viewModel.startArena(
                    quiz = quizToRun,
                    student = student,
                    mode = if (selectedMode == ArenaMode.CLASSROOM) ArenaMode.INDIVIDUAL else selectedMode,
                )
            },
            onStartWithCustomName = { customName ->
                val quizToRun = pendingLaunchQuiz ?: selectedQuiz
                showStudentPicker = false
                pendingLaunchQuiz = null
                viewModel.startArenaWithCustomName(
                    quiz = quizToRun,
                    name = customName,
                    mode = selectedMode,
                )
            },
            onOpenCaller = {
                showStudentPicker = false
                pendingLaunchQuiz = null
                currentTab = AppTab.CALLER
            },
        )
    }

    if (showClassPicker) {
        ClassGroupPickerDialog(
            students = allStudents,
            onDismiss = {
                showClassPicker = false
                pendingLaunchQuiz = null
            },
            onSelectClass = { classLabel, roster ->
                val quizToRun = pendingLaunchQuiz ?: selectedQuiz
                showClassPicker = false
                pendingLaunchQuiz = null
                viewModel.startClassRelay(
                    quiz = quizToRun,
                    students = roster,
                    classLabel = classLabel,
                )
            },
            onOpenCaller = {
                showClassPicker = false
                pendingLaunchQuiz = null
                currentTab = AppTab.CALLER
            },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = NavigationBarDefaults.windowInsets,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accents.cyan,
                                    selectedTextColor = accents.cyan,
                                    indicatorColor = accents.cyanSoft,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Vertical + WindowInsetsSides.Start
                        ),
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = accents.cyan,
                                        selectedTextColor = accents.cyan,
                                        indicatorColor = accents.cyanSoft,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("rail_tab_${tab.route}"),
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            if (useRail) {
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Vertical + WindowInsetsSides.End
                                )
                            } else {
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                )
                            }
                        ),
                ) {
                    when (currentTab) {
                        AppTab.HOME -> HomeScreen(
                            userEmail = userEmail,
                            selectedQuiz = selectedQuiz,
                            selectedQuizPackId = selectedQuizPackId,
                            selectedStudent = selectedStudent,
                            selectedMode = selectedMode,
                            soundEnabled = soundEnabled,
                            shuffleQuestions = shuffleQuestions,
                            startingLives = startingLives,
                            arenaSettings = arenaSettings,
                            quizzesState = quizzesState,
                            studentsState = studentsState,
                            matchesState = matchesState,
                            onModeSelected = viewModel::selectMode,
                            onToggleSound = viewModel::toggleSound,
                            onToggleShuffle = viewModel::toggleShuffleQuestions,
                            onSelectStartingLives = viewModel::selectStartingLives,
                            onUpdateSettings = viewModel::updateArenaSettings,
                            onSetAllJokers = viewModel::setAllJokersEnabled,
                            onSetAllFeatures = viewModel::setAllFeaturesEnabled,
                            onOpenSettings = { showSettingsSheet = true },
                            onStartArena = {
                                launchWithPicker(selectedQuiz)
                            },
                            onOpenJsonLab = { currentTab = AppTab.JSON_LAB },
                            onOpenCaller = { currentTab = AppTab.CALLER },
                            onSelectSavedQuiz = { pack ->
                                viewModel.selectQuizPack(pack, announce = true)
                            },
                            onPreviewSavedQuizHtml = { pack ->
                                if (viewModel.selectQuizPack(pack)) {
                                    viewModel.selectedQuiz.value?.let(viewModel::openHtmlPreview)
                                }
                            },
                            onDeleteSavedQuiz = viewModel::deleteQuizPack,
                            onPreviewHtml = viewModel::openHtmlPreview,
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            },
                        )

                        AppTab.CALLER -> StudentCallerScreen(
                            studentsState = studentsState,
                            selectedStudent = selectedStudent,
                            generatedTeams = generatedTeams,
                            teamScores = teamScores,
                            soundEnabled = soundEnabled,
                            shuffleQuestions = shuffleQuestions,
                            arenaSettings = arenaSettings,
                            onAddStudent = viewModel::addStudent,
                            onAddBulk = viewModel::addStudentsBulk,
                            onMarkCalled = viewModel::markStudentCalled,
                            onDeleteStudent = viewModel::deleteStudent,
                            onPickFairNext = viewModel::pickFairNextStudent,
                            onBuildTeams = viewModel::buildBalancedTeams,
                            onAdjustTeamScore = viewModel::adjustTeamScore,
                            onResetTeamScores = viewModel::resetTeamScores,
                            onStartArenaWithStudent = { student ->
                                viewModel.selectStudent(student)
                                viewModel.startArena(selectedQuiz, student, selectedMode)
                            },
                            onStartClassRelay = { roster, classLabel ->
                                viewModel.startClassRelay(selectedQuiz, roster, classLabel)
                            },
                            onOpenClassPicker = {
                                if (selectedQuiz == null) {
                                    viewModel.showMessage("Önce bir test seçin veya JSON Lab'de yeni test oluşturun.")
                                } else {
                                    pendingLaunchQuiz = selectedQuiz
                                    showClassPicker = true
                                }
                            },
                            onUpdateSettings = viewModel::updateArenaSettings,
                            onSetAllJokers = viewModel::setAllJokersEnabled,
                            onSetAllFeatures = viewModel::setAllFeaturesEnabled,
                            onToggleShuffle = viewModel::toggleShuffleQuestions,
                            onToggleSound = viewModel::toggleSound,
                            onOpenSettings = { showSettingsSheet = true },
                        )

                        AppTab.JSON_LAB -> JsonLabScreen(
                            aiGenState = aiGenState,
                            editorText = editorText,
                            validation = validation,
                            onEditorTextChange = viewModel::updateJsonEditor,
                            onFormatJson = viewModel::formatEditorJson,
                            onSaveToCloud = { viewModel.saveEditorQuizToCloud("import") },
                            onGenerateWithGemini = viewModel::generateQuizWithGemini,
                            onGenerateFromPhoto = { uri, topic, count, diff, time ->
                                viewModel.generateQuizFromPhoto(context, uri, topic, count, diff, time)
                            },
                            onPlayQuiz = { quiz ->
                                launchWithPicker(quiz)
                            },
                            onPreviewHtml = viewModel::openHtmlPreview,
                            onCopyFeedback = viewModel::showMessage,
                        )

                        AppTab.TUTORIALS -> TutorialScreen(
                            onCopyFeedback = viewModel::showMessage,
                            onRunFixedQuiz = { quiz ->
                                launchWithPicker(quiz)
                            },
                        )
                    }
                }
            }
        }
    }
}
