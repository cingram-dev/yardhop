package com.ingram.yardhop.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = EmeraldLight,
    onPrimaryContainer = EmeraldDark,
    secondary = AmberSecondary,
    onSecondary = SurfaceWhite,
    secondaryContainer = AmberLight,
    onSecondaryContainer = AmberDark,
    background = CanvasBg,
    surface = SurfaceWhite,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    outline = BorderStroke
)

@Composable
fun YardHopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
