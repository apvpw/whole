package com.apvpw.contour

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
internal fun Overview(
    data: Snapshot, start: () -> Unit, newGoal: ((Int) -> Unit)? = null,
    setFocus: (Int, Int) -> Unit, focusBusy: Boolean, error: String?, openHistory: () -> Unit
) {
    val latest = data.entries.firstOrNull()
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var showNote by rememberSaveable { mutableStateOf(false) }
    var focusPicker by rememberSaveable { mutableStateOf(false) }
    var showRecommendations by rememberSaveable { mutableStateOf(false) }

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
                    focus = listOfNotNull(latest?.focus?.takeIf { it >= 0 }),
                    description = if (latest == null) "Колесо пока без оценок" else "Колесо по восьми сферам",
                    onAxis = if (latest == null) null else { index -> selected = index }
                )
            }
            if (latest != null) {
                item {
                    Sheet(padding = 12.dp) {
                        BalanceReadout(latest.average, latest.previous?.average,
                            focusName = data.areas.getOrNull(latest.focus)?.short,
                            onChooseFocus = { if (!focusBusy) focusPicker = true })
                        InlineError(error)
                    }
                }
                if (latest.focus >= 0) {
                    item { FocusAdvice(data.areas, latest.guidance, latest.focus) }
                }
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Сферы жизни", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        TextButton({ showRecommendations = true }) { Text("Советы") }
                    }
                    Column {
                        data.areas.forEachIndexed { index, area ->
                            SphereRow(index, area, latest.scores[index],
                                status = if (index == latest.focus) "Мой фокус" else null) { selected = index }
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
                latest.focus -> "Мой фокус"
                in latest.high -> "Самая высокая оценка"
                in latest.low -> "Самая низкая оценка"
                else -> null
            },
            tip = latest.guidance.tips[index],
            isFocused = latest.focus == index,
            chooseFocus = {
                if (!focusBusy) {
                    setFocus(latest.id, if (latest.focus == index) -1 else index)
                    selected = -1
                }
            },
            onClose = { selected = -1 },
            newGoal = newGoal?.let { action -> { selected = -1; action(index) } }
        )
    }

    if (latest != null && focusPicker) {
        FocusDialog(data.areas, latest.scores, latest.focus, close = { focusPicker = false }) {
            setFocus(latest.id, it)
            focusPicker = false
        }
    }

    if (latest != null && showRecommendations) {
        AlertDialog(
            onDismissRequest = { showRecommendations = false },
            title = { Text("Советы") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { Recommendations(data.areas, latest.guidance) }
            },
            confirmButton = { TextButton({ showRecommendations = false }) { Text("Закрыть") } }
        )
    }

    if (latest != null && showNote && latest.note.isNotBlank()) {
        AlertDialog(onDismissRequest = { showNote = false }, title = { Text("Заметка") },
            text = { Text(latest.note) }, confirmButton = { TextButton({ showNote = false }) { Text("Закрыть") } })
    }
}

@Composable
private fun SphereDetails(
    area: Area, value: Int, change: Int?, status: String?, tip: String, isFocused: Boolean,
    chooseFocus: () -> Unit, onClose: () -> Unit, newGoal: (() -> Unit)?
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(area.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$value из 10", color = Accent, style = MaterialTheme.typography.headlineMedium)
                    if (change != null) Text("${delta(change.toDouble(), false)} к прошлой",
                        Modifier.padding(bottom = 3.dp), color = if (change < 0) FocusTone else Muted,
                        style = MaterialTheme.typography.bodyMedium)
                }
                if (status != null) Text(status, style = MaterialTheme.typography.labelLarge, color = Muted)
                Text(tip, style = MaterialTheme.typography.bodyLarge)
                TextButton(chooseFocus, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    GlyphIcon(Glyph.Goal)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isFocused) "Убрать фокус" else "Выбрать фокус")
                }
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
        BalanceWheel(areas.map { it.short }, scores = entry?.scores,
            focus = listOfNotNull(entry?.focus?.takeIf { it >= 0 }))
        if (entry != null) Sheet {
            BalanceReadout(entry.average, entry.previous?.average, areas.getOrNull(entry.focus)?.short)
        }
    }
}

@Composable
internal fun AreaResults(areas: List<Area>, entry: Entry) {
    Column {
        areas.forEachIndexed { index, area ->
            SphereRow(index, area, entry.scores[index], status = when (index) {
                entry.focus -> "Мой фокус"
                in entry.high -> "Самая высокая оценка"
                in entry.low -> "Самая низкая оценка"
                else -> null
            })
            if (index != areas.lastIndex) HorizontalDivider(color = Rule)
        }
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
