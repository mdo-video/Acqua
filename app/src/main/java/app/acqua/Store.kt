package app.acqua

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room.Room
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

// Convenzione di registrazione dei liquidi, non una misura dell'assorbimento.
data class Drink(val key: String, val label: String, val coef: Double)

val DRINKS = listOf(
    Drink("acqua", "Acqua", 1.0),
    Drink("te", "Tè o tisana", 1.0),
    Drink("caffe", "Caffè", 1.0),
    Drink("succo", "Succo", 1.0),
    Drink("alcol", "Bevande alcoliche", 0.0),
    Drink("bibita", "Bibite", 1.0),
    Drink("zero", "Bibite zero", 1.0),
    Drink("latte", "Latte", HydrationScience.MILK_COEFFICIENT),
    Drink("energy", "Energy drink", 1.0),
    Drink("sport", "Bevande sportive", 1.0),
    Drink("brodo", "Brodo e zuppe", 1.0),
    Drink("altro", "Altre bevande analcoliche", 1.0),
    Drink("sconosciuto", "Da classificare", 0.0)
)

fun drinkIndex(key: String?): Int =
    DRINKS.indexOfFirst { it.key.equals(key?.trim(), true) }.let { if (it < 0) DrinkCatalog.UNKNOWN else it }

data class Entry(val ts: Long, val ml: Int, val kind: Int = 0, val productName: String? = null) {
    val label: String get() = productName ?: drink.label
    val drink: Drink get() = DRINKS.getOrElse(kind) { DRINKS[DrinkCatalog.UNKNOWN] }

    // Apporto idrico stimato per l'obiettivo, distinto dal volume effettivamente bevuto.
    val eff: Int get() = HydrationScience.countedMl(ml, kind)
}

