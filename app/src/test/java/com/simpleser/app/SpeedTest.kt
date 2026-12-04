package com.simpleser.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedTest {
    @Test
    fun cyclesThroughSpeeds() {
        val seen = generateSequence(1f) { nextSpeed(it) }.take(5).toList()
        assertEquals(listOf(1f, 1.25f, 1.5f, 2f, 1f), seen)
    }

    @Test
    fun removedSpeedsBecomeTwo() {
        assertEquals(2f, offeredSpeed(2.25f))
        assertEquals(2f, offeredSpeed(2.5f))
        assertEquals(1.5f, offeredSpeed(1.5f))
        assertEquals(1f, offeredSpeed(0.5f))
    }

    @Test
    fun formatsLikeSpanish() {
        assertEquals("x1", formatSpeed(1f))
        assertEquals("x1,25", formatSpeed(1.25f))
        assertEquals("x1,50", formatSpeed(1.5f))
        assertEquals("x2", formatSpeed(2f))
    }
}
