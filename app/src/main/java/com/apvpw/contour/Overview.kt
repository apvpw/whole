package com.apvpw.contour

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Overview(data: Snapshot, start: () -> Unit, newGoal: ((Int) -> Unit)? = null) {
    val latest = data.entries.firstOrNull()
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var showNote by rememberSaveable { mutableStateOf(false) }
    Page {
        item {
            Row(
                Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Whole", color = Accent, style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold)
                    if (latest != null) Text(day(latest.time), color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                FilledTonalButton(start, Modifier.heightIn(min = 48.dp), shape = ButtonShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                    GlyphIcon(Glyph.Plus, Accent, Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (latest == null) "Начать оценку" else "Новая оценка")
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().background(White, PanelShape).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (latest != null) BalanceReadout(latest.average, latest.previous?.average)
                else Text("Колесо баланса", Modifier.align(Alignment.Start), style = MaterialTheme.typography.titleLarge)

                Box(Modifier.widthIn(max = 242.dp).fillMaxWidth()) {
                    BalanceWheel(
                        labels = data.areas.map { it.short },
                        scores = latest?.scores,
                        showLabels = false, dark = false, report = true,
                        focus = latest?.low.orEmpty(),
                        description = if (latest == null) "Колесо пока без оценок" else "Колесо по восьми сферам",
                        onAxis = if (latest == null) null else { index -> selected = index }
                    )
                }
            }
        }
        if (latest != null) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Сферы", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    val low = latest.low.firstOrNull()
                    if (low != null) TextButton({ selected = low }) { Text("Совет") }
                }
                ScoreGrid(data.areas, latest.scores, latest.low) { selected = it }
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
        }
    }

    val index = selected
    if (latest != null && index in data.areas.indices) {
        SphereDetails(
            data.areas[index], latest.scores[index], latest.previous?.changes?.get(index),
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
    area: Area, value: Int, change: Int?, onClose: () -> Unit, newGoal: (() -> Unit)?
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
    Column(
        Modifier.fillMaxWidth().background(Panel, PanelShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Колесо баланса", color = PanelText, style = MaterialTheme.typography.titleLarge)
                if (entry != null) Text(day(entry.time), color = PanelMuted, style = MaterialTheme.typography.bodyMedium)
                else Text("Шкала от 1 до 10", color = PanelMuted, style = MaterialTheme.typography.bodyMedium)
            }
            if (entry != null) {
                val animated by animateFloatAsState(entry.average.toFloat(), tween(320), label = "Средний балл")
                Column(horizontalAlignment = Alignment.End) {
                    Text(score(animated.toDouble()), color = Mint, fontSize = 30.sp, lineHeight = 35.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text("из 10", color = PanelMuted, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        BalanceWheel(
            labels = areas.map { it.short },
            scores = entry?.scores,
            description = if (entry == null) "Колесо пока без оценок" else "Колесо. Средний балл ${score(entry.average)} из 10"
        )
    }
}

@Composable
internal fun AreaResults(areas: List<Area>, entry: Entry) {
    Column {
        areas.forEachIndexed { index, area ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 49.dp).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(area.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (index in entry.low) Text("Ниже всего", color = FocusTone, style = MaterialTheme.typography.labelMedium)
                if (index in entry.high) Text("Выше всего", color = Accent, style = MaterialTheme.typography.labelMedium)
                Text(entry.scores[index].toString(), style = MaterialTheme.typography.titleMedium, color = Accent)
            }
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
