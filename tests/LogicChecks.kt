package app.acqua

import java.util.Calendar
import java.util.TimeZone

fun main() {
    var count = 0
    fun verify(label: String, ok: Boolean) { check(ok) { label }; println("PASS $label"); count++ }
    verify("acqua 250 ml", LocalCommand.parse("Ho bevuto 250 ml di acqua") == LocalCommand.Parsed(250, 0))
    verify("litri decimali", LocalCommand.parse("Registra 0,5 l di tè") == LocalCommand.Parsed(500, 1))
    verify("centilitri", LocalCommand.parse("aggiungi 20 cl di caffè") == LocalCommand.Parsed(200, 2))
    verify("limite", LocalCommand.parse("ho bevuto 6 litri") == null)
    verify("negazione", LocalCommand.parse("non ho bevuto 250 ml") == null)
    verify("domanda", LocalCommand.parse("ho bevuto 250 ml?") == null)
    verify("stima", LocalCommand.parse("ho bevuto circa 250 ml") == null)
    verify("non liquido", LocalCommand.parse("ho bevuto 250 ml di latte") == null)
    verify("quantità zero", LocalCommand.parse("ho bevuto 0 ml") == null)
    TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
    fun ts(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Long = Calendar.getInstance().apply { clear(); set(y,m-1,d,h,min) }.timeInMillis
    fun allowed(t: Long) = ReminderClock.allowed(t,8,22,true,13,14)
    verify("prima della finestra", !allowed(ts(2026,12,5,7,59)))
    verify("inizio della finestra", allowed(ts(2026,12,5,8)))
    verify("pausa silenziosa", !allowed(ts(2026,12,5,13)))
    verify("fine pausa", allowed(ts(2026,12,5,14)))
    verify("fine esclusiva", !allowed(ts(2026,12,5,22)))
    verify("ora legale primavera", ReminderClock.atHour(ts(2026,3,28,21),8,1) == ts(2026,3,29,8))
    verify("ora solare autunno", ReminderClock.atHour(ts(2026,10,24,21),8,1) == ts(2026,10,25,8))
    verify("pausa sovrapposta all'inizio", ReminderClock.nextAllowedStart(ts(2026,12,5,22),8,22,true,7,10) == ts(2026,12,6,10))
    val hour = 3600000L
    verify("tempo attivo esclude pausa", ReminderClock.activeMillis(8*hour, 22*hour, true, 13*hour, 14*hour) == 13*hour)
    verify("pausa parziale", ReminderClock.activeMillis(8*hour, 13*hour+30*60000L, true, 13*hour, 14*hour) == 5*hour)
    verify("intervallo nella pausa", ReminderClock.activeMillis(13*hour, 14*hour, true, 13*hour, 14*hour) == 0L)
    verify("pausa disattivata", ReminderClock.activeMillis(8*hour, 22*hour, false, 13*hour, 14*hour) == 14*hour)
    verify("intervallo invertito", ReminderClock.activeMillis(22*hour, 8*hour, true, 13*hour, 14*hour) == 0L)
    fun coach(goal: Int = 2000, done: Int = 400, raw: Int = done, expected: Int = 1000,
              minutes: Int = 360, recent: Int = 0, age: Long = 120, allowed: Boolean = true, enabled: Boolean = true) =
        CoachRules.plan(enabled, allowed, goal, done, raw, expected, minutes, recent, age)
    verify("coach gradual recovery", coach().state == CoachRules.State.BEHIND && coach().portionMl in 50..200)
    verify("coach does not force late recovery", coach(minutes = 59).portionMl == 0)
    verify("coach respects recent drinking", coach(recent = 300, age = 10).portionMl == 0)
    verify("coach disabled", coach(enabled = false).portionMl == 0)
    verify("coach outside hours", coach(allowed = false).portionMl == 0)
    verify("coach high target", coach(goal = 4500).portionMl == 0)
    verify("coach total volume guard", coach(raw = 2000).portionMl == 0)
    verify("coach ahead", coach(done = 1200).portionMl == 0)
    verify("coach small remaining amount", coach(done = 1970, expected = 2000).portionMl == 0)
    fun schedule(now: Long = 15*hour, done: Int = 850, raw: Int = done, goal: Int = 2000,
                 pause: Boolean = false, snooze: Long = 0L, last: Long = 0L, gap: Int = 75, enabled: Boolean = true) =
        CoachPlanner.build(enabled, goal, done, raw, now, 8*hour, 22*hour, pause, 16*hour, 17*hour,
            snooze, last, 0L, gap)
    val plan = schedule()
    verify("schedule has slots", plan.slots.isNotEmpty())
    verify("schedule never above remaining", plan.slots.sumOf { it.ml } <= 1150)
    verify("schedule cap and spacing", plan.slots.all { it.ml in 50..200 } && plan.slots.zipWithNext().all { (a,b) -> b.at-a.at >= hour })
    verify("schedule recalculates after drinking", schedule(done = 1350, last = 15*hour).slots.sumOf { it.ml } < plan.slots.sumOf { it.ml })
    verify("schedule protects recent drink", schedule(last = 15*hour).slots.all { it.at >= 16*hour })
    verify("schedule protects quiet window", schedule(pause = true).slots.none { it.at in 16*hour until 17*hour })
    verify("schedule protects snooze", schedule(snooze = 17*hour).slots.all { it.at >= 17*hour })
    verify("schedule no late recovery", schedule(now = 21*hour+30*60_000L).slots.isEmpty())
    verify("schedule high goal ignored", schedule(goal = 4500).slots.isEmpty())
    verify("schedule raw volume limit", schedule(raw = 2000).slots.isEmpty())
    verify("schedule disabled", schedule(enabled = false).slots.isEmpty())
    verify("schedule missing volume explicit", plan.slots.sumOf { it.ml } + plan.unscheduledMl == 1150)
    verify("schedule AI interval affects actual slots", schedule(gap = 60).slots != schedule(gap = 90).slots)
    verify("schedule minimum gap even bad input", schedule(gap = 5).slots.zipWithNext().all { (a,b) -> b.at-a.at >= hour })
    verify("science water volume", HydrationScience.countedMl(250, 0) == 250)
    verify("science tea volume", HydrationScience.countedMl(250, 1) == 250)
    verify("science coffee volume", HydrationScience.countedMl(50, 2) == 50)
    verify("science juice volume", HydrationScience.countedMl(200, 3) == 200)
    verify("science alcohol excluded", HydrationScience.countedMl(330, 4) == 0)
    verify("science unknown excluded", HydrationScience.countedMl(300, 99) == 0)
    verify("science reference target", HydrationScience.DEFAULT_GOAL in HydrationScience.referenceGoals)
    verify("forecast requires sample", HabitForecast.estimate(400, listOf(100,200,300,400)) == null)
    val forecast = HabitForecast.estimate(400, listOf(100,200,300,400,500))
    verify("forecast empirical median", forecast?.median == 700)
    verify("forecast empirical range", forecast?.lower == 600 && forecast.upper == 800)
    verify("forecast zero future logs", HabitForecast.estimate(900, List(5) { 0 })?.median == 900)
    verify("portion learned small", HabitForecast.portion(List(6) { 125 }) == 100)
    verify("portion capped", HabitForecast.portion(List(6) { 500 }) == 200)
    val learnedPlan = CoachPlanner.build(true, 2000, 1000, 1000, 15*hour, 8*hour, 22*hour, false, 16*hour, 17*hour, 0, 0, 0, 75, 100)
    verify("learned portion affects plan", learnedPlan.slots.isNotEmpty() && learnedPlan.slots.all { it.ml <= 100 })
    println("$count checks passed")
}
