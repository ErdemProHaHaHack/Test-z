package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ArenaMode
import com.example.data.DataUiState
import com.example.data.JsonQuizParser
import com.example.data.MatchRecord
import com.example.data.QuizDocument
import com.example.data.QuizPack
import com.example.data.Student
import com.example.ui.components.ArenaEmptyState
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.SourceBadge
import com.example.ui.components.StatTile
import com.example.ui.theme.LocalArenaAccents

@Composable
fun HomeScreen(
    userEmail: String?,
    selectedQuiz: QuizDocument,
    selectedStudent: Student?,
    selectedMode: ArenaMode,
    quizzesState: DataUiState<List<QuizPack>>,
    studentsState: DataUiState<List<Student>>,
    matchesState: DataUiState<List<MatchRecord>>,
    onModeSelected: (ArenaMode) -> Unit,
    onStartArena: () -> Unit,
    onOpenJsonLab: () -> Unit,
    onOpenCaller: () -> Unit,
    onSelectBuiltInQuiz: (QuizDocument) -> Unit,
    onPlayBuiltInQuiz: (QuizDocument) -> Unit,
    onPlaySavedQuiz: (QuizPack) -> Unit,
    onDeleteSavedQuiz: (String) -> Unit,
    onPreviewHtml: (QuizDocument) -> Unit,
    onSignOut: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    val savedQuizzes = (quizzesState as? DataUiState.Success)?.data.orEmpty()
    val students = (studentsState as? DataUiState.Success)?.data.orEmpty()
    val matches = (matchesState as? DataUiState.Success)?.data.orEmpty()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BİLGİ ARENASI",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = userEmail?.takeIf { it.isNotBlank() } ?: "3 Canlık JSON Yarışma Stüdyosu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Çıkış yap",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Hero Competition Stage Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, accents.cyan.copy(alpha = 0.35f), RoundedCornerShape(26.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_arena_banner),
                        contentDescription = "Yarışma arenası sahne görseli",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEE0D1120),
                                        Color(0xCC0D1120),
                                        Color(0x550D1120),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = accents.heartSoft,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = accents.heart,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "3 CAN MODU",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accents.heart,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            DifficultyBadge(selectedQuiz.difficulty)
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = selectedQuiz.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${selectedQuiz.questions.size} soru • ${selectedQuiz.timePerQuestion} sn • Yarışmacı: ${selectedStudent?.name ?: "Genel"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Spacer(Modifier.height(16.dp))

                        // Mode selector chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ArenaMode.entries) { mode ->
                                val active = mode == selectedMode
                                Surface(
                                    color = if (active) accents.cyan else Color(0xAA1D2542),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) accents.cyan else accents.cardBorder
                                    ),
                                    modifier = Modifier
                                        .clickable { onModeSelected(mode) }
                                        .testTag("mode_chip_${mode.key}"),
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onStartArena,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accents.gold,
                                    contentColor = Color(0xFF1E1300),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("start_arena_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Yarışmayı Başlat", style = MaterialTheme.typography.titleSmall)
                            }
                            OutlinedButton(
                                onClick = { onPreviewHtml(selectedQuiz) },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("export_html_hero_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = "HTML Önizle",
                                    tint = accents.cyan,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("HTML", color = accents.cyan)
                            }
                        }
                    }
                }
            }

            // Quick Stats Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "Kayıtlı Test",
                        value = "${savedQuizzes.size}",
                        accent = accents.cyan,
                        icon = Icons.Default.Quiz,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenJsonLab() },
                    )
                    StatTile(
                        label = "Öğrenci",
                        value = "${students.size}",
                        accent = accents.gold,
                        icon = Icons.Default.Groups,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenCaller() },
                    )
                    StatTile(
                        label = "Maç",
                        value = "${matches.size}",
                        accent = accents.correct,
                        icon = Icons.Default.EmojiEvents,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Quick Create Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = accents.cyanSoft.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenJsonLab() }
                            .testTag("quick_gemini_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = accents.cyan,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Gemini Test Üret", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("JSON veya AI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Surface(
                        color = accents.goldSoft.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenCaller() }
                            .testTag("quick_caller_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                tint = accents.gold,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Öğrenci Çağır", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("Çark & Adil Sıra", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Saved Cloud Quizzes
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Kayıtlı JSON Testlerin",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${savedQuizzes.size} paket",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (quizzesState) {
                is DataUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = accents.cyan)
                        }
                    }
                }
                is DataUiState.Error -> {
                    item {
                        ArenaEmptyState(
                            icon = Icons.Default.Quiz,
                            title = "Testler yüklenemedi",
                            message = quizzesState.message,
                        )
                    }
                }
                is DataUiState.Success -> {
                    if (quizzesState.data.isEmpty()) {
                        item {
                            ArenaEmptyState(
                                icon = Icons.Default.AutoAwesome,
                                title = "Henüz kayıtlı test yok",
                                message = "Gemini ile saniyeler içinde yeni bir JSON test üretebilir veya kendi JSON dosyanızı yapıştırabilirsiniz.",
                                action = {
                                    Button(
                                        onClick = onOpenJsonLab,
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("İlk Testini Üret")
                                    }
                                },
                            )
                        }
                    } else {
                        items(quizzesState.data, key = { it.id }) { pack ->
                            SavedQuizCard(
                                pack = pack,
                                onPlay = { onPlaySavedQuiz(pack) },
                                onDelete = { onDeleteSavedQuiz(pack.id) },
                            )
                        }
                    }
                }
            }

            // Built-in Starter Packs
            item {
                Text(
                    text = "Hazır Yarışma Paketleri",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            items(JsonQuizParser.builtInQuizzes) { quiz ->
                val isSelected = selectedQuiz.title == quiz.title
                BuiltInQuizCard(
                    quiz = quiz,
                    selected = isSelected,
                    onSelect = { onSelectBuiltInQuiz(quiz) },
                    onPlay = { onPlayBuiltInQuiz(quiz) },
                    onHtml = { onPreviewHtml(quiz) },
                )
            }

            // Recent Leaderboard
            item {
                Text(
                    text = "Son Yarışma Skorları",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            when (matchesState) {
                is DataUiState.Success -> {
                    val topMatches = matchesState.data.sortedByDescending { it.score }.take(5)
                    if (topMatches.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, accents.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "İlk 3 canlık yarışmayı tamamlayın, skorlar burada sıralansın!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        items(topMatches.size) { index ->
                            val record = topMatches[index]
                            LeaderboardRow(rank = index + 1, record = record)
                        }
                    }
                }
                else -> Unit
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SavedQuizCard(
    pack: QuizPack,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accents.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() },
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accents.cyanSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (pack.source == "gemini") Icons.Default.AutoAwesome else Icons.Default.Code,
                    contentDescription = null,
                    tint = accents.cyan,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SourceBadge(pack.source)
                    DifficultyBadge(pack.difficulty)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = pack.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${pack.category} • ${pack.questionCount} soru • ${pack.timePerQuestion} sn",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Testi başlat",
                    tint = accents.correct,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Testi sil",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BuiltInQuizCard(
    quiz: QuizDocument,
    selected: Boolean,
    onSelect: () -> Unit,
    onPlay: () -> Unit,
    onHtml: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    Surface(
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accents.cyan else accents.cardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SourceBadge("builtin")
                    DifficultyBadge(quiz.difficulty)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${quiz.timePerQuestion} sn",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = quiz.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${quiz.category} • ${quiz.questions.size} soru hazır",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("3 Can Oyna")
                }
                OutlinedButton(
                    onClick = onHtml,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accents.cardBorder),
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("HTML")
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRow(rank: Int, record: MatchRecord) {
    val accents = LocalArenaAccents.current
    val badgeColor = when (rank) {
        1 -> accents.gold
        2 -> Color(0xFFCBD5E1)
        3 -> Color(0xFFD97706)
        else -> accents.cyan
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (rank == 1) accents.gold.copy(alpha = 0.4f) else accents.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "#$rank",
                    color = badgeColor,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.studentName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${record.quizTitle} • ${record.correctCount}/${record.totalQuestions} doğru • ${record.livesRemaining}❤️",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${record.score}",
                style = MaterialTheme.typography.titleLarge,
                color = accents.gold,
            )
        }
    }
}
