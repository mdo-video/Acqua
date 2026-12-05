package app.acqua

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ReminderWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result {
        val m = Model.get(applicationContext)
        val done = m.todayMl()
        val left = m.goalMl - done
        val now = System.currentTimeMillis()
        if (Reminder.allowed(m, now)) {
            if (m.coachOn) {
                val slot = Reminder.coachSchedule(m, now).slots.firstOrNull()
                if (slot != null && slot.at <= now) {
                    Reminder.post(applicationContext, "water", 0, alert = true, suggestedMl = slot.ml)
                    m.lastRemTs = now
                }
            } else {
                m.lastRemTs = now
                if (left > 0 && done < Reminder.expected(m, now)) {
                    Reminder.post(applicationContext, "water", 0, alert = true)
                }
            }
        }
        Reminder.reschedule(applicationContext, fromWorker = true)
        return Result.success()
    }
}

fun litri(ml: Int): String = String.format(Locale.ITALY, "%.1f", ml / 1000.0)

object Reminder {
    private const val MIN = 60_000L
    private val WATER_ML = listOf(50, 100, 150, 200)

    fun schedule(c: Context) {
        Weekly.schedule(c)
        reschedule(c)
    }

    // Solo il promemoria dell'acqua: si richiama a ogni cambio delle bevute
    fun reschedule(c: Context, fromWorker: Boolean = false) {
        val m = Model.get(c)
        val wm = WorkManager.getInstance(c)
        if (!m.notify || !m.profileDone) { wm.cancelUniqueWork("rem"); c.getSystemService(NotificationManager::class.java).cancel(1); return }
        if (m.todayMl() >= m.goalMl || DailyContext.blockedUntil(m) > System.currentTimeMillis() || (m.coachOn && !fromWorker))
            c.getSystemService(NotificationManager::class.java).cancel(1)
        wm.enqueueUniqueWork(
            "rem", if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(nextDelay(m), TimeUnit.MILLISECONDS).build()
        )
    }

    // Quanto dovresti aver bevuto a quest'ora (compresa la quota di questo promemoria)
    fun expected(m: Model, now: Long = System.currentTimeMillis()): Int {
        val window = DailyContext.window(m, now)
        val start = ReminderClock.atHour(now, window.start)
        val end = ReminderClock.atHour(now, window.end)
        val qFrom = ReminderClock.atHour(now, m.quietFrom)
        val qTo = ReminderClock.atHour(now, m.quietTo)
        val span = ReminderClock.activeMillis(start, end, m.quietOn, qFrom, qTo)
        if (span == 0L || now < start) return 0
        val elapsed = ReminderClock.activeMillis(start, minOf(now, end), m.quietOn, qFrom, qTo)
        val fraction = (elapsed.toDouble() / span).coerceIn(0.0, 1.0)
        return (m.goalMl * fraction).toInt()
    }

    fun coachPlan(m: Model, now: Long = System.currentTimeMillis()): CoachRules.Plan {
        val window = DailyContext.window(m, now)
        val start = ReminderClock.atHour(now, window.start)
        val end = ReminderClock.atHour(now, window.end)
        val qFrom = ReminderClock.atHour(now, m.quietFrom)
        val qTo = ReminderClock.atHour(now, m.quietTo)
        val today = m.entries.filter { it.ts in startOfDay(now)..now }
        val recent = m.entries.filter { it.ts in (now - 60 * MIN)..now }
        val age = recent.maxOfOrNull { it.ts }?.let { (now - it) / MIN } ?: Long.MAX_VALUE
        val remaining = ReminderClock.activeMillis(maxOf(now, start), end, m.quietOn, qFrom, qTo)
        val active = now >= DailyContext.blockedUntil(m) && ReminderClock.allowed(now, window.start, window.end, m.quietOn, m.quietFrom, m.quietTo)
        return CoachRules.plan(m.coachOn, active, m.goalMl, today.sumOf { it.eff }, today.sumOf { it.ml },
            expected(m, now), (remaining / MIN).toInt(), recent.sumOf { it.ml }, age)
    }

