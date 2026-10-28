package com.example.researchradar.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.example.researchradar.ResearchRadarApp

enum class ThemeMode { SYSTEM, LIGHT, DARK }

fun loadThemeMode(context: Context): ThemeMode = runCatching {
    ThemeMode.valueOf(
        context.getSharedPreferences(ResearchRadarApp.PREFS, Context.MODE_PRIVATE)
            .getString(ResearchRadarApp.KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!
    )
}.getOrDefault(ThemeMode.SYSTEM)

fun saveThemeMode(context: Context, mode: ThemeMode) {
    context.getSharedPreferences(ResearchRadarApp.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(ResearchRadarApp.KEY_THEME_MODE, mode.name)
        .apply()
}

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}
