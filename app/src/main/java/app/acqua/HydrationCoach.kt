package app.acqua

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CoachTips {
    val tips = mapOf(
        "morning" to "Prepara una bevanda a colazione e tieni l'acqua a portata di mano durante la mattina.",
        "meals" to "Associa una bevanda ai pasti e alle pause abituali, senza concentrare tutto a fine giornata.",
        "bottle" to "Tieni una borraccia a portata di mano e registra anche le piccole bevute.",
        "evening" to "Prova ad anticipare parte delle bevute nelle ore precedenti, anziché recuperare tutte insieme la sera.",
        "regular" to "Mantieni piccoli momenti regolari per bere, seguendo la sete e le tue esigenze."
    )
}

@Composable
fun HydrationCoachCard(m: Model, now: Long) {
    val cs = MaterialTheme.colorScheme
    val c = LocalContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val day = startOfDay(now)
    val today = m.entries.filter { it.ts in day..now }
    val raw = today.sumOf { it.ml }
    val effective = today.sumOf { it.eff }
    val planned = Reminder.coachSchedule(m, now)
    val expected = Reminder.expected(m, now)
    val first = planned.slots.firstOrNull()
    val pattern = CoachHabits.pattern(m, now)
    var expanded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var research by remember { mutableStateOf<Ai.Research?>(null) }
    var researchBusy by remember { mutableStateOf(false) }
    var researchStatus by remember { mutableStateOf("") }
    val useAi = m.coachOn && m.coachAiAuto && m.aiKey.isNotBlank()
    // Only with explicit opt-in; one attempt per local day, no individual drink data.
    LaunchedEffect(day, useAi, pattern.days) {
        if (useAi && pattern.days >= 3 && m.coachAiAttemptDay != day && !busy) {
            m.markCoachAiAttempt(day)
            busy = true
            val key = m.aiKey
            val model = m.aiModel
            try {
                val result = withContext(Dispatchers.IO) { CoachHabits.select(key, model, pattern) }
                if (m.coachOn && m.coachAiAuto && m.aiKey == key) {
                    m.setCoachAi(day, result.gap, result.tip)
                    Reminder.reschedule(c)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { status = "Gemini non disponibile: piano locale attivo." }
            finally { busy = false }
        }
    }
    Surface(shape = RoundedCornerShape(22.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Piano intelligente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (!m.coachOn) {
                Text("Adatta gli orari delle prossime bevute al tuo ritmo. Per adulti sani senza restrizioni di liquidi.", color = cs.onSurfaceVariant)
                TextButton(onClick = { m.coachOn = true; m.save(); Reminder.reschedule(c) }) { Text("Attiva piano") }
            } else {
                val window = DailyContext.window(m, now)
                Text("Fascia ${DailyContext.label(m, now).lowercase()} · %02d:00–%02d:00".format(window.start, window.end), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                val delta = effective - expected
                Text(when {
                    effective >= m.goalMl -> "Obiettivo raggiunto"
                    raw >= m.goalMl -> "Piano sospeso: volume totale già elevato"
                    delta < -150 -> "Indietro rispetto al piano, non una diagnosi di disidratazione"
                    delta > 100 -> "In anticipo sul ritmo previsto"
                    else -> "In linea con il ritmo previsto"
                }, color = cs.primary, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Ritmo previsto", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Text("$expected ml", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Volume per l’obiettivo", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Text("$effective ml", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                if (first != null) {
                    Surface(color = cs.primaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Prossima bevuta suggerita", color = cs.onPrimaryContainer, style = MaterialTheme.typography.labelMedium)
                                Text(if (first.at <= now + 60_000) "Adesso" else SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(first.at)),
                                    color = cs.onPrimaryContainer, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            }
                            Text("${first.ml} ml", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer)
                        }
                    }
                    Text("Distribuzione di oggi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val visible = if (expanded) planned.slots else planned.slots.take(4)
                    visible.forEachIndexed { index, slot ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(slot.at)), Modifier.width(46.dp),
                                color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                            Box(Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(8.dp)).background(cs.primary.copy(alpha = 0.13f))) {
                                Box(Modifier.fillMaxWidth(slot.ml / 200f).height(9.dp).background(cs.primary.copy(alpha = if (index == 0) 1f else 0.55f)))
                            }
                            Text("${slot.ml} ml", Modifier.width(58.dp), fontWeight = FontWeight.Medium, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (planned.slots.size > 4) TextButton(onClick = { expanded = !expanded }) {
                        Text(if (expanded) "Mostra meno" else "Mostra tutte le ${planned.slots.size} bevute suggerite")
                    }
                    Text("Proiezione se segui il piano: ${effective + planned.slots.sumOf { it.ml }} ml per l’obiettivo. Non è una previsione fisiologica.",
                        color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Nessuna altra bevuta programmata in questa fascia. Segui la sete e le eventuali indicazioni del medico.", color = cs.onSurfaceVariant)
                }
                if (planned.unscheduledMl > 0) Text("${planned.unscheduledMl} ml non inclusi nel piano: non forzare il recupero.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Surface(shape = RoundedCornerShape(16.dp), color = cs.primary.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Previsione dalle abitudini", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        val forecast = pattern.forecast
                        if (forecast == null) {
                            Text("Servono almeno 5 giorni con registrazioni comparabili.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("${forecast.median} ml", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("Intervallo storico centrale: ${forecast.lower}–${forecast.upper} ml · ${forecast.days} giorni", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            Text("Stima di quanto potresti registrare oggi, basata sulle giornate passate. Non misura l'idratazione.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        if (pattern.days >= 3) {
                            val bands = listOf("Mattina" to pattern.morning, "Pomeriggio" to pattern.afternoon, "Sera" to pattern.evening)
                            bands.forEach { (name, percent) ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(name, Modifier.width(85.dp), style = MaterialTheme.typography.labelMedium)
                                    Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(5.dp)).background(cs.primary.copy(alpha = 0.13f))) {
                                        Box(Modifier.fillMaxWidth((percent / 100f).coerceIn(0f,1f)).height(7.dp).background(cs.primary))
                                    }
                                    Text("$percent%", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text("Porzione abituale usata dal piano: fino a ${pattern.portion} ml. Se le bevute sono concentrate la sera, il piano privilegia la regolarità mattutina.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
                val aiActive = useAi && m.coachAiDay == day
                Text(if (busy) "Gemini sta personalizzando il ritmo…" else if (aiActive) "Ritmo adattato da Gemini · ${planned.gapMinutes} min" else "Ritmo locale adattivo · ${planned.gapMinutes} min",
                    color = cs.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                if (aiActive && m.coachAiTip.isNotBlank()) Text(m.coachAiTip, style = MaterialTheme.typography.bodyMedium)
                if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                if (!m.coachAiAuto) Text("Attiva la personalizzazione AI in Opzioni > Promemoria per adattare automaticamente gli intervalli alle abitudini.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                else if (m.aiKey.isBlank()) Text("Configura la chiave Gemini in Opzioni > App.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                else if (pattern.days < 3) Text("Servono almeno 3 giorni con registrazioni per l'analisi AI.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Text("Ricalcolato dopo ogni bevuta. Gli orari sono opportunità, non obblighi. Nessun recupero forzato la sera.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClick = { uri.openUri("https://www.nhs.uk/live-well/eat-well/food-guidelines-and-food-labels/water-drinks-nutrition/") }) { Text("NHS") }
                TextButton(onClick = { uri.openUri("https://www.efsa.europa.eu/en/safe2eat/your-nutrition-needs") }) { Text("EFSA") }
                TextButton(enabled = !researchBusy && m.aiKey.isNotBlank(), onClick = {
                    val key = m.aiKey
                    val model = m.aiModel
                    researchBusy = true
                    researchStatus = ""
                    scope.launch {
                        try {
                            research = withContext(Dispatchers.IO) { Ai.researchHydration(key, model) }
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { research = null; researchStatus = "Ricerca online non disponibile. Consulta le fonti NHS ed EFSA qui sopra." }
                        finally { researchBusy = false }
                    }
                }) { Text(if (researchBusy) "Ricerca…" else "Cerca fonti online") }
            }
            if (researchStatus.isNotBlank()) Text(researchStatus, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            research?.let { result ->
                Text("Fonti trovate con Google Search", style = MaterialTheme.typography.titleSmall)
                Text("Ricerca generale, senza dati personali. I risultati non modificano le quantità del piano.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                result.sources.forEach { source ->
                    TextButton(onClick = { uri.openUri(source.url) }) { Text(source.title) }
                }
                if (result.suggestions.isNotBlank()) SearchSuggestions(result.suggestions)
            }
        }
    }
}

@Composable
private fun SearchSuggestions(html: String) {
    val uri = LocalUriHandler.current
    androidx.compose.ui.viewinterop.AndroidView(
        modifier = Modifier.fillMaxWidth().height(100.dp),
        factory = { context ->
            android.webkit.WebView(context).apply {
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.blockNetworkLoads = true
                webViewClient = object : android.webkit.WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: android.webkit.WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                        val target = request?.url
                        if (target?.scheme == "https" && target.host in listOf("www.google.com", "google.com", "www.google.it")) {
                            runCatching { uri.openUri(target.toString()) }
                        }
                        return true
                    }
                }
            }
        },
        update = { it.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null) }
    )
}
