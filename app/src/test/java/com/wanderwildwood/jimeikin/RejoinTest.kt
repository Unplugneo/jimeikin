package com.wanderwildwood.jimeikin

import androidx.media3.common.PlaybackException
import com.wanderwildwood.jimeikin.playback.RejoinBudget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RejoinTest {

    @Test
    fun aDropIsAskedAgainAtWideningGapsForAboutTwoMinutes() {
        val budget = RejoinBudget()
        val gaps = generateSequence { budget.next(0L) }.toList()
        assertEquals(listOf(2_000L, 4_000L, 8_000L, 15_000L, 30_000L, 30_000L, 30_000L), gaps)
        assertTrue(gaps.sum() in 100_000L..130_000L)
        assertNull(budget.next(0L))
    }

    @Test
    fun aStationThatPlayedSteadilyStartsAFreshTwoMinutes() {
        val budget = RejoinBudget()
        repeat(5) { budget.next(0L) }
        budget.playing(60_000L)
        assertEquals(2_000L, budget.next(60_000L + RejoinBudget.STEADY_MS))
    }

    @Test
    fun aStreamThatFlickersStillRunsOut() {
        val budget = RejoinBudget()
        var now = 0L
        var asked = 0
        while (true) {
            val gap = budget.next(now) ?: break
            now += gap
            budget.playing(now)
            now += 1_000L
            asked++
            assertTrue("never gives up", asked < 50)
        }
        assertEquals(RejoinBudget.GAPS_MS.size, asked)
    }

    @Test
    fun resetStartsOver() {
        val budget = RejoinBudget()
        repeat(7) { budget.next(0L) }
        budget.reset()
        assertEquals(2_000L, budget.next(0L))
    }

    @Test
    fun onlyTheNetworksFailuresCount() {
        assertTrue(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, null))
        assertTrue(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, null))
        assertTrue(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_UNSPECIFIED, null))
        assertTrue(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 503))
        assertTrue(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 429))
        assertFalse(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 404))
        assertFalse(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 403))
        assertFalse(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, null))
        assertFalse(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED, null))
        assertFalse(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND, null))
        assertFalse(RejoinBudget.countsAsDrop(PlaybackException.ERROR_CODE_DECODING_FAILED, null))
    }

    @Test
    fun theNetworkComingBackRejoinsOnlyALateDrop() {
        assertFalse(RejoinBudget.rejoinOnNetwork(1_000L, null))
        assertTrue(RejoinBudget.rejoinOnNetwork(60_000L, 0L))
        assertTrue(RejoinBudget.rejoinOnNetwork(RejoinBudget.NETWORK_BACK_WINDOW_MS, 0L))
        assertFalse(RejoinBudget.rejoinOnNetwork(RejoinBudget.NETWORK_BACK_WINDOW_MS + 1, 0L))
    }
}
