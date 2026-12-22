package app.acqua

import android.content.Context
import android.graphics.Bitmap
import com.mdovideo.localai.LocalAi
import org.json.JSONArray
import org.json.JSONObject

object AcquaLocalAi {
    fun preferred(c: Context) = c.getSharedPreferences("local-ai", Context.MODE_PRIVATE).getBoolean("preferred",true)
    fun setPreferred(c: Context,value:Boolean) { c.getSharedPreferences("local-ai",Context.MODE_PRIVATE).edit().putBoolean("preferred",value).apply() }
    fun active(c: Context, photo:Boolean=false) = preferred(c)&&(LocalAi.ready(c)||(!photo&&SharedMdoAi.state(c)==SharedMdoAi.State.READY))
    fun ask(c: Context, system: String, history: List<Pair<Boolean,String>>, photo: Bitmap?, caption: String?): JSONObject {
        val prompt=buildString {
            append(system.take(6500))
            append("\nRispondi in italiano con un unico oggetto JSON con reply (stringa) e actions (array). Non inventare dati, volumi, calorie, zuccheri o indicazioni mediche. Non confondere capacità della bottiglia e quantità bevuta. Se la quantità bevuta non è stata indicata, chiedila; non proporre una registrazione basata soltanto sulla capacità del contenitore. Per una fotografia trascrivi marca, bevanda e valori leggibili dell'etichetta, distinguendo per 100 ml e porzione. Non modificare obiettivi.\n")
            history.takeLast(8).forEach { (user,text)->append(if(user)"\nUtente: " else "\nAssistente: ");append(text.take(1000)) }
            caption?.let { append("\nFoto allegata: ");append(it.take(1000)) }
            append("\nRisposta JSON:")
        }
        val shared=photo==null&&SharedMdoAi.state(c)==SharedMdoAi.State.READY
        if (shared) {
            // Shared Gemma 1B is read-only. Keep action schemas and example quantities out
            // of its prompt: exact drink logging is performed by the deterministic app parser.
            val current = history.lastOrNull { it.first }?.second.orEmpty().take(1000)
            val state = system.substringAfter("Stato attuale dell'app:", "").trim().take(1300)
            val compact = buildString {
                append("Sei l'assistente Acqua. Rispondi in italiano, in modo breve e concreto, all'ultima richiesta usando il contesto della conversazione.  ")
                append("Hai accesso in sola lettura ai dati: non puoi registrare, modificare o cancellare nulla. ")
                append("Non inventare informazioni, quantità o obiettivi. Se mancano dati, chiedi chiarimenti. ")
                append("Latte e bevande vegetali contano per il 90% del volume nell’obiettivo; il volume bevuto resta invariato. ")
                append("Per registrare una bevanda serve tipo, quantità esatta e conferma nell'app. Non affermare di aver eseguito operazioni. ")
                if (state.isNotBlank()) append("\nStato attuale del diario:\n").append(state)
                append("\nUna risposta breve può completare la domanda precedente. Se l'utente contesta un risultato, verifica i dati originali e correggi eventuali errori. Non usare il totale del diario o l'obiettivo come volume di una bevanda.\n")
                history.dropLast(1).takeLast(6).forEach { (user, message) ->
                    val safe = if (user) message else AssistantPolicy.safeReadOnlyReply(message)
                    append(if (user) "\nUtente: " else "\nAssistente: ").append(safe.take(220))
                }
                append("\nULTIMA RICHIESTA DELL'UTENTE:\n").append(current)
                append("\nRisposta breve, in italiano, senza JSON:")
            }
            val raw = SharedMdoAi.ask(c, compact).trim()
                .removePrefix("\u0060\u0060\u0060json").removePrefix("\u0060\u0060\u0060").removeSuffix("\u0060\u0060\u0060").trim()
            val reply = runCatching { JSONObject(raw).optString("reply") }.getOrElse { raw }
            val safe = AssistantPolicy.safeReadOnlyReply(reply)
            require(safe.isNotBlank()) { "Risposta MDO AI non utilizzabile. Tocca Riprova." }
            return JSONObject().put("reply", safe).put("actions", JSONArray())
        }
        val text=LocalAi.ask(c,prompt,photo).trim().removePrefix("\u0060\u0060\u0060json").removePrefix("\u0060\u0060\u0060").removeSuffix("\u0060\u0060\u0060").trim()
        require(text.isNotBlank()) { "Risposta locale vuota. Tocca Riprova." }
        val out=runCatching { JSONObject(text) }.getOrElse { JSONObject().put("reply",text).put("actions",JSONArray()) }
        // Local model proposals remain read-only until confirmed by existing ChatEngine UI.
        // Never allow model-generated goals, profile, deletion or other settings actions.
        val allowed=JSONArray();val actions=out.optJSONArray("actions")?:JSONArray()
        if(photo==null)for(i in 0 until minOf(actions.length(),10)){
            val a=actions.optJSONObject(i)?:continue
            val n=a.optInt("ml",-1)
            if(a.optString("type") in listOf("add","propose_add") && n in 1..5000 && a.optInt("kind",-1) in DRINKS.indices) allowed.put(a)
        }
        return JSONObject().put("reply", if (allowed.length() > 0) "Controlla la proposta e conferma." else AssistantPolicy.safeReadOnlyReply(out.optString("reply",""))).put("actions",allowed)
    }
}
