package com.simpleser.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.file.Files

class FeedCacheTest {
    private val feed = Feed(
        "https://example.com/show.jpg",
        listOf(
            Episode("guid-1", "Hora 25 (02/12/2026) - Programa completo", "https://example.com/1.mp3",
                1_764_700_000_000L, 7200L, "https://example.com/1.jpg"),
            Episode("https://example.com/2.mp3", "Sin fecha \"ni\" duración", "https://example.com/2.mp3",
                null, null, null),
        ),
    )

    @Test
    fun roundTrips() {
        assertEquals(feed, FeedCache.decode(FeedCache.encode(feed)))
        assertEquals(Feed(null, emptyList()), FeedCache.decode(FeedCache.encode(Feed(null, emptyList()))))
    }

    @Test
    fun savesAndLoadsFiles() {
        val dir = Files.createTempDirectory("feeds").toFile()
        try {
            val cache = FeedCache(dir)
            assertNull(cache.load("hora_25"))
            cache.save("hora_25", feed)
            assertEquals(feed, cache.load("hora_25"))
            dir.resolve("hora_25.json").writeText("not json")
            assertNull(cache.load("hora_25"))
        } finally {
            dir.deleteRecursively()
        }
    }
}
