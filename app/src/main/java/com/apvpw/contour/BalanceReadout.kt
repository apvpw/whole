package com.apvpw.contour

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun BalanceReadout(
    average: Double, previous: Double?, focusName: String? = null,
    onChooseFocus: (() -> Unit)? = null, shown: () -> Double = { average }
) {
    val showFocus = focusName != null || onChooseFocus != null
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stack = this.maxWidth < 255.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
        if (stack) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AverageReading(average, previous, shown)
                if (showFocus) {
                    HorizontalDivider(color = Rule)
                    FocusReading(focusName, onChooseFocus, Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) { AverageReading(average, previous, shown) }
                if (showFocus) {
                    Box(Modifier.width(1.dp).height(52.dp).background(Rule))
                    FocusReading(focusName, onChooseFocus, Modifier.weight(.72f))
                }
            }
        }
    }
}

@Composable
private fun AverageReading(average: Double, previous: Double?, shown: () -> Double) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.clearAndSetSemantics { contentDescription = "Средний балл ${score(average)} из 10" },
            verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AverageNumber(shown)
            Text("из 10", Modifier.padding(bottom = 5.dp), color = Ink, style = MaterialTheme.typography.titleMedium)
        }
        Text("Средний баланс", color = Muted, style = MaterialTheme.typography.bodyMedium)
        if (previous != null) {
            val color = if (previous < 0) FocusTone else if (previous == 0.0) Muted else SphereStyles[0].ink
            Text("${delta(previous, true)} к прошлой оценке", color = color, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun FocusReading(name: String?, choose: (() -> Unit)?, modifier: Modifier) {
    Column(
        modifier.heightIn(min = 52.dp)
            .then(if (choose != null) Modifier.clickable(role = Role.Button, onClick = choose) else Modifier),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Мой фокус", color = Muted, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name ?: "Выбрать", Modifier.weight(1f),
                color = Accent, style = MaterialTheme.typography.titleMedium)
            if (choose != null) GlyphIcon(Glyph.Next, Accent, Modifier.size(16.dp))
        }
    }
}

@Composable
private fun AverageNumber(shown: () -> Double) {
    Text(score(shown()), color = Ink, fontSize = 37.sp, lineHeight = 42.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-1).sp, maxLines = 1)
}

@Composable
internal fun ScoreGrid(areas: List<Area>, scores: List<Int>, onArea: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val columns = if (this.maxWidth < 280.dp || scale > 1.27f) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            areas.indices.chunked(columns).forEach { group ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    group.forEach { index ->
                        val style = SphereStyles[index]
                        Column(
                            Modifier.weight(1f).heightIn(min = 48.dp).clip(ButtonShape)
                                .clickable(role = Role.Button) { onArea(index) }
                                .semantics { contentDescription = "${areas[index].name}, ${scores[index]} из 10" }
                                .padding(horizontal = 4.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                SphereIcon(index, style.ink, Modifier.size(16.dp))
                                Text(areas[index].short, Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.bodyMedium)
                                Text(scores[index].toString(), color = style.ink, style = MaterialTheme.typography.titleMedium)
                            }
                            SphereBar(index, scores[index])
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SphereBar(index: Int, value: Int) {
    Box(Modifier.fillMaxWidth().height(8.dp).background(Rule, CircleShape)) {
        Box(Modifier.fillMaxWidth(value / 10f).fillMaxHeight().background(SphereStyles[index].fill, CircleShape))
    }
}

@Composable
internal fun SphereRow(index: Int, area: Area, value: Int, status: String? = null, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SphereBadge(index)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(area.name, style = MaterialTheme.typography.titleMedium)
                    if (status != null) Text(status, color = Muted, style = MaterialTheme.typography.labelMedium)
                }
                Text("$value из 10", color = Ink, style = MaterialTheme.typography.bodyMedium)
            }
            SphereBar(index, value)
        }
    }
}
