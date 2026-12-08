package io.github.nickoh1.droidstation.ui.home

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.nickoh1.droidstation.R
import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.SampleGames
import io.github.nickoh1.droidstation.ui.theme.DeepSpace
import io.github.nickoh1.droidstation.ui.theme.DroidStationTheme
import io.github.nickoh1.droidstation.ui.theme.SurfaceGlass
import io.github.nickoh1.droidstation.ui.theme.TextPrimary
import io.github.nickoh1.droidstation.ui.theme.TextSecondary
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File
import java.util.Date

private val TileSize = 120.dp

/**
 * The console-style home screen:
 *
 *   ┌───────────────────────────────────────────┐
 *   │ Games                        12:30  (P)   │  <- top bar
 *   │                                           │
 *   │  [■] [■] [■] [■] [■] [+]                  │  <- game row, then "add folder"
 *   │  Game Title                               │
 *   │  PS1 · 1998                               │  <- details of the
 *   │  Short description...                     │     selected game
 *   └───────────────────────────────────────────┘
 *
 * The whole background shows a screenshot of the selected game (or its
 * colors, until artwork has been downloaded).
 *
 * This composable only draws what it's given and reports clicks through
 * callbacks ("stateless"), which is what lets @Preview show it with
 * sample games. HomeRoute connects it to the real library.
 */
@Composable
fun HomeScreen(
    games: List<Game>,
    isLoading: Boolean,
    isScanning: Boolean,
    onAddFolder: () -> Unit,
    onLaunchGame: (Game) -> Unit,
    onOpenEmulatorPicker: (Game) -> Unit,
    onOpenArtworkPanel: () -> Unit,
    modifier: Modifier = Modifier,
    /** A short message over the screen, e.g. why a game didn't start. */
    notice: String? = null,
    /**
     * A panel drawn on top of everything, like the emulator picker or the
     * artwork panel, or null when none is open. It's passed in as
     * a composable "slot" so this screen doesn't need to know how the
     * panels work.
     */
    overlay: (@Composable () -> Unit)? = null,
) {
    // The row is every game plus the "add folder" tile at the end, which
    // sits at index games.size.
    val tileCount = games.size + 1

    // Which tile is selected. rememberSaveable keeps the value when the
    // screen is rebuilt, e.g. after rotating the device. coerceAtMost keeps
    // it valid if games disappear after a rescan.
    var savedIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedIndex = savedIndex.coerceAtMost(tileCount - 1)
    val selectedGame = games.getOrNull(selectedIndex) // null = the "add folder" tile

    // LazyListState remembers how far the row is scrolled. We start it at
    // the selected game, so after a rotation the row isn't reset to the start.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)

    // A FocusRequester is a "handle" we attach to a composable so we can
    // give it keyboard/controller focus from code.
    val focusRequester = remember { FocusRequester() }

    // Key events (D-pad, keyboard, controller buttons) only go to the
    // composable that has focus, so grab focus as soon as the screen appears.
    // A panel takes focus while it's open, so take it back when it closes.
    val overlayOpen = overlay != null
    LaunchedEffect(overlayOpen) { if (!overlayOpen) focusRequester.requestFocus() }

    // Whenever the selection changes, slide the row so the selected game
    // sits at the left edge, like a console dashboard. If the user holds a
    // direction, each new selection cancels the previous slide and starts a new one.
    LaunchedEffect(selectedIndex) { listState.animateScrollToItem(selectedIndex) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepSpace)
            // The whole screen listens for controller input. onKeyEvent and
            // focusRequester must come BEFORE focusable() in the chain so
            // they apply to it.
            .onKeyEvent { event ->
                // While a panel is open, keys it doesn't use bubble up to
                // here (onKeyEvent also runs for keys from children). Ignore
                // them, so the row doesn't move behind the panel.
                if (overlayOpen) return@onKeyEvent false
                if (event.key in MenuKeys) {
                    if (event.type == KeyEventType.KeyUp) onOpenArtworkPanel()
                    return@onKeyEvent true
                }
                if (event.key == Key.ButtonY) {
                    if (event.type == KeyEventType.KeyUp && selectedGame != null) onOpenEmulatorPicker(selectedGame)
                    return@onKeyEvent true
                }
                if (event.key in ConfirmKeys) {
                    // We act when the button is released: acting on press
                    // would open the emulator (or folder picker), which
                    // would then get the "release" and might press
                    // something in its own menus.
                    if (event.type == KeyEventType.KeyUp && !isLoading) {
                        if (selectedGame != null) onLaunchGame(selectedGame) else onAddFolder()
                    }
                    return@onKeyEvent true
                }
                val newIndex = homeKeyToIndex(event, selectedIndex, tileCount)
                    ?: return@onKeyEvent false // not our key: let Android handle it (e.g. Back)
                savedIndex = newIndex
                true // "consumed": nobody else should react to this key
            }
            .focusRequester(focusRequester)
            .focusable(),
    ) {
        HomeBackground(game = selectedGame)

        Column(
            modifier = Modifier
                .fillMaxSize()
                // Keep content clear of the status and navigation bars,
                // since MainActivity draws edge to edge.
                .systemBarsPadding()
                .padding(vertical = 16.dp),
        ) {
            TopBar(
                isScanning = isScanning,
                onOpenArtworkPanel = onOpenArtworkPanel,
                modifier = Modifier.padding(horizontal = 48.dp),
            )

            // Takes up all free space, pushing the row and details down.
            Spacer(modifier = Modifier.weight(1f))

            // Show nothing until the database has answered, instead of
            // briefly showing an empty library on every launch.
            if (!isLoading) {
                LazyRow(
                    state = listState,
                    // Vertical padding leaves room for the selected tile to grow.
                    contentPadding = PaddingValues(horizontal = 48.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    itemsIndexed(games, key = { _, game -> game.id }) { index, game ->
                        GameTile(
                            game = game,
                            selected = index == selectedIndex,
                            // Touch: the first tap selects the game, the second starts it.
                            onClick = { if (index == selectedIndex) onLaunchGame(game) else savedIndex = index },
                            // Touch: press and hold a game to pick its system's emulator.
                            onLongClick = {
                                savedIndex = index
                                onOpenEmulatorPicker(game)
                            },
                            modifier = Modifier.width(TileSize),
                        )
                    }
                    item(key = ADD_FOLDER_KEY) {
                        AddFolderTile(
                            selected = selectedGame == null,
                            // Touch: the first tap selects the tile, the second opens the picker.
                            onClick = { if (selectedGame == null) onAddFolder() else savedIndex = games.size },
                            modifier = Modifier.width(TileSize),
                        )
                    }
                }

                val detailsModifier = Modifier.padding(start = 48.dp, end = 48.dp, top = 16.dp)
                if (selectedGame != null) {
                    GameDetails(game = selectedGame, modifier = detailsModifier)
                } else {
                    AddFolderDetails(libraryEmpty = games.isEmpty(), modifier = detailsModifier)
                }
            }
        }

        overlay?.invoke()

        if (notice != null) {
            Notice(
                text = notice,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .systemBarsPadding()
                    .padding(top = 64.dp, start = 48.dp, end = 48.dp),
            )
        }
    }
}

