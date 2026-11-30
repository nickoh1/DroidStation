package io.github.nickoh1.droidstation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.nickoh1.droidstation.data.SampleGames
import io.github.nickoh1.droidstation.ui.home.HomeScreen
import io.github.nickoh1.droidstation.ui.theme.DroidStationTheme

/**
 * The app's entry point. Android creates this Activity when you tap the icon.
 *
 * An Activity is a "window" in Android. In older apps every screen was its
 * own Activity built from XML layouts. With Jetpack Compose we keep ONE
 * Activity and describe the UI in Kotlin code instead.
 */
class MainActivity : ComponentActivity() {

    // onCreate runs once when the Activity is first created.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Draw behind the status bar & navigation bar for a full-screen console look.
        enableEdgeToEdge()

        // setContent { } replaces XML layouts: whatever composables we put
        // inside become the screen.
        setContent {
            DroidStationTheme {
                // Sample games for now; the real library comes with ROM scanning.
                HomeScreen(games = SampleGames.games)
            }
        }
    }
}
