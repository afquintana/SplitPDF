package com.afquintana.splitpdf.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SplitBlue = Color(0xFF2563EB)
val SplitBlueDark = Color(0xFF1D4ED8)
val SplitSurface = Color(0xFFFFFBFE)
val SplitCard = Color(0xFFF8F3F8)
private val SplitDarkBackground = Color(0xFF101318)
private val SplitDarkSurface = Color(0xFF171A21)
private val SplitDarkCard = Color(0xFF232733)

private val LightColors = lightColorScheme(
    primary = SplitBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E3FF),
    onPrimaryContainer = Color(0xFF001B3F),
    background = SplitSurface,
    surface = SplitSurface,
    surfaceVariant = SplitCard,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = Color(0xFF002F66),
    primaryContainer = SplitBlueDark,
    onPrimaryContainer = Color(0xFFD6E3FF),
    background = SplitDarkBackground,
    onBackground = Color(0xFFE6E8EF),
    surface = SplitDarkSurface,
    onSurface = Color(0xFFE6E8EF),
    surfaceVariant = SplitDarkCard,
    onSurfaceVariant = Color(0xFFC4C7D1),
    outline = Color(0xFF8E929E),
    outlineVariant = Color(0xFF444955),
)

@Composable
fun SplitPdfTheme(content: @Composable () -> Unit) {
    val colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaterialTheme.typography,
        content = content,
    )
}
