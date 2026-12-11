package com.saged.nagham.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NaghamColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    secondary = AccentSoft,
    onSecondary = Ink,
    background = Ink,
    onBackground = TextPrimary,
    surface = Surface1,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF2A2A34),
)

/**
 * The app is dark only, on purpose: a player looks best when the screen is not
 * brighter than the album art.
 */
@Composable
fun NaghamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NaghamColors,
        typography = NaghamTypography,
        content = content,
    )
}
