package com.panandafog.launcher

import android.app.UiModeManager
import androidx.annotation.StringRes

internal enum class LauncherPalette(
    val id: String,
    @get:StringRes val label: Int,
    val monochrome: Boolean = false,
) {
    Colorful("colorful", R.string.palette_colorful),
    Ocean("ocean", R.string.palette_ocean),
    Forest("forest", R.string.palette_forest),
    Sunset("sunset", R.string.palette_sunset),
    Monochrome("monochrome", R.string.palette_monochrome, monochrome = true),
}

internal enum class LauncherThemeMode(
    val id: String,
    @get:StringRes val label: Int,
    val androidMode: Int,
) {
    // For an app-local night mode, AUTO clears the forced configuration.
    System("system", R.string.theme_mode_system, UiModeManager.MODE_NIGHT_AUTO),
    Light("light", R.string.theme_mode_light, UiModeManager.MODE_NIGHT_NO),
    Dark("dark", R.string.theme_mode_dark, UiModeManager.MODE_NIGHT_YES),
}

internal data class LauncherAppearance(
    val palette: LauncherPalette = LauncherPalette.Colorful,
    val mode: LauncherThemeMode = LauncherThemeMode.System,
) {
    companion object {
        fun fromPreferences(
            paletteId: String?,
            modeId: String?,
            legacyMonochrome: Boolean,
        ): LauncherAppearance {
            val palette = LauncherPalette.entries.firstOrNull { it.id == paletteId }
                ?: if (paletteId == null && legacyMonochrome) {
                    LauncherPalette.Monochrome
                } else {
                    LauncherPalette.Colorful
                }
            val mode = LauncherThemeMode.entries.firstOrNull { it.id == modeId }
                ?: LauncherThemeMode.System
            return LauncherAppearance(palette, mode)
        }
    }
}
