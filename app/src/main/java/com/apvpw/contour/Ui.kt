package com.apvpw.contour

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val Russian = Locale.forLanguageTag("ru-RU")
private fun timeFormat(pattern: String) = DateTimeFormatter.ofPattern(pattern, Russian).withZone(ZoneId.systemDefault())
internal fun day(time: Long) = timeFormat("d MMMM yyyy").format(Instant.ofEpochMilli(time))
internal fun moment(time: Long) = timeFormat("d MMMM yyyy, HH:mm:ss").format(Instant.ofEpochMilli(time))
internal fun clock(time: Long) = timeFormat("HH:mm:ss").format(Instant.ofEpochMilli(time))
internal fun shortDay(time: Long) = timeFormat("dd.MM.yy").format(Instant.ofEpochMilli(time))
internal fun score(value: Double) = String.format(Russian, "%.1f", value)
internal fun delta(value: Double, decimal: Boolean) = when {
    value > 0 -> "+" + if (decimal) score(value) else value.toInt().toString()
    value < 0 -> "−" + if (decimal) score(-value) else (-value).toInt().toString()
    else -> "0"
}

internal val ButtonShape = RoundedCornerShape(12.dp)
internal val PanelShape = RoundedCornerShape(16.dp)

internal enum class Glyph { Wheel, History, Goal, Plus, Back, Next, Down, Check, Edit, Delete, Note }

@Composable
internal fun GlyphIcon(glyph: Glyph, color: Color = Accent, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val stroke = 1.65.dp.toPx()
        fun point(x: Float, y: Float) = Offset(size.width * x / 24, size.height * y / 24)
        fun line(x1: Int, y1: Int, x2: Int, y2: Int) {
            drawLine(color, point(x1.toFloat(), y1.toFloat()), point(x2.toFloat(), y2.toFloat()), stroke, StrokeCap.Round)
        }
        fun ring(radius: Float) = drawCircle(color, size.width * radius / 24, style = Stroke(stroke))
        when (glyph) {
            Glyph.Wheel -> {
                ring(9f)
                val path = Path().apply {
                    moveTo(size.width / 2, size.height * .23f)
                    lineTo(size.width * .74f, size.height * .44f)
                    lineTo(size.width * .58f, size.height * .75f)
                    lineTo(size.width * .29f, size.height * .60f)
                    close()
                }
                drawPath(path, color, style = Stroke(stroke))
            }
            Glyph.History -> {
                line(4, 4, 4, 20); line(4, 20, 21, 20)
                line(7, 15, 12, 10); line(12, 10, 16, 13); line(16, 13, 21, 6)
            }
            Glyph.Goal -> {
                ring(9f); ring(5.5f)
                drawCircle(color, stroke)
            }
            Glyph.Plus -> { line(12, 5, 12, 19); line(5, 12, 19, 12) }
            Glyph.Back -> { line(15, 5, 8, 12); line(8, 12, 15, 19) }
            Glyph.Next -> { line(9, 5, 16, 12); line(16, 12, 9, 19) }
            Glyph.Down -> { line(6, 9, 12, 15); line(12, 15, 18, 9) }
            Glyph.Check -> { line(5, 12, 10, 17); line(10, 17, 19, 7) }
            Glyph.Edit -> {
                line(5, 19, 9, 18); line(5, 19, 6, 15); line(6, 15, 16, 5)
                line(16, 5, 20, 9); line(20, 9, 9, 18); line(14, 7, 18, 11)
            }
            Glyph.Delete -> {
                line(4, 6, 20, 6); line(9, 3, 15, 3); line(6, 6, 7, 21)
                line(7, 21, 17, 21); line(17, 21, 18, 6); line(10, 10, 10, 17); line(14, 10, 14, 17)
            }
            Glyph.Note -> {
                drawRect(color, point(5f, 4f), Size(size.width * 14 / 24, size.height * 16 / 24), style = Stroke(stroke))
                line(8, 9, 16, 9); line(8, 13, 14, 13)
            }
        }
    }
}

@Composable
internal fun Page(modifier: Modifier = Modifier, spacing: Dp = 16.dp, content: LazyListScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val gutter = if (this.maxWidth < 360.dp) 16.dp else 20.dp
        LazyColumn(Modifier.widthIn(max = 600.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = gutter, end = gutter, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}

@Composable
internal fun PageTitle(title: String, subtitle: String? = null, back: (() -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (back != null) {
            TextButton(back, contentPadding = PaddingValues(horizontal = 4.dp)) {
                GlyphIcon(Glyph.Back)
                Spacer(Modifier.width(4.dp))
                Text("Назад")
            }
        }
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = Muted)
    }
}

@Composable
internal fun SectionTitle(title: String, description: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (description != null) Text(description, style = MaterialTheme.typography.bodyMedium, color = Muted)
    }
}

@Composable
internal fun PrimaryAction(label: String, onClick: () -> Unit, icon: Glyph? = null, enabled: Boolean = true) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled, shape = ButtonShape) {
        if (icon != null) {
            GlyphIcon(icon, if (enabled) White else Muted)
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun Sheet(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(White, PanelShape).border(1.dp, Rule, PanelShape).padding(padding),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
internal fun EmptySection(icon: Glyph, title: String, body: String) {
    Sheet {
        Box(Modifier.size(42.dp).background(Wash, ButtonShape), contentAlignment = Alignment.Center) { GlyphIcon(icon) }
        SectionTitle(title)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = Muted)
    }
}

@Composable
internal fun InlineError(text: String?) {
    if (text != null) Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun ChoiceButton(
    title: String, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 50.dp).border(1.dp, Rule, ButtonShape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        GlyphIcon(Glyph.Down, Muted)
    }
}
