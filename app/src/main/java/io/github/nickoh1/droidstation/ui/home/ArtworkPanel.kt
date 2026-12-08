package io.github.nickoh1.droidstation.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.nickoh1.droidstation.R
import io.github.nickoh1.droidstation.data.artwork.ArtworkProblem
import io.github.nickoh1.droidstation.data.artwork.ArtworkProgress
import io.github.nickoh1.droidstation.ui.theme.AccentBlue
import io.github.nickoh1.droidstation.ui.theme.DeepSpace
import io.github.nickoh1.droidstation.ui.theme.DroidStationTheme
import io.github.nickoh1.droidstation.ui.theme.Midnight
import io.github.nickoh1.droidstation.ui.theme.SurfaceGlass
import io.github.nickoh1.droidstation.ui.theme.TextPrimary
import io.github.nickoh1.droidstation.ui.theme.TextSecondary

/**
 * A panel over the home screen for downloading box art:
 *
 *   ┌ Artwork ──────────────────────────────┐
 *   │ 120 of 300 games have no box art yet  │
 *   │ ▓▓▓▓▓▓░░░░ Looking up 12 of 120...    │  <- while downloading
 *   │ [Download artwork]  [Close]           │
 *   │ Pictures from libretro-thumbnails...  │  <- and titledb for Switch
 *   └───────────────────────────────────────┘
 *
 * Unlike the emulator picker, this panel uses normal focusable buttons, so
 * Compose moves focus between them with the D-pad by itself. A presses the
 * focused button (Android turns the A button into a "center" press for us),
 * B or Back closes the panel. A running download keeps going after closing.
 */
@Composable
fun ArtworkPanel(
    state: ArtworkPanelState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = state.progress

    // Start with the main button focused, so A works straight away.
    val mainButton = remember { FocusRequester() }
    LaunchedEffect(Unit) { mainButton.requestFocus() }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepSpace.copy(alpha = 0.7f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            // Keys reach this after the focused button had its turn.
            .onKeyEvent { event ->
                if (event.key in CloseKeys) {
                    if (event.type == KeyEventType.KeyUp) onDismiss()
                    true
                } else {
                    false // let Compose move focus with the D-pad
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .systemBarsPadding()
                .padding(24.dp)
                .width(480.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Midnight)
                // An empty click handler so taps on the panel don't reach the backdrop and close it.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                // Small screens: scroll instead of cutting off the bottom.
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.artwork_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = statusText(state),
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
            )

            if (progress.isRunning) {
                LinearProgressIndicator(
                    progress = { if (progress.total == 0) 0f else progress.done.toFloat() / progress.total },
                    color = AccentBlue,
                    trackColor = SurfaceGlass,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            for (problem in progress.problems) {
                Text(
                    text = stringResource(
                        when (problem) {
                            ArtworkProblem.NO_CONNECTION -> R.string.artwork_problem_connection
                            ArtworkProblem.LISTING_LIMIT -> R.string.artwork_problem_limit
                            ArtworkProblem.SWITCH_LIST -> R.string.artwork_problem_switch_list
                        },
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = WarningColor,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // One button that changes, rather than two that swap places:
                // if the focused button left the screen, the controller
                // focus would go with it. For the same reason it's never
                // disabled (a disabled button can't keep focus); when there's
                // nothing to download it does nothing, and the text says why.
                Button(
                    onClick = {
                        when {
                            progress.isRunning -> onStop()
                            state.gamesWithoutCover > 0 -> onStart()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = TextPrimary),
                    modifier = Modifier.focusRequester(mainButton),
                ) {
                    Text(stringResource(if (progress.isRunning) R.string.artwork_stop else R.string.artwork_start))
                }
                OutlinedButton(onClick = onDismiss) {
                    Text(stringResource(R.string.artwork_close), color = TextPrimary)
                }
            }

            Text(
                text = stringResource(R.string.artwork_credit),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
    }
}

/** One line about where things stand: downloading, finished, or how many games still need box art. */
@Composable
private fun statusText(state: ArtworkPanelState): String {
    val progress = state.progress
    return when {
        progress.isReadingSwitchList -> stringResource(R.string.artwork_reading_switch_list)
        progress.isRunning -> stringResource(
            R.string.artwork_running,
            (progress.done + 1).coerceAtMost(progress.total),
            progress.total,
            progress.currentTitle.orEmpty(),
        )
        progress.hasFinished && progress.total > 0 ->
            stringResource(R.string.artwork_finished, progress.found, progress.done) + " " + remainingText(state)
        else -> remainingText(state)
    }
}

@Composable
private fun remainingText(state: ArtworkPanelState): String =
    if (state.gamesWithoutCover == 0) stringResource(R.string.artwork_all_done)
    else stringResource(R.string.artwork_missing, state.gamesWithoutCover, state.totalGames)

/** B / Escape close the panel. (Back is handled by BackHandler.) */
private val CloseKeys = setOf(Key.ButtonB, Key.Escape)

private val WarningColor = Color(0xFFFFC266) // soft amber, readable on the dark panel

@Preview(widthDp = 860, heightDp = 400, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ArtworkPanelPreview() {
    DroidStationTheme {
        ArtworkPanel(
            state = ArtworkPanelState(
                gamesWithoutCover = 108,
                totalGames = 300,
                progress = ArtworkProgress(isRunning = true, done = 11, total = 120, found = 10, currentTitle = "Neon Drift"),
            ),
            onStart = {},
            onStop = {},
            onDismiss = {},
        )
    }
}
