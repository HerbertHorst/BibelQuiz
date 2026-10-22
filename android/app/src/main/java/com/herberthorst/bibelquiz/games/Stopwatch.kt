package com.herberthorst.bibelquiz.games

/**
 * Stoppuhr für die Lernspiele (nur sichtbar, wenn Punkte/Fehler eingeschaltet sind).
 * Startet beim ersten Zug und pausiert, solange das Spiel nicht im Vordergrund ist.
 */
data class Stopwatch(val base: Long = 0, val since: Long? = null, val started: Boolean = false) {
    val running: Boolean get() = since != null

    fun elapsed(now: Long): Long = base + (since?.let { now - it } ?: 0L)
    fun start(now: Long): Stopwatch = if (since != null) this else copy(since = now, started = true)
    fun pause(now: Long): Stopwatch = if (since == null) this else copy(base = elapsed(now), since = null)
}

/** Zeit als "m:ss". */
fun formatDuration(millis: Long): String {
    val seconds = millis / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

internal val monotonicClock: () -> Long = { System.nanoTime() / 1_000_000 }
