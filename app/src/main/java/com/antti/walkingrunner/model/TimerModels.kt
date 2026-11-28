package com.antti.walkingrunner.model

import java.util.Locale

/** The phase the workout is currently in. */
enum class Phase {
    /** No workout running. */
    IDLE,

    /** Running interval. */
    RUN,

    /** Walking interval. */
    WALK,

    /** Workout finished (all cycles completed). */
    FINISHED
}

/** Snapshot of the interval engine, published to the UI. */
data class TimerState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val phase: Phase = Phase.IDLE,
    val remainingMs: Long = 0L,
    val phaseTotalMs: Long = 0L,
    val cycle: Int = 0,
    /** Number of planned cycles; 0 means unlimited. */
    val totalCycles: Int = 0
)

/** Formats a duration as m:ss or mm:ss (rounded up to the next full second). */
fun formatMmSs(ms: Long): String {
    val totalSeconds = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
