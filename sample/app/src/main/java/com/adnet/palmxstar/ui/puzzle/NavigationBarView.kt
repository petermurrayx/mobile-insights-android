// ============================================================================
// NavigationBarView.kt - Top navigation bar for puzzle game
// ============================================================================
package com.example.palmistryshowcase.ui.puzzle

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.ArrowBackIos

/**
 * Top navigation bar for the puzzle game
 * Shows: Back button, Completed counter (with glow), Hint button
 */
@Composable
fun NavigationBarView(
    onBack: () -> Unit,
    puzzlesCompleted: Int,
    completionGlowActive: Boolean,
    onHintClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // iOS blue color
        val iosBlue = Color(0xFF007AFF)

        // Back button
        TextButton(onClick = onBack) {
            Icon(
                imageVector = Icons.Filled.ArrowBackIos,
                contentDescription = "戻る",
                tint = iosBlue
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "戻る",
                fontSize = 18.sp,
                color = iosBlue
            )
        }

        // Stats and hint
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Completed counter
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "完成したパズル:",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✨",
                        fontSize = 18.sp
                    )
                    Text(
                        text = puzzlesCompleted.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = iosBlue,
                        modifier = Modifier.glowEffect(completionGlowActive)
                    )
                }
            }

            // Hint button
            IconButton(
                onClick = onHintClick,
                modifier = Modifier
                    .background(
                        color = iosBlue.copy(alpha = 0.1f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = "ヒント",
                    tint = iosBlue
                )
            }
        }
    }
}

/**
 * Glow effect modifier for the completed counter
 * Animates with scale and shadow when active
 */
fun Modifier.glowEffect(isActive: Boolean): Modifier = composed {
    var scale by remember { mutableStateOf(1f) }

    LaunchedEffect(isActive) {
        if (isActive) {
            // Pulse 3 times
            repeat(3) {
                animate(
                    initialValue = 1f,
                    targetValue = 1.15f,
                    animationSpec = tween(600)
                ) { value, _ ->
                    scale = value
                }
                animate(
                    initialValue = 1.15f,
                    targetValue = 1f,
                    animationSpec = tween(600)
                ) { value, _ ->
                    scale = value
                }
            }
        }
    }

    this.then(
        Modifier
            .scale(scale)
            .shadow(
                elevation = if (isActive) 10.dp else 0.dp,
                shape = CircleShape,
                ambientColor = Color.Yellow,
                spotColor = Color.Yellow
            )
    )
}
