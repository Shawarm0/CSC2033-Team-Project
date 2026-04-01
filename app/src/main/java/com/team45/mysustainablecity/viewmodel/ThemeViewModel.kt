package com.team45.mysustainablecity.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue


enum class AppTheme {
    SUSTAINABLE,
    BLUE,
    DARK
}


class ThemeViewModel : ViewModel() {
    var currentTheme by mutableStateOf(AppTheme.SUSTAINABLE)
        private set

    fun setTheme(theme: AppTheme) {
        currentTheme = theme
    }
}