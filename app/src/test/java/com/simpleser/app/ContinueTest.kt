package com.simpleser.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ContinueTest {
    // As shown in the app: newest first.
    private val list = listOf("e5", "e4", "e3", "e2", "e1").map { Episode(it, it, "https://x/$it.mp3", null, null, null) }
    private fun queue(start: String, mode: ContinueMode, done: Set<String> = emptySet()) =
        playQueue(list, start, mode) { it in done }.map { it.id }

    @Test
    fun offPlaysOnlyThatEpisode() = assertEquals(listOf("e3"), queue("e3", ContinueMode.OFF))

    @Test
    fun olderGoesDownTheList() = assertEquals(listOf("e3", "e2", "e1"), queue("e3", ContinueMode.OLDER))

    @Test
    fun newerGoesUpTheList() = assertEquals(listOf("e3", "e4", "e5"), queue("e3", ContinueMode.NEWER))

    @Test
    fun skipsFinishedOnes() =
        assertEquals(listOf("e3", "e1"), queue("e3", ContinueMode.OLDER, done = setOf("e4", "e2")))

    // Listening again to a finished episode: the finished ones after it play too, otherwise
    // playback stops after one episode when the user heard the whole run before.
    @Test
    fun listeningAgainKeepsFinishedOnes() {
        val done = setOf("e5", "e4", "e3", "e2", "e1")
        assertEquals(listOf("e3", "e2", "e1"), queue("e3", ContinueMode.OLDER, done))
        assertEquals(listOf("e3", "e4", "e5"), queue("e3", ContinueMode.NEWER, done))
    }

    @Test
    fun atTheEndThereIsNothingMore() {
        assertEquals(listOf("e1"), queue("e1", ContinueMode.OLDER))
        assertEquals(listOf("e5"), queue("e5", ContinueMode.NEWER))
    }

    @Test
    fun unknownStartGivesNothing() = assertEquals(emptyList<String>(), queue("nope", ContinueMode.OLDER))

    @Test
    fun keysRoundTrip() {
        ContinueMode.entries.forEach { assertEquals(it, ContinueMode.fromKey(it.key)) }
        assertEquals(ContinueMode.OFF, ContinueMode.fromKey(null))
    }
}
