package app.acqua

object AnalyticsRules {
    /** Integer shares with largest remainder allocation. */
    fun percentShares(volumes: List<Int>): List<Int> {
        val safe = volumes.map { it.coerceAtLeast(0).toLong() }
        val total = safe.sum()
        if (total == 0L) return volumes.map { 0 }
        val shares = safe.map { (it * 100 / total).toInt() }.toMutableList()
        safe.indices.sortedByDescending { safe[it] * 100 % total }
            .take(100 - shares.sum()).forEach { shares[it]++ }
        return shares
    }

    data class Day(val ml: Int, val logs: Int)
    data class Summary(val days: Int, val recordedDays: Int, val total: Int, val dailyMean: Int)
    fun summary(days: List<Day>): Summary = Summary(days.size, days.count { it.logs > 0 },
        days.sumOf { it.ml }, if(days.isEmpty()) 0 else days.sumOf { it.ml } / days.size)
    fun change(current: Summary, previous: Summary): Int? =
        if (current.days != previous.days || previous.dailyMean <= 0 || current.recordedDays == 0 || previous.recordedDays == 0) null
        else ((current.dailyMean - previous.dailyMean).toLong() * 100 / previous.dailyMean).toInt()
    data class Rhythm(val block: Int, val share: Int, val volume: Int)
    /** Four six-hour windows: 00–06, 06–12, 12–18, 18–24. */
    fun rhythm(bins: List<Int>): Rhythm? {
        if (bins.size != 8 || bins.any { it < 0 } || bins.all { it == 0 }) return null
        val blocks = bins.chunked(2).map { it.sum() }
        val index = blocks.indices.maxByOrNull { blocks[it] } ?: return null
        return Rhythm(index, percentShares(blocks)[index], blocks[index])
    }

    /** Avoid interpreting a trend when days have missing logs in either period. */
    fun completeTrend(current: Summary, previous: Summary): Int? =
        if (current.days <= 0 || current.recordedDays != current.days || previous.recordedDays != previous.days)
            null else change(current, previous)

    fun band(hour: Int): Int = hour.coerceIn(0,23) / 3
}
