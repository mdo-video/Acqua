package app.acqua

import java.util.Calendar

/** Context changes reminder opportunities, never medical fluid targets. */
object ContextRules {
    const val STANDARD = 0
    const val AUTO = 1
    const val WORK = 2
    const val REST = 3
    data class Window(val start: Int, val end: Int)
    fun mode(selection: Int, now: Long): Int {
        if (selection != AUTO) return selection.coerceIn(STANDARD, REST)
        val day = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.DAY_OF_WEEK)
        return if (day == Calendar.SATURDAY || day == Calendar.SUNDAY) REST else WORK
    }
    fun window(selection: Int, now: Long, normal: Window, work: Window, rest: Window): Window {
        val w = when (mode(selection, now)) { WORK -> work; REST -> rest; else -> normal }
        val start = w.start.coerceIn(5, 22)
        return Window(start, w.end.coerceIn(start + 1, 23))
    }
    fun blockedUntil(snooze: Long, exerciseUntil: Long): Long = maxOf(snooze, exerciseUntil)
    fun gap(base: Int, heatConfirmed: Boolean, currentForecast: Int?): Int {
        val normal = base.coerceIn(60, 180)
        // A forecast does not prove exposure. Only an explicit user choice can adjust the rhythm.
        return if (heatConfirmed) minOf(normal, if (currentForecast != null && currentForecast >= 30) 60 else 75) else normal
    }
}
