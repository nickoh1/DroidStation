package io.github.nickoh1.droidstation.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.ui.theme.TextPrimary

/** How much bigger the selected tile gets. */
const val SELECTED_TILE_SCALE = 1.15f

private val TileShape = RoundedCornerShape(12.dp)

/**
 * A square game tile for the row on the home screen.
 *
 * The selected tile grows a little and gets a white border. Instead of
 * jumping straight to the new size, animateFloatAsState slides the scale
 * smoothly to its target every time `selected` changes.
 */
@Composable
fun GameTile(
    game: Game,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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
            .background(gameArtBrush(game))
            .border(
                width = 3.dp,
                color = if (selected) TextPrimary else Color.Transparent,
                shape = TileShape,
            )
            // The home screen itself handles the controller and keeps focus,
            // so a tile must never take focus. Tapping still works.
            .focusProperties { canFocus = false }
            .clickable(onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Placeholder "cover art": the title on top of the game's gradient.
        Text(
            text = game.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

/** Turns a game's two placeholder colors into a diagonal gradient. */
fun gameArtBrush(game: Game): Brush =
    Brush.linearGradient(listOf(Color(game.artStart), Color(game.artEnd)))
