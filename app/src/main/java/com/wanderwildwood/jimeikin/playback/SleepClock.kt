package com.wanderwildwood.jimeikin.playback

/**
 * A sleep timer's arithmetic: what to show, how loud to be, and when to look again.
 *
 * The label says whole minutes and changes once a minute, because on this screen every change
 * is a redraw you can see. The last [fadeMs] bring the sound down step by step to nothing, so
 * the end is a fade rather than a cut, and then the player pauses. Times are the phone's
 * elapsed clock, which does not jump when the time of day is changed.
 */
class SleepClock(val endsAt: Long, private val fadeMs: Long = FADE_MS) {

    fun remaining(now: Long): Long = (endsAt - now).coerceAtLeast(0L)

    fun isDone(now: Long): Boolean = now >= endsAt

    /** Whole minutes left, rounded up: 42 min shows until the moment it is 41. */
    fun minutesLeft(now: Long): Int = ((remaining(now) + MINUTE_MS - 1) / MINUTE_MS).toInt()

    /** Full volume until the fade, then down in a straight line to silence at the end. */
    fun volumeAt(now: Long): Float {
        val left = remaining(now)
        if (left >= fadeMs) return 1f
        return (left.toFloat() / fadeMs).coerceIn(0f, 1f)
    }

    /**
     * How long until something changes: the minute on the label, the start of the fade, a step
     * of the fade, or the end.
     */
    fun nextTickIn(now: Long): Long {
        val left = remaining(now)
        if (left <= 0L) return 0L
        if (left <= fadeMs) return minOf(FADE_STEP_MS, left)
        val toMinute = (left % MINUTE_MS).let { if (it == 0L) MINUTE_MS else it }
        return minOf(toMinute, left - fadeMs)
    }

    companion object {
        const val MINUTE_MS = 60_000L
        const val FADE_MS = 10_000L
        const val FADE_STEP_MS = 500L

        /** What the timer offers, in minutes. */
        val CHOICES = listOf(30, 60, 90)
    }
}
