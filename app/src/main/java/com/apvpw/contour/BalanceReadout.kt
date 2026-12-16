package com.apvpw.contour

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
    average: Double, previous: Double?, dark: Boolean = false, shown: () -> Double = { average }
) {
    val primary = if (dark) Mint else Ink
    val secondary = if (dark) PanelMuted else Muted
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier.weight(1f).clearAndSetSemantics { contentDescription = "Средний балл ${score(average)} из 10" },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AverageNumber(shown, dark)
                Text("/ 10", Modifier.padding(bottom = 5.dp), color = secondary, style = MaterialTheme.typography.bodyMedium)
            }
            Text("Средний балл", color = secondary, style = MaterialTheme.typography.bodyMedium)
        }

        if (previous != null) {
            val tint = when {
                previous == 0.0 -> secondary
                dark && previous < 0 -> CompareTone
                previous < 0 -> FocusTone
                dark -> primary
                else -> Accent
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(delta(previous, true), color = tint, style = MaterialTheme.typography.headlineMedium)
                Text("к прошлой оценке", color = secondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AverageNumber(shown: () -> Double, dark: Boolean) {
    Text(score(shown()), color = if (dark) Mint else Ink, fontSize = 42.sp, lineHeight = 46.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp, maxLines = 1)
}

@Composable
internal fun ScoreGrid(areas: List<Area>, scores: List<Int>, low: List<Int>, onArea: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val columns = if (maxWidth < 280.dp || scale > 1.27f) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            areas.indices.chunked(columns).forEach { group ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    group.forEach { index ->
                        val color = if (index in low) FocusTone else Accent
                        Column(
                            Modifier.weight(1f).heightIn(min = 50.dp).clip(ButtonShape)
                                .clickable(role = Role.Button) { onArea(index) }
                                .semantics { contentDescription = "${areas[index].name}, ${scores[index]} из 10" }
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(areas[index].short, Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.bodyLarge)
                                Text(scores[index].toString(), color = color, style = MaterialTheme.typography.titleMedium)
                            }
                            Box(Modifier.fillMaxWidth().height(4.dp).background(Rule, CircleShape)) {
                                Box(Modifier.fillMaxWidth(scores[index] / 10f).fillMaxHeight().background(color, CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
}
