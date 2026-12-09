package com.axis.watchlist.presentation.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val DarkTradingColorScheme = darkColorScheme(
    primary = AxisBurgundyLight,
    onPrimary = TextPrimary,
    primaryContainer = AxisBurgundy,
    secondary = BullishGreen,
    tertiary = AccentCyan,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCardElevated,
    onSurfaceVariant = TextSecondary,
    error = BearishRed
)

/**
 * Tabular numeral typography (`fontFeatureSettings = "tnum"`) ensures digits have
 * identical advance widths, preventing horizontal text layout jitter during rapid ticks.
 */
val TradingTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun AxisWatchlistTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkTradingColorScheme,
        typography = TradingTypography,
        content = content
    )
}
