package app.acqua

import java.util.Locale

/** Bound generation retries; never execute actions until user confirmation. */
object AiRetryRules {
    enum class Decision { STOP, RETRY_SAME, NEXT_MODEL }
    const val MAX_ATTEMPTS = 3
    const val TIMEOUT = -2
    fun delayMs(attempts: Int): Long = 1500L * (1L shl (attempts - 1).coerceIn(0, 2))
    fun decision(code: Int, attempts: Int, repeated: Boolean): Decision {
        if (attempts >= MAX_ATTEMPTS) return Decision.STOP
        return when (code) {
            503 -> if (!repeated) Decision.RETRY_SAME else Decision.NEXT_MODEL
            404, 429, 500, 502, 504 -> Decision.NEXT_MODEL
            else -> Decision.STOP
        }
    }
}

object AssistantPolicy {
    private fun normalized(s: String) = s.lowercase(Locale.ITALY).trim().replace('’', '\'')
    fun isIntakeQuestion(s: String): Boolean {
        val t = normalized(s)
        if (Regex("""\b(ho bevuto|hai bevuto|bevuto oggi|quanto manca|quanti ml mancano)\b""").containsMatchIn(t) &&
            !Regex("""\b(dovrei|devo|dovrebbe|bisogno|fabbisogno)\b""").containsMatchIn(t)) return false
        return Regex("""\b(quanto|quanta|quanti|quante)\b.{0,70}\b(bere|bevo|acqua|liquidi)\b""").containsMatchIn(t) ||
            Regex("""\b(fabbisogno idrico|fabbisogno di acqua|obiettivo consigliato|obiettivo ideale|obiettivo giusto|quale obiettivo)\b""").containsMatchIn(t)
    }
    fun isFollowUp(s: String): Boolean = normalized(s).trimEnd('?', '.', '!') in
        setOf("allora", "allor", "quindi", "in pratica", "per me", "e per me", "sì", "si")

    private val sipCount = Regex("""\b([1-9]\d{0,2}|un|uno|due|tre|quattro|cinque|sei|sette|otto|nove|dieci)\s+sors[oi]\b""")
    private val numbers = listOf("zero","uno","due","tre","quattro","cinque","sei","sette","otto","nove","dieci")
    private val drinks = Regex("""\b(acqua(?: naturale| frizzante)?|latte|succo|caff[eè]|t[eè]|tisana|birra|vino|coca cola)\b""")
    private val volume = Regex("""\b\d+(?:[.,]\d+)?\s*(?:ml|cl|l|litri|litro)\b""")
    private val clarification = Regex("""(?:(?:no|era|erano|di|ho bevuto|in realtà)[, ]+)*(?:acqua(?: naturale| frizzante)?|latte|succo|caff[eè]|t[eè]|tisana|birra|vino|coca cola|piccoli|grandi|abbondanti|normali|quanti ml|quanto sarebbe|in ml|come hai calcolato|come mai|perché|sei sicuro|non torna|hai sbagliato|non (?:può|possono) essere.*|impossibile.*|sì|si|ok|confermo)""")

    // Rebuild only the current exchange, so edits and separate chats cannot share a pending drink.
    fun sipVolume(text: String, previousUsers: List<String>): LocalCommand.Parsed? {
        val amount = normalized(text).trimEnd('.', '!')
        if (!volume.matches(amount) || previousUsers.isEmpty()) return null
        if (sipReply(previousUsers.last(), previousUsers.dropLast(1)) == null) return null
        val recent = previousUsers.takeLast(4).map { normalized(it) }
        val start = recent.indexOfLast { sipCount.containsMatchIn(it) }
        if (start < 0 || !Regex("""^(ho (appena )?bevuto|registra|aggiungi)\s""").containsMatchIn(recent[start])) return null
        val beverage = drinks.findAll(recent.drop(start).joinToString(" ")).lastOrNull()?.value ?: return null
        return LocalCommand.parse("registra $amount di $beverage")
    }

    const val DEFAULT_SIP_ML = 45
    val SIP_RANGE = 1..999
    fun validSip(value: Int) = if (value in SIP_RANGE) value else DEFAULT_SIP_ML

    data class SipTurn(val reply: String, val proposal: LocalCommand.Parsed? = null)

    fun sipReply(text: String, previousUsers: List<String>, sipMl: Int = DEFAULT_SIP_ML): String? =
        sipTurn(text, previousUsers, sipMl)?.reply

    private val register = Regex("""(?:(?:ok|okay|sì|si|va bene)[, ]+)?(?:registra(?:lo|la|li|mi)?|aggiungi(?:lo|la|li)?|segna(?:lo|la|li)?|salva)(?: pure)?""")
    private val logSource = Regex("""(?:(?:ho (?:appena )?bevuto|registra|aggiungi)\s+)?(?:${sipCount.pattern})(?:\s+(?:piccol[oi]|grand[ei]|abbondant[ei]|normal[ei]))?(?:\s+(?:di\s+|d')?(?:${drinks.pattern}))?""")

