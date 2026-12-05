package app.acqua

import java.util.Calendar

/** Local calendar times, including daylight-saving changes. */
object ReminderClock {
    fun atHour(now: Long, hour: Int, dayOffset: Int = 0): Long = Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, dayOffset)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun allowed(now: Long, start: Int, end: Int, quiet: Boolean, qFrom: Int, qTo: Int): Boolean =
        now >= atHour(now, start) && now < atHour(now, end) &&
            (!quiet || now < atHour(now, qFrom) || now >= atHour(now, qTo))

    /** Time elapsed in the active window, excluding the quiet interval. */
    fun activeMillis(from: Long, to: Long, quiet: Boolean, qFrom: Long, qTo: Long): Long {
        val span = (to - from).coerceAtLeast(0L)
        val excluded = if (quiet) (minOf(to, qTo) - maxOf(from, qFrom)).coerceAtLeast(0L) else 0L
        return (span - excluded).coerceAtLeast(0L)
    }

    fun nextAllowedStart(now: Long, start: Int, end: Int, quiet: Boolean, qFrom: Int, qTo: Int): Long {
        val hour = if (quiet && start in qFrom until qTo && qTo < end) qTo else start
        // If the entire reminder window is quiet, workers recheck without posting.
        return atHour(now, hour, 1)
    }
}
