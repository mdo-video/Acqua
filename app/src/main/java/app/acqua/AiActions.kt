package app.acqua

import org.json.JSONObject

/** Display actual parameters, not just the model's natural-language claim. */
fun actionSummary(o: JSONObject): String {
    val type = o.optString("type")
    return when (type) {
        "add" -> "Aggiungi ${o.optInt("ml")} ml · ${DRINKS[drinkIndex(o.optString("drink"))].label} (${o.optInt("minutes_ago")} min fa)"
        "remove_last" -> "Elimina l'ultima bevuta di oggi"
        "clear_today" -> "Richiedi cancellazione di tutte le bevute di oggi"
        "set_goal" -> "Obiettivo: ${o.optInt("ml")} ml"
        "set_profile" -> "Profilo: ${o.optInt("kg")} kg, attività ${o.optInt("activity")}"
        "save_favorite" -> "Salva ${o.optString("name")} · ${o.optInt("ml")} ml · ${DRINKS[drinkIndex(o.optString("drink"))].label}"
        "remove_favorite" -> "Elimina preferito: ${o.optString("name")}"
        "sync" -> "Sincronizza Google Drive"
        else -> "$type: ${o.toString().take(500)}"
    }
}
