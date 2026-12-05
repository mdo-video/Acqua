package app.acqua

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

object CoachTips {
    val tips = mapOf(
        "morning" to "Prepara una bevanda a colazione e tieni l'acqua a portata di mano durante la mattina.",
        "meals" to "Associa una bevanda ai pasti e alle pause abituali, senza concentrare tutto a fine giornata.",
        "bottle" to "Tieni una borraccia a portata di mano e registra anche le piccole bevute.",
        "evening" to "Prova ad anticipare parte delle bevute nelle ore precedenti, anziché recuperare tutte insieme la sera.",
        "regular" to "Mantieni piccoli momenti regolari per bere, seguendo la sete e le tue esigenze."
    )
    fun summary(m: Model, now: Long): String {
        val cutoff = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, -7) }.timeInMillis
        val entries = m.entries.filter { it.ts in cutoff..now && it.kind != 4 }
        if (entries.isEmpty()) return "Nessuna registrazione negli ultimi sette giorni."
        val bands = IntArray(3)
        entries.forEach {
            val h = Calendar.getInstance().apply { timeInMillis = it.ts }.get(Calendar.HOUR_OF_DAY)
            bands[if (h < 12) 0 else if (h < 18) 1 else 2] += it.ml
        }
        val sum = bands.sum().coerceAtLeast(1)
        return "Distribuzione percentuale dei liquidi registrati negli ultimi sette giorni: mattina ${bands[0]*100/sum}, pomeriggio ${bands[1]*100/sum}, sera ${bands[2]*100/sum}. Stato ritmo oggi: ${Reminder.coachPlan(m, now).state.name}."
    }
    fun select(key: String, model: String, summary: String): String {
        val system = "Seleziona un solo codice fra morning, meals, bottle, evening, regular. Non diagnosticare, non indicare quantità, non cambiare obiettivi. NHS consiglia di bere regolarmente durante il giorno; EFSA distingue acqua totale da acqua delle bevande. Usa soltanto i dati aggregati forniti. Rispondi con JSON {\"tip\":\"regular\"}."
        val response = Ai.ask(key, system, listOf(true to summary), model = model)
        return tips[response.optString("tip").lowercase()] ?: tips.getValue("regular")
    }
}

@Composable
fun HydrationCoachCard(m: Model, now: Long) {
    val cs = MaterialTheme.colorScheme
    val plan = Reminder.coachPlan(m, now)
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var advice by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Surface(shape = RoundedCornerShape(22.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hydration Coach", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(when (plan.state) {
                CoachRules.State.DISABLED -> "Attiva il coach in Opzioni > Promemoria per suggerimenti orientativi."
                CoachRules.State.OUTSIDE -> "Fuori dalla fascia attiva o in pausa: nessun recupero programmato."
                CoachRules.State.COMPLETE -> "Hai raggiunto il limite del piano giornaliero. Non serve forzare altre bevute."
                CoachRules.State.AHEAD -> "Sei avanti rispetto al ritmo previsto. Continua con calma."
                CoachRules.State.RECENT -> "Hai registrato una bevuta di recente. Non serve recuperare adesso."
                CoachRules.State.LIMITED -> "Non forzare l'obiettivo: resta poco tempo oppure il target non rientra nei limiti del coach."
                CoachRules.State.STEADY -> "Ritmo regolare. Se ne senti il bisogno, puoi bere una piccola porzione da ${plan.portionMl} ml."
                CoachRules.State.BEHIND -> "Sei indietro rispetto al tuo obiettivo, non necessariamente disidratato. Se ti va, inizia con ${plan.portionMl} ml e distribuisci il resto con calma."
            })
            Text("Per adulti sani: suggerimenti di benessere, non prescrizioni. Segui eventuali limiti di liquidi stabiliti dal medico; non recuperare a forza.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            if (m.coachOn) {
                TextButton(enabled = !busy && m.aiKey.isNotBlank(), onClick = {
                    val summary = CoachTips.summary(m, now)
                    val key = m.aiKey
                    val model = m.aiModel
                    busy = true
                    scope.launch {
                        try {
                            advice = withContext(Dispatchers.IO) { CoachTips.select(key, model, summary) }
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { advice = "AI non disponibile. " + CoachTips.tips.getValue("regular") }
                        finally { busy = false }
                    }
                }) { Text(if (busy) "Analisi in corso…" else "Analizza le abitudini con Gemini") }
                Text(if (m.aiKey.isBlank()) "Configura Gemini in Opzioni > App. Il coach locale funziona anche offline."
                    else "Con il pulsante invii a Gemini solo la distribuzione percentuale per fascia oraria e lo stato del ritmo di oggi.",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                if (advice.isNotBlank()) Text(advice, color = cs.primary, fontWeight = FontWeight.Medium)
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClick = { uri.openUri("https://www.nhs.uk/live-well/eat-well/food-guidelines-and-food-labels/water-drinks-nutrition/") }) { Text("NHS") }
                TextButton(onClick = { uri.openUri("https://doi.org/10.2903/j.efsa.2010.1459") }) { Text("EFSA") }
                TextButton(onClick = { uri.openUri("https://www.bda.uk.com/resource/fluid-water-drinks.html") }) { Text("BDA") }
            }
        }
    }
}
