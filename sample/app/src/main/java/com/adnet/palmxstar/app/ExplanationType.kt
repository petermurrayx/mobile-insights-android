package com.example.palmistryshowcase

import androidx.compose.ui.graphics.Color
import com.example.palmistryshowcase.theme.Gradients
enum class ExplanationType(
    val label: String,
    val gradient: List<Color>
) {
    Right("右手", Gradients.G1),
    Left("左手", Gradients.G2)
}