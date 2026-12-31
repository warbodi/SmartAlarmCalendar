package com.warbodi.smartalarmcalendar.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.warbodi.smartalarmcalendar.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

/**
 * Brief animated intro matching the Material You launcher logo (calendar + ringing alarm clock).
 * Plays smoothly once on cold launch across all supported Android versions (8.0+).
 */
@Composable
fun StartupSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardScale = remember { Animatable(0.65f) }
    val cardAlpha = remember { Animatable(0f) }
    val bellWiggle = remember { Animatable(0f) }
    val handSweep = remember { Animatable(-90f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect

        launch {
            cardAlpha.animateTo(1f, tween(durationMillis = 200))
        }
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(130.milliseconds)
            textAlpha.animateTo(1f, tween(durationMillis = 240))
        }
        launch {
            delay(90.milliseconds)
            handSweep.animateTo(0f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(190.milliseconds)
            bellWiggle.animateTo(-12f, tween(70))
            bellWiggle.animateTo(12f, tween(85))
            bellWiggle.animateTo(-8f, tween(75))
            bellWiggle.animateTo(8f, tween(75))
            bellWiggle.animateTo(0f, tween(65))
        }

        delay(850.milliseconds)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(250)) + scaleOut(
            targetScale = 1.05f,
            animationSpec = tween(250)
        ),
        modifier = modifier
    ) {
        val bgColor = MaterialTheme.colorScheme.background
        val onBgColor = MaterialTheme.colorScheme.onBackground
        val coral = Color(0xFFFF5252)
        val deepNavy = Color(0xFF161F4C)
        val indigoStart = Color(0xFF1E2A78)
        val royalEnd = Color(0xFF2E5BFF)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(136.dp)
                        .graphicsLayer {
                            scaleX = cardScale.value
                            scaleY = cardScale.value
                            alpha = cardAlpha.value
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val s = w / 108f

                    // Deep indigo-to-royal-blue rounded square emblem badge
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(indigoStart, royalEnd),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        ),
                        topLeft = Offset.Zero,
                        size = Size(w, h),
                        cornerRadius = CornerRadius(26f * s, 26f * s)
                    )

                    // Subtle shadow behind calendar card
                    drawRoundRect(
                        color = Color(0x330A1242),
                        topLeft = Offset(24f * s, 36f * s),
                        size = Size(60f * s, 50f * s),
                        cornerRadius = CornerRadius(9f * s, 9f * s)
                    )

                    // Animated curved ring stems + twin coral bells
                    rotate(degrees = bellWiggle.value, pivot = Offset(54f * s, 40f * s)) {
                        val leftStem = Path().apply {
                            moveTo(39f * s, 40f * s)
                            cubicTo(39f * s, 27f * s, 31f * s, 24f * s, 24f * s, 29f * s)
                        }
                        val rightStem = Path().apply {
                            moveTo(69f * s, 40f * s)
                            cubicTo(69f * s, 27f * s, 77f * s, 24f * s, 84f * s, 29f * s)
                        }
                        drawPath(leftStem, color = coral, style = Stroke(width = 3.8f * s, cap = StrokeCap.Round))
                        drawPath(rightStem, color = coral, style = Stroke(width = 3.8f * s, cap = StrokeCap.Round))

                        // Twin bell domes
                        rotate(degrees = -42f, pivot = Offset(24f * s, 29f * s)) {
                            drawArc(
                                color = coral,
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(15.5f * s, 21f * s),
                                size = Size(17f * s, 17f * s)
                            )
                        }
                        rotate(degrees = 42f, pivot = Offset(84f * s, 29f * s)) {
                            drawArc(
                                color = coral,
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(75.5f * s, 21f * s),
                                size = Size(17f * s, 17f * s)
                            )
                        }
                    }

                    // White rounded calendar card
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(24f * s, 32f * s),
                        size = Size(60f * s, 50f * s),
                        cornerRadius = CornerRadius(9f * s, 9f * s)
                    )

                    // Coral top header bar
                    drawRoundRect(
                        color = coral,
                        topLeft = Offset(24f * s, 32f * s),
                        size = Size(60f * s, 16f * s),
                        cornerRadius = CornerRadius(9f * s, 9f * s)
                    )
                    drawRect(
                        color = coral,
                        topLeft = Offset(24f * s, 41f * s),
                        size = Size(60f * s, 7f * s)
                    )

                    // Ring sockets
                    drawCircle(color = Color(0xFFB71C1C), radius = 2.8f * s, center = Offset(39f * s, 39.5f * s))
                    drawCircle(color = Color(0xFFB71C1C), radius = 2.8f * s, center = Offset(69f * s, 39.5f * s))

                    // Subtle calendar dot grid
                    val dotColor = Color(0xFFDCE2F0)
                    val cols = listOf(31f, 38f, 70f, 77f)
                    val rows = listOf(55f, 62f, 69f, 76f)
                    rows.forEach { ry ->
                        cols.forEach { cx ->
                            if (!(cx == 38f || cx == 70f) || ry == 55f || ry == 76f) {
                                drawCircle(color = dotColor, radius = 1.5f * s, center = Offset(cx * s, ry * s))
                            }
                        }
                    }

                    // Bold dark-navy analog clock dial
                    val dialCenter = Offset(54f * s, 65f * s)
                    val dialRadius = 13f * s
                    drawCircle(color = Color.White, radius = dialRadius, center = dialCenter)
                    drawCircle(color = deepNavy, radius = dialRadius, center = dialCenter, style = Stroke(width = 4f * s))

                    // Fixed hour hand (near 7 o'clock)
                    val hourRad = Math.toRadians(125.0)
                    drawLine(
                        color = deepNavy,
                        start = dialCenter,
                        end = Offset(
                            dialCenter.x + (dialRadius * 0.50f * cos(hourRad)).toFloat(),
                            dialCenter.y + (dialRadius * 0.50f * sin(hourRad)).toFloat()
                        ),
                        strokeWidth = 3.2f * s,
                        cap = StrokeCap.Round
                    )

                    // Animated minute hand sweeping to 3 o'clock (7:15)
                    val minRad = Math.toRadians(handSweep.value.toDouble())
                    drawLine(
                        color = deepNavy,
                        start = dialCenter,
                        end = Offset(
                            dialCenter.x + (dialRadius * 0.72f * cos(minRad)).toFloat(),
                            dialCenter.y + (dialRadius * 0.72f * sin(minRad)).toFloat()
                        ),
                        strokeWidth = 3f * s,
                        cap = StrokeCap.Round
                    )

                    // Coral pivot dot
                    drawCircle(color = coral, radius = 2.5f * s, center = dialCenter)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = onBgColor,
                    modifier = Modifier.graphicsLayer { alpha = textAlpha.value }
                )
            }
        }
    }
}
