package app.acqua

import org.json.JSONObject

/** Display actual parameters, not just the model's natural-language claim. */
fun actionSummary(o: JSONObject): String {
    val type = o.optString("type")
    return when (type) {
        "add" -> {
            val category = DRINKS[drinkIndex(o.optString("drink", "sconosciuto"))].label
            val product = DrinkCatalog.cleanName(o.optString("product"))
            val ago = o.optInt("minutes_ago").coerceIn(0, 1440)
            "Aggiungi ${o.optInt("ml")} ml · " + (if (product == null || product.equals(category, true)) category else "$product · $category") + (if (ago == 0) " · Adesso" else " · $ago min fa")
        }
        "remove_last" -> "Elimina l'ultima bevuta di oggi"
        "clear_today" -> "Richiedi cancellazione di tutte le bevute di oggi"
        "set_goal" -> "Obiettivo: ${o.optInt("ml")} ml"
        "set_profile" -> "Profilo: ${o.optInt("kg")} kg, attività ${o.optInt("activity")}"
        "save_favorite" -> "Salva ${o.optString("name")} · ${o.optInt("ml")} ml · ${DRINKS[drinkIndex(o.optString("drink"))].label}"
        "remove_favorite" -> "Elimina preferito: ${o.optString("name")}"
        "set_reminders" -> "Aggiorna promemoria e fasce orarie"
        "set_theme" -> "Tema: " + listOf("Sistema", "Chiaro", "Scuro").getOrElse(o.optInt("value")) { "Sistema" }
        "export_pdf" -> "Esporta report PDF"
        "export_csv" -> "Esporta report CSV"
        "sync" -> "Sincronizza Google Drive"
        else -> "$type: ${o.toString().take(500)}"
    }
}