fun startOfDay(ts: Long): Long = Calendar.getInstance().apply {
    timeInMillis = ts
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis


fun entriesToJson(l: List<Entry>): JSONArray {
    val a = JSONArray()
    l.forEach {
        val o = JSONObject().put("t", it.ts).put("m", it.ml)
        if (it.kind != 0) o.put("k", it.kind)
        it.productName?.let { name -> o.put("n", name) }
        a.put(o)
    }
    return a
}

fun entriesFromJson(a: JSONArray): List<Entry> =
    (0 until a.length()).map { val o = a.getJSONObject(it); Entry(o.getLong("t"), o.getInt("m"), o.optInt("k", 0), DrinkCatalog.cleanName(o.optString("n"))) }

fun longsFromJson(a: JSONArray): Set<Long> = (0 until a.length()).map { a.getLong(it) }.toSet()

fun mergeEntries(a: List<Entry>, b: List<Entry>): List<Entry> {
    val byTimestamp = HashMap<Long, Entry>()
    fun merge(rows: List<Entry>) {
        rows.forEach { row ->
            val old = byTimestamp[row.ts]
            if (old == null || (old.productName == null && row.productName != null)) byTimestamp[row.ts] = row
        }
    }
    merge(a); merge(b)
    return byTimestamp.values.sortedBy { it.ts }
}

data class Conv(val id: Long, val title: String, val ts: Long, val msgs: List<Pair<Boolean, String>>)

fun convsToJson(l: List<Conv>): JSONArray {
    val a = JSONArray()
    l.forEach { c ->
        val ms = JSONArray()
        c.msgs.forEach { (u, t) -> ms.put(JSONArray().put(if (u) 1 else 0).put(t)) }
        a.put(JSONObject().put("id", c.id).put("t", c.title).put("ts", c.ts).put("m", ms))
    }
    return a
}

fun convsFromJson(a: JSONArray): List<Conv> = (0 until a.length()).map { i ->
    val o = a.getJSONObject(i)
    val ms = o.getJSONArray("m")
    Conv(
        o.getLong("id"), o.getString("t"), o.getLong("ts"),
        (0 until ms.length()).map { j ->
            val x = ms.getJSONArray(j)
            (x.getInt(0) == 1) to x.getString(1)
        }
    )
}

data class Favorite(val first: String, val second: Int, val kind: Int = 0)

fun favsToJson(l: List<Favorite>): JSONArray {
    val a = JSONArray()
    l.forEach { a.put(JSONArray().put(it.first).put(it.second).put(it.kind)) }
    return a
}

fun favsFromJson(a: JSONArray): List<Favorite> = (0 until a.length()).map { i ->
    val x = a.getJSONArray(i)
    Favorite(x.getString(0), x.getInt(1), x.optInt(2, 0).coerceIn(DRINKS.indices))
}

// Liquidi proposti nella notifica col tasto "Altro": nome, ml e tipo di bevanda (indice in DRINKS)
data class Liquid(val name: String, val ml: Int, val kind: Int)

fun liquidsToJson(l: List<Liquid>): JSONArray {
    val a = JSONArray()
    l.forEach { a.put(JSONArray().put(it.name).put(it.ml).put(it.kind)) }
    return a
}

fun liquidsFromJson(a: JSONArray): List<Liquid> = (0 until a.length()).map { i ->
    val x = a.getJSONArray(i)
    Liquid(x.getString(0), x.getInt(1), x.getInt(2))
}

fun goalHistToJson(l: List<Pair<Long, Int>>): JSONArray {
    val a = JSONArray()
    l.forEach { (t, g) -> a.put(JSONArray().put(t).put(g)) }
    return a
}

fun goalHistFromJson(a: JSONArray): List<Pair<Long, Int>> = (0 until a.length()).map { i ->
    val x = a.getJSONArray(i)
    x.getLong(0) to x.getInt(1)
}.sortedBy { it.first }

fun fmtMin(min: Int): String = when {
    min < 60 -> "$min min"
    min % 60 == 0 -> "${min / 60} h"
    else -> "${min / 60} h ${min % 60}"
}

class Model private constructor(c: Context) {
    private val ctx = c.applicationContext
    val syncDeviceId: String by lazy {
        val f = java.io.File(ctx.noBackupFilesDir, "sync-device-id")
        if (f.exists()) f.readText().trim() else java.util.UUID.randomUUID().toString().also { f.writeText(it) }
    }
    private val p = ctx.getSharedPreferences("acqua", Context.MODE_PRIVATE)
    // La chiave API sta in un file a parte, escluso dai backup (vedi backup_rules.xml)
    private val ps = ctx.getSharedPreferences("acqua_key", Context.MODE_PRIVATE)
    // Le bevute stanno in un database Room; qui sopra restano solo le impostazioni
    private val db = Room.databaseBuilder(ctx, AcquaDb::class.java, "acqua.db")
        .addMigrations(AcquaDb.MIGRATION_1_2, AcquaDb.MIGRATION_2_3).allowMainThreadQueries().build()
    private val dao = db.entries()
    private var goalHist: List<Pair<Long, Int>> = try {
        goalHistFromJson(JSONArray(p.getString("gh", "[]")))
    } catch (e: Exception) {
        emptyList()
    }
    private var lastGoal = p.getInt("goal", HydrationScience.DEFAULT_GOAL).coerceIn(1000, 6000)
    var theme by mutableStateOf(p.getInt("theme", 0))
    var weight by mutableStateOf(p.getInt("weight", 70))
    var activity by mutableStateOf(p.getInt("activity", 1).coerceIn(0, 2))
    var sipMl by mutableStateOf(AssistantPolicy.validSip(p.getInt("sipMl", AssistantPolicy.DEFAULT_SIP_ML)))
    var goalMl by mutableStateOf(p.getInt("goal", HydrationScience.DEFAULT_GOAL).coerceIn(1000, 6000))
    var profileDone by mutableStateOf(p.getBoolean("done", false))
    var startH by mutableStateOf(p.getInt("sh", 8).coerceIn(5, 22))
    var endH by mutableStateOf(p.getInt("eh", 22).coerceIn(startH + 1, 23))
    var everyMin by mutableStateOf(p.getInt("evm", p.getInt("ev", 2) * 60).coerceIn(30, 360))
    var quietOn by mutableStateOf(p.getBoolean("qon", false))
    var quietFrom by mutableStateOf(p.getInt("qf", 13).coerceIn(5, 22))
    var quietTo by mutableStateOf(p.getInt("qt", 14).coerceIn(quietFrom + 1, 23))
    var favs by mutableStateOf(loadFavs())
    // Di default un tè in bottiglia; se l'elenco è stato salvato (anche vuoto) vale quello
    var liquids by mutableStateOf(
        try {
            p.getString("liq", null)?.let { liquidsFromJson(JSONArray(it)) } ?: listOf(Liquid("Tè in bottiglia", 500, 1))
        } catch (e: Exception) {
            listOf(Liquid("Tè in bottiglia", 500, 1))
        }
    )
    // Quando è partito l'ultimo promemoria: serve a calcolare il prossimo
    var lastRemTs: Long
        get() = p.getLong("lrem", 0L)
        set(v) { p.edit().putLong("lrem", v).apply() }
    var contextMode by mutableStateOf(p.getInt("context_mode", 0).coerceIn(0,3))
    var workStart by mutableStateOf(p.getInt("work_start", startH).coerceIn(5,22))
    var workEnd by mutableStateOf(p.getInt("work_end", endH).coerceIn(workStart+1,23))
    var restStart by mutableStateOf(p.getInt("rest_start", 9).coerceIn(5,22))
    var restEnd by mutableStateOf(p.getInt("rest_end", 22).coerceIn(restStart+1,23))
    var exerciseUntil by mutableStateOf(p.getLong("exercise_until", 0L))
    var heatExposureDay by mutableStateOf(p.getLong("heat_exposure_day", 0L))
    var weatherDay by mutableStateOf(p.getLong("weather_day", 0L))
    var coachOn by mutableStateOf(p.getBoolean("coach_on", false))
    var coachAiAuto by mutableStateOf(p.getBoolean("coach_ai_auto", false))
    var coachAiGap by mutableStateOf(p.getInt("coach_ai_gap", 75).coerceIn(60, 90))
        private set
    var coachAiDay by mutableStateOf(p.getLong("coach_ai_day", 0L))
        private set
    var coachAiAttemptDay by mutableStateOf(p.getLong("coach_ai_attempt_day", 0L))
        private set
    var coachAiTip by mutableStateOf(p.getString("coach_ai_tip", "") ?: "")
        private set
    fun markCoachAiAttempt(day: Long) {
        coachAiAttemptDay = day
        p.edit().putLong("coach_ai_attempt_day", day).apply()
    }
    fun setCoachAi(day: Long, gap: Int, tip: String) {
        coachAiGap = gap.coerceIn(60, 90)
        coachAiDay = day
        coachAiTip = tip.take(400)
        p.edit().putInt("coach_ai_gap", coachAiGap).putLong("coach_ai_day", day)
            .putString("coach_ai_tip", coachAiTip).apply()
    }
    var snoozeUntil by mutableStateOf(p.getLong("snooze_until", 0L))
    fun setSnooze(until: Long) {
        snoozeUntil = until
        p.edit().putLong("snooze_until", until).apply()
    }
    data class Proposal(val ml: Int, val kind: Int, val productName: String? = null)
    var delConvs by mutableStateOf(loadLongSet("dconvs"))
    var notify by mutableStateOf(p.getBoolean("nt", true))
    var weatherOn by mutableStateOf(p.getBoolean("wx", false))
    var tempMax by mutableStateOf<Int?>(p.getInt("weather_temp", -999).takeIf { it != -999 })
    var wxStatus by mutableStateOf("")
    var linked by mutableStateOf(p.getBoolean("linked", false))
    var deleted by mutableStateOf(loadDeleted())
        private set
    var entries by mutableStateOf(loadEntries())
        private set
    var syncStatus by mutableStateOf("")
    var updStatus by mutableStateOf("")
    var updateUrl by mutableStateOf<String?>(null)
    // null = nessun download; -1 = in preparazione; 0..100 = percentuale scaricata
    var updProgress by mutableStateOf<Int?>(null)
    var aiKey by mutableStateOf(ps.getString("ai", null) ?: p.getString("ai", "") ?: "")
    var aiModel by mutableStateOf((p.getString("aimodel", "gemini-flash-latest") ?: "gemini-flash-latest").let { if (it == "gemini-3.8-flash") "gemini-flash-latest" else it })
    var lastAdded by mutableStateOf<Entry?>(null)
    var reportStatus by mutableStateOf("")
    var pendingPhotoId by mutableStateOf<String?>(null)
    val chat = mutableStateListOf<Pair<Boolean, String>>()
    var convs by mutableStateOf(loadConvs())
    var curId by mutableStateOf(p.getLong("cur", 0L))
    private val chatStates = mutableStateMapOf<Long, ChatState>()
    fun chatState(id: Long = curId): ChatState = chatStates[id] ?: ChatState()
    fun setChatState(id: Long, state: ChatState) {
        if (id == 0L || id in delConvs) return
        if (state == ChatState()) chatStates.remove(id) else chatStates[id] = state
        val data = JSONObject()
        chatStates.forEach { (key, value) -> data.put(key.toString(), value.json()) }
        p.edit().putString("chat_states", data.toString()).apply()
    }
    val aiBusy: Boolean get() = chatState().busy
    val chatError: String? get() = chatState().error
    var pendingActions: List<JSONObject>
        get() = chatState().actions
        set(value) { setChatState(curId, chatState().copy(actions = value)) }
    var proposal: Proposal?
        get() = chatState().proposal
        set(value) { setChatState(curId, chatState().copy(proposal = value)) }
    var confirmClear: Boolean
        get() = chatState().confirmClear
        set(value) { setChatState(curId, chatState().copy(confirmClear = value)) }

    init {
        convs.firstOrNull { it.id == curId }?.let { chat.addAll(it.msgs) }
        runCatching {
            val data = JSONObject(p.getString("chat_states", "{}") ?: "{}")
            data.keys().forEach { key -> key.toLongOrNull()?.let { id ->
                val conv = convs.firstOrNull { it.id == id }
                val record = data.getJSONObject(key)
                if (conv != null && id !in delConvs && !(record.optBoolean("busy") && conv.msgs.lastOrNull()?.first == false))
                    chatStates[id] = ChatState.fromJson(record)
            } }
        }
        convs.filter { it.msgs.lastOrNull()?.first == true && chatState(it.id) == ChatState() }.forEach {
            chatStates[it.id] = ChatState(error = "Risposta non completata. Tocca Riprova.")
        }
    }

    private fun loadEntries(): List<Entry> {
        // Migrazione dalla vecchia versione: le bevute erano un JSON nelle preferenze
        val legacy = p.getString("entries", null)
        if (legacy != null) {
            try {
                dao.insertAll(entriesFromJson(JSONArray(legacy)).filter { it.ts !in deleted && it.ml in 1..5000 && it.kind in DRINKS.indices }.map { EntryRow(it.ts, it.ml, it.kind, it.productName) })
                p.edit().remove("entries").apply()
            } catch (e: Exception) {
                // in caso di JSON rovinato si riprova al prossimo avvio
            }
        }
        return dao.all().filter { it.ts !in deleted }.map { Entry(it.ts, it.ml, it.kind, it.productName) }
    }

    private fun loadDeleted(): Set<Long> {
        val stored = dao.deleted().toSet()
        val legacy = loadLongSet("deleted")
        val missing = legacy - stored
        // Previously stored tombstones and row deletion are already atomic.
        if (missing.isNotEmpty()) db.runInTransaction {
            missing.chunked(500).forEach { batch ->
                dao.markDeleted(batch.map { DeletedEntryRow(it) })
                dao.deleteAll(batch)
            }
        }
        return stored + legacy
    }

    // Unico punto in cui cambia l'elenco: aggiorna lo stato e scrive su Room solo le differenze
    @Synchronized fun replaceEntries(new: List<Entry>, tombstones: Set<Long> = deleted) {
        val allDeleted = deleted + tombstones
        val validNew = new.filter { it.ts !in allDeleted }.sortedBy { it.ts }
        val old = entries
        if (allDeleted == deleted && old == validNew) return
        val oldSet = old.toHashSet()
        val newTs = validNew.map { it.ts }.toHashSet()
        db.runInTransaction {
            (allDeleted - deleted).chunked(500).forEach { dao.markDeleted(it.map { ts -> DeletedEntryRow(ts) }) }
            old.filter { it.ts !in newTs }.map { it.ts }.chunked(500).forEach { dao.deleteAll(it) }
            val changed = validNew.filter { it !in oldSet }
            if (changed.isNotEmpty()) dao.insertAll(changed.map { EntryRow(it.ts, it.ml, it.kind, it.productName) })
        }
        if (deleted != allDeleted) deleted = allDeleted
        if (old != validNew) {
            entries = validNew
            Reminder.reschedule(ctx)
        }
    }

    private fun loadLongSet(key: String): Set<Long> = try {
        longsFromJson(JSONArray(p.getString(key, "[]")))
    } catch (e: Exception) { emptySet() }

    private fun loadConvs(): List<Conv> = try {
        convsFromJson(JSONArray(p.getString("convs", "[]")))
    } catch (e: Exception) {
        emptyList()
    }

    private fun loadFavs(): List<Favorite> = try {
        favsFromJson(JSONArray(p.getString("favs", "[]")))
    } catch (e: Exception) {
        emptyList()
    }

    private fun saveConvs() {
        p.edit().putString("convs", convsToJson(convs).toString()).putLong("cur", curId)
            .putString("dconvs", JSONArray(delConvs.toList()).toString()).apply()
    }

    fun applySyncConvs(remote: List<Conv>, del: Set<Long>) {
        val oldDeleted = delConvs
        val oldConvs = convs
        delConvs = delConvs + del
        val byId = HashMap<Long, Conv>()
        (remote + convs).forEach { c ->
            if (c.id !in delConvs) {
                val o = byId[c.id]
                if (o == null || c.ts > o.ts) byId[c.id] = c
            }
        }
        oldConvs.filter { it.id !in delConvs && chatState(it.id) != ChatState() }.forEach { byId[it.id] = it }
        val ordered = byId.values.sortedByDescending { it.ts }
        val retainedConversations = ordered.filter { chatState(it.id) != ChatState() || it.id == curId }
        val merged = (retainedConversations + ordered.filter { it !in retainedConversations }.take((50 - retainedConversations.size).coerceAtLeast(0))).sortedByDescending { it.ts }
        if (merged != oldConvs) {
            convs = merged
            if (curId in delConvs) { chat.clear(); curId = 0L; pendingPhotoId = null }
            else if (curId != 0L && chatState() == ChatState()) {
                val active = merged.firstOrNull { it.id == curId }
                if (active == null) { chat.clear(); curId = 0L }
                else if (active.msgs != chat.toList()) { chat.clear(); chat.addAll(active.msgs) }
            }
        }
        if (merged != oldConvs || delConvs != oldDeleted) saveConvs()
    }

    fun addMsg(user: Boolean, t: String) {
        chat.add(user to t)
        saveChat()
    }

    private fun nextChatId(): Long {
        var id = System.currentTimeMillis()
        while (convs.any { it.id == id } || id in delConvs) id++
        return id
    }

    private fun persistConversation(id: Long, messages: List<Pair<Boolean, String>>) {
        if (messages.isEmpty() || id in delConvs) return
        val msgs = messages.takeLast(200)
        if (convs.firstOrNull { it.id == id }?.msgs == msgs) return
        val title = ChatPhotos.shown(msgs.firstOrNull { it.first }?.second ?: "Chat").take(40)
        val c = Conv(id, title, System.currentTimeMillis(), msgs)
        val ordered = listOf(c) + convs.filter { it.id != id }
        val retainedConversations = ordered.filter { chatState(it.id) != ChatState() || it.id == id || it.id == curId }
        convs = (retainedConversations + ordered.filter { it !in retainedConversations }.take((50 - retainedConversations.size).coerceAtLeast(0))).sortedByDescending { it.ts }
        saveConvs()
    }

    fun saveChat() {
        if (chat.isEmpty()) return
        if (curId == 0L) curId = nextChatId()
        while (chat.size > 200) chat.removeAt(0)
        persistConversation(curId, chat.toList())
    }

    fun appendChatMessage(id: Long, user: Boolean, text: String) {
        if (id in delConvs) return
        if (curId == id) addMsg(user, text)
        else convs.firstOrNull { it.id == id }?.let { persistConversation(id, it.msgs + (user to text)) }
    }

    fun newChat() {
        saveChat()
        chat.clear()
        pendingPhotoId = null
        curId = 0L
        saveConvs()
    }

    fun openChat(id: Long) {
        if (id == curId) return
        saveChat()
        val c = convs.firstOrNull { it.id == id } ?: return
        chat.clear()
        chat.addAll(c.msgs)
        pendingPhotoId = null
        curId = id
        saveConvs()
    }

    fun editMessage(index: Int, raw: String): Boolean {
        if (aiBusy || index !in chat.indices || !chat[index].first) return false
        if (index == chat.lastIndex && chatError != null) {
            chat[index] = true to raw
            saveChat()
            setChatState(curId, ChatState())
        } else {
            // Fork at edited message; never roll back confirmed drink entries.
            val prefix = chat.take(index)
            newChat()
            chat.addAll(prefix)
            addMsg(true, raw)
        }
        return true
    }

    fun deleteChat(id: Long) {
        if (chatState(id).busy) return
        setChatState(id, ChatState())
        delConvs = delConvs + id
        convs = convs.filter { it.id != id }
        if (curId == id) {
            chat.clear()
            pendingPhotoId = null
            curId = 0L
        }
        saveConvs()
        pruneChatPhotos()
    }

    fun pruneChatPhotos() {
        val retained = convs.flatMap { it.msgs }.filter { it.first }.mapNotNull { ChatPhotos.id(it.second) }.toSet() + listOfNotNull(pendingPhotoId)
        ChatPhotos.prune(ctx, retained)
    }

    // Obiettivo valido in un certo momento: il passato non cambia se l'obiettivo viene modificato
    fun goalAt(ts: Long): Int = goalHist.lastOrNull { it.first <= ts }?.second ?: goalMl

    fun goalHistory(): List<Pair<Long, Int>> = goalHist.toList()

    fun applyGoalHistory(remote: List<Pair<Long, Int>>) {
        goalHist = (remote + goalHist).filter { it.second in 1000..6000 }.associate { it.first to it.second }.toList().sortedBy { it.first }
    }

    @Synchronized fun editEntry(old: Entry, ml: Int, ts: Long, kind: Int, productName: String? = old.productName) {
        require(ml in 1..5000 && kind in DRINKS.indices && ts in 1..System.currentTimeMillis())
        if (old !in entries) return
        var t = ts
        val used = entries.map { it.ts }.toHashSet() + deleted
        while (t in used) t++
        replaceEntries(entries - old + Entry(t, ml, kind, DrinkCatalog.cleanName(productName)), setOf(old.ts))
        save()
    }

    // Inizio del primo giorno con almeno una bevuta (0 se non ce ne sono)
    fun firstDay(): Long = entries.firstOrNull()?.let { startOfDay(it.ts) } ?: 0L

    /** AI text fields should not rewrite unrelated settings or refresh widgets. */
    fun saveAiSettings() {
        ps.edit().putString("ai", aiKey).apply()
        p.edit().putString("aimodel", aiModel).remove("ai").apply()
    }

    fun save() {
        if (goalMl != lastGoal) {
            val today = startOfDay(System.currentTimeMillis())
            var h = goalHist
            if (h.isEmpty()) h = listOf(0L to lastGoal)
            goalHist = h.filter { it.first != today } + (today to goalMl)
            lastGoal = goalMl
        }
        p.edit().putInt("theme", theme).putInt("weight", weight).putInt("activity", activity)
            .putInt("sipMl", sipMl)
            .putInt("goal", goalMl).putBoolean("done", profileDone).putInt("sh", startH).putInt("eh", endH)
            .putInt("evm", everyMin).putBoolean("nt", notify).putBoolean("linked", linked).putBoolean("coach_on", coachOn).putBoolean("coach_ai_auto", coachAiAuto)
            .putInt("context_mode", contextMode).putInt("work_start", workStart).putInt("work_end", workEnd)
            .putInt("rest_start", restStart).putInt("rest_end", restEnd).putLong("exercise_until", exerciseUntil)
            .putLong("heat_exposure_day", heatExposureDay).putLong("weather_day", weatherDay).putInt("weather_temp", tempMax ?: -999)
            .putString("deleted", JSONArray(deleted.toList()).toString())
            .putBoolean("qon", quietOn).putInt("qf", quietFrom).putInt("qt", quietTo)
            .putString("favs", favsToJson(favs).toString())
            .putString("liq", liquidsToJson(liquids).toString())
            .putBoolean("wx", weatherOn).putString("aimodel", aiModel)
            .putString("gh", goalHistToJson(goalHist).toString()).remove("ai").apply()
        ps.edit().putString("ai", aiKey).apply()
        WaterWidget.refresh(ctx)
    }

    @Synchronized fun addEntry(ml: Int, ts: Long = System.currentTimeMillis(), kind: Int = 0, productName: String? = null): Entry {
        require(ml in 1..5000 && kind in DRINKS.indices)
        require(ts in 1..System.currentTimeMillis())
        // Il timestamp identifica la bevuta (sync, eliminazioni): deve essere unico
        var t = ts
        val used = entries.map { it.ts }.toHashSet() + deleted
        while (t in used) t++
        val e = Entry(t, ml, kind, DrinkCatalog.cleanName(productName))
        replaceEntries(entries + e)
        save()
        return e
    }

    companion object {
        @Volatile private var inst: Model? = null
        fun get(c: Context): Model = inst ?: synchronized(this) { inst ?: Model(c).also { inst = it } }
    }

    fun saveWeatherCache() {
        p.edit().putLong("weather_day", weatherDay).putInt("weather_temp", tempMax ?: -999).apply()
    }

    fun todayMl(): Int {
        val now = System.currentTimeMillis()
        val s = startOfDay(now)
        // Entries are always sorted by timestamp; only visit today's suffix.
        return entries.asReversed().asSequence().takeWhile { it.ts >= s }.filter { it.ts <= now }.sumOf { it.eff }
    }
}
