package io.github.nickoh1.droidstation.ui.home

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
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
 *   │ Games                     12:30 🔍 ⚙ (P)  │  <- top bar (tabs, or the search box)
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
    onToggleFavorite: (Game) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** A short message over the screen, e.g. why a game didn't start. */
    notice: String? = null,
    /**
     * A panel drawn on top of everything, like the emulator picker or the
     * settings panel, or null when none is open. It's passed in as
     * a composable "slot" so this screen doesn't need to know how the
     * panels work.
     */
    overlay: (@Composable () -> Unit)? = null,
) {
    // The tabs: Games, Favorites, then one per system in the library.
    // remember(games) works it out again only when the library changes.
    val tabs = remember(games) { homeTabs(games) }

    // Which tab is open, saved as its key (see HomeTab.key) so it survives
    // the screen being rebuilt, e.g. after rotating the device.
    var tabKey by rememberSaveable { mutableStateOf(HomeTab.All.key) }
    val tab = tabs.tabForKey(tabKey)
    val tabIndex = tabs.indexOf(tab)

    // Search: while it's open, the tabs make way for a search box and the
    // row shows the games whose title matches, from the whole library.
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    // Whether the search box itself has focus (i.e. the player is typing).
    var typing by remember { mutableStateOf(false) }

    val shownGames = if (searching) searchGames(games, query) else tab.gamesIn(games)
    // Search results get their own remembered position, under a key no tab uses.
    val positionKey = if (searching) SEARCH_KEY else tab.key

    // On the Games tab the row ends with the "add folder" tile, which sits
    // at index shownGames.size. The other tabs have no such tile.
    val hasAddFolderTile = !searching && tab == HomeTab.All
    val tileCount = shownGames.size + if (hasAddFolderTile) 1 else 0

    // The selected tile of every tab, by tab key, so coming back to a tab
    // lands on the game you left it on. A tab not in the map starts at 0.
    var positions by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    // coerceIn keeps the index valid if games disappear (after a rescan,
    // or un-favoriting one).
    val selectedIndex = (positions[positionKey] ?: 0).coerceIn(0, maxOf(tileCount - 1, 0))
    // null = the "add folder" tile, or nothing at all (no favorites yet).
    val selectedGame = shownGames.getOrNull(selectedIndex)

    /** Selects the tile at [index] in the open tab (or the search results). */
    fun select(index: Int) {
        // `+` makes a new map with this one entry added or replaced.
        positions = positions + (positionKey to index)
    }

    /** Starts [game]. */
    fun launch(game: Game) {
        onLaunchGame(game)
        // On the Recent tab the game just played moves to the front, so
        // follow it there; otherwise coming back would land on another game.
        if (tab == HomeTab.Recent) select(0)
    }

    // LazyListState remembers how far the row is scrolled. We start it at
    // the selected game, so after a rotation the row isn't reset to the start.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)

    // A FocusRequester is a "handle" we attach to a composable so we can
    // give it keyboard/controller focus from code.
    val focusRequester = remember { FocusRequester() }
    val searchBox = remember { FocusRequester() }
    // The on-screen keyboard, so we can show it for the search box and hide it after.
    val keyboard = LocalSoftwareKeyboardController.current

    // Counts requests to type in the search box. The box only exists from
    // the next frame on, so a LaunchedEffect (which runs after drawing)
    // focuses it whenever this number goes up.
    var typeRequests by remember { mutableIntStateOf(0) }
    LaunchedEffect(typeRequests) {
        if (typeRequests > 0) {
            searchBox.requestFocus()
            keyboard?.show()
        }
    }

    /** Opens the search (or goes back to typing in it) with the keyboard up. */
    fun startTyping() {
        searching = true
        typeRequests++
    }

    /** Done typing: hide the keyboard and give the controller back to the row. */
    fun stopTyping() {
        keyboard?.hide()
        focusRequester.requestFocus()
    }

    /** Closes the search and goes back to the tab that was open. */
    fun closeSearch() {
        if (!searching) return
        keyboard?.hide()
        searching = false
        typing = false
        query = ""
        positions = positions - SEARCH_KEY
        focusRequester.requestFocus()
    }

    /** Opens another tab, at the game it was last left on. */
    fun switchTab(newTab: HomeTab) {
        closeSearch()
        tabKey = newTab.key
    }

    // Key events (D-pad, keyboard, controller buttons) only go to the
    // composable that has focus, so grab focus as soon as the screen appears.
    // A panel takes focus while it's open, so take it back when it closes.
    val overlayOpen = overlay != null
    LaunchedEffect(overlayOpen) { if (!overlayOpen) focusRequester.requestFocus() }

    // Whenever the selection changes, slide the row so the selected game
    // sits at the left edge, like a console dashboard. If the user holds a
    // direction, each new selection cancels the previous slide and starts a new one.
    // The tab is a key too: after switching, the new row jumps to its own
    // selection. So is the search, so new results start at the front.
    LaunchedEffect(tab, searching, query, selectedIndex) {
        if (tileCount > 0) listState.animateScrollToItem(selectedIndex)
    }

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
                // While typing, keys the search box doesn't use (the D-pad
                // at the end of the text, say) bubble up too: leave them.
                if (typing) return@onKeyEvent false
                if (event.key in MenuKeys) {
                    if (event.type == KeyEventType.KeyUp) onOpenSettings()
                    return@onKeyEvent true
                }
                // Select opens the search. In the results, Select or Up goes
                // back to typing, and B closes the search.
                if (event.key in SearchKeys || (searching && event.key == Key.DirectionUp)) {
                    if (event.type == KeyEventType.KeyUp) startTyping()
                    return@onKeyEvent true
                }
                if (searching && event.key in CloseSearchKeys) {
                    if (event.type == KeyEventType.KeyUp) closeSearch()
                    return@onKeyEvent true
                }
                if (event.key == Key.ButtonY) {
                    if (event.type == KeyEventType.KeyUp && selectedGame != null) onOpenEmulatorPicker(selectedGame)
                    return@onKeyEvent true
                }
                if (event.key == Key.ButtonX) {
                    if (event.type == KeyEventType.KeyUp && selectedGame != null) onToggleFavorite(selectedGame)
                    return@onKeyEvent true
                }
                // L2 / R2 (the triggers): previous / next tab. They wrap
                // around: R2 on the last system goes back to Games, and L2
                // on Games goes to the last system. floorMod (instead of %)
                // turns -1 into the last index rather than staying negative.
                if (event.key == Key.ButtonL2 || event.key == Key.ButtonR2) {
                    if (event.type == KeyEventType.KeyDown) {
                        val step = if (event.key == Key.ButtonL2) -1 else 1
                        switchTab(tabs[Math.floorMod(tabIndex + step, tabs.size)])
                    }
                    return@onKeyEvent true
                }
                if (event.key in ConfirmKeys) {
                    // We act when the button is released: acting on press
                    // would open the emulator (or folder picker), which
                    // would then get the "release" and might press
                    // something in its own menus.
                    if (event.type == KeyEventType.KeyUp && !isLoading) {
                        when {
                            selectedGame != null -> launch(selectedGame)
                            hasAddFolderTile -> onAddFolder()
                        }
                    }
                    return@onKeyEvent true
                }
                val newIndex = homeKeyToIndex(event, selectedIndex, tileCount)
                    ?: return@onKeyEvent false // not our key: let Android handle it (e.g. Back)
                select(newIndex)
                true // "consumed": nobody else should react to this key
            }
            .focusRequester(focusRequester)
            .focusable(),
    ) {
        // Back (or B, which Android turns into Back) closes the search
        // before it would leave the app. A panel's own BackHandler, added
        // later, goes first while the panel is open.
        BackHandler(enabled = searching, onBack = ::closeSearch)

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
                tabs = tabs,
                selectedTab = tabIndex,
                onTabClick = ::switchTab,
                isScanning = isScanning,
                onOpenSearch = ::startTyping,
                onOpenSettings = onOpenSettings,
                // While searching, the search box takes the tabs' place.
                search = if (!searching) null else {
                    {
                        SearchBox(
                            query = query,
                            onQueryChange = {
                                query = it
                                // New results: start again from the first one.
                                positions = positions - SEARCH_KEY
                            },
                            onDone = ::stopTyping,
                            onClose = ::closeSearch,
                            modifier = Modifier
                                .focusRequester(searchBox)
                                .onFocusChanged { typing = it.isFocused },
                        )
                    }
                },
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
                    itemsIndexed(shownGames, key = { _, game -> game.id }) { index, game ->
                        GameTile(
                            game = game,
                            selected = index == selectedIndex,
                            // Touch: the first tap selects the game, the second starts it.
                            onClick = { if (index == selectedIndex) launch(game) else select(index) },
                            // Touch: press and hold a game to pick its system's emulator.
                            onLongClick = {
                                select(index)
                                onOpenEmulatorPicker(game)
                            },
                            modifier = Modifier.width(TileSize),
                        )
                    }
                    if (hasAddFolderTile) {
                        item(key = ADD_FOLDER_KEY) {
                            AddFolderTile(
                                selected = selectedGame == null,
                                // Touch: the first tap selects the tile, the second opens the picker.
                                onClick = { if (selectedGame == null) onAddFolder() else select(shownGames.size) },
                                modifier = Modifier.width(TileSize),
                            )
                        }
                    }
                }

                val detailsModifier = Modifier.padding(start = 48.dp, end = 48.dp, top = 16.dp)
                when {
                    selectedGame != null -> GameDetails(
                        game = selectedGame,
                        onToggleFavorite = { onToggleFavorite(selectedGame) },
                        modifier = detailsModifier,
                    )
                    hasAddFolderTile -> AddFolderDetails(libraryEmpty = games.isEmpty(), modifier = detailsModifier)
                    searching -> EmptyTabDetails(
                        title = R.string.home_no_results_title,
                        hint = R.string.home_no_results_hint,
                        modifier = detailsModifier,
                    )
                    tab == HomeTab.Recent -> EmptyTabDetails(
                        title = R.string.home_no_recent_title,
                        hint = R.string.home_no_recent_hint,
                        modifier = detailsModifier,
                    )
                    else -> EmptyTabDetails(
                        title = R.string.home_no_favorites_title,
                        hint = R.string.home_no_favorites_hint,
                        modifier = detailsModifier,
                    )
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

/** Start / Menu: open the settings panel. */
private val MenuKeys = setOf(Key.ButtonStart, Key.Menu)

/** Select opens the search; so does "/" on a keyboard. */
private val SearchKeys = setOf(Key.ButtonSelect, Key.Slash)

/** B / Escape: close the search. (Back is handled by BackHandler.) */
private val CloseSearchKeys = setOf(Key.ButtonB, Key.Escape)

/** In the search box: done typing, go to the results. */
private val DoneTypingKeys = setOf(Key.DirectionDown, Key.ButtonA, Key.ButtonSelect, Key.Enter, Key.NumPadEnter)

/** The remembered position of the search results; no tab key looks like this. */
private const val SEARCH_KEY = "search"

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
private fun TopBar(
    tabs: List<HomeTab>,
    selectedTab: Int,
    onTabClick: (HomeTab) -> Unit,
    isScanning: Boolean,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    /** The search box to show instead of the tabs, or null to show the tabs. */
    search: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // "L2  Games  Favorites  PS2 ...  R2": the trigger hints sit on either
        // side of the tabs. This inner Row takes all the space the clock and
        // icons on the right don't need.
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (search != null) {
                search()
            } else {
                TabButtonHint(text = "L2")
                TabStrip(
                    tabs = tabs,
                    selectedTab = selectedTab,
                    onTabClick = onTabClick,
                    // fill = false: only as wide as the tabs need (so R2 sits
                    // right after them), but never wider than the space left.
                    modifier = Modifier.weight(1f, fill = false),
                )
                TabButtonHint(text = "R2")
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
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
        // Touch ways into the search (Select) and settings (Start).
        TopBarIcon(Icons.Filled.Search, stringResource(R.string.search_title), onClick = onOpenSearch)
        Spacer(modifier = Modifier.width(4.dp))
        TopBarIcon(Icons.Filled.Settings, stringResource(R.string.settings_title), onClick = onOpenSettings)
        Spacer(modifier = Modifier.width(10.dp))
        ProfileAvatar()
    }
}

/** A small round icon button in the top bar, for touch. */
@Composable
private fun TopBarIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Icon(
        imageVector = icon,
        contentDescription = description,
        tint = TextPrimary,
        modifier = Modifier
            .clip(CircleShape)
            // Like the tiles: the home screen keeps controller focus.
            .focusProperties { canFocus = false }
            .clickable(onClick = onClick)
            .padding(6.dp)
            .size(24.dp),
    )
}

