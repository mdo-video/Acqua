package app.acqua

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.text.NumberFormat
import java.util.Locale

class HealthPrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Acqua · Connessione Salute", style = MaterialTheme.typography.headlineSmall)
                    Text("Acqua richiede soltanto il permesso di leggere i passi giornalieri. La lettura avviene quando premi Aggiorna passi, per mostrarti il contesto di attività della giornata.")
                    Text("I passi non vengono salvati nel database, inviati a Gemini, inclusi nei backup o sincronizzati con Google Drive. Non vengono utilizzati per prescrivere quantità di acqua o diagnosticare condizioni.")
                    Text("Puoi revocare il permesso nelle impostazioni di Connessione Salute in qualsiasi momento. La registrazione delle bevande continua senza il collegamento.")
                    Button(onClick = { finish() }) { Text("Chiudi") }
                }
            }
        }
    }
}

object HealthSteps {
    val permissions = setOf(HealthPermission.getReadPermission(StepsRecord::class))
    suspend fun today(c: android.content.Context): Long? {
        val client = HealthConnectClient.getOrCreate(c)
        if (!client.permissionController.getGrantedPermissions().containsAll(permissions)) throw SecurityException("Permesso non concesso")
        val end = Instant.now()
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        if (!end.isAfter(start)) return null
        return client.aggregate(AggregateRequest(metrics = setOf(StepsRecord.COUNT_TOTAL),
            timeRangeFilter = TimeRangeFilter.between(start, end)))[StepsRecord.COUNT_TOTAL]
    }
}

@Composable
fun HealthConnectCard() {
    val c = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var steps by remember { mutableStateOf<Long?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val available = remember { runCatching { HealthConnectClient.getSdkStatus(c) }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE) }
    fun refresh() {
        busy = true
        steps = null
        status = ""
        scope.launch {
            try {
                steps = withContext(Dispatchers.IO) { HealthSteps.today(c) }
                if (steps == null) status = "Nessun dato di passi disponibile oggi."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { status = "Impossibile leggere i passi. Controlla il permesso e Connessione Salute." }
            finally { busy = false }
        }
    }
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        if (granted.containsAll(HealthSteps.permissions)) refresh()
        else { steps = null; status = "Permesso non concesso. Acqua continua a funzionare normalmente." }
    }
    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Connessione Salute", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (available == HealthConnectClient.SDK_AVAILABLE) {
                Text("Passi di oggi", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                Text(steps?.let { NumberFormat.getIntegerInstance(Locale.ITALY).format(it) } ?: "—", style = MaterialTheme.typography.headlineMedium)
                Text("I passi aiutano a leggere il contesto di attività; non determinano un obiettivo idrico.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Button(enabled = !busy, onClick = {
                    busy = true; steps = null; status = ""
                    scope.launch {
                        try {
                            val granted = withContext(Dispatchers.IO) {
                                HealthConnectClient.getOrCreate(c).permissionController.getGrantedPermissions()
                            }
                            if (granted.containsAll(HealthSteps.permissions)) refresh()
                            else { busy = false; launcher.launch(HealthSteps.permissions) }
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { busy = false; status = "Connessione Salute non disponibile." }
                    }
                }) { Text(if (busy) "Caricamento…" else "Aggiorna passi / collega") }
                TextButton(onClick = {
                    runCatching { c.startActivity(android.content.Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)) }
                        .onFailure { status = "Apri Connessione Salute dalle impostazioni Android." }
                }) { Text("Gestisci autorizzazioni") }
            } else {
                Text(if (available == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED)
                    "Installa o aggiorna Connessione Salute dal Play Store, poi riapri la schermata."
                    else "Connessione Salute non disponibile su questo dispositivo.", color = cs.onSurfaceVariant)
            }
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            Text("Solo lettura su richiesta. Nessun dato di salute inviato a Gemini o Drive.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            TextButton(onClick = { c.startActivity(android.content.Intent(c, HealthPrivacyActivity::class.java)) }) { Text("Informativa sui dati") }
        }
    }
}
