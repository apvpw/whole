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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
internal fun BalanceWheel(
    labels: List<String>,
    scores: List<Int>? = null,
    comparison: List<Int>? = null,
    active: Int? = null,
    showScores: Boolean = false,
    showLabels: Boolean = true,
    focus: List<Int> = emptyList(),
    reveal: () -> Float = { 1f },
    description: String = "Колесо баланса",
    onAxis: ((Int) -> Unit)? = null
) {
    val tap by rememberUpdatedState(onAxis)
    val values = List(8) { index ->
        animateFloatAsState((scores?.get(index) ?: 0).toFloat(), tween(340), label = labels[index])
    }
    val other = comparison?.mapIndexed { index, score ->
        animateFloatAsState(score.toFloat(), tween(340), label = "Сравнение ${labels[index]}")
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.widthIn(max = 404.dp).fillMaxWidth()) {
            val availableWidth = this.maxWidth
            val namesFit = showLabels && availableWidth >= 278.dp && LocalDensity.current.fontScale <= 1.3f
            val diameter = if (namesFit) (availableWidth - 114.dp).coerceIn(164.dp, 280.dp)
                else (availableWidth - 16.dp).coerceIn(130.dp, 252.dp)
            val labelWidth = if (namesFit) ((availableWidth - diameter) / 2 + 5.dp).coerceAtLeast(58.dp) else 0.dp
            val offset = diameter * .15f
            Box(Modifier.fillMaxWidth().height(diameter + if (namesFit) 78.dp else 12.dp)) {
                Canvas(
                    Modifier.align(Alignment.Center).size(diameter)
                        .semantics {
                            contentDescription = description
                            if (onAxis != null) {
                                customActions = labels.mapIndexed { index, label ->
                                    CustomAccessibilityAction("$label, открыть") { tap?.invoke(index); true }
                                }
                            }
                        }
                        .then(if (onAxis == null) Modifier else Modifier.pointerInput(Unit) {
                            detectTapGestures { point ->
                                val offsetFromCenter = point - Offset(size.width / 2f, size.height / 2f)
                                val distance = offsetFromCenter.getDistance()
                                if (distance > 5.dp.toPx() && distance <= min(size.width, size.height) / 2f) {
                                    val index = ((atan2(offsetFromCenter.y, offsetFromCenter.x) * 4 / PI).roundToInt() + 10) % 8
                                    tap?.invoke(index)
                                }
                            }
                        })
                ) {
                    val outer = size.minDimension / 2 - 3.dp.toPx()
                    fun radius(score: Float) = outer * score / 10f
                    val progress = reveal()
                    val radii = values.mapIndexed { index, value ->
                        val delay = index * .035f
                        radius(value.value * ((progress - delay) / (1 - delay)).coerceIn(0f, 1f))
                    }

                    for (index in 0..7) {
                        val style = SphereStyles[index]
                        val start = index * 45f - 111.5f
                        val sweep = 43f
                        drawArc(style.fill.copy(alpha = if (index == active) .17f else .055f), start, sweep, true,
                            center - Offset(outer, outer), Size(outer*2,outer*2))
                        val length = radii[index]
                        if (length > 0) {
                            drawArc(style.fill, start, sweep, true,
                                center - Offset(length,length), Size(length*2,length*2))
                        }
                    }
                    for (level in 1..10) {
                        val ring = radius(level.toFloat())
                        drawCircle(Ink.copy(alpha = if (level == 10) .25f else .14f), ring,
                            style = Stroke((if (level == 10) 1.dp else .65.dp).toPx()))
                    }
                    for (index in 0..7) {
                        val side = index * 45f - 112.5f
                        val angle = side * PI / 180
                        drawLine(White, center,
                            center + Offset(cos(angle).toFloat()*outer,sin(angle).toFloat()*outer),
                            1.6.dp.toPx())
                        val style = SphereStyles[index]
                        val length = radii[index]
                        if (index == active) {
                            drawArc(style.ink, side+1f, 43f, true, center-Offset(outer,outer), Size(outer*2,outer*2),
                                style=Stroke(1.7.dp.toPx()))
                        } else if (index in focus && length > 0) {
                            val angleMiddle = (index * 45f - 90f) * PI / 180
                            val dot = center + Offset(cos(angleMiddle).toFloat()*length,sin(angleMiddle).toFloat()*length)
                            drawCircle(White, 3.8.dp.toPx(), dot)
                            drawCircle(style.ink, 2.5.dp.toPx(), dot)
                        }
                        if (other != null) {
                            val previous = radius(other[index].value)
                            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                            // Пунктир показывает радиус предыдущей записи.
                            drawArc(Ink, side+1.5f, 42f, true, center-Offset(previous,previous), Size(previous*2,previous*2),
                                style=Stroke(1.8.dp.toPx(),pathEffect=dash))
                        }
                    }
                }
                if (namesFit) {
                    for (index in labels.indices) {
                        val placement = when (index) {
                            0 -> Modifier.align(Alignment.TopCenter)
                            1 -> Modifier.align(Alignment.TopEnd).padding(top = offset, end = 7.dp)
                            2 -> Modifier.align(Alignment.CenterEnd)
                            3 -> Modifier.align(Alignment.BottomEnd).padding(bottom = offset, end = 7.dp)
                            4 -> Modifier.align(Alignment.BottomCenter)
                            5 -> Modifier.align(Alignment.BottomStart).padding(bottom = offset, start = 7.dp)
                            6 -> Modifier.align(Alignment.CenterStart)
                            else -> Modifier.align(Alignment.TopStart).padding(top = offset, start = 7.dp)
                        }
                        val width = if (index == 0 || index == 4) 112.dp else labelWidth
                        WheelLabel(index, labels[index], if (showScores) scores?.get(index) else null,
                            active, placement.width(width), onAxis?.let { { it(index) } })
                    }
                }
            }
        }
    }
}

@Composable
private fun WheelLabel(index: Int, name: String, value: Int?, active: Int?, modifier: Modifier, click: (() -> Unit)?) {
    val color = if (active == null || active == index) SphereStyles[index].ink else Muted
    Column(
        modifier.then(if (click == null) Modifier else Modifier.clickable(role = Role.Button, onClick = click)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SphereIcon(index, color, Modifier.size(19.dp))
        Spacer(Modifier.height(2.dp))
        Text(if (value != null && value > 0) "$name $value" else name,
            style = MaterialTheme.typography.labelMedium, color = if (active == index) color else Ink,
            textAlign = TextAlign.Center)
    }
}