/**
 * The search box that replaces the tabs while searching: a magnifier, the
 * text being typed (or a hint while it's empty), and button hints.
 *
 * BasicTextField is the bare text field Material's TextField is built on;
 * here it's easier to make it match the dark top bar.
 */
@Composable
private fun SearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceGlass)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
            cursorBrush = SolidColor(TextPrimary),
            // The keyboard's Enter key shows a magnifier and acts like Down.
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onDone() }),
            // "Preview" sees keys before the text field does, so A and the
            // D-pad don't get swallowed by the text field. We act on key up,
            // so the key's "up" doesn't land on the row and start a game.
            modifier = modifier
                .weight(1f)
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        in DoneTypingKeys -> {
                            if (event.type == KeyEventType.KeyUp) onDone()
                            true
                        }
                        in CloseSearchKeys -> {
                            if (event.type == KeyEventType.KeyUp) onClose()
                            true
                        }
                        else -> false
                    }
                },
            // decorationBox draws around the editable text: here, a hint
            // in its place while nothing has been typed.
            decorationBox = { innerTextField ->
                Box {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
            },
        )
        Spacer(modifier = Modifier.width(10.dp))
        TabButtonHint(text = stringResource(R.string.search_close_hint))
    }
}

/**
 * The tab names in a row that scrolls sideways when there are more
 * systems than fit. The open tab is bright, the others dimmed.
 */
