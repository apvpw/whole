package com.apvpw.contour

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.*

private const val AxisCount = 8
private const val WheelRadius = 0.37f

private fun axisPoint(center: Offset, radius: Float, axis: Int): Offset {
    val angle = (axis - 2) * PI / 4
    return center + Offset(cos(angle).toFloat() * radius, sin(angle).toFloat() * radius)
}

private fun octagon(points: List<Offset>) = Path().apply {
    moveTo(points.first().x, points.first().y)
    points.drop(1).forEach { lineTo(it.x, it.y) }
    close()
}

@Composable
internal fun BalanceWheel(
    labels: List<String>,
    scores: List<Int>? = null,
    comparison: List<Int>? = null,
    active: Int? = null,
    showScores: Boolean = false,
    showLabels: Boolean = true,
    dark: Boolean = true,
    report: Boolean = false,
    focus: List<Int> = emptyList(),
    reveal: () -> Float = { 1f },
    description: String = "Колесо баланса",
    onAxis: ((Int) -> Unit)? = null
) {
    val grid = if (dark) PanelGrid else if (report) Accent.copy(alpha = .21f) else Rule
    val line = if (dark) Mint else Accent
    val second = if (dark) CompareTone else FocusTone
    val labelColor = if (dark) PanelMuted else Muted
    val currentTap by rememberUpdatedState(onAxis)
    val values = List(AxisCount) { index ->
        animateFloatAsState((scores?.get(index) ?: 0).toFloat(), tween(320), label = "Ось")
    }

    val displayedLabels = labels.mapIndexed { index, name ->
        val score = scores?.get(index)
        if (showScores && score != null && score > 0) "$name $score" else name
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (showLabels) WheelLabel(displayedLabels[0], active == 0, line, labelColor, Modifier, onAxis?.let { { it(0) } })
        Box(Modifier.widthIn(max = if (report) 360.dp else 340.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BoxWithConstraints(Modifier.widthIn(max = if (report) 348.dp else 312.dp).fillMaxWidth()) {
                val diameter = maxWidth
                Canvas(
                    Modifier.fillMaxWidth().aspectRatio(1.16f)
                        .semantics { contentDescription = description }
                        .then(if (onAxis == null) Modifier else Modifier.pointerInput(Unit) {
                            detectTapGestures { point ->
                                val dx = point.x - size.width / 2f
                                val dy = point.y - size.height / 2f
                                if (hypot(dx, dy) > 18.dp.toPx()) {
                                    val axis = ((atan2(dy, dx) / (PI / 4)).roundToInt() + 10) % AxisCount
                                    currentTap?.invoke(axis)
                                }
                            }
                        })
                ) {
                    val radius = size.minDimension * when {
                        !showLabels -> .45f
                        report && size.width < 300.dp.toPx() -> .33f
                        else -> WheelRadius
                    }
                    if (report) {
                        val tint = line.copy(alpha = .045f)
                        for (level in 10 downTo 2 step 2) {
                            drawPath(octagon(List(AxisCount) { axisPoint(center, radius * level / 10, it) }), tint)
                        }
                    }
                    if (showScores && scores?.any { it == 0 } == true) {
                        values.forEachIndexed { index, value ->
                            val length = radius * value.value / 10
                            if (length > 0) {
                                drawArc(line.copy(alpha = .22f), index * 45f - 104f, 28f, useCenter = true,
                                    topLeft = center - Offset(length, length), size = Size(length * 2, length * 2))
                            }
                        }
                    }
                    for (level in 2..10 step 2) {
                        val points = List(AxisCount) { axisPoint(center, radius * level / 10, it) }
                        drawPath(octagon(points), grid, style = Stroke(1.dp.toPx()))
                    }
                    repeat(AxisCount) { index ->
                        drawLine(if (active == index) line else grid, center, axisPoint(center, radius, index),
                            strokeWidth = (if (active == index) 1.5.dp else 1.dp).toPx())
                    }

                    if (scores != null) {
                        val progress = reveal()
                        val points = values.mapIndexed { index, value ->
                            val delay = if (report) index * .035f else 0f
                            val growth = ((progress - delay) / (1 - delay)).coerceIn(0f, 1f)
                            axisPoint(center, radius * value.value * growth / 10, index)
                        }
                        drawPath(octagon(points), line.copy(alpha = if (report) .23f else .20f))
                        drawPath(octagon(points), line, style = Stroke((if (report) 2.4.dp else 2.dp).toPx()))
                        points.forEachIndexed { index, point ->
                            if (scores[index] > 0 && progress > index * .035f) {
                                val color = if (index in focus) second else line
                                drawCircle(color, (if (active == index || index in focus) 4.dp else 2.6.dp).toPx(), point)
                                if (index in focus && report) {
                                    drawCircle(color, 6.dp.toPx(), point, style = Stroke(1.dp.toPx()))
                                }
                            }
                        }
                    }
                    if (comparison != null) {
                        val points = comparison.mapIndexed { index, value -> axisPoint(center, radius * value / 10, index) }
                        drawPath(octagon(points), second, style = Stroke(
                            2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                        ))
                    }
                }
                if (showLabels) {
                    val offset = diameter / 5.4f
                    WheelLabel(displayedLabels[7], active == 7, line, labelColor, Modifier.align(Alignment.TopStart).offset(y = offset / 3), onAxis?.let { { it(7) } })
                    WheelLabel(displayedLabels[1], active == 1, line, labelColor, Modifier.align(Alignment.TopEnd).offset(y = offset / 3), onAxis?.let { { it(1) } })
                    WheelLabel(displayedLabels[6], active == 6, line, labelColor, Modifier.align(Alignment.CenterStart), onAxis?.let { { it(6) } })
                    WheelLabel(displayedLabels[2], active == 2, line, labelColor, Modifier.align(Alignment.CenterEnd), onAxis?.let { { it(2) } })
                    WheelLabel(displayedLabels[5], active == 5, line, labelColor, Modifier.align(Alignment.BottomStart).offset(y = -offset / 3), onAxis?.let { { it(5) } })
                    WheelLabel(displayedLabels[3], active == 3, line, labelColor, Modifier.align(Alignment.BottomEnd).offset(y = -offset / 3), onAxis?.let { { it(3) } })
                }
            }
        }
        if (showLabels) WheelLabel(displayedLabels[4], active == 4, line, labelColor, Modifier, onAxis?.let { { it(4) } })
    }
}

@Composable
private fun WheelLabel(
    text: String, active: Boolean, line: Color, muted: Color, modifier: Modifier, onClick: (() -> Unit)?
) {
    Text(
        text, modifier.widthIn(max = 78.dp)
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)),
        style = MaterialTheme.typography.labelMedium, color = if (active) line else muted, textAlign = TextAlign.Center
    )
}
