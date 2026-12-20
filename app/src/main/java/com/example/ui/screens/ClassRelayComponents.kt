package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.QuizQuestion
import com.example.data.Student
import com.example.data.StudentMatchStats
import com.example.data.SurpriseBonus
import com.example.data.SurpriseBonusType
import com.example.data.buildWeakTopicRequests
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.LocalArenaAccents
import com.example.ui.theme.studentColorByKey
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun ClassRelayTurnHandoffOverlay(
    student: Student,
    questionNumber: Int,
    totalQuestions: Int,
    round: Int,
    secondsLeft: Int,
    isGoldQuestion: Boolean,
    surpriseBonus: SurpriseBonus?,
    onSkip: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    val avatarColor = studentColorByKey(student.avatarColor)
    val pulseScale = remember { Animatable(0.86f) }

    LaunchedEffect(secondsLeft) {
        pulseScale.snapTo(1.16f)
        pulseScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF2080D1B),
                        Color(0xF5111B38),
                        Color(0xF2080D1B),
                    )
                )
            )
            .clickable(onClick = onSkip)
            .testTag("turn_handoff_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(30.dp),
            border = BorderStroke(
                width = 2.dp,
                color = if (isGoldQuestion) accents.gold else avatarColor,
            ),
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = avatarColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "Tur $round • Soru $questionNumber/$totalQuestions",
                            style = MaterialTheme.typography.labelMedium,
                            color = avatarColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    if (isGoldQuestion) {
                        GoldQuestionBadge()
                    }
                }

                Text(
                    text = "SIRA SENDE!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = accents.gold,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(avatarColor.copy(alpha = 0.18f))
                        .border(2.5.dp, avatarColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    StudentAvatar(
                        name = student.name,
                        color = avatarColor,
                        sizeDp = 70,
                    )
                }

                Text(
                    text = student.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (student.classGroup.isNotBlank()) {
                    Text(
                        text = student.classGroup,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (surpriseBonus != null) {
                    SurpriseBonusBanner(bonus = surpriseBonus)
                }

                // 3-second countdown ring
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .scale(pulseScale.value),
                    contentAlignment = Alignment.Center,
                ) {
                    val ringColor = when (secondsLeft) {
                        1 -> accents.correct
                        2 -> accents.gold
                        else -> accents.cyan
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 7.dp.toPx()
                        drawCircle(
                            color = Color(0xFF253055),
                            style = Stroke(width = stroke),
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * (secondsLeft.coerceIn(0, 3) / 3f),
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = "${secondsLeft.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.displayMedium,
                        color = ringColor,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                OutlinedButton(
                    onClick = onSkip,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("skip_turn_handoff_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = accents.cyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Hemen Başla",
                        color = accents.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SurpriseBonusBanner(
    bonus: SurpriseBonus,
    modifier: Modifier = Modifier,
) {
    val accents = LocalArenaAccents.current
    val (accent, icon) = when (bonus.type) {
        SurpriseBonusType.SHIELD -> accents.cyan to Icons.Default.Shield
        SurpriseBonusType.EXTRA_TIME -> accents.correct to Icons.Default.AddAlarm
        SurpriseBonusType.DOUBLE_POINTS -> accents.gold to Icons.Default.Bolt
        SurpriseBonusType.BONUS_LIFE -> accents.heart to Icons.Default.Favorite
        SurpriseBonusType.SCORE_BOOST -> accents.gold to Icons.Default.CardGiftcard
    }

    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SÜRPRİZ: ${bonus.title}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = bonus.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val xFraction: Float,
    val startOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val rotationSpeed: Float,
    val color: Color,
)

@Composable
internal fun ConfettiCelebrationOverlay(modifier: Modifier = Modifier) {
    val palette = remember {
        listOf(
            Color(0xFFFFC857),
            Color(0xFF22D3EE),
            Color(0xFFFF5C8A),
            Color(0xFF34D399),
            Color(0xFFA78BFA),
            Color(0xFFFB923C),
        )
    }
    val particles = remember {
        val rng = Random(42)
        List(54) {
            ConfettiParticle(
                xFraction = rng.nextFloat(),
                startOffset = rng.nextFloat(),
                speed = 0.35f + rng.nextFloat() * 0.55f,
                sizeDp = 6f + rng.nextFloat() * 7f,
                swayAmp = 14f + rng.nextFloat() * 26f,
                swayFreq = 2f + rng.nextFloat() * 4f,
                rotationSpeed = 120f + rng.nextFloat() * 260f,
                color = palette[it % palette.size],
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confetti_progress",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        particles.forEach { p ->
            val yNorm = (p.startOffset + progress * p.speed * 2f) % 1.15f - 0.1f
            val x = p.xFraction * w + sin((progress * Math.PI * 2.0 * p.swayFreq).toFloat()) * p.swayAmp
            val y = yNorm * h
            val rectSize = p.sizeDp.dp.toPx()
            rotate(
                degrees = progress * p.rotationSpeed,
                pivot = Offset(x, y),
            ) {
                drawRect(
                    color = p.color.copy(alpha = 0.88f),
                    topLeft = Offset(x - rectSize / 2f, y - rectSize / 3f),
                    size = Size(rectSize, rectSize * 0.62f),
                )
            }
        }
    }
}

@Composable
internal fun ClassRelayTurnBanner(
    currentStudent: Student,
    nextStudent: Student?,
    round: Int,
    modifier: Modifier = Modifier,
) {
    val accents = LocalArenaAccents.current
    val avatarColor = studentColorByKey(currentStudent.avatarColor)

    Surface(
        color = avatarColor.copy(alpha = 0.16f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, avatarColor.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StudentAvatar(
                name = currentStudent.name,
                color = avatarColor,
                sizeDp = 38,
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Sıra: ${currentStudent.name}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "Tur $round",
                            style = MaterialTheme.typography.labelSmall,
                            color = accents.gold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (currentStudent.classGroup.isNotBlank()) {
                    Text(
                        text = currentStudent.classGroup,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (nextStudent != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accents.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = accents.cyan,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = nextStudent.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GoldQuestionBadge(modifier: Modifier = Modifier) {
    val accents = LocalArenaAccents.current
    Surface(
        color = accents.goldSoft,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.2.dp, accents.gold),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Stars,
                contentDescription = null,
                tint = accents.gold,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "ALTIN SORU • 2x PUAN",
                style = MaterialTheme.typography.labelMedium,
                color = accents.gold,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun ClassHeatMeter(
    heat: Int,
    modifier: Modifier = Modifier,
) {
    val accents = LocalArenaAccents.current
    val filled = heat.coerceIn(0, 3)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = Icons.Default.LocalFireDepartment,
            contentDescription = "Sınıf Ateşi",
            tint = if (filled > 0) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(16.dp),
        )
        repeat(3) { idx ->
            val lit = idx < filled
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (lit) accents.gold else MaterialTheme.colorScheme.surfaceVariant
                    ),
            )
        }
        Spacer(Modifier.width(2.dp))
        Text(
            text = "Ateş $filled/3 (+1 Can)",
            style = MaterialTheme.typography.labelSmall,
            color = if (filled > 0) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (filled > 0) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
internal fun HeatBonusToast(
    visible: Boolean,
    lives: Int,
    maxLives: Int,
    modifier: Modifier = Modifier,
) {
    val accents = LocalArenaAccents.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        Surface(
            color = accents.correctSoft.copy(alpha = 0.94f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, accents.correct),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = accents.heart,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (lives >= maxLives) {
                        "Sınıf Ateşi Doldu! Seri muhteşem!"
                    } else {
                        "Sınıf Ateşi Doldu! +1 Bonus Can!"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = accents.correct,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClassRelayResultsSection(
    rankedStats: List<StudentMatchStats>,
    topWeakTopics: List<Pair<String, Int>>,
    totalMissedCount: Int,
    allMissedQuestions: List<QuizQuestion>,
    quizCategory: String,
    onStartStudentReviewQuiz: (StudentMatchStats) -> Unit,
    onStartClassReviewQuiz: () -> Unit,
    onSaveClassReviewQuiz: () -> Unit,
    onGenerateAiReview: (studentName: String?, topics: List<String>) -> Unit,
    onOpenTopicReview: (topic: String, sourceQuestion: QuizQuestion?, studentName: String) -> Unit,
    onOpenCombinedTopicReview: (missedQuestions: List<QuizQuestion>, studentName: String) -> Unit,
) {
    val accents = LocalArenaAccents.current
    val bestStreakHolder = rankedStats.filter { it.maxStreak >= 2 }.maxByOrNull { it.maxStreak }
    val sniperHolder = rankedStats.firstOrNull { it.answeredCount >= 2 && it.wrongCount == 0 }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = accents.gold,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "Sınıf Sıralaması ve Analiz",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Special MVP badges
        if (bestStreakHolder != null || sniperHolder != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (bestStreakHolder != null) {
                    Surface(
                        color = accents.goldSoft,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = accents.gold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Seri Kralı: ${bestStreakHolder.studentName} (x${bestStreakHolder.maxStreak})",
                                style = MaterialTheme.typography.labelMedium,
                                color = accents.gold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                if (sniperHolder != null) {
                    Surface(
                        color = accents.correctSoft,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, accents.correct.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Stars, contentDescription = null, tint = accents.correct, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Kusursuz: ${sniperHolder.studentName} (%100)",
                                style = MaterialTheme.typography.labelMedium,
                                color = accents.correct,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        rankedStats.forEachIndexed { idx, stats ->
            val rank = idx + 1
            val rankColor = when (rank) {
                1 -> accents.gold
                2 -> Color(0xFFCBD5E1)
                3 -> Color(0xFFD97706)
                else -> accents.cyan
            }
            val avatarColor = studentColorByKey(stats.avatarColor)

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (rank == 1) 1.6.dp else 1.dp,
                    color = if (rank == 1) accents.gold.copy(alpha = 0.65f) else accents.cardBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("relay_student_rank_card_$rank"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(rankColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelLarge,
                                color = rankColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        StudentAvatar(
                            name = stats.studentName,
                            color = avatarColor,
                            sizeDp = 38,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stats.studentName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stats.correctCount}/${stats.answeredCount} doğru • %${stats.accuracyPercent} • Seri x${stats.maxStreak}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${stats.score}",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (rank == 1) accents.gold else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (stats.weakTopics.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            stats.weakTopics.forEach { topic ->
                                val missedForTopic = stats.missedQuestions.firstOrNull { q ->
                                    q.topic.trim().equals(topic, ignoreCase = true)
                                } ?: stats.missedQuestions.firstOrNull()
                                Surface(
                                    color = accents.heartSoft.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, accents.heart.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            onOpenTopicReview(topic, missedForTopic, stats.studentName)
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MenuBook,
                                            contentDescription = null,
                                            tint = accents.heart,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "Tekrar & Test: $topic",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accents.heart,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    } else if (stats.answeredCount > 0) {
                        Text(
                            text = "Harika! Tüm sorularını doğru yanıtladı.",
                            style = MaterialTheme.typography.labelMedium,
                            color = accents.correct,
                        )
                    }

                    if (stats.missedQuestions.isNotEmpty() || stats.weakTopics.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (stats.missedQuestions.isNotEmpty()) {
                                val studentPlanTotal = buildWeakTopicRequests(
                                    missedQuestions = stats.missedQuestions,
                                    fallbackCategory = quizCategory,
                                ).sumOf { it.targetQuestionCount }
                                Button(
                                    onClick = { onOpenCombinedTopicReview(stats.missedQuestions, stats.studentName) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accents.cyan,
                                        contentColor = Color(0xFF041D2E),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("student_combined_review_btn_$rank"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Tek Sayfa ($studentPlanTotal Soru)",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            if (stats.weakTopics.isNotEmpty()) {
                                Button(
                                    onClick = { onGenerateAiReview(stats.studentName, stats.weakTopics) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accents.goldSoft,
                                        contentColor = accents.gold,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("student_ai_review_btn_$rank"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = accents.gold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "AI Tekrar",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (totalMissedCount > 0) {
            Surface(
                color = accents.cyanSoft.copy(alpha = 0.52f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, accents.cyan.copy(alpha = 0.45f)),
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
                            text = "Sınıf Tekrar Planı ($totalMissedCount soru)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    val classWeakRequests = buildWeakTopicRequests(
                        missedQuestions = allMissedQuestions,
                        fallbackCategory = quizCategory,
                    )
                    val classTotalFollowUp = classWeakRequests.sumOf { it.targetQuestionCount }
                    if (classWeakRequests.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            classWeakRequests.forEach { req ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            onOpenTopicReview(req.topic, req.missedQuestions.firstOrNull(), "")
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MenuBook,
                                            contentDescription = null,
                                            tint = accents.cyan,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "${req.topic} (${req.wrongCount} hata → ${req.targetQuestionCount} soru)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { onOpenCombinedTopicReview(allMissedQuestions, "") },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.gold,
                                contentColor = Color(0xFF1F1400),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_class_combined_review_button"),
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Tüm Yanlış Konuları Tek Sayfada Tekrar Et ($classTotalFollowUp Soru)",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onStartClassReviewQuiz,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_class_review_quiz_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = accents.cyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Yanlış Soruları Aynen Tekrar Çöz", color = accents.cyan, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSaveClassReviewQuiz,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, accents.correct.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_class_review_quiz_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = accents.correct,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Buluta Kaydet",
                                color = accents.correct,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {
                                onGenerateAiReview(null, topWeakTopics.map { it.first })
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.gold,
                                contentColor = Color(0xFF1F1400),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("generate_class_ai_review_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Gemini Testi",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
