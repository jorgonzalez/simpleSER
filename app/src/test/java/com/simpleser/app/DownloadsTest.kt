package com.simpleser.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadsTest {
    private val day = 24 * 60 * 60 * 1000L

    @Test
    fun expiresAfterKeepDays() {
        val done = 1_000_000_000_000L
        assertFalse(Downloads.isExpired(done, done + 5 * day - 1, keepDays = 5))
        assertTrue(Downloads.isExpired(done, done + 5 * day, keepDays = 5))
        assertTrue(Downloads.isExpired(done, done + 2 * day, keepDays = 1))
    }

    @Test
    fun fileNamesAreStableAndSafe() {
        val name = Downloads.fileName("https://example.com/a b?c=1")
        assertEquals(name, Downloads.fileName("https://example.com/a b?c=1"))
        assertTrue(name.matches(Regex("[0-9a-f]{40}\\.mp3")))
    }

    @Test
    fun keepChoices() {
        assertEquals(listOf(1, 3, 5, 7, 14, 30), Downloads.KEEP_DAYS)
        assertFalse(Downloads.isExpired(0L, 30 * day - 1, keepDays = 30))
        assertTrue(Downloads.isExpired(0L, 30 * day, keepDays = 30))
    }

    @Test
    fun defaultKeepIsOneOfTheChoices() {
        assertTrue(Downloads.DEFAULT_KEEP_DAYS in Downloads.KEEP_DAYS)
    }
}
