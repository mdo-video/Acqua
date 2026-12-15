package app.acqua

import android.content.Context
import android.graphics.Bitmap
import com.mdovideo.localai.LocalAi
import org.json.JSONArray
import org.json.JSONObject

object AcquaLocalAi {
    fun preferred(c: Context) = c.getSharedPreferences("local-ai", Context.MODE_PRIVATE).getBoolean("preferred",true)
    fun setPreferred(c: Context,value:Boolean) { c.getSharedPreferences("local-ai",Context.MODE_PRIVATE).edit().putBoolean("preferred",value).apply() }
    fun active(c: Context) = preferred(c)&&LocalAi.ready(c)
    fun ask(c: Context, system: String, history: List<Pair<Boolean,String>>, photo: Bitmap?, caption: String?): JSONObject {
        val prompt=buildString {
            append(system.take(6500))
            append("\nRispondi in italiano con un unico oggetto JSON con reply (stringa) e actions (array). Non inventare dati, volumi, calorie, zuccheri o indicazioni mediche. Non confondere capacità della bottiglia e quantità bevuta. Se la quantità bevuta non è stata indicata, chiedila; non proporre una registrazione basata soltanto sulla capacità del contenitore. Per una fotografia trascrivi marca, bevanda e valori leggibili dell'etichetta, distinguendo per 100 ml e porzione. Non modificare obiettivi.\n")
            history.takeLast(8).forEach { (user,text)->append(if(user)"\nUtente: " else "\nAssistente: ");append(text.take(1000)) }
            caption?.let { append("\nFoto allegata: ");append(it.take(1000)) }
            append("\nRisposta JSON:")
        }
        val text=LocalAi.ask(c,prompt,photo).trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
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
        return JSONObject().put("reply",out.optString("reply","")).put("actions",allowed)
    }
}
