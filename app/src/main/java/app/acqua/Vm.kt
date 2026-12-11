package app.acqua

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Tiene il lavoro di rete (sync, AI, meteo, aggiornamenti) fuori dall'Activity:
 * continua anche se lo schermo viene ruotato e non usa più Thread a mano.
 */
class AcquaViewModel(app: Application) : AndroidViewModel(app) {
    val model: Model = Model.get(app)

    var started = false
    var syncing = false
    var again = false

    private val _resync = Channel<Unit>(Channel.CONFLATED)
    val resync = _resync.receiveAsFlow()
    private var lastSyncSuccess = 0L

    fun shouldSyncOnResume(): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        return lastSyncSuccess == 0L || now - lastSyncSuccess >= 60_000L
    }

    fun sync(token: String) {
        val m = model
        if (token.isBlank()) {
            syncing = false
            again = false
            m.syncStatus = "Autorizzazione Google mancante. Ricollega l’account."
            return
        }
        m.syncStatus = "Sincronizzazione in corso…"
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
                lastSyncSuccess = android.os.SystemClock.elapsedRealtime()
                m.syncStatus = "Sincronizzato"
                syncing = false
                if (again || changedDuringSync) {
                    again = false
                    _resync.trySend(Unit)
                }
            } catch (e: CancellationException) {
                syncing = false
                again = false
                throw e
            } catch (e: Exception) {
                m.syncStatus = "Sincronizzazione non riuscita: ${e.message ?: "riprova"}"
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

    private var updateChecking = false

    fun checkUpdate() {
        val m = model
        if (updateChecking || m.updProgress != null) return
        if (BuildConfig.GH_REPO.isEmpty()) {
            m.updStatus = "Archivio aggiornamenti non configurato"
            return
        }
        updateChecking = true
        m.updStatus = "Controllo aggiornamenti…"
        viewModelScope.launch {
            try {
                val r = withContext(Dispatchers.IO) { Update.latest(BuildConfig.GH_REPO) }
                if (r != null && r.first > BuildConfig.VERSION_CODE) {
                    m.updateUrl = r.second
                    m.updStatus = "Disponibile la versione 1.0.${r.first}"
                } else {
                    m.updateUrl = null
                    m.updStatus = if (r == null) "Nessun aggiornamento disponibile per il download" else "App aggiornata"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                m.updStatus = "Controllo non riuscito. Riprova."
            } finally { updateChecking = false }
        }
    }

}
