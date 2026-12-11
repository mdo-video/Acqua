package app.acqua

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.content.FileProvider
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val vm: AcquaViewModel by viewModels()
    lateinit var model: Model

    private val authLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        try {
            val res = Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(r.data)
            vm.sync(res.accessToken ?: "")
        } catch (e: Exception) {
            vm.syncing = false
            model.syncStatus = "Accesso annullato"
        }
    }
    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val t = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (r.resultCode == RESULT_OK && !t.isNullOrBlank()) askAi(t)
    }
    private var photoUri: Uri? = null
    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = photoUri
        if (ok && u != null) attach(u)
    }
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) attach(uri)
    }
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        model = vm.model
        vm.attach { onAiResult(it) }
        if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        Reminder.schedule(this)
        setContent { App(model, this) }
        // Se la sync deve ripartire (ci sono state modifiche mentre girava), la rilancia l'Activity
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { vm.resync.collect { startSync(allowPrompt = false) } }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    delay(300_000L)
                    if (model.linked && !vm.syncing) startSync(allowPrompt = false)
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    delay(30 * 60_000L)
                    if (model.weatherOn) vm.refreshWeather()
                }
            }
        }
        // Solo al primo avvio, non a ogni rotazione dello schermo
        if (!vm.started) {
            vm.started = true
            vm.checkUpdate()
            lifecycleScope.launch(Dispatchers.IO) { Update.cleanInstalledCache(applicationContext) }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::model.isInitialized && model.linked) startSync(allowPrompt = false)
        if (::model.isInitialized && model.weatherOn) vm.refreshWeather()
    }

    override fun onDestroy() {
        vm.detach()
        super.onDestroy()
    }

    private val locLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.refreshWeather(force = true) else { model.weatherOn = false; model.save(); model.wxStatus = "Permesso posizione negato" }
    }

    fun enableWeather() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) vm.refreshWeather(force = true)
        else locLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    fun refreshWeather() = vm.refreshWeather(force = true)

    fun checkUpdate() = vm.checkUpdate()

    fun add(ml: Int, ts: Long = System.currentTimeMillis(), kind: Int = 0, productName: String? = null) {
        model.lastAdded = model.addEntry(ml, ts, kind, productName)
        if (model.linked) startSync(allowPrompt = false)
    }

    // Una modifica è una cancellazione più una nuova bevuta: così la sync la propaga come le altre
    fun edit(old: Entry, ml: Int, ts: Long, kind: Int, productName: String? = old.productName) {
        if (model.lastAdded == old) model.lastAdded = null
        model.editEntry(old, ml, ts, kind, productName)
        if (model.linked) startSync(allowPrompt = false)
    }

    fun clearToday() {
        val m = model
        val s = startOfDay(System.currentTimeMillis())
        val toRemove = m.entries.filter { it.ts >= s && it.ts <= System.currentTimeMillis() }.map { it.ts }.toSet()
        m.replaceEntries(m.entries.filter { it.ts !in toRemove }, toRemove)
        m.lastAdded = null
        m.confirmClear = false
        m.save()
        if (m.linked) startSync(allowPrompt = false)
    }

    fun remove(e: Entry) {
        model.replaceEntries(model.entries - e, setOf(e.ts))
        if (model.lastAdded == e) model.lastAdded = null
        model.save()
        if (model.linked) startSync(allowPrompt = false)
    }

    fun startSync(allowPrompt: Boolean = true) {
        if (vm.syncing) { vm.again = true; return }
        vm.syncing = true
        val req = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.appdata"))).build()
        Identity.getAuthorizationClient(this).authorize(req)
            .addOnSuccessListener { res ->
                if (res.hasResolution()) {
                    if (!allowPrompt) { vm.syncing = false; model.syncStatus = "Ricollega Google Drive nelle impostazioni"; return@addOnSuccessListener }
                    authLauncher.launch(IntentSenderRequest.Builder(res.pendingIntent!!.intentSender).build())
                } else vm.sync(res.accessToken ?: "")
            }
            .addOnFailureListener {
                vm.syncing = false
                model.syncStatus = "Sync non disponibile: ${it.message}"
            }
    }

    fun installUpdate() {
        val u = model.updateUrl ?: return
        if (!packageManager.canRequestPackageInstalls()) {
            startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            model.updStatus = "Consenti l'installazione e riprova"
            return
        }
        model.updStatus = ""
        model.updProgress = -1
        lifecycleScope.launch {
            try {
                val f = withContext(Dispatchers.IO) {
                    Update.download(this@MainActivity, u) { p -> runOnUiThread { model.updProgress = p } }
                }
                model.updProgress = null
                Update.install(this@MainActivity, f)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                model.updProgress = null
                model.updStatus = "Errore: ${e.message}"
            }
        }
    }

    private fun shareFile(f: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fp", f)
        val send = Intent(Intent.ACTION_SEND).setType(mime)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("", uri)
        val chooser = Intent.createChooser(send, title)
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(chooser)
    }

    fun exportPdf(per: Period = Periods.lastDays(30)) {
        model.reportStatus = "Creo il report..."
        lifecycleScope.launch {
            try {
                val f = withContext(Dispatchers.IO) { Report.build(this@MainActivity, model, per) }
                shareFile(f, "application/pdf", "Condividi il report")
                model.reportStatus = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                model.reportStatus = "Errore report: ${e.message}"
            }
        }
    }

    fun exportCsv(per: Period = Periods.lastDays(30), detail: Boolean = false) {
        model.reportStatus = "Creo il file CSV..."
        lifecycleScope.launch {
            try {
                val f = withContext(Dispatchers.IO) { if (detail) Report.csvEntries(this@MainActivity, model, per) else Report.csv(this@MainActivity, model, per) }
                shareFile(f, "text/csv", "Condividi il CSV")
                model.reportStatus = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                model.reportStatus = "Errore CSV: ${e.message}"
            }
        }
    }


    // ---------- Assistente AI ----------

    fun listen() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "it-IT")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Parla ora")
        try {
            voiceLauncher.launch(i)
        } catch (e: Exception) {
            model.addMsg(false, "Riconoscimento vocale non disponibile su questo telefono.")
        }
    }

    fun takePhoto() {
        val f = File(cacheDir, "foto.jpg")
        f.delete()
        f.createNewFile()
        val uri = FileProvider.getUriForFile(this, "$packageName.fp", f)
        photoUri = uri
        try {
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            model.addMsg(false, "Fotocamera non disponibile.")
        }
    }

    fun pickPhoto() {
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun attach(uri: Uri) {
        lifecycleScope.launch {
            val b = withContext(Dispatchers.IO) { Media.load(this@MainActivity, uri) }
            if (b != null) model.pendingPhoto = b else model.addMsg(false, "Non riesco a leggere la foto.")
        }
    }

    fun askAi(text: String) {
        if (model.aiBusy) return
        val photo = model.pendingPhoto
        model.pendingPhoto = null
        model.pendingActions = emptyList()
        model.proposal = null
        if (text.isBlank() && photo == null) return
        val shown = if (photo != null) "📷 " + text.ifBlank { "Foto" } else text
        model.addMsg(true, shown)
        if (photo == null) {
            val goal = AssistantPolicy.explicitGoal(text)
            if (goal != null) {
                model.pendingActions = listOf(JSONObject().put("type", "set_goal").put("ml", goal))
                model.addMsg(false, "Puoi modificare il tuo obiettivo registrato a $goal ml. Conferma solo se è adatto alle tue esigenze.")
                return
            }
            val previous = model.chat.dropLast(1).lastOrNull { it.first }?.second.orEmpty()
            if (AssistantPolicy.isIntakeQuestion(text) || (AssistantPolicy.isFollowUp(text) && AssistantPolicy.isIntakeQuestion(previous))) {
                model.addMsg(false, AssistantPolicy.intakeReply(model.goalMl))
                return
            }
            val drinks = DrinkCatalog.parse(text)
            if (drinks != null) {
                model.pendingActions = drinks.map { d -> JSONObject().put("type", "add").put("ml", d.ml).put("drink", DRINKS[d.kind].key).put("product", d.name) }
                model.addMsg(false, "Ho riconosciuto " + drinks.size + " bevande. Controlla e conferma la registrazione.")
                return
            }
            val local = LocalCommand.parse(text)
            if (local != null) {
                model.proposal = Model.Proposal(local.ml, local.kind)
                model.addMsg(false, "Confermi ${local.ml} ml di ${DRINKS[local.kind].label.lowercase()}?")
                return
            }
        }
        if (model.aiKey.isBlank()) {
            model.addMsg(false, "Inserisci prima la chiave API in Impostazioni.")
            return
        }
        model.aiBusy = true
        val cleanHistory = model.chat.filterNot { !it.first && AssistantPolicy.isLegacyStatus(it.second) }
            .map { (user, message) -> user to if (user) message else AssistantPolicy.cleanLegacy(message) }
        vm.askAi(model.aiKey, aiSystem(), cleanHistory, photo, text, model.aiModel)
    }

    // Arriva dal ViewModel (anche dopo una rotazione dello schermo)
    private fun onAiResult(out: AiOutcome) {
        val r = out.json
        if (r == null) {
            model.addMsg(false, "Errore: ${out.error}")
            model.aiBusy = false
            return
        }
        val acts = r.optJSONArray("actions") ?: JSONArray()
        val notes = mutableListOf<String>()
        val pending = mutableListOf<JSONObject>()
        for (i in 0 until minOf(acts.length(), 10)) {
            val o = acts.optJSONObject(i) ?: continue
            when (o.optString("type")) {
                "propose_add" -> runAction(o)?.let { notes += it }
                "set_goal" -> notes += "Per modificare il target, indica esplicitamente la quantità (es. imposta obiettivo a 1750 ml)."
                "add", "remove_last", "clear_today", "set_profile", "set_reminders", "save_favorite",
                "remove_favorite", "set_theme", "sync", "export_pdf", "export_csv" -> pending += o
                else -> Unit
            }
        }
        model.pendingActions = pending
        val reply = AssistantPolicy.cleanLegacy(r.optString("reply", "")).ifBlank {
            if (pending.isNotEmpty() || model.proposal != null) "Controlla la proposta qui sotto."
            else "Non ho ricevuto una risposta utilizzabile. Riprova."
        }
        model.addMsg(false, (listOf(reply) + notes).joinToString("\n\n"))
        model.aiBusy = false
        if (model.linked) startSync(allowPrompt = false)
    }


    fun confirmAiActions() {
        val actions = model.pendingActions
        model.pendingActions = emptyList()
        if (actions.isEmpty()) return
        val notes = actions.map { o ->
            try {
                runAction(o) ?: when(o.optString("type")) {
                    "add" -> "Registrati ${o.optInt("ml")} ml di ${DrinkCatalog.cleanName(o.optString("product")) ?: DRINKS[drinkIndex(o.optString("drink", "acqua"))].label}."
                    "set_goal" -> "Obiettivo aggiornato a ${model.goalMl} ml."
                    "remove_last" -> "Ultima bevuta rimossa."
                    "set_profile" -> "Profilo aggiornato; obiettivo invariato."
                    "set_reminders" -> "Promemoria aggiornati."
                    "sync" -> "Sincronizzazione richiesta."
                    "export_pdf", "export_csv" -> "Esportazione richiesta."
                    "save_favorite" -> "Preferito salvato."
                    "remove_favorite" -> "Preferito rimosso."
                    "set_theme" -> "Tema aggiornato."
                    else -> "Operazione completata."
                }
            } catch (e: Exception) { "Azione non riuscita." }
        }
        model.addMsg(false, notes.joinToString("\n"))
        if (model.linked) startSync(allowPrompt = false)
    }

    private fun runAction(o: JSONObject): String? {
        val m = model
        when (o.optString("type")) {
            "add" -> {
                val ml = o.optInt("ml", 0)
                if (ml !in 1..5000) return "Quantità non valida (massimo 5000 ml per volta)."
                val ago = o.optInt("minutes_ago", 0).coerceIn(0, 1440)
                add(ml, System.currentTimeMillis() - ago * 60_000L, drinkIndex(o.optString("drink", "acqua")), DrinkCatalog.cleanName(o.optString("product")))
            }
            "remove_last" -> {
                val s = startOfDay(System.currentTimeMillis())
                val e = m.entries.filter { it.ts >= s }.maxByOrNull { it.ts } ?: return "Nessuna bevuta di oggi da annullare."
                remove(e)
            }
            "clear_today" -> {
                // Azione distruttiva: non la esegue l'AI da sola, serve la conferma dell'utente
                m.confirmClear = true
                return "Per cancellare le bevute di oggi conferma con il pulsante."
            }
            "set_goal" -> {
                val ml = o.optInt("ml", 0)
                if (ml !in 1000..6000) return "Obiettivo non valido."
                m.goalMl = ml
                m.save()
                Reminder.schedule(this)
            }
            "set_profile" -> {
                val kg = o.optInt("kg", 0)
                if (kg !in 30..200) return "Peso non valido."
                val act = o.optInt("activity", m.activity).coerceIn(0, 2)
                m.weight = kg
                m.activity = act
                m.save()
                Reminder.schedule(this)
            }
            "set_reminders" -> {
                if (o.has("enabled")) m.notify = o.optBoolean("enabled", m.notify)
                val st = o.optInt("start", m.startH).coerceIn(5, 22)
                val en = o.optInt("end", m.endH).coerceIn(st + 1, 23)
                val evMin = if (o.has("every_minutes")) o.optInt("every_minutes")
                else if (o.has("every")) o.optInt("every") * 60 else m.everyMin
                m.startH = st
                m.endH = en
                m.everyMin = evMin.coerceIn(30, 360)
                if (o.has("quiet_enabled")) m.quietOn = o.optBoolean("quiet_enabled")
                if (o.has("quiet_from")) m.quietFrom = o.optInt("quiet_from").coerceIn(5, 22)
                m.quietTo = o.optInt("quiet_to", m.quietTo).coerceIn(m.quietFrom + 1, 23)
                m.save()
                Reminder.schedule(this)
            }
            "propose_add" -> {
                val ml = o.optInt("ml", 0)
                if (ml !in 1..5000) return "Quantità non valida."
                m.proposal = Model.Proposal(ml, drinkIndex(o.optString("drink", "acqua")), DrinkCatalog.cleanName(o.optString("product")))
            }
            "save_favorite" -> {
                val nm = o.optString("name").trim().take(16)
                val ml = o.optInt("ml", 0)
                if (nm.isEmpty() || ml !in 20..5000) return "Preferito non valido."
                if (m.favs.size >= 6 && m.favs.none { it.first.equals(nm, true) }) return "Hai già 6 preferiti: eliminane uno."
                m.favs = m.favs.filter { !it.first.equals(nm, true) } + Favorite(nm, ml, drinkIndex(o.optString("drink", "acqua")))
                m.save()
            }
            "remove_favorite" -> {
                val nm = o.optString("name").trim()
                val before = m.favs.size
                m.favs = m.favs.filter { !it.first.equals(nm, true) }
                if (m.favs.size == before) return "Preferito non trovato."
                m.save()
            }
            "set_theme" -> {
                m.theme = o.optInt("value", 0).coerceIn(0, 2)
                m.save()
            }
            "sync" -> startSync()
            "export_pdf" -> exportPdf(Periods.fromAi(o))
            "export_csv" -> exportCsv(Periods.fromAi(o))
            else -> return "Azione non riconosciuta."
        }
        return null
    }

    private fun aiSystem(): String {
        val m = model
        val f = SimpleDateFormat("yyyyMMdd", Locale.ITALY)
        val tot = m.entries.groupBy { f.format(Date(it.ts)) }.mapValues { en -> en.value.sumOf { it.eff } }
        val week = (6 downTo 0).joinToString(", ") { d ->
            val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -d) }.time
            f.format(day) + ": " + (tot[f.format(day)] ?: 0) + " ml"
        }
        val now = SimpleDateFormat("EEEE d MMMM yyyy HH:mm", Locale.ITALY).format(Date())
        val today = m.entries.filter { it.ts >= startOfDay(System.currentTimeMillis()) }
            .joinToString(", ") {
                SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(it.ts)) + " " + it.ml + " ml" +
                    " (" + it.label + ")"
            }
        return """
Sei l'assistente dell'app Acqua, che aiuta a bere abbastanza acqua. Rispondi sempre in italiano, in modo breve e cordiale.
Rispondi SOLO con un oggetto JSON di questo tipo, senza altro testo:
{"reply":"messaggio breve per l'utente","actions":[]}
Azioni disponibili dentro "actions" (usale solo quando l'utente chiede di fare qualcosa):
{"type":"add","ml":330,"minutes_ago":0,"drink":"acqua"} aggiunge una bevuta (minutes_ago è opzionale; drink: acqua, te, caffe, succo, alcol, bibita, zero, latte, energy, sport, brodo, altro, sconosciuto). Per prodotti specifici aggiungi il campo product con nome e variante. Se non sai se è analcolico usa sconosciuto, mai acqua per default. Per richieste con più bevande restituisci un’azione distinta per ciascuna.
{"type":"remove_last"} annulla l'ultima bevuta di oggi
{"type":"clear_today"} cancella tutte le bevute di oggi
Non produrre azioni set_goal: l'app gestisce direttamente solo una richiesta esplicita con quantità. Le precedenti risposte della conversazione non costituiscono indicazioni scientifiche. Non ripetere obiettivi suggeriti in passato; non dedurre un fabbisogno individuale dal peso.
{"type":"set_profile","kg":70,"activity":1} peso in kg e attività 0 bassa, 1 media, 2 alta: non modifica l’obiettivo
{"type":"set_reminders","enabled":true,"start":9,"end":22,"every_minutes":90,"quiet_enabled":true,"quiet_from":13,"quiet_to":14} promemoria: ore di inizio e fine, ogni tot minuti (da 30 a 360), pausa senza promemoria tra due ore (tutti i campi opzionali)
{"type":"propose_add","ml":330,"drink":"acqua"} propone una quantità stimata, che l'utente conferma con un pulsante; includi product se identificabile
{"type":"save_favorite","name":"Borraccia","ml":750,"drink":"acqua"} salva una bevanda preferita (massimo 6)
{"type":"remove_favorite","name":"Borraccia"} elimina un preferito
{"type":"set_theme","value":0} tema 0 sistema, 1 chiaro, 2 scuro
{"type":"sync"} sincronizza con Google Drive
{"type":"export_pdf","days":30} crea il report PDF e apre la condivisione; al posto di days si può usare "period":"this_month" oppure "period":"last_month"
{"type":"export_csv","days":30} come sopra ma in CSV
Se l'utente allega una foto di una bevanda, bottiglia, bicchiere, lattina o prodotto, stima il volume in ml.
Usa come fonte più precisa la quantità scritta sull'etichetta o i dati del database dei prodotti forniti nel messaggio; se mancano, stima dalle proporzioni rispetto a oggetti noti e indica un intervallo.
Per ogni foto usa propose_add con il tipo di bevanda (drink); anche quando la capacità è certa, non significa che sia stata bevuta. Non dichiarare azioni già eseguite: l’app richiede conferma esplicita.
Se la quantità è solo una tua stima dall'immagine, NON usare add: usa propose_add e nel reply spiega la stima con un intervallo; l'utente conferma con un pulsante.
Per le domande, i consigli o l'analisi dei dati lascia "actions" vuoto e rispondi nel campo reply.
Registra il volume reale con il tipo giusto: tutte le bevande analcoliche contano per il loro volume; l’alcol resta nello storico ma non nell’obiettivo. Non è una misura dell’assorbimento. Non prescrivere obiettivi o recuperi; un riferimento generale EFSA è 1,5–2 L di acqua da bere, non un target individuale. Segui eventuali restrizioni mediche. Non suggerire set_goal se non richiesto esplicitamente.
Stato attuale dell'app:
Data e ora: $now
Obiettivo giornaliero: ${m.goalMl} ml
Conteggiato oggi per l'obiettivo: ${m.todayMl()} ml (${today.ifEmpty { "nessuna bevuta" }})
Ultimi 7 giorni: $week
Promemoria: ${if (m.notify) "attivi" else "spenti"}, dalle ${m.startH} alle ${m.endH} ogni ${m.everyMin} minuti, pausa ${if (m.quietOn) "dalle ${m.quietFrom} alle ${m.quietTo}" else "non attiva"}
Preferiti: ${if (m.favs.isEmpty()) "nessuno" else m.favs.joinToString(", ") { it.first + " " + it.second + " ml" }}
Profilo: ${m.weight} kg, attività ${m.activity}
        """.trimIndent()
    }
}
