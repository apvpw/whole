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

@Composable
private fun ContourApp(model: ScreenModel = viewModel()) {
    val snapshot = model.snapshot
    var assessment by rememberSaveable { mutableStateOf(false) }
    val close = {
        model.clearError()
        assessment = false
    }
    BackHandler(assessment, close)
    Surface(Modifier.fillMaxSize(), color = Paper) {
        Box(Modifier.safeDrawingPadding().imePadding()) {
            if (snapshot == null) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PageTitle("Контур")
                    InlineError(model.error)
                    if (model.busy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    else PrimaryAction("Повторить", model::refresh)
                }
            } else if (assessment) {
                Assessment(snapshot.areas, model, close, close)
            } else {
                Overview(snapshot, start = { assessment = true })
            }
        }
    }
}
