package com.panandafog.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherAppearanceTest {
    @Test
    fun existingMonochromePreferenceKeepsItsPalette() {
        val appearance = LauncherAppearance.fromPreferences(null, null, legacyMonochrome = true)

        assertEquals(LauncherAppearance(LauncherPalette.Monochrome, LauncherThemeMode.System), appearance)
    }

    @Test
    fun explicitPaletteAndModeTakePrecedenceOverLegacyPreference() {
        val appearance = LauncherAppearance.fromPreferences("colorful", "dark", legacyMonochrome = true)

        assertEquals(LauncherAppearance(LauncherPalette.Colorful, LauncherThemeMode.Dark), appearance)
    }

    @Test
    fun unknownPaletteFallsBackWithoutResettingTheMode() {
        val appearance = LauncherAppearance.fromPreferences("future_palette", "light", legacyMonochrome = false)

        assertEquals(LauncherAppearance(LauncherPalette.Colorful, LauncherThemeMode.Light), appearance)
    }
}
