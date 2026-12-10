package io.github.nickoh1.droidstation.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.nickoh1.droidstation.R
import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.ui.theme.DeepSpace
import io.github.nickoh1.droidstation.ui.theme.SurfaceGlass
import io.github.nickoh1.droidstation.ui.theme.TextPrimary
import coil.compose.AsyncImage
import java.io.File

/** How much bigger the selected tile gets. */
const val SELECTED_TILE_SCALE = 1.15f

private val TileShape = RoundedCornerShape(12.dp)

/** A square game tile for the row on the home screen. */
@Composable
fun GameTile(
    game: Game,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    TileFrame(
        background = gameArtBrush(game),
        selected = selected,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
    ) {
        // Placeholder "cover art": the title on top of the game's gradient.
        // It stays underneath the box art, so it shows while the picture
        // loads, and for games without one.
        Text(
            text = game.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(8.dp),
        )
        if (game.coverPath != null) {
            // The tile is square and most boxes are taller than wide, so
            // Crop fills the tile and trims a little off the top and bottom.
            AsyncImage(
                model = File(game.coverPath),
                contentDescription = game.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (game.isFavorite) {
            // Inside a Box, align() places one child in a corner. A dark
            // circle behind the star keeps it visible on bright box art.
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = stringResource(R.string.home_favorite),
                tint = FavoriteGold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(DeepSpace.copy(alpha = 0.6f))
                    .padding(3.dp)
                    .size(16.dp),
            )
        }
    }
}

/** The star color for favorites. */
val FavoriteGold = Color(0xFFFFC83D)

/** The "+" tile at the end of the row that opens the folder picker. */
@Composable
fun AddFolderTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TileFrame(background = SolidColor(SurfaceGlass), selected = selected, onClick = onClick, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)) {
            Text(text = "+", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
            Text(
                text = stringResource(R.string.home_add_folder),
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The look every tile shares: a rounded square that grows a little and
 * gets a white border when selected.
 *
 * Instead of jumping straight to the new size, animateFloatAsState slides
 * the scale smoothly to its target every time `selected` changes.
 *
 * `content: @Composable BoxScope.() -> Unit` lets callers put any UI inside,
 * the same way Box { ... } itself works.
 */
// combinedClickable (tap + long-press) is still marked "experimental" in this
// Compose version: it works, but its API may change. @OptIn says we accept that.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TileFrame(
    background: Brush,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) SELECTED_TILE_SCALE else 1f,
        label = "tileScale",
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            // graphicsLayer scales how the tile is DRAWN without changing
            // its layout size, so the other tiles don't get pushed around.
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(TileShape)
            .background(background)
            .border(
                width = 3.dp,
                color = if (selected) TextPrimary else Color.Transparent,
                shape = TileShape,
            )
            // The home screen itself handles the controller and keeps focus,
            // so a tile must never take focus. Tapping still works.
            .focusProperties { canFocus = false }
            // combinedClickable = clickable plus long-press (and double-tap) support.
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Color pairs for placeholder art, for games without downloaded artwork.
 * Colors are 0xAARRGGBB.
 */
private val PlaceholderArt = listOf(
    0xFF6A11CB to 0xFF2575FC,
    0xFF134E5E to 0xFF71B280,
    0xFFCB2D3E to 0xFFEF473A,
    0xFF0F2027 to 0xFF2C5364,
    0xFFF7971E to 0xFFFFD200,
    0xFF8E2DE2 to 0xFF4A00E0,
    0xFF83A4D4 to 0xFFB6FBFF,
    0xFF603813 to 0xFFB29F94,
)

/**
 * A diagonal gradient for a game. The title's hash code picks the colors,
 * so each game gets the same colors every time.
 */
fun gameArtBrush(game: Game): Brush {
    // floorMod instead of %, because hashCode() can be negative.
    val (start, end) = PlaceholderArt[Math.floorMod(game.title.hashCode(), PlaceholderArt.size)]
    return Brush.linearGradient(listOf(Color(start), Color(end)))
}
