package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.QuizQuestion
import com.example.data.TopicReviewSection
import com.example.data.TopicReviewUiState
import com.example.ui.theme.LocalArenaAccents

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicReviewOverlay(
    uiState: TopicReviewUiState,
    onStartFollowUpQuiz: () -> Unit,
    onRetry: () -> Unit,
    onPracticeMissedOnly: (() -> Unit)?,
    onClose: () -> Unit,
) {
    if (uiState is TopicReviewUiState.Hidden) return
    BackHandler(onBack = onClose)

    val accents = LocalArenaAccents.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        Color(0xFF101936),
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accents.cyanSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = accents.cyan,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Konu Tekrarı",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                        )
                        val studentSubtitle = when (uiState) {
                            is TopicReviewUiState.Loading -> uiState.studentName
                            is TopicReviewUiState.Studying -> uiState.studentName
                            is TopicReviewUiState.Error -> uiState.studentName
                            TopicReviewUiState.Hidden -> ""
                        }
                        if (studentSubtitle.isNotBlank()) {
                            Text(
                                text = studentSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = accents.cyan,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_topic_review_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Konu tekrarını kapat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when (uiState) {
                is TopicReviewUiState.Loading -> {
                    val totalWrong = uiState.requests.sumOf { it.wrongCount }
                    val totalQ = uiState.requests.sumOf { it.targetQuestionCount }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            color = accents.cyan,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(52.dp),
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "${uiState.requests.size} konu için tek sayfa özet hazırlanıyor...",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "$totalWrong hataya göre toplam $totalQ soruluk pekiştirme testi oluşturuluyor.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.requests.forEach { req ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, accents.cardBorder),
                                ) {
                                    Text(
                                        text = "${req.topic} • ${req.wrongCount} hata → ${req.targetQuestionCount} soru",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accents.cyan,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                is TopicReviewUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(accents.heartSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = accents.heart,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Konu tekrarı hazırlanamadı",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("retry_topic_review_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Tekrar Dene")
                        }
                        if (onPracticeMissedOnly != null) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onPracticeMissedOnly,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Yanlış Sorularla Devam Et")
                            }
                        }
                    }
                }

                is TopicReviewUiState.Studying -> {
                    val lesson = uiState.lesson
                    val totalFollowUp = lesson.followUpQuiz.questions.size
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Combined Overview Banner
                        Surface(
                            color = accents.cyanSoft.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.2.dp, accents.cyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = accents.cyan,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "${lesson.sections.size} KONU • ${lesson.totalWrongCount} HATA • $totalFollowUp SORULUK TEST",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accents.cyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = lesson.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Çok hata yapılan konulara daha fazla pekiştirme sorusu eklendi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    lesson.sections.forEach { sec ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, accents.cardBorder),
                                        ) {
                                            Text(
                                                text = "${sec.topic} (${sec.wrongCount} hata → ${sec.targetQuestionCount} soru)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // All topic sections stacked on ONE page
                        lesson.sections.forEachIndexed { idx, section ->
                            TopicSectionCard(
                                index = idx + 1,
                                section = section,
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = onStartFollowUpQuiz,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accents.gold,
                            contentColor = Color(0xFF1F1400),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_followup_quiz_button"),
                    ) {
                        Text(
                            text = if (lesson.sections.size > 1) {
                                "Anladım, Karma Testi Başlat ($totalFollowUp Soru)"
                            } else {
                                "Anladım, Testi Başlat ($totalFollowUp Soru)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onClose,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Geri Dön")
                    }
                }

                TopicReviewUiState.Hidden -> Unit
            }
        }
    }
}

@Composable
private fun TopicSectionCard(
    index: Int,
    section: TopicReviewSection,
) {
    val accents = LocalArenaAccents.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, accents.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Section header with mistake count -> question count badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accents.cyanSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$index",
                        style = MaterialTheme.typography.titleSmall,
                        color = accents.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = section.topic,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${section.wrongCount} yanlış • Testte ${section.targetQuestionCount} soru",
                        style = MaterialTheme.typography.labelMedium,
                        color = accents.heart,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Surface(
                    color = accents.goldSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = "${section.targetQuestionCount} Soru",
                        style = MaterialTheme.typography.labelMedium,
                        color = accents.gold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.6f))

            // Summary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = accents.cyan,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Konu Özeti",
                    style = MaterialTheme.typography.labelLarge,
                    color = accents.cyan,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = section.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Key points
            if (section.keyPoints.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    section.keyPoints.forEach { point ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = accents.correct,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp),
                            )
                            Text(
                                text = point,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Common mistake
            if (section.commonMistake.isNotBlank()) {
                Surface(
                    color = accents.heartSoft.copy(alpha = 0.52f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accents.heart.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = accents.heart,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = section.commonMistake,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Memory tip
            if (section.memoryTip.isNotBlank()) {
                Surface(
                    color = accents.goldSoft.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = accents.gold,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = section.memoryTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Missed questions reference for this topic
            if (section.missedQuestions.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accents.cardBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Yanlış Yapılan Sorular (${section.missedQuestions.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                        section.missedQuestions.forEach { q ->
                            MissedQuestionMiniItem(q)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissedQuestionMiniItem(question: QuizQuestion) {
    val accents = LocalArenaAccents.current
    val correctOption = question.options.getOrNull(question.correctIndex).orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "• ${question.question}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (correctOption.isNotBlank()) {
            Text(
                text = "  Doğru cevap: $correctOption",
                style = MaterialTheme.typography.labelSmall,
                color = accents.correct,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
