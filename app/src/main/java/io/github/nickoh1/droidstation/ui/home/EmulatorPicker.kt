package io.github.nickoh1.droidstation.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.nickoh1.droidstation.R
import io.github.nickoh1.droidstation.data.Platform
import io.github.nickoh1.droidstation.data.SampleGames
import io.github.nickoh1.droidstation.launch.EmulatorApp
import io.github.nickoh1.droidstation.launch.EmulatorChoice
import io.github.nickoh1.droidstation.launch.EmulatorCatalog
import io.github.nickoh1.droidstation.ui.theme.AccentBlue
import io.github.nickoh1.droidstation.ui.theme.DeepSpace
import io.github.nickoh1.droidstation.ui.theme.DroidStationTheme
import io.github.nickoh1.droidstation.ui.theme.Midnight
import io.github.nickoh1.droidstation.ui.theme.SurfaceGlass
import io.github.nickoh1.droidstation.ui.theme.TextPrimary
import io.github.nickoh1.droidstation.ui.theme.TextSecondary

/** One line in the picker. [id] null = Automatic. */
private data class PickerRow(val id: String?, val label: String, val isOtherApp: Boolean)

/**
 * A panel over the home screen for choosing the emulator a game opens in,
 * either for just that game or for its whole system:
 *
 *   ┌ Emulator for Frostline ───────────┐
 *   │ [This game]  All PS2 games        │  <- tabs: ◀ ▶ or L1 / R1
 *   │ ✓ Same as all PS2 games (ARMSX2)  │  <- no choice of its own
 *   │   NetherSX2                       │  <- emulators we know, installed
 *   │   ARMSX2                          │
 *   │ OTHER APPS                        │
 *   │   Some App                        │  <- anything else that opens files
 *   └───────────────────────────────────┘
 *
 * On the "All PS2 games" tab the first row is "Automatic" instead.
 *
 * Up/Down move, A picks, B (or Back) closes. Like the home screen, the
 * panel takes focus itself and handles the keys, so the tiles behind it
 * don't react while it's open.
 *
 * @param onChoose called with the tab the choice was made on and the
 *   picked choice id (null = the first row).
 */
