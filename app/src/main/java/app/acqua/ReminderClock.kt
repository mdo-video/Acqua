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

    fun nextAllowedStart(now: Long, start: Int, end: Int, quiet: Boolean, qFrom: Int, qTo: Int): Long {
        val hour = if (quiet && start in qFrom until qTo && qTo < end) qTo else start
        // If the entire reminder window is quiet, workers recheck without posting.
        return atHour(now, hour, 1)
    }
}
