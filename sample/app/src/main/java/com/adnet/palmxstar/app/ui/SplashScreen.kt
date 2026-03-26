package com.example.palmistryshowcase.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.palmistryshowcase.R
import kotlinx.coroutines.delay

/**
 * SplashScreen - Composable that displays the splash screen with animations
 * Matches iOS implementation:
 * - Shows splash.png image
 * - Dark blue/purple background (matching iOS: RGB(5, 0, 33))
 * - 2.5 second hold duration
 * - Scale animation (0.92 to 1.0)
 * - Fade in/out transitions
 */
@Composable
fun SplashScreen(
    onTimeout: () -> Unit
) {
    val backgroundColor = Color(red = 5f/255f, green = 0f/255f, blue = 33f/255f)

    var showSplash by remember { mutableStateOf(true) }
    var animate by remember { mutableStateOf(false) }

    // Scale animation from 0.92 to 1.0
    val scale by animateFloatAsState(
        targetValue = if (animate) 1.0f else 0.92f,
        animationSpec = spring(
            dampingRatio = 0.8f,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    // Fade in animation
    val alpha by animateFloatAsState(
        targetValue = if (animate) 1f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "alpha"
    )

    // Fade out animation for the entire splash
    val splashAlpha by animateFloatAsState(
        targetValue = if (showSplash) 1f else 0f,
        animationSpec = tween(durationMillis = 3350), // Matches iOS 3.35 second fade out
        label = "splashAlpha"
    )

    LaunchedEffect(Unit) {
        // Start animation immediately
        animate = true

        // Hold for 2.5 seconds (matching iOS)
        delay(2500)

        // Start fade out
        showSplash = false

        // Wait for fade out to complete, then call onTimeout
        delay(3350)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .alpha(splashAlpha),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash),
            contentDescription = "Splash Screen",
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale)
                .alpha(alpha),
            contentScale = ContentScale.Fit
        )
    }
}
