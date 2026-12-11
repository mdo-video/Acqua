package app.acqua

/** A logging convention, not a measure of absorption or a medical recommendation.
 * NHS: all non-alcoholic drinks count toward fluid intake. Alcohol is tracked separately.
 * EFSA consumer guidance: approximately 1.5–2 L of water daily for general adults.
 * Food water and special requirements are not estimated by the app. */
object HydrationScience {
    const val DEFAULT_GOAL = 1750
    val referenceGoals = listOf(1500, 1750, 2000)
    fun countedMl(volume: Int, kind: Int): Int =
        if (kind in 0..3 || kind in 5..11) volume.coerceAtLeast(0) else 0
}

object HabitForecast {
    data class Estimate(val median: Int, val lower: Int, val upper: Int, val days: Int)
    private fun quantile(sorted: List<Int>, numerator: Int, denominator: Int): Int =
        sorted[(sorted.lastIndex * numerator / denominator).coerceIn(0, sorted.lastIndex)]
    /** Empirical range of comparable days with recorded data; not a confidence interval. */
    fun estimate(today: Int, remaining: List<Int>): Estimate? {
        if (remaining.size < 5) return null
        val s = remaining.map { it.coerceAtLeast(0) }.sorted()
        val base = today.coerceAtLeast(0)
        return Estimate(base + quantile(s, 1, 2), base + quantile(s, 1, 4), base + quantile(s, 3, 4), s.size)
    }
    fun portion(volumes: List<Int>): Int {
        if (volumes.size < 5) return 200
        val median = quantile(volumes.filter { it > 0 }.sorted().ifEmpty { listOf(200) }, 1, 2)
        return (median / 50 * 50).coerceIn(100, 200)
    }
}
