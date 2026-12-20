package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiGenState
import com.example.data.JsonParseResult
import com.example.data.JsonQuizParser
import com.example.data.QuizDocument
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalArenaAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun JsonLabScreen(
    aiGenState: AiGenState,
    editorText: String,
    validation: JsonParseResult,
    onEditorTextChange: (String) -> Unit,
    onFormatJson: () -> Unit,
    onSaveToCloud: () -> Unit,
    onGenerateWithGemini: (String, Int, String, Int) -> Unit,
    onGenerateFromPhoto: (Uri, String, Int, String, Int) -> Unit,
    onPlayQuiz: (QuizDocument) -> Unit,
    onPreviewHtml: (QuizDocument) -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val accents = LocalArenaAccents.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var topic by remember { mutableStateOf("") }
    var questionCountText by remember { mutableStateOf("6") }
    var difficulty by remember { mutableStateOf("orta") }
    var timePerQText by remember { mutableStateOf("20") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri
        }
    }

    LaunchedEffect(selectedPhotoUri) {
        val uri = selectedPhotoUri
        previewBitmap = if (uri == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val src = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                            val maxSide = maxOf(info.size.width, info.size.height)
                            if (maxSide > 480) {
                                val scale = 480f / maxSide.toFloat()
                                decoder.setTargetSize(
                                    (info.size.width * scale).toInt().coerceAtLeast(1),
                                    (info.size.height * scale).toInt().coerceAtLeast(1),
                                )
                            }
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }
                }.getOrNull()
            }
        }
    }

    val parsedCount = questionCountText.toIntOrNull()
    val parsedTime = timePerQText.toIntOrNull()
    val isCountValid = parsedCount != null && parsedCount in 1..30
    val isTimeValid = parsedTime != null && parsedTime in 5..120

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
            item {
                Column {
                    Text(
                        text = "JSON & Gemini Lab",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Gemini ile test üret, JSON yapıştır/doğrula veya HTML'e aktar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Gemini AI Generator Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accents.cyanSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = accents.cyan,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gemini JSON Test Üretici",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Yapılandırılmış responseSchema ile garantili geçerli JSON",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = {
                                Text(
                                    if (selectedPhotoUri != null) "Ek odak notu (isteğe bağlı)"
                                    else "Konu veya Ders"
                                )
                            },
                            placeholder = { Text("Örn: 9. Sınıf Biyoloji Hücre Bölünmesi") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gemini_topic_input"),
                        )

                        Spacer(Modifier.height(10.dp))

                        // Zero-permission Android Photo Picker (Photo -> Quiz!)
                        val activePhoto = selectedPhotoUri
                        if (activePhoto == null) {
                            Surface(
                                color = accents.goldSoft.copy(alpha = 0.42f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("pick_quiz_photo_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = "Fotoğraf seç",
                                        tint = accents.gold,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Fotoğraftan Test Üret (Yeni!)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Kitap sayfası, defter notu veya tahta fotoğrafı seç",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = accents.goldSoft.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    val bmp = previewBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Seçilen test fotoğrafı",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(accents.goldSoft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AddPhotoAlternate,
                                                contentDescription = null,
                                                tint = accents.gold,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Fotoğraf seçildi",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Gemini görseli okuyup soru üretecek",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = accents.gold,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text("Değiştir", maxLines = 1)
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = { selectedPhotoUri = null },
                                        modifier = Modifier.testTag("clear_quiz_photo_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Fotoğrafı kaldır",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Question Count (preset chips + keyboard input)
                        Text(
                            text = "Soru Sayısı (1–30)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(5, 6, 8, 10).forEach { count ->
                                SelectPill(
                                    label = "$count",
                                    selected = parsedCount == count,
                                    accent = accents.cyan,
                                    onClick = { questionCountText = count.toString() },
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = questionCountText,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }.take(2)
                                    questionCountText = digits
                                },
                                label = { Text("Soru Sayısı") },
                                placeholder = { Text("1–30") },
                                suffix = { Text("soru") },
                                singleLine = true,
                                isError = questionCountText.isNotEmpty() && !isCountValid,
                                supportingText = if (questionCountText.isNotEmpty() && !isCountValid) {
                                    { Text("1–30 arası girin") }
                                } else null,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("question_count_input"),
                            )
                            OutlinedTextField(
                                value = timePerQText,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }.take(3)
                                    timePerQText = digits
                                },
                                label = { Text("Soru Süresi") },
                                placeholder = { Text("5–120") },
                                suffix = { Text("sn") },
                                singleLine = true,
                                isError = timePerQText.isNotEmpty() && !isTimeValid,
                                supportingText = if (timePerQText.isNotEmpty() && !isTimeValid) {
                                    { Text("5–120 sn arası") }
                                } else null,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("time_per_question_input"),
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        // Difficulty & Quick Time presets
                        Text(
                            text = "Zorluk & Hızlı Süre",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("kolay", "orta", "zor")) { diff ->
                                SelectPill(
                                    label = diff.replaceFirstChar { it.uppercase() },
                                    selected = difficulty == diff,
                                    accent = accents.gold,
                                    onClick = { difficulty = diff },
                                )
                            }
                            items(listOf(15, 20, 30, 45, 60)) { sec ->
                                SelectPill(
                                    label = "${sec} sn",
                                    selected = parsedTime == sec,
                                    accent = accents.correct,
                                    onClick = { timePerQText = sec.toString() },
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        val isGenerating = aiGenState is AiGenState.Loading || aiGenState is AiGenState.Streaming
                        Button(
                            onClick = {
                                val finalCount = (parsedCount ?: 6).coerceIn(1, 30)
                                val finalTime = (parsedTime ?: 20).coerceIn(5, 120)
                                questionCountText = finalCount.toString()
                                timePerQText = finalTime.toString()
                                val photo = selectedPhotoUri
                                if (photo != null) {
                                    onGenerateFromPhoto(photo, topic, finalCount, difficulty, finalTime)
                                } else {
                                    onGenerateWithGemini(topic, finalCount, difficulty, finalTime)
                                }
                            },
                            enabled = !isGenerating && isCountValid && isTimeValid,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_gemini_quiz_button"),
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    if (selectedPhotoUri != null) "Fotoğraftan Soru Üretiliyor..."
                                    else "Gemini JSON Üretiyor..."
                                )
                            } else {
                                Icon(
                                    imageVector = if (selectedPhotoUri != null) Icons.Default.AddPhotoAlternate else Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (selectedPhotoUri != null) "Fotoğraftan Test Üret"
                                    else "Gemini ile Test Üret"
                                )
                            }
                        }

                        // AI Status
                        when (aiGenState) {
                            is AiGenState.Streaming -> {
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0A0D1A))
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = aiGenState.partialText.takeLast(240),
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp,
                                            color = accents.cyan,
                                        ),
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            is AiGenState.Success -> {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = accents.correctSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = accents.correct, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "\"${aiGenState.quiz.title}\" hazır! (${aiGenState.quiz.questions.size} soru)",
                                            color = accents.correct,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            is AiGenState.Error -> {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = accents.heartSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = accents.heart, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = aiGenState.message,
                                            color = accents.heart,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }

            // Copyable Prompt Shortcut
            item {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(JsonQuizParser.GEMINI_PROMPT_TEMPLATE))
                        onCopyFeedback("Gemini prompt şablonu panoya kopyalandı!")
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accents.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_gemini_prompt_button"),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Harici Sohbet İçin Gemini Promptu Kopyala")
                }
            }

            // Raw JSON Editor & Live Validator
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        1.dp,
                        if (validation is JsonParseResult.Valid) accents.correct.copy(alpha = 0.45f)
                        else accents.heart.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (validation is JsonParseResult.Valid) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (validation is JsonParseResult.Valid) accents.correct else accents.heart,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when (validation) {
                                        is JsonParseResult.Valid -> "Geçerli JSON • ${validation.quiz.questions.size} soru"
                                        is JsonParseResult.Invalid -> validation.errorTitle
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (validation is JsonParseResult.Valid) accents.correct else accents.heart,
                                )
                            }
                            OutlinedButton(
                                onClick = onFormatJson,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Düzenle", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (validation is JsonParseResult.Invalid) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = accents.heartSoft.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = validation.errorDetail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accents.heart,
                                    )
                                    Text(
                                        text = "İpucu: ${validation.hint}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = editorText,
                            onValueChange = onEditorTextChange,
                            placeholder = {
                                Text(
                                    text = "JSON test verisini buraya yapıştırın veya yukarıdan Gemini ile üretin...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                )
                            },
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = Color(0xFFD1FAE5),
                            ),
                            minLines = 8,
                            maxLines = 16,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A0D1A))
                                .testTag("json_editor_input"),
                        )

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (validation is JsonParseResult.Valid) onPlayQuiz(validation.quiz)
                                },
                                enabled = validation is JsonParseResult.Valid,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accents.gold,
                                    contentColor = Color(0xFF1F1400),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("run_json_quiz_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Çalıştır")
                            }
                            OutlinedButton(
                                onClick = onSaveToCloud,
                                enabled = validation is JsonParseResult.Valid,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Kaydet")
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                if (validation is JsonParseResult.Valid) onPreviewHtml(validation.quiz)
                            },
                            enabled = validation is JsonParseResult.Valid,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, accents.cyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("preview_html_from_lab_button"),
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = accents.cyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("HTML Uygulaması Olarak Önizle & Paylaş", color = accents.cyan)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun SelectPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) accent else Color.Transparent),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable { onClick() },
    ) {
        Text(
            text = label,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
