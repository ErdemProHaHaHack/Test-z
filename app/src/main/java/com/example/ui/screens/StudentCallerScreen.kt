package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ArenaSettings
import com.example.data.CallingMode
import com.example.data.DataUiState
import com.example.data.SoundEffects
import com.example.data.Student
import com.example.ui.components.ArenaEmptyState
import com.example.ui.components.StudentAvatar
import com.example.ui.components.StudentWheel
import com.example.ui.theme.LocalArenaAccents
import com.example.ui.theme.WheelPalette
import com.example.ui.theme.studentColorByKey

@Composable
fun StudentCallerScreen(
    studentsState: DataUiState<List<Student>>,
    selectedStudent: Student?,
    generatedTeams: List<List<Student>>,
    teamScores: Map<Int, Int>,
    soundEnabled: Boolean,
    shuffleQuestions: Boolean,
    arenaSettings: ArenaSettings,
    onAddStudent: (String, String) -> Unit,
    onAddBulk: (String, String) -> Unit,
    onMarkCalled: (Student) -> Unit,
    onDeleteStudent: (Student) -> Unit,
    onPickFairNext: (List<Student>) -> Student?,
    onBuildTeams: (List<Student>, Int) -> Unit,
    onAdjustTeamScore: (Int, Int) -> Unit,
    onResetTeamScores: () -> Unit,
    onStartArenaWithStudent: (Student) -> Unit,
    onStartClassRelay: (List<Student>, String) -> Unit,
    onOpenClassPicker: () -> Unit,
    onUpdateSettings: ((ArenaSettings) -> ArenaSettings) -> Unit,
    onSetAllJokers: (Boolean) -> Unit,
    onSetAllFeatures: (Boolean) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    val haptic = LocalHapticFeedback.current

    var callingMode by remember { mutableStateOf(CallingMode.WHEEL) }
    var spinTrigger by remember { mutableIntStateOf(0) }
    var isSpinning by remember { mutableStateOf(false) }
    var pickedStudent by remember { mutableStateOf<Student?>(selectedStudent) }
    var selectedGroupFilter by remember { mutableStateOf("Tümü") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var teamCount by remember { mutableIntStateOf(2) }

    val allStudents = (studentsState as? DataUiState.Success)?.data.orEmpty()
    val groups = remember(allStudents) {
        listOf("Tümü") + allStudents.map { it.classGroup }.filter { it.isNotBlank() }.distinct()
    }
    val filteredStudents = remember(allStudents, selectedGroupFilter) {
        if (selectedGroupFilter == "Tümü") allStudents
        else allStudents.filter { it.classGroup == selectedGroupFilter }
    }

    if (showAddDialog) {
        AddStudentDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, group ->
                onAddStudent(name, group)
                showAddDialog = false
            },
        )
    }

    if (showBulkDialog) {
        BulkAddStudentsDialog(
            onDismiss = { showBulkDialog = false },
            onConfirm = { text, group ->
                onAddBulk(text, group)
                showBulkDialog = false
            },
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Öğrenci Çağırıcı",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Şans çarkı, kart çekilişi, adil sıra ve takım kurma",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { showBulkDialog = true },
                            modifier = Modifier.testTag("bulk_add_student_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.GroupAdd,
                                contentDescription = "Toplu öğrenci ekle",
                                tint = accents.gold,
                            )
                        }
                        IconButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("add_student_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Öğrenci ekle",
                                tint = accents.cyan,
                            )
                        }
                    }
                }
            }

            // Calling Mode Switcher
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CallingMode.entries) { mode ->
                        val active = callingMode == mode
                        Surface(
                            color = if (active) accents.gold else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) accents.gold else accents.cardBorder),
                            modifier = Modifier
                                .clickable { callingMode = mode }
                                .testTag("calling_mode_${mode.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = when (mode) {
                                        CallingMode.WHEEL -> Icons.Default.Casino
                                        CallingMode.CARD -> Icons.Default.Style
                                        CallingMode.FAIR_QUEUE -> Icons.Default.Queue
                                        CallingMode.TEAMS -> Icons.Default.Groups
                                    },
                                    contentDescription = null,
                                    tint = if (active) Color(0xFF1F1400) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = mode.label,
                                    color = if (active) Color(0xFF1F1400) else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            // Group filter chips
            if (groups.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(groups) { group ->
                            val active = selectedGroupFilter == group
                            Surface(
                                color = if (active) accents.cyanSoft else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (active) accents.cyan else accents.cardBorder),
                                modifier = Modifier.clickable { selectedGroupFilter = group },
                            ) {
                                Text(
                                    text = group,
                                    color = if (active) accents.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Fair Class Relay Hero Launcher (when 2+ students are in view)
            if (filteredStudents.size >= 2) {
                item {
                    Surface(
                        color = accents.cyanSoft.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.2.dp, accents.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = accents.cyan,
                                    modifier = Modifier.size(24.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sınıf Yarıştırma (${filteredStudents.size} öğrenci hazır)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Soruları adil ve karışık sırayla dağıtır; sonunda sıralama, zayıf konu analizi ve otomatik tekrar testleri çıkarır.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { onOpenSettings() }
                                    .testTag("caller_open_settings_button"),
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
                            Button(
                                onClick = onOpenClassPicker,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accents.cyan,
                                    contentColor = Color(0xFF041D2E),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("start_class_relay_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Sınıf Seç & Başlat",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Calling Stage
            item {
                when (studentsState) {
                    is DataUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = accents.gold)
                        }
                    }
                    is DataUiState.Error -> {
                        ArenaEmptyState(
                            icon = Icons.Default.Groups,
                            title = "Liste yüklenemedi",
                            message = studentsState.message,
                        )
                    }
                    is DataUiState.Success -> {
                        if (filteredStudents.isEmpty()) {
                            ArenaEmptyState(
                                icon = Icons.Default.GroupAdd,
                                title = "Henüz öğrenci eklenmedi",
                                message = "Tek tek veya toplu isim listesi yapıştırarak sınıfınızı ekleyin; çark ve adil sıra hemen çalışsın.",
                                action = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(onClick = { showAddDialog = true }) {
                                            Text("Öğrenci Ekle")
                                        }
                                        OutlinedButton(onClick = { showBulkDialog = true }) {
                                            Text("Toplu Yapıştır")
                                        }
                                    }
                                },
                            )
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, accents.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    when (callingMode) {
                                        CallingMode.WHEEL -> {
                                            StudentWheel(
                                                students = filteredStudents,
                                                spinTrigger = spinTrigger,
                                                onWinnerSelected = { winner ->
                                                    isSpinning = false
                                                    pickedStudent = winner
                                                    SoundEffects.playWheelWinner(soundEnabled)
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onMarkCalled(winner)
                                                },
                                            )
                                            Spacer(Modifier.height(14.dp))
                                            Button(
                                                onClick = {
                                                    if (!isSpinning) {
                                                        isSpinning = true
                                                        spinTrigger++
                                                    }
                                                },
                                                enabled = !isSpinning,
                                                shape = RoundedCornerShape(16.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = accents.gold,
                                                    contentColor = Color(0xFF1F1400),
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("spin_wheel_button"),
                                            ) {
                                                Icon(Icons.Default.Casino, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(if (isSpinning) "Çark Dönüyor..." else "Çarkı Çevir")
                                            }
                                        }
                                        CallingMode.CARD -> {
                                            AnimatedContent(
                                                targetState = pickedStudent,
                                                transitionSpec = {
                                                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.85f)) togetherWith fadeOut(tween(180))
                                                },
                                                label = "card_pick",
                                            ) { student ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(170.dp)
                                                        .clip(RoundedCornerShape(22.dp))
                                                        .background(
                                                            if (student != null) studentColorByKey(student.avatarColor).copy(alpha = 0.2f)
                                                            else MaterialTheme.colorScheme.surfaceVariant
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (student != null) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            StudentAvatar(
                                                                name = student.name,
                                                                color = studentColorByKey(student.avatarColor),
                                                                sizeDp = 56,
                                                            )
                                                            Spacer(Modifier.height(10.dp))
                                                            Text(
                                                                text = student.name,
                                                                style = MaterialTheme.typography.headlineMedium,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                            )
                                                            Text(
                                                                text = "${student.classGroup.ifBlank { "Sınıf" }} • ${student.callCount}. çağrı",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = "Bir kart çekerek öğrenciyi belirle!",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            textAlign = TextAlign.Center,
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(14.dp))
                                            Button(
                                                onClick = {
                                                    val chosen = filteredStudents.random()
                                                    pickedStudent = chosen
                                                    SoundEffects.playWheelWinner(soundEnabled)
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onMarkCalled(chosen)
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("draw_card_button"),
                                            ) {
                                                Icon(Icons.Default.Style, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Rastgele Kart Çek")
                                            }
                                        }
                                        CallingMode.FAIR_QUEUE -> {
                                            val minCalls = filteredStudents.minOf { it.callCount }
                                            val waitingCount = filteredStudents.count { it.callCount == minCalls }
                                            Text(
                                                text = "Adil Sıra Algoritması",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = accents.correct,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "En az çağrılan ($minCalls kez) $waitingCount öğrenci arasından rastgele seçim yapar.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                            Spacer(Modifier.height(14.dp))
                                            Button(
                                                onClick = {
                                                    val chosen = onPickFairNext(filteredStudents)
                                                    if (chosen != null) {
                                                        pickedStudent = chosen
                                                        SoundEffects.playWheelWinner(soundEnabled)
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = accents.correct,
                                                    contentColor = Color(0xFF022C22),
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(50.dp)
                                                    .testTag("fair_pick_button"),
                                            ) {
                                                Icon(Icons.Default.Queue, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Sıradaki Adil Öğrenciyi Çağır")
                                            }
                                        }
                                        CallingMode.TEAMS -> {
                                            Text(
                                                text = "Dengeli Takım Oluşturucu",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = accents.cyan,
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                listOf(2, 3, 4).forEach { count ->
                                                    val active = teamCount == count
                                                    Surface(
                                                        color = if (active) accents.cyan else MaterialTheme.colorScheme.surfaceVariant,
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier.clickable { teamCount = count },
                                                    ) {
                                                        Text(
                                                            text = "$count Takım",
                                                            color = if (active) Color(0xFF042032) else MaterialTheme.colorScheme.onSurface,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(12.dp))
                                            Button(
                                                onClick = { onBuildTeams(filteredStudents, teamCount) },
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("build_teams_button"),
                                            ) {
                                                Icon(Icons.Default.Groups, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Takımları Karıştır & Kur")
                                            }
                                            if (generatedTeams.isNotEmpty()) {
                                                val maxTeamScore = generatedTeams.indices.maxOfOrNull { teamScores[it] ?: 0 } ?: 0
                                                Spacer(Modifier.height(14.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "Canlı Takım Puan Tablosu",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    TextButton(onClick = onResetTeamScores) {
                                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Sıfırla")
                                                    }
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    generatedTeams.forEachIndexed { tIdx, members ->
                                                        val tColor = WheelPalette[tIdx % WheelPalette.size]
                                                        val score = teamScores[tIdx] ?: 0
                                                        val isLeader = score > 0 && score == maxTeamScore
                                                        Surface(
                                                            color = tColor.copy(alpha = 0.14f),
                                                            shape = RoundedCornerShape(16.dp),
                                                            border = BorderStroke(
                                                                if (isLeader) 2.dp else 1.dp,
                                                                if (isLeader) accents.gold else tColor.copy(alpha = 0.4f),
                                                            ),
                                                            modifier = Modifier.fillMaxWidth(),
                                                        ) {
                                                            Column(modifier = Modifier.padding(12.dp)) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                                        if (isLeader) {
                                                                            Icon(
                                                                                imageVector = Icons.Default.EmojiEvents,
                                                                                contentDescription = "Lider takım",
                                                                                tint = accents.gold,
                                                                                modifier = Modifier.size(18.dp),
                                                                            )
                                                                            Spacer(Modifier.width(5.dp))
                                                                        }
                                                                        Text(
                                                                            text = "Takım ${tIdx + 1} (${members.size} kişi)",
                                                                            color = tColor,
                                                                            style = MaterialTheme.typography.titleSmall,
                                                                            fontWeight = FontWeight.Bold,
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = "$score puan",
                                                                        color = if (isLeader) accents.gold else MaterialTheme.colorScheme.onSurface,
                                                                        style = MaterialTheme.typography.titleMedium,
                                                                        fontWeight = FontWeight.Bold,
                                                                    )
                                                                }
                                                                Spacer(Modifier.height(4.dp))
                                                                Text(
                                                                    text = members.joinToString(", ") { it.name },
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                )
                                                                Spacer(Modifier.height(8.dp))
                                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    listOf(-10 to "-10", 10 to "+10", 50 to "+50").forEach { (delta, lbl) ->
                                                                        Surface(
                                                                            color = if (delta > 0) tColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                                                                            shape = RoundedCornerShape(10.dp),
                                                                            modifier = Modifier
                                                                                .weight(1f)
                                                                                .minimumInteractiveComponentSize()
                                                                                .clickable { onAdjustTeamScore(tIdx, delta) }
                                                                                .testTag("team_${tIdx}_score_$delta"),
                                                                        ) {
                                                                            Text(
                                                                                text = lbl,
                                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                                style = MaterialTheme.typography.labelLarge,
                                                                                textAlign = TextAlign.Center,
                                                                                modifier = Modifier.padding(vertical = 8.dp),
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Picked Winner CTA
                                    val activeWinner = pickedStudent
                                    if (activeWinner != null && callingMode != CallingMode.TEAMS) {
                                        Spacer(Modifier.height(14.dp))
                                        Surface(
                                            color = accents.goldSoft,
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                StudentAvatar(
                                                    name = activeWinner.name,
                                                    color = accents.gold,
                                                    sizeDp = 42,
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Seçilen İsim",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = accents.gold,
                                                    )
                                                    Text(
                                                        text = activeWinner.name,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                                Button(
                                                    onClick = { onStartArenaWithStudent(activeWinner) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = accents.correct,
                                                        contentColor = Color(0xFF022C22),
                                                    ),
                                                    modifier = Modifier.testTag("launch_with_student_button"),
                                                ) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Yarıştır")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Roster Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Sınıf Listesi (${filteredStudents.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Yeni Ekle")
                    }
                }
            }

            items(filteredStudents, key = { it.id }) { student ->
                val color = studentColorByKey(student.avatarColor)
                val isSelected = selectedStudent?.id == student.id
                Surface(
                    color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) accents.gold else accents.cardBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            pickedStudent = student
                            onStartArenaWithStudent(student)
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StudentAvatar(name = student.name, color = color, sizeDp = 40)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${student.classGroup.ifBlank { "Genel" }} • ${student.callCount} çağrı • Rekor: ${student.bestScore}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onStartArenaWithStudent(student) }) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Yarışmayı başlat",
                                tint = accents.correct,
                            )
                        }
                        IconButton(onClick = { onDeleteStudent(student) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Öğrenciyi sil",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun AddStudentDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("9-A") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Öğrenci Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ad Soyad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = { Text("Sınıf / Şube") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, group) },
                enabled = name.isNotBlank(),
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
    )
}

@Composable
private fun BulkAddStudentsDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var rawList by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("9-A") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Toplu Öğrenci Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Her satıra veya virgülle ayırarak isimleri yapıştırın.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = { Text("Sınıf / Şube") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = rawList,
                    onValueChange = { rawList = it },
                    label = { Text("İsim Listesi") },
                    placeholder = { Text("Elif Kaya\nMert Demir\nZeynep Arslan") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(rawList, group) },
                enabled = rawList.isNotBlank(),
            ) {
                Text("Topluca Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
    )
}
