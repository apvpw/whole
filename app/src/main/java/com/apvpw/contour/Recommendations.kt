package com.apvpw.contour

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun FocusDialog(
    areas: List<Area>, scores: List<Int>, selected: Int, close: () -> Unit, choose: (Int) -> Unit
) {
    OptionsDialog("Выберите фокус", close, maxHeight = 480.dp) {
        areas.forEachIndexed { index, area ->
            item {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .selectable(selected == index, role = Role.RadioButton) { choose(index) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RadioButton(selected == index, onClick = null)
                    SphereIcon(index, SphereStyles[index].ink)
                    Text(area.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text("${scores[index]}/10", color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (selected >= 0) {
            item {
                TextButton({ choose(-1) }, Modifier.fillMaxWidth()) { Text("Убрать фокус") }
            }
        }
    }
}

@Composable
internal fun FocusAdvice(areas: List<Area>, guidance: Guidance, focus: Int) {
    if (focus < 0) return
    Sheet(padding = 12.dp) {
        Text("Совет для моего фокуса", style = MaterialTheme.typography.labelLarge, color = Muted)
        AdviceRow(areas, guidance, focus)
    }
}

@Composable
internal fun Recommendations(areas: List<Area>, guidance: Guidance, except: Int = -1) {
    val suggestions = guidance.suggested.filter { it != except }
    if (suggestions.isEmpty() && guidance.general.isBlank()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Рекомендации по оценке", style = MaterialTheme.typography.titleLarge)
        if (guidance.general.isNotBlank()) {
            Text(guidance.general, style = MaterialTheme.typography.bodyLarge)
        }
        suggestions.forEach { index ->
            AdviceRow(areas, guidance, index)
            if (index != suggestions.last()) HorizontalDivider(color = Rule)
        }
    }
}

@Composable
private fun AdviceRow(areas: List<Area>, guidance: Guidance, index: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        SphereBadge(index, Modifier.size(38.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(areas[index].name, style = MaterialTheme.typography.titleMedium, color = SphereStyles[index].ink)
            Text(guidance.tips[index], style = MaterialTheme.typography.bodyLarge)
        }
    }
}