/** A frosted "pill" with a short message, like a console's pop-up notification. */
@Composable
private fun Notice(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = TextPrimary,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceGlass)
            .padding(horizontal = 24.dp, vertical = 12.dp),
    )
}

/** Start / Menu: open the artwork panel. */
private val MenuKeys = setOf(Key.ButtonStart, Key.Menu)

/** A / Enter / D-pad center: the "confirm" buttons. */
private val ConfirmKeys = setOf(Key.ButtonA, Key.Enter, Key.NumPadEnter, Key.DirectionCenter)

/** LazyRow keys must be unique; game ids are numbers, so a string can't clash. */
private const val ADD_FOLDER_KEY = "add-folder"

/**
 * Works out where the selection moves for a key press, or returns null if
 * the key isn't one the home screen uses.
 *
 * - D-pad left/right move one game. The left stick works too: Android turns
 *   stick movement into D-pad key presses for us.
 * - L1/R1 (shoulder buttons) jump to the first/last game.
 *
 * We react to KeyDown, not KeyUp. Holding a direction sends KeyDown again
 * and again (key repeat), so holding scrolls through the row.
 * At either end the selection stops instead of wrapping around, but we
 * still consume the key so focus doesn't wander off.
 */
private fun homeKeyToIndex(event: KeyEvent, current: Int, count: Int): Int? {
    if (event.type != KeyEventType.KeyDown || count == 0) return null
    val target = when (event.key) {
        Key.DirectionLeft -> current - 1
        Key.DirectionRight -> current + 1
        Key.ButtonL1 -> 0
        Key.ButtonR1 -> count - 1
        else -> return null
    }
    return target.coerceIn(0, count - 1)
}

/**
 * Full-screen background made from the selected game's art. Crossfade
 * fades the old background out and the new one in when the selection changes.
 */
