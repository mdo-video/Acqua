package app.acqua

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun dayOf(ts: Long): LocalDate = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()
private fun startOf(date: LocalDate): Long = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

@Composable
fun SmartAnalytics(m: Model, a: MainActivity, range: Int) {
    val cs = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val minute = System.currentTimeMillis() / 60_000L
    val entries = remember(m.entries, minute, today) { m.entries.filter { it.ts <= System.currentTimeMillis() } }
    val byDay = remember(entries, today) { entries.groupBy { dayOf(it.ts) } }
    var monthOffset by rememberSaveable { mutableStateOf(0) }
    var selected by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var adding by remember { mutableStateOf(false) }
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())
    val monthTitle = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ITALY)).replaceFirstChar { it.uppercase() }
    val selectedDay = LocalDate.ofEpochDay(selected)
    val dayEntries = byDay[selectedDay].orEmpty().sortedBy { it.ts }
    Spacer(Modifier.height(20.dp))
    Sect("Calendario mensile") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { monthOffset--; selected = YearMonth.from(today).plusMonths(monthOffset.toLong()).atDay(1).toEpochDay() }) { Text("‹") }
            Text(monthTitle, fontWeight = FontWeight.SemiBold)
            TextButton(enabled = monthOffset < 0, onClick = { monthOffset++; selected = YearMonth.from(today).plusMonths(monthOffset.toLong()).atDay(1).toEpochDay() }) { Text("›") }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("L","M","M","G","V","S","D").forEach { label ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant) }
            }
        }
        val pad = month.atDay(1).dayOfWeek.value - 1
        val cells = ((pad + month.lengthOfMonth() + 6) / 7) * 7
        (0 until cells).chunked(7).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { index ->
                    val n = index - pad + 1
                    if (n !in 1..month.lengthOfMonth()) Spacer(Modifier.weight(1f).height(42.dp))
                    else {
                        val date = month.atDay(n)
                        val total = byDay[date].orEmpty().sumOf { it.eff }
                        val hasData = byDay[date].orEmpty().isNotEmpty()
                        val ratio = (total.toFloat() / m.goalAt(startOf(date)).coerceAtLeast(1)).coerceIn(0f,1f)
                        val chosen = selected == date.toEpochDay()
                        val color = when { chosen -> cs.primary; !hasData -> cs.surfaceVariant.copy(alpha=0.25f); else -> cs.primary.copy(alpha=0.12f+ratio*0.68f) }
                        Surface(Modifier.weight(1f).height(42.dp).clickable(enabled = date <= today) { selected = date.toEpochDay() },
                            color = color, shape = RoundedCornerShape(8.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$n", color = if(chosen || (hasData && ratio>0.75f)) cs.onPrimary else cs.onSurface,
                                    fontWeight = if(chosen) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
        Text("Più intenso è il colore, più sei vicino all’obiettivo del giorno.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        HorizontalDivider()
        Text(selectedDay.format(DateTimeFormatter.ofPattern("EEEE d MMMM",Locale.ITALY)).replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.SemiBold)
        Text("${dayEntries.sumOf { it.eff }} ml per l’obiettivo · ${dayEntries.size} registrazioni", color = cs.onSurfaceVariant)
        dayEntries.forEach { e ->
            Row(Modifier.fillMaxWidth().clickable { editing = e }.padding(vertical=5.dp)) {
                Text(e.label, Modifier.weight(1f)); Text("${e.ml} ml")
            }
        }
        if (selectedDay <= today) TextButton(onClick = { adding = true }) { Text("Aggiungi bevuta in questo giorno") }
    }
    editing?.let { e -> EntryDialog(e, startOf(selectedDay), { editing = null }, { ml,ts,k,name -> a.edit(e,ml,ts,k,name); editing = null }, { a.remove(e); editing = null }) }
    if (adding) EntryDialog(null, startOf(selectedDay), { adding = false }, { ml,ts,k,name -> a.add(ml,ts,k,name); adding = false })
    Spacer(Modifier.height(16.dp))
    // Compare complete calendar days, excluding today from both windows.
    fun summary(offset: Int): AnalyticsRules.Summary {
        return AnalyticsRules.summary((1..range).map { day ->
            val rows = byDay[today.minusDays((day+offset).toLong())].orEmpty()
            AnalyticsRules.Day(rows.sumOf { it.eff }, rows.size)
        })
    }
    val current = summary(0)
    val previous = summary(range)
    val delta = AnalyticsRules.change(current, previous)
    Sect("Confronto · $range giorni completi") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Ultimi $range giorni", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                Text("${current.dailyMean} ml", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${current.recordedDays}/$range con registrazioni", style = MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.weight(1f)) {
                Text("$range giorni precedenti", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                Text("${previous.dailyMean} ml", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${previous.recordedDays}/$range con registrazioni", style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(delta?.let { "Variazione del volume medio registrato: ${if(it>0) "+" else ""}$it%" } ?: "Dati insufficienti per il confronto percentuale.")
        Text("Oggi è escluso dal confronto. I giorni senza dati valgono zero nella media del diario.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(16.dp))
    val recent = entries.filter { dayOf(it.ts) >= today.minusDays(range.toLong()) && dayOf(it.ts) < today }
    val bins = IntArray(8)
    recent.forEach { e -> bins[AnalyticsRules.band(Instant.ofEpochMilli(e.ts).atZone(ZoneId.systemDefault()).hour)] += e.eff }
    val max = bins.maxOrNull()?.coerceAtLeast(1) ?: 1
    Sect("Distribuzione oraria") {
        Row(Modifier.fillMaxWidth().height(116.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
            bins.forEachIndexed { index, ml ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth(0.7f).height((90f*ml/max).dp + 2.dp).clip(RoundedCornerShape(4.dp)).background(cs.primary.copy(alpha=0.7f)))
                    Text("%02d".format(index*3), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text("Bevande analcoliche per fasce di tre ore. Oggi escluso.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
    Spacer(Modifier.height(16.dp))
    var aiText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Sect("Riepilogo intelligente") {
        Text("Analisi facoltativa dei dati aggregati, senza inviare singoli orari o dati Health Connect.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Button(enabled = !busy && m.aiKey.isNotBlank() && current.recordedDays >= 3, onClick = {
            busy = true; aiText = ""
            val key = m.aiKey; val model = m.aiModel
            val summary = "Giorni: $range; giorni registrati: ${current.recordedDays}; media registrata: ${current.dailyMean}; precedente: ${previous.dailyMean}; volumi per fasce di tre ore: ${bins.joinToString(",")}."
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        Ai.ask(key, "Riassumi in italiano le abitudini di registrazione. Evidenzia eventuali dati mancanti. Non diagnosticare, non prescrivere quantità o recuperi, non suggerire modifiche al target. Rispondi JSON con reply.", listOf(true to summary), model = model)
                    }
                    aiText = result.optString("reply").take(1000).ifBlank { "Nessun riepilogo disponibile." }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { aiText = "Gemini non disponibile." }
                finally { busy = false }
            }
        }) { Text(if(busy) "Analisi…" else "Genera riepilogo") }
        if (aiText.isNotBlank()) Text(aiText)
        if (m.aiKey.isBlank()) Text("Configura la chiave Gemini in Opzioni > App.", style = MaterialTheme.typography.bodySmall)
    }
}
