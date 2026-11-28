package io.github.nickoh1.droidstation.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// A ColorScheme maps our raw colors to "roles" that Material 3 components use.
// e.g. every Button automatically uses `primary` for its fill color.
private val DroidStationColors = darkColorScheme(
    primary = AccentBlue,
    onPrimary = TextPrimary,       // text/icons drawn ON TOP of primary
    background = DeepSpace,
    onBackground = TextPrimary,
    surface = Midnight,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
)

/**
 * Wrap any screen in DroidStationTheme { ... } and everything inside it
 * gets our colors and text styles. A @Composable function is a function
 * that describes a piece of UI - Compose calls it to draw the screen and
 * calls it again ("recomposes") whenever the data it reads changes.
 *
 * We always use the dark scheme: console UIs are dark by design.
 */
@Composable
fun DroidStationTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DroidStationColors,
        typography = DroidStationTypography,
        content = content,
    )
}
