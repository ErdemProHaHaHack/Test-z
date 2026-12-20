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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ArenaMode
import com.example.data.ArenaSettings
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
    selectedQuiz: QuizDocument?,
    selectedQuizPackId: String?,
    selectedStudent: Student?,
    selectedMode: ArenaMode,
    soundEnabled: Boolean,
    shuffleQuestions: Boolean,
    startingLives: Int,
    arenaSettings: ArenaSettings,
    quizzesState: DataUiState<List<QuizPack>>,
    studentsState: DataUiState<List<Student>>,
    matchesState: DataUiState<List<MatchRecord>>,
    onModeSelected: (ArenaMode) -> Unit,
    onToggleSound: () -> Unit,
    onToggleShuffle: () -> Unit,
    onSelectStartingLives: (Int) -> Unit,
    onUpdateSettings: ((ArenaSettings) -> ArenaSettings) -> Unit,
    onSetAllJokers: (Boolean) -> Unit,
    onSetAllFeatures: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onStartArena: () -> Unit,
    onOpenJsonLab: () -> Unit,
    onOpenCaller: () -> Unit,
    onSelectSavedQuiz: (QuizPack) -> Unit,
    onPreviewSavedQuizHtml: (QuizPack) -> Unit,
    onDeleteSavedQuiz: (String) -> Unit,
    onPreviewHtml: (QuizDocument) -> Unit,
    onSignOut: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    var searchQuery by remember { mutableStateOf("") }

    val savedQuizzes = (quizzesState as? DataUiState.Success)?.data.orEmpty()
    val students = (studentsState as? DataUiState.Success)?.data.orEmpty()
    val matches = (matchesState as? DataUiState.Success)?.data.orEmpty()

    val cleanQuery = searchQuery.trim().lowercase()
    val filteredSavedQuizzes = remember(savedQuizzes, cleanQuery) {
        if (cleanQuery.isEmpty()) savedQuizzes
        else savedQuizzes.filter {
            it.title.lowercase().contains(cleanQuery) || it.category.lowercase().contains(cleanQuery)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("home_sound_toggle"),
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (soundEnabled) "Ses efektlerini kapat" else "Ses efektlerini aç",
                                tint = if (soundEnabled) accents.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        text = "$startingLives CAN MODU",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accents.heart,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            if (selectedQuiz != null) {
                                DifficultyBadge(selectedQuiz.difficulty)
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = selectedQuiz?.title ?: "Henüz seçili test yok",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        val relayReady = selectedMode == ArenaMode.CLASSROOM && students.size >= 2
                        Text(
                            text = when {
                                selectedQuiz == null -> "Başlamak için aşağıdan bir test seçin veya Gemini / JSON Lab ile yeni test oluşturun."
                                relayReady -> "${selectedQuiz.questions.size} soru • ${selectedQuiz.timePerQuestion} sn • Sınıf seçimine hazır (${students.size} kişi)"
                                selectedStudent != null -> "${selectedQuiz.questions.size} soru • ${selectedQuiz.timePerQuestion} sn • ${selectedStudent.name}"
                                else -> "${selectedQuiz.questions.size} soru • ${selectedQuiz.timePerQuestion} sn • Başlatırken isim seçilir"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedQuiz != null && relayReady) accents.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Spacer(Modifier.height(14.dp))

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
                                        .minimumInteractiveComponentSize()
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

                        Spacer(Modifier.height(10.dp))

                        // Quick Match Options: Lives (1-3) + Shuffle toggle
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(listOf(1, 2, 3)) { lifeCount ->
                                val active = startingLives == lifeCount
                                Surface(
                                    color = if (active) accents.heartSoft else Color(0x991D2542),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) accents.heart else accents.cardBorder.copy(alpha = 0.7f),
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onSelectStartingLives(lifeCount) }
                                        .testTag("lives_chip_$lifeCount"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = null,
                                            tint = if (active) accents.heart else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (lifeCount == 1) "1 Can" else "$lifeCount Can",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) accents.heart else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    color = if (shuffleQuestions) accents.goldSoft else Color(0x991D2542),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (shuffleQuestions) accents.gold else accents.cardBorder.copy(alpha = 0.7f),
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onToggleShuffle() }
                                        .testTag("shuffle_questions_chip"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = null,
                                            tint = if (shuffleQuestions) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (shuffleQuestions) "Karışık: Açık" else "Soruları Karıştır",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (shuffleQuestions) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (shuffleQuestions) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Surface(
                            color = accents.cyanSoft.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenSettings() }
                                .testTag("open_arena_settings_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Yardımcılar ve Özellikler",
                                    tint = accents.cyan,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Yardımcılar & Özellikler",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Joker ${arenaSettings.enabledJokerCount}/4 • Özellik ${arenaSettings.enabledFeatureCount}/6",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accents.cyan,
                                    )
                                }
                                Text(
                                    text = "Düzenle",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accents.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (selectedQuiz != null) {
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
                                    val relayReadyBtn = selectedMode == ArenaMode.CLASSROOM && students.size >= 2
                                    Icon(
                                        imageVector = if (relayReadyBtn) Icons.Default.Groups else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (relayReadyBtn) "Sınıf Seç & Başlat" else "Öğrenci Seç & Başlat",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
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
                            } else {
                                Button(
                                    onClick = onOpenJsonLab,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accents.cyan,
                                        contentColor = Color(0xFF041D2E),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("create_first_quiz_hero_button"),
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Yeni Test Oluştur (Gemini / JSON)",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                }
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
                                Text("AI veya Fotoğraf", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                Text("Çark & Takım", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Quiz Search Filter Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Test veya kategori ara...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Aramayı temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_quiz_search_input"),
                )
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
                        text = "${filteredSavedQuizzes.size} paket",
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
                    if (filteredSavedQuizzes.isEmpty()) {
                        item {
                            ArenaEmptyState(
                                icon = Icons.Default.AutoAwesome,
                                title = if (cleanQuery.isEmpty()) "Henüz kayıtlı test yok" else "Aramaya uygun test bulunamadı",
                                message = if (cleanQuery.isEmpty()) {
                                    "Gemini ile saniyeler içinde yeni bir JSON test üretebilir veya kendi JSON dosyanızı yapıştırabilirsiniz."
                                } else {
                                    "\"$searchQuery\" için kayıtlı test bulunamadı."
                                },
                                action = if (cleanQuery.isEmpty()) {
                                    {
                                        Button(
                                            onClick = onOpenJsonLab,
                                            shape = RoundedCornerShape(14.dp),
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("İlk Testini Üret")
                                        }
                                    }
                                } else null,
                            )
                        }
                    } else {
                        items(filteredSavedQuizzes, key = { it.id }) { pack ->
                            SavedQuizCard(
                                pack = pack,
                                selected = pack.id == selectedQuizPackId || (selectedQuizPackId == null && selectedQuiz?.title == pack.title),
                                onSelect = { onSelectSavedQuiz(pack) },
                                onHtml = { onPreviewSavedQuizHtml(pack) },
                                onDelete = { onDeleteSavedQuiz(pack.id) },
                            )
                        }
                    }
                }
            }

            // Recent Leaderboard & Top 3 Podium
            item {
                var leaderboardFilter by remember { mutableStateOf("Tümü") }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Şampiyonlar Kürsüsü",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Tümü", "Öğrenciler", "Sınıflar")) { tab ->
                            val active = leaderboardFilter == tab
                            Surface(
                                color = if (active) accents.goldSoft else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) accents.gold else accents.cardBorder,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { leaderboardFilter = tab }
                                    .testTag("leaderboard_filter_$tab"),
                            ) {
                                Text(
                                    text = tab,
                                    color = if (active) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    when (matchesState) {
                        is DataUiState.Success -> {
                            val topMatches = matchesState.data
                                .filter { record ->
                                    val normalized = record.studentName.trim().lowercase()
                                    normalized.isNotBlank() &&
                                        normalized != "yarışmacı" &&
                                        normalized != "yarismaci" &&
                                        normalized != "öğrenci" &&
                                        normalized != "ogrenci" &&
                                        normalized != "öğrenciler" &&
                                        normalized != "ogrenciler"
                                }
                                .filter { record ->
                                    when (leaderboardFilter) {
                                        "Öğrenciler" -> record.mode != "sinif"
                                        "Sınıflar" -> record.mode == "sinif"
                                        else -> true
                                    }
                                }
                                .sortedWith(
                                    compareByDescending<MatchRecord> { it.score }
                                        .thenByDescending { it.correctCount }
                                        .thenByDescending { it.maxStreak }
                                )
                                .distinctBy { it.studentName.trim().lowercase() }
                                .take(10)

                            if (topMatches.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, accents.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = when (leaderboardFilter) {
                                            "Sınıflar" -> "Henüz sınıf yarışı skoru yok. Sınıf modunda oynayarak sınıfları burada sıralayın!"
                                            "Öğrenciler" -> "Henüz öğrenci skoru yok. İlk oyunu tamamlayın, skorlar burada sıralansın!"
                                            else -> "İlk yarışmayı tamamlayın, her isim en yüksek skoruyla burada sıralansın!"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            } else {
                                if (topMatches.size >= 2) {
                                    PodiumCard(topMatches = topMatches.take(3))
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    topMatches.forEachIndexed { index, record ->
                                        LeaderboardRow(rank = index + 1, record = record)
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PodiumCard(topMatches: List<MatchRecord>) {
    val accents = LocalArenaAccents.current
    val first = topMatches.getOrNull(0)
    val second = topMatches.getOrNull(1)
    val third = topMatches.getOrNull(2)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (second != null) {
                PodiumColumn(
                    rank = 2,
                    name = second.studentName,
                    score = second.score,
                    heightDp = 64,
                    color = Color(0xFFCBD5E1),
                    modifier = Modifier.weight(1f),
                )
            }
            if (first != null) {
                PodiumColumn(
                    rank = 1,
                    name = first.studentName,
                    score = first.score,
                    heightDp = 88,
                    color = accents.gold,
                    modifier = Modifier.weight(1f),
                )
            }
            if (third != null) {
                PodiumColumn(
                    rank = 3,
                    name = third.studentName,
                    score = third.score,
                    heightDp = 50,
                    color = Color(0xFFD97706),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    rank: Int,
    name: String,
    score: Long,
    heightDp: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(if (rank == 1) 28.dp else 22.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "$score puan",
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(color.copy(alpha = 0.22f))
                .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.headlineSmall,
                color = color,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SavedQuizCard(
    pack: QuizPack,
    selected: Boolean,
    onSelect: () -> Unit,
    onHtml: () -> Unit,
    onDelete: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    Surface(
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) accents.gold else accents.cardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("saved_quiz_card_${pack.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) accents.goldSoft else accents.cyanSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (selected) Icons.Default.CheckCircle else if (pack.source == "gemini") Icons.Default.AutoAwesome else Icons.Default.Code,
                    contentDescription = null,
                    tint = if (selected) accents.gold else accents.cyan,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SourceBadge(pack.source)
                    DifficultyBadge(pack.difficulty)
                    if (selected) {
                        Surface(
                            color = accents.goldSoft,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "SEÇİLİ",
                                style = MaterialTheme.typography.labelSmall,
                                color = accents.gold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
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
            IconButton(onClick = onSelect) {
                Icon(
                    imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (selected) "Seçili test" else "Bu testi seç",
                    tint = if (selected) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onHtml) {
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = "HTML önizle ve paylaş",
                    tint = accents.cyan,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (record.mode == "sinif") {
                        Surface(
                            color = accents.cyanSoft,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "SINIF",
                                style = MaterialTheme.typography.labelSmall,
                                color = accents.cyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = record.studentName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${record.quizTitle} • ${record.correctCount}/${record.totalQuestions} doğru • ${record.livesRemaining} can",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${record.score}",
                style = MaterialTheme.typography.titleLarge,
                color = accents.gold,
            )
        }
    }
}