    fun sipTurn(text: String, previousUsers: List<String>, sipMl: Int, lastReply: String = ""): SipTurn? {
        fun clean(s: String) = normalized(s).trimEnd('?', '.', '!').trim().replace(Regex("""\s+"""), " ")
        val current = clean(text)
        val requested = register.matches(current) && '?' !in text
        // Previous app versions showed a textual estimate without a confirmation card.
        val priorEstimate = lastReply.startsWith("Per ") && lastReply.contains("stimerei circa") && lastReply.contains("ml a sorso")
        if (requested && !priorEstimate) return SipTurn("Indica la bevanda e la quantità da registrare.")
        if (lastReply.startsWith("Registrati ") && !sipCount.containsMatchIn(current)) return null
        val turns = previousUsers.takeLast(4).map(::clean) + if (requested) emptyList() else listOf(current)
        val start = turns.indexOfLast { sipCount.containsMatchIn(it) }
        if (start < 0 || !turns.drop(start + 1).all { clarification.matches(it) }) return null
        val source = turns[start]
        val matches = sipCount.findAll(source).toList()
        if (matches.size != 1 || volume.containsMatchIn(source) ||
            Regex("""\b(non|mai|devo|dovrei|obiettivo|ogni|al giorno|mancano|rimangono)\b""").containsMatchIn(source)) return null
        val token = matches.single().groupValues[1]
        val count = token.toIntOrNull() ?: if (token == "un") 1 else numbers.indexOf(token)
        val exchange = turns.drop(start).joinToString(" ")
        val drink = drinks.findAll(exchange).lastOrNull()?.value
        val unit = validSip(sipMl)
        val subject = (if (count == 1) "1 sorso" else "$count sorsi") + when {
            drink == null -> ""
            drink.startsWith("acqua") -> " d’$drink"
            else -> " di $drink"
        }
        val estimate = "Per $subject stimerei circa " + (count * unit) + " ml, in base ai $unit ml a sorso impostati. La quantità reale può variare."
        val question = text.contains('?') || Regex("""\b(traduci|converti|quanto|quanti|equivalgono|corrispondono|in ml)\b""").containsMatchIn(source)
        if (question || previousUsers.lastOrNull()?.contains('?') == true && start < turns.lastIndex && !requested) return SipTurn(estimate)
        if (drink == null) return SipTurn("$estimate Che cosa hai bevuto?")
        val followUps = turns.drop(start + 1)
        val simple = logSource.matches(source) && followUps.all {
            drinks.matches(it.removePrefix("di ")) || it in setOf("piccoli","grandi","abbondanti","normali")
        }
        if (!simple) return SipTurn(estimate)
        val kind = when (drink) {
            "acqua naturale", "acqua frizzante" -> "acqua"
            else -> drink
        }
        val ml = count * unit
        val serving = LocalCommand.parse("registra $ml ml di $kind")
            ?: return SipTurn("$estimate Per registrare, specifica la bevanda e il volume in ml.")
        return SipTurn("Per $subject stimo $ml ml ($unit ml a sorso). Confermi?", serving)
    }
    fun sipFollowUp(text:String,lastReply:String):Boolean {
        val question=lastReply.startsWith("Hai indicato ")&&lastReply.contains("Quanti ml hai bevuto in totale")||
            lastReply.startsWith("Di quale bevanda e di quanti ml")||
            lastReply.startsWith("Mi serve la quantità totale")
        return question&&normalized(text).trimEnd('.','!','?') in setOf("si","sì","ok","va bene","certo","confermo")
    }
    fun explicitGoal(s: String): Int? {
        val t=normalized(s)
        if(t.contains('?') || Regex("""\b(non|quanto|quanta|dovrei|consigli|se)\b""").containsMatchIn(t)) return null
        val m=Regex("""^(?:per favore[ ,]+)?(?:imposta|cambia|modifica|metti|porta|fissa)[ ]+(?:il mio |il |l'|la mia |la )?(?:obiettivo|target)(?: giornaliero)?(?: a| su| di| a:)?:?\s*(\d+(?:[.,]\d+)?)\s*(ml|millilitri|l|litri|litro)\s*[.!]?$""").matchEntire(t) ?: return null
        val value=m.groupValues[1].replace(',','.').toDoubleOrNull() ?: return null
        val ml=if(m.groupValues[2] in listOf("l","litri","litro")) value*1000 else value
        return ml.toInt().takeIf { ml.isFinite() && ml==it.toDouble() && it in 1000..6000 }
    }
    fun intakeReply(goal: Int): String =
        "Come riferimento generale, per adulti sani EFSA indica circa 1,5–2 L di acqua da bere al giorno. Il fabbisogno totale comprende anche l'acqua degli alimenti.\n\nIl tuo obiettivo registrato è $goal ml: non è una prescrizione medica. Peso e sedentarietà da soli non giustificano un target personalizzato. Distribuisci i liquidi nella giornata, senza forzare recuperi, e segui eventuali indicazioni del medico."
    private val falseWriteClaim = Regex(
        """(?iu)\b(?:ho|abbiamo)\s+(?:appena\s+|già\s+)?(?:registrat[oaie]|salvat[oaie]|aggiunt[oaie]|inserit[oaie])\b|\b(?:è|sono|e)\s+(?:stat[oaie]\s+)?(?:registrat[oaie]|salvat[oaie]|aggiunt[oaie]|inserit[oaie])\b|(?:^|[.!]\s*)registrat[oaie]\s+\d|\b(?:registrat[oaie]|salvat[oaie]|aggiunt[oaie])\s+con successo\b"""
    )
    fun safeReadOnlyReply(text: String): String {
        val clean = cleanLegacy(text)
        if (falseWriteClaim.containsMatchIn(clean)) {
            return "Non ho modificato il diario. Per registrare una bevanda, indica il tipo e la quantità in ml e conferma la proposta."
        }
        // Some small local models repeat the exact same sentence.
        return Regex("""(?is)([^.!?\n]+[.!?])(?:\s+\1)+""").replace(clean) { it.groupValues[1] }.trim()
    }
    fun cleanLegacy(text: String): String = text.replace("\nNessuna azione in elenco eseguita: verifica e conferma.", "").trim()
    fun isLegacyStatus(text: String): Boolean = text.trim() in setOf("Azioni confermate.", "Nessuna azione in elenco eseguita: verifica e conferma.")
}
