package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// RestaurantX Light Brand Tokens (Matched to Blush Pink, Magenta Rose, Crisp White & Warm Gold Reference)
val RestaurantRed = Color(0xFFEA1D72) // Vibrant magenta-pink primary accent
val RestaurantRedDark = Color(0xFFC0125B)
val RestaurantRedLight = Color(0xFFFDE2EE) // Soft blush rose container
val WarmAmber = Color(0xFFB45309) // High-contrast warm saffron amber for text/icons on light surfaces
val WarmAmberGold = Color(0xFFF5B731) // Golden badge highlight
val WarmAmberContainer = Color(0xFFFEF3C7)
val WarmOffWhite = Color(0xFFFFF5F8) // Soft blush rose-white screen canvas
val SurfaceWhite = Color(0xFFFFFFFF) // Pure crisp white cards, search pill & nav bar
val SurfaceWarmTint = Color(0xFFFCEBF2) // Subtle petal-pink tint
val Charcoal = Color(0xFF161822) // Deep ink navy-charcoal for maximum legibility
val SlateGrey = Color(0xFF434857) // High-contrast dark slate secondary text
val OutlineWarm = Color(0xFFE3C8D3)
val OutlineWarmVariant = Color(0xFFF3E4EA)

// Semantic Culinary & Status Tokens
val VegGreen = Color(0xFF146C3B)
val NonVegRed = Color(0xFFB91C1C)
val SuccessGreen = Color(0xFF146C3B)
val SuccessContainer = Color(0xFFDCFCE7)
val WarningAmber = Color(0xFFB45309)
val WarningContainer = Color(0xFFFEF3C7)
val ErrorRed = Color(0xFFC61D1D)
val ErrorContainerLight = Color(0xFFFEE2E2)

// Dark Theme High-Contrast Culinary Charcoal & Espresso Surfaces
val DarkBackground = Color(0xFF12100E)
val DarkSurface = Color(0xFF1C1917)
val DarkSurfaceVariant = Color(0xFF2B2623)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFE2DAD2)
val RestaurantRedBright = Color(0xFFFF82B2)
val DarkOutline = Color(0xFF6B6057)

val RestaurantXLightColorScheme = lightColorScheme(
    primary = RestaurantRed,
    onPrimary = Color.White,
    primaryContainer = RestaurantRedLight,
    onPrimaryContainer = Color(0xFF6B0835),
    secondary = WarmAmber,
    onSecondary = Color.White,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = VegGreen,
    onTertiary = Color.White,
    background = WarmOffWhite,
    onBackground = Charcoal,
    surface = SurfaceWhite,
    onSurface = Charcoal,
    surfaceVariant = SurfaceWarmTint,
    onSurfaceVariant = SlateGrey,
    outline = OutlineWarm,
    outlineVariant = OutlineWarmVariant,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF6B1111)
)

val RestaurantXDarkColorScheme = darkColorScheme(
    primary = RestaurantRedBright,
    onPrimary = Color(0xFF4B060A),
    primaryContainer = RestaurantRedDark,
    onPrimaryContainer = Color(0xFFFFDAD8),
    secondary = Color(0xFFFFB74D),
    onSecondary = Color(0xFF2B1700),
    secondaryContainer = Color(0xFF5A3400),
    onSecondaryContainer = WarmAmberContainer,
    tertiary = Color(0xFF6EE7A2),
    onTertiary = Color(0xFF00391B),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF473F39),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF6B1111),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)
