package com.apvpw.contour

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
    var picker by rememberSaveable { mutableStateOf(false) }

    Page {
        item { PageTitle("Новая оценка", "Оцените, насколько вы довольны каждой сферой сейчас.", back) }
        item {
            Sheet {
                Text("Сфера ${active + 1} из ${areas.size}", style = MaterialTheme.typography.bodyMedium, color = Muted)
                ChoiceButton(areas[active].name) { picker = true }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1 — низко", color = Muted, style = MaterialTheme.typography.labelMedium)
                    Text("10 — высоко", color = Muted, style = MaterialTheme.typography.labelMedium)
                }
                for (first in listOf(1, 6)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (value in first until first + 5) {
                            val selected = scores[active] == value
                            Box(
                                Modifier.weight(1f).heightIn(min = 48.dp).clip(ButtonShape)
                                    .background(if (selected) Accent else Paper)
                                    .selectable(selected, role = Role.RadioButton) {
                                        scores = scores.copyOf().also { it[active] = value }
                                        model.clearError()
                                    }.semantics { contentDescription = "Оценка $value" }.padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(value.toString(), style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) White else Ink)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ active-- }, enabled = active > 0) { Text("Предыдущая") }
                    TextButton({ active++ }, enabled = active < areas.lastIndex) { Text("Следующая") }
                }
            }
        }
        item {
            Sheet {
                Text("Колесо оценки", style = MaterialTheme.typography.titleMedium)
                BalanceWheel(areas.map { it.short }, scores.toList(), active = active, dark = false, onAxis = { active = it })
            }
        }
        item {
            OutlinedTextField(
                value = note, onValueChange = { note = it; model.clearError() },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Заметка (необязательно)") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                minLines = 2, maxLines = 5, shape = ButtonShape
            )
        }
        item { InlineError(model.error) }
        item { PrimaryAction("Сохранить оценку", { model.addEntry(scores, note, saved) }, enabled = !model.busy) }
    }

    if (picker) {
        OptionsDialog("Выберите сферу", onDismiss = { picker = false }) {
            areas.forEachIndexed { index, area ->
                OptionRow(area.name, scores[index].takeIf { it != 0 }?.toString(), active == index) {
                    active = index
                    picker = false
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
