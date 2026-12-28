package com.example.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Auto / System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ColorPalette(
    val title: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val lightBg: Color,
    val darkBg: Color
) {
    AMBER(
        title = "Amber Gold",
        primaryColor = Color(0xFFD97706),
        secondaryColor = Color(0xFFB45309),
        lightBg = Color(0xFFFAF8F5),
        darkBg = Color(0xFF0F141C)
    ),
    EMERALD(
        title = "Emerald Scribe",
        primaryColor = Color(0xFF059669),
        secondaryColor = Color(0xFF047857),
        lightBg = Color(0xFFF4FAF6),
        darkBg = Color(0xFF0C1814)
    ),
    OCEAN(
        title = "Ocean Indigo",
        primaryColor = Color(0xFF2563EB),
        secondaryColor = Color(0xFF1D4ED8),
        lightBg = Color(0xFFF5F8FF),
        darkBg = Color(0xFF0D1527)
    ),
    ROSE(
        title = "Rose Crimson",
        primaryColor = Color(0xFFE11D48),
        secondaryColor = Color(0xFFBE123C),
        lightBg = Color(0xFFFFF5F7),
        darkBg = Color(0xFF1F0B12)
    ),
    VIOLET(
        title = "Cyber Violet",
        primaryColor = Color(0xFF7C3AED),
        secondaryColor = Color(0xFF6D28D9),
        lightBg = Color(0xFFF9F5FF),
        darkBg = Color(0xFF140D24)
    ),
    CORAL(
        title = "Sunset Coral",
        primaryColor = Color(0xFFEA580C),
        secondaryColor = Color(0xFFC2410C),
        lightBg = Color(0xFFFFF7F2),
        darkBg = Color(0xFF1C110C)
    )
}

object ThemeManager {
    private const val PREFS_NAME = "transcription_theme_prefs"
    private const val KEY_THEME_MODE = "key_theme_mode"
    private const val KEY_COLOR_PALETTE = "key_color_palette"

    private lateinit var prefs: SharedPreferences

    private val _themeMode = MutableStateFlow(ThemeMode.DARK)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _colorPalette = MutableStateFlow(ColorPalette.AMBER)
    val colorPalette: StateFlow<ColorPalette> = _colorPalette.asStateFlow()

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedModeStr = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        val savedMode = try {
            ThemeMode.valueOf(savedModeStr ?: ThemeMode.DARK.name)
        } catch (_: Exception) {
            ThemeMode.DARK
        }
        _themeMode.value = savedMode

        val savedPaletteStr = prefs.getString(KEY_COLOR_PALETTE, ColorPalette.AMBER.name)
        val savedPalette = try {
            ColorPalette.valueOf(savedPaletteStr ?: ColorPalette.AMBER.name)
        } catch (_: Exception) {
            ColorPalette.AMBER
        }
        _colorPalette.value = savedPalette
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        }
    }

    fun setColorPalette(palette: ColorPalette) {
        _colorPalette.value = palette
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_COLOR_PALETTE, palette.name).apply()
        }
    }

    fun getColorScheme(dark: Boolean, palette: ColorPalette): ColorScheme {
        return if (dark) {
            darkColorScheme(
                primary = palette.primaryColor,
                onPrimary = Color(0xFF0F172A),
                primaryContainer = palette.secondaryColor.copy(alpha = 0.35f),
                onPrimaryContainer = Color(0xFFF8FAFC),
                secondary = palette.secondaryColor,
                onSecondary = Color.White,
                background = palette.darkBg,
                onBackground = Color(0xFFF1F5F9),
                surface = Color(0xFF151C2C),
                onSurface = Color(0xFFF8FAFC),
                surfaceVariant = Color(0xFF1E283D),
                onSurfaceVariant = Color(0xFF94A3B8)
            )
        } else {
            lightColorScheme(
                primary = palette.primaryColor,
                onPrimary = Color.White,
                primaryContainer = palette.primaryColor.copy(alpha = 0.15f),
                onPrimaryContainer = palette.secondaryColor,
                secondary = palette.secondaryColor,
                onSecondary = Color.White,
                background = palette.lightBg,
                onBackground = Color(0xFF0F172A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0F172A),
                surfaceVariant = Color(0xFFF1F5F9),
                onSurfaceVariant = Color(0xFF64748B)
            )
        }
    }
}
