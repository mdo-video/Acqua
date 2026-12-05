package app.acqua

import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class AddReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.hasExtra("snooze")) {
            Reminder.snooze(c, i.getIntExtra("snooze", 30))
            return
        }
        val mode = i.getStringExtra("mode")
        if (mode != null) {
            // Tasti Altro / liquido / Indietro: cambia solo la notifica, non registra nulla
            Reminder.post(c, mode, i.getIntExtra("li", -1), alert = false)
            return
        }
        val ml = i.getIntExtra("ml", 0)
        val kind = i.getIntExtra("kind", 0)
        if (ml !in 1..5000 || kind !in DRINKS.indices) return
        Model.get(c).addEntry(ml, kind = kind)
        Reminder.reschedule(c)
        c.getSystemService(NotificationManager::class.java).cancel(1)
    }
}

class WaterWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { mgr.updateAppWidget(it, views(c)) }
    }

    companion object {
        fun views(c: Context): RemoteViews {
            val m = Model.get(c)
            val rv = RemoteViews(c.packageName, R.layout.widget)
            rv.setTextViewText(R.id.w_text, "${litri(m.todayMl())} / ${litri(m.goalMl)} L")
            val add = PendingIntent.getBroadcast(
                c, 2, Intent(c, AddReceiver::class.java).putExtra("ml", 250),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            rv.setOnClickPendingIntent(R.id.w_add, add)
            val fav = m.favs.firstOrNull()
            if (fav != null) {
                rv.setViewVisibility(R.id.w_fav, android.view.View.VISIBLE)
                rv.setTextViewText(R.id.w_fav, "+${fav.second} ml")
                val favPi = PendingIntent.getBroadcast(
                    c, 4, Intent(c, AddReceiver::class.java).putExtra("ml", fav.second).putExtra("kind", fav.kind),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                rv.setOnClickPendingIntent(R.id.w_fav, favPi)
            } else {
                rv.setViewVisibility(R.id.w_fav, android.view.View.GONE)
            }
            val open = PendingIntent.getActivity(
                c, 3, Intent(c, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            rv.setOnClickPendingIntent(R.id.w_root, open)
            return rv
        }

        fun refresh(c: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(c)
                val ids = mgr.getAppWidgetIds(ComponentName(c, WaterWidget::class.java))
                ids.forEach { mgr.updateAppWidget(it, views(c)) }
            } catch (e: Exception) {
            }
        }
    }
}
