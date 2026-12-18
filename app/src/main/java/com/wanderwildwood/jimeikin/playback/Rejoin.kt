package com.wanderwildwood.jimeikin.playback

import androidx.media3.common.PlaybackException

/**
 * When a station that was playing loses its stream, and whether to try it again.
 *
 * A train through a cutting, a lift, the Wi-Fi handing over to the mobile network: a live
 * station drops for a few seconds and the listener did nothing wrong. Before this the drop
 * was a message and silence until play was pressed again. Now the station is asked for again,
 * quietly, at widening gaps for about two minutes, and only after that is the message shown.
 *
 * Only a failure of the network counts. A station that answers "not found" or sends something
 * that is not sound will not get better by being asked again, and is said at once as before.
 * Songs are never retried here: a file that fails, fails for a reason a retry does not fix.
 *
 * Kept apart from the player so the schedule can be tested without one.
 */
class RejoinBudget(
    private val gapsMs: List<Long> = GAPS_MS,
    /** How long a station must have played for its next drop to start a fresh two minutes. */
    private val steadyMs: Long = STEADY_MS,
) {
    private var attempt = 0
    private var playingSince: Long? = null

    /**
     * A drop at [now]: how long to wait before asking for the station again, or null when the
     * two minutes are spent. A station that had been playing steadily starts over; one that
     * came back for a moment and fell again carries on where it was, so a stream that flickers
     * still runs out in about two minutes rather than retrying for ever.
     */
    fun next(now: Long): Long? {
        val since = playingSince
        if (since != null && now - since >= steadyMs) attempt = 0
        playingSince = null
        val gap = gapsMs.getOrNull(attempt) ?: return null
        attempt++
        return gap
    }

    /** The station is sounding again. */
    fun playing(now: Long) {
        if (playingSince == null) playingSince = now
    }

    /** Another station, or the listener's own pause: whatever comes next starts afresh. */
    fun reset() {
        attempt = 0
        playingSince = null
    }

    val attempts: Int get() = attempt

    companion object {
        /** 2, 4, 8, 15, then 30 s three times: just under two minutes in all. */
        val GAPS_MS = listOf(2_000L, 4_000L, 8_000L, 15_000L, 30_000L, 30_000L, 30_000L)

        const val STEADY_MS = 30_000L

        /**
         * How long after giving up a returning network still brings the station back. Longer,
         * and a phone that found Wi-Fi again the next morning would start talking on its own.
         */
        const val NETWORK_BACK_WINDOW_MS = 10 * 60_000L

        /** Whether a player error is the network's, and so worth asking again. */
        fun countsAsDrop(errorCode: Int, httpStatus: Int?): Boolean = when (errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW,
            PlaybackException.ERROR_CODE_TIMEOUT -> true
            // A server that is busy or briefly down says so with these; anything else it
            // answers (gone, forbidden, not found) is its last word.
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                httpStatus != null && (httpStatus == 408 || httpStatus == 429 || httpStatus in 500..599)
            else -> false
        }

        /** Whether the network coming back at [now] should bring back a station given up on at [gaveUpAt]. */
        fun rejoinOnNetwork(now: Long, gaveUpAt: Long?): Boolean =
            gaveUpAt != null && now >= gaveUpAt && now - gaveUpAt <= NETWORK_BACK_WINDOW_MS
    }
}
