package app.acqua

/** Opaque local attachment references, compatible with the old text-based history. */
object ChatMessageText {
    private val idPattern = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val envelope = Regex("^📷 \\[([0-9a-f-]{36})\\] ?")
    fun validId(id: String) = idPattern.matches(id)
    fun id(raw: String): String? = envelope.find(raw)?.groupValues?.get(1)?.takeIf { validId(it) }
    fun caption(raw: String): String = if (id(raw) != null) raw.replaceFirst(envelope, "") else raw.removePrefix("📷 ")
    fun shown(raw: String): String = caption(raw).ifBlank { "Foto" }
    fun encode(text: String, id: String?): String =
        if (id != null && validId(id)) "📷 [" + id + "] " + text.trim() else text.trim()
}
