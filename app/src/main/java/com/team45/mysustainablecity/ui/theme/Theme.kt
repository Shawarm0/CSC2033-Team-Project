package com.team45.mysustainablecity.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.team45.mysustainablecity.viewmodel.AppTheme

// =============================================================================
// LIGHT THEMES
// =============================================================================

/** Original sustainable green theme — unchanged. */
private val SustainableColorScheme = lightColorScheme(
    primary        = Color(0xFF1E8449),
    secondary      = Color(0xFFDCEEE4),
    surface        = Color(0xFFFFFFFF),
    onSurface      = Color(0xFF3D4D5C),
    background     = Color(0xFFE8F1EC),
    surfaceVariant = Color(0xFFF4F6F2),
    tertiary       = Color.White,
    onTertiary     = Color.Black
)

/**
 * SUNRISE — warm amber and earth tones.
 * Evokes golden hour, soil, and natural warmth.
 */
private val SunriseColorScheme = lightColorScheme(
    primary        = Color(0xFFBF5700),  // burnt amber
    secondary      = Color(0xFFF5DFB8),  // warm sand — pill highlights, dividers
    surface        = Color(0xFFFFFAF3),  // warm white cards
    onSurface      = Color(0xFF3B1F00),  // deep warm brown text
    background     = Color(0xFFFFF0D4),  // warm parchment page bg
    surfaceVariant = Color(0xFFFFF7E8),  // lighter parchment — nav bar
    tertiary       = Color(0xFFFFF7E8),
    onTertiary     = Color(0xFF3B1F00)
)

/**
 * OCEAN — deep coastal blue.
 * Clean and airy, evoking clear water and open sky.
 */
private val OceanColorScheme = lightColorScheme(
    primary        = Color(0xFF005F8E),  // deep ocean blue
    secondary      = Color(0xFFBEDDF5),  // pale sky — pill highlights, dividers
    surface        = Color(0xFFFFFFFF),  // white cards
    onSurface      = Color(0xFF0A2E42),  // deep navy text
    background     = Color(0xFFE3F3FB),  // pale ocean-mist page bg
    surfaceVariant = Color(0xFFEEF7FD),  // near-white cool tint — nav bar
    tertiary       = Color.White,
    onTertiary     = Color(0xFF0A2E42)
)

// =============================================================================
// DARK THEMES
// =============================================================================

/**
 * DARK "Carbon Forest" — deep charcoal with vibrant mint green.
 * Cohesive and readable; the green accent ties back to the sustainable brand.
 */
private val DarkColorScheme = darkColorScheme(
    primary        = Color(0xFF5ECBA1),  // bright mint — buttons, active icons
    secondary      = Color(0xFF1D3C30),  // dark forest — pill highlight bg, FAB bg
    surface        = Color(0xFF1A2320),  // very dark green-grey cards
    onSurface      = Color(0xFFD4E5DC),  // soft green-white text
    background     = Color(0xFF0F1811),  // near-black with green undertone
    surfaceVariant = Color(0xFF1E2C23),  // dark nav bar
    tertiary       = Color(0xFF1A2320),
    onTertiary     = Color(0xFFD4E5DC)
)

/**
 * MIDNIGHT — deep indigo-navy with a soft periwinkle accent.
 * Cool, focused, and modern.
 */
private val MidnightColorScheme = darkColorScheme(
    primary        = Color(0xFF9EABEC),  // soft periwinkle — buttons, active icons
    secondary      = Color(0xFF1A2455),  // deep navy — pill highlight bg
    surface        = Color(0xFF161D32),  // very dark navy cards
    onSurface      = Color(0xFFE3E6F9),  // cool lavender-white text
    background     = Color(0xFF0D1120),  // near-black navy page bg
    surfaceVariant = Color(0xFF1C2540),  // dark navy nav bar
    tertiary       = Color(0xFF161D32),
    onTertiary     = Color(0xFFE3E6F9)
)

/**
 * EMBER — deep warm charcoal with amber-gold accent.
 * Rich and warm without being harsh on the eyes.
 */
private val EmberColorScheme = darkColorScheme(
    primary        = Color(0xFFFBBD68),  // warm amber-gold — buttons, active icons
    secondary      = Color(0xFF3D2800),  // very dark amber — pill highlight bg
    surface        = Color(0xFF231A0E),  // dark warm brown cards
    onSurface      = Color(0xFFF2E6CC),  // warm cream text
    background     = Color(0xFF150F07),  // near-black warm brown page bg
    surfaceVariant = Color(0xFF2A1F0F),  // dark warm nav bar
    tertiary       = Color(0xFF231A0E),
    onTertiary     = Color(0xFFF2E6CC)
)

// =============================================================================
// Theme composable
// =============================================================================

/**
 * Top-level Material 3 theme wrapper for the application.
 *
 * Selects the colour scheme corresponding to [appTheme] and applies it
 * together with the app-wide [AppTypography].
 */
@Composable
fun MySustainableCityTheme(
    appTheme: AppTheme = AppTheme.SUSTAINABLE,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appTheme) {
        AppTheme.SUSTAINABLE -> SustainableColorScheme
        AppTheme.SUNRISE     -> SunriseColorScheme
        AppTheme.OCEAN       -> OceanColorScheme
        AppTheme.DARK        -> DarkColorScheme
        AppTheme.MIDNIGHT    -> MidnightColorScheme
        AppTheme.EMBER       -> EmberColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = AppTypography,
        content     = content
    )
}
