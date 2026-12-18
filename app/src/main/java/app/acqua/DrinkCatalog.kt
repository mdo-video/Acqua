package app.acqua

import java.text.Normalizer
import java.util.Locale

/** Stable category codes: never reorder or reuse a persisted code. */
object DrinkCatalog {
    const val MILK = 7
    const val UNKNOWN = 12
    data class Product(val name: String, val kind: Int, val aliases: List<String> = emptyList())
    val products = listOf(
        Product("Coca-Cola Zero", 6, listOf("coca cola zero", "coca cola zero zuccheri", "coca zero", "coke zero")),
        Product("Coca-Cola", 5, listOf("coca cola classica", "coca cola original", "coca")),
        Product("Schweppes al limone", 5, listOf("schweppes lemon", "schweppes limone", "schweppes bitter lemon")),
        Product("Pepsi Max", 6, listOf("pepsi zero")),
        Product("Fanta", 5), Product("Sprite", 5),
        Product("Red Bull", 8), Product("Monster Energy", 8, listOf("monster")),
        Product("Gatorade", 9), Product("Powerade", 9),
        Product("Latte", MILK, listOf("latte vaccino")),
        Product("Latte intero", MILK), Product("Latte parzialmente scremato", MILK),
        Product("Latte scremato", MILK), Product("Latte senza lattosio", MILK, listOf("latte delattosato")),
        Product("Bevanda di soia", MILK, listOf("latte di soia")),
        Product("Bevanda di avena", MILK, listOf("latte di avena")),
        Product("Bevanda di mandorla", MILK, listOf("latte di mandorla")),
        Product("Acqua naturale", 0), Product("Acqua frizzante", 0),
        Product("Acqua", 0), Product("Tè", 1, listOf("tisana")), Product("Caffè", 2), Product("Succo", 3),
        Product("Espresso", 2, listOf("caffe espresso")), Product("Cappuccino", 2),
        Product("Tè freddo", 1), Product("Succo di arancia", 3, listOf("succo arancia", "succo d’arancia")),
        Product("Spremuta d’arancia", 3, listOf("spremuta di arancia", "spremuta arancia", "spremuta d’arance", "spremuta di arance", "spremuta d arancia")),
        Product("Birra", 4), Product("Vino", 4), Product("Brodo", 10),
        Product("Kombucha", 11)
    )
    fun normalize(s: String): String = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
    fun cleanName(s: String?): String? = s?.replace(Regex("[\\p{Cc}\\p{Cf}]"), " ")?.trim()?.take(100)?.takeIf { it.isNotBlank() }
    fun find(s: String): Product? {
        val key = normalize(s)
        return products.firstOrNull { normalize(it.name) == key || it.aliases.any { a -> normalize(a) == key } }
    }
    fun search(s: String): List<Product> {
        val key = normalize(s)
        if (key.isEmpty()) return emptyList()
        return products.filter { normalize(it.name).contains(key) || it.aliases.any { a -> normalize(a).contains(key) } }.take(6)
    }
    data class Serving(val ml: Int, val kind: Int, val name: String?)
    private val prefix = Regex("^(?:ho (?:appena )?bevuto|registra(?:ti|mi)?|aggiungi(?:mi)?)\\s+", RegexOption.IGNORE_CASE)
    private val part = Regex("^(\\d+(?:[,.]\\d{1,3})?)\\s*(ml|cl|l|litri|litro)\\s+(?:di\\s+|d['’]\\s*)?(.+)$", RegexOption.IGNORE_CASE)
    private val separator = Regex("\\s+(?:e/o|e|o)\\s+(?=\\d)|\\s*(?<!\\d),\\s*(?=\\d)|\\s*;\\s*(?=\\d)", RegexOption.IGNORE_CASE)
    /** Unclassified or ambiguous explicit servings must not fall through to generative logging. */
    fun looksLikeServing(text: String): Boolean {
        val input = text.trim()
        if ('?' in input) return false
        return Regex("""^\d+(?:[,.]\d{1,3})?\s*(?:ml|cl|litri|litro|l)\b""",
            RegexOption.IGNORE_CASE).containsMatchIn(prefix.replaceFirst(input, ""))
    }
    /** Only explicit quantities and known products; unknowns require clarification. */
    fun parse(text: String): List<Serving>? {
        val input = text.trim()
        if ('?' in input) return null
        // A bare, exact serving is a proposal, never an automatic registration.
        val chunks = prefix.replaceFirst(input, "").trimEnd('.', '!').split(separator)
        if (chunks.size !in 1..10 || Regex("\\s+o\\s+\\d", RegexOption.IGNORE_CASE).containsMatchIn(input)) return null
        return chunks.map { chunk ->
            val m = part.matchEntire(chunk.trim()) ?: return null
            val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
            val multiplier = when (m.groupValues[2].lowercase(Locale.ROOT)) { "ml" -> 1; "cl" -> 10; else -> 1000 }
            val ml = v * multiplier
            if (ml !in 1.0..5000.0 || kotlin.math.abs(ml - kotlin.math.round(ml)) > 0.0001) return null
            val product = find(m.groupValues[3]) ?: return null
            Serving(kotlin.math.round(ml).toInt(), product.kind, product.name)
        }
    }
}