    fun coachSchedule(m: Model, now: Long = System.currentTimeMillis()): CoachPlanner.Schedule {
        val day = startOfDay(now)
        val today = m.entries.filter { it.ts in day..now }
        val lastDrink = m.entries.filter { it.ts <= now }.maxOfOrNull { it.ts } ?: 0L
        val pattern = CoachHabits.pattern(m, now)
        val local = CoachHabits.localGap(m, now, pattern)
        val preferred = if (m.coachAiAuto && m.coachAiDay == day) {
            val morning = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY) < 12
            if (morning && pattern.days >= 3 && pattern.evening >= 40) minOf(m.coachAiGap, 75) else m.coachAiGap
        } else local
        val window = DailyContext.window(m, now)
        return CoachPlanner.build(m.coachOn && m.profileDone, m.goalMl, today.sumOf { it.eff }, today.sumOf { it.ml },
            now, ReminderClock.atHour(now, window.start), ReminderClock.atHour(now, window.end),
            m.quietOn, ReminderClock.atHour(now, m.quietFrom), ReminderClock.atHour(now, m.quietTo),
            DailyContext.blockedUntil(m), lastDrink, m.lastRemTs.coerceAtMost(now), DailyContext.gap(m, now, preferred), pattern.portion)
    }

    fun snooze(c: Context, minutes: Int) {
        val m = Model.get(c)
        m.setSnooze(System.currentTimeMillis() + minutes.coerceIn(15, 60) * MIN)
        c.getSystemService(NotificationManager::class.java).cancel(1)
        reschedule(c)
    }

    fun resume(c: Context) {
        Model.get(c).setSnooze(0L)
        reschedule(c)
    }

    // Prossimo promemoria = (ultima bevuta o ultimo promemoria) + pausa adattiva.
    // La pausa è il tempo che resta nella finestra diviso le porzioni che mancano:
    // se sei indietro si accorcia (minimo 30 min), se sei avanti si allunga (massimo 1,5 x "Ritmo").
    fun nextTs(m: Model, now: Long = System.currentTimeMillis()): Long {
        val day = startOfDay(now)
        val window = DailyContext.window(m, now)
        val nextDay = ReminderClock.atHour(now, 12, 1)
        val nextWindow = DailyContext.window(m, nextDay)
        val startTs = ReminderClock.atHour(now, window.start)
        val endTs = ReminderClock.atHour(now, window.end)
        val tomorrow = ReminderClock.nextAllowedStart(now, nextWindow.start, nextWindow.end, m.quietOn, m.quietFrom, m.quietTo)
        val qFrom = ReminderClock.atHour(now, m.quietFrom)
        val qTo = ReminderClock.atHour(now, m.quietTo)

        if (m.coachOn) {
            val slot = coachSchedule(m, now).slots.firstOrNull()
            return slot?.let { maxOf(now + MIN, it.at) } ?: tomorrow
        }

        val done = m.entries.filter { it.ts in day..now }.sumOf { it.eff }
        if (done >= m.goalMl || now >= endTs) return tomorrow

        val lastDrink = m.entries.filter { it.ts in day..now && it.eff > 0 }.maxOfOrNull { it.ts } ?: 0L
        val lastRem = m.lastRemTs.takeIf { it >= day } ?: 0L
        val anchor = maxOf(lastDrink, lastRem)

        var t: Long
        if (anchor == 0L) {
            t = maxOf(startTs, now + MIN)
        } else {
            val from = maxOf(now, startTs)
            val remain = ReminderClock.activeMillis(from, endTs, m.quietOn, qFrom, qTo)
            val portion = m.goalMl * m.everyMin / ((window.end - window.start) * 60.0)
            val portions = (m.goalMl - done) / portion
            val minGap = if (m.coachOn) 60.0 else 30.0
            val gapMin = (remain / MIN.toDouble() / portions).coerceIn(minGap, maxOf(minGap, m.everyMin * 1.5))
            t = maxOf(anchor + (gapMin * MIN).toLong(), now + MIN)
        }
        t = maxOf(t, startTs, DailyContext.blockedUntil(m))
        if (m.coachOn && anchor > 0L) t = maxOf(t, anchor + 60 * MIN)
        if (m.quietOn && t >= qFrom && t < qTo) t = qTo
        return if (t >= endTs) tomorrow else t
    }

    fun allowed(m: Model, now: Long = System.currentTimeMillis()): Boolean {
        val w = DailyContext.window(m, now)
        return m.notify && m.profileDone && now >= DailyContext.blockedUntil(m) &&
            ReminderClock.allowed(now, w.start, w.end, m.quietOn, m.quietFrom, m.quietTo)
    }

    fun nextDelay(m: Model): Long = (nextTs(m) - System.currentTimeMillis()).coerceAtLeast(0L)

    fun nextTime(m: Model): String {
        val next = nextTs(m)
        val time = SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(next))
        return if (startOfDay(next) == startOfDay(System.currentTimeMillis())) time else "domani $time"
    }

    private class Btn(val label: String, val ml: Int, val kind: Int, val mode: String?, val li: Int = -1)

    // Tre schermate con le stesse quantità (50/100/150/200 ml):
    // "water" = acqua + tasto Altro; "liq" = scegli il liquido; "qty" = quantità per il liquido scelto (li = posizione in elenco)
    fun post(c: Context, mode: String, li: Int, alert: Boolean, suggestedMl: Int? = null) {
        val m = Model.get(c)
        val left = (m.goalMl - m.todayMl()).coerceAtLeast(0)
        if (alert && (!allowed(m) || left == 0)) return
        if (android.os.Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("acqua", "Promemoria acqua", NotificationManager.IMPORTANCE_DEFAULT))

        val portion = suggestedMl?.takeIf { m.coachOn && it in 50..200 }
        val liquid = m.liquids.getOrNull(li)
        val btns: List<Btn> = when (mode) {
            "liq" -> m.liquids.take(4).mapIndexed { j, lq -> Btn(lq.name.take(14), 0, lq.kind, "qty", j) } +
                Btn("‹ Acqua", 0, 0, "water")
            "qty" -> WATER_ML.map { Btn("$it ml", it, liquid?.kind ?: 0, null) } + Btn("‹ Indietro", 0, 0, "liq")
            else -> (if (portion != null) (listOf(portion) + WATER_ML).distinct().take(4) else WATER_ML)
                .map { Btn("$it ml", it, 0, null) } + Btn("Altro", 0, 0, "liq")
        }
        val msg = when (mode) {
            "liq" -> if (m.liquids.isEmpty()) "Nessun liquido: aggiungili nelle impostazioni" else "Che liquido hai bevuto?"
            "qty" -> "Quanti ml di ${liquid?.name ?: "liquido"}?"
            else -> if (portion != null) "Se ti va, $portion ml con calma. Registra solo ciò che bevi." else "Quanta acqua hai bevuto?"
        }
        val base = when (mode) { "liq" -> 1; "qty" -> 2 + li; else -> 0 }
        val ids = intArrayOf(R.id.n_b1, R.id.n_b2, R.id.n_b3, R.id.n_b4, R.id.n_b5)

        fun view(): RemoteViews {
            val rv = RemoteViews(c.packageName, R.layout.notif)
            rv.setViewVisibility(R.id.n_text, View.VISIBLE)
            rv.setTextViewText(R.id.n_text, msg)
            ids.forEachIndexed { i, id ->
                val b = btns.getOrNull(i)
                if (b == null) {
                    rv.setViewVisibility(id, View.GONE)
                } else {
                    rv.setViewVisibility(id, View.VISIBLE)
                    rv.setTextViewText(id, b.label)
                    val ix = Intent(c, AddReceiver::class.java).putExtra("ml", b.ml).putExtra("kind", b.kind)
                    if (b.mode != null) ix.putExtra("mode", b.mode).putExtra("li", b.li)
                    val pi = PendingIntent.getBroadcast(
                        c, 100 + base * 10 + i, ix,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    rv.setOnClickPendingIntent(id, pi)
                }
            }
            return rv
        }

        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pause = PendingIntent.getBroadcast(c, 990, Intent(c, AddReceiver::class.java).putExtra("snooze", 30),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(c, "acqua")
            .setSmallIcon(R.drawable.ic_fg)
            .setContentTitle("Una pausa per bere")
            .setContentText(if (portion != null) "Piano: $portion ml, se ne hai bisogno" else "Registra una bevuta quando vuoi")
            .setSubText("Acqua")
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(view())
            .setCustomBigContentView(view())
            .setOnlyAlertOnce(!alert)
            .addAction(Notification.Action.Builder(null, "Pausa 30 min", pause).build())
            .setContentIntent(open).setAutoCancel(true).build()
        nm.notify(1, n)
    }
}
