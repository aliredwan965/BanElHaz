package com.bankelhazz.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Cute, polished top-down 2.5D retro-modern vector car token for Bank El-Hazz.
 * Natural heading is UP (0 degrees); caller rotates smoothly to 0° (UP), 90° (RIGHT),
 * 180° (DOWN), or 270° (LEFT) along the clockwise board perimeter.
 */
@Composable
fun CuteCarToken(
    carColor: Color,
    isActivePlayer: Boolean,
    rotationDegrees: Float = 0f,
    bounceScale: Float = 1f,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    val pulse = if (isActivePlayer) {
        val transition = rememberInfiniteTransition(label = "car_active_glow")
        val p by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "car_glow_pulse"
        )
        p
    } else {
        1f
    }

    val darkerBody = Color(
        red = (carColor.red * 0.68f).coerceIn(0f, 1f),
        green = (carColor.green * 0.68f).coerceIn(0f, 1f),
        blue = (carColor.blue * 0.68f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val lighterRoof = Color(
        red = (carColor.red + (1f - carColor.red) * 0.32f).coerceIn(0f, 1f),
        green = (carColor.green + (1f - carColor.green) * 0.32f).coerceIn(0f, 1f),
        blue = (carColor.blue + (1f - carColor.blue) * 0.32f).coerceIn(0f, 1f),
        alpha = 1f
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(bounceScale),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .rotate(rotationDegrees)
        ) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f

            // Gentle golden active-player aura ring beneath the car
            if (isActivePlayer) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x66F59E0B),
                            Color(0x22FBBF24),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = (w * 0.56f) * pulse
                    ),
                    radius = (w * 0.56f) * pulse,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xDDFBBF24),
                    radius = w * 0.46f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6f)
                )
            }

            val bodyW = w * 0.52f
            val bodyH = h * 0.78f
            val bodyLeft = (w - bodyW) * 0.5f
            val bodyTop = (h - bodyH) * 0.5f
            val bodyRadius = CornerRadius(bodyW * 0.42f, bodyW * 0.42f)

            // Soft ground shadow offset slightly down-right
            drawRoundRect(
                color = Color(0x88000000),
                topLeft = Offset(bodyLeft + 1.5f, bodyTop + 2.2f),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyRadius
            )

            // Cute protruding little tires (4 wheels)
            val wheelW = bodyW * 0.16f
            val wheelH = bodyH * 0.20f
            val wheelColor = Color(0xFF15181E)
            // Front-left & Front-right
            drawRoundRect(wheelColor, Offset(bodyLeft - wheelW * 0.55f, bodyTop + bodyH * 0.14f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
            drawRoundRect(wheelColor, Offset(bodyLeft + bodyW - wheelW * 0.45f, bodyTop + bodyH * 0.14f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
            // Rear-left & Rear-right
            drawRoundRect(wheelColor, Offset(bodyLeft - wheelW * 0.55f, bodyTop + bodyH * 0.66f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
            drawRoundRect(wheelColor, Offset(bodyLeft + bodyW - wheelW * 0.45f, bodyTop + bodyH * 0.66f), Size(wheelW, wheelH), CornerRadius(2f, 2f))

            // Main rounded retro-modern car chassis
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lighterRoof, carColor, darkerBody),
                    startY = bodyTop,
                    endY = bodyTop + bodyH
                ),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyRadius
            )

            // Tiny bright headlights at the front nose (top)
            val lightW = bodyW * 0.20f
            val lightH = bodyH * 0.08f
            drawRoundRect(
                color = Color(0xFFFFFBEB),
                topLeft = Offset(bodyLeft + bodyW * 0.14f, bodyTop + bodyH * 0.03f),
                size = Size(lightW, lightH),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = Color(0xFFFFFBEB),
                topLeft = Offset(bodyLeft + bodyW * 0.66f, bodyTop + bodyH * 0.03f),
                size = Size(lightW, lightH),
                cornerRadius = CornerRadius(2f, 2f)
            )

            // Tiny red taillights at rear (bottom)
            drawRoundRect(
                color = Color(0xFFFF4D4F),
                topLeft = Offset(bodyLeft + bodyW * 0.16f, bodyTop + bodyH * 0.90f),
                size = Size(lightW, lightH * 0.85f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = Color(0xFFFF4D4F),
                topLeft = Offset(bodyLeft + bodyW * 0.64f, bodyTop + bodyH * 0.90f),
                size = Size(lightW, lightH * 0.85f),
                cornerRadius = CornerRadius(2f, 2f)
            )

            // Tinted front windshield
            val glassW = bodyW * 0.72f
            val glassLeft = bodyLeft + (bodyW - glassW) * 0.5f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFF1E293B)),
                    startY = bodyTop + bodyH * 0.22f,
                    endY = bodyTop + bodyH * 0.42f
                ),
                topLeft = Offset(glassLeft, bodyTop + bodyH * 0.23f),
                size = Size(glassW, bodyH * 0.19f),
                cornerRadius = CornerRadius(bodyW * 0.22f, bodyW * 0.22f)
            )

            // Subtle specular glare streak on windshield
            drawLine(
                color = Color(0x88E2E8F0),
                start = Offset(glassLeft + glassW * 0.18f, bodyTop + bodyH * 0.27f),
                end = Offset(glassLeft + glassW * 0.45f, bodyTop + bodyH * 0.27f),
                strokeWidth = 1.1f
            )

            // Cute rounded roof cabin with subtle top highlight
            val roofW = bodyW * 0.66f
            val roofH = bodyH * 0.30f
            val roofLeft = bodyLeft + (bodyW - roofW) * 0.5f
            val roofTop = bodyTop + bodyH * 0.40f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lighterRoof, carColor),
                    startY = roofTop,
                    endY = roofTop + roofH
                ),
                topLeft = Offset(roofLeft, roofTop),
                size = Size(roofW, roofH),
                cornerRadius = CornerRadius(roofW * 0.35f, roofW * 0.35f)
            )
            // Roof inner gloss highlight
            drawRoundRect(
                color = Color(0x44FFFFFF),
                topLeft = Offset(roofLeft + roofW * 0.16f, roofTop + roofH * 0.14f),
                size = Size(roofW * 0.68f, roofH * 0.36f),
                cornerRadius = CornerRadius(roofW * 0.25f, roofW * 0.25f)
            )

            // Tinted rear window
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(glassLeft + glassW * 0.08f, bodyTop + bodyH * 0.72f),
                size = Size(glassW * 0.84f, bodyH * 0.12f),
                cornerRadius = CornerRadius(bodyW * 0.18f, bodyW * 0.18f)
            )

            // Crisp dark outer silhouette outline so car pops cleanly against any tile color
            drawRoundRect(
                color = Color(0xFF0E1116),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyRadius,
                style = Stroke(width = 1.7f)
            )
        }
    }
}
