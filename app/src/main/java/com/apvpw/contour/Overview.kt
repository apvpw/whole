package com.apvpw.contour

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Overview(data: Snapshot, start: () -> Unit, newGoal: ((Int) -> Unit)? = null) {
    val latest = data.entries.firstOrNull()
    Page {
        item {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Whole", Modifier.weight(1f), color = Accent,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                FilledTonalButton(start, Modifier.heightIn(min = 48.dp), shape = ButtonShape,
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)) {
                    GlyphIcon(Glyph.Plus, Accent, Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (latest == null) "Начать оценку" else "Новая оценка")
                }
            }
            HorizontalDivider(color = Rule, modifier = Modifier.padding(top = 8.dp))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PageTitle("Колесо баланса")
                Text(
                    if (latest == null) "Восемь сфер по шкале от 1 до 10" else day(latest.time),
                    color = Muted, style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(2.dp))
                BalanceWheel(
                    labels = data.areas.map { it.short },
                    scores = latest?.scores,
                    showScores = true,
                    dark = false,
                    report = true,
                    focus = latest?.low.orEmpty(),
                    description = if (latest == null) "Колесо пока без оценок" else "Колесо последней оценки"
                )
                Spacer(Modifier.height(2.dp))
                if (latest != null) Readings(data.areas, latest)
                else {
                    HorizontalDivider(color = Rule)
                    Text("После первой оценки здесь появится ваш результат.",
                        Modifier.padding(vertical = 8.dp), color = Muted, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (latest != null) {
            item { SectionTitle("Оценки по сферам") }
            item { AreaResults(data.areas, latest) }
            item { SectionTitle("На что обратить внимание") }
            item { Advice(data.areas, latest, newGoal) }
            if (latest.note.isNotBlank()) item { EntryNote(latest.note) }
        }
    }
}

@Composable
private fun Readings(areas: List<Area>, entry: Entry) {
    val low = entry.low.firstOrNull()
    HorizontalDivider(color = Rule)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Средний балл", color = Muted, style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(score(entry.average), color = Accent, fontSize = 32.sp, lineHeight = 38.sp,
                    fontWeight = FontWeight.SemiBold)
                Text("из 10", Modifier.padding(bottom = 5.dp), color = Muted, style = MaterialTheme.typography.labelMedium)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(if (low == null) "Баллы по сферам" else "Ниже всего", color = Muted,
                style = MaterialTheme.typography.labelLarge)
            Text(
                if (low == null) "Все равны" else entry.low.joinToString(", ") { areas[it].short },
                style = MaterialTheme.typography.titleMedium, color = if (low == null) Ink else FocusTone
            )
        }
    }
    HorizontalDivider(color = Rule)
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
