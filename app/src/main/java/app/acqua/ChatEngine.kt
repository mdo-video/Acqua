package app.acqua

import android.content.Context
import android.content.Intent
import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.IBinder
import androidx.core.content.ContextCompat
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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject

object ChatPhotos {
    fun id(raw: String) = ChatMessageText.id(raw)
    fun caption(raw: String) = ChatMessageText.caption(raw)
    fun shown(raw: String) = ChatMessageText.shown(raw)
    fun encode(text: String, id: String?) = ChatMessageText.encode(text, id)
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
        if (!ChatMessageText.validId(id)) return null
        val path = File(dir(c), id + ".jpg").absolutePath
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val limit = maxSide.coerceAtLeast(1)
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > limit * 2) sample *= 2
        val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= limit) return bitmap
        val scale = limit.toFloat() / longest
        val resized = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1), true)
        if (resized !== bitmap) bitmap.recycle()
        return resized
    }
    fun prune(c: Context, retained: Set<String>) {
        dir(c).listFiles()?.forEach { file ->
            val id = file.name.removeSuffix(".jpg")
            if (file.name.endsWith(".jpg") && ChatMessageText.validId(id) && id !in retained &&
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
    private val networkSlots = Semaphore(2)
    var activeRequests = 0
        private set
    fun request(c: Context, m: Model, id: Long, sys: String, raw: String, history: List<Pair<Boolean, String>>) {
        if (id == 0L || m.chatState(id).busy) return
        val context = c.applicationContext
        val key = m.aiKey
        val aiModel = m.aiModel
        val hasPhoto=ChatPhotos.id(raw)!=null
        val local = AcquaLocalAi.active(context,hasPhoto)
        if (!local && (key.isBlank()||AcquaLocalAi.preferred(context))) {
            val reason=if(hasPhoto) "Il modello leggero MDO AI gestisce solo testo. Per le foto serve un modello Vision compatibile oppure il cloud scelto esplicitamente."
            else when(SharedMdoAi.state(context)){
                SharedMdoAi.State.MISSING->"Configura MDO AI: installa l'app MDO AI dallo store."
                SharedMdoAi.State.NOT_AUTHORIZED->"Configura MDO AI: apri Modello e abilita l'accesso per Acqua."
                SharedMdoAi.State.MODEL_MISSING->"Configura MDO AI: importa il file Gemma 3 da 584 MB nella sezione Modello."
                SharedMdoAi.State.UNAVAILABLE->"Configura MDO AI: collegamento locale non disponibile. Apri MDO AI e controlla il modello."
                SharedMdoAi.State.READY->"Configura MDO AI: attiva Preferisci AI locale nelle impostazioni di Acqua."
            }
            m.setChatState(id, ChatState(error = reason))
            return
        }
        m.setChatState(id, ChatState(busy = true))
        activeRequests++
        // A visible foreground service prevents ordinary backgrounding from suspending a request.
        runCatching { ContextCompat.startForegroundService(context, Intent(context, ChatKeepAliveService::class.java)) }
        scope.launch {
            try {
                val r = networkSlots.withPermit {
                    if (id in m.delConvs) return@withPermit null
                    withContext(Dispatchers.IO) {
                    if(local){
                        val photo=ChatPhotos.id(raw)?.let { ChatPhotos.read(context,it) ?: error("Foto non disponibile. Allega nuovamente la foto.") }
                        try { return@withContext AcquaLocalAi.ask(context,sys,history,photo,if(photo!=null)ChatPhotos.caption(raw) else null) }
                        catch(e:LinkageError){throw IllegalStateException("Motore locale non disponibile su questo dispositivo.",e)}
                        finally { photo?.recycle() }
                    }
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
                } ?: return@launch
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
            } finally {
                activeRequests = (activeRequests - 1).coerceAtLeast(0)
                ChatKeepAliveService.finishIfIdle()
            }
        }
    }
}

/** Short-lived, visible service, started only for user-initiated network requests. */
class ChatKeepAliveService : Service() {
    companion object {
        private var running: ChatKeepAliveService? = null
        fun finishIfIdle() {
            if (ChatEngine.activeRequests == 0) running?.stopSelf()
        }
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        running = this
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("acqua_chat", "Elaborazione assistente", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 4107, Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(this, "acqua_chat").setSmallIcon(R.drawable.ic_fg)
            .setContentTitle("Acqua · Assistente")
            .setContentText("Elaborazione in corso, anche in background")
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).build()
        startForeground(4107, n)
        if (ChatEngine.activeRequests == 0) stopSelf(startId)
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        if (running === this) running = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
