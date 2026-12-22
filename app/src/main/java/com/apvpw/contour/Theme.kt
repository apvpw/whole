package com.apvpw.contour

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal val Paper = Color(0xFFF6F7F5)
internal val White = Color(0xFFFFFFFF)
internal val Ink = Color(0xFF222823)
internal val Muted = Color(0xFF5D655E)
internal val Accent = Color(0xFF29382F)
internal val Wash = Color(0xFFE6ECE4)
internal val Rule = Color(0xFFDADFD9)
internal val FocusTone = Color(0xFF92522E)

internal data class SphereStyle(val fill: Color, val ink: Color)

internal val SphereStyles = listOf(
    SphereStyle(Color(0xFF82AF7C), Color(0xFF3D6539)), // здоровье
    SphereStyle(Color(0xFF82A2CE), Color(0xFF365F97)), // работа
    SphereStyle(Color(0xFF63B1AA), Color(0xFF296B65)), // финансы
    SphereStyle(Color(0xFFD58D9C), Color(0xFF943F58)), // близкие
    SphereStyle(Color(0xFFDAA460), Color(0xFF895A26)), // отдых
    SphereStyle(Color(0xFFA491C5), Color(0xFF6D538F)), // развитие
    SphereStyle(Color(0xFFADC075), Color(0xFF526B2C)), // дом
    SphereStyle(Color(0xFFD9C36E), Color(0xFF79621C))  // эмоции
)

private val type = Typography(
    headlineMedium = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.7).sp),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
)

@Composable
internal fun ContourTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Accent, onPrimary = White, primaryContainer = Wash, onPrimaryContainer = Ink,
            secondary = Accent, onSecondary = White, secondaryContainer = Wash, onSecondaryContainer = Ink,
            background = Paper, onBackground = Ink, surface = White, onSurface = Ink,
            surfaceVariant = Paper, onSurfaceVariant = Muted, outline = Color(0xFF7B877C),
            outlineVariant = Rule, surfaceContainer = White, surfaceContainerHigh = Paper,
            error = Color(0xFF9B3432)
        ),
        typography = type,
        content = content
    )
}
