package com.sinorus.tradelite.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandBlue = Color(0xFF1D4ED8)
val BrandBlueSoft = Color(0xFFEFF6FF)
val BrandBlueBorder = Color(0xFFBFDBFE)

val StatusGreen = Color(0xFF15803D)
val StatusGreenSoft = Color(0xFFDCFCE7)

val StatusAmber = Color(0xFFB45309)
val StatusAmberSoft = Color(0xFFFEF3C7)

val StatusRed = Color(0xFFDC2626)
val StatusRedSoft = Color(0xFFFEF2F2)
val StatusRedBorder = Color(0xFFFECACA)

val PageBg = Color(0xFFF5F7FB)
val CardWhite = Color(0xFFFFFFFF)
val CardBorder = Color(0xFFE2E8F0)
val TextMain = Color(0xFF0F172A)
val TextMuted = Color(0xFF64748B)

// Explicitly override all Material 3 surface containers so cards & nav bar stay clean white/blue
// instead of falling back to Material 3 default lavender-gray.
private val TradeLiteColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = BrandBlue,
    secondary = StatusGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = BrandBlue,
    error = StatusRed,
    background = PageBg,
    onBackground = TextMain,
    surface = CardWhite,
    onSurface = TextMain,
    surfaceVariant = CardWhite,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = CardWhite,
    surfaceContainer = CardWhite,
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = CardWhite,
    outline = CardBorder,
    outlineVariant = CardBorder,
)

@Composable
fun TradeLiteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TradeLiteColorScheme,
        content = content
    )
}
