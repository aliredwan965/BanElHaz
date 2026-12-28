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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bankelhazz.model.BuildingTier
import com.bankelhazz.ui.theme.BankColors

/**
 * Refined golden "بنك الحظ" bank emblem.
 */
@Composable
fun BankElHazzEmblem(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BankColors.Surface)
            .border(1.dp, BankColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = if (compact) 10.dp else 18.dp, vertical = if (compact) 5.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.AccountBalance,
            contentDescription = "بنك الحظ",
            tint = BankColors.Gold,
            modifier = Modifier.size(if (compact) 18.dp else 30.dp)
        )
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = "بنك الحظ",
                color = BankColors.Gold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 14.sp else 24.sp,
                lineHeight = if (compact) 16.sp else 28.sp
            )
            if (!compact) {
                Text(
                    text = "الإصدار العربي الفاخر",
                    color = BankColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * 3D-style luxury animated dice supporting 1 or 2 dice dynamically.
 */
@Composable
fun AnimatedLuxuryDice(
    values: List<Int>,
    isRolling: Boolean,
    dieSize: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dice_roll")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dice_spin"
    )
    val bounceScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 140, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dice_bounce"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        values.forEachIndexed { idx, value ->
            val rot = if (isRolling) (if (idx % 2 == 0) spinAngle else -spinAngle) else 0f
            val scale = if (isRolling) bounceScale else 1f
            SingleLuxuryDie(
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
private fun SingleLuxuryDie(
    value: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = CornerRadius(w * 0.22f, h * 0.22f)

        // Subtle 3D bottom shadow bevel
        drawRoundRect(
            color = Color(0xFF0A0C0E),
            topLeft = Offset(2f, 3f),
            size = Size(w - 2f, h - 2f),
            cornerRadius = radius
        )
        // Main dark slate body
        drawRoundRect(
            color = BankColors.SurfaceElevated,
            topLeft = Offset(0f, 0f),
            size = Size(w - 2f, h - 3f),
            cornerRadius = radius
        )
        // Inner bevel highlight
        drawRoundRect(
            color = BankColors.Gold.copy(alpha = 0.78f),
            topLeft = Offset(1f, 1f),
            size = Size(w - 4f, h - 5f),
            cornerRadius = radius,
            style = Stroke(width = 2f)
        )

        val pipRadius = w * 0.088f
        val left = w * 0.27f
        val mid = w * 0.49f
        val right = w * 0.71f
        val top = h * 0.26f
        val center = h * 0.48f
        val bottom = h * 0.70f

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
            drawCircle(color = BankColors.Gold, radius = pipRadius, center = pt)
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
        BuildingTier.MARKET -> Icons.Default.Storefront to Color(0xFF10B981)
        BuildingTier.NONE -> return
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xE6121417))
            .border(0.8.dp, tint, RoundedCornerShape(4.dp))
            .padding(horizontal = if (compact) 2.dp else 6.dp, vertical = if (compact) 1.dp else 2.dp),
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
