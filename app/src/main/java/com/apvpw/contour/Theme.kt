package com.apvpw.contour

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal val Paper = Color(0xFFF3F5F2)
internal val White = Color(0xFFFFFFFF)
internal val Ink = Color(0xFF172723)
internal val Muted = Color(0xFF536761)
internal val Accent = Color(0xFF225E52)
internal val Wash = Color(0xFFE1EDE6)
internal val Rule = Color(0xFFD4DED7)
internal val Panel = Color(0xFF183631)
internal val Mint = Color(0xFFA1DEC8)
internal val PanelText = Color(0xFFF0F8F3)
internal val PanelMuted = Color(0xFFABCCC0)
internal val PanelGrid = Color(0xFF4C7469)
internal val FocusTone = Color(0xFF91572E)
internal val CompareTone = Color(0xFFFFCB96)

private val type = Typography(
    headlineMedium = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.7).sp),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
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
            surfaceVariant = Paper, onSurfaceVariant = Muted, outline = Color(0xFF788C81),
            outlineVariant = Rule, surfaceContainer = White, surfaceContainerHigh = Paper,
            error = Color(0xFF9B3432)
        ),
        typography = type,
        content = content
    )
}
