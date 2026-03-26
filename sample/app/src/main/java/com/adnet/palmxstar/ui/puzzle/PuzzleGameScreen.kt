// ============================================================================
// PuzzleGameScreen.kt - Main sliding puzzle game screen
// ============================================================================
package com.example.palmistryshowcase.ui.puzzle

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.palmistryshowcase.ui.AppBanner
import com.example.palmistryshowcase.viewmodel.PuzzleViewModel
/**
 * Main Puzzle Game Screen
 * Integrates all puzzle components:
 * - Top banner and navigation
 * - Puzzle board
 * - Bottom puzzle selector
 * - Completion overlays and dialogs
 */
@Composable
fun PuzzleGameScreen(
    viewModel: PuzzleViewModel = viewModel(),
    onBack: () -> Unit
) {
    // Collect all state from ViewModel
    val tiles by viewModel.tiles.collectAsState()
    val puzzleImage by viewModel.puzzleImage.collectAsState()
    val selectedIndex by viewModel.selectedPuzzleIndex.collectAsState()
    val showCompletionReward by viewModel.showCompletionReward.collectAsState()
    val completionGlowActive by viewModel.completionGlowActive.collectAsState()
    val puzzlesCompleted by viewModel.puzzlesCompleted.collectAsState()
    val completedIndices by viewModel.completedPuzzleIndices.collectAsState()
    val showSwitchConfirmation by viewModel.showPuzzleSwitchConfirmation.collectAsState()
    val thumbnails by viewModel.puzzleThumbnails.collectAsState()
    val dailyPuzzles by viewModel.dailyPuzzles.collectAsState()
    val isLoadingPuzzles by viewModel.isLoadingPuzzles.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isUsingFallback by viewModel.isUsingFallback.collectAsState()
    val showImagePreview by viewModel.showImagePreview.collectAsState()

    // Get current puzzle metadata
    val currentPuzzle = dailyPuzzles?.images?.getOrNull(selectedIndex)
    val author = currentPuzzle?.author
    val authorLink = currentPuzzle?.authorLink

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF0F0F0))
        ) {
            // Top banner
            AppBanner()

            // Navigation bar
            NavigationBarView(
                onBack = onBack,
                puzzlesCompleted = puzzlesCompleted,
                completionGlowActive = completionGlowActive,
                onHintClick = { viewModel.showHint() }
            )

            // Main content
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Title
                item {
                    Text(
                        text = "スライダーパズルゲーム",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }

                // Loading indicator
                if (isLoadingPuzzles) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "パズルを読み込み中...",
                                    fontSize = 14.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }

                // Error message
                errorMessage?.let { error ->
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = Color.Red.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "⚠️ $error",
                                fontSize = 14.sp,
                                color = Color.Red.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Puzzle board
                if (!isLoadingPuzzles) {
                    item {
                        PuzzleBoardCard(
                            tiles = tiles,
                            puzzleImage = puzzleImage,
                            onTileClick = { tile -> viewModel.onTileTapped(tile) },
                            author = author,
                            authorLink = authorLink,
                            isUsingFallback = isUsingFallback
                        )
                    }
                }
            }

            // Spacer to push selector to bottom
            Spacer(modifier = Modifier.weight(0.1f))

            // Bottom puzzle selector
            if (!isLoadingPuzzles) {
                PuzzleSelectorView(
                    selectedIndex = selectedIndex,
                    thumbnails = thumbnails,
                    completedIndices = completedIndices,
                    onPuzzleClick = { index -> viewModel.requestPuzzleSwitch(index) }
                )
            }
        }

        // Overlays

        // Completion reward overlay
        if (showCompletionReward) {
            CompletionRewardView()
        }

        // Puzzle switch confirmation popup (iOS style)
        if (showSwitchConfirmation) {
            PuzzleSwitchConfirmationPopup(
                onConfirm = { viewModel.confirmPuzzleSwitch() },
                onDismiss = { viewModel.cancelPuzzleSwitch() }
            )
        }

        // Image preview dialog
        if (showImagePreview) {
            ImagePreviewDialog(
                puzzleImage = puzzleImage,
                onDismiss = { viewModel.hideImagePreview() }
            )
        }
    }
}

/**
 * Full-screen image preview overlay (iOS style)
 * Shows the complete puzzle image with X button to close
 */
@Composable
fun ImagePreviewDialog(
    puzzleImage: Bitmap?,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(onClick = onDismiss)  // Tap background to close
    ) {
        // Centered image
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (puzzleImage != null) {
                Image(
                    bitmap = puzzleImage.asImageBitmap(),
                    contentDescription = "完成画像",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                CircularProgressIndicator(color = Color.White)
            }
        }

        // X button (top-right)
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "閉じる",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

/**
 * iOS-style puzzle switch confirmation popup
 * Rounded box with tear drop arrow pointing down, positioned above puzzle selector
 */
@Composable
fun PuzzleSwitchConfirmationPopup(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss),  // Tap background to dismiss
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .padding(bottom = 200.dp)  // Position above puzzle selector
                .padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Main popup box
            Column(
                modifier = Modifier
                    .background(
                        color = Color.White.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title
                Text(
                    text = "パズルを切り替えますか?",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                // Message
                Text(
                    text = "現在のパズルの進行状況がリセットされます",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Confirm button
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "切り替える",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Tear drop arrow pointing down
            Canvas(
                modifier = Modifier
                    .size(20.dp, 10.dp)
            ) {
                val path = Path().apply {
                    moveTo(size.width / 2, size.height)  // Bottom point
                    lineTo(0f, 0f)  // Top left
                    lineTo(size.width, 0f)  // Top right
                    close()
                }
                drawPath(
                    path = path,
                    color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.85f)
                )
            }
        }
    }
}
