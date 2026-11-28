package com.panandafog.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherSearchTest {
    private val apps = listOf(
        LauncherApp("Apple Music", "example.applemusic", "Main"),
        LauncherApp("Music", "example.music", "Main"),
        LauncherApp("Music Player", "example.musicplayer", "Main"),
        LauncherApp("Почта", "example.mail", "Main"),
    )

    @Test
    fun blankQueryDoesNotExposeApps() {
        assertTrue(apps.matching("").isEmpty())
        assertTrue(apps.matching("  \t").isEmpty())
    }

    @Test
    fun searchTrimsInputAndRanksPrefixesBeforeOtherMatches() {
        assertEquals(
            listOf("Music", "Music Player", "Apple Music"),
            apps.matching(" MuSiC ").map { it.label },
        )
    }

    @Test
    fun searchMatchesLocalizedNamesCaseInsensitively() {
        assertEquals(listOf("Почта"), apps.matching("ПОЧ").map { it.label })
        assertTrue(apps.matching("Calendar").isEmpty())
    }
}
