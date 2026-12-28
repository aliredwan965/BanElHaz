package com.bankelhazz.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bankelhazz.model.CountryFlag

/**
 * Crisp vector flags for all 16 Arab nations on the بنك الحظ board.
 */
@Composable
fun ArabFlagBadge(
    flag: CountryFlag,
    width: Dp = 20.dp,
    height: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(2.dp))
            .border(0.6.dp, Color(0x55FFFFFF), RoundedCornerShape(2.dp))
    ) {
        drawFlag(flag)
    }
}

private fun DrawScope.drawFlag(flag: CountryFlag) {
    val w = size.width
    val h = size.height
    val red = Color(0xFFCE1126)
    val green = Color(0xFF007A3D)
    val darkGreen = Color(0xFF006C35)
    val black = Color(0xFF111111)
    val white = Color(0xFFF9FAFB)
    val maroon = Color(0xFF8A1538)
    val gold = Color(0xFFC09300)

    when (flag) {
        CountryFlag.EGYPT -> {
            drawRect(red, Offset(0f, 0f), Size(w, h / 3f))
            drawRect(white, Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(black, Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            drawCircle(gold, radius = h * 0.12f, center = Offset(w * 0.5f, h * 0.5f))
        }

        CountryFlag.SYRIA -> {
            drawRect(red, Offset(0f, 0f), Size(w, h / 3f))
            drawRect(white, Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(black, Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            drawCircle(green, radius = h * 0.09f, center = Offset(w * 0.38f, h * 0.5f))
            drawCircle(green, radius = h * 0.09f, center = Offset(w * 0.62f, h * 0.5f))
        }

        CountryFlag.YEMEN -> {
            drawRect(red, Offset(0f, 0f), Size(w, h / 3f))
            drawRect(white, Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(black, Offset(0f, 2f * h / 3f), Size(w, h / 3f))
        }

        CountryFlag.IRAQ -> {
            drawRect(red, Offset(0f, 0f), Size(w, h / 3f))
            drawRect(white, Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(black, Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            drawRect(green, Offset(w * 0.28f, h * 0.44f), Size(w * 0.44f, h * 0.12f))
        }

        CountryFlag.PALESTINE -> {
            drawRect(black, Offset(0f, 0f), Size(w, h / 3f))
            drawRect(white, Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(green, Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            val tri = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.38f, h * 0.5f)
                lineTo(0f, h)
                close()
            }
            drawPath(tri, red)
        }

        CountryFlag.JORDAN -> {
            drawRect(black, Offset(0f, 0f), Size(w, h / 3f))
            drawRect(white, Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(green, Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            val tri = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.42f, h * 0.5f)
                lineTo(0f, h)
                close()
            }
            drawPath(tri, red)
            drawCircle(white, radius = h * 0.08f, center = Offset(w * 0.14f, h * 0.5f))
        }

        CountryFlag.OMAN -> {
            drawRect(white, Offset(w * 0.28f, 0f), Size(w * 0.72f, h / 3f))
            drawRect(red, Offset(w * 0.28f, h / 3f), Size(w * 0.72f, h / 3f))
            drawRect(green, Offset(w * 0.28f, 2f * h / 3f), Size(w * 0.72f, h / 3f))
            drawRect(red, Offset(0f, 0f), Size(w * 0.30f, h))
            drawCircle(white, radius = h * 0.10f, center = Offset(w * 0.15f, h * 0.25f))
        }

        CountryFlag.SUDAN -> {
            drawRect(red, Offset(0f, 0f), Size(w, h / 3f))
            drawRect(white, Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(black, Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            val tri = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.38f, h * 0.5f)
                lineTo(0f, h)
                close()
            }
            drawPath(tri, green)
        }

        CountryFlag.KUWAIT -> {
            drawRect(green, Offset(0f, 0f), Size(w, h / 3f))
            drawRect(white, Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(red, Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            val trap = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.28f, h / 3f)
                lineTo(w * 0.28f, 2f * h / 3f)
                lineTo(0f, h)
                close()
            }
            drawPath(trap, black)
        }

        CountryFlag.QATAR -> {
            drawRect(maroon, Offset(0f, 0f), Size(w, h))
            drawRect(white, Offset(0f, 0f), Size(w * 0.30f, h))
            val teeth = 6
            val step = h / teeth
            val zig = Path().apply {
                moveTo(w * 0.30f, 0f)
                for (i in 0 until teeth) {
                    lineTo(w * 0.38f, (i + 0.5f) * step)
                    lineTo(w * 0.30f, (i + 1f) * step)
                }
                lineTo(0f, h)
                lineTo(0f, 0f)
                close()
            }
            drawPath(zig, white)
        }

        CountryFlag.BAHRAIN -> {
            drawRect(red, Offset(0f, 0f), Size(w, h))
            drawRect(white, Offset(0f, 0f), Size(w * 0.28f, h))
            val teeth = 5
            val step = h / teeth
            val zig = Path().apply {
                moveTo(w * 0.28f, 0f)
                for (i in 0 until teeth) {
                    lineTo(w * 0.39f, (i + 0.5f) * step)
                    lineTo(w * 0.28f, (i + 1f) * step)
                }
                lineTo(0f, h)
                lineTo(0f, 0f)
                close()
            }
            drawPath(zig, white)
        }

        CountryFlag.SAUDI_ARABIA -> {
            drawRect(darkGreen, Offset(0f, 0f), Size(w, h))
            drawRect(white, Offset(w * 0.22f, h * 0.34f), Size(w * 0.56f, h * 0.14f))
            drawRect(white, Offset(w * 0.26f, h * 0.62f), Size(w * 0.48f, h * 0.08f))
        }

        CountryFlag.LEBANON -> {
            drawRect(red, Offset(0f, 0f), Size(w, h * 0.25f))
            drawRect(white, Offset(0f, h * 0.25f), Size(w, h * 0.50f))
            drawRect(red, Offset(0f, h * 0.75f), Size(w, h * 0.25f))
            val cedar = Path().apply {
                moveTo(w * 0.5f, h * 0.30f)
                lineTo(w * 0.62f, h * 0.68f)
                lineTo(w * 0.38f, h * 0.68f)
                close()
            }
            drawPath(cedar, green)
        }

        CountryFlag.ALGERIA -> {
            drawRect(green, Offset(0f, 0f), Size(w * 0.5f, h))
            drawRect(white, Offset(w * 0.5f, 0f), Size(w * 0.5f, h))
            drawCircle(red, radius = h * 0.24f, center = Offset(w * 0.5f, h * 0.5f))
            drawCircle(white, radius = h * 0.17f, center = Offset(w * 0.54f, h * 0.5f))
        }

        CountryFlag.TUNISIA -> {
            drawRect(red, Offset(0f, 0f), Size(w, h))
            drawCircle(white, radius = h * 0.28f, center = Offset(w * 0.5f, h * 0.5f))
            drawCircle(red, radius = h * 0.16f, center = Offset(w * 0.5f, h * 0.5f))
            drawCircle(white, radius = h * 0.11f, center = Offset(w * 0.53f, h * 0.5f))
        }

        CountryFlag.MOROCCO -> {
            drawRect(Color(0xFFC1272D), Offset(0f, 0f), Size(w, h))
            drawCircle(green, radius = h * 0.20f, center = Offset(w * 0.5f, h * 0.5f))
            drawCircle(Color(0xFFC1272D), radius = h * 0.10f, center = Offset(w * 0.5f, h * 0.5f))
        }

        CountryFlag.LIBYA -> {
            drawRect(red, Offset(0f, 0f), Size(w, h * 0.25f))
            drawRect(black, Offset(0f, h * 0.25f), Size(w, h * 0.50f))
            drawRect(green, Offset(0f, h * 0.75f), Size(w, h * 0.25f))
            drawCircle(white, radius = h * 0.14f, center = Offset(w * 0.48f, h * 0.5f))
            drawCircle(black, radius = h * 0.10f, center = Offset(w * 0.51f, h * 0.5f))
        }
    }
}
