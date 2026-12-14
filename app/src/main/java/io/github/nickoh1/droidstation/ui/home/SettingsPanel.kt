package io.github.nickoh1.droidstation.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.nickoh1.droidstation.R
import io.github.nickoh1.droidstation.data.RomFolder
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
 * The settings panel over the home screen (Start, or the gear icon):
 *
 *   ┌ Settings ─────────────────────────────┐
 *   │ ROM FOLDERS                           │
 *   │ ROMS                       [Remove]   │  <- one row per folder
 *   │ [Add folder]  [Rescan]                │
 *   │ ARTWORK                               │
 *   │ 120 of 300 games have no box art yet  │
 *   │ ▓▓▓▓▓▓░░░░ Looking up 12 of 120...    │  <- while downloading
 *   │ [Download artwork]                    │
 *   │ Pictures from libretro-thumbnails...  │  <- and titledb for Switch
 *   │ [Close]                               │
 *   └───────────────────────────────────────┘
 *
 * Unlike the emulator picker, this panel uses normal focusable buttons, so
 * Compose moves focus between them with the D-pad by itself, and scrolls
 * the panel to keep the focused one in view. A presses the focused button
 * (Android turns the A button into a "center" press for us), B or Back
 * closes the panel. A running download keeps going after closing.
 */
@Composable
fun SettingsPanel(
    state: SettingsPanelState,
    isScanning: Boolean,
    onAddFolder: () -> Unit,
    onRemoveFolder: (RomFolder) -> Unit,
    onRescan: () -> Unit,
    onStartArtwork: () -> Unit,
    onStopArtwork: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = state.progress

    // Start on "Add folder", so A does something harmless straight away.
    val addFolderButton = remember { FocusRequester() }
    LaunchedEffect(Unit) { addFolderButton.requestFocus() }

    // The folder whose Remove button was pressed once and now asks to be
    // pressed again, or null. Removing takes two presses, since it also
    // forgets the favorites and play dates of that folder's games.
    var confirmingUri by remember { mutableStateOf<String?>(null) }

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
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )

            // ── ROM folders ──
            SectionLabel(stringResource(R.string.settings_folders))
            if (state.folders.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_no_folders),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }
            for (folder in state.folders) {
                val confirming = confirmingUri == folder.uri
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (confirming) {
                            Text(
                                text = stringResource(R.string.settings_remove_warning),
                                style = MaterialTheme.typography.labelMedium,
                                color = WarningColor,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = {
                            if (confirming) {
                                // This button is about to disappear. Move
                                // focus first, or the controller would
                                // have nothing focused to move from.
                                addFolderButton.requestFocus()
                                onRemoveFolder(folder)
                            } else {
                                confirmingUri = folder.uri
                            }
                        },
                        // Moving away from the button cancels the question.
                        modifier = Modifier.onFocusChanged { focus ->
                            if (!focus.isFocused && confirmingUri == folder.uri) confirmingUri = null
                        },
                    ) {
                        Text(
                            text = stringResource(if (confirming) R.string.settings_remove_confirm else R.string.settings_remove),
                            color = if (confirming) WarningColor else TextPrimary,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onAddFolder,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = TextPrimary),
                    modifier = Modifier.focusRequester(addFolderButton),
                ) {
                    Text(stringResource(R.string.settings_add_folder))
                }
                // Never disabled while scanning (a disabled button can't
                // keep focus); a second scan just waits for the first.
                OutlinedButton(onClick = onRescan) {
                    Text(stringResource(R.string.settings_rescan), color = TextPrimary)
                }
            }
            if (isScanning) {
                Text(
                    text = stringResource(R.string.home_scanning),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
            }

            // ── Artwork ──
            Spacer(modifier = Modifier.height(4.dp))
            SectionLabel(stringResource(R.string.artwork_title))
            Text(
                text = artworkStatusText(state),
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

            // One button that changes, rather than two that swap places:
            // if the focused button left the screen, the controller focus
            // would go with it. For the same reason it's never disabled;
            // when there's nothing to download it does nothing, and the
            // text above says why.
            OutlinedButton(
                onClick = {
                    when {
                        progress.isRunning -> onStopArtwork()
                        state.gamesWithoutCover > 0 -> onStartArtwork()
                    }
                },
            ) {
                Text(
                    text = stringResource(if (progress.isRunning) R.string.artwork_stop else R.string.artwork_start),
                    color = TextPrimary,
                )
            }

            Text(
                text = stringResource(R.string.artwork_credit),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )

            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_close), color = TextPrimary)
            }
        }
    }
}

/** A small heading inside the panel, like "ROM FOLDERS". */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = AccentBlue,
    )
}

/** One line about where artwork stands: downloading, finished, or how many games still need box art. */
@Composable
private fun artworkStatusText(state: SettingsPanelState): String {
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
private fun remainingText(state: SettingsPanelState): String =
    if (state.gamesWithoutCover == 0) stringResource(R.string.artwork_all_done)
    else stringResource(R.string.artwork_missing, state.gamesWithoutCover, state.totalGames)

/** B / Escape close the panel. (Back is handled by BackHandler.) */
private val CloseKeys = setOf(Key.ButtonB, Key.Escape)

private val WarningColor = Color(0xFFFFC266) // soft amber, readable on the dark panel

@Preview(widthDp = 860, heightDp = 600, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun SettingsPanelPreview() {
    DroidStationTheme {
        SettingsPanel(
            state = SettingsPanelState(
                folders = listOf(RomFolder(uri = "test://roms", name = "ROMS"), RomFolder(uri = "test://switch", name = "Switch")),
                gamesWithoutCover = 108,
                totalGames = 300,
                progress = ArtworkProgress(isRunning = true, done = 11, total = 120, found = 10, currentTitle = "Neon Drift"),
            ),
            isScanning = true,
            onAddFolder = {},
            onRemoveFolder = {},
            onRescan = {},
            onStartArtwork = {},
            onStopArtwork = {},
            onDismiss = {},
        )
    }
}
