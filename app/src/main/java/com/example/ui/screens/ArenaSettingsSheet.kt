package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Filter2
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ArenaSettings
import com.example.ui.theme.LocalArenaAccents

@Composable
fun ArenaSettingsSheet(
    settings: ArenaSettings,
    shuffleQuestions: Boolean,
    soundEnabled: Boolean,
    onUpdateSettings: ((ArenaSettings) -> ArenaSettings) -> Unit,
    onSetAllJokers: (Boolean) -> Unit,
    onSetAllFeatures: (Boolean) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleSound: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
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
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri dön",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accents.cyanSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = accents.cyan,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Yardımcılar & Özellikler",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Joker ${settings.enabledJokerCount}/4 • Özellik ${settings.enabledFeatureCount}/6",
                        style = MaterialTheme.typography.labelMedium,
                        color = accents.cyan,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {

            // Section 1: Helpers / Jokers
            SectionHeaderWithBulkActions(
                title = "Yardımcı Jokerler (${settings.enabledJokerCount}/4)",
                accent = accents.gold,
                onEnableAll = { onSetAllJokers(true) },
                onDisableAll = { onSetAllJokers(false) },
                enableTag = "jokers_enable_all",
                disableTag = "jokers_disable_all",
            )

            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, accents.cardBorder),
            ) {
                Column {
                    SettingToggleRow(
                        icon = Icons.Default.Filter2,
                        title = "%50 Yarı Yarıya",
                        subtitle = "İki yanlış şıkkı eler",
                        accent = accents.gold,
                        checked = settings.jokerFiftyFiftyEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(jokerFiftyFiftyEnabled = on) } },
                        testTag = "toggle_joker_5050",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.AddAlarm,
                        title = "+15s Ek Süre",
                        subtitle = "Aktif soruya 15 saniye ekler",
                        accent = accents.gold,
                        checked = settings.jokerExtraTimeEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(jokerExtraTimeEnabled = on) } },
                        testTag = "toggle_joker_time",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.Lightbulb,
                        title = "İpucu",
                        subtitle = "Doğru şıkkı gizleyerek küçük ipucu verir",
                        accent = accents.gold,
                        checked = settings.jokerHintEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(jokerHintEnabled = on) } },
                        testTag = "toggle_joker_hint",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.SkipNext,
                        title = "Pas Geç",
                        subtitle = "Can kaybetmeden sonraki soruya atlar",
                        accent = accents.gold,
                        checked = settings.jokerSkipEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(jokerSkipEnabled = on) } },
                        testTag = "toggle_joker_skip",
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Section 2: Game Features
            SectionHeaderWithBulkActions(
                title = "Yarışma Özellikleri (${settings.enabledFeatureCount}/6)",
                accent = accents.cyan,
                onEnableAll = { onSetAllFeatures(true) },
                onDisableAll = { onSetAllFeatures(false) },
                enableTag = "features_enable_all",
                disableTag = "features_disable_all",
            )

            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, accents.cardBorder),
            ) {
                Column {
                    SettingToggleRow(
                        icon = Icons.Default.Stars,
                        title = "Altın Soru (2x Puan)",
                        subtitle = "Her 3. soruyu çift puanlı altın tur yapar",
                        accent = accents.gold,
                        checked = settings.goldQuestionsEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(goldQuestionsEnabled = on) } },
                        testTag = "toggle_feature_gold",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.LocalFireDepartment,
                        title = "Sınıf Ateşi (+1 Can)",
                        subtitle = "3 doğru üst üste gelince +1 bonus can verir",
                        accent = accents.heart,
                        checked = settings.classHeatEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(classHeatEnabled = on) } },
                        testTag = "toggle_feature_heat",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.CardGiftcard,
                        title = "Sürpriz Güçler",
                        subtitle = "Kalkan, +10sn, 2x, +1 can veya +150 puan",
                        accent = accents.cyan,
                        checked = settings.surpriseBonusesEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(surpriseBonusesEnabled = on) } },
                        testTag = "toggle_feature_surprise",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.Timer,
                        title = "Sıra Sende Ekranı (3 sn)",
                        subtitle = "Sınıf yarıştırmada 3 saniyelik geçiş sayacı",
                        accent = accents.cyan,
                        checked = settings.turnHandoffEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(turnHandoffEnabled = on) } },
                        testTag = "toggle_feature_handoff",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.Celebration,
                        title = "Konfeti Kutlaması",
                        subtitle = "Yarışma bitişinde konfeti yağmuru",
                        accent = accents.correct,
                        checked = settings.confettiEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(confettiEnabled = on) } },
                        testTag = "toggle_feature_confetti",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.Info,
                        title = "Soru Açıklamalarını Göster",
                        subtitle = "Cevap sonrası açıklama metnini gösterir",
                        accent = accents.correct,
                        checked = settings.showExplanationsEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(showExplanationsEnabled = on) } },
                        testTag = "toggle_feature_explanations",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.Default.Shuffle,
                        title = "Soruları Karıştır",
                        subtitle = "Her yarışmada soru sırasını rastgele dizer",
                        accent = accents.gold,
                        checked = shuffleQuestions,
                        onCheckedChange = { if (it != shuffleQuestions) onToggleShuffle() },
                        testTag = "toggle_feature_shuffle",
                    )
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                    SettingToggleRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        title = "Ses Efektleri",
                        subtitle = "Doğru, yanlış, sayaç ve joker sesleri",
                        accent = accents.cyan,
                        checked = soundEnabled,
                        onCheckedChange = { if (it != soundEnabled) onToggleSound() },
                        testTag = "toggle_feature_sound",
                    )
                }
            }
                Spacer(Modifier.height(4.dp))
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accents.cyan,
                    contentColor = Color(0xFF041D2E),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("settings_done_button"),
            ) {
                Text(
                    text = "Tamam, Geri Dön",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderWithBulkActions(
    title: String,
    accent: Color,
    onEnableAll: () -> Unit,
    onDisableAll: () -> Unit,
    enableTag: String,
    disableTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            TextButton(
                onClick = onEnableAll,
                modifier = Modifier.testTag(enableTag),
            ) {
                Text("Tümünü Aç", style = MaterialTheme.typography.labelMedium)
            }
            TextButton(
                onClick = onDisableAll,
                modifier = Modifier.testTag(disableTag),
            ) {
                Text(
                    text = "Kapat",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (checked) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0A0E1C),
                checkedTrackColor = accent,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineArenaTogglesPanel(
    settings: ArenaSettings,
    shuffleQuestions: Boolean,
    soundEnabled: Boolean,
    onUpdateSettings: ((ArenaSettings) -> ArenaSettings) -> Unit,
    onSetAllJokers: (Boolean) -> Unit,
    onSetAllFeatures: (Boolean) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalArenaAccents.current
    Surface(
        color = Color(0xB80E1428),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accents.cardBorder.copy(alpha = 0.85f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Yardımcılar (Jokerler)
            InlineToggleHeader(
                title = "Yardımcılar (${settings.enabledJokerCount}/4)",
                accent = accents.gold,
                onEnableAll = { onSetAllJokers(true) },
                onDisableAll = { onSetAllJokers(false) },
                enableTag = "inline_jokers_on",
                disableTag = "inline_jokers_off",
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickToggleChip(
                    label = "%50",
                    checked = settings.jokerFiftyFiftyEnabled,
                    accent = accents.gold,
                    onClick = { onUpdateSettings { it.copy(jokerFiftyFiftyEnabled = !it.jokerFiftyFiftyEnabled) } },
                    testTag = "inline_joker_5050",
                )
                QuickToggleChip(
                    label = "+15s",
                    checked = settings.jokerExtraTimeEnabled,
                    accent = accents.gold,
                    onClick = { onUpdateSettings { it.copy(jokerExtraTimeEnabled = !it.jokerExtraTimeEnabled) } },
                    testTag = "inline_joker_time",
                )
                QuickToggleChip(
                    label = "İpucu",
                    checked = settings.jokerHintEnabled,
                    accent = accents.gold,
                    onClick = { onUpdateSettings { it.copy(jokerHintEnabled = !it.jokerHintEnabled) } },
                    testTag = "inline_joker_hint",
                )
                QuickToggleChip(
                    label = "Pas",
                    checked = settings.jokerSkipEnabled,
                    accent = accents.gold,
                    onClick = { onUpdateSettings { it.copy(jokerSkipEnabled = !it.jokerSkipEnabled) } },
                    testTag = "inline_joker_skip",
                )
            }

            HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.45f))

            // Özellikler
            InlineToggleHeader(
                title = "Özellikler (${settings.enabledFeatureCount}/6)",
                accent = accents.cyan,
                onEnableAll = { onSetAllFeatures(true) },
                onDisableAll = { onSetAllFeatures(false) },
                enableTag = "inline_features_on",
                disableTag = "inline_features_off",
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickToggleChip(
                    label = "Altın Soru",
                    checked = settings.goldQuestionsEnabled,
                    accent = accents.gold,
                    onClick = { onUpdateSettings { it.copy(goldQuestionsEnabled = !it.goldQuestionsEnabled) } },
                    testTag = "inline_feature_gold",
                )
                QuickToggleChip(
                    label = "Sınıf Ateşi",
                    checked = settings.classHeatEnabled,
                    accent = accents.heart,
                    onClick = { onUpdateSettings { it.copy(classHeatEnabled = !it.classHeatEnabled) } },
                    testTag = "inline_feature_heat",
                )
                QuickToggleChip(
                    label = "Sürpriz Güç",
                    checked = settings.surpriseBonusesEnabled,
                    accent = accents.cyan,
                    onClick = { onUpdateSettings { it.copy(surpriseBonusesEnabled = !it.surpriseBonusesEnabled) } },
                    testTag = "inline_feature_surprise",
                )
                QuickToggleChip(
                    label = "3sn Sıra Sende",
                    checked = settings.turnHandoffEnabled,
                    accent = accents.cyan,
                    onClick = { onUpdateSettings { it.copy(turnHandoffEnabled = !it.turnHandoffEnabled) } },
                    testTag = "inline_feature_handoff",
                )
                QuickToggleChip(
                    label = "Konfeti",
                    checked = settings.confettiEnabled,
                    accent = accents.correct,
                    onClick = { onUpdateSettings { it.copy(confettiEnabled = !it.confettiEnabled) } },
                    testTag = "inline_feature_confetti",
                )
                QuickToggleChip(
                    label = "Açıklama",
                    checked = settings.showExplanationsEnabled,
                    accent = accents.correct,
                    onClick = { onUpdateSettings { it.copy(showExplanationsEnabled = !it.showExplanationsEnabled) } },
                    testTag = "inline_feature_explanations",
                )
                QuickToggleChip(
                    label = "Karıştır",
                    checked = shuffleQuestions,
                    accent = accents.gold,
                    onClick = onToggleShuffle,
                    testTag = "inline_feature_shuffle",
                )
                QuickToggleChip(
                    label = "Ses",
                    checked = soundEnabled,
                    accent = accents.cyan,
                    onClick = onToggleSound,
                    testTag = "inline_feature_sound",
                )
            }
        }
    }
}

@Composable
private fun InlineToggleHeader(
    title: String,
    accent: Color,
    onEnableAll: () -> Unit,
    onDisableAll: () -> Unit,
    enableTag: String,
    disableTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onEnableAll)
                    .testTag(enableTag),
            ) {
                Text(
                    text = "Tümü Aç",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onDisableAll)
                    .testTag(disableTag),
            ) {
                Text(
                    text = "Kapat",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickToggleChip(
    label: String,
    checked: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        color = if (checked) accent.copy(alpha = 0.22f) else Color(0x701B223C),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (checked) 1.2.dp else 1.dp,
            color = if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (checked) Icons.Default.Check else Icons.Default.Close,
                contentDescription = if (checked) "$label açık" else "$label kapalı",
                tint = if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
