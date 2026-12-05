package app.acqua

import java.util.Calendar

object CoachHabits {
    data class Pattern(val days: Int, val morning: Int, val afternoon: Int, val evening: Int, val gap: Int)
    private fun weekend(ts: Long): Boolean {
        val d = Calendar.getInstance().apply { timeInMillis = ts }.get(Calendar.DAY_OF_WEEK)
        return d == Calendar.SATURDAY || d == Calendar.SUNDAY
    }
    fun pattern(m: Model, now: Long): Pattern {
        val end = startOfDay(now)
        val cutoff = Calendar.getInstance().apply { timeInMillis = end; add(Calendar.DAY_OF_YEAR, -28) }.timeInMillis
        val grouped = m.entries.filter { it.ts in cutoff until end && it.kind != 4 }.groupBy { startOfDay(it.ts) }
        val matching = grouped.filterKeys { weekend(it) == weekend(now) }
        val days = if (matching.size >= 3) matching else grouped
        val bands = IntArray(3)
        val gaps = mutableListOf<Int>()
        days.values.forEach { entries ->
            val sorted = entries.sortedBy { it.ts }
            sorted.forEach {
                val h = Calendar.getInstance().apply { timeInMillis = it.ts }.get(Calendar.HOUR_OF_DAY)
                bands[if (h < 12) 0 else if (h < 18) 1 else 2] += it.ml
            }
            sorted.zipWithNext().forEach { (a, b) ->
                val gap = ((b.ts - a.ts) / CoachPlanner.MIN).toInt()
                if (gap in 30..240) gaps.add(gap)
            }
        }
        val sum = bands.sum().coerceAtLeast(1)
        val median = if (gaps.isEmpty()) 75 else gaps.sorted()[gaps.size / 2]
        return Pattern(days.size, bands[0]*100/sum, bands[1]*100/sum, bands[2]*100/sum, median)
    }
    fun localGap(m: Model, now: Long): Int {
        val p = pattern(m, now)
        val base = m.everyMin.coerceIn(60, 180)
        if (p.days < 3) return base
        return minOf(base, p.gap.coerceIn(60, 90))
    }
    fun summary(p: Pattern): String =
        "Giorni registrati: ${p.days}; percentuale mattina ${p.morning}, pomeriggio ${p.afternoon}, sera ${p.evening}; intervallo mediano ${p.gap.coerceIn(30, 240)} minuti."
    data class Personalization(val gap: Int, val tip: String)
    fun select(key: String, model: String, p: Pattern): Personalization {
        val sys = "Personalizza un piano di promemoria di benessere. Scegli un intervallo tra 60, 75 e 90 minuti e un suggerimento tra morning, meals, bottle, evening, regular. Scegli 60 se le bevute sono molto concentrate la sera, 75 per regolarita e 90 se l'intervallo abituale e lungo. Non prescrivere quantita, non diagnosticare, non modificare l'obiettivo. Rispondi solo JSON con gap e tip."
        val r = Ai.ask(key, sys, listOf(true to summary(p)), model = model)
        val gap = r.optInt("gap", 0)
        val tip = CoachTips.tips[r.optString("tip").lowercase()]
        require(gap in listOf(60, 75, 90) && tip != null) { "Risposta AI non valida" }
        return Personalization(gap, tip)
    }
}
