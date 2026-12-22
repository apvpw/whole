package com.apvpw.contour

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

@Composable
internal fun AssessmentResult(
    areas: List<Area>, scores: IntArray, note: String, model: ScreenModel,
    changeNote: (String) -> Unit, edit: (Int) -> Unit, save: () -> Unit
) {
    var summary by remember(scores) { mutableStateOf<RatingSummary?>(null) }
    var failed by remember(scores) { mutableStateOf(false) }
    var retry by remember(scores) { mutableIntStateOf(0) }
    val reveal = remember(scores) { Animatable(0f) }
    var noteOpen by rememberSaveable { mutableStateOf(note.isNotBlank()) }
    var showAdvice by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(scores, retry) {
        try {
            summary = model.summarize(scores)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            failed = true
        }
    }
    LaunchedEffect(summary) {
        if (summary != null) reveal.animateTo(1f, tween(860, easing = FastOutSlowInEasing))
    }

    val editLast = { if (!model.busy) edit(areas.lastIndex) }
    BackHandler(onBack = editLast)
    val result = summary
    val focus = result?.low?.firstOrNull()
    Column(Modifier.fillMaxSize()) {
        Page(Modifier.weight(1f), spacing = 12.dp) {
            item { AssessmentHeader("Итог оценки", editLast) }

            if (result != null) {
                item {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.widthIn(max = 334.dp).fillMaxWidth()) {
                            BalanceWheel(
                                labels = areas.map { it.short },
                                scores = scores.toList(),
                                focus = result.low,
                                reveal = { reveal.value },
                                description = "Колесо завершённой оценки",
                                onAxis = if (model.busy) null else edit
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Sheet(padding = 12.dp) {
                            BalanceReadout(result.average, result.previous?.average, result.low.size,
                                shown = { result.average * reveal.value })
                        }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Сферы", style = MaterialTheme.typography.titleLarge)
                        TextButton({ edit(0) }, enabled = !model.busy) { Text("Изменить") }
                    }
                    ScoreGrid(areas, scores.toList()) { if (!model.busy) edit(it) }
                }
                item {
                    HorizontalDivider(color = Rule)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        if (focus != null) {
                            TextButton({ showAdvice = true }) { Text("Совет") }
                        }
                        TextButton({ noteOpen = !noteOpen }, enabled = !model.busy) {
                            GlyphIcon(Glyph.Note, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (noteOpen) "Свернуть заметку" else if (note.isBlank()) "Добавить заметку" else "Заметка")
                        }
                    }
                    if (noteOpen) {
                        OutlinedTextField(
                            value = note, onValueChange = changeNote, enabled = !model.busy,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Заметка") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                            minLines = 2, maxLines = 5, shape = ButtonShape
                        )
                    }
                }
            } else if (failed) {
                item {
                    InlineError("Не удалось рассчитать итог.")
                    TextButton({ failed = false; retry++ }) { Text("Повторить") }
                }
            } else {
                item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            }
        }

        if (result != null) {
            Surface(color = White, shadowElevation = 2.dp) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InlineError(model.error)
                        PrimaryAction("Сохранить оценку", save, enabled = !model.busy)
                    }
                }
            }
        }
    }

    if (showAdvice && focus != null) {
        AlertDialog(
            onDismissRequest = { showAdvice = false },
            title = { Text(areas[focus].name) },
            text = { Text(areas[focus].advice, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { TextButton({ showAdvice = false }) { Text("Закрыть") } }
        )
    }
}
