// ============================================================================
// PuzzleModels.kt - Data models for puzzle API
// ============================================================================
package com.example.palmistryshowcase.data

/**
 * Response from /puzzle/daily endpoint
 * Contains the date and list of 5 daily puzzle images
 */
data class PuzzleDailyResponse(
    val date: String,  // Format: "2025-12-22"
    val images: List<PuzzleImage>
)

/**
 * Individual puzzle image data
 * Each puzzle has an image URL and photo credit information
 */
data class PuzzleImage(
    val url: String,  // Full Unsplash image URL
    val author: String,  // Photographer name
    val authorLink: String  // Link to photographer's Unsplash profile
)
