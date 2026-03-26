// ============================================================================
// PuzzleViewModel.kt - ViewModel for sliding puzzle game
// ============================================================================
package com.example.palmistryshowcase.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.palmistryshowcase.data.PuzzleImage
import com.example.palmistryshowcase.data.UserDataRepository
import com.example.palmistryshowcase.repository.PuzzleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import kotlin.random.Random

/**
 * Tile represents a single piece of the sliding puzzle
 */
data class Tile(
    val id: Int,  // Original position (0-8)
    val currentPosition: Int,  // Current position in grid (0-8)
    val isEmpty: Boolean = false  // True for the empty/hole tile
)

/**
 * ViewModel for the sliding puzzle game
 * Manages:
 * - Daily puzzle fetching from backend
 * - Puzzle state and tile movements
 * - Thumbnail loading for puzzle selector
 * - Puzzle switching with confirmation
 * - Completion flow (reward → glow → increment → advance)
 */
class PuzzleViewModel(application: Application) : AndroidViewModel(application) {
    private val puzzleRepository = PuzzleRepository()
    private val userDataRepository = UserDataRepository(application)

    // ========================================================================
    // TILE/GAME STATE (Existing sliding puzzle logic)
    // ========================================================================

    private val _tiles = MutableStateFlow<List<Tile>>(emptyList())
    val tiles: StateFlow<List<Tile>> = _tiles.asStateFlow()

    private val _isSolved = MutableStateFlow(false)
    val isSolved: StateFlow<Boolean> = _isSolved.asStateFlow()

    private val _puzzleImage = MutableStateFlow<Bitmap?>(null)
    val puzzleImage: StateFlow<Bitmap?> = _puzzleImage.asStateFlow()

    // ========================================================================
    // BACKEND INTEGRATION (NEW)
    // ========================================================================

    private val _dailyPuzzles = MutableStateFlow<com.example.palmistryshowcase.data.PuzzleDailyResponse?>(null)
    val dailyPuzzles: StateFlow<com.example.palmistryshowcase.data.PuzzleDailyResponse?> = _dailyPuzzles.asStateFlow()

    private val _isLoadingPuzzles = MutableStateFlow(false)
    val isLoadingPuzzles: StateFlow<Boolean> = _isLoadingPuzzles.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isUsingFallback = MutableStateFlow(false)
    val isUsingFallback: StateFlow<Boolean> = _isUsingFallback.asStateFlow()

    // ========================================================================
    // PUZZLE SELECTION (NEW)
    // ========================================================================

    private val _selectedPuzzleIndex = MutableStateFlow(0)
    val selectedPuzzleIndex: StateFlow<Int> = _selectedPuzzleIndex.asStateFlow()

    private val _puzzleThumbnails = MutableStateFlow<List<Bitmap>>(emptyList())
    val puzzleThumbnails: StateFlow<List<Bitmap>> = _puzzleThumbnails.asStateFlow()

    private val _showPuzzleSwitchConfirmation = MutableStateFlow(false)
    val showPuzzleSwitchConfirmation: StateFlow<Boolean> = _showPuzzleSwitchConfirmation.asStateFlow()

    private val _pendingPuzzleIndex = MutableStateFlow<Int?>(null)
    val pendingPuzzleIndex: StateFlow<Int?> = _pendingPuzzleIndex.asStateFlow()

    // ========================================================================
    // COMPLETION FLOW (NEW)
    // ========================================================================

    private val _showCompletionReward = MutableStateFlow(false)
    val showCompletionReward: StateFlow<Boolean> = _showCompletionReward.asStateFlow()

    private val _completionGlowActive = MutableStateFlow(false)
    val completionGlowActive: StateFlow<Boolean> = _completionGlowActive.asStateFlow()

    private val _showImagePreview = MutableStateFlow(false)
    val showImagePreview: StateFlow<Boolean> = _showImagePreview.asStateFlow()

    // ========================================================================
    // STATS (NEW)
    // ========================================================================

