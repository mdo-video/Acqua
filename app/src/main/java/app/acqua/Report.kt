package app.acqua

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class Period(val from: Long, val to: Long, val label: String)

object Periods {
    private val loc = Locale.ITALY

    private fun dayStart(offset: Int): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, offset)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun lastDays(n: Int): Period = Period(dayStart(-(n - 1)), dayStart(0), "Ultimi $n giorni")

    fun thisMonth(): Period {
        val c = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val label = SimpleDateFormat("MMMM yyyy", loc).format(c.time).replaceFirstChar { it.uppercase() }
        return Period(c.timeInMillis, dayStart(0), label)
    }

    fun lastMonth(): Period {
        val c = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val from = c.timeInMillis
        val label = SimpleDateFormat("MMMM yyyy", loc).format(c.time).replaceFirstChar { it.uppercase() }
        c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH))
        return Period(from, c.timeInMillis, label)
    }

    private fun utcToLocalDay(ms: Long): Long {
        val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = ms }
        return Calendar.getInstance().apply {
            clear()
            set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    fun custom(startUtc: Long, endUtc: Long): Period {
        var a = utcToLocalDay(startUtc)
        var b = utcToLocalDay(endUtc)
        if (b < a) { val t = a; a = b; b = t }
        val f = SimpleDateFormat("d MMM yyyy", loc)
        return Period(a, b, "Dal " + f.format(Date(a)) + " al " + f.format(Date(b)))
    }

    fun fromAi(o: JSONObject): Period = when (o.optString("period")) {
        "this_month" -> thisMonth()
        "last_month" -> lastMonth()
        else -> lastDays(o.optInt("days", 30).coerceIn(1, 366))
    }

    fun daysOf(p: Period): List<Date> {
        val out = ArrayList<Date>()
        val c = Calendar.getInstance().apply { timeInMillis = p.from }
        while (c.timeInMillis <= p.to) {
            require(out.size < 3660) { "Intervallo massimo: 3660 giorni. Seleziona un periodo più breve." }
            out.add(c.time)
            c.add(Calendar.DAY_OF_YEAR, 1)
        }
        return out
    }
}

object Report {
    private const val W = 595
    private const val H = 842
    private const val ROWS = 31
    private val loc = Locale.ITALY

    private fun col(h: String) = Color.parseColor(h)

    private fun p(
        color: Int, size: Float = 12f, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        textAlign = align
    }

    private fun footer(cv: Canvas, n: Int, tot: Int) {
        val grey = col("#41484D")
        cv.drawLine(40f, 800f, 555f, 800f, p(col("#DEE3EB")).apply { strokeWidth = 1f })
        cv.drawText(
            "Generato il " + SimpleDateFormat("d MMM yyyy HH:mm", loc).format(Date()) + " · App Acqua",
            40f, 820f, p(grey, 9f)
        )
        cv.drawText("Pagina $n/$tot", 555f, 820f, p(grey, 9f, align = Paint.Align.RIGHT))
    }

    private fun dailyTotals(m: Model, days: List<Date>): List<Int> {
        val key = SimpleDateFormat("yyyyMMdd", loc)
        val totals = m.entries.filter { it.ts <= System.currentTimeMillis() }.groupBy { key.format(Date(it.ts)) }.mapValues { en -> en.value.sumOf { it.eff } }
        return days.map { totals[key.format(it)] ?: 0 }
    }

    fun csv(ctx: Context, m: Model, per: Period): File {
        val days = Periods.daysOf(per)
        val key = SimpleDateFormat("yyyyMMdd", loc)
        val counts = m.entries.filter { it.ts <= System.currentTimeMillis() }.groupBy { key.format(Date(it.ts)) }.mapValues { en -> en.value.size }
        val vals = dailyTotals(m, days)
        val df = SimpleDateFormat("dd/MM/yyyy", loc)
        val sb = StringBuilder("\uFEFF")
        sb.append("Data;Bevute;Volume per obiettivo ml;Obiettivo ml;Percentuale\r\n")
        days.forEachIndexed { i, d ->
            val g = m.goalAt(d.time)
            sb.append(df.format(d)).append(';').append(counts[key.format(d)] ?: 0).append(';')
                .append(vals[i]).append(';').append(g).append(';')
                .append(vals[i] * 100 / g).append("%\r\n")
        }
        val f = File(ctx.cacheDir, "Acqua-report.csv")
        f.writeText(sb.toString())
        return f
    }

