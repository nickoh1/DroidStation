package io.github.nickoh1.droidstation.ui.home

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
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
import kotlinx.coroutines.delay
import java.util.Date

private val TileSize = 120.dp

/**
 * The console-style home screen:
 *
 *   ┌───────────────────────────────────────────┐
 *   │ Games                        12:30  (P)   │  <- top bar
 *   │                                           │
 *   │  [■] [■] [■] [■] [■] [■]                  │  <- game row
 *   │  Game Title                               │
 *   │  PS1 · 1998                               │  <- details of the
 *   │  Short description...                     │     selected game
 *   └───────────────────────────────────────────┘
 *
 * The whole background takes the colors of the selected game.
 */
@Composable
fun HomeScreen(
    games: List<Game>,
    modifier: Modifier = Modifier,
) {
    // Which tile is selected. rememberSaveable keeps the value when the
    // screen is rebuilt, e.g. after rotating the device.
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedGame = games.getOrNull(selectedIndex)

    Box(modifier = modifier.fillMaxSize().background(DeepSpace)) {
        HomeBackground(game = selectedGame)

        Column(
            modifier = Modifier
                .fillMaxSize()
                // Keep content clear of the status and navigation bars,
                // since MainActivity draws edge to edge.
                .systemBarsPadding()
                .padding(vertical = 16.dp),
        ) {
            TopBar(modifier = Modifier.padding(horizontal = 48.dp))

            // Takes up all free space, pushing the row and details down.
            Spacer(modifier = Modifier.weight(1f))

            LazyRow(
                // Vertical padding leaves room for the selected tile to grow.
                contentPadding = PaddingValues(horizontal = 48.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                itemsIndexed(games, key = { _, game -> game.id }) { index, game ->
                    GameTile(
                        game = game,
                        selected = index == selectedIndex,
                        onClick = { selectedIndex = index },
                        modifier = Modifier.width(TileSize),
                    )
                }
            }

            if (selectedGame != null) {
                GameDetails(
                    game = selectedGame,
                    modifier = Modifier.padding(start = 48.dp, end = 48.dp, top = 16.dp),
                )
            }
        }
    }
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
            Box(modifier = Modifier.fillMaxSize().background(gameArtBrush(shownGame)))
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
private fun TopBar(modifier: Modifier = Modifier) {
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
        Clock()
        Spacer(modifier = Modifier.width(16.dp))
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
            text = "${game.platform} · ${game.year}",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = game.description,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            // Long lines are hard to read, so cap the width.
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
        HomeScreen(games = SampleGames.games)
    }
}
