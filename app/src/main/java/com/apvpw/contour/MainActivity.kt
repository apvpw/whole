package com.apvpw.contour

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bar = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, 0xDDFFFFFF.toInt())
        enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
        setContent {
            ContourTheme {
                Column(Modifier.fillMaxSize().background(Paper).safeDrawingPadding().padding(20.dp)) {
                    Box(Modifier.fillMaxWidth().background(Panel).padding(16.dp)) {
                        BalanceWheel(listOf("Здоровье", "Работа", "Финансы", "Близкие", "Отдых", "Развитие", "Дом", "Эмоции"))
                    }
                }
            }
        }
    }
}
