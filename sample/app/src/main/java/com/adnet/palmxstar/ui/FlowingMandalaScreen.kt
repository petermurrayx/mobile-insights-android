package com.example.palmistryshowcase.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.palmistryshowcase.theme.KozGoPro
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun FlowingMandalaScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "mandala_time")
    val timeProgress = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mandala_time"
    )

    val timeSeconds = timeProgress.value * 60f
    val (breathScale, petalExtension) = breathValues(timeSeconds)
    val rotationRadians = timeSeconds * 0.12f
    val rotationDegrees = rotationRadians * (180f / Math.PI.toFloat())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseSize = min(size.width, size.height)
            val scaleFactor = (baseSize / 800f) * breathScale

            translate(left = size.width / 2f, top = size.height / 2f) {
                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
                    rotate(degrees = rotationDegrees, pivot = Offset.Zero) {
                        val petals = 12
                        for (i in 0 until petals) {
                            val petalAngle = 360f * i / petals
                            val petalDistance = petalExtension * 50f
                            val petalLength = 70f + petalExtension * 50f
                            val petalWidth = 30f + petalExtension * 10f
                            val hueBase = rotationRadians * 50f + i * 30f

                            rotate(degrees = petalAngle, pivot = Offset.Zero) {
                                translate(left = 0f, top = petalDistance) {
                                    val gradient = Brush.radialGradient(
                                        colors = listOf(
                                            hslaColor(
                                                hue = hueBase,
                                                saturation = 0.7f,
                                                lightness = 0.6f,
                                                alpha = 0.4f + petalExtension * 0.2f
                                            ),
                                            hslaColor(
                                                hue = hueBase + 60f,
                                                saturation = 0.7f,
                                                lightness = 0.6f,
                                                alpha = 0.1f
                                            )
                                        ),
                                        center = Offset.Zero,
                                        radius = petalLength
                                    )

                                    val petalPath = Path().apply {
                                        addOval(
                                            Rect(
                                                left = -petalWidth,
                                                top = -petalLength,
                                                right = petalWidth,
                                                bottom = petalLength
                                            )
                                        )
                                    }
                                    drawPath(path = petalPath, brush = gradient)

                                    val dotCount = 5
                                    for (d in 0 until dotCount) {
                                        val dotY = 20f + d * (petalLength / dotCount)
                                        val pulse = sin(timeSeconds * 2f + i * 0.5f + d * 0.3f) * 0.5f + 0.5f
                                        val dotSize = (2f + pulse * 3f) * (0.5f + petalExtension * 0.5f)

                                        drawCircle(
                                            color = hslaColor(
                                                hue = hueBase + 180f,
                                                saturation = 0.8f,
                                                lightness = 0.7f,
                                                alpha = (0.3f + pulse * 0.3f) * petalExtension
                                            ),
                                            radius = dotSize,
                                            center = Offset(0f, dotY)
                                        )
                                    }

                                    val waveOffset = sin(timeSeconds * 3f + i) * 6f
                                    val linePath = Path().apply {
                                        moveTo(waveOffset, 10f)
                                        quadraticBezierTo(
                                            waveOffset * 0.5f,
                                            petalLength * 0.5f,
                                            -waveOffset,
                                            petalLength * 0.8f
                                        )
                                    }
                                    drawPath(
                                        path = linePath,
                                        color = hslaColor(
                                            hue = hueBase + 90f,
                                            saturation = 0.7f,
                                            lightness = 0.7f,
                                            alpha = 0.2f + petalExtension * 0.2f
                                        ),
                                        style = Stroke(width = 2f, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }

                        val centerPulse = sin(timeSeconds * 2f) * 0.3f + 0.7f
                        val centerRadius = 40f * centerPulse
                        val centerBrush = Brush.radialGradient(
                            colors = listOf(
                                hslaColor(
                                    hue = rotationRadians * 50f,
                                    saturation = 0.8f,
                                    lightness = 0.7f,
                                    alpha = 0.8f
                                ),
                                hslaColor(
                                    hue = rotationRadians * 50f + 60f,
                                    saturation = 0.8f,
                                    lightness = 0.7f,
                                    alpha = 0f
                                )
                            ),
                            center = Offset.Zero,
                            radius = 50f * centerPulse
                        )
                        drawCircle(
                            brush = centerBrush,
                            radius = centerRadius,
                            center = Offset.Zero
                        )

                        drawParticleRing(
                            count = 72,
                            timeSeconds = timeSeconds,
                            rotationRadians = rotationRadians,
                            distanceBase = 160f,
                            distanceWave = 16f,
                            angleSpeed = 0.28f,
                            waveSpeed = 0.9f,
                            hueStep = 15f,
                            hueOffset = 0f,
                            saturation = 0.7f,
                            lightness = 0.65f,
                            alphaBase = 0.3f,
                            alphaWave = 0.4f,
                            radiusBase = 2f,
                            radiusWave = 3f
                        )

                        drawParticleRing(
                            count = 54,
                            timeSeconds = timeSeconds,
                            rotationRadians = rotationRadians,
                            distanceBase = 210f,
                            distanceWave = 20f,
                            angleSpeed = -0.2f,
                            waveSpeed = 0.7f,
                            hueStep = 12f,
                            hueOffset = 30f,
                            saturation = 0.75f,
                            lightness = 0.7f,
                            alphaBase = 0.25f,
                            alphaWave = 0.35f,
                            radiusBase = 1.5f,
                            radiusWave = 2.5f
                        )

                        drawParticleRing(
                            count = 42,
                            timeSeconds = timeSeconds,
                            rotationRadians = rotationRadians,
                            distanceBase = 260f,
                            distanceWave = 14f,
                            angleSpeed = 0.14f,
                            waveSpeed = 0.5f,
                            hueStep = 10f,
                            hueOffset = 70f,
                            saturation = 0.6f,
                            lightness = 0.75f,
                            alphaBase = 0.18f,
                            alphaWave = 0.3f,
                            radiusBase = 1.2f,
                            radiusWave = 2f
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(bottom = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                text = "流れるマンダラ",
                fontFamily = KozGoPro,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                color = Color.White
            )
            Text(
                text = "中心を見つめて、ゆっくり呼吸しましょう",
                fontFamily = KozGoPro,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

private fun breathValues(elapsed: Float): Pair<Float, Float> {
    val cycleDuration = 14f  // Slower breathing for more meditative effect
    val cycleProgress = (elapsed % cycleDuration) / cycleDuration
    return when {
        cycleProgress < 0.4f -> {
            val growProgress = cycleProgress * 2.5f
            Pair(0.6f + growProgress * 1.4f, growProgress)
        }
        cycleProgress < 0.5f -> Pair(2.0f, 1.0f)
        cycleProgress < 0.9f -> {
            val shrinkProgress = (cycleProgress - 0.5f) * 2.5f
            Pair(2.0f - shrinkProgress * 1.4f, 1.0f - shrinkProgress)
        }
        else -> Pair(0.6f, 0f)
    }
}

private fun hslaColor(hue: Float, saturation: Float, lightness: Float, alpha: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f / 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h * 6f % 2f) - 1f))
    val m = l - c / 2f

    val (r1, g1, b1) = when {
        h < 1f / 6f -> Triple(c, x, 0f)
        h < 2f / 6f -> Triple(x, c, 0f)
        h < 3f / 6f -> Triple(0f, c, x)
        h < 4f / 6f -> Triple(0f, x, c)
        h < 5f / 6f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    return Color(
        red = r1 + m,
        green = g1 + m,
        blue = b1 + m,
        alpha = alpha.coerceIn(0f, 1f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawParticleRing(
    count: Int,
    timeSeconds: Float,
    rotationRadians: Float,
    distanceBase: Float,
    distanceWave: Float,
    angleSpeed: Float,
    waveSpeed: Float,
    hueStep: Float,
    hueOffset: Float,
    saturation: Float,
    lightness: Float,
    alphaBase: Float,
    alphaWave: Float,
    radiusBase: Float,
    radiusWave: Float
) {
    for (p in 0 until count) {
        val angle = (Math.PI * 2.0 * p / count).toFloat() + timeSeconds * angleSpeed
        val distance = distanceBase + sin(timeSeconds * waveSpeed + p) * distanceWave
        val x = cos(angle) * distance
        val y = sin(angle) * distance
        val pulse = sin(timeSeconds * (waveSpeed + 0.2f) + p * 0.35f) * 0.5f + 0.5f

        val color = hslaColor(
            hue = rotationRadians * 50f + p * hueStep + hueOffset,
            saturation = saturation,
            lightness = lightness,
            alpha = alphaBase + pulse * alphaWave
        )
        val radius = radiusBase + pulse * radiusWave
        drawCircle(
            color = color,
            radius = radius,
            center = Offset(x, y)
        )
    }
}
