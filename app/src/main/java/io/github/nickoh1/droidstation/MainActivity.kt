package io.github.nickoh1.droidstation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
                // Temporary placeholder screen - replaced by the real home screen next.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "DroidStation",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}
