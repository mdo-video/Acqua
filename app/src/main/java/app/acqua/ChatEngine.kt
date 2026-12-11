package app.acqua

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object ChatPhotos {
    private val idPattern = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val envelope = Regex("^📷 \\[([0-9a-f-]{36})\\] ?")
    fun id(raw: String): String? = envelope.find(raw)?.groupValues?.get(1)?.takeIf { idPattern.matches(it) }
    fun caption(raw: String): String = if (id(raw) != null) raw.replaceFirst(envelope, "") else raw.removePrefix("📷 ")
    fun shown(raw: String): String = caption(raw).ifBlank { "Foto" }
    fun encode(text: String, id: String?): String =
        if (id != null && idPattern.matches(id)) "📷 [" + id + "] " + text.trim() else text.trim()
    private fun dir(c: Context) = File(c.noBackupFilesDir, "chat_photos").apply { mkdirs() }
    fun save(c: Context, bitmap: Bitmap): String {
        val id = UUID.randomUUID().toString()
        val file = File(dir(c), id + ".jpg")
        try {
            file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it)) }
            return id
        } catch (e: Exception) { file.delete(); throw e }
    }
    fun read(c: Context, id: String, maxSide: Int = 1600): Bitmap? {
        if (!idPattern.matches(id)) return null
        val path = File(dir(c), id + ".jpg").absolutePath
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSide * 2) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
    fun prune(c: Context, retained: Set<String>) {
        dir(c).listFiles()?.forEach { file ->
            val id = file.name.removeSuffix(".jpg")
            if (file.name.endsWith(".jpg") && idPattern.matches(id) && id !in retained &&
                System.currentTimeMillis() - file.lastModified() > 60_000L) file.delete()
        }
    }
}

data class ChatState(
    val busy: Boolean = false, val error: String? = null,
    val actions: List<JSONObject> = emptyList(), val proposal: Model.Proposal? = null,
    val confirmClear: Boolean = false
) {
    val hasConfirmation: Boolean get() = actions.isNotEmpty() || proposal != null || confirmClear
    fun json(): JSONObject = JSONObject().put("busy", busy).put("error", error ?: "")
        .put("actions", JSONArray().apply { actions.forEach { put(it) } })
        .put("clear", confirmClear).apply {
            proposal?.let { put("proposal", JSONObject().put("ml", it.ml).put("kind", it.kind).put("name", it.productName ?: "")) }
        }
    companion object {
        fun fromJson(o: JSONObject): ChatState {
            val a = o.optJSONArray("actions") ?: JSONArray()
            val p = o.optJSONObject("proposal")?.let {
                val ml = it.optInt("ml"); val k = it.optInt("kind", -1)
                if (ml in 1..5000 && k in DRINKS.indices) Model.Proposal(ml, k, DrinkCatalog.cleanName(it.optString("name"))) else null
            }
            return ChatState(false, if (o.optBoolean("busy")) "Richiesta interrotta da Android. Tocca Riprova."
                else o.optString("error").takeIf { it.isNotBlank() },
                (0 until minOf(a.length(), 10)).mapNotNull { a.optJSONObject(it) }, p, o.optBoolean("clear"))
        }
    }
}

/** Application-process scope: does not retain Activity or screen. */
object ChatEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    fun request(c: Context, m: Model, id: Long, sys: String, raw: String, history: List<Pair<Boolean, String>>) {
        if (id == 0L || m.chatState(id).busy) return
        val context = c.applicationContext
        val key = m.aiKey
        val aiModel = m.aiModel
        if (key.isBlank()) {
            m.setChatState(id, ChatState(error = "Inserisci la chiave API in Opzioni e poi tocca Riprova."))
            return
        }
        m.setChatState(id, ChatState(busy = true))
        scope.launch {
            try {
                val r = withContext(Dispatchers.IO) {
                    var image: String? = null
                    var userText: String? = null
                    ChatPhotos.id(raw)?.let { photoId ->
                        val photo = ChatPhotos.read(context, photoId) ?: error("Foto non disponibile su questo dispositivo. Allega nuovamente la foto.")
                        try {
                            image = Media.base64(photo)
                            val code = Media.barcode(photo)
                            val extra = if (code != null) Media.lookup(code) + "\n" else "Nessun codice a barre leggibile nella foto.\n"
                            userText = extra + ChatPhotos.caption(raw).ifBlank { "Identifica la bevanda e proponi una quantità da confermare." }
                        } finally { photo.recycle() }
                    }
                    Ai.ask(key, sys, history, image, userText, aiModel)
                }
                if (id in m.delConvs) return@launch
                val acts = r.optJSONArray("actions") ?: JSONArray()
                val notes = mutableListOf<String>()
                val pending = mutableListOf<JSONObject>()
                for (i in 0 until minOf(acts.length(), 10)) {
                    val o = acts.optJSONObject(i) ?: continue
                    when (o.optString("type")) {
                        "propose_add" -> {
                            if (o.optInt("ml") !in 1..5000) notes += "Quantità non valida."
                            else pending += JSONObject(o.toString()).put("type", "add")
                        }
                        "set_goal" -> notes += "Per modificare il target indica esplicitamente la quantità."
                        "add", "remove_last", "clear_today", "set_profile", "set_reminders", "save_favorite",
                        "remove_favorite", "set_theme", "sync", "export_pdf", "export_csv" -> pending += o
                    }
                }
                val reply = AssistantPolicy.cleanLegacy(r.optString("reply", "")).ifBlank {
                    if (pending.isNotEmpty() || notes.isNotEmpty()) "Controlla la proposta qui sotto."
                    else error("Risposta non utilizzabile. Tocca Riprova.")
                }
                m.appendChatMessage(id, false, (listOf(reply) + notes).joinToString("\n\n"))
                m.setChatState(id, ChatState(actions = pending))
            } catch (e: CancellationException) {
                m.setChatState(id, ChatState(error = "Richiesta interrotta. Tocca Riprova."))
                throw e
            } catch (e: Exception) {
                m.setChatState(id, ChatState(error = e.message ?: "Errore di rete. Tocca Riprova."))
            }
        }
    }
}
