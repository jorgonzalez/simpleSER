package com.simpleser.app

import org.junit.Assert.assertEquals
import org.junit.Test

class EpisodesProviderTest {
    @Test
    fun titleBecomesASafeFileName() {
        assertEquals(
            "Las noticias de la SER, 07 00 (06 12 2026).mp3",
            EpisodesProvider.displayName("Las noticias de la SER, 07:00 (06/12/2026)"),
        )
        assertEquals("a b.mp3", EpisodesProvider.displayName("  a \\ * ?\"<>| b \n"))
    }

    @Test
    fun emptyOrLongTitles() {
        assertEquals("episodio.mp3", EpisodesProvider.displayName("/:*"))
        assertEquals(120 + 4, EpisodesProvider.displayName("x".repeat(300)).length)
    }
}
