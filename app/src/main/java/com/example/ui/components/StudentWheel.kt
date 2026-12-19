package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.data.Student
import com.example.ui.theme.ArenaAmber
import com.example.ui.theme.ArenaBgDark
import com.example.ui.theme.WheelPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun StudentWheel(
    students: List<Student>,
    spinTrigger: Int,
    onWinnerSelected: (Student) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(spinTrigger) {
        if (spinTrigger > 0 && students.isNotEmpty()) {
            val extraTurns = 360f * (5 + Random.nextInt(3))
            val randomOffset = Random.nextFloat() * 360f
            val target = rotation.value + extraTurns + randomOffset
            rotation.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = 3200,
                    easing = CubicBezierEasing(0.12f, 0.85f, 0.16f, 1.0f),
                )
            )
            // Pointer sits at top (-90 degrees = 270 degrees in Canvas coordinates)
            val count = students.size
            val sweep = 360f / count
            val normalized = ((270f - (rotation.value % 360f)) % 360f + 360f) % 360f
            val winnerIdx = (normalized / sweep).toInt().coerceIn(0, count - 1)
            onWinnerSelected(students[winnerIdx])
        }
    }

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ArenaBgDark.toArgb()
            textAlign = Paint.Align.RIGHT
            isFakeBoldText = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 340.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.44f
            val cx = size.width / 2f
            val cy = size.height / 2f
            val topLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Outer glowing ring
            drawCircle(
                color = ArenaAmber.copy(alpha = 0.25f),
                radius = radius + 12f,
                center = Offset(cx, cy),
                style = Stroke(width = 6f),
            )

            if (students.isEmpty()) {
                drawCircle(
                    color = Color(0xFF1D2542),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            } else {
                val count = students.size
                val sweep = 360f / count

                rotate(degrees = rotation.value, pivot = Offset(cx, cy)) {
                    for (i in 0 until count) {
                        val startAngle = i * sweep
                        val sliceColor = WheelPalette[i % WheelPalette.size]
                        drawArc(
                            color = sliceColor,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = topLeft,
                            size = arcSize,
                        )
                        drawArc(
                            color = ArenaBgDark,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 4f),
                        )

                        // Draw student label
                        val midAngle = startAngle + sweep / 2f
                        val labelText = students[i].name.take(if (count > 10) 10 else 14)
                        textPaint.textSize = (radius * (if (count > 12) 0.085f else 0.11f)).coerceIn(22f, 40f)
                        drawContext.canvas.nativeCanvas.save()
                        drawContext.canvas.nativeCanvas.translate(cx, cy)
                        drawContext.canvas.nativeCanvas.rotate(midAngle)
                        drawContext.canvas.nativeCanvas.drawText(
                            labelText,
                            radius * 0.87f,
                            textPaint.textSize / 3f,
                            textPaint,
                        )
                        drawContext.canvas.nativeCanvas.restore()
                    }
                }

                // Stud dots on rim
                val dotCount = minOf(maxOf(count, 8), 16)
                for (d in 0 until dotCount) {
                    val ang = (2.0 * PI * d) / dotCount
                    val dx = cx + (radius + 6f) * cos(ang).toFloat()
                    val dy = cy + (radius + 6f) * sin(ang).toFloat()
                    drawCircle(
                        color = if (d % 2 == 0) ArenaAmber else Color.White.copy(alpha = 0.7f),
                        radius = 4.5f,
                        center = Offset(dx, dy),
                    )
                }
            }

            // Center hub
            drawCircle(
                color = ArenaBgDark,
                radius = radius * 0.19f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = ArenaAmber,
                radius = radius * 0.16f,
                center = Offset(cx, cy),
                style = Stroke(width = 5f),
            )
            drawCircle(
                color = Color.White,
                radius = radius * 0.055f,
                center = Offset(cx, cy),
            )

            // Top pointer needle
            val pointerPath = Path().apply {
                moveTo(cx, cy - radius + 24f)
                lineTo(cx - 22f, cy - radius - 16f)
                lineTo(cx + 22f, cy - radius - 16f)
                close()
            }
            drawPath(path = pointerPath, color = ArenaAmber)
            drawPath(path = pointerPath, color = ArenaBgDark, style = Stroke(width = 3f))
        }
    }
}
