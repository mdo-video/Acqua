package app.acqua

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SyncData(val entries: List<Entry>, val deleted: Set<Long>, val convs: List<Conv>, val delConvs: Set<Long>, val goals: List<Pair<Long, Int>> = emptyList())

object Sync {
    private const val B = "https://www.googleapis.com"

    fun run(token: String, local: SyncData, deviceId: String): SyncData {
        require(token.isNotBlank()) { "Autorizzazione Google mancante" }
        require(deviceId.matches(Regex("[a-zA-Z0-9-]+")))
        val ownName = "acqua-device-$deviceId.json"
        val q = URLEncoder.encode("trashed=false and (name='acqua.json' or name contains 'acqua-device-')", "UTF-8")
        val ids = mutableListOf<Pair<String, String>>()
        var page = ""
        do {
            val result = JSONObject(http("GET", "$B/drive/v3/files?spaces=appDataFolder&q=$q&fields=nextPageToken,files(id,name)&pageSize=100" + if (page.isEmpty()) "" else "&pageToken=" + URLEncoder.encode(page, "UTF-8"), token, null))
            val files = result.getJSONArray("files")
            for (i in 0 until files.length()) {
                val f = files.getJSONObject(i)
                ids += f.getString("id") to f.getString("name")
            }
            page = result.optString("nextPageToken", "")
        } while (page.isNotEmpty())
        val allEntries = local.entries.toMutableList()
        val d = local.deleted.toMutableSet()
        val allConvs = local.convs.toMutableList()
        val dc = local.delConvs.toMutableSet()
        // Local goals win on equal dates, as in the previous merge.
        val remoteGoals = mutableListOf<Pair<Long, Int>>()
        val own = ids.firstOrNull { it.second == ownName }
        var ownContent: String? = null
        for ((id, _) in ids) {
            val raw = http("GET", "$B/drive/v3/files/$id?alt=media", token, null)
            if (id == own?.first) ownContent = raw
            val r = JSONObject(raw)
            allEntries.addAll(entriesFromJson(r.getJSONArray("e")))
            d.addAll(longsFromJson(r.getJSONArray("d")))
            r.optJSONArray("c")?.let { allConvs.addAll(convsFromJson(it)) }
            r.optJSONArray("dc")?.let { dc.addAll(longsFromJson(it)) }
            r.optJSONArray("gh")?.let { remoteGoals.addAll(0, goalHistFromJson(it)) }
        }
        val e = mergeEntries(allEntries, emptyList()).filter { it.ts !in d && it.ml in 1..5000 && it.kind in DRINKS.indices && it.ts > 0 }
        val byId = HashMap<Long, Conv>()
        allConvs.forEach { c ->
            if (c.id !in dc) {
                val o = byId[c.id]
                if (o == null || c.ts > o.ts) byId[c.id] = c
            }
        }
        val cs = byId.values.sortedByDescending { it.ts }.take(50)
        val goals = (remoteGoals + local.goals).filter { it.second in 1000..6000 }.associate { it.first to it.second }.toList().sortedBy { it.first }
        val content = JSONObject().put("e", entriesToJson(e)).put("d", JSONArray(d.sorted()))
            .put("c", convsToJson(cs)).put("dc", JSONArray(dc.sorted())).put("gh", goalHistToJson(goals)).toString()
        // Each installation writes only its own snapshot. Never delete or overwrite another device’s file.
        if (own == null) create(token, content, ownName) else if (ownContent != content) {
            http("POST", "$B/upload/drive/v3/files/${own.first}?uploadType=media", token, content,
                "application/json", mapOf("X-HTTP-Method-Override" to "PATCH"))
        }
        return SyncData(e, d, cs, dc, goals)
    }

    private fun create(token: String, content: String, name: String) {
        val meta = JSONObject().put("name", name).put("parents", JSONArray().put("appDataFolder")).toString()
        val bd = "acqua_bd"
        val body = "--$bd\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n" +
            "--$bd\r\nContent-Type: application/json\r\n\r\n$content\r\n--$bd--"
        http("POST", "$B/upload/drive/v3/files?uploadType=multipart", token, body, "multipart/related; boundary=$bd")
    }

    private fun http(
        method: String, url: String, token: String, body: String?,
        ct: String = "application/json", extra: Map<String, String> = emptyMap()
    ): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15000
        c.readTimeout = 30000
        try {
        c.setRequestProperty("Authorization", "Bearer $token")
        extra.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", ct)
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = c.responseCode
        val stream = if (code < 400) c.inputStream else c.errorStream
        val txt = stream?.bufferedReader()?.use { it.readText() } ?: ""
        if (code >= 400) {
            throw Exception(
                when (code) {
                    401, 403 -> "accesso a Google Drive non autorizzato o scaduto, riprova ad accedere"
                    429 -> "troppe richieste a Google, riprova più tardi"
                    in 500..599 -> "Google Drive non risponde, riprova tra poco"
                    else -> "HTTP $code"
                }
            )
        }
        return txt
        } finally { c.disconnect() }
    }
}
