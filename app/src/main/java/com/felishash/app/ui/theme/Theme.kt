package com.felishash.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object FelisColors {
    val Obsidian = Color(0xFF0A0D14)
    val ObsidianElevated = Color(0xFF121723)
    val SlateCard = Color(0xFF171E2E)
    val SlateHigh = Color(0xFF20283C)
    val SlateStroke = Color(0xFF2B3650)

    val LynxAmber = Color(0xFFFF9F2E)
    val LynxGold = Color(0xFFFFCA68)
    val LynxAmberContainer = Color(0xFF472800)

    val OpenClCyan = Color(0xFF2CE6D2)
    val OpenClCyanDim = Color(0xFF0B3D38)

    val CrackEmerald = Color(0xFF39E59D)
    val CrackEmeraldBg = Color(0xFF0A3B28)

    val DangerCoral = Color(0xFFFF6B7A)
    val DangerBg = Color(0xFF47111A)

    val TextPrimary = Color(0xFFF3F6FC)
    val TextSecondary = Color(0xFF9BA8C4)
    val TextMuted = Color(0xFF6B7894)
}

private val FelisDarkScheme = darkColorScheme(
    primary = FelisColors.LynxAmber,
    onPrimary = Color(0xFF2A1600),
    primaryContainer = FelisColors.LynxAmberContainer,
    onPrimaryContainer = FelisColors.LynxGold,
    secondary = FelisColors.OpenClCyan,
    onSecondary = Color(0xFF002924),
    secondaryContainer = FelisColors.OpenClCyanDim,
    onSecondaryContainer = Color(0xFF96FFF2),
    tertiary = FelisColors.CrackEmerald,
    onTertiary = Color(0xFF002818),
    tertiaryContainer = FelisColors.CrackEmeraldBg,
    onTertiaryContainer = Color(0xFF8CFFD0),
    background = FelisColors.Obsidian,
    onBackground = FelisColors.TextPrimary,
    surface = FelisColors.ObsidianElevated,
    onSurface = FelisColors.TextPrimary,
    surfaceVariant = FelisColors.SlateCard,
    onSurfaceVariant = FelisColors.TextSecondary,
    surfaceContainerLowest = Color(0xFF07090F),
    surfaceContainerLow = FelisColors.ObsidianElevated,
    surfaceContainer = FelisColors.SlateCard,
    surfaceContainerHigh = FelisColors.SlateHigh,
    surfaceContainerHighest = Color(0xFF27314A),
    outline = FelisColors.SlateStroke,
    outlineVariant = Color(0xFF222A3F),
    error = FelisColors.DangerCoral,
    onError = Color(0xFF3A0009),
    errorContainer = FelisColors.DangerBg,
    onErrorContainer = Color(0xFFFFB3BC)
)

private val FelisShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val FelisTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun FelisHashTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FelisDarkScheme,
        shapes = FelisShapes,
        typography = FelisTypography,
        content = content
    )
}