    val puzzlesCompleted: StateFlow<Int> = userDataRepository.userDataFlow
        .map { it.puzzlesCompleted }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val completedPuzzleIndices: StateFlow<Set<Int>> = userDataRepository.userDataFlow
        .map { it.completedPuzzleIndices }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptySet())

    // ========================================================================
    // INITIALIZATION
    // ========================================================================

    init {
        android.util.Log.d("PuzzleViewModel", "🎨 [Init] PuzzleViewModel initialized")
        loadInitialPuzzle()
    }

    private fun loadInitialPuzzle() {
        viewModelScope.launch {
            fetchDailyPuzzles()
        }
    }

    // ========================================================================
    // BACKEND PUZZLE FETCHING
    // ========================================================================

    /**
     * Fetch today's 5 daily puzzles from the backend
     */
    private suspend fun fetchDailyPuzzles() {
        android.util.Log.d("PuzzleViewModel", "🎨 [Fetch] Fetching daily puzzles...")
        _isLoadingPuzzles.value = true
        _errorMessage.value = null
        _isUsingFallback.value = false

        val result = puzzleRepository.fetchDailyPuzzles()

        result.fold(
            onSuccess = { puzzleResponse ->
                android.util.Log.d("PuzzleViewModel", "✅ [Fetch] Successfully fetched ${puzzleResponse.images.size} puzzles")
                _dailyPuzzles.value = puzzleResponse
                loadThumbnails(puzzleResponse.images)

                // Load first uncompleted puzzle
                val completedIndices = userDataRepository.getCompletedPuzzleIndices()
                val firstUncompleted = (0..4).firstOrNull { it !in completedIndices } ?: 0

                android.util.Log.d("PuzzleViewModel", "🎨 [Fetch] Loading puzzle at index $firstUncompleted")
                _selectedPuzzleIndex.value = firstUncompleted

                if (puzzleResponse.images.isNotEmpty()) {
                    loadPuzzle(puzzleResponse.images[firstUncompleted].url)
                }
            },
            onFailure = { error ->
                android.util.Log.e("PuzzleViewModel", "❌ [Fetch] Failed: ${error.message}", error)
                _errorMessage.value = error.message ?: "パズルの読み込みに失敗しました"
                _isUsingFallback.value = true
                loadFallbackPuzzle()
            }
        )

        _isLoadingPuzzles.value = false
    }

    /**
     * Load thumbnails for all 5 daily puzzles
     */
    private suspend fun loadThumbnails(images: List<PuzzleImage>) {
        android.util.Log.d("PuzzleViewModel", "🎨 [Thumbnails] Loading ${images.size} thumbnails...")

        val thumbnails = withContext(Dispatchers.IO) {
            images.mapIndexedNotNull { index, image ->
                try {
                    val url = URL(image.url)
                    val bitmap = BitmapFactory.decodeStream(url.openStream())
                    val thumbnail = Bitmap.createScaledBitmap(bitmap, 200, 200, true)
                    android.util.Log.d("PuzzleViewModel", "✅ [Thumbnails] Loaded thumbnail $index")
                    thumbnail
                } catch (e: Exception) {
                    android.util.Log.e("PuzzleViewModel", "❌ [Thumbnails] Failed to load thumbnail $index: ${e.message}")
                    null
                }
            }
        }

        _puzzleThumbnails.value = thumbnails
        android.util.Log.d("PuzzleViewModel", "🎨 [Thumbnails] Loaded ${thumbnails.size}/${images.size} thumbnails")
    }

    /**
     * Load a puzzle image from URL and set up the game
     */
    private suspend fun loadPuzzle(imageUrl: String) {
        android.util.Log.d("PuzzleViewModel", "🎨 [Load] Loading puzzle from: $imageUrl")

        withContext(Dispatchers.IO) {
            try {
                val url = URL(imageUrl)
                val bitmap = BitmapFactory.decodeStream(url.openStream())

                withContext(Dispatchers.Main) {
                    _puzzleImage.value = bitmap
                    setupTiles()
                    android.util.Log.d("PuzzleViewModel", "✅ [Load] Puzzle loaded and tiles set up")
                }
            } catch (e: Exception) {
                android.util.Log.e("PuzzleViewModel", "❌ [Load] Failed to load puzzle: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    _errorMessage.value = "パズル画像の読み込みに失敗しました"
                }
            }
        }
    }

    /**
     * Load fallback puzzle when backend fails
     */
    private fun loadFallbackPuzzle() {
        android.util.Log.d("PuzzleViewModel", "🎨 [Fallback] Loading fallback puzzle")
        // TODO: Implement fallback with a bundled resource image
        setupTiles()
    }

    // ========================================================================
    // PUZZLE SWITCHING
    // ========================================================================

    /**
     * Request to switch to a different puzzle (shows confirmation dialog if in progress)
     */
    fun requestPuzzleSwitch(index: Int) {
        if (index == _selectedPuzzleIndex.value) {
            android.util.Log.d("PuzzleViewModel", "🎨 [Switch] Already on puzzle $index, ignoring")
            return
        }

        android.util.Log.d("PuzzleViewModel", "🎨 [Switch] Requesting switch to puzzle $index")
        _pendingPuzzleIndex.value = index
        _showPuzzleSwitchConfirmation.value = true
    }

    /**
     * Confirm puzzle switch (user confirmed the dialog)
     */
    fun confirmPuzzleSwitch() {
        _pendingPuzzleIndex.value?.let { index ->
            android.util.Log.d("PuzzleViewModel", "✅ [Switch] Confirmed - switching to puzzle $index")
            switchToPuzzle(index)
        }
        _showPuzzleSwitchConfirmation.value = false
        _pendingPuzzleIndex.value = null
    }

    /**
     * Cancel puzzle switch (user dismissed the dialog)
     */
    fun cancelPuzzleSwitch() {
        android.util.Log.d("PuzzleViewModel", "🚫 [Switch] Cancelled")
        _showPuzzleSwitchConfirmation.value = false
        _pendingPuzzleIndex.value = null
    }

    /**
     * Actually switch to the specified puzzle
     */
    private fun switchToPuzzle(index: Int) {
        viewModelScope.launch {
            _dailyPuzzles.value?.images?.getOrNull(index)?.let { image ->
                android.util.Log.d("PuzzleViewModel", "🔄 [Switch] Switching to puzzle $index")
                _selectedPuzzleIndex.value = index
                _isSolved.value = false
                _completionGlowActive.value = false
                _showCompletionReward.value = false
                setupTiles()
                loadPuzzle(image.url)
            }
        }
    }

    // ========================================================================
    // TILE SETUP AND GAME LOGIC
    // ========================================================================

    /**
     * Initialize the puzzle tiles in a shuffled, solvable configuration
     */
    private fun setupTiles() {
        android.util.Log.d("PuzzleViewModel", "🎨 [Setup] Setting up tiles...")

        // Create tiles in solved state first
        val solvedTiles = List(9) { index ->
            Tile(
                id = index,
                currentPosition = index,
                isEmpty = index == 8  // Last tile is the empty space
            )
        }

        // Shuffle tiles to create a solvable puzzle
        val shuffledTiles = shuffleTiles(solvedTiles)
        _tiles.value = shuffledTiles

        android.util.Log.d("PuzzleViewModel", "✅ [Setup] Tiles shuffled and ready")
    }

    /**
     * Shuffle tiles using random valid moves to ensure solvability
     */
    private fun shuffleTiles(tiles: List<Tile>): List<Tile> {
        var currentTiles = tiles
        val random = Random.Default

        // Perform 100 random valid moves to shuffle
        repeat(100) {
            val emptyTile = currentTiles.find { it.isEmpty } ?: return@repeat
            val emptyPos = emptyTile.currentPosition

            // Find valid neighbors (up, down, left, right)
            val neighbors = mutableListOf<Int>()
            val row = emptyPos / 3
            val col = emptyPos % 3

            if (row > 0) neighbors.add(emptyPos - 3)  // Up
            if (row < 2) neighbors.add(emptyPos + 3)  // Down
            if (col > 0) neighbors.add(emptyPos - 1)  // Left
            if (col < 2) neighbors.add(emptyPos + 1)  // Right

            if (neighbors.isNotEmpty()) {
                val randomNeighbor = neighbors[random.nextInt(neighbors.size)]
                currentTiles = swapTiles(currentTiles, emptyPos, randomNeighbor)
            }
        }

        return currentTiles
    }

    /**
     * Handle a tile tap/click
     */
    fun onTileTapped(tile: Tile) {
        if (_isSolved.value) {
            android.util.Log.d("PuzzleViewModel", "🎨 [Tap] Puzzle already solved, ignoring tap")
            return
        }

        val emptyTile = _tiles.value.find { it.isEmpty } ?: return

        // Check if tapped tile is adjacent to empty space
        if (isAdjacent(tile.currentPosition, emptyTile.currentPosition)) {
            android.util.Log.d("PuzzleViewModel", "🎨 [Tap] Swapping tile ${tile.id} with empty space")
            _tiles.value = swapTiles(_tiles.value, tile.currentPosition, emptyTile.currentPosition)
            checkIfSolved()
        } else {
            android.util.Log.d("PuzzleViewModel", "🎨 [Tap] Tile ${tile.id} not adjacent to empty space")
        }
    }

    /**
     * Check if two positions are adjacent in the 3x3 grid
     */
    private fun isAdjacent(pos1: Int, pos2: Int): Boolean {
        val row1 = pos1 / 3
        val col1 = pos1 % 3
        val row2 = pos2 / 3
        val col2 = pos2 % 3

        return (row1 == row2 && kotlin.math.abs(col1 - col2) == 1) ||
               (col1 == col2 && kotlin.math.abs(row1 - row2) == 1)
    }

    /**
     * Swap two tiles at the given positions
     */
    private fun swapTiles(tiles: List<Tile>, pos1: Int, pos2: Int): List<Tile> {
        return tiles.map { tile ->
            when (tile.currentPosition) {
                pos1 -> tile.copy(currentPosition = pos2)
                pos2 -> tile.copy(currentPosition = pos1)
                else -> tile
            }
        }
    }

    /**
     * Check if the puzzle is solved
     */
    private fun checkIfSolved() {
        val solved = _tiles.value.all { it.id == it.currentPosition }

        if (solved && !_isSolved.value) {
            android.util.Log.d("PuzzleViewModel", "🎉 [Solved] Puzzle solved!")
            _isSolved.value = true
            startCompletionFlow()
        }
    }

    // ========================================================================
    // COMPLETION FLOW
    // ========================================================================

    /**
     * Start the completion flow:
     * 1. Show reward popup (1.5s)
     * 2. Show glow effect (1.8s)
     * 3. Increment counters
     * 4. Auto-advance to next puzzle
     */
    private fun startCompletionFlow() {
        viewModelScope.launch {
            android.util.Log.d("PuzzleViewModel", "🎊 [Completion] Starting completion flow...")

            // Step 1: Show reward popup
            android.util.Log.d("PuzzleViewModel", "   Step 1: Show reward")
            _showCompletionReward.value = true
            delay(1500)

            // Step 2: Hide reward, show glow
            android.util.Log.d("PuzzleViewModel", "   Step 2: Show glow")
            _showCompletionReward.value = false
            _completionGlowActive.value = true
            delay(1800)

            // Step 3: Increment counters
            android.util.Log.d("PuzzleViewModel", "   Step 3: Increment counters")
            userDataRepository.incrementPuzzlesCompleted()
            userDataRepository.markPuzzleCompleted(_selectedPuzzleIndex.value)
            _completionGlowActive.value = false
            delay(500)

            // Step 4: Auto-advance to next puzzle
            val nextIndex = _selectedPuzzleIndex.value + 1
            android.util.Log.d("PuzzleViewModel", "   Step 4: Check for next puzzle (index $nextIndex)")

            if (nextIndex < 5) {
                val isCompleted = userDataRepository.isPuzzleCompleted(nextIndex)
                if (!isCompleted) {
                    android.util.Log.d("PuzzleViewModel", "✅ [Completion] Auto-advancing to puzzle $nextIndex")
                    switchToPuzzle(nextIndex)
                } else {
                    android.util.Log.d("PuzzleViewModel", "🎨 [Completion] Puzzle $nextIndex already completed, staying here")
                    _isSolved.value = false
                }
            } else {
                android.util.Log.d("PuzzleViewModel", "🎉 [Completion] All puzzles completed!")
                _isSolved.value = false
            }
        }
    }

    // ========================================================================
    // IMAGE PREVIEW SYSTEM
    // ========================================================================

    /**
     * Show the complete puzzle image as a reference
     */
    fun showHint() {
        android.util.Log.d("PuzzleViewModel", "💡 [Hint] Showing complete image preview...")
        _showImagePreview.value = true
    }

    /**
     * Hide the image preview dialog
     */
    fun hideImagePreview() {
        android.util.Log.d("PuzzleViewModel", "💡 [Hint] Hiding image preview")
        _showImagePreview.value = false
    }
}
