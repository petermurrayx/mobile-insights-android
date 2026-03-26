// ============================================================================
// Type.kt - Place in: app/src/main/java/com/teuranai/app/theme/Type.kt
// ============================================================================
package com.example.palmistryshowcase.theme


import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.palmistryshowcase.R

// ============================================================================
// Font Families
// ============================================================================

// Single, lighter-weight family retained to shrink the bundle size.
val KozGoPro = FontFamily(
    Font(R.font.kozgopro_regular, FontWeight.Normal),
    Font(R.font.kozgopro_medium, FontWeight.Medium),
    Font(R.font.kozgopro_bold, FontWeight.Bold)
)

// ============================================================================
// Typography
// ============================================================================

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = KozGoPro,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = KozGoPro,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleMedium = TextStyle(
        fontFamily = KozGoPro,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = KozGoPro,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = KozGoPro,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = KozGoPro,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)
