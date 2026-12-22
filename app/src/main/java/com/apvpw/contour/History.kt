package com.apvpw.contour

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

@Composable
internal fun History(
    data: Snapshot, model: ScreenModel, start: () -> Unit, open: (Int) -> Unit, compare: () -> Unit
) {
    var metric by rememberSaveable { mutableIntStateOf(-1) }
    var metricPicker by rememberSaveable { mutableStateOf(false) }
    Page {
        item { PageTitle("История") }
        if (data.entries.isEmpty()) {
            item { EmptySection(Glyph.History, "Оценок пока нет", "Сохраните первую оценку, чтобы начать отслеживать изменения.") }
            item { PrimaryAction("Начать оценку", start, Glyph.Plus) }
        } else {
            item {
                Sheet {
                    ChoiceButton(data.areas.getOrNull(metric)?.name ?: "Средний балл") { metricPicker = true }
                    TrendContent(data.entries.first().id, metric, model)
                }
            }
            if (data.entries.size > 1) {
                item { PrimaryAction("Сравнить оценки", compare, Glyph.Wheel) }
            }
            item { SectionTitle("Журнал", if (data.entries.size == 1) "Добавьте ещё одну оценку для сравнения." else null) }
            items(data.entries.size, key = { data.entries[it].id }) { index ->
                val entry = data.entries[index]
                EntryRow(entry, { open(entry.id) })
            }
        }
    }

    if (metricPicker) {
        OptionsDialog("Что показать", { metricPicker = false }) {
            OptionRow("Средний балл", null, metric == -1) { metric = -1; metricPicker = false }
            data.areas.forEachIndexed { index, area ->
                OptionRow(area.name, null, metric == index) { metric = index; metricPicker = false }
            }
        }
    }
}

@Composable
private fun TrendContent(revision: Int, metric: Int, model: ScreenModel) {
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    var points by remember(revision, metric, attempt) { mutableStateOf<List<TrendPoint>?>(null) }
    var failed by remember(revision, metric, attempt) { mutableStateOf(false) }
    LaunchedEffect(revision, metric, attempt) {
        try {
            points = model.trend(metric)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            failed = true
        }
    }
    val current = points
    when {
        failed -> {
            InlineError("Не удалось загрузить график.")
            TextButton({ attempt++ }) { Text("Повторить") }
        }
        current == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
        current.isNotEmpty() -> key(metric) { TrendChart(current, metric == -1, if (metric == -1) Accent else SphereStyles[metric].ink) }
    }
}

@Composable
private fun EntryRow(entry: Entry, open: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(White, ButtonShape).clickable(role = Role.Button, onClick = open)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(42.dp).background(Wash, ButtonShape), contentAlignment = Alignment.Center) {
            Text(score(entry.average), style = MaterialTheme.typography.titleMedium, color = Accent)
        }
        Column(Modifier.weight(1f)) {
            Text(day(entry.time), style = MaterialTheme.typography.titleMedium)
            val time = clock(entry.time)
            Text(time,
                style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        entry.previous?.let { previous ->
            Text(delta(previous.average, true), style = MaterialTheme.typography.labelLarge,
                color = if (previous.average < 0) FocusTone else if (previous.average == 0.0) Muted else Accent)
        }
        if (entry.note.isNotBlank()) {
            GlyphIcon(Glyph.Note, Muted, Modifier.size(16.dp).semantics { contentDescription = "Есть заметка" })
        }
        GlyphIcon(Glyph.Next, Muted)
    }
}

@Composable
internal fun EntryDetails(entry: Entry, areas: List<Area>, back: () -> Unit) {
    Page {
        item { PageTitle("Оценка", moment(entry.time), back) }
        item { WheelPanel(areas, entry) }
        item { SectionTitle("Оценки по сферам") }
        item { AreaResults(areas, entry) }
        if (entry.note.isNotBlank()) item { EntryNote(entry.note) }
        if (entry.focus >= 0) item { FocusAdvice(areas, entry.guidance, entry.focus) }
        item { Recommendations(areas, entry.guidance, except = entry.focus) }
    }
}

@Composable
internal fun CompareHistory(data: Snapshot, model: ScreenModel, back: () -> Unit) {
    var currentId by rememberSaveable { mutableIntStateOf(data.entries[0].id) }
    var previousId by rememberSaveable { mutableIntStateOf(data.entries[1].id) }
    var picker by rememberSaveable { mutableIntStateOf(0) }
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    val current = data.entries.first { it.id == currentId }
    val previous = data.entries.first { it.id == previousId }
    var result by remember(currentId, previousId, attempt) { mutableStateOf<Comparison?>(null) }
    var failed by remember(currentId, previousId, attempt) { mutableStateOf(false) }
    LaunchedEffect(currentId, previousId, attempt) {
        try {
            result = model.compare(currentId, previousId)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            failed = true
        }
    }

    Page {
        item { PageTitle("Сравнение", back = back) }
        item {
            Sheet {
                Text("Основная оценка", style = MaterialTheme.typography.labelLarge)
                ChoiceButton(moment(current.time)) { picker = 1 }
                Text("Сравнить с оценкой", style = MaterialTheme.typography.labelLarge)
                ChoiceButton(moment(previous.time)) { picker = 2 }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BalanceWheel(data.areas.map { it.short }, current.scores, previous.scores,
                    description = "Наложенные колёса двух оценок")
                Legend("Основная оценка", SphereStyles[0].fill, dashed = false)
                Legend("Оценка для сравнения", Ink, dashed = true)
            }
        }
        when {
            failed -> item {
                InlineError("Не удалось сравнить оценки.")
                TextButton({ attempt++ }) { Text("Повторить") }
            }
            result == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            else -> result?.let { value ->
                item {
                    Sheet {
                        Text("Разница средних баллов", style = MaterialTheme.typography.titleMedium)
                        Text(delta(value.average, true), style = MaterialTheme.typography.headlineMedium,
                            color = if (value.average < 0) FocusTone else Accent)
                    }
                }
                item { SectionTitle("Изменения по сферам") }
                item {
                    Column {
                        data.areas.forEachIndexed { i, area ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                SphereIcon(i, SphereStyles[i].ink, Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(area.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                Text("${previous.scores[i]} → ${current.scores[i]}", color = Muted)
                                Spacer(Modifier.width(16.dp))
                                Text(delta(value.changes[i].toDouble(), false), Modifier.widthIn(min = 28.dp),
                                    color = if (value.changes[i] < 0) FocusTone else Accent)
                            }
                            HorizontalDivider(color = Rule)
                        }
                    }
                }
            }
        }
    }

    if (picker != 0) {
        val excluded = if (picker == 1) previousId else currentId
        val selected = if (picker == 1) currentId else previousId
        OptionsDialog("Выберите оценку", { picker = 0 }) {
            data.entries.forEach { entry ->
                if (entry.id != excluded) {
                    OptionRow(moment(entry.time), score(entry.average), entry.id == selected) {
                        if (picker == 1) currentId = entry.id else previousId = entry.id
                        picker = 0
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend(label: String, color: Color, dashed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(if (dashed) 3 else 1) {
            Box(Modifier.width(if (dashed) 4.dp else 28.dp).height(2.dp)
                .background(color, RoundedCornerShape(1.dp)))
        }
        Text(label, color = Ink, style = MaterialTheme.typography.bodyMedium)
    }
}