@Composable
private fun HomeBackground(game: Game?) {
    Crossfade(
        targetState = game,
        animationSpec = tween(durationMillis = 400),
        label = "homeBackground",
    ) { shownGame ->
        if (shownGame != null) {
            // The game's colors first, so there's something to see while
            // the picture loads, and for games without one.
            Box(modifier = Modifier.fillMaxSize().background(gameArtBrush(shownGame))) {
                if (shownGame.backgroundPath != null) {
                    // AsyncImage (from Coil) loads the file on a background
                    // thread and draws it once it's ready. Crop fills the
                    // whole screen, cutting off the edges that don't fit.
                    AsyncImage(
                        model = File(shownGame.backgroundPath),
                        contentDescription = null, // decoration only
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    // A dark "scrim" over the art, strongest at the bottom, so white text
    // stays readable on any background color.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to DeepSpace.copy(alpha = 0.35f),
                    0.5f to DeepSpace.copy(alpha = 0.55f),
                    1f to DeepSpace.copy(alpha = 0.95f),
                ),
            ),
    )
}

@Composable
private fun TopBar(isScanning: Boolean, onOpenArtworkPanel: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.home_tab_games),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.weight(1f))
        if (isScanning) {
            Text(
                text = stringResource(R.string.home_scanning),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.width(16.dp))
        }
        Clock()
        Spacer(modifier = Modifier.width(16.dp))
        // Touch way into the artwork panel (with a controller: Start).
        Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = stringResource(R.string.artwork_title),
            tint = TextPrimary,
            modifier = Modifier
                .clip(CircleShape)
                // Like the tiles: the home screen keeps controller focus.
                .focusProperties { canFocus = false }
                .clickable(onClick = onOpenArtworkPanel)
                .padding(6.dp)
                .size(24.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        ProfileAvatar()
    }
}

/** Shows the current time and updates itself at the start of every minute. */
@Composable
private fun Clock() {
    val context = LocalContext.current
    // getTimeFormat follows the device's 12/24-hour setting.
    val formatter = remember(context) { DateFormat.getTimeFormat(context) }
    var now by remember { mutableStateOf(Date()) }

    // LaunchedEffect runs a coroutine while the Clock is on screen and
    // cancels it when the Clock goes away, so the loop never leaks.
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            // Sleep until the next minute starts.
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    Text(
        text = formatter.format(now),
        style = MaterialTheme.typography.labelMedium,
        color = TextPrimary,
    )
}

/** Placeholder profile picture: a frosted circle with the player's initial. */
@Composable
private fun ProfileAvatar() {
    val description = stringResource(R.string.home_profile)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(SurfaceGlass)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = description.take(1),
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
        )
    }
}

@Composable
private fun GameDetails(game: Game, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = game.title,
            style = MaterialTheme.typography.displaySmall,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            // listOfNotNull drops the year if we don't know it yet: "PS1 · 1998" or just "PS1".
            text = listOfNotNull(game.platform.shortName, game.year?.toString()).joinToString(" · "),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            // Real games have no description, so they show the file name.
            text = game.description ?: game.fileName,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            // Long lines are hard to read, so cap the width.
            modifier = Modifier.widthIn(max = 480.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.home_game_buttons),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
    }
}

/** Explains the "add folder" tile; doubles as the welcome text when the library is empty. */
@Composable
private fun AddFolderDetails(libraryEmpty: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(if (libraryEmpty) R.string.home_empty_title else R.string.home_add_folder),
            style = MaterialTheme.typography.displaySmall,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_add_folder_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            modifier = Modifier.widthIn(max = 480.dp),
        )
    }
}

// @Preview draws this composable in Android Studio's design pane without
// running the app. The size matches a landscape handheld screen.
@Preview(widthDp = 860, heightDp = 400, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun HomeScreenPreview() {
    DroidStationTheme {
        HomeScreen(
            games = SampleGames.games,
            isLoading = false,
            isScanning = true,
            onAddFolder = {},
            onLaunchGame = {},
            onOpenEmulatorPicker = {},
            onOpenArtworkPanel = {},
            notice = "No emulator for PS1 found. Install DuckStation or RetroArch.",
        )
    }
}

@Preview(widthDp = 860, heightDp = 400, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun EmptyHomeScreenPreview() {
    DroidStationTheme {
        HomeScreen(
            games = emptyList(),
            isLoading = false,
            isScanning = false,
            onAddFolder = {},
            onLaunchGame = {},
            onOpenEmulatorPicker = {},
            onOpenArtworkPanel = {},
        )
    }
}
