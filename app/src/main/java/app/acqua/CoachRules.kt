package app.acqua

/** Wellness planner only. These are conservative product limits, not clinical thresholds. */
object CoachRules {
    enum class State { DISABLED, OUTSIDE, COMPLETE, AHEAD, RECENT, LIMITED, STEADY, BEHIND }
    data class Plan(val state: State, val portionMl: Int = 0)
    fun plan(enabled: Boolean, allowed: Boolean, goal: Int, effective: Int, raw: Int,
             expected: Int, activeMinutes: Int, recentRaw: Int, minutesSinceDrink: Long): Plan {
        if (!enabled) return Plan(State.DISABLED)
        if (effective >= goal || raw >= goal) return Plan(State.COMPLETE)
        if (!allowed) return Plan(State.OUTSIDE)
        if (goal !in 1000..3000 || activeMinutes < 60) return Plan(State.LIMITED)
        if (recentRaw >= 200 || minutesSinceDrink < 60) return Plan(State.RECENT)
        if (effective >= expected + 100) return Plan(State.AHEAD)
        val slots = activeMinutes / 60
        val left = (goal - maxOf(effective, raw)).coerceAtLeast(0)
        val share = (left + slots - 1) / slots
        val portion = minOf(left, (share / 50 * 50).coerceIn(100, 200), 200 - recentRaw.coerceAtLeast(0))
        if (portion < 50) return Plan(State.LIMITED)
        return Plan(if (effective + 150 < expected) State.BEHIND else State.STEADY, portion)
    }
}
