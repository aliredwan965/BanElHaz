package com.bankelhazz.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BankColors {
    val Background = Color(0xFF121417)      // Deep Charcoal
    val Surface = Color(0xFF1E2229)         // Slate
    val SurfaceElevated = Color(0xFF252B34) // Elevated Slate
    val Border = Color(0xFF2E3440)          // Subtle Border
    val Gold = Color(0xFFF59E0B)            // Primary Accent Gold/Amber
    val GoldLight = Color(0xFFFBBF24)
    val GoldDark = Color(0xFFB45309)
    val TextPrimary = Color(0xFFF3F4F6)     // Primary Text / Icons
    val TextSecondary = Color(0xFF9CA3AF)
    val TextMuted = Color(0xFF6B7280)
    val Success = Color(0xFF10B981)
    val Danger = Color(0xFFEF4444)
    val CourtAccent = Color(0xFFDC2626)
}

private val BankDarkColorScheme = darkColorScheme(
    primary = BankColors.Gold,
    onPrimary = Color(0xFF121417),
    primaryContainer = Color(0xFF3A2A0E),
    onPrimaryContainer = BankColors.GoldLight,
    secondary = BankColors.Success,
    onSecondary = Color(0xFF121417),
    background = BankColors.Background,
    onBackground = BankColors.TextPrimary,
    surface = BankColors.Surface,
    onSurface = BankColors.TextPrimary,
    surfaceVariant = BankColors.SurfaceElevated,
    onSurfaceVariant = BankColors.TextSecondary,
    outline = BankColors.Border,
    error = BankColors.Danger,
    onError = Color.White
)

private val BankTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        color = BankColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        color = BankColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        color = BankColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = BankColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        color = BankColors.TextSecondary
    )
)

@Composable
fun BankElHazzTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BankDarkColorScheme,
        typography = BankTypography,
        content = content
    )
}
