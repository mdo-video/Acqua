package app.acqua

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Light = lightColorScheme(
    primary = Color(0xFF00639B), onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE5FF), onPrimaryContainer = Color(0xFF001D32),
    background = Color(0xFFF3F7FA), surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1A1C1E), onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFDEE3EB), onSurfaceVariant = Color(0xFF41484D),
    surfaceContainer = Color(0xFFFFFFFF)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF98CBFF), onPrimary = Color(0xFF003354),
    primaryContainer = Color(0xFF004A77), onPrimaryContainer = Color(0xFFCDE5FF),
    background = Color(0xFF101A23), surface = Color(0xFF182630),
    onBackground = Color(0xFFE2E2E6), onSurface = Color(0xFFE2E2E6),
    surfaceVariant = Color(0xFF41484D), onSurfaceVariant = Color(0xFFC1C7CE),
    surfaceContainer = Color(0xFF20313E)
)

@Composable
fun App(m: Model, a: MainActivity) {
    val dark = when (m.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) Dark else Light) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            var tab by rememberSaveable { mutableStateOf(0) }
            var edit by rememberSaveable { mutableStateOf(false) }
            if (!m.profileDone || edit) {
                Profile(m, first = !m.profileDone) { edit = false }
            } else {
                val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (!imeOpen) NavigationBar {
                            listOf(
                                "Oggi" to Icons.Default.Home,
                                "Storico" to Icons.Default.DateRange,
                                "Assistente" to Icons.Default.Star,
                                "Opzioni" to Icons.Default.Settings
                            ).forEachIndexed { i, (t, ic) ->
                                NavigationBarItem(
                                    selected = tab == i, onClick = { tab = i },
                                    icon = { Icon(ic, contentDescription = null) }, label = { Text(t) }
                                )
                            }
                        }
                    }
                ) { pad ->
                    Box(Modifier.padding(pad)) {
                        when (tab) {
                            0 -> Today(m, a)
                            1 -> History(m, a)
                            2 -> Assistant(m, a)
                            else -> Options(m, a) { edit = true }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Profile(m: Model, first: Boolean, done: () -> Unit) {
    val c = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var kg by remember { mutableStateOf(m.weight.toString()) }
    var act by remember { mutableStateOf(m.activity) }
    val w = kg.toIntOrNull()?.coerceIn(30, 200) ?: 70
    var goal by remember { mutableStateOf(if (first) HydrationScience.DEFAULT_GOAL else m.goalMl) }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text("Il tuo profilo", style = MaterialTheme.typography.headlineMedium)
        Text("Scegli un obiettivo di registrazione, non una prescrizione medica.", color = cs.onSurfaceVariant)
        OutlinedTextField(
            value = kg, onValueChange = { kg = it.filter(Char::isDigit).take(3) },
            label = { Text("Peso (kg)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Text("Attività fisica (non modifica automaticamente l’obiettivo)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Bassa", "Media", "Alta").forEachIndexed { i, t ->
                FilterChip(selected = act == i, onClick = { act = i }, label = { Text(t) })
            }
        }
        Text("Riferimenti orientativi per adulti sani", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HydrationScience.referenceGoals.forEach { target ->
                FilterChip(selected = goal == target, onClick = { goal = target }, label = { Text("$target ml") })
            }
        }
        Text("EFSA indica circa 1,5–2 L di acqua da bere al giorno come riferimento generale. Il fabbisogno totale include anche il cibo. Segui eventuali indicazioni cliniche personali.", color = cs.onSurfaceVariant)
        Card(
            colors = CardDefaults.cardColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(24.dp)) {
                Text("Obiettivo giornaliero scelto")
                Text("$goal ml", style = MaterialTheme.typography.displaySmall)
                Text("Modificabile in ogni momento")
            }
        }
        Button(
            onClick = {
                m.weight = w; m.activity = act; m.goalMl = goal; m.profileDone = true
                m.save(); Reminder.schedule(c); done()
            },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("Continua") }
        if (first) {
            TextButton(
                onClick = { m.goalMl = HydrationScience.DEFAULT_GOAL; m.profileDone = true; m.save(); Reminder.schedule(c); done() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Salta (usa 1.750 ml)") }
        } else {
            TextButton(onClick = done, modifier = Modifier.fillMaxWidth()) { Text("Annulla") }
        }
    }
}

@Composable
fun Today(m: Model, a: MainActivity) {
    val cs = MaterialTheme.colorScheme
    // Ogni minuto aggiorna "adesso", così a mezzanotte la schermata riparte da zero
    var nowTick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            nowTick = System.currentTimeMillis()
        }
    }
    val currentTime = maxOf(nowTick, System.currentTimeMillis())
    val s = startOfDay(currentTime)
    val done = m.entries.filter { it.ts >= s && it.ts <= currentTime }.sumOf { it.eff }
    val prog by animateFloatAsState((done.toFloat() / m.goalMl).coerceIn(0f, 1f), label = "p")
    val hm = SimpleDateFormat("HH:mm", Locale.ITALY)
    var editing by remember { mutableStateOf<Entry?>(null) }
    var adding by remember { mutableStateOf(false) }
    val todays = m.entries.filter { it.ts in s..currentTime }
    val rawMl = todays.sumOf { it.ml }
    val remaining = (m.goalMl - done).coerceAtLeast(0)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Idratazione", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(SimpleDateFormat("EEEE d MMMM", Locale.ITALY).format(Date(currentTime)).replaceFirstChar { it.uppercase() },
                color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Obiettivo di oggi", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(if (remaining == 0) "Raggiunto" else "${done * 100 / m.goalMl}%", color = cs.primary, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.size(208.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxSize(),
                        strokeWidth = 13.dp, color = cs.primary, trackColor = cs.primary.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$done", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text("ml analcolici", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Text("di ${m.goalMl} ml", color = cs.onSurfaceVariant)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Mancano", "$remaining ml", Modifier.weight(1f))
                    MetricTile("Volume totale", "$rawMl ml", Modifier.weight(1f))
                }
                Text(if (remaining == 0) "Hai raggiunto il tuo obiettivo. Nessun recupero necessario."
                    else "Distribuisci le bevute durante la giornata.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        Text("Aggiungi acqua", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(150, 250, 500).forEach { ml ->
                Button(onClick = { a.add(ml) }, modifier = Modifier.weight(1f).height(60.dp),
                    shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(4.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("+$ml", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("ml", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Altra quantità o bevanda")
        }
        ContextCard(m, currentTime)
        HydrationCoachCard(m, currentTime)
        if (m.favs.isNotEmpty()) {
            Text("Preferiti", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            m.favs.chunked(2).forEach { rowFavs ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowFavs.forEach { fv ->
                        Surface(shape = RoundedCornerShape(16.dp), color = cs.surfaceContainer,
                            modifier = Modifier.weight(1f).clickable { a.add(fv.second, kind = fv.kind) }) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(fv.first, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${fv.second} ml · ${DRINKS.getOrElse(fv.kind) { DRINKS[0] }.label}",
                                    color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (rowFavs.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        m.lastAdded?.let { last ->
            LaunchedEffect(last) {
                delay(6000)
                if (m.lastAdded == last) m.lastAdded = null
            }
            Surface(
                shape = RoundedCornerShape(12.dp), color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) {
                Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Aggiunti ${last.ml} ml" + (if (last.kind != 0) " (${last.drink.label.lowercase()})" else ""), Modifier.weight(1f))
                    TextButton(onClick = { a.remove(last) }) { Text("Annulla") }
                }
            }
        }
        if (m.notify) {
            val paused = m.snoozeUntil > currentTime
            Surface(shape = RoundedCornerShape(22.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Promemoria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(when {
                                remaining == 0 -> "Obiettivo raggiunto"
                                paused -> "In pausa fino alle ${hm.format(Date(m.snoozeUntil))}"
                                else -> "Prossimo previsto: ${Reminder.nextTime(m)}"
                            }, color = cs.onSurfaceVariant)
                        }
                    }
                    if (remaining > 0) {
                        if (paused) TextButton(onClick = { Reminder.resume(a) }) { Text("Riprendi") }
                        else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(15, 30, 60).forEach { minutes ->
                                OutlinedButton(onClick = { Reminder.snooze(a, minutes) },
                                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                                    Text("Pausa ${minutes}m", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
        TodayWeek(m, currentTime)
        StreakCard(m)
        WeatherCard(m)
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Bevute di oggi · ${todays.size}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { adding = true }) { Text("Altro orario") }
        }
        if (todays.isEmpty()) Text("Nessuna bevuta registrata oggi.", color = cs.onSurfaceVariant)
        todays.sortedByDescending { it.ts }.forEach { e ->
            Surface(
                shape = RoundedCornerShape(12.dp), color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                Row(
                    Modifier.clickable { editing = e }.padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        Text("${e.ml} ml", fontWeight = FontWeight.SemiBold)
                        Text(e.drink.label, color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(hm.format(Date(e.ts)), color = cs.onSurfaceVariant)
                    IconButton(onClick = { a.remove(e) }) { Icon(Icons.Default.Delete, contentDescription = "Elimina") }
                }
            }
        }
        editing?.let { e ->
            EntryDialog(
                initial = e, dayStart = s, onDismiss = { editing = null },
                onSave = { ml, ts, k -> a.edit(e, ml, ts, k); editing = null },
                onDelete = { a.remove(e); editing = null }
            )
        }
        if (adding) {
            EntryDialog(
                initial = null, dayStart = s, onDismiss = { adding = false },
                onSave = { ml, ts, k -> a.add(ml, ts, k); adding = false }
            )
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = cs.primary.copy(alpha = 0.08f)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TodayWeek(m: Model, now: Long) {
    val cs = MaterialTheme.colorScheme
    val days = (6 downTo 0).map { offset -> Calendar.getInstance().apply {
        timeInMillis = now; add(Calendar.DAY_OF_YEAR, -offset)
    }.timeInMillis }
    val totals = m.entries.filter { it.ts <= now }.groupBy { startOfDay(it.ts) }.mapValues { it.value.sumOf { e -> e.eff } }
    Surface(shape = RoundedCornerShape(22.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Ultimi 7 giorni", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                days.forEach { day ->
                    val total = totals[startOfDay(day)] ?: 0
                    val ratio = (total.toFloat() / m.goalAt(day).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(72.dp).fillMaxWidth(0.65f).clip(RoundedCornerShape(8.dp))
                            .background(cs.primary.copy(alpha = 0.10f)), contentAlignment = Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(ratio).background(cs.primary.copy(alpha = if (day == days.last()) 1f else 0.65f)))
                        }
                        Text(SimpleDateFormat("EE", Locale.ITALY).format(Date(day)).take(2),
                            style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }
            Text("Ogni barra mostra la percentuale dell'obiettivo del giorno.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Aggiunge o modifica una bevuta: quantità, tipo di bevanda e orario
@Composable
fun EntryDialog(
    initial: Entry?,
    dayStart: Long,
    onDismiss: () -> Unit,
    onSave: (Int, Long, Int) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val day = if (initial != null) startOfDay(initial.ts) else dayStart
    val now = System.currentTimeMillis()
    val base = initial?.ts ?: if (startOfDay(now) == day) now else day + 12 * 3_600_000L
    val cal = Calendar.getInstance().apply { timeInMillis = base }
    var h by remember { mutableStateOf(cal.get(Calendar.HOUR_OF_DAY)) }
    var mi by remember { mutableStateOf(cal.get(Calendar.MINUTE)) }
    var ml by remember { mutableStateOf((initial?.ml ?: 250).toString()) }
    var kind by remember { mutableStateOf(initial?.kind ?: 0) }
    val v = ml.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Aggiungi bevuta" else "Modifica bevuta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = ml, onValueChange = { ml = it.filter(Char::isDigit).take(4) },
                    label = { Text("Quantità (ml)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DRINKS.forEachIndexed { i, d ->
                        FilterChip(selected = kind == i, onClick = { kind = i }, label = { Text(d.label) })
                    }
                }
                if (kind != 0) {
                    Text(
                        if (kind == 4) "Registrato nello storico, escluso dall’obiettivo analcolico." else "Il volume registrato conta per intero. Non significa acqua pura o assorbita.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Step("Ora", "%02d".format(h), { h = (h + 23) % 24 }, { h = (h + 1) % 24 })
                Step("Minuti", "%02d".format(mi), { mi = (mi + 55) % 60 }, { mi = (mi + 5) % 60 })
            }
        },
        confirmButton = {
            TextButton(
                enabled = v != null && v in 1..5000,
                onClick = {
                    val t = Calendar.getInstance().apply {
                        timeInMillis = day
                        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, mi)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    // Non si registra nel futuro
                    onSave(v ?: 0, minOf(t, System.currentTimeMillis()), kind)
                }
            ) { Text("Salva") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Elimina") }
                TextButton(onClick = onDismiss) { Text("Annulla") }
            }
        }
    )
}

@Composable
fun History(m: Model, a: MainActivity) {
    val cs = MaterialTheme.colorScheme
    var range by rememberSaveable { mutableStateOf(7) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var adding by remember { mutableStateOf(false) }
    val f = SimpleDateFormat("yyyyMMdd", Locale.ITALY)
    val totals = m.entries.groupBy { f.format(Date(it.ts)) }.mapValues { en -> en.value.sumOf { it.eff } }
    val days = ((range - 1) downTo 0).map { Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -it) }.time }
    val vals = days.map { totals[f.format(it)] ?: 0 }
    // Medie e conteggi partono dal primo giorno in cui hai usato l'app
    val first = m.firstDay()
    val counted = if (first == 0L) 0 else days.count { startOfDay(it.time) >= first }
    val nDays = if (counted == 0) range else counted
    val top = maxOf(m.goalMl, vals.max()).toFloat()
    // Giorno toccato nel grafico (-1 = nessuno); si riazzera cambiando periodo
    var sel by rememberSaveable { mutableStateOf(-1) }
    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        Text("Statistiche", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Le tue abitudini di idratazione", color = cs.onSurfaceVariant)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7, 30).forEach { r ->
                FilterChip(selected = range == r, onClick = { range = r; sel = -1 }, label = { Text("$r giorni") })
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 24.dp).height(190.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEachIndexed { i, d ->
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable { sel = if (sel == i) -1 else i },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        Modifier.fillMaxWidth(if (range == 7) 0.6f else 0.7f).height((150f * vals[i] / top).dp + 2.dp)
                            .background(
                                when {
                                    sel == i -> cs.tertiary
                                    vals[i] >= m.goalAt(d.time) -> cs.primary
                                    else -> cs.primary.copy(alpha = 0.45f)
                                },
                                RoundedCornerShape(if (range == 7) 6.dp else 2.dp)
                            )
                    )
                    Text(
                        if (range == 7) SimpleDateFormat("EEE", Locale.ITALY).format(d).take(3)
                        else if (i % 5 == 0) SimpleDateFormat("d", Locale.ITALY).format(d) else " ",
                        color = cs.onSurfaceVariant, softWrap = false, overflow = TextOverflow.Visible,
                        style = if (range == 7) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        if (sel in days.indices) {
            val d = days[sel]
            val goalD = m.goalAt(d.time)
            val key = f.format(d)
            val dayEntries = m.entries.filter { f.format(Date(it.ts)) == key }.sortedBy { it.ts }
            val hm = SimpleDateFormat("HH:mm", Locale.ITALY)
            Surface(
                shape = RoundedCornerShape(16.dp), color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        SimpleDateFormat("EEEE d MMMM", Locale.ITALY).format(d).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "${litri(vals[sel])} L su ${litri(goalD)} L · ${vals[sel] * 100 / goalD}%",
                        color = if (vals[sel] >= goalD) cs.primary else cs.onSurfaceVariant
                    )
                    if (dayEntries.isEmpty()) {
                        Text("Nessuna bevuta registrata", color = cs.onSurfaceVariant)
                    } else {
                        dayEntries.forEach { e ->
                            Text(
                                "${hm.format(Date(e.ts))}  ·  ${e.ml} ml" + (if (e.kind != 0) " · ${e.drink.label}" else ""),
                                Modifier.fillMaxWidth().clickable { editing = e }.padding(vertical = 6.dp),
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = { adding = true }) { Text("Aggiungi bevuta") }
                }
            }
            editing?.let { e ->
                EntryDialog(
                    initial = e, dayStart = startOfDay(d.time), onDismiss = { editing = null },
                    onSave = { ml, ts, k -> a.edit(e, ml, ts, k); editing = null },
                    onDelete = { a.remove(e); editing = null }
                )
            }
            if (adding) {
                EntryDialog(
                    initial = null, dayStart = startOfDay(d.time), onDismiss = { adding = false },
                    onSave = { ml, ts, k -> a.add(ml, ts, k); adding = false }
                )
            }
        }
        val now = System.currentTimeMillis()
        val periodEntries = m.entries.filter { it.ts in startOfDay(days.first().time)..now }
        val goalDays = days.indices.count { vals[it] >= m.goalAt(days[it].time) }
        Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Media al giorno", "${litri(vals.sum() / nDays)} L", Modifier.weight(1f))
            MetricTile("Obiettivi", if (counted == 0) "—" else "$goalDays/$nDays", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Liquidi totali", "${litri(periodEntries.sumOf { it.ml })} L", Modifier.weight(1f))
            MetricTile("Registrazioni", "${periodEntries.size}", Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))
        Sect("Bevande nel periodo") {
            val totalRaw = periodEntries.sumOf { it.ml }
            if (totalRaw == 0) Text("Nessuna bevanda registrata.", color = cs.onSurfaceVariant)
            else periodEntries.groupBy { it.kind }.entries.sortedByDescending { item -> item.value.sumOf { it.ml } }.forEach { item ->
                val volume = item.value.sumOf { it.ml }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(DRINKS.getOrElse(item.key) { DRINKS[0] }.label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text("$volume ml · ${volume * 100 / totalRaw}%")
                }
                LinearProgressIndicator(progress = { volume.toFloat() / totalRaw }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(8.dp)))
                Text("${item.value.sumOf { it.eff }} ml analcolici", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("Le bevande analcoliche sono conteggiate per volume; l’alcol resta nello storico. I dati storici sono ricalcolati con la nuova convenzione.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 12.dp))
        BadgesSection(m)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RangeDialog(onDismiss: () -> Unit, onPick: (Long, Long) -> Unit) {
    val st = rememberDateRangePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val s0 = st.selectedStartDateMillis
                val e0 = st.selectedEndDateMillis
                if (s0 != null) onPick(s0, e0 ?: s0)
            }) { Text("Conferma") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } }
    ) {
        DateRangePicker(state = st, modifier = Modifier.height(480.dp))
    }
}

@Composable
fun Sect(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title, style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}

@Composable
fun Step(label: String, value: String, minus: () -> Unit, plus: () -> Unit, enabled: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = if (enabled) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.5f))
        Surface(shape = RoundedCornerShape(50), color = cs.surfaceVariant.copy(alpha = if (enabled) 0.6f else 0.3f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = minus, enabled = enabled, modifier = Modifier.size(40.dp)) {
                    Text("−", style = MaterialTheme.typography.titleLarge)
                }
                Text(value, Modifier.width(60.dp), textAlign = TextAlign.Center)
                IconButton(onClick = plus, enabled = enabled, modifier = Modifier.size(40.dp)) {
                    Text("+", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
fun Options(m: Model, a: MainActivity, editProfile: () -> Unit) {
    val c = LocalContext.current
    val cs = MaterialTheme.colorScheme
    fun commit() { m.save(); Reminder.schedule(c) }
    var section by rememberSaveable { mutableStateOf(0) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Impostazioni", style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 24.dp, start = 4.dp)
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Profilo", "Promemoria", "Bevande", "Dati", "App", "Giornata").forEachIndexed { index, label ->
                FilterChip(selected = section == index, onClick = { section = index }, label = { Text(label) })
            }
        }
        if (section == 5) ContextCard(m, System.currentTimeMillis(), compact = false)
        if (section == 0) Sect("Tema") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Sistema", "Chiaro", "Scuro").forEachIndexed { i, t ->
                    FilterChip(selected = m.theme == i, onClick = { m.theme = i; m.save() }, label = { Text(t) })
                }
            }
        }
        if (section == 0) Sect("Obiettivo") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${litri(m.goalMl)} L al giorno", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = editProfile) { Text("Modifica profilo") }
            }
        }
        if (section == 0) Sect("Obiettivo manuale") {
            var manual by remember(m.goalMl) { mutableStateOf(m.goalMl.toString()) }
            OutlinedTextField(value = manual, onValueChange = { manual = it.filter(Char::isDigit).take(4) }, label = { Text("Obiettivo (ml)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            Button(enabled = manual.toIntOrNull()?.let { it in 1000..6000 } == true, onClick = { m.goalMl = manual.toInt(); commit() }) { Text("Salva obiettivo") }
            Text("Il tuo obiettivo resta invariato finché non lo modifichi. Riferimento generale: 1.500–2.000 ml; non è una prescrizione. In caso di restrizioni di liquidi, segui il medico.", color = cs.onSurfaceVariant)
            val sourceUri = androidx.compose.ui.platform.LocalUriHandler.current
            TextButton(onClick = { sourceUri.openUri("https://www.efsa.europa.eu/it/safe2eat/your-nutrition-needs") }) { Text("Fonte EFSA") }
            TextButton(onClick = { sourceUri.openUri("https://www.nhs.uk/live-well/eat-well/food-guidelines-and-food-labels/water-drinks-nutrition/") }) { Text("Fonte NHS") }
        }
        if (section == 1) Sect("Hydration Coach") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Suggerimenti adattivi", Modifier.weight(1f))
                Switch(checked = m.coachOn, onCheckedChange = { m.coachOn = it; commit() })
            }
            Text("Per adulti sani, senza limiti di liquidi prescritti. Non forza il recupero e non modifica il tuo obiettivo. Puoi disattivarlo in ogni momento.", color = cs.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Personalizzazione AI automatica", Modifier.weight(1f))
                Switch(checked = m.coachAiAuto, enabled = m.coachOn, onCheckedChange = { m.coachAiAuto = it; commit() })
            }
            Text("Con il tuo consenso, Gemini riceve al massimo una volta al giorno percentuali aggregate per fascia oraria, numero di giorni registrati e ritmo abituale. Non riceve nomi, singole bevute o posizione. Può consumare quota API.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        if (section == 1) Sect("Promemoria") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Notifiche", Modifier.weight(1f))
                Switch(checked = m.notify, onCheckedChange = { m.notify = it; commit() })
            }
            Text("Orari standard. Per modalità lavoro e riposo usa Giornata.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Step("Dalle", "%02d:00".format(m.startH),
                { if (m.startH > 5) { m.startH--; commit() } },
                { if (m.startH < m.endH - 1) { m.startH++; commit() } }, enabled = m.notify)
            Step("Alle", "%02d:00".format(m.endH),
                { if (m.endH > m.startH + 1) { m.endH--; commit() } },
                { if (m.endH < 23) { m.endH++; commit() } }, enabled = m.notify)
            Step(if (m.coachOn) "Ritmo di base (coach adattivo)" else "Ritmo indicativo", fmtMin(m.everyMin),
                { if (m.everyMin > 30) { m.everyMin -= 30; commit() } },
                { if (m.everyMin < 360) { m.everyMin += 30; commit() } }, enabled = m.notify)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pausa senza promemoria", Modifier.weight(1f))
                Switch(checked = m.quietOn, onCheckedChange = { m.quietOn = it; commit() }, enabled = m.notify)
            }
            if (m.quietOn) {
                Step("Pausa dalle", "%02d:00".format(m.quietFrom),
                    { if (m.quietFrom > 5) { m.quietFrom--; commit() } },
                    { if (m.quietFrom < 22) { m.quietFrom++; if (m.quietTo <= m.quietFrom) m.quietTo = m.quietFrom + 1; commit() } },
                    enabled = m.notify)
                Step("Pausa alle", "%02d:00".format(m.quietTo),
                    { if (m.quietTo > m.quietFrom + 1) { m.quietTo--; commit() } },
                    { if (m.quietTo < 23) { m.quietTo++; commit() } }, enabled = m.notify)
            }
            if (m.notify) {
                Text("Prossimo promemoria previsto: ${Reminder.nextTime(m)}", color = cs.onSurfaceVariant)
                if (m.snoozeUntil > System.currentTimeMillis()) TextButton(onClick = { Reminder.resume(c) }) { Text("Termina pausa temporanea") }
            }
        }
        if (section == 2) Sect("Bevande preferite") {
            if (m.favs.isEmpty()) {
                Text("Nessuna. Aggiungila qui o chiedilo all'assistente, per esempio: la mia borraccia è da 750 ml.", color = cs.onSurfaceVariant)
            }
            m.favs.forEachIndexed { i, fv ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fv.first + " · " + fv.second + " ml · " + DRINKS[fv.kind].label, Modifier.weight(1f))
                    IconButton(onClick = { m.favs = m.favs.filterIndexed { j, _ -> j != i }; m.save() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Elimina")
                    }
                }
            }
            if (m.favs.size < 6) {
                var fname by remember { mutableStateOf("") }
                var fml by remember { mutableStateOf("") }
                var fkind by remember { mutableStateOf(0) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = fname, onValueChange = { fname = it.take(16) }, label = { Text("Nome") },
                        singleLine = true, modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = fml, onValueChange = { fml = it.filter(Char::isDigit).take(4) }, label = { Text("ml") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DRINKS.forEachIndexed { i, d -> FilterChip(selected = fkind == i, onClick = { fkind = i }, label = { Text(d.label) }) }
                }
                Button(onClick = {
                    val v = fml.toIntOrNull()
                    if (fname.isNotBlank() && v != null && v in 20..5000) {
                        m.favs = m.favs + Favorite(fname.trim(), v, fkind)
                        m.save()
                        fname = ""
                        fml = ""
                    }
                }) { Text("Aggiungi") }
            }
        }
        if (section == 2) Sect("Liquidi nella notifica") {
            Text("Compaiono col tasto Altro nella notifica (massimo 4). Le quantità sono sempre quelle della notifica.", color = cs.onSurfaceVariant)
            m.liquids.forEachIndexed { i, lq ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(lq.name + " · " + DRINKS.getOrElse(lq.kind) { DRINKS[0] }.label.lowercase(), Modifier.weight(1f))
                    IconButton(onClick = { m.liquids = m.liquids.filterIndexed { j, _ -> j != i }; m.save() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Elimina")
                    }
                }
            }
            if (m.liquids.size < 4) {
                var lname by remember { mutableStateOf("") }
                var lkind by remember { mutableStateOf(1) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = lname, onValueChange = { lname = it.take(16) }, label = { Text("Nome") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DRINKS.forEachIndexed { i, d ->
                        if (i > 0) FilterChip(selected = lkind == i, onClick = { lkind = i }, label = { Text(d.label.substringBefore(" ")) })
                    }
                }
                Button(onClick = {
                    // Senza nome usa l'etichetta del tipo scelto
                    val name = lname.trim().ifBlank { DRINKS.getOrElse(lkind) { DRINKS[0] }.label.substringBefore(" ") }
                    if (m.liquids.size < 4 && name.isNotBlank()) {
                        m.liquids = m.liquids + Liquid(name, 0, lkind)
                        m.save()
                        lname = ""
                    }
                }) { Text("Aggiungi") }
            }
        }
        if (section == 3) Sect("Report") {
            var preset by remember { mutableStateOf(1) }
            var custom by remember { mutableStateOf<Period?>(null) }
            var picker by remember { mutableStateOf(false) }
            val names = listOf("7 giorni", "30 giorni", "Questo mese", "Mese scorso", custom?.label ?: "Personalizzato")
            fun current(): Period = when (preset) {
                0 -> Periods.lastDays(7)
                1 -> Periods.lastDays(30)
                2 -> Periods.thisMonth()
                3 -> Periods.lastMonth()
                else -> custom ?: Periods.lastDays(30)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0..2).forEach { i -> FilterChip(selected = preset == i, onClick = { preset = i }, label = { Text(names[i]) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = preset == 3, onClick = { preset = 3 }, label = { Text(names[3]) })
                FilterChip(selected = preset == 4, onClick = { picker = true }, label = { Text(names[4], maxLines = 1, overflow = TextOverflow.Ellipsis) })
            }
            Text("PDF con grafico e dettaglio giorno per giorno, oppure CSV per Excel", color = cs.onSurfaceVariant)
            if (m.reportStatus.isNotEmpty()) Text(m.reportStatus, color = cs.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { a.exportPdf(current()) }) { Text("Esporta PDF") }
                OutlinedButton(onClick = { a.exportCsv(current()) }) { Text("Esporta CSV") }
            }
            OutlinedButton(onClick = { a.exportCsv(current(), detail = true) }) { Text("CSV singole bevute") }
            if (picker) {
                RangeDialog(
                    onDismiss = { picker = false },
                    onPick = { s0, e0 -> custom = Periods.custom(s0, e0); preset = 4; picker = false }
                )
            }
        }
        if (section == 4) Sect("Assistente AI (Gemini)") {
            OutlinedTextField(
                value = m.aiKey, onValueChange = { m.aiKey = it.trim(); m.save() },
                label = { Text("Chiave API") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = m.aiModel, onValueChange = { m.aiModel = it.trim(); m.save() },
                label = { Text("Modello") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Text("Incolla la chiave API di Google AI Studio. Se il modello non è più disponibile, cambia il nome qui.", color = cs.onSurfaceVariant)
        }
        if (section == 0) Sect("Meteo") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Consigli in base al meteo", Modifier.weight(1f))
                Switch(checked = m.weatherOn, onCheckedChange = { m.weatherOn = it; m.save(); if (it) a.enableWeather() })
            }
            if (m.wxStatus.isNotEmpty()) Text(m.wxStatus, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (section == 3) Sect("Account Google") {
            if (m.syncStatus.isNotEmpty()) Text(m.syncStatus, color = cs.onSurfaceVariant)
            Button(onClick = { a.startSync() }) { Text(if (m.linked) "Sincronizza ora" else "Accedi e sincronizza") }
        }
        if (section == 4) Sect("App") {
            val p = m.updProgress
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Versione ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                if (p == null && m.updStatus.isNotEmpty()) {
                    Text(m.updStatus, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
            }
            if (p != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (p < 0) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth())
                    }
                    Text(
                        if (p < 0) "Preparazione del download…" else "Download in corso: $p%",
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { a.checkUpdate() }, enabled = p == null) { Text("Controlla aggiornamenti") }
                if (m.updateUrl != null) {
                    Button(onClick = { a.installUpdate() }, enabled = p == null) { Text("Installa") }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun Assistant(m: Model, a: MainActivity) {
    val cs = MaterialTheme.colorScheme
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Chat", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
                    Button(
                        onClick = { m.newChat(); scope.launch { drawer.close() } },
                        enabled = !m.aiBusy, modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Nuova chat")
                    }
                    if (m.convs.isEmpty()) Text("Nessuna chat salvata", color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                    m.convs.forEach { cv ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (cv.id == m.curId) cs.primaryContainer else cs.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { m.openChat(cv.id); scope.launch { drawer.close() } },
                                    enabled = !m.aiBusy, modifier = Modifier.weight(1f)
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(cv.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            SimpleDateFormat("d MMM HH:mm", Locale.ITALY).format(Date(cv.ts)),
                                            style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { m.deleteChat(cv.id); if (m.linked) a.startSync() }, enabled = !m.aiBusy) {
                                    Icon(Icons.Default.Delete, contentDescription = "Elimina chat")
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        var text by remember { mutableStateOf("") }
        var menu by remember { mutableStateOf(false) }
        val scroll = rememberScrollState()
        LaunchedEffect(m.chat.size, m.aiBusy) { scroll.animateScrollTo(scroll.maxValue) }
        Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 20.dp).padding(top = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { scope.launch { drawer.open() } }) {
                    Icon(Icons.Default.Menu, contentDescription = "Chat")
                }
                Text("Assistente", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = { m.newChat() }, enabled = !m.aiBusy) {
                    Icon(Icons.Default.Add, contentDescription = "Nuova chat")
                }
            }
            if (m.chat.isEmpty()) {
                Text(
                    if (m.aiKey.isBlank()) "Puoi registrare bevande con una frase anche offline. Per le funzioni avanzate aggiungi la chiave API in Opzioni > App."
                    else "Scrivi cosa hai bevuto, manda una foto o chiedi di cambiare qualcosa",
                    color = cs.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                m.chat.forEach { (user, t) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (user) cs.primaryContainer else cs.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(0.85f).align(if (user) Alignment.End else Alignment.Start)
                    ) { Text(t, Modifier.padding(12.dp)) }
                }
                if (m.aiBusy) Text("...", color = cs.onSurfaceVariant)
            }
            m.proposal?.let { pml ->
                Surface(
                    shape = RoundedCornerShape(14.dp), color = cs.primaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${pml.ml} ml · ${DRINKS[pml.kind].label}", Modifier.weight(1f))
                        Button(
                            onClick = { a.add(pml.ml, kind = pml.kind); m.proposal = null; m.addMsg(false, "Registrati ${pml.ml} ml di ${DRINKS[pml.kind].label.lowercase()}.") },
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) { Text("Registra") }
                        TextButton(onClick = { m.proposal = null }) { Text("Ignora") }
                    }
                }
            }
            if (m.pendingActions.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(14.dp), color = cs.primaryContainer, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Azioni da confermare")
                        m.pendingActions.forEach { action -> Text(actionSummary(action), style = MaterialTheme.typography.bodySmall) }
                        Row {
                            Button(onClick = { a.confirmAiActions() }) { Text("Conferma") }
                            TextButton(onClick = { m.pendingActions = emptyList() }) { Text("Annulla") }
                        }
                    }
                }
            }
            if (m.confirmClear) {
                Surface(
                    shape = RoundedCornerShape(14.dp), color = cs.errorContainer,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Cancellare tutte le bevute di oggi?", Modifier.weight(1f), color = cs.onErrorContainer)
                        Button(
                            onClick = { a.clearToday() },
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) { Text("Cancella") }
                        TextButton(onClick = { m.confirmClear = false }) { Text("Annulla") }
                    }
                }
            }
            m.pendingPhoto?.let { bmp ->
                Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        bitmap = bmp.asImageBitmap(), contentDescription = "Foto allegata",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Text("Foto allegata", Modifier.weight(1f).padding(start = 12.dp), color = cs.onSurfaceVariant)
                    IconButton(onClick = { m.pendingPhoto = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Rimuovi foto")
                    }
                }
            }
            Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    placeholder = { Text(if (m.pendingPhoto != null) "Aggiungi un commento" else "Es. ho bevuto 330 ml") },
                    maxLines = 3, modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                OutlinedButton(
                    onClick = { a.listen() }, enabled = !m.aiBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp), modifier = Modifier.height(48.dp)
                ) { Text("🎤") }
                Spacer(Modifier.width(6.dp))
                Box {
                    OutlinedButton(
                        onClick = { menu = true }, enabled = !m.aiBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp), modifier = Modifier.height(48.dp)
                    ) { Text("📷") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Scatta una foto") }, onClick = { menu = false; a.takePhoto() })
                        DropdownMenuItem(text = { Text("Scegli dalla galleria") }, onClick = { menu = false; a.pickPhoto() })
                    }
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = { a.askAi(text.trim()); text = "" },
                    enabled = !m.aiBusy && (text.isNotBlank() || m.pendingPhoto != null),
                    contentPadding = PaddingValues(horizontal = 14.dp), modifier = Modifier.height(48.dp)
                ) { Text("Invia") }
            }
        }
    }
}
