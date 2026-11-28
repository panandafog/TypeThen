package com.panandafog.launcher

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
) {
    System("system", R.string.theme_mode_system),
    Light("light", R.string.theme_mode_light),
    Dark("dark", R.string.theme_mode_dark);

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}

internal enum class LauncherBackground(
    val id: String,
    @get:StringRes val label: Int,
) {
    None("none", R.string.background_none),
    Geometry("geometry", R.string.background_geometry),
    Topography("topography", R.string.background_topography),
    Clock("clock", R.string.background_clock),
}

internal enum class TopographyEffect(val id: String, @get:StringRes val label: Int) {
    Static("static", R.string.topography_static),
    Tilt("tilt", R.string.topography_tilt),
    Wave("wave", R.string.topography_wave),
}

internal enum class ClockStyle(val id: String, @get:StringRes val label: Int) {
    Display("display", R.string.clock_display),
    Card("card", R.string.clock_card),
    Dial("dial", R.string.clock_dial),
}

internal data class LauncherAppearance(
    val palette: LauncherPalette = LauncherPalette.Colorful,
    val mode: LauncherThemeMode = LauncherThemeMode.System,
    val background: LauncherBackground = LauncherBackground.Geometry,
    val geometryMotion: Boolean = false,
    val showIdleSearchInfo: Boolean = false,
    val topographyEffect: TopographyEffect = TopographyEffect.Static,
    val clockStyle: ClockStyle = ClockStyle.Display,
) {
    companion object {
        fun fromPreferences(
            paletteId: String?,
            modeId: String?,
            legacyMonochrome: Boolean,
            backgroundId: String? = null,
            geometryMotion: Boolean = false,
            showIdleSearchInfo: Boolean = false,
            topographyEffectId: String? = null,
            clockStyleId: String? = null,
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
            return LauncherAppearance(
                palette = palette,
                mode = mode,
                background = background,
                geometryMotion = geometryMotion,
                showIdleSearchInfo = showIdleSearchInfo,
                topographyEffect = TopographyEffect.entries.firstOrNull { it.id == topographyEffectId }
                    ?: TopographyEffect.Static,
                clockStyle = ClockStyle.entries.firstOrNull { it.id == clockStyleId } ?: ClockStyle.Display,
            )
        }
    }
}
