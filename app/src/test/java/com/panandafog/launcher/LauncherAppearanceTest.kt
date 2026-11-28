package com.panandafog.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherAppearanceTest {
    @Test
    fun allAppearanceChoicesCanBeRestoredIndependently() {
        for (palette in LauncherPalette.entries) {
            for (mode in LauncherThemeMode.entries) {
                for (background in LauncherBackground.entries) {
                    assertEquals(
                        LauncherAppearance(palette, mode, background),
                        LauncherAppearance.fromPreferences(
                            palette.id, mode.id, legacyMonochrome = false, backgroundId = background.id,
                        ),
                    )
                }
            }
        }
    }

    @Test
    fun existingMonochromePreferenceKeepsItsPalette() {
        val appearance = LauncherAppearance.fromPreferences(null, null, legacyMonochrome = true)

        assertEquals(
            LauncherAppearance(LauncherPalette.Monochrome, LauncherThemeMode.System, LauncherBackground.None),
            appearance,
        )
    }

    @Test
    fun existingAppearanceKeepsItsBackgroundWhenUpgrading() {
        for (palette in LauncherPalette.entries) {
            val appearance = LauncherAppearance.fromPreferences(palette.id, "dark", legacyMonochrome = false)
            val expected = if (palette.monochrome) LauncherBackground.None else LauncherBackground.Geometry

            assertEquals(expected, appearance.background)
        }
    }

    @Test
    fun geometryMotionIsRestoredIndependentlyOfTheSelectedBackground() {
        for (background in LauncherBackground.entries) {
            val enabled = LauncherAppearance.fromPreferences(
                "monochrome", "dark", legacyMonochrome = false, backgroundId = background.id,
                geometryMotion = true,
            )

            assertEquals(LauncherAppearance(LauncherPalette.Monochrome, LauncherThemeMode.Dark, background, true), enabled)
        }
    }

    @Test
    fun idleSearchInfoIsOptInForExistingPreferences() {
        val existing = LauncherAppearance.fromPreferences(null, null, legacyMonochrome = false)
        val enabled = LauncherAppearance.fromPreferences(
            null, null, legacyMonochrome = false, showIdleSearchInfo = true,
        )

        assertFalse(existing.showIdleSearchInfo)
        assertTrue(enabled.showIdleSearchInfo)
    }

    @Test
    fun clockStyleAndTopographyEffectAreRestoredIndependently() {
        for (clockStyle in ClockStyle.entries) {
            for (effect in TopographyEffect.entries) {
                val appearance = LauncherAppearance.fromPreferences(
                    paletteId = null,
                    modeId = null,
                    legacyMonochrome = false,
                    backgroundId = "clock",
                    topographyEffectId = effect.id,
                    clockStyleId = clockStyle.id,
                )
                assertEquals(LauncherBackground.Clock, appearance.background)
                assertEquals(clockStyle, appearance.clockStyle)
                assertEquals(effect, appearance.topographyEffect)
            }
        }
    }

    @Test
    fun olderPreferencesKeepTopographyStaticAndDefaultToDisplayClock() {
        val appearance = LauncherAppearance.fromPreferences(
            null, null, legacyMonochrome = false, backgroundId = "topography",
        )

        assertEquals(LauncherBackground.Topography, appearance.background)
        assertEquals(TopographyEffect.Static, appearance.topographyEffect)
        assertEquals(ClockStyle.Display, appearance.clockStyle)
    }

    @Test
    fun explicitPaletteAndModeTakePrecedenceOverLegacyPreference() {
        val appearance = LauncherAppearance.fromPreferences("colorful", "dark", legacyMonochrome = true)

        assertEquals(LauncherAppearance(LauncherPalette.Colorful, LauncherThemeMode.Dark), appearance)
    }

    @Test
    fun launcherThemeModeResolvesAgainstSystemTheme() {
        for (systemDark in listOf(false, true)) {
            assertEquals(systemDark, LauncherThemeMode.System.isDark(systemDark))
            assertFalse(LauncherThemeMode.Light.isDark(systemDark))
            assertTrue(LauncherThemeMode.Dark.isDark(systemDark))
        }
    }

    @Test
    fun unknownPaletteFallsBackWithoutResettingTheMode() {
        val appearance = LauncherAppearance.fromPreferences("future_palette", "light", legacyMonochrome = false)

        assertEquals(LauncherAppearance(LauncherPalette.Colorful, LauncherThemeMode.Light), appearance)
    }
}
