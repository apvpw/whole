package com.apvpw.contour

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun Overview(data: Snapshot, start: () -> Unit, newGoal: ((Int) -> Unit)? = null, openHistory: () -> Unit) {
    val latest = data.entries.firstOrNull()
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var showNote by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Page(Modifier.weight(1f), spacing = 10.dp) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Баланс", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold)
                    IconButton(openHistory, Modifier.semantics { contentDescription = "Открыть историю" }) {
                        GlyphIcon(Glyph.History, Ink, Modifier.size(26.dp))
                    }
                }
                HorizontalDivider(color = Rule, modifier = Modifier.padding(top = 5.dp))
            }
            item {
                BalanceWheel(
                    labels = data.areas.map { it.short },
                    scores = latest?.scores,
                    focus = latest?.low.orEmpty(),
                    description = if (latest == null) "Колесо пока без оценок" else "Колесо по восьми сферам",
                    onAxis = if (latest == null) null else { index -> selected = index }
                )
            }
            if (latest != null) {
                item {
                    Sheet(padding = 12.dp) {
                        BalanceReadout(latest.average, latest.previous?.average, latest.low.size)
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Сферы жизни", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        if (latest.low.isNotEmpty()) {
                            TextButton({ selected = latest.low.first() }) { Text("Совет") }
                        }
                    }
                    Column {
                        data.areas.forEachIndexed { index, area ->
                            SphereRow(index, area, latest.scores[index]) { selected = index }
                            if (index != data.areas.lastIndex) HorizontalDivider(color = Rule)
                        }
                    }
                }
                if (latest.note.isNotBlank()) {
                    item {
                        TextButton({ showNote = true }) {
                            GlyphIcon(Glyph.Note, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Заметка")
                        }
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Восемь сфер жизни", style = MaterialTheme.typography.titleLarge)
                        Text("Поставьте первые оценки от 1 до 10.", color = Muted, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        Surface(color = Paper) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    PrimaryAction(if (latest == null) "Начать оценку" else "Обновить оценки", start)
                }
            }
        }
    }

    val index = selected
    if (latest != null && index in data.areas.indices) {
        SphereDetails(
            data.areas[index], latest.scores[index], latest.previous?.changes?.get(index),
            status = when (index) {
                in latest.high -> "Самая высокая оценка"
                in latest.low -> "Сфера в фокусе"
                else -> null
            },
            onClose = { selected = -1 },
            newGoal = newGoal?.let { action -> { selected = -1; action(index) } }
        )
    }

    if (latest != null && showNote && latest.note.isNotBlank()) {
        AlertDialog(onDismissRequest = { showNote = false }, title = { Text("Заметка") },
            text = { Text(latest.note) }, confirmButton = { TextButton({ showNote = false }) { Text("Закрыть") } })
    }
}

@Composable
private fun SphereDetails(
    area: Area, value: Int, change: Int?, status: String?, onClose: () -> Unit, newGoal: (() -> Unit)?
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(area.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$value из 10", color = Accent, style = MaterialTheme.typography.headlineMedium)
                    if (change != null) Text("${delta(change.toDouble(), false)} к прошлой",
                        Modifier.padding(bottom = 3.dp), color = if (change < 0) FocusTone else Muted,
                        style = MaterialTheme.typography.bodyMedium)
                }
                if (status != null) Text(status, style = MaterialTheme.typography.labelLarge, color = Muted)
                Text(area.advice, style = MaterialTheme.typography.bodyLarge)
            }
        },
        confirmButton = {
            if (newGoal != null) TextButton(newGoal) { Text("Поставить цель") }
            else TextButton(onClose) { Text("Закрыть") }
        },
        dismissButton = { if (newGoal != null) TextButton(onClose) { Text("Закрыть") } }
    )
}

@Composable
internal fun WheelPanel(areas: List<Area>, entry: Entry?) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BalanceWheel(areas.map { it.short }, scores = entry?.scores, focus = entry?.low.orEmpty())
        if (entry != null) Sheet {
            BalanceReadout(entry.average, entry.previous?.average, entry.low.size)
        }
    }
}

@Composable
internal fun AreaResults(areas: List<Area>, entry: Entry) {
    Column {
        areas.forEachIndexed { index, area ->
            SphereRow(index, area, entry.scores[index], status = when (index) {
                in entry.high -> "Самая высокая оценка"
                in entry.low -> "Сфера в фокусе"
                else -> null
            })
            if (index != areas.lastIndex) HorizontalDivider(color = Rule)
        }
    }
}

@Composable
internal fun Advice(areas: List<Area>, entry: Entry, newGoal: ((Int) -> Unit)?) {
    if (entry.low.isEmpty()) {
        Sheet {
            Text("Все сферы получили одинаковую оценку. Выберите сферу, которой хочется уделить больше времени.",
                style = MaterialTheme.typography.bodyLarge, color = Muted)
        }
    }
    entry.low.forEach { index ->
        Sheet {
            Text(areas[index].name, style = MaterialTheme.typography.titleMedium, color = FocusTone)
            Text(areas[index].advice, style = MaterialTheme.typography.bodyLarge)
            if (newGoal != null) {
                TextButton({ newGoal(index) }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    GlyphIcon(Glyph.Plus)
                    Spacer(Modifier.width(6.dp))
                    Text("Поставить цель")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
internal fun EntryNote(note: String) {
    Sheet {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(Glyph.Note)
            Text("Заметка", style = MaterialTheme.typography.titleMedium)
        }
        Text(note, style = MaterialTheme.typography.bodyLarge)
    }
}