@Composable
private fun TabStrip(
    tabs: List<HomeTab>,
    selectedTab: Int,
    onTabClick: (HomeTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stripState = rememberLazyListState()

    // Keep the open tab in view. If it's already fully on screen, leave the
    // strip alone (so it doesn't jump around); otherwise scroll so it's
    // shown with the tab before it, for a hint of where you came from.
    LaunchedEffect(selectedTab) {
        val layout = stripState.layoutInfo
        val item = layout.visibleItemsInfo.firstOrNull { it.index == selectedTab }
        val fullyVisible = item != null &&
            item.offset >= layout.viewportStartOffset &&
            item.offset + item.size <= layout.viewportEndOffset
        if (!fullyVisible) stripState.animateScrollToItem(maxOf(selectedTab - 1, 0))
    }

    LazyRow(state = stripState, modifier = modifier) {
        itemsIndexed(tabs, key = { _, tab -> tab.key }) { index, tab ->
            Text(
                text = tabLabel(tab),
                style = MaterialTheme.typography.titleMedium,
                color = if (index == selectedTab) TextPrimary else TextSecondary,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .focusProperties { canFocus = false }
                    .clickable { onTabClick(tab) } // touch
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/** The name shown for a tab: "Games", "Favorites", or a system like "PS2". */
@Composable
private fun tabLabel(tab: HomeTab): String = when (tab) {
    HomeTab.All -> stringResource(R.string.home_tab_games)
    HomeTab.Recent -> stringResource(R.string.home_tab_recent)
    HomeTab.Favorites -> stringResource(R.string.home_tab_favorites)
    is HomeTab.System -> tab.platform.shortName
}

/** A small controller-button label next to the tabs, like "L2". */
@Composable
private fun TabButtonHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(SurfaceGlass)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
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
private fun GameDetails(game: Game, onToggleFavorite: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = game.title,
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                // weight(1f, fill = false): a long title takes the free space
                // but still leaves room for the star after it.
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(12.dp))
            // A gold star for favorites, a faint one otherwise.
            // Tapping it is the touch way to do what X does.
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = stringResource(R.string.home_favorite),
                tint = if (game.isFavorite) FavoriteGold else TextSecondary.copy(alpha = 0.4f),
                modifier = Modifier
                    .clip(CircleShape)
                    .focusProperties { canFocus = false }
                    .clickable(onClick = onToggleFavorite)
                    .padding(6.dp)
                    .size(28.dp),
            )
        }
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

/**
 * Shown on the Recent or Favorites tab while it's empty. [title] and [hint]
 * are string resource ids (R.string...); @StringRes lets Android Studio
 * warn if something else is passed by mistake.
 */
@Composable
private fun EmptyTabDetails(@StringRes title: Int, @StringRes hint: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.displaySmall,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(hint),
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
            onToggleFavorite = {},
            onOpenSettings = {},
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
            onToggleFavorite = {},
            onOpenSettings = {},
        )
    }
}
