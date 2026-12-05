package app.acqua

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

// Risposta dell'AI: o il JSON, o il messaggio d'errore
class AiOutcome(val json: JSONObject?, val error: String?)

/**
 * Tiene il lavoro di rete (sync, AI, meteo, aggiornamenti) fuori dall'Activity:
 * continua anche se lo schermo viene ruotato e non usa più Thread a mano.
 */
class AcquaViewModel(app: Application) : AndroidViewModel(app) {
    val model: Model = Model.get(app)

    var started = false
    var syncing = false
    var again = false

    private val _resync = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val resync: SharedFlow<Unit> = _resync

    // L'Activity corrente riceve il risultato dell'AI; se non c'è, resta in attesa
    private var handler: ((AiOutcome) -> Unit)? = null
    private var pending: AiOutcome? = null

    fun attach(h: (AiOutcome) -> Unit) {
        handler = h
        pending?.let { pending = null; h(it) }
    }

    fun detach() {
        handler = null
    }

    private fun deliver(o: AiOutcome) {
        val h = handler
        if (h != null) h(o) else pending = o
    }

    fun sync(token: String) {
        val m = model
        m.syncStatus = "Sincronizzo..."
        val data = SyncData(m.entries, m.deleted, m.convs, m.delConvs, m.goalHistory())
        val deviceId = m.syncDeviceId
        viewModelScope.launch {
            try {
                val r = withContext(Dispatchers.IO) { Sync.run(token, data, deviceId) }
                val changedDuringSync = m.entries != data.entries || m.deleted != data.deleted || m.convs != data.convs || m.delConvs != data.delConvs || m.goalHistory() != data.goals
                val oldEntries = m.entries
                val oldDeleted = m.deleted
                val oldGoals = m.goalHistory()
                val wasLinked = m.linked
                m.replaceEntries(mergeEntries(m.entries, r.entries), r.deleted)
                m.applySyncConvs(r.convs, r.delConvs)
                m.applyGoalHistory(r.goals)
                m.linked = true
                if (!wasLinked || oldEntries != m.entries || oldDeleted != m.deleted || oldGoals != m.goalHistory()) m.save()
                m.syncStatus = "Sincronizzato"
                syncing = false
                if (again || changedDuringSync) {
                    again = false
                    _resync.tryEmit(Unit)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                m.syncStatus = "Errore sync: ${e.message}"
                syncing = false
                again = false
            }
        }
    }

    private var weatherBusy = false
    private var weatherAttemptAt = 0L
    private var weatherSuccessAt = 0L
    fun refreshWeather(force: Boolean = false) {
        val m = model
        if (!m.weatherOn || weatherBusy) return
        val clock = android.os.SystemClock.elapsedRealtime()
        if (!force && ((weatherSuccessAt > 0 && clock - weatherSuccessAt < 30*60_000L &&
                DailyContext.temperature(m, System.currentTimeMillis()) != null) ||
            (weatherAttemptAt > 0 && clock - weatherAttemptAt < 2*60_000L))) return
        weatherAttemptAt = clock
        weatherBusy = true
        viewModelScope.launch {
            try {
                val t = withContext(Dispatchers.IO) { Weather.tempMax(getApplication<Application>()) }
                if (!m.weatherOn) return@launch
                val old = DailyContext.temperature(m, System.currentTimeMillis())
                if (t != null) {
                    m.tempMax = t
                    m.weatherDay = startOfDay(System.currentTimeMillis())
                    weatherSuccessAt = android.os.SystemClock.elapsedRealtime()
                    m.wxStatus = ""
                } else { m.tempMax = null; m.weatherDay = 0; m.wxStatus = "Posizione non disponibile: apri Maps un istante e riprova" }
                m.saveWeatherCache()
                if (old != t && m.coachOn && m.heatExposureDay == startOfDay(System.currentTimeMillis())) Reminder.reschedule(getApplication<Application>())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                m.tempMax = null
                m.weatherDay = 0
                m.wxStatus = "Meteo non disponibile"
                m.saveWeatherCache()
            } finally { weatherBusy = false }
        }
    }

    fun checkUpdate() {
        val m = model
        if (BuildConfig.GH_REPO.isEmpty()) {
            m.updStatus = "Repository non configurata"
            return
        }
        m.updStatus = "Controllo..."
        viewModelScope.launch {
            try {
                val r = withContext(Dispatchers.IO) { Update.latest(BuildConfig.GH_REPO) }
                if (r != null && r.first > BuildConfig.VERSION_CODE) {
                    m.updateUrl = r.second
                    m.updStatus = "Disponibile la versione 1.0.${r.first}"
                } else m.updStatus = "App aggiornata"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                m.updStatus = "Errore: ${e.message}"
            }
        }
    }

    fun askAi(key: String, sys: String, hist: List<Pair<Boolean, String>>, photo: Bitmap?, text: String, aiModel: String) {
        viewModelScope.launch {
            val out = try {
                val r = withContext(Dispatchers.IO) {
                    var img: String? = null
                    var userText: String? = null
                    if (photo != null) {
                        img = Media.base64(photo)
                        val code = Media.barcode(photo)
                        val extra = if (code != null) Media.lookup(code) + "\n" else "Nessun codice a barre leggibile nella foto.\n"
                        userText = extra + text.ifBlank { "Stima quanta acqua o bevanda c'è in questa foto." }
                    }
                    Ai.ask(key, sys, hist, img, userText, aiModel)
                }
                AiOutcome(r, null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AiOutcome(null, e.message)
            }
            deliver(out)
        }
    }
}
