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

internal enum class LauncherBackground(
    val id: String,
    @get:StringRes val label: Int,
) {
    None("none", R.string.background_none),
    Geometry("geometry", R.string.background_geometry),
}

internal data class LauncherAppearance(
    val palette: LauncherPalette = LauncherPalette.Colorful,
    val mode: LauncherThemeMode = LauncherThemeMode.System,
    val background: LauncherBackground = LauncherBackground.Geometry,
    val geometryMotion: Boolean = false,
    val showIdleSearchInfo: Boolean = false,
) {
    companion object {
        fun fromPreferences(
            paletteId: String?,
            modeId: String?,
            legacyMonochrome: Boolean,
            backgroundId: String? = null,
            geometryMotion: Boolean = false,
            showIdleSearchInfo: Boolean = false,
        ): LauncherAppearance {
            val palette = LauncherPalette.entries.firstOrNull { it.id == paletteId }
                ?: if (paletteId == null && legacyMonochrome) {
                    LauncherPalette.Monochrome
                } else {
                    LauncherPalette.Colorful
                }
            val mode = LauncherThemeMode.entries.firstOrNull { it.id == modeId }
                ?: LauncherThemeMode.System
            val background = LauncherBackground.entries.firstOrNull { it.id == backgroundId }
                ?: if (palette.monochrome) LauncherBackground.None else LauncherBackground.Geometry
            return LauncherAppearance(palette, mode, background, geometryMotion, showIdleSearchInfo)
        }
    }
}
