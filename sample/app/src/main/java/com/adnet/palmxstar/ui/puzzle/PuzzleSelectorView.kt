// ============================================================================
// PuzzleSelectorView.kt - Bottom thumbnail selector for puzzle game
// ============================================================================
package com.example.palmistryshowcase.ui.puzzle

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.core.view.ViewCompat

/**
 * Bottom puzzle selector showing 5 thumbnails for today's daily puzzles
 * Displays selected state, completion checkmarks, and numbered badges
 */

//
//@Composable
//fun PuzzleSelectorView(
//    selectedIndex: Int,
//    thumbnails: List<Bitmap>,
//    completedIndices: Set<Int>,
//    onPuzzleClick: (Int) -> Unit
//) {
//    // Get navigation bar height
//    val view = LocalView.current
//    val density = LocalDensity.current
//    val navigationBarHeight = with(density) {
//        ViewCompat.getRootWindowInsets(view)
//            ?.getInsets(WindowInsetsCompat.Type.navigationBars())
//            ?.bottom?.toDp() ?: 0.dp
//    }
//
//    Column(
//        modifier = Modifier
//            .fillMaxWidth()
//            // 1. Apply the shadow with a vertical offset to make it appear only on top
//            .shadow(
//                elevation = 8.dp,
//                // By setting spotColor to transparent, we rely on ambient shadow for a softer look
//                spotColor = Color.Transparent,
//                // The ambient shadow is what will be visible.
//                ambientColor = Color.Black.copy(alpha = 0.15f)
//            )
//            // 2. Apply the full-width background
//            .background(Color.White)
//            // 3. Apply padding *inside* the background for the content
//            .padding(vertical = 16.dp)
//            // 4. Add system navigation bar padding at the very bottom
//            .padding(bottom = navigationBarHeight),
//        horizontalAlignment = Alignment.CenterHorizontally,
//        verticalArrangement = Arrangement.spacedBy(16.dp)
//    ) {
//        Text(
//            text = "今日のパズル",
//            fontSize = 14.sp,
//            fontWeight = FontWeight.SemiBold,
//            color = Color.Gray
//        )
//
//        Row(
//            // Use Arrangement.Center to let the system handle spacing
//            modifier = Modifier.fillMaxWidth(),
//            horizontalArrangement = Arrangement.Center,
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            // Re-introduce Arrangement.spacedBy here for the items within the centered row
//            Row(
//                horizontalArrangement = Arrangement.spacedBy(12.dp)
//            ) {
//                for (index in 0..4) {
//                    PuzzleThumbnailButton(
//                        index = index,
//                        isSelected = index == selectedIndex,
//                        isCompleted = completedIndices.contains(index),
//                        thumbnail = thumbnails.getOrNull(index),
//                        onClick = { onPuzzleClick(index) }
//                    )
//                }
//            }
//        }
//    }
//}
//@Composable
//fun PuzzleSelectorView(
//    selectedIndex: Int,
//    thumbnails: List<Bitmap>,
//    completedIndices: Set<Int>,
//    onPuzzleClick: (Int) -> Unit
//) {
//    // Get navigation bar height
//    val view = LocalView.current
//    val density = LocalDensity.current
//    val navigationBarHeight = with(density) {
//        ViewCompat.getRootWindowInsets(view)
//            ?.getInsets(WindowInsetsCompat.Type.navigationBars())
//            ?.bottom?.toDp() ?: 0.dp
//    }
//
//    Column(
//        modifier = Modifier
//            .fillMaxWidth()
//            // 1. Apply the shadow with a vertical offset to make it appear only on top
//            .shadow(
//                elevation = 8.dp,
//                // By setting spotColor to transparent, we rely on ambient shadow for a softer look
//                spotColor = Color.Transparent,
//                // The ambient shadow is what will be visible.
//                ambientColor = Color.Black.copy(alpha = 0.15f)
//            )
//            // 2. Apply the full-width background
//            .background(Color.White)
//            // 3. Apply padding *inside* the background for the content
//            .padding(vertical = 16.dp)
//            // 4. Add system navigation bar padding at the very bottom
//            .padding(bottom = navigationBarHeight),
//        horizontalAlignment = Alignment.CenterHorizontally,
//        verticalArrangement = Arrangement.spacedBy(16.dp)
//    ) {
//        Text(
//            text = "今日のパズル",
//            fontSize = 14.sp,
//            fontWeight = FontWeight.SemiBold,
//            color = Color.Gray
//        )
//
//        Row(
//            // Use Arrangement.Center to let the system handle spacing
//            modifier = Modifier.fillMaxWidth(),
//            horizontalArrangement = Arrangement.Center,
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            // Re-introduce Arrangement.spacedBy here for the items within the centered row
//            Row(
//                horizontalArrangement = Arrangement.spacedBy(12.dp)
//            ) {
//                for (index in 0..4) {
//                    PuzzleThumbnailButton(
//                        index = index,
//                        isSelected = index == selectedIndex,
//                        isCompleted = completedIndices.contains(index),
//                        thumbnail = thumbnails.getOrNull(index),
//                        onClick = { onPuzzleClick(index) }
//                    )
//                }
//            }
//        }
//    }
//}

