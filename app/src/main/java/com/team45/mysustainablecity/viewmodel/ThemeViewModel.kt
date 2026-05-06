package com.team45.mysustainablecity.viewmodel

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/** Available colour themes for the application, split into light and dark variants. */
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

/**
 * Persists and exposes the user's selected [AppTheme].
 *
 * The chosen theme is stored in [SharedPreferences] so it survives process restarts.
 */
class ThemeViewModel(private val prefs: SharedPreferences) : ViewModel() {
    /** The currently active theme, backed by Compose observable state. */
    var currentTheme by mutableStateOf(
        AppTheme.valueOf(
            prefs.getString(PREF_KEY, AppTheme.SUSTAINABLE.name) ?: AppTheme.SUSTAINABLE.name
        )
    )
        private set

    /** Applies [theme] and persists the selection to [SharedPreferences]. */
    fun setTheme(theme: AppTheme) {
        currentTheme = theme
        prefs.edit().putString(PREF_KEY, theme.name).apply()
    }

    companion object {
        private const val PREF_KEY = "selected_theme"
    }
}
