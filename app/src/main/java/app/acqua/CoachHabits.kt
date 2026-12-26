package app.acqua

import java.util.Calendar

object CoachHabits {
    data class Pattern(val days: Int, val morning: Int, val afternoon: Int, val evening: Int, val gap: Int, val portion: Int, val forecast: HabitForecast.Estimate?)
    private fun weekend(ts: Long): Boolean {
        val d = Calendar.getInstance().apply { timeInMillis = ts }.get(Calendar.DAY_OF_WEEK)
        return d == Calendar.SATURDAY || d == Calendar.SUNDAY
    }
    private var cachedEntries: List<Entry>? = null
    private var cachedMinute = Long.MIN_VALUE
    private var cachedZone = ""
    private var cachedPattern: Pattern? = null
    @Synchronized fun pattern(m: Model, now: Long): Pattern {
        val entries = m.entries
        val minute = now / 60_000L
        val zone = java.util.TimeZone.getDefault().id
        if (cachedEntries === entries && cachedMinute == minute && cachedZone == zone)
            cachedPattern?.let { return it }
        val result = compute(entries, now)
        cachedEntries = entries
        cachedMinute = minute
        cachedZone = zone
        cachedPattern = result
        return result
    }
    private fun compute(entries: List<Entry>, now: Long): Pattern {
        val end = startOfDay(now)
        val cutoff = Calendar.getInstance().apply { timeInMillis = end; add(Calendar.DAY_OF_YEAR, -28) }.timeInMillis
        val grouped = entries.filter { it.ts in cutoff until end && it.eff > 0 }.groupBy { startOfDay(it.ts) }
        val matching = grouped.filterKeys { weekend(it) == weekend(now) }
        val days = if (matching.size >= 3) matching else grouped
        val bands = IntArray(3)
        val portions = mutableListOf<Int>()
        val rest = mutableListOf<Int>()
        fun minute(ts: Long): Int = Calendar.getInstance().apply { timeInMillis = ts }.let { it.get(Calendar.HOUR_OF_DAY)*60 + it.get(Calendar.MINUTE) }
        val nowMinute = minute(now)
        val gaps = mutableListOf<Int>()
        days.values.forEach { entries ->
            val sorted = entries.sortedBy { it.ts }
            rest.add(sorted.filter { minute(it.ts) > nowMinute }.sumOf { it.eff })
            portions.addAll(sorted.map { it.ml })
            sorted.forEach {
                val h = Calendar.getInstance().apply { timeInMillis = it.ts }.get(Calendar.HOUR_OF_DAY)
                bands[if (h < 12) 0 else if (h < 18) 1 else 2] += it.ml
            }
            sorted.zipWithNext().forEach { (a, b) ->
                val gap = ((b.ts - a.ts) / CoachPlanner.MIN).toInt()
                if (gap in 30..240) gaps.add(gap)
            }
        }
        val shares = AnalyticsRules.percentShares(bands.toList())
        val median = if (gaps.isEmpty()) 75 else gaps.sorted()[gaps.size / 2]
        val today = entries.filter { it.ts in end..now }.sumOf { it.eff }
        return Pattern(days.size, shares[0], shares[1], shares[2], median, HabitForecast.portion(portions), HabitForecast.estimate(today, rest))
    }
    fun localGap(m: Model, now: Long, p: Pattern = pattern(m, now)): Int {
        val base = m.everyMin.coerceIn(60, 180)
        if (p.days < 3) return base
        val learned = minOf(base, p.gap.coerceIn(60, 90))
        val morning = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY) < 12
        return if (morning && p.evening >= 40) minOf(learned, 75) else learned
    }
    fun summary(p: Pattern): String =
        "Giorni registrati: ${p.days}; percentuale mattina ${p.morning}, pomeriggio ${p.afternoon}, sera ${p.evening}; intervallo mediano ${p.gap.coerceIn(30, 240)} minuti."
    data class Personalization(val gap: Int, val tip: String)
    fun select(c: android.content.Context, p: Pattern): Personalization {
        val sys = "Personalizza un piano di promemoria di benessere. Scegli un intervallo tra 60, 75 e 90 minuti e un suggerimento tra morning, meals, bottle, evening, regular. Scegli 60 se le bevute sono molto concentrate la sera, 75 per regolarita e 90 se l'intervallo abituale e lungo. Non prescrivere quantita, non diagnosticare, non modificare l'obiettivo. Rispondi solo JSON con gap e tip."
        check(!AcquaLocalAi.preferred(c)){"Gemini non autorizzato"}
        val raw=SharedMdoAi.askCloud(c,sys+"\n"+summary(p)).trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val r=org.json.JSONObject(raw)
        val gap = r.optInt("gap", 0)
        val tip = CoachTips.tips[r.optString("tip").lowercase()]
        require(gap in listOf(60, 75, 90) && tip != null) { "Risposta AI non valida" }
        return Personalization(gap, tip)
    }
}
