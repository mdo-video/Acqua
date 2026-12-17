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
