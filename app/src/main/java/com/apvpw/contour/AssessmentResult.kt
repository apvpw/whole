package com.apvpw.contour

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    Column(Modifier.fillMaxSize()) {
        Page(Modifier.weight(1f)) {
            item { AssessmentHeader("Итог оценки", editLast) }

            if (result != null) {
                item {
                    Column(
                        Modifier.fillMaxWidth().background(Panel, PanelShape).padding(horizontal = 12.dp, vertical = 13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(Modifier.size(24.dp).background(PanelGrid, CircleShape),
                                contentAlignment = Alignment.Center) {
                                GlyphIcon(Glyph.Check, Mint, Modifier.size(15.dp))
                            }
                            Text("Все сферы оценены", color = PanelText, style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(6.dp))
                        ResultNumber(result.average) { reveal.value }
                        Spacer(Modifier.height(8.dp))
                        BalanceWheel(
                            labels = areas.map { it.short },
                            scores = scores.toList(),
                            showScores = true,
                            report = true,
                            focus = result.low,
                            reveal = { reveal.value },
                            description = "Колесо завершённой оценки",
                            onAxis = if (model.busy) null else edit
                        )
                    }
                }
                item {
                    Column(Modifier.graphicsLayer { alpha = ((reveal.value - .38f) / .62f).coerceIn(0f, 1f) }) {
                        ResultInsight(areas, result)
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Заметка", style = MaterialTheme.typography.titleLarge)
                        TextButton({ edit(0) }, enabled = !model.busy) { Text("Изменить баллы") }
                    }
                    OutlinedTextField(
                        value = note, onValueChange = changeNote, enabled = !model.busy,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Заметка (необязательно)") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        minLines = 2, maxLines = 5, shape = ButtonShape
                    )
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
}

@Composable
private fun ResultNumber(average: Double, reveal: () -> Float) {
    Column(
        Modifier.clearAndSetSemantics { contentDescription = "Средний балл ${score(average)} из 10" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(score(average * reveal()), color = Mint, fontSize = 46.sp, lineHeight = 50.sp,
                fontWeight = FontWeight.SemiBold)
            Text("из 10", Modifier.padding(bottom = 5.dp), color = PanelMuted, style = MaterialTheme.typography.labelMedium)
        }
        Text("Средний балл", color = PanelMuted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ResultInsight(areas: List<Area>, result: RatingSummary) {
    val low = result.low.firstOrNull()
    if (low == null) {
        Text("Все сферы получили одинаковый балл.", color = Muted, style = MaterialTheme.typography.bodyLarge)
        return
    }
    HorizontalDivider(color = Rule)
    Column(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("С чего начать", color = Muted, style = MaterialTheme.typography.labelLarge)
        Text(areas[low].name, style = MaterialTheme.typography.titleLarge, color = FocusTone)
        Text(areas[low].advice, style = MaterialTheme.typography.bodyLarge)
        if (result.high.isNotEmpty()) {
            Text("Выше всего: ${result.high.joinToString(", ") { areas[it].short }}",
                Modifier.padding(top = 3.dp), color = Accent, style = MaterialTheme.typography.bodyMedium)
        }
    }
    HorizontalDivider(color = Rule)
}
