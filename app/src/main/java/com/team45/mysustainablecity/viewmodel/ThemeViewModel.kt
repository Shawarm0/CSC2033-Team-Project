package com.team45.mysustainablecity.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

enum class AppTheme {
    // ── Light ─────────────────────────────────────────────────────────────
    SUSTAINABLE,   // forest green   (original, unchanged)
    SUNRISE,       // warm amber / earth tones
    OCEAN,         // coastal deep blue

    // ── Dark ──────────────────────────────────────────────────────────────
    DARK,          // carbon forest — charcoal with mint green
    MIDNIGHT,      // deep navy with soft periwinkle
    EMBER,         // warm charcoal with amber gold
}

class ThemeViewModel : ViewModel() {
    var currentTheme by mutableStateOf(AppTheme.SUSTAINABLE)
        private set

    fun setTheme(theme: AppTheme) {
        currentTheme = theme
    }
}
