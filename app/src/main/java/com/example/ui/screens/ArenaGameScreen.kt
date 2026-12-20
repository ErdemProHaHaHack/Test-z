package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Filter2
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.GameSessionState
import com.example.data.QuizQuestion
import com.example.data.StudentMatchStats
import com.example.data.buildWeakTopicRequests
import com.example.ui.components.HeartsBar
import com.example.ui.theme.LocalArenaAccents
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val OptionLetters = listOf("A", "B", "C", "D", "E", "F")

@Composable
fun ArenaGameScreen(
    state: GameSessionState,
    onSubmitAnswer: (Int) -> Unit,
    onUseFiftyFifty: () -> Unit,
    onUseExtraTime: () -> Unit,
    onUseHint: () -> Unit,
    onUseSkip: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onNextQuestion: () -> Unit,
    onRetry: () -> Unit,
    onSkipTurnHandoff: () -> Unit,
    onStartStudentReviewQuiz: (StudentMatchStats) -> Unit,
    onStartClassReviewQuiz: () -> Unit,
    onSaveClassReviewQuiz: () -> Unit,
    onGenerateAiReview: (studentName: String?, topics: List<String>) -> Unit,
    onOpenTopicReview: (topic: String, sourceQuestion: QuizQuestion?, studentName: String) -> Unit,
    onOpenCombinedTopicReview: (missedQuestions: List<QuizQuestion>, studentName: String) -> Unit,
    onExit: () -> Unit,
) {
    BackHandler {
        if (state.isPaused) onTogglePause() else onExit()
    }

    val accents = LocalArenaAccents.current
    val haptic = LocalHapticFeedback.current
    val shakeOffset = remember { Animatable(0f) }
    var showHeatBonus by remember { mutableStateOf(false) }

    LaunchedEffect(state.lifeLostPulse) {
        if (state.lifeLostPulse > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(45))
            }
        }
    }

    LaunchedEffect(state.heatBonusPulse) {
        if (state.heatBonusPulse > 0) {
            showHeatBonus = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(2400L)
            showHeatBonus = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        Color(0xFF131A35),
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (state.finished) {
            Box(modifier = Modifier.fillMaxSize()) {
                ArenaFinishView(
                    state = state,
                    onRetry = onRetry,
                    onStartStudentReviewQuiz = onStartStudentReviewQuiz,
                    onStartClassReviewQuiz = onStartClassReviewQuiz,
                    onSaveClassReviewQuiz = onSaveClassReviewQuiz,
                    onGenerateAiReview = onGenerateAiReview,
                    onOpenTopicReview = onOpenTopicReview,
                    onOpenCombinedTopicReview = onOpenCombinedTopicReview,
                    onExit = onExit,
                )
                if (state.showConfetti && state.settings.confettiEnabled) {
                    ConfettiCelebrationOverlay(modifier = Modifier.fillMaxSize())
                }
            }
        } else {
            val question = state.currentQuestion ?: return@Box
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            ) {
                val isLandscape = maxWidth >= 600.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Shared Top HUD
                    ArenaHudBar(
                        state = state,
                        onTogglePause = onTogglePause,
                        onToggleSound = onToggleSound,
                        onExit = onExit,
                        modifier = Modifier.widthIn(max = if (isLandscape) 1040.dp else 680.dp),
                    )

                    Spacer(Modifier.height(8.dp))

                    ArenaProgressHeader(
                        state = state,
                        modifier = Modifier.widthIn(max = if (isLandscape) 1040.dp else 680.dp),
                    )

                    val relayCurrent = state.currentRelayStudent
                    if (state.classRelayActive && relayCurrent != null) {
                        Spacer(Modifier.height(8.dp))
                        ClassRelayTurnBanner(
                            currentStudent = relayCurrent,
                            nextStudent = state.nextRelayStudent,
                            round = state.relayRound,
                            modifier = Modifier.widthIn(max = if (isLandscape) 1040.dp else 680.dp),
                        )
                    }

                    val activeBonus = state.activeSurpriseBonus
                    if (activeBonus != null && !state.turnHandoffActive) {
                        Spacer(Modifier.height(6.dp))
                        SurpriseBonusBanner(
                            bonus = activeBonus,
                            modifier = Modifier.widthIn(max = if (isLandscape) 1040.dp else 680.dp),
                        )
                    }

                    HeatBonusToast(
                        visible = showHeatBonus,
                        lives = state.lives,
                        maxLives = state.maxLives,
                        modifier = Modifier
                            .widthIn(max = if (isLandscape) 1040.dp else 680.dp)
                            .padding(top = 6.dp),
                    )

                    Spacer(Modifier.height(10.dp))

                    if (isLandscape) {
                        // Two-column game-show stage for landscape phones & tablets
                        Row(
                            modifier = Modifier
                                .widthIn(max = 1040.dp)
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                QuestionStageCard(
                                    question = question,
                                    timeRemaining = state.timeRemaining,
                                    totalTime = state.timePerQuestion,
                                    isGoldQuestion = state.isGoldQuestion,
                                    compact = true,
                                )
                                HintBanner(hintText = state.hintText)
                                LifelinesRow(
                                    state = state,
                                    onUseFiftyFifty = onUseFiftyFifty,
                                    onUseExtraTime = onUseExtraTime,
                                    onUseHint = onUseHint,
                                    onUseSkip = onUseSkip,
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AnswerOptionsList(
                                    question = question,
                                    state = state,
                                    onSubmitAnswer = onSubmitAnswer,
                                )
                                AnswerFeedbackSection(
                                    question = question,
                                    state = state,
                                    onOpenTopicReview = onOpenTopicReview,
                                    onNextQuestion = onNextQuestion,
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    } else {
                        // Portrait vertical stack
                        Column(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            QuestionStageCard(
                                question = question,
                                timeRemaining = state.timeRemaining,
                                totalTime = state.timePerQuestion,
                                isGoldQuestion = state.isGoldQuestion,
                                compact = false,
                            )
                            Spacer(Modifier.height(12.dp))
                            HintBanner(hintText = state.hintText)
                            Spacer(Modifier.height(6.dp))
                            AnswerOptionsList(
                                question = question,
                                state = state,
                                onSubmitAnswer = onSubmitAnswer,
                            )
                            Spacer(Modifier.height(14.dp))
                            LifelinesRow(
                                state = state,
                                onUseFiftyFifty = onUseFiftyFifty,
                                onUseExtraTime = onUseExtraTime,
                                onUseHint = onUseHint,
                                onUseSkip = onUseSkip,
                            )
                            AnswerFeedbackSection(
                                question = question,
                                state = state,
                                onOpenTopicReview = onOpenTopicReview,
                                onNextQuestion = onNextQuestion,
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }

            // 3-Second "Sıra Sende!" Student Turn Handoff Overlay
            val handoffStudent = state.currentRelayStudent
            if (state.turnHandoffActive && handoffStudent != null) {
                ClassRelayTurnHandoffOverlay(
                    student = handoffStudent,
                    questionNumber = state.currentIndex + 1,
                    totalQuestions = state.questions.size,
                    round = state.relayRound,
                    secondsLeft = state.turnHandoffSeconds,
                    isGoldQuestion = state.isGoldQuestion,
                    surpriseBonus = state.activeSurpriseBonus,
                    onSkip = onSkipTurnHandoff,
                )
            }

            // Frosted Pause Overlay
            if (state.isPaused && !state.turnHandoffActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xD80A0E1C))
                        .clickable(onClick = onTogglePause),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                            .clickable(enabled = false) {},
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = null,
                                tint = accents.cyan,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Yarışma Duraklatıldı",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Süre durduruldu. Hazır olduğunda devam edebilirsin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = onTogglePause,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("arena_resume_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Devam Et")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onExit,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Text("Yarışmadan Çık")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaHudBar(
    state: GameSessionState,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalArenaAccents.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("arena_exit_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Yarışmadan çık",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onTogglePause,
                enabled = !state.answerRevealed,
                modifier = Modifier.testTag("arena_pause_button"),
            ) {
                Icon(
                    imageVector = if (state.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (state.isPaused) "Devam et" else "Duraklat",
                    tint = if (state.isPaused) accents.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HeartsBar(lives = state.lives, maxLives = state.maxLives)

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("arena_sound_button"),
            ) {
                Icon(
                    imageVector = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (state.soundEnabled) "Sesi kapat" else "Sesi aç",
                    tint = if (state.soundEnabled) accents.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = accents.goldSoft,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = accents.gold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${state.score}",
                        color = accents.gold,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaProgressHeader(
    state: GameSessionState,
    modifier: Modifier = Modifier,
) {
    val accents = LocalArenaAccents.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${state.studentName} • Soru ${state.currentIndex + 1}/${state.questions.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.streak >= 2) {
                Surface(
                    color = accents.cyanSoft,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "SERİ x${state.streak.coerceAtMost(4)}",
                        color = accents.cyan,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val progress by animateFloatAsState(
            targetValue = (state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1),
            label = "quiz_progress",
        )
        LinearProgressIndicator(
            progress = { progress },
            color = if (state.isGoldQuestion) accents.gold else accents.cyan,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp)),
        )
        if (state.settings.classHeatEnabled || state.isGoldQuestion) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.settings.classHeatEnabled) {
                    ClassHeatMeter(heat = state.classHeat)
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (state.isGoldQuestion) {
                    Text(
                        text = "2x Puan Turu",
                        style = MaterialTheme.typography.labelSmall,
                        color = accents.gold,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionStageCard(
    question: QuizQuestion,
    timeRemaining: Int,
    totalTime: Int,
    isGoldQuestion: Boolean,
    compact: Boolean,
) {
    val accents = LocalArenaAccents.current
    Surface(
        color = if (isGoldQuestion) accents.goldSoft.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = if (isGoldQuestion) 1.6.dp else 1.dp,
            color = if (isGoldQuestion) accents.gold.copy(alpha = 0.85f) else accents.cardBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 16.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isGoldQuestion) {
                GoldQuestionBadge()
                Spacer(Modifier.height(8.dp))
            }
            CountdownRing(
                timeRemaining = timeRemaining,
                totalTime = totalTime,
                sizeDp = if (compact) 62 else 74,
            )
            Spacer(Modifier.height(if (compact) 10.dp else 14.dp))
            Text(
                text = question.question,
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HintBanner(hintText: String?) {
    val accents = LocalArenaAccents.current
    AnimatedVisibility(
        visible = !hintText.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
    ) {
        Surface(
            color = accents.goldSoft.copy(alpha = 0.78f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = accents.gold,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "İpucu: ${hintText.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun AnswerOptionsList(
    question: QuizQuestion,
    state: GameSessionState,
    onSubmitAnswer: (Int) -> Unit,
) {
    val accents = LocalArenaAccents.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        question.options.forEachIndexed { idx, optText ->
            val eliminated = idx in state.eliminatedOptions
            val isCorrectOption = idx == question.correctIndex
            val isSelected = idx == state.selectedOption

            val borderColor by animateColorAsState(
                targetValue = when {
                    state.answerRevealed && isCorrectOption -> accents.correct
                    state.answerRevealed && isSelected && !isCorrectOption -> accents.heart
                    isSelected -> accents.cyan
                    else -> accents.cardBorder
                },
                label = "opt_border_$idx",
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    state.answerRevealed && isCorrectOption -> accents.correctSoft
                    state.answerRevealed && isSelected && !isCorrectOption -> accents.heartSoft
                    else -> MaterialTheme.colorScheme.surface
                },
                label = "opt_bg_$idx",
            )
            val tagBg = when {
                state.answerRevealed && isCorrectOption -> accents.correct
                state.answerRevealed && isSelected && !isCorrectOption -> accents.heart
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val tagTextColor = when {
                state.answerRevealed && (isCorrectOption || isSelected) -> Color(0xFF0D1120)
                else -> accents.cyan
            }

            Surface(
                color = bgColor,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (eliminated) 0.28f else 1f)
                    .clickable(
                        enabled = !state.answerRevealed && !eliminated && !state.isPaused,
                        onClick = { onSubmitAnswer(idx) },
                    )
                    .testTag("option_button_$idx"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tagBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = OptionLetters.getOrElse(idx) { "${idx + 1}" },
                            style = MaterialTheme.typography.titleSmall,
                            color = tagTextColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = optText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LifelinesRow(
    state: GameSessionState,
    onUseFiftyFifty: () -> Unit,
    onUseExtraTime: () -> Unit,
    onUseHint: () -> Unit,
    onUseSkip: () -> Unit,
) {
    val s = state.settings
    if (!s.anyJokerEnabled) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (s.jokerFiftyFiftyEnabled) {
            LifelineButton(
                icon = Icons.Default.Filter2,
                label = "%50",
                enabled = !state.fiftyFiftyUsed && !state.answerRevealed && !state.isPaused && !state.turnHandoffActive,
                onClick = onUseFiftyFifty,
                modifier = Modifier
                    .weight(1f)
                    .testTag("joker_5050"),
            )
        }
        if (s.jokerExtraTimeEnabled) {
            LifelineButton(
                icon = Icons.Default.AddAlarm,
                label = "+15s",
                enabled = !state.extraTimeUsed && !state.answerRevealed && !state.isPaused && !state.turnHandoffActive,
                onClick = onUseExtraTime,
                modifier = Modifier
                    .weight(1f)
                    .testTag("joker_time"),
            )
        }
        if (s.jokerHintEnabled) {
            LifelineButton(
                icon = Icons.Default.Lightbulb,
                label = "İpucu",
                enabled = !state.hintUsed && !state.answerRevealed && !state.isPaused && !state.turnHandoffActive,
                onClick = onUseHint,
                modifier = Modifier
                    .weight(1f)
                    .testTag("joker_hint"),
            )
        }
        if (s.jokerSkipEnabled) {
            LifelineButton(
                icon = Icons.Default.SkipNext,
                label = "Pas",
                enabled = !state.skipUsed && !state.answerRevealed && !state.isPaused && !state.turnHandoffActive,
                onClick = onUseSkip,
                modifier = Modifier
                    .weight(1f)
                    .testTag("joker_skip"),
            )
        }
    }
}

@Composable
private fun AnswerFeedbackSection(
    question: QuizQuestion,
    state: GameSessionState,
    onOpenTopicReview: (topic: String, sourceQuestion: QuizQuestion?, studentName: String) -> Unit,
    onNextQuestion: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    AnimatedVisibility(
        visible = state.answerRevealed,
        enter = fadeIn() + expandVertically(),
    ) {
        val isGood = state.lastAnswerCorrect
        val shieldSaved = state.shieldSavedLife
        val bannerColor = when {
            isGood -> accents.correct
            shieldSaved -> accents.cyan
            else -> accents.heart
        }
        val bannerBg = when {
            isGood -> accents.correctSoft
            shieldSaved -> accents.cyanSoft
            else -> accents.heartSoft
        }

        Column(modifier = Modifier.padding(top = 12.dp)) {
            Surface(
                color = bannerBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                isGood -> Icons.Default.CheckCircle
                                shieldSaved -> Icons.Default.Shield
                                else -> Icons.Default.HeartBroken
                            },
                            contentDescription = null,
                            tint = bannerColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                isGood -> "Harika! +${state.lastScoreDelta} puan"
                                shieldSaved && state.timedOut -> "Süre doldu ama Sürpriz Kalkan korudu!"
                                shieldSaved -> "Yanlış cevap ama Sürpriz Kalkan canı korudu!"
                                state.timedOut -> "Süre doldu! 1 can gitti"
                                else -> "Yanlış cevap! 1 can gitti"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = bannerColor,
                        )
                    }
                    if (state.settings.showExplanationsEnabled && question.explanation.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (!isGood) {
                        val topicLabel = question.topic.trim()
                            .ifBlank { state.quizCategory.trim() }
                            .ifBlank { state.quizTitle.trim() }
                            .ifBlank { "Konu Tekrarı" }
                        val activePlayerName = if (state.classRelayActive) {
                            state.currentRelayStudent?.name.orEmpty()
                        } else {
                            state.studentName
                        }
                        val topicWrongCount = state.allMissedQuestions.count { q ->
                            q.topic.trim()
                                .ifBlank { state.quizCategory.trim() }
                                .ifBlank { state.quizTitle.trim() }
                                .equals(topicLabel, ignoreCase = true)
                        }.coerceAtLeast(1)
                        val plannedForTopic = com.example.data.calculateReviewQuestionCount(topicWrongCount)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onOpenTopicReview(topicLabel, question, activePlayerName) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_topic_review_feedback_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = accents.cyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Konu Tekrarı: $topicLabel ($plannedForTopic Soru)",
                                color = accents.cyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onNextQuestion,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.lives <= 0) accents.heart else accents.cyan,
                    contentColor = Color(0xFF061523),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("next_question_button"),
            ) {
                val nextStudent = state.nextRelayStudent
                Text(
                    text = when {
                        state.lives <= 0 || state.currentIndex >= state.questions.lastIndex -> "Sonuçları Gör"
                        state.classRelayActive && nextStudent != null -> "Sıradaki: ${nextStudent.name}"
                        else -> "Sonraki Soru"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun CountdownRing(
    timeRemaining: Int,
    totalTime: Int,
    sizeDp: Int = 74,
) {
    val accents = LocalArenaAccents.current
    val low = timeRemaining <= 5
    val ringColor by animateColorAsState(
        targetValue = if (low) accents.heart else accents.cyan,
        label = "timer_ring_color",
    )
    val sweepFraction by animateFloatAsState(
        targetValue = (timeRemaining.toFloat() / totalTime.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = "timer_sweep",
    )

    Box(
        modifier = Modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 6.5.dp.toPx()
            drawCircle(
                color = Color(0xFF263055),
                style = Stroke(width = strokeWidth),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * sweepFraction,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "$timeRemaining",
            style = if (sizeDp < 68) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            color = ringColor,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LifelineButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalArenaAccents.current
    Surface(
        color = if (enabled) accents.goldSoft.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) accents.gold.copy(alpha = 0.45f) else accents.cardBorder.copy(alpha = 0.4f),
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ArenaFinishView(
    state: GameSessionState,
    onRetry: () -> Unit,
    onStartStudentReviewQuiz: (StudentMatchStats) -> Unit,
    onStartClassReviewQuiz: () -> Unit,
    onSaveClassReviewQuiz: () -> Unit,
    onGenerateAiReview: (studentName: String?, topics: List<String>) -> Unit,
    onOpenTopicReview: (topic: String, sourceQuestion: QuizQuestion?, studentName: String) -> Unit,
    onOpenCombinedTopicReview: (missedQuestions: List<QuizQuestion>, studentName: String) -> Unit,
    onExit: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    val won = state.wonAllQuestions && state.lives > 0
    val isRelay = state.classRelayActive

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (isRelay) Alignment.TopCenter else Alignment.Center,
    ) {
        val wide = maxWidth >= 600.dp
        Column(
            modifier = Modifier
                .widthIn(max = if (wide) 760.dp else 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (isRelay) Arrangement.Top else Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(if (wide) 72.dp else 92.dp)
                    .clip(CircleShape)
                    .background(if (won) accents.goldSoft else accents.heartSoft)
                    .border(2.dp, if (won) accents.gold else accents.heart, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (won) Icons.Default.EmojiEvents else Icons.Default.HeartBroken,
                    contentDescription = null,
                    tint = if (won) accents.gold else accents.heart,
                    modifier = Modifier.size(if (wide) 38.dp else 48.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = when {
                    isRelay && won -> "Sınıf Yarışması Bitti!"
                    isRelay -> "Canlar Tükendi — Sıralama"
                    won -> "Tebrikler, Yarışma Tamamlandı!"
                    else -> "Canlar Tükendi!"
                },
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isRelay) {
                    "${state.quizTitle} • ${state.rankedStudentStats.size} öğrenci yarıştı"
                } else {
                    "${state.studentName} • ${state.quizTitle}"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "${state.score}",
                style = MaterialTheme.typography.displayLarge,
                color = accents.gold,
            )
            Text(
                text = "TOPLAM PUAN",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FinishStatBox(
                    label = "Doğru",
                    value = "${state.correctCount}/${state.questions.size}",
                    tint = accents.correct,
                    modifier = Modifier.weight(1f),
                )
                FinishStatBox(
                    label = "Kalan Can",
                    value = "${state.lives}/${state.maxLives}",
                    tint = accents.heart,
                    modifier = Modifier.weight(1f),
                )
                FinishStatBox(
                    label = "En İyi Seri",
                    value = "x${state.maxStreak}",
                    tint = accents.cyan,
                    modifier = Modifier.weight(1f),
                )
            }

            if (state.savedToCloud) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = accents.correct,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Skor bulut liderlik tablosuna kaydedildi",
                        style = MaterialTheme.typography.bodySmall,
                        color = accents.correct,
                    )
                }
            }

            if (isRelay && state.rankedStudentStats.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                ClassRelayResultsSection(
                    rankedStats = state.rankedStudentStats,
                    topWeakTopics = state.topWeakTopics,
                    totalMissedCount = state.allMissedQuestions.size,
                    allMissedQuestions = state.allMissedQuestions,
                    quizCategory = state.quizCategory.ifBlank { state.quizTitle },
                    onStartStudentReviewQuiz = onStartStudentReviewQuiz,
                    onStartClassReviewQuiz = onStartClassReviewQuiz,
                    onSaveClassReviewQuiz = onSaveClassReviewQuiz,
                    onGenerateAiReview = onGenerateAiReview,
                    onOpenTopicReview = onOpenTopicReview,
                    onOpenCombinedTopicReview = onOpenCombinedTopicReview,
                )
            } else if (!isRelay && state.allMissedQuestions.isNotEmpty()) {
                val weakRequests = buildWeakTopicRequests(
                    missedQuestions = state.allMissedQuestions,
                    fallbackCategory = state.quizCategory.ifBlank { state.quizTitle },
                )
                val totalPlannedQuestions = weakRequests.sumOf { it.targetQuestionCount }
                Spacer(Modifier.height(18.dp))
                Surface(
                    color = accents.cyanSoft.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = accents.cyan,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Konu Tekrarı ve Pekiştirme",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "${weakRequests.size} yanlış konu • Hata sayısına göre toplam $totalPlannedQuestions soruluk karma test tek sayfada hazır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                onOpenCombinedTopicReview(state.allMissedQuestions, state.studentName)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.gold,
                                contentColor = Color(0xFF1F1400),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_combined_topic_review_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Tüm Konuları Tek Sayfada Tekrar Et ($totalPlannedQuestions Soru)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        weakRequests.forEach { req ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accents.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenTopicReview(req.topic, req.missedQuestions.firstOrNull(), state.studentName)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = req.topic,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${req.wrongCount} hata → ${req.targetQuestionCount} yeni soru",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accents.heart,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Surface(
                                        color = accents.cyanSoft,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = "${req.targetQuestionCount} Soru",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accents.cyan,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("arena_retry_button"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Tekrar Yarış")
                    }
                    OutlinedButton(
                        onClick = onExit,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Text("Ana Sahneye Dön")
                    }
                }
            } else {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("arena_retry_button"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tekrar Yarış")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text("Ana Sahneye Dön")
                }
            }
        }
    }
}

@Composable
private fun FinishStatBox(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = tint,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
