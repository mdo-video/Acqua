package app.acqua

import java.util.Locale

/** Strict, offline parser: never acts on negations, questions or approximate quantities. */
object LocalCommand {
    data class Parsed(val ml: Int, val kind: Int)
    private val pattern = Regex("^(?:ho (?:appena )?bevuto|registra(?:ti|mi)?|aggiungi(?:mi)?)\\s+(\\d+(?:[,.]\\d{1,3})?)\\s*(ml|cl|l|litri|litro)(?:\\s+(?:di\\s+|d['’]\\s*)?(acqua|tè|te|tisana|caffè|caffe|succo|alcol|latte))?\\s*[.!]?$", RegexOption.IGNORE_CASE)
    fun parse(text: String): Parsed? {
        val m = pattern.matchEntire(text.trim()) ?: return null
        val amount = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val factor = when (m.groupValues[2].lowercase(Locale.ROOT)) { "ml" -> 1; "cl" -> 10; else -> 1000 }
        val ml = amount * factor
        if (ml !in 1.0..5000.0 || kotlin.math.abs(ml - kotlin.math.round(ml)) > 0.0001) return null
        val kind = when (m.groupValues[3].lowercase(Locale.ROOT)) { "tè", "te", "tisana" -> 1; "caffè", "caffe" -> 2; "succo" -> 3; "alcol" -> 4; "latte" -> DrinkCatalog.MILK; else -> 0 }
        return Parsed(kotlin.math.round(ml).toInt(), kind)
    }
}
