package app.acqua

/** A rolling schedule for registered drinks, not a medical assessment.
 * 200 ml per suggestion, 60 min minimum spacing and a one-hour wind-down
 * are product constraints, not clinical thresholds or guaranteed safe amounts. */
object CoachPlanner {
    const val MIN = 60_000L
    data class Slot(val at: Long, val ml: Int)
    data class Schedule(val slots: List<Slot> = emptyList(), val unscheduledMl: Int = 0, val gapMinutes: Int = 75)
    fun build(enabled: Boolean, goal: Int, effective: Int, raw: Int,
              now: Long, start: Long, end: Long, quiet: Boolean, qFrom: Long, qTo: Long,
              snoozeUntil: Long, lastDrink: Long, lastReminder: Long,
              preferredGap: Int, preferredPortion: Int = 200): Schedule {
        val done = maxOf(0, effective, raw)
        val left = (goal - done).coerceAtLeast(0)
        val gap = preferredGap.coerceIn(60, 180)
        if (!enabled || goal !in 1000..3000 || left < 50 || now >= end)
            return Schedule(unscheduledMl = left, gapMinutes = gap)
        val span = ReminderClock.activeMillis(start, end, quiet, qFrom, qTo)
        if (span < 60 * MIN) return Schedule(unscheduledMl = left, gapMinutes = gap)
        val elapsed = ReminderClock.activeMillis(start, minOf(now, end), quiet, qFrom, qTo)
        val expected = (goal * elapsed.toDouble() / span).toInt()
        // A deficit can shorten a preferred interval, but never below one hour.
        val activeGap = if (done + 150 < expected) minOf(gap, 75) else gap
        val portionCap = if (done + 150 < expected) 200 else preferredPortion.coerceIn(100, 200)
        val step = activeGap * MIN
        var t = maxOf(now, start, snoozeUntil, maxOf(lastDrink, lastReminder) + step)
        val candidates = mutableListOf<Long>()
        while (t <= end - 60 * MIN && candidates.size < 24) {
            if (quiet && t in qFrom until qTo) t = qTo
            if (t > end - 60 * MIN) break
            candidates.add(t)
            t += step
        }
        var rest = left
        var projected = done
        val slots = mutableListOf<Slot>()
        candidates.forEachIndexed { index, at ->
            if (rest < 50) return@forEachIndexed
            val atExpected = (goal * ReminderClock.activeMillis(start, at, quiet, qFrom, qTo).toDouble() / span).toInt()
            if (projected >= atExpected + 100) return@forEachIndexed
            val count = candidates.size - index
            val share = (rest + count - 1) / count
            val portion = minOf(rest, (share / 50 * 50).coerceIn(50, portionCap))
            if (portion < 50) return@forEachIndexed
            slots.add(Slot(at, portion))
            rest -= portion
            projected += portion
        }
        return Schedule(slots, rest, activeGap)
    }
}
