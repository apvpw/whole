package com.apvpw.contour

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Composable
internal fun TrendChart(points: List<TrendPoint>, average: Boolean, color: Color) {
    var selected by rememberSaveable(points.size) { mutableIntStateOf(points.lastIndex) }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(points) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(340))
    }
    val positions = remember(points) {
        val first = points.first().time
        val last = points.last().time
        points.mapIndexed { index, point ->
            when {
                points.size == 1 -> .5f
                first == last -> index.toFloat() / points.lastIndex
                else -> ((point.time - first).toDouble() / (last - first)).toFloat()
            }
        }
    }
    val current = points[selected]
    val value = if (average) score(current.value) else current.value.toInt().toString()
    Text("$value из 10", style = MaterialTheme.typography.headlineMedium, color = color)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(154.dp).padding(vertical = 2.dp), verticalArrangement = Arrangement.SpaceBetween) {
            for (tick in listOf(10, 5, 1)) Text(tick.toString(), style = MaterialTheme.typography.labelMedium, color = Muted)
        }
        Canvas(
            Modifier.weight(1f).height(154.dp)
                .semantics { contentDescription = "График. ${moment(current.time)}, $value из 10." }
                .pointerInput(positions) {
                    detectTapGestures { tap ->
                        val inset = 8.dp.toPx()
                        val relative = (tap.x - inset) / (size.width - 2 * inset).coerceAtLeast(1f)
                        selected = positions.indices.minBy { abs(positions[it] - relative) }
                    }
                }
        ) {
            val x = 8.dp.toPx()
            val width = (size.width - 2 * x).coerceAtLeast(1f)
            val top = 9.dp.toPx()
            val bottom = size.height - top
            fun y(value: Double) = bottom - ((value - 1) / 9).toFloat() * (bottom - top)
            listOf(1, 5, 10).forEach { tick ->
                drawLine(Rule, Offset(x, y(tick.toDouble())), Offset(x + width, y(tick.toDouble())), 1.dp.toPx())
            }
            val coords = points.mapIndexed { index, point ->
                val end = y(point.value)
                Offset(x + positions[index] * width, bottom + (end - bottom) * reveal.value)
            }
            val focus = coords[selected]
            drawLine(color.copy(alpha = .30f), Offset(focus.x, top), Offset(focus.x, bottom), 1.dp.toPx())
            val path = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                coords.drop(1).forEach { lineTo(it.x, it.y) }
            }
            if (coords.size > 1) {
                val area = Path().apply {
                    moveTo(coords.first().x, bottom)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, bottom)
                    close()
                }
                drawPath(area, color.copy(alpha = .09f))
            }
            drawPath(path, color, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
            if (coords.size <= 40) coords.forEach { drawCircle(color, 2.6.dp.toPx(), it) }
            drawCircle(White, 5.dp.toPx(), focus)
            drawCircle(color, 5.dp.toPx(), focus, style = Stroke(2.dp.toPx()))
        }
    }
    if (points.size > 1) {
        val firstDay = shortDay(points.first().time)
        val lastDay = shortDay(points.last().time)
        val sameDay = firstDay == lastDay
        Row(Modifier.fillMaxWidth().padding(start = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (sameDay) clock(points.first().time) else firstDay, color = Muted, style = MaterialTheme.typography.labelMedium)
            Text(if (sameDay) clock(points.last().time) else lastDay, color = Muted, style = MaterialTheme.typography.labelMedium)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (points.size > 1) {
            IconButton({ selected-- }, enabled = selected > 0,
                modifier = Modifier.semantics { contentDescription = "Предыдущая точка графика" }) {
                GlyphIcon(Glyph.Back, if (selected > 0) Accent else Rule)
            }
        }
        Text(moment(current.time), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Muted)
        if (points.size > 1) {
            IconButton({ selected++ }, enabled = selected < points.lastIndex,
                modifier = Modifier.semantics { contentDescription = "Следующая точка графика" }) {
                GlyphIcon(Glyph.Next, if (selected < points.lastIndex) Accent else Rule)
            }
        }
    }
    if (points.size == 1) Text("Для линии динамики нужна ещё одна оценка.", color = Muted, style = MaterialTheme.typography.bodyMedium)
}
