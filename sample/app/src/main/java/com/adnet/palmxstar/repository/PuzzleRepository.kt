// ============================================================================
// PuzzleRepository.kt - Repository for fetching daily puzzle images
// ============================================================================
package com.example.palmistryshowcase.repository

import com.example.palmistryshowcase.data.PuzzleDailyResponse
import com.example.palmistryshowcase.network.ApiConfig
import com.example.palmistryshowcase.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for puzzle game data
 * Handles fetching daily puzzles from the backend API
 */
class PuzzleRepository {

    /**
     * Fetch today's 5 daily puzzle images from the backend
     *
     * @return Result containing PuzzleDailyResponse on success, or Exception on failure
     */
    suspend fun fetchDailyPuzzles(): Result<PuzzleDailyResponse> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("PuzzleRepository", "🎨 [API] Fetching daily puzzles...")

            val response = RetrofitClient.apiService.getDailyPuzzles(
                apiKey = ApiConfig.API_KEY
            )

            android.util.Log.d("PuzzleRepository", "✅ [API] Successfully fetched ${response.images.size} puzzles for ${response.date}")
            Result.success(response)

        } catch (e: Exception) {
            android.util.Log.e("PuzzleRepository", "❌ [API] Failed to fetch puzzles: ${e.message}", e)
            Result.failure(e)
        }
    }
}
