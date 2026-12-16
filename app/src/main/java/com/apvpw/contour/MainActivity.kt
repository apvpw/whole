package com.apvpw.contour

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
    History("История", Glyph.History)
}

private enum class Route { Home, Assessment, Entry, Compare }

@Composable
private fun ContourApp(model: ScreenModel = viewModel()) {
    val snapshot = model.snapshot
    var tab by rememberSaveable { mutableStateOf(Tab.Overview) }
    var route by rememberSaveable { mutableStateOf(Route.Home) }
    var entryId by rememberSaveable { mutableIntStateOf(0) }
    val close = {
        model.clearError()
        route = Route.Home
    }
    val start = { route = Route.Assessment }
    BackHandler(route != Route.Home || tab != Tab.Overview) {
        if (route != Route.Home) close() else tab = Tab.Overview
    }
    Surface(Modifier.fillMaxSize(), color = Paper) {
        Box(Modifier.safeDrawingPadding().imePadding()) {
            if (snapshot == null) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PageTitle("Контур")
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
                Route.Home -> TabLayout(tab, onTab = { tab = it }) {
                    when (tab) {
                        Tab.Overview -> Overview(snapshot, start = start)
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

@Composable
private fun TabLayout(selected: Tab, onTab: (Tab) -> Unit, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 680.dp) {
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
                NavigationBar(containerColor = White, windowInsets = WindowInsets(0), modifier = Modifier.height(66.dp)) {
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
