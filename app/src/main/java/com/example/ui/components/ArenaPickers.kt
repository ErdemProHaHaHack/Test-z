package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Student
import com.example.ui.theme.LocalArenaAccents
import com.example.ui.theme.studentColorByKey

@Composable
fun StudentPickerDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onSelectStudent: (Student) -> Unit,
    onStartWithCustomName: (String) -> Unit,
    onOpenCaller: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    var selectedGroup by remember { mutableStateOf("Tümü") }
    var customName by remember { mutableStateOf("") }

    val groups = remember(students) {
        listOf("Tümü") + students.map { it.classGroup.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val filtered = remember(students, selectedGroup) {
        if (selectedGroup == "Tümü") students
        else students.filter { it.classGroup.trim() == selectedGroup }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = accents.gold,
            )
        },
        title = {
            Text(
                text = "Hangi öğrenci oynayacak?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (groups.size > 2) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(groups) { group ->
                            val active = group == selectedGroup
                            Surface(
                                color = if (active) accents.cyanSoft else MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (active) accents.cyan else accents.cardBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedGroup = group },
                            ) {
                                Text(
                                    text = group,
                                    color = if (active) accents.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                if (filtered.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.id }) { student ->
                            val color = studentColorByKey(student.avatarColor)
                            Surface(
                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accents.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectStudent(student) }
                                    .testTag("pick_student_${student.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StudentAvatar(
                                        name = student.name,
                                        color = color,
                                        sizeDp = 36,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = student.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${student.classGroup.ifBlank { "Genel" }} • Rekor: ${student.bestScore}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Başlat",
                                        tint = accents.gold,
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = accents.cardBorder.copy(alpha = 0.5f))
                } else {
                    Text(
                        text = "Sınıf listesinde öğrenci yok. Aşağıya ad yazarak hemen başlayabilir veya Öğrenci sekmesinden sınıf ekleyebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val normalizedCustom = customName.trim().lowercase()
                val isGenericCustom = normalizedCustom == "öğrenci" ||
                    normalizedCustom == "ogrenci" ||
                    normalizedCustom == "yarışmacı" ||
                    normalizedCustom == "yarismaci"
                val canStartCustom = customName.isNotBlank() && !isGenericCustom

                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("İsim yazıp başla") },
                    placeholder = { Text("Örn: Erdem") },
                    isError = isGenericCustom,
                    supportingText = if (isGenericCustom) {
                        { Text("Lütfen öğrencinin gerçek adını yazın.") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_student_name_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenCaller()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sınıf Ekle", maxLines = 1)
                    }
                    Button(
                        onClick = { onStartWithCustomName(customName.trim()) },
                        enabled = canStartCustom,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accents.gold,
                            contentColor = Color(0xFF1F1400),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_with_custom_name_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Başla", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
    )
}

@Composable
fun ClassGroupPickerDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onSelectClass: (classLabel: String, roster: List<Student>) -> Unit,
    onOpenCaller: () -> Unit,
) {
    val accents = LocalArenaAccents.current
    val grouped = remember(students) {
        students
            .groupBy { it.classGroup.trim().ifBlank { "Genel Sınıf" } }
            .entries
            .sortedBy { it.key.lowercase() }
            .map { it.key to it.value }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.Groups,
                contentDescription = null,
                tint = accents.cyan,
            )
        },
        title = {
            Text(
                text = "Hangi sınıf yarışacak?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            if (students.size < 2) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Sınıf yarıştırmak için en az 2 öğrenci eklemelisiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenCaller()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Öğrenci Sekmesine Git")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (grouped.size > 1) {
                        item(key = "__all__") {
                            ClassGroupOptionCard(
                                label = "Tüm Sınıflar",
                                members = students,
                                accent = accents.gold,
                                onClick = { onSelectClass("Tüm Sınıflar", students) },
                                testTag = "pick_class_all",
                            )
                        }
                    }
                    items(grouped, key = { it.first }) { (groupName, members) ->
                        ClassGroupOptionCard(
                            label = groupName,
                            members = members,
                            accent = accents.cyan,
                            enabled = members.size >= 2,
                            onClick = { onSelectClass(groupName, members) },
                            testTag = "pick_class_$groupName",
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
    )
}

@Composable
private fun ClassGroupOptionCard(
    label: String,
    members: List<Student>,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
) {
    val previewNames = remember(members) {
        val head = members.take(4).joinToString(", ") { it.name }
        if (members.size > 4) "$head +${members.size - 4}" else head
    }
    Surface(
        color = if (enabled) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Groups,
                contentDescription = null,
                tint = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$label (${members.size} öğrenci)",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (enabled) previewNames else "En az 2 öğrenci gerekli ($previewNames)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (enabled) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Başlat",
                    tint = accent,
                )
            }
        }
    }
}