@Composable
fun EmulatorPicker(
    state: EmulatorPickerState,
    onChoose: (PickerScope, String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The picker always opens on "This game": it was opened on a game.
    var scope by remember(state) { mutableStateOf(PickerScope.GAME) }

    val system = state.platform.shortName
    val firstRowLabel = when (scope) {
        PickerScope.GAME -> state.systemEmulatorName
            ?.let { stringResource(R.string.picker_same_as_system_with, system, it) }
            ?: stringResource(R.string.picker_same_as_system, system)
        PickerScope.SYSTEM -> state.automaticName
            ?.let { stringResource(R.string.picker_automatic_with, it) }
            ?: stringResource(R.string.picker_automatic)
    }
    // remember(...) builds the rows again only if one of these changes.
    val rows = remember(state, firstRowLabel) {
        listOf(PickerRow(null, firstRowLabel, isOtherApp = false)) +
            state.choices.map { PickerRow(it.id, it.name, it is EmulatorChoice.OtherApp) }
    }
    val savedId = when (scope) {
        PickerScope.GAME -> state.gameChoiceId
        PickerScope.SYSTEM -> state.systemChoiceId
    }
    // If the saved app was uninstalled, it isn't in the list: mark the first
    // row instead, since that's what will be used.
    val currentIndex = rows.indexOfFirst { it.id == savedId }.coerceAtLeast(0)
    // Switching tabs moves the highlight to that tab's saved choice.
    var focusedIndex by remember(state, scope) { mutableIntStateOf(currentIndex) }
    val switchTab = { scope = if (scope == PickerScope.GAME) PickerScope.SYSTEM else PickerScope.GAME }

    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    // Keep the highlighted row in view, with a couple of rows above it.
    LaunchedEffect(focusedIndex) { listState.animateScrollToItem((focusedIndex - 2).coerceAtLeast(0)) }

    // Back gestures and the touch Back button (key presses are handled below).
    BackHandler(onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepSpace.copy(alpha = 0.7f))
            // Tapping outside the panel closes it. No ripple on the dark backdrop.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .onKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                when (event.key) {
                    Key.DirectionUp -> if (isDown) focusedIndex = (focusedIndex - 1).coerceAtLeast(0)
                    Key.DirectionDown -> if (isDown) focusedIndex = (focusedIndex + 1).coerceAtMost(rows.lastIndex)
                    // There are only two tabs, so left and right both just switch.
                    Key.DirectionLeft, Key.DirectionRight, Key.ButtonL1, Key.ButtonR1 -> if (isDown) switchTab()
                    // On release, like the home screen, so the next screen never gets a stray "release".
                    Key.ButtonA, Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> if (isUp) onChoose(scope, rows[focusedIndex].id)
                    Key.ButtonB, Key.Back, Key.Escape -> if (isUp) onDismiss()
                    // Not ours (e.g. volume): let Android handle it. The home
                    // screen ignores keys while the picker is open.
                    else -> return@onKeyEvent false
                }
                true
            }
            .focusRequester(focusRequester)
            .focusable(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .systemBarsPadding()
                .padding(24.dp)
                .width(440.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Midnight)
                // An empty click handler so taps on the panel don't reach the backdrop and close it.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(24.dp),
        ) {
            Text(
                text = stringResource(R.string.picker_title, state.game.title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PickerTab(stringResource(R.string.picker_tab_game), selected = scope == PickerScope.GAME) {
                    scope = PickerScope.GAME
                }
                PickerTab(stringResource(R.string.picker_tab_system, system), selected = scope == PickerScope.SYSTEM) {
                    scope = PickerScope.SYSTEM
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when (scope) {
                    PickerScope.GAME -> stringResource(R.string.picker_hint_game)
                    PickerScope.SYSTEM -> stringResource(R.string.picker_hint_system, system)
                },
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.heightIn(max = 260.dp),
            ) {
                itemsIndexed(rows, key = { _, row -> row.id ?: "automatic" }) { index, row ->
                    // A heading above the first "other app".
                    if (row.isOtherApp && !rows[index - 1].isOtherApp) {
                        Text(
                            text = stringResource(R.string.picker_other_apps),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 12.dp),
                        )
                    }
                    PickerRowItem(
                        row = row,
                        focused = index == focusedIndex,
                        current = index == currentIndex,
                        onClick = { onChoose(scope, row.id) },
                    )
                }
            }
        }
    }
}

/** One tab at the top of the picker. The selected one is filled in. */
@Composable
private fun PickerTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) TextPrimary else TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) SurfaceGlass else Color.Transparent)
            .border(2.dp, if (selected) AccentBlue else SurfaceGlass, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun PickerRowItem(row: PickerRow, focused: Boolean, current: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (focused) SurfaceGlass else Color.Transparent)
            .border(2.dp, if (focused) AccentBlue else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A check mark next to the saved choice. Width is kept even without
        // it, so all the names line up.
        Text(
            text = if (current) "✓" else "",
            style = MaterialTheme.typography.bodyLarge,
            color = AccentBlue,
            modifier = Modifier.width(28.dp),
        )
        Text(text = row.label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
    }
}

@Preview(widthDp = 860, heightDp = 400, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun EmulatorPickerPreview() {
    DroidStationTheme {
        EmulatorPicker(
            state = EmulatorPickerState(
                game = SampleGames.games.first { it.platform == Platform.PS2 },
                choices = EmulatorCatalog.forPlatform(Platform.PS2).map { EmulatorChoice.Known(it) } +
                    EmulatorChoice.OtherApp(EmulatorApp("com.example.files", "com.example.files.Open"), "Some App"),
                gameChoiceId = null,
                systemChoiceId = "armsx2",
                automaticName = "NetherSX2",
                systemEmulatorName = "ARMSX2",
            ),
            onChoose = { _, _ -> },
            onDismiss = {},
        )
    }
}
