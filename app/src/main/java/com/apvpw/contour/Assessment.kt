package com.apvpw.contour

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
internal fun Assessment(
    areas: List<Area>, model: ScreenModel, back: () -> Unit, saved: () -> Unit
) {
    var scores by rememberSaveable { mutableStateOf(IntArray(areas.size)) }
    var note by rememberSaveable { mutableStateOf("") }
    var active by rememberSaveable { mutableIntStateOf(0) }
    val complete = active == -1

    Column(Modifier.fillMaxSize()) {
        Page(Modifier.weight(1f)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(back, Modifier.semantics { contentDescription = "Назад" }) {
                        GlyphIcon(Glyph.Back)
                    }
                    Text("Новая оценка", style = MaterialTheme.typography.headlineMedium)
                }
            }

            item {
                AssessmentWheel(areas, scores, active) { active = it }
            }

            item {
                if (complete) {
                    Row(
                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Все сферы оценены", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        TextButton({ active = 0 }) { Text("Изменить") }
                    }
                } else {
                    val index = active
                    ScorePicker(areas[index], index, scores[index], areas.size,
                        previous = { active-- },
                        choose = { value ->
                            val updated = scores.copyOf().also { it[index] = value }
                            scores = updated
                            model.clearError()
                            // Если пользователь вернулся назад, продолжаем с ближайшей незаполненной сферы.
                            active = (index + 1 until updated.size).firstOrNull { updated[it] == 0 }
                                ?: updated.indexOfFirst { it == 0 }
                        }
                    )
                }
            }

            if (complete) {
                item {
                    OutlinedTextField(
                        value = note, onValueChange = { note = it; model.clearError() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Заметка (необязательно)") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        minLines = 2, maxLines = 5, shape = ButtonShape
                    )
                }
            }
        }

        if (complete) {
            Surface(color = White, shadowElevation = 2.dp) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InlineError(model.error)
                        PrimaryAction("Сохранить оценку", { model.addEntry(scores, note, saved) }, enabled = !model.busy)
                    }
                }
            }
        }
    }
}

@Composable
private fun AssessmentWheel(areas: List<Area>, scores: IntArray, active: Int, select: (Int) -> Unit) {
    val filled = scores.count { it > 0 }
    Column(
        Modifier.fillMaxWidth().background(Panel, PanelShape).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Колесо оценки", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = PanelText)
            Text("$filled из ${areas.size}", style = MaterialTheme.typography.labelLarge, color = Mint)
        }
        Box(Modifier.widthIn(max = 270.dp).fillMaxWidth()) {
            BalanceWheel(
                areas.map { it.short }, scores.toList(), active = active, showScores = true,
                description = "Колесо оценки. Заполнено $filled из ${areas.size}.", onAxis = select
            )
        }
        Row(Modifier.fillMaxWidth().height(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            scores.forEachIndexed { index, score ->
                val color = when {
                    score > 0 -> Mint
                    active == index -> PanelMuted
                    else -> PanelGrid
                }
                Box(Modifier.weight(1f).fillMaxHeight().background(color, ButtonShape))
            }
        }
    }
}

@Composable
private fun ScorePicker(area: Area, index: Int, score: Int, total: Int, previous: () -> Unit, choose: (Int) -> Unit) {
    Sheet {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Сфера ${index + 1} из $total", style = MaterialTheme.typography.labelMedium, color = Muted)
                Crossfade(area.name, label = "Текущая сфера") { name ->
                    Text(name, style = MaterialTheme.typography.titleLarge)
                }
            }
            if (index > 0) {
                IconButton(previous, Modifier.semantics { contentDescription = "Предыдущая сфера" }) {
                    GlyphIcon(Glyph.Back)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("1 — низко", color = Muted, style = MaterialTheme.typography.labelMedium)
            Text("10 — высоко", color = Muted, style = MaterialTheme.typography.labelMedium)
        }
        for (first in listOf(1, 6)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (value in first until first + 5) {
                    val selected = score == value
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp).clip(ButtonShape)
                            .background(if (selected) Accent else Paper)
                            .selectable(selected, role = Role.RadioButton) { choose(value) }
                            .semantics { contentDescription = "Оценка $value" }.padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(value.toString(), style = MaterialTheme.typography.titleMedium,
                            color = if (selected) White else Ink)
                    }
                }
            }
        }
    }
}

@Composable
internal fun OptionsDialog(
    title: String, onDismiss: () -> Unit, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) },
        text = { androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 360.dp), content = content) },
        confirmButton = { TextButton(onDismiss) { Text("Закрыть") } }
    )
}

internal fun androidx.compose.foundation.lazy.LazyListScope.OptionRow(
    label: String, supporting: String?, selected: Boolean, onClick: () -> Unit
) {
    item {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(selected, onClick = null)
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (supporting != null) Text(supporting, color = Muted)
        }
    }
}
