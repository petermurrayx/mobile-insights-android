// ============================================================================
// Theme.kt - Place in: app/src/main/java/com/teuranai/app/ui/theme/Theme.kt
// ============================================================================
package com.example.palmistryshowcase.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Typography
import com.example.palmistryshowcase.theme.Typography as CustomTypography


private val DarkColorScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF6750A4),
    secondary = androidx.compose.ui.graphics.Color(0xFF625B71),
    tertiary = androidx.compose.ui.graphics.Color(0xFF7D5260)
)

private val LightColorScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF6750A4),
    secondary = androidx.compose.ui.graphics.Color(0xFF625B71),
    tertiary = androidx.compose.ui.graphics.Color(0xFF7D5260)
)

@Composable
fun InsightsAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.White.toArgb()
            window.navigationBarColor = Color.White.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = true
            insetsController.isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CustomTypography, // Use the renamed import
        content = content
    )
}

// File: Theme.kt or Tokens.kt
object AppColors {
    val AppBGTop = Color(0xFFF4F3FF)
    val AppBGBot = Color(0xFFF1F5FF)
    val TitleColor = Color(0xFF1F1147)
    val BodyOnLight = Color(0xFF374151)
    val White95 = Color.White.copy(alpha = 0.95f)
}

object Gradients {
    // 🌸 Pink-magenta → Purple (right hand card)
    val G1 = listOf(
        Color(0xFFC85BA2),  // #C85BA2
        Color(0xFF7C3D9E)   // #7C3D9E
    )

    // 💙 Cyan-turquoise → Blue (left hand card)
    val G2 = listOf(
        Color(0xFF3ABEE3),  // #3ABEE3
        Color(0xFF4169C8)   // #4169C8
    )

    // 🧡 Orange gradient (recommendation banner)
    val G3 = listOf(
        Color(0xFFF18F2A),  // #F18F2A
        Color(0xFFF5A623)   // #F5A623
    )

    // 💜 Indigo → Purple (same across both platforms)
    val G4 = listOf(
        Color(0xFF6366F1),  // #6366F1
        Color(0xFF8B5CF6)   // #8B5CF6
    )

    // 🟧 Amber (golden orange) → Orange (vibrant)
    val G5 = listOf(
        Color(0xFFF59E0B),  // #F59E0B
        Color(0xFFF97316)   // #F97316
    )
}

