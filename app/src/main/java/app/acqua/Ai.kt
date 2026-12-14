package app.acqua

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Ai {
    fun ask(
        key: String, system: String, history: List<Pair<Boolean, String>>,
        image: String? = null, userText: String? = null, model: String = "gemini-flash-latest"
    ): JSONObject {
        val contents = JSONArray()
        val h = history.takeLast(12)
        h.forEachIndexed { idx, (u, t) ->
            val parts = JSONArray()
            if (image != null && u && idx == h.size - 1) {
                parts.put(JSONObject().put("text", userText ?: t))
                parts.put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg").put("data", image)))
            } else {
                parts.put(JSONObject().put("text", t))
            }
            contents.put(JSONObject().put("role", if (u) "user" else "model").put("parts", parts))
        }
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
            .toString()
        val codes = mutableListOf<Int>()
        val models = listOf(model.trim(), "gemini-flash-latest", "gemini-flash-lite-latest")
            .filter { it.isNotEmpty() }.distinct()
        var attempts = 0
        var modelIndex = 0
        var repeated = false
        val started = android.os.SystemClock.elapsedRealtime()
        while (modelIndex < models.size && attempts < AiRetryRules.MAX_ATTEMPTS) {
            val md = models[modelIndex]
            val remaining = 120_000L - (android.os.SystemClock.elapsedRealtime() - started)
            if (remaining < 3_000L) break
            attempts++
            try {
                return parse(call("https://generativelanguage.googleapis.com/v1beta/models/$md:generateContent", key, body, readMs = minOf(45_000L, remaining - 2_000L).toInt()))
            } catch (e: ApiErr) {
                codes += e.code
                when (AiRetryRules.decision(e.code, attempts, repeated)) {
                    AiRetryRules.Decision.STOP -> break
                    AiRetryRules.Decision.RETRY_SAME -> { repeated = true; Thread.sleep(AiRetryRules.delayMs(attempts)) }
                    AiRetryRules.Decision.NEXT_MODEL -> { modelIndex++; repeated = false; if (e.code != 404) Thread.sleep(AiRetryRules.delayMs(attempts)) }
                }
            } catch (e: java.net.SocketTimeoutException) {
                codes += AiRetryRules.TIMEOUT
                if (attempts >= AiRetryRules.MAX_ATTEMPTS) break
                modelIndex++; repeated = false
                Thread.sleep(AiRetryRules.delayMs(attempts))
            } catch (e: java.io.IOException) {
                codes += 0
                // Do not retry TLS, DNS or other ambiguous transport failures blindly.
                break
            } catch (e: Exception) {
                codes += CODE_BAD_RESPONSE
                break
            }
        }
        throw Exception(
            when {
                codes.isNotEmpty() && codes.all { it == 429 } -> "Quota Gemini esaurita. Riprova più tardi o usa un'altra chiave."
                codes.any { it == 401 || it == 403 } -> "Chiave API non valida o non autorizzata."
                codes.any { it == 400 } -> "Gemini ha rifiutato la richiesta. Controlla il modello o modifica il messaggio."
                codes.all { it == 404 } && codes.isNotEmpty() -> "Modello Gemini non disponibile. Controlla le impostazioni."
                codes.lastOrNull() == AiRetryRules.TIMEOUT || codes.lastOrNull() == 504 -> "Gemini non ha risposto entro il tempo previsto. I tentativi automatici sono terminati. Tocca Riprova."
                codes.lastOrNull() == 0 -> "Connessione a Gemini non riuscita. Controlla Internet, VPN o DNS e tocca Riprova."
                codes.lastOrNull() in listOf(500, 502, 503) -> "Servizio Gemini temporaneamente non disponibile (HTTP ${codes.last()}). Tocca Riprova tra poco."
                codes.isNotEmpty() && codes.all { it == CODE_BAD_RESPONSE } -> "Gemini ha dato una risposta vuota o bloccata. Prova a riformulare."
                else -> "Gemini non disponibile ora (quota o sovraccarico). Riprova tra poco."
            }
        )
    }

    data class ResearchSource(val title: String, val url: String)
    data class Research(val sources: List<ResearchSource>, val suggestions: String)
    /** Separate generic search: no personal data or model-generated quantities enter the coach. */
    fun researchHydration(key: String, model: String): Research {
        val body = JSONObject().put("model", model.trim().ifBlank { "gemini-flash-latest" })
            .put("input", "Cerca con Google Search linee guida istituzionali sulla distribuzione regolare dei liquidi nella giornata per adulti sani. Usa solo NHS, EFSA, OMS/WHO, Ministero della Salute o ISS. Fornisci riferimenti web con citazioni, senza prescrizioni o dosaggi individuali.")
            .put("tools", JSONArray().put(JSONObject().put("type", "google_search")))
            .put("store", false)
        val response = JSONObject(call("https://generativelanguage.googleapis.com/v1beta/interactions", key, body.toString(), revision = "2026-05-20"))
        val steps = response.optJSONArray("steps") ?: throw IllegalStateException("Nessuna ricerca verificabile")
        val sources = mutableListOf<ResearchSource>()
        var searched = false
        var suggestions = ""
        val domains = listOf("nhs.uk", "efsa.europa.eu", "who.int", "salute.gov.it", "iss.it")
        for (i in 0 until steps.length()) {
            val step = steps.optJSONObject(i) ?: continue
            if (step.optString("type") == "google_search_call") searched = true
            if (step.optString("type") == "google_search_result") {
                val results = step.optJSONArray("result") ?: JSONArray()
                for (j in 0 until results.length()) {
                    val html = results.optJSONObject(j)?.optString("search_suggestions").orEmpty()
                    if (html.isNotBlank()) suggestions += html
                }
            }
            if (step.optString("type") != "model_output") continue
            val content = step.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val annotations = content.optJSONObject(j)?.optJSONArray("annotations") ?: continue
                for (k in 0 until annotations.length()) {
                    val a = annotations.optJSONObject(k) ?: continue
                    if (a.optString("type") != "url_citation") continue
                    val url = a.optString("url")
                    val parsed = runCatching { java.net.URI(url) }.getOrNull() ?: continue
                    val host = parsed.host?.lowercase() ?: continue
                    if (parsed.scheme != "https" || domains.none { host == it || host.endsWith(".$it") }) continue
                    sources.add(ResearchSource(a.optString("title").ifBlank { host }.take(100), url))
                }
            }
        }
        require(searched && sources.isNotEmpty()) { "Nessuna fonte istituzionale verificabile" }
        return Research(sources.distinctBy { it.url }.take(6), suggestions.take(80_000))
    }

    private const val CODE_BAD_RESPONSE = -1

    class ApiErr(val code: Int, msg: String) : Exception(msg)

    private fun call(url: String, key: String, body: String, revision: String? = null, readMs: Int = 45_000): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = minOf(10_000, readMs)
        c.readTimeout = readMs
        try {
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("x-goog-api-key", key)
        if (revision != null) c.setRequestProperty("Api-Revision", revision)
        c.doOutput = true
        c.outputStream.use { it.write(body.toByteArray()) }
        val code = c.responseCode
        val txt = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        if (code >= 400) {
            val m = try { JSONObject(txt).getJSONObject("error").getString("message") } catch (e: Exception) { txt }
            throw ApiErr(code, "HTTP $code ${m.take(80)}")
        }
        return txt
        } finally { c.disconnect() }
    }

    private fun parse(txt: String): JSONObject {
        val cands = JSONObject(txt).optJSONArray("candidates")
        val parts = cands?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: throw ApiErr(CODE_BAD_RESPONSE, "risposta vuota o bloccata")
        var s = ""
        for (i in 0 until parts.length()) s += parts.getJSONObject(i).optString("text", "")
        s = s.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        return try {
            JSONObject(s)
        } catch (e: Exception) {
            JSONObject().put("reply", s).put("actions", JSONArray())
        }
    }
}