//@Composable
//fun PuzzleSelectorView(
//    selectedIndex: Int,    thumbnails: List<Bitmap>,
//    completedIndices: Set<Int>,
//    onPuzzleClick: (Int) -> Unit
//) {
//    // Get navigation bar height
//    val view = LocalView.current
//    val density = LocalDensity.current
//    val navigationBarHeight = with(density) {
//        ViewCompat.getRootWindowInsets(view)
//            ?.getInsets(WindowInsetsCompat.Type.navigationBars())
//            ?.bottom?.toDp() ?: 0.dp
//    }
//
//    // Use a Box to layer the shadow above the content
//    Box(
//        modifier = Modifier
//            .fillMaxWidth()
//            .padding(bottom = navigationBarHeight) // Apply nav bar padding to the entire container
//    ) {
//        // Main content Column with white background
//        Column(
//            modifier = Modifier
//                .fillMaxWidth()
//                .background(Color.White)
//                .padding(vertical = 16.dp), // Padding for content *inside* the white background
//            horizontalAlignment = Alignment.CenterHorizontally,
//            verticalArrangement = Arrangement.spacedBy(16.dp)
//        ) {
//            Text(
//                text = "今日のパズル",
//                fontSize = 14.sp,
//                fontWeight = FontWeight.SemiBold,
//                color = Color.Gray
//            )
//
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.Center,
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                Row(
//                    horizontalArrangement = Arrangement.spacedBy(12.dp)
//                ) {
//                    for (index in 0..4) {
//                        PuzzleThumbnailButton(
//                            index = index,
//                            isSelected = index == selectedIndex,
//                            isCompleted = completedIndices.contains(index),
//                            thumbnail = thumbnails.getOrNull(index),
//                            onClick = { onPuzzleClick(index) }
//                        )
//                    }
//                }
//            }
//        }

        // Top shadow overlay - drawn last so it appears on top
//        Box(
//            modifier = Modifier
//                .fillMaxWidth()
//                .height(8.dp)
//                .align(Alignment.TopCenter)
//                .background(
//                    brush = Brush.verticalGradient(
//                        colors = listOf(
//                            Color.Transparent,
//                            Color.Black.copy(alpha = 0.30f)
//                        )
//                    )
//                )
//        )

@Composable
fun PuzzleSelectorView(
    selectedIndex: Int,
    thumbnails: List<Bitmap>,
    completedIndices: Set<Int>,
    onPuzzleClick: (Int) -> Unit
) {
    // Get navigation bar height
    val view = LocalView.current
    val density = LocalDensity.current
    val navigationBarHeight = with(density) {
        ViewCompat.getRootWindowInsets(view)
            ?.getInsets(WindowInsetsCompat.Type.navigationBars())
            ?.bottom?.toDp() ?: 0.dp
    }

    // Use a Column so shadow naturally sits above the white box
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = navigationBarHeight)
    ) {
        // Shadow box - sits right above the white content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.12f)
                        )
                    )
                )
        )

        // Main white selector content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "今日のパズル",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (index in 0..4) {
                        PuzzleThumbnailButton(
                            index = index,
                            isSelected = index == selectedIndex,
                            isCompleted = completedIndices.contains(index),
                            thumbnail = thumbnails.getOrNull(index),
                            onClick = { onPuzzleClick(index) }
                        )
                    }
                }
            }
        }
    }
}






/**
 * Individual thumbnail button for a puzzle
 * Shows selection border, completion checkmark, and number badge
 */
@Composable
fun PuzzleThumbnailButton(
    index: Int,
    isSelected: Boolean,
    isCompleted: Boolean,
    thumbnail: Bitmap?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        // Thumbnail image or placeholder
        Box(
            modifier = Modifier
                .size(56.dp)
                .scale(if (isSelected) 1.1f else 1.0f)
                .border(
                    width = if (isSelected) 4.dp else 2.dp,
                    color = if (isSelected) Color(0xFF9C27B0) else Color.Gray.copy(alpha = 0.3f),  // Purple
                    shape = RoundedCornerShape(12.dp)
                )
                .shadow(
                    elevation = if (isSelected) 8.dp else 0.dp,
                    shape = RoundedCornerShape(12.dp),
                    ambientColor = Color(0xFF9C27B0).copy(alpha = 0.3f)  // Purple
                )
                .alpha(if (isSelected) 1f else 0.7f)
                .clip(RoundedCornerShape(12.dp)) // Add this line to round the corners of the content
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = "Puzzle ${index + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // Placeholder gradient while loading
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF6B4EFF).copy(alpha = 0.3f),  // Purple
                                    Color(0xFFFF00FF).copy(alpha = 0.3f)   // Magenta
                                )
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                )
            }
        }

        // Checkmark for completed puzzles
        if (isCompleted) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "完了",
                tint = Color(0xFF4CAF50),  // Green
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .background(Color.White, CircleShape)
            )
        }

        // Number badge at bottom

//        Text(
//            text = "${index + 1}",
//            fontSize = 11.sp,
//            fontWeight = FontWeight.Bold,
//            color = Color.White,
//            modifier = Modifier
//                .align(Alignment.BottomCenter)
//                .offset(y = 10.dp)
//                .background(
//                    color = if (isSelected) Color(0xFF9C27B0) else Color.Gray,  // Purple
//                    shape = RoundedCornerShape(10.dp)  // Pill shape
//                )
//                .padding(horizontal = 10.dp, vertical = 2.dp)  // Flatter: less vertical padding
//        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 10.dp)
                .height(18.dp)  // Fixed height for flat pill
                .background(
                    color = if (isSelected) Color(0xFF9C27B0) else Color.Gray,
                    shape = RoundedCornerShape(9.dp)  // Half of height for pill shape
                )
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${index + 1}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset(y = (-3).dp)  // Adjust for font baseline
            )
        }
    }
}