    private fun csvText(value: String): String {
        val safe = if (value.firstOrNull() in listOf('=', '+', '-', '@')) "'" + value else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    fun csvEntries(ctx: Context, m: Model, per: Period): File {
        val end = Calendar.getInstance().apply { timeInMillis = per.to; add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
        val df = SimpleDateFormat("dd/MM/yyyy;HH:mm:ss", loc)
        val sb = StringBuilder("\uFEFFData;Ora;Bevanda;Categoria;Volume ml;Volume per obiettivo ml\r\n")
        m.entries.filter { it.ts >= per.from && it.ts < end && it.ts <= System.currentTimeMillis() }.sortedBy { it.ts }.forEach { e ->
            sb.append(df.format(Date(e.ts))).append(';').append(csvText(e.label)).append(';').append(csvText(e.drink.label)).append(';').append(e.ml).append(';').append(e.eff).append("\r\n")
        }
        return File(ctx.cacheDir, "Acqua-bevute.csv").apply { writeText(sb.toString()) }
    }

    fun build(ctx: Context, m: Model, per: Period): File {
        val dark = col("#00395F")
        val primary = col("#00639B")
        val light = col("#7FB6DE")
        val card = col("#EAF3FB")
        val grey = col("#41484D")
        val orange = col("#E65100")

        val days = Periods.daysOf(per)
        val n = days.size
        val vals = dailyTotals(m, days)
        val goal = m.goalMl
        // L'obiettivo di ogni giorno è quello che valeva in quel giorno
        val goals = days.map { m.goalAt(it.time) }
        val total = vals.sum()
        val avg = total / n
        val hit = vals.indices.count { vals[it] >= goals[it] }
        val bestIdx = vals.indices.maxByOrNull { vals[it] } ?: 0
        var streak = 0
        var si = n - 1
        if (vals[si] < goals[si]) si--
        while (si >= 0 && vals[si] >= goals[si]) { streak++; si-- }
        val detailPages = (n + ROWS - 1) / ROWS
        val totalPages = 1 + detailPages

        val doc = PdfDocument()

        // ---------- Pagina 1 ----------
        val pg1 = doc.startPage(PdfDocument.PageInfo.Builder(W, H, 1).create())
        val cv = pg1.canvas
        cv.drawRect(0f, 0f, W.toFloat(), 150f, p(dark))
        cv.save()
        cv.clipRect(0f, 0f, W.toFloat(), 150f)
        cv.drawCircle(W - 50f, 30f, 110f, p(Color.argb(40, 152, 203, 255)))
        cv.drawCircle(W - 170f, 150f, 70f, p(Color.argb(30, 152, 203, 255)))
        cv.restore()
        cv.drawText("Report idratazione", 40f, 72f, p(Color.WHITE, 30f, true))
        cv.drawText("Acqua · " + per.label, 40f, 98f, p(col("#CDE5FF"), 14f))
        val df = SimpleDateFormat("d MMM yyyy", loc)
        cv.drawText(df.format(days.first()) + " - " + df.format(days.last()), 40f, 122f, p(col("#98CBFF"), 12f))

        val labels = listOf("Media per obiettivo", "Obiettivo attuale", "Giorni a obiettivo", "Volume per obiettivo")
        val values = listOf(litri(avg) + " L", litri(goal) + " L", "$hit/$n", litri(total) + " L")
        val cw = (W - 80 - 36) / 4f
        for (k in 0..3) {
            val x = 40 + k * (cw + 12)
            cv.drawRoundRect(RectF(x, 175f, x + cw, 255f), 14f, 14f, p(card))
            cv.drawText(labels[k], x + 12, 200f, p(grey, 10f))
            cv.drawText(values[k], x + 12, 235f, p(primary, 22f, true))
        }

        val weekly = n > 31
        val bars: List<Int> = if (!weekly) vals else vals.chunked(7).map { it.sum() / it.size }
        val barLabels: List<String> = if (!weekly) days.map { SimpleDateFormat("d", loc).format(it) }
        else days.chunked(7).map { SimpleDateFormat("d/M", loc).format(it.first()) }
        val nb = bars.size
        cv.drawText(if (weekly) "Andamento settimanale (media al giorno)" else "Andamento giornaliero", 40f, 298f, p(dark, 16f, true))
        val cx0 = 70f
        val cx1 = 555f
        val cy0 = 330f
        val cy1 = 560f
        val top = ((maxOf(goals.max(), bars.max()) + 999) / 1000) * 1000
        val steps = top / 1000
        for (g in 0..steps) {
            val y = cy1 - (cy1 - cy0) * g / steps
            cv.drawLine(cx0, y, cx1, y, p(col("#DEE3EB")).apply { strokeWidth = 1f })
            cv.drawText("$g L", cx0 - 8, y + 3, p(grey, 9f, align = Paint.Align.RIGHT))
        }
        val slot = (cx1 - cx0) / nb
        val bw = (slot * 0.66f).coerceAtMost(30f)
        val every = maxOf(1, (nb + 6) / 7)
        bars.forEachIndexed { idx, v ->
            val bh = (cy1 - cy0) * v / top
            val x = cx0 + idx * slot + (slot - bw) / 2
            val barColor = if (v >= (if (weekly) goal else goals[idx])) primary else light
            if (bh > 0f) cv.drawRoundRect(RectF(x, cy1 - bh, x + bw, cy1), 3f, 3f, p(barColor))
            if (idx % every == 0) {
                cv.drawText(barLabels[idx], x + bw / 2, cy1 + 14f, p(grey, 9f, align = Paint.Align.CENTER))
            }
        }
        val gy = cy1 - (cy1 - cy0) * goal / top
        val dash = p(orange).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
        cv.drawLine(cx0, gy, cx1, gy, dash)

        cv.drawRoundRect(RectF(40f, 590f, 52f, 602f), 3f, 3f, p(primary))
        cv.drawText("Obiettivo raggiunto", 58f, 600f, p(grey, 10f))
        cv.drawRoundRect(RectF(190f, 590f, 202f, 602f), 3f, 3f, p(light))
        cv.drawText("Sotto obiettivo", 208f, 600f, p(grey, 10f))
        cv.drawLine(320f, 596f, 340f, 596f, dash)
        cv.drawText("Obiettivo " + litri(goal) + " L", 346f, 600f, p(grey, 10f))

        cv.drawText("Punti salienti", 40f, 645f, p(dark, 16f, true))
        val dayFmt = SimpleDateFormat("EEEE d MMMM", loc)
        val third = if (n >= 14) {
            val last7 = vals.takeLast(7).sum() / 7
            val prev7 = vals.dropLast(7).takeLast(7).sum() / 7
            val trend = if (prev7 > 0) (last7 - prev7) * 100 / prev7 else 0
            val trendTxt = if (prev7 > 0) " (" + (if (trend >= 0) "+" else "") + trend + "% rispetto ai 7 precedenti)" else ""
            "Ultimi 7 giorni: media " + litri(last7) + " L al giorno" + trendTxt
        } else {
            "Giorni sotto obiettivo: " + (n - hit) + " su " + n
        }
        val rows = listOf(
            "Giorno migliore: " + dayFmt.format(days[bestIdx]) + " con " + litri(vals[bestIdx]) + " L",
            "Serie di giorni consecutivi in target: $streak",
            third
        )
        val dots = listOf(primary, col("#2E7D32"), orange)
        rows.forEachIndexed { r, t ->
            val y = 665f + r * 42f
            cv.drawRoundRect(RectF(40f, y, 555f, y + 34f), 12f, 12f, p(card))
            cv.drawCircle(60f, y + 17f, 6f, p(dots[r]))
            cv.drawText(t, 78f, y + 21f, p(Color.BLACK, 11f))
        }
        footer(cv, 1, totalPages)
        doc.finishPage(pg1)

        // ---------- Pagine di dettaglio ----------
        val dayShort = SimpleDateFormat("EEE d MMM", loc)
        for (pi in 0 until detailPages) {
            val pg = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pi + 2).create())
            val c2 = pg.canvas
            c2.drawRect(0f, 0f, W.toFloat(), 90f, p(dark))
            c2.drawText("Dettaglio giornaliero", 40f, 56f, p(Color.WHITE, 24f, true))
            c2.drawText("Dal più recente · percentuale rispetto all'obiettivo di ogni giorno", 40f, 76f, p(col("#CDE5FF"), 11f))
            c2.drawText("Giorno", 48f, 116f, p(primary, 10f, true))
            c2.drawText("Analcolici", 190f, 116f, p(primary, 10f, true))
            c2.drawText("Obiettivo", 290f, 116f, p(primary, 10f, true))
            val first = pi * ROWS
            val last = minOf(n, first + ROWS)
            for (r in first until last) {
                val idx = n - 1 - r
                val v = vals[idx]
                val y = 126f + (r - first) * 21f
                if ((r - first) % 2 == 0) c2.drawRect(40f, y, 555f, y + 21f, p(card))
                c2.drawText(dayShort.format(days[idx]).replaceFirstChar { it.uppercase() }, 48f, y + 14.5f, p(Color.BLACK, 10f))
                c2.drawText(litri(v) + " L", 190f, y + 14.5f, p(Color.BLACK, 10f, true))
                c2.drawRoundRect(RectF(290f, y + 6f, 490f, y + 15f), 4f, 4f, p(col("#DEE3EB")))
                val g = goals[idx]
                val frac = (v.toFloat() / g).coerceIn(0f, 1f)
                if (frac > 0f) c2.drawRoundRect(RectF(290f, y + 6f, 290f + 200f * frac, y + 15f), 4f, 4f, p(if (v >= g) primary else light))
                c2.drawText((v * 100 / g).toString() + "%", 547f, y + 14.5f, p(grey, 10f, align = Paint.Align.RIGHT))
            }
            footer(c2, pi + 2, totalPages)
            doc.finishPage(pg)
        }

        val f = File(ctx.cacheDir, "Acqua-report.pdf")
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        return f
    }
}
