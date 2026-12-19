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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Filter2
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.GameSessionState
import com.example.ui.components.HeartsBar
import com.example.ui.theme.LocalArenaAccents
import kotlin.math.roundToInt

private val OptionLetters = listOf("A", "B", "C", "D", "E", "F")

@Composable
fun ArenaGameScreen(
    state: GameSessionState,
    onSubmitAnswer: (Int) -> Unit,
    onUseFiftyFifty: () -> Unit,
    onUseExtraTime: () -> Unit,
    onUseSkip: () -> Unit,
    onNextQuestion: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
) {
    BackHandler { onExit() }

    val accents = LocalArenaAccents.current
    val haptic = LocalHapticFeedback.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(state.lifeLostPulse) {
        if (state.lifeLostPulse > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(45))
            }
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
            ArenaFinishView(
                state = state,
                onRetry = onRetry,
                onExit = onExit,
            )
        } else {
            val question = state.currentQuestion ?: return@Box
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                // Top HUD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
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

                    HeartsBar(lives = state.lives, maxLives = state.maxLives)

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

                Spacer(Modifier.height(10.dp))

                // Progress bar + contestant label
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
                    color = accents.cyan,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )

                Spacer(Modifier.height(18.dp))

                // Countdown ring + Question card
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, accents.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CountdownRing(
                            timeRemaining = state.timeRemaining,
                            totalTime = state.timePerQuestion,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = question.question,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Answer options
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
                                    enabled = !state.answerRevealed && !eliminated,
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

                Spacer(Modifier.height(16.dp))

                // Lifelines
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LifelineButton(
                        icon = Icons.Default.Filter2,
                        label = "%50 Ele",
                        enabled = !state.fiftyFiftyUsed && !state.answerRevealed,
                        onClick = onUseFiftyFifty,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("joker_5050"),
                    )
                    LifelineButton(
                        icon = Icons.Default.AddAlarm,
                        label = "+15 sn",
                        enabled = !state.extraTimeUsed && !state.answerRevealed,
                        onClick = onUseExtraTime,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("joker_time"),
                    )
                    LifelineButton(
                        icon = Icons.Default.SkipNext,
                        label = "Pas Geç",
                        enabled = !state.skipUsed && !state.answerRevealed,
                        onClick = onUseSkip,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("joker_skip"),
                    )
                }

                // Answer Feedback & Explanation
                AnimatedVisibility(
                    visible = state.answerRevealed,
                    enter = fadeIn() + expandVertically(),
                ) {
                    val isGood = state.lastAnswerCorrect
                    val bannerColor = if (isGood) accents.correct else accents.heart
                    val bannerBg = if (isGood) accents.correctSoft else accents.heartSoft

                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        Surface(
                            color = bannerBg.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isGood) Icons.Default.CheckCircle else Icons.Default.HeartBroken,
                                        contentDescription = null,
                                        tint = bannerColor,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            isGood -> "Harika! +${state.lastScoreDelta} puan"
                                            state.timedOut -> "Süre doldu! 1 can gitti"
                                            else -> "Yanlış cevap! 1 can gitti"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = bannerColor,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = question.explanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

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
                            Text(
                                text = if (state.lives <= 0 || state.currentIndex >= state.questions.lastIndex) {
                                    "Sonuçları Gör"
                                } else {
                                    "Sonraki Soru"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CountdownRing(
    timeRemaining: Int,
    totalTime: Int,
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
        modifier = Modifier.size(74.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 7.dp.toPx()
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
            style = MaterialTheme.typography.headlineMedium,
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
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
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
    onExit: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    val won = state.wonAllQuestions && state.lives > 0

    Column(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(if (won) accents.goldSoft else accents.heartSoft)
                .border(2.dp, if (won) accents.gold else accents.heart, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (won) Icons.Default.EmojiEvents else Icons.Default.HeartBroken,
                contentDescription = null,
                tint = if (won) accents.gold else accents.heart,
                modifier = Modifier.size(48.dp),
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = if (won) "Tebrikler, Yarışma Tamamlandı!" else "3 Can Tükendi!",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${state.studentName} • ${state.quizTitle}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(20.dp))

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

        Spacer(Modifier.height(22.dp))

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
                value = "${state.lives}/3",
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
            Spacer(Modifier.height(14.dp))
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

        Spacer(Modifier.height(28.dp))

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
