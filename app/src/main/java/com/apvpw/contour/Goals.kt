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
internal fun Goals(
    data: Snapshot, model: ScreenModel, completed: Boolean, showCompleted: (Boolean) -> Unit,
    add: () -> Unit, edit: (Goal) -> Unit
) {
    var removing by rememberSaveable { mutableIntStateOf(0) }
    val goals = if (completed) data.doneGoals else data.activeGoals
    val toRemove = goals.firstOrNull { it.id == removing }

    Page {
        item { PageTitle("Цели") }
        item { PrimaryAction("Новая цель", add, Glyph.Plus, enabled = !model.busy) }
        item {
            Row(
                Modifier.fillMaxWidth().background(White, ButtonShape).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GoalFilter("В работе", !completed, Modifier.weight(1f)) {
                    showCompleted(false)
                    model.clearError()
                }
                GoalFilter("Завершены", completed, Modifier.weight(1f)) {
                    showCompleted(true)
                    model.clearError()
                }
            }
        }
        if (model.error != null) item { InlineError(model.error) }
        if (goals.isEmpty()) {
            item {
                if (completed) EmptySection(Glyph.Check, "Завершённых целей пока нет", "Здесь появятся выполненные цели.")
                else EmptySection(Glyph.Goal, "В работе нет целей", "Добавьте цель для любой сферы.")
            }
        }
        items(goals.size, key = { goals[it].id }) { index ->
            val goal = goals[index]
            Sheet {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SphereBadge(goal.area)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(data.areas[goal.area].name, color = SphereStyles[goal.area].ink, style = MaterialTheme.typography.labelLarge)
                        Text(goal.title, style = MaterialTheme.typography.titleLarge)
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        { model.toggleGoal(goal.id) }, Modifier.weight(1f),
                        enabled = !model.busy, contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        if (!goal.done) {
                            GlyphIcon(Glyph.Check)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (goal.done) "Вернуть в работу" else "Завершить")
                    }
                    IconButton(
                        { edit(goal) }, enabled = !model.busy,
                        modifier = Modifier.semantics { contentDescription = "Редактировать цель" }
                    ) { GlyphIcon(Glyph.Edit) }
                    IconButton(
                        { removing = goal.id }, enabled = !model.busy,
                        modifier = Modifier.semantics { contentDescription = "Удалить цель" }
                    ) { GlyphIcon(Glyph.Delete, Muted) }
                }
            }
        }
    }

    if (toRemove != null) {
        AlertDialog(
            onDismissRequest = { removing = 0 },
            title = { Text("Удалить цель?") },
            text = { Text(toRemove.title) },
            confirmButton = {
                TextButton({
                    removing = 0
                    model.removeGoal(toRemove.id)
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ removing = 0 }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun GoalFilter(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 48.dp).clip(ButtonShape).background(if (selected) Wash else White)
            .selectable(selected, role = Role.Tab, onClick = onClick).padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Accent else Muted, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun GoalEditor(
    areas: List<Area>, goal: Goal?, suggestedArea: Int, model: ScreenModel,
    back: () -> Unit, saved: () -> Unit
) {
    var area by rememberSaveable { mutableIntStateOf(goal?.area ?: suggestedArea) }
    var title by rememberSaveable { mutableStateOf(goal?.title.orEmpty()) }
    var picker by rememberSaveable { mutableStateOf(false) }

    Page {
        item { PageTitle(if (goal == null) "Новая цель" else "Редактировать цель", back = back) }
        item {
            Sheet {
                Text("Сфера", style = MaterialTheme.typography.labelLarge)
                ChoiceButton(areas.getOrNull(area)?.name ?: "Выберите сферу") { picker = true }
                OutlinedTextField(
                    value = title, onValueChange = { title = it; model.clearError() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название цели") }, supportingText = { Text("До 100 символов") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    minLines = 2, maxLines = 4, shape = ButtonShape
                )
            }
        }
        item { InlineError(model.error) }
        item {
            PrimaryAction("Сохранить цель", { model.saveGoal(goal?.id ?: 0, area, title, saved) }, enabled = !model.busy)
        }
    }

    if (picker) {
        OptionsDialog("Выберите сферу", { picker = false }) {
            areas.forEachIndexed { index, item ->
                OptionRow(item.name, null, area == index) {
                    area = index
                    picker = false
                    model.clearError()
                }
            }
        }
    }
}
