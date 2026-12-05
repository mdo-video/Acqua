package app.acqua

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DailyContext {
    fun window(m: Model, now: Long): ContextRules.Window =
        ContextRules.window(m.contextMode, now, ContextRules.Window(m.startH, m.endH),
            ContextRules.Window(m.workStart, m.workEnd), ContextRules.Window(m.restStart, m.restEnd))
    fun label(m: Model, now: Long): String = when (ContextRules.mode(m.contextMode, now)) {
        ContextRules.WORK -> "Lavoro"
        ContextRules.REST -> "Riposo"
        else -> "Standard"
    }
    fun blockedUntil(m: Model): Long = ContextRules.blockedUntil(m.snoozeUntil, m.exerciseUntil)
    fun temperature(m: Model, now: Long): Int? =
        m.tempMax.takeIf { m.weatherOn && m.weatherDay == startOfDay(now) }
    fun gap(m: Model, now: Long, base: Int): Int =
        ContextRules.gap(base, m.heatExposureDay == startOfDay(now), temperature(m, now))
    fun changed(m: Model, c: Context) { m.save(); Reminder.reschedule(c) }
}

@Composable
fun ContextCard(m: Model, now: Long, compact: Boolean = true) {
    val c = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val w = DailyContext.window(m, now)
    val exercising = m.exerciseUntil > now
    val hot = m.heatExposureDay == startOfDay(now)
    val temp = DailyContext.temperature(m, now)
    Surface(shape = RoundedCornerShape(22.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("La tua giornata", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${DailyContext.label(m, now)} · %02d:00–%02d:00".format(w.start,w.end),
                color = cs.primary, fontWeight = FontWeight.SemiBold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Standard", "Automatico", "Lavoro", "Riposo").forEachIndexed { i, label ->
                    FilterChip(selected = m.contextMode == i, onClick = { m.contextMode = i; DailyContext.changed(m,c) }, label = { Text(label) })
                }
            }
            if (!compact || m.contextMode == ContextRules.AUTO) Text("Automatico: lavoro lun–ven, riposo sab–dom. Puoi cambiare modalità manualmente.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (!compact) {
                Text("Fascia lavoro", style = MaterialTheme.typography.titleMedium)
                Step("Inizio", "%02d:00".format(m.workStart), { if(m.workStart>5){m.workStart--;DailyContext.changed(m,c)} }, {if(m.workStart<m.workEnd-1){m.workStart++;DailyContext.changed(m,c)}})
                Step("Fine", "%02d:00".format(m.workEnd), {if(m.workEnd>m.workStart+1){m.workEnd--;DailyContext.changed(m,c)}}, {if(m.workEnd<23){m.workEnd++;DailyContext.changed(m,c)}})
                Text("Fascia riposo", style = MaterialTheme.typography.titleMedium)
                Step("Inizio", "%02d:00".format(m.restStart), {if(m.restStart>5){m.restStart--;DailyContext.changed(m,c)}}, {if(m.restStart<m.restEnd-1){m.restStart++;DailyContext.changed(m,c)}})
                Step("Fine", "%02d:00".format(m.restEnd), {if(m.restEnd>m.restStart+1){m.restEnd--;DailyContext.changed(m,c)}}, {if(m.restEnd<23){m.restEnd++;DailyContext.changed(m,c)}})
            }
            Text("Attività fisica", style = MaterialTheme.typography.titleMedium)
            if (exercising) {
                Text("Sessione fino alle " + SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(m.exerciseUntil)), color = cs.primary)
                TextButton(onClick = { m.exerciseUntil = 0L; DailyContext.changed(m,c) }) { Text("Termina sessione") }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30,60,90).forEach { mins ->
                        FilterChip(selected = false, onClick = { m.exerciseUntil = System.currentTimeMillis() + mins*60_000L; DailyContext.changed(m,c) }, label = { Text("$mins min") })
                    }
                }
            }
            Text("Durante l'attività sospende i normali promemoria e ricalcola il piano al termine. Non è un piano di idratazione sportiva: segui le tue esigenze e le indicazioni appropriate.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Oggi sono esposto al caldo")
                    Text(temp?.let { "Massima prevista: $it°C" } ?: "Meteo non disponibile o disattivato", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = hot, onCheckedChange = { m.heatExposureDay = if(it) startOfDay(System.currentTimeMillis()) else 0L; DailyContext.changed(m,c) })
            }
            if (hot) Text("Ritmo del coach più regolare, nessun aumento automatico dei ml. In caso di attività intensa o caldo elevato il piano generico non basta.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (compact) Text("Personalizza gli orari in Opzioni > Giornata.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}
