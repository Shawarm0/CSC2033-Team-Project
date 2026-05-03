package com.team45.mysustainablecity.viewmodel

import android.content.SharedPreferences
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

class ThemeViewModel(private val prefs: SharedPreferences) : ViewModel() {
    var currentTheme by mutableStateOf(
        AppTheme.valueOf(
            prefs.getString(PREF_KEY, AppTheme.SUSTAINABLE.name) ?: AppTheme.SUSTAINABLE.name
        )
    )
        private set

    fun setTheme(theme: AppTheme) {
        currentTheme = theme
        prefs.edit().putString(PREF_KEY, theme.name).apply()
    }

    companion object {
        private const val PREF_KEY = "selected_theme"
    }
}
