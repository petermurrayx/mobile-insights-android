// ============================================================================
// PuzzleBoardCard.kt - Main puzzle board display component
// ============================================================================
package com.example.palmistryshowcase.ui.puzzle

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.palmistryshowcase.viewmodel.Tile
import androidx.compose.runtime.remember

/**
 * Main puzzle board card container
 * Shows the puzzle grid and photo credits
 */
@Composable
fun PuzzleBoardCard(
    tiles: List<Tile>,
    puzzleImage: Bitmap?,
    onTileClick: (Tile) -> Unit,
    author: String?,
    authorLink: String?,
    isUsingFallback: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .background(Color.White, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Puzzle grid
        PuzzleBoardView(
            tiles = tiles,
            puzzleImage = puzzleImage,
            onTileClick = onTileClick
        )

        // Photo credits
        if (author != null) {
            val uriHandler = LocalUriHandler.current

            if (isUsingFallback) {
                Text(
                    text = "デフォルト画像",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                Text(
                    text = "Photo by $author",
                    fontSize = 12.sp,
                    color = Color.Black,  // Blue
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable {
                            authorLink?.let { uriHandler.openUri(it) }
                        }
                )
            }
        }
    }
}

/**
 * 3x3 Puzzle board grid
 * Displays tiles with image sections or empty space
 * Wrapped in a gray rounded container like iOS
 */
@Composable
fun PuzzleBoardView(
    tiles: List<Tile>,
    puzzleImage: Bitmap?,
    onTileClick: (Tile) -> Unit
) {
    // Gray rounded container box (like iOS Color.secondary background)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)  // Square container
            .background(
                color = Color.Gray, // Use standard Material system gray
                //color = Color(0xFFE0E0E0),  // Gray background matching iOS secondary
                shape = RoundedCornerShape(12.dp)
            )
            .padding(4.dp),  // Padding inside the gray box
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            // Create 3x3 grid
            for (row in 0..2) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0..2) {
                        val position = row * 3 + col
                        val tile = tiles.find { it.currentPosition == position }

                        if (tile != null) {
                            PuzzleTile(
                                tile = tile,
                                puzzleImage = puzzleImage,
                                onClick = { onTileClick(tile) }
                            )
                        } else {
                            // Empty space (transparent for the hole)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Individual puzzle tile
 * Shows a cropped section of the full image based on tile ID
 */
@Composable
fun RowScope.PuzzleTile(
    tile: Tile,
    puzzleImage: Bitmap?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .clickable(onClick = onClick)
    ) {
        if (!tile.isEmpty && puzzleImage != null) {
            // Calculate crop region based on tile ID (original position)
            val row = tile.id / 3
            val col = tile.id % 3

            val imageWidth = puzzleImage.width
            val imageHeight = puzzleImage.height

            val tileWidth = imageWidth / 3
            val tileHeight = imageHeight / 3

            val x = col * tileWidth
            val y = row * tileHeight

            // Safely create the bitmap inside remember; will return null on failure.
            val croppedBitmap = remember(puzzleImage, tile.id) {
                try {
                    Bitmap.createBitmap(
                        puzzleImage,
                        x,
                        y,
                        tileWidth,
                        tileHeight
                    )
                } catch (e: Exception) {
                    android.util.Log.e("PuzzleTile", "Error cropping tile ${tile.id}: ${e.message}")
                    null // Return null if cropping fails
                }
            }

            // Display the image if cropping was successful, otherwise show an error placeholder.
            if (croppedBitmap != null) {
                Image(
                    bitmap = croppedBitmap.asImageBitmap(),
                    contentDescription = "Tile ${tile.id}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Tile number overlay (top-left corner)
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(24.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .align(Alignment.TopStart),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${tile.id + 1}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Gray.copy(alpha = 0.2f))
                )
            }
        }
    }
}
