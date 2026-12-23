package com.apvpw.contour

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bar = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, 0xDDFFFFFF.toInt())
        enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
        setContent { ContourTheme { ContourApp() } }
    }
}

private enum class Tab(val label: String, val glyph: Glyph) {
    Overview("Обзор", Glyph.Wheel),
    History("История", Glyph.History),
    Goals("Цели", Glyph.Goal)
}

private enum class Route { Home, Assessment, Entry, Compare, GoalEditor }

@Composable
private fun ContourApp(model: ScreenModel = viewModel()) {
    val snapshot = model.snapshot
    val tabs = rememberSaveableStateHolder()
    var tab by rememberSaveable { mutableStateOf(Tab.Overview) }
    var route by rememberSaveable { mutableStateOf(Route.Home) }
    var entryId by rememberSaveable { mutableIntStateOf(0) }
    var completedGoals by rememberSaveable { mutableStateOf(false) }
    var goalId by rememberSaveable { mutableIntStateOf(0) }
    var suggestedArea by rememberSaveable { mutableIntStateOf(-1) }
    val newGoal: (Int) -> Unit = { area ->
        model.clearError()
        goalId = 0
        suggestedArea = area
        route = Route.GoalEditor
    }
    val close = {
        model.clearError()
        route = Route.Home
    }
    val start = { route = Route.Assessment }
    BackHandler(route != Route.Assessment && (route != Route.Home || tab != Tab.Overview)) {
        if (route != Route.Home) close() else tab = Tab.Overview
    }
    Surface(Modifier.fillMaxSize(), color = Paper) {
        Box(Modifier.safeDrawingPadding().imePadding()) {
            if (snapshot == null) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PageTitle("Whole")
                    InlineError(model.error)
                    if (model.busy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    else PrimaryAction("Повторить", model::refresh)
                }
            } else when (route) {
                Route.Assessment -> Assessment(snapshot.areas, model, close) {
                    tab = Tab.Overview
                    close()
                }
                Route.Entry -> snapshot.entries.firstOrNull { it.id == entryId }?.let {
                    EntryDetails(it, snapshot.areas, close)
                }
                Route.Compare -> CompareHistory(snapshot, model, close)
                Route.GoalEditor -> {
                    val goal = snapshot.activeGoals.firstOrNull { it.id == goalId }
                        ?: snapshot.doneGoals.firstOrNull { it.id == goalId }
                    GoalEditor(snapshot.areas, goal, suggestedArea, model, close) {
                        if (goal == null) completedGoals = false
                        tab = Tab.Goals
                        close()
                    }
                }
                Route.Home -> TabLayout(tab, onTab = { model.clearError(); tab = it }) {
                    tabs.SaveableStateProvider(tab.name) {
                        when (tab) {
                            Tab.Overview -> Overview(snapshot, start, newGoal, model::setFocus, model.busy, model.error) { tab = Tab.History }
                            Tab.Goals -> Goals(snapshot, model, completedGoals, { completedGoals = it },
                                add = { newGoal(-1) }, edit = { goal ->
                                model.clearError()
                                goalId = goal.id
                                suggestedArea = goal.area
                                route = Route.GoalEditor
                            })
                            Tab.History -> History(snapshot, model, start, open = {
                                entryId = it
                                route = Route.Entry
                            }, compare = { route = Route.Compare })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabLayout(selected: Tab, onTab: (Tab) -> Unit, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = this.maxWidth
        val height = this.maxHeight
        val compactLandscape = width >= 480.dp && height < 400.dp && width > height
        if (width >= 600.dp || compactLandscape) {
            Row {
                NavigationRail(containerColor = White, windowInsets = WindowInsets(0)) {
                    Spacer(Modifier.height(12.dp))
                    Tab.entries.forEach { tab ->
                        NavigationRailItem(tab == selected, { onTab(tab) },
                            icon = { GlyphIcon(tab.glyph) }, label = { Text(tab.label) })
                    }
                }
                Box(Modifier.weight(1f)) { content() }
            }
        } else {
            Column {
                Box(Modifier.weight(1f)) { content() }
                HorizontalDivider(color = Rule)
                NavigationBar(containerColor = White, windowInsets = WindowInsets(0), modifier = Modifier.heightIn(min = 66.dp)) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(tab == selected, { onTab(tab) },
                            icon = { GlyphIcon(tab.glyph, if (tab == selected) Accent else Muted) },
                            label = { Text(tab.label) })
                    }
                }
            }
        }
    }
}
