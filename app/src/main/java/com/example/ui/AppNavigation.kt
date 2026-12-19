package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import com.example.data.ArenaRepository
import com.example.data.DataUiState
import com.example.ui.auth.signOutUser
import com.example.ui.screens.ArenaGameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HtmlPreviewScreen
import com.example.ui.screens.JsonLabScreen
import com.example.ui.screens.StudentCallerScreen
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
    val selectedStudent by viewModel.selectedStudent.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val aiGenState by viewModel.aiGenState.collectAsStateWithLifecycle()
    val editorText by viewModel.jsonEditorText.collectAsStateWithLifecycle()
    val validation by viewModel.jsonValidation.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val htmlPreviewQuiz by viewModel.htmlPreviewQuiz.collectAsStateWithLifecycle()
    val generatedTeams by viewModel.generatedTeams.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val accents = LocalArenaAccents.current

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

    // Fullscreen overlay: 3-Life Quiz Competition
    if (gameState.active) {
        ArenaGameScreen(
            state = gameState,
            onSubmitAnswer = viewModel::submitAnswer,
            onUseFiftyFifty = viewModel::useFiftyFifty,
            onUseExtraTime = viewModel::useExtraTime,
            onUseSkip = viewModel::useSkip,
            onNextQuestion = viewModel::nextQuestion,
            onRetry = {
                viewModel.startArena(
                    quiz = selectedQuiz,
                    student = selectedStudent,
                    mode = selectedMode,
                )
            },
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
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
                        modifier = Modifier.fillMaxHeight(),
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
                                modifier = Modifier.testTag("rail_tab_${tab.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        AppTab.HOME -> HomeScreen(
                            userEmail = userEmail,
                            selectedQuiz = selectedQuiz,
                            selectedStudent = selectedStudent,
                            selectedMode = selectedMode,
                            quizzesState = quizzesState,
                            studentsState = studentsState,
                            matchesState = matchesState,
                            onModeSelected = viewModel::selectMode,
                            onStartArena = {
                                viewModel.startArena(selectedQuiz, selectedStudent, selectedMode)
                            },
                            onOpenJsonLab = { currentTab = AppTab.JSON_LAB },
                            onOpenCaller = { currentTab = AppTab.CALLER },
                            onSelectBuiltInQuiz = viewModel::selectQuiz,
                            onPlayBuiltInQuiz = { quiz ->
                                viewModel.startArena(quiz, selectedStudent, selectedMode)
                            },
                            onPlaySavedQuiz = { pack ->
                                if (viewModel.selectQuizPack(pack)) {
                                    viewModel.startArena(
                                        quiz = viewModel.selectedQuiz.value,
                                        student = selectedStudent,
                                        mode = selectedMode,
                                    )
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
                            onAddStudent = viewModel::addStudent,
                            onAddBulk = viewModel::addStudentsBulk,
                            onMarkCalled = viewModel::markStudentCalled,
                            onDeleteStudent = viewModel::deleteStudent,
                            onPickFairNext = viewModel::pickFairNextStudent,
                            onBuildTeams = viewModel::buildBalancedTeams,
                            onStartArenaWithStudent = { student ->
                                viewModel.selectStudent(student)
                                viewModel.startArena(selectedQuiz, student, selectedMode)
                            },
                        )

                        AppTab.JSON_LAB -> JsonLabScreen(
                            aiGenState = aiGenState,
                            editorText = editorText,
                            validation = validation,
                            onEditorTextChange = viewModel::updateJsonEditor,
                            onFormatJson = viewModel::formatEditorJson,
                            onSaveToCloud = { viewModel.saveEditorQuizToCloud("import") },
                            onGenerateWithGemini = viewModel::generateQuizWithGemini,
                            onLoadTemplate = viewModel::loadTemplateIntoEditor,
                            onPlayQuiz = { quiz ->
                                viewModel.startArena(quiz, selectedStudent, selectedMode)
                            },
                            onPreviewHtml = viewModel::openHtmlPreview,
                            onCopyFeedback = viewModel::showMessage,
                        )

                        AppTab.TUTORIALS -> TutorialScreen(
                            onCopyFeedback = viewModel::showMessage,
                            onRunFixedQuiz = { quiz ->
                                viewModel.startArena(quiz, selectedStudent, selectedMode)
                            },
                        )
                    }
                }
            }
        }
    }
}
