package com.bankelhazz.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bankelhazz.model.BuildingTier
import com.bankelhazz.ui.theme.BankColors

/**
 * Refined neoclassical golden "بنك الحظ" bank emblem matching the reference board image:
 * triangular golden pediment, 4 columns, ornamental flourishes, and filigree divider.
 */
@Composable
fun BankElHazzEmblem(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val iconWidth = if (compact) 92.dp else 142.dp
    val iconHeight = if (compact) 54.dp else 82.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Neoclassical golden bank building vector
        Canvas(modifier = Modifier.size(width = iconWidth, height = iconHeight)) {
            val w = size.width
            val h = size.height
            val goldBright = Color(0xFFF6D377)
            val goldMid = Color(0xFFD4A23E)
            val goldDeep = Color(0xFF8A631D)
            val goldBrush = Brush.verticalGradient(listOf(goldBright, goldMid, goldDeep))

            // Triangular pediment roof
            val pediment = Path().apply {
                moveTo(w * 0.50f, h * 0.04f)
                lineTo(w * 0.84f, h * 0.34f)
                lineTo(w * 0.16f, h * 0.34f)
                close()
            }
            drawPath(pediment, brush = goldBrush)

            // Inner pediment recess
            val innerPed = Path().apply {
                moveTo(w * 0.50f, h * 0.13f)
                lineTo(w * 0.72f, h * 0.30f)
                lineTo(w * 0.28f, h * 0.30f)
                close()
            }
            drawPath(innerPed, color = Color(0xFF1A1E26))

            // Architrave beam
            drawRoundRect(
                brush = goldBrush,
                topLeft = Offset(w * 0.18f, h * 0.36f),
                size = Size(w * 0.64f, h * 0.08f),
                cornerRadius = CornerRadius(2f, 2f)
            )

            // 4 classical fluted columns
            val colXs = listOf(0.24f, 0.39f, 0.54f, 0.69f)
            val colW = w * 0.07f
            colXs.forEach { frac ->
                val x = w * frac
                drawRect(
                    brush = goldBrush,
                    topLeft = Offset(x, h * 0.47f),
                    size = Size(colW, h * 0.35f)
                )
                // Capital & base caps
                drawRect(
                    color = goldBright,
                    topLeft = Offset(x - 1.5f, h * 0.45f),
                    size = Size(colW + 3f, h * 0.04f)
                )
                drawRect(
                    color = goldMid,
                    topLeft = Offset(x - 1.5f, h * 0.81f),
                    size = Size(colW + 3f, h * 0.04f)
                )
            }

            // Stepped podium base
            drawRoundRect(
                brush = goldBrush,
                topLeft = Offset(w * 0.14f, h * 0.86f),
                size = Size(w * 0.72f, h * 0.06f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = goldDeep,
                topLeft = Offset(w * 0.06f, h * 0.93f),
                size = Size(w * 0.88f, h * 0.05f),
                cornerRadius = CornerRadius(2f, 2f)
            )

            // Subtle ornamental side flourishes
            val leftFlourish = Path().apply {
                moveTo(w * 0.15f, h * 0.82f)
                cubicTo(w * 0.06f, h * 0.72f, w * 0.07f, h * 0.52f, w * 0.16f, h * 0.54f)
            }
            val rightFlourish = Path().apply {
                moveTo(w * 0.85f, h * 0.82f)
                cubicTo(w * 0.94f, h * 0.72f, w * 0.93f, h * 0.52f, w * 0.84f, h * 0.54f)
            }
            drawPath(leftFlourish, color = goldMid, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
            drawPath(rightFlourish, color = goldMid, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
        }

        Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))

        Text(
            text = "بنك الحظ",
            color = Color(0xFFF3CA67),
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (compact) 16.sp else 26.sp,
            lineHeight = if (compact) 18.sp else 30.sp
        )

        // Filigree underline accent
        Canvas(modifier = Modifier.size(width = if (compact) 76.dp else 130.dp, height = 8.dp)) {
            val w = size.width
            val midY = size.height * 0.45f
            val gold = Color(0xFFD4A23E)
            drawLine(gold.copy(alpha = 0.75f), Offset(0f, midY), Offset(w * 0.40f, midY), strokeWidth = 1.4f)
            drawLine(gold.copy(alpha = 0.75f), Offset(w * 0.60f, midY), Offset(w, midY), strokeWidth = 1.4f)
            val diamond = Path().apply {
                moveTo(w * 0.50f, 0f)
                lineTo(w * 0.56f, midY)
                lineTo(w * 0.50f, size.height)
                lineTo(w * 0.44f, midY)
                close()
            }
            drawPath(diamond, color = Color(0xFFF6D377))
        }

        if (!compact) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "الإصدار العربي الفاخر",
                color = BankColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * 3D ivory-cream & metallic gold luxury dice matching the reference image.
 * Dynamically renders 1 die or 2 dice based on game settings.
 */
@Composable
fun AnimatedLuxuryDice(
    values: List<Int>,
    isRolling: Boolean,
    dieSize: Dp = 44.dp,
    clickable: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dice_roll")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 115, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dice_spin"
    )
    val bounceScale by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 130, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dice_bounce"
    )

    Row(
        modifier = modifier
            .then(
                if (clickable && onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        values.forEachIndexed { idx, value ->
            val restAngle = if (values.size == 2) (if (idx == 0) -7f else 9f) else 0f
            val rot = if (isRolling) (if (idx % 2 == 0) spinAngle else -spinAngle) else restAngle
            val scale = if (isRolling) bounceScale else 1f
            SingleIvoryGoldDie(
                value = value.coerceIn(1, 6),
                size = dieSize,
                modifier = Modifier
                    .rotate(rot)
                    .scale(scale)
            )
        }
    }
}

@Composable
private fun SingleIvoryGoldDie(
    value: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = CornerRadius(w * 0.24f, h * 0.24f)

        // Soft drop shadow on dark board
        drawRoundRect(
            color = Color(0xAA050608),
            topLeft = Offset(w * 0.08f, h * 0.12f),
            size = Size(w * 0.90f, h * 0.88f),
            cornerRadius = radius
        )

        // 3D beveled side/bottom body (warm aged ivory)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFE0D6BE), Color(0xFFB5A78A)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(w * 0.04f, h * 0.06f),
            size = Size(w * 0.90f, h * 0.88f),
            cornerRadius = radius
        )

        // Top ivory face with subtle specular lighting
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFDF7), Color(0xFFEDE4CE)),
                start = Offset(0f, 0f),
                end = Offset(w * 0.86f, h * 0.84f)
            ),
            topLeft = Offset(w * 0.01f, h * 0.01f),
            size = Size(w * 0.86f, h * 0.84f),
            cornerRadius = CornerRadius(w * 0.22f, h * 0.22f)
        )

        // Subtle warm rim border
        drawRoundRect(
            color = Color(0xFFCBB992),
            topLeft = Offset(w * 0.01f, h * 0.01f),
            size = Size(w * 0.86f, h * 0.84f),
            cornerRadius = CornerRadius(w * 0.22f, h * 0.22f),
            style = Stroke(width = 1.4f)
        )

        val pipRadius = w * 0.088f
        val left = w * 0.24f
        val mid = w * 0.44f
        val right = w * 0.64f
        val top = h * 0.23f
        val center = h * 0.43f
        val bottom = h * 0.63f

        val pips = when (value) {
            1 -> listOf(Offset(mid, center))
            2 -> listOf(Offset(left, top), Offset(right, bottom))
            3 -> listOf(Offset(left, top), Offset(mid, center), Offset(right, bottom))
            4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
            5 -> listOf(
                Offset(left, top), Offset(right, top),
                Offset(mid, center),
                Offset(left, bottom), Offset(right, bottom)
            )
            else -> listOf(
                Offset(left, top), Offset(right, top),
                Offset(left, center), Offset(right, center),
                Offset(left, bottom), Offset(right, bottom)
            )
        }

        pips.forEach { pt ->
            // Recessed gold dimple shadow
            drawCircle(
                color = Color(0xFF7C5613),
                radius = pipRadius * 1.05f,
                center = Offset(pt.x, pt.y + 0.8f)
            )
            // Metallic gold pip fill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF6D377), Color(0xFFC78F22)),
                    center = Offset(pt.x - pipRadius * 0.25f, pt.y - pipRadius * 0.25f),
                    radius = pipRadius * 1.2f
                ),
                radius = pipRadius,
                center = pt
            )
        }
    }
}

/**
 * Crisp minimal building icon badge rendered on city tiles for كراج / استراحة / سوق.
 */
@Composable
fun BuildingTierBadge(
    tier: BuildingTier,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) {
    if (tier == BuildingTier.NONE) return

    val (icon, tint) = when (tier) {
        BuildingTier.GARAGE -> Icons.Default.Garage to Color(0xFFFBBF24)
        BuildingTier.REST_HOUSE -> Icons.Default.HomeWork to Color(0xFFF59E0B)
        BuildingTier.MARKET -> Icons.Default.Storefront to Color(0xFF34D399)
        BuildingTier.NONE -> return
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xE6121417))
            .border(0.9.dp, tint, RoundedCornerShape(4.dp))
            .padding(horizontal = if (compact) 2.5.dp else 6.dp, vertical = if (compact) 1.dp else 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = tier.arabicName,
                tint = tint,
                modifier = Modifier.size(if (compact) 9.dp else 13.dp)
            )
            if (!compact) {
                Text(
                    text = tier.arabicName,
                    color = tint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
