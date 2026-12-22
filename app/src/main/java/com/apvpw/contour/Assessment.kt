package com.apvpw.contour

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun Assessment(
    areas: List<Area>, model: ScreenModel, back: () -> Unit, saved: () -> Unit
) {
    var scores by rememberSaveable { mutableStateOf(IntArray(areas.size)) }
    var note by rememberSaveable { mutableStateOf("") }
    var active by rememberSaveable { mutableIntStateOf(0) }
    var focus by rememberSaveable { mutableIntStateOf(-1) }
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val requestExit = {
        if (!model.busy) {
            if (scores.any { it > 0 } || note.isNotEmpty()) confirmExit = true
            else back()
        }
    }
    BackHandler(onBack = requestExit)

    if (active == -1) {
        AssessmentResult(areas, scores, note, focus, model, changeNote = {
            note = it
            model.clearError()
        }, chooseFocus = { focus = it }, edit = { active = it }, back = requestExit, save = {
            model.addEntry(scores, note, focus, saved)
        })
    } else {
        Page {
            item { AssessmentHeader("Новая оценка", requestExit) }
            item { AssessmentWheel(areas, scores, active) { active = it } }
            item {
                val index = active
                ScorePicker(areas[index], index, scores[index],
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
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Выйти из оценки?") },
            text = { Text("Введённые баллы и заметка не сохранятся.") },
            confirmButton = {
                TextButton({
                    confirmExit = false
                    back()
                }) { Text("Выйти без сохранения", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmExit = false }) { Text("Продолжить") } }
        )
    }

}

@Composable
internal fun AssessmentHeader(title: String, back: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(back, Modifier.semantics { contentDescription = "Назад" }) {
            GlyphIcon(Glyph.Back)
        }
        Text(title, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun AssessmentWheel(areas: List<Area>, scores: IntArray, active: Int, select: (Int) -> Unit) {
    val filled = scores.count { it > 0 }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Оценено", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Ink)
            Text("$filled из ${areas.size}", style = MaterialTheme.typography.labelLarge, color = Accent)
        }
        Box(Modifier.fillMaxWidth()) {
            BalanceWheel(
                areas.map { it.short }, scores.toList(), active = active, showScores = true,
                description = "Колесо оценки. Заполнено $filled из ${areas.size}.", onAxis = select
            )
        }
        Row(Modifier.fillMaxWidth().height(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            scores.forEachIndexed { index, score ->
                val color = when {
                    score > 0 -> SphereStyles[index].fill
                    active == index -> SphereStyles[index].ink
                    else -> Rule
                }
                Box(Modifier.weight(1f).fillMaxHeight().background(color, ButtonShape))
            }
        }
    }
}

@Composable
private fun ScorePicker(area: Area, index: Int, score: Int, previous: () -> Unit, choose: (Int) -> Unit) {
    Sheet {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SphereBadge(index)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                            .background(if (selected) SphereStyles[index].ink else SphereStyles[index].fill.copy(alpha = .14f))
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
    title: String, onDismiss: () -> Unit, maxHeight: Dp = 360.dp,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) },
        text = { androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = maxHeight), content = content) },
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
