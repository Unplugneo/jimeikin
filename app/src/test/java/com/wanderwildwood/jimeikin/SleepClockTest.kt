package com.wanderwildwood.jimeikin

import com.wanderwildwood.jimeikin.playback.SleepClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepClockTest {
    private val minute = SleepClock.MINUTE_MS

    @Test
    fun theLabelRoundsUpToWholeMinutes() {
        val clock = SleepClock(endsAt = 30 * minute)
        assertEquals(30, clock.minutesLeft(0L))
        assertEquals(30, clock.minutesLeft(1L))
        assertEquals(29, clock.minutesLeft(minute))
        assertEquals(1, clock.minutesLeft(30 * minute - 1))
        assertEquals(0, clock.minutesLeft(30 * minute))
        assertEquals(0, clock.minutesLeft(31 * minute))
    }

    @Test
    fun theLabelIsLookedAtOnceAMinuteUntilTheFade() {
        val clock = SleepClock(endsAt = 30 * minute)
        assertEquals(minute, clock.nextTickIn(0L))
        assertEquals(minute - 5_000L, clock.nextTickIn(5_000L))
        // The last minute: next stop is the start of the fade, not the minute.
        val lastMinute = 29 * minute
        assertEquals(minute - SleepClock.FADE_MS, clock.nextTickIn(lastMinute))
    }

    @Test
    fun theLabelChangesAtMostOnceAMinute() {
        val clock = SleepClock(endsAt = 90 * minute)
        var now = 0L
        var shown = clock.minutesLeft(now)
        var changes = 0
        var lastChange = 0L
        while (!clock.isDone(now)) {
            now += clock.nextTickIn(now)
            val label = clock.minutesLeft(now)
            if (label != shown) {
                if (changes > 0) assertTrue(now - lastChange >= minute)
                changes++
                lastChange = now
                shown = label
            }
        }
        assertEquals(90, changes)
    }

    @Test
    fun theSoundFadesOverTheLastTenSeconds() {
        val end = 60 * minute
        val clock = SleepClock(endsAt = end)
        assertEquals(1f, clock.volumeAt(0L), 0f)
        assertEquals(1f, clock.volumeAt(end - SleepClock.FADE_MS), 0f)
        assertEquals(0.5f, clock.volumeAt(end - SleepClock.FADE_MS / 2), 0.001f)
        assertEquals(0f, clock.volumeAt(end), 0f)
        assertEquals(SleepClock.FADE_STEP_MS, clock.nextTickIn(end - 3_000L))
        assertEquals(200L, clock.nextTickIn(end - 200L))
    }

    @Test
    fun itEndsWhenItSaysItEnds() {
        val clock = SleepClock(endsAt = 1_000L)
        assertFalse(clock.isDone(999L))
        assertTrue(clock.isDone(1_000L))
        assertEquals(0L, clock.nextTickIn(1_000L))
    }
}
