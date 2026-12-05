# Acqua — aggiornamento di consolidamento

Questo archivio contiene il progetto Android originale aggiornato (Kotlin, Compose, Room), non un APK compilato. L'applicationId resta `app.acqua`. Non è stata modificata la versione numerica predefinita perché il progetto usa `-Pvc` dalla CI: usare un valore superiore a quello della release installata.

## Modifiche
- Room v2 con migrazione non distruttiva 1→2. Le cancellazioni vengono memorizzate nella tabella `deleted_entries`, importando i record dalle preferenze. Inserimento/modifica/cancellazione e tombstone sono trattati in transazioni; i dati eliminati non riappaiono durante il merge.
- Sync Drive: ogni installazione dispone di un identificativo non incluso nei backup e scrive un proprio snapshot. Legge anche il file legacy `acqua.json`, tutti gli snapshot compatibili e le pagine dei risultati. Nessuna eliminazione remota automatica. Merge delle bevute, delle conversazioni, delle cancellazioni e dello storico obiettivi; in caso di conflitto sullo stesso giorno si privilegia il dato locale. Timeout e chiusura delle connessioni. Aggiornamento in foreground all'apertura e ogni due minuti (senza finestre di consenso automatiche); registrazioni da widget/notifiche vengono salvate subito localmente e sincronizzate quando l'app torna attiva o al controllo in foreground.
- Promemoria: controllo effettivo della finestra, pausa, stato del profilo e permessi; calendario locale anche al cambio ora legale/solare, fine fascia esclusiva; riprogrammazione dei worker senza sostituire deliberatamente il worker in esecuzione. WorkManager non garantisce puntualità esatta.
- Preferiti con tipo bevanda, anche nel widget. Vecchi preferiti senza tipo rimangono acqua. Proposte AI con tipo e quantità, conferma esplicita per azioni AI; cancellazione dell'intera giornata richiede ulteriore conferma. Parser offline rigoroso per comandi semplici (ml, cl, l), senza Gemini e con conferma. Modifiche chat disabilitate mentre l'AI elabora.
- Obiettivo manuale dalle impostazioni, quantità mancante in dashboard, indicazione di obiettivo raggiunto. Formula e coefficienti originali mantenuti perché non sono stati validati scientificamente; l'obiettivo è orientativo.
- CSV di riepilogo conservato, aggiunto CSV delle singole bevute (volume reale e idratazione stimata). Intervalli lunghi non vengono troncati silenziosamente: limite dichiarato di 3660 giorni nel riepilogo. Terminologia del PDF resa più precisa.
- Meteo aggiornato all'apertura e ogni 30 minuti in foreground; valore rimosso quando una richiesta fallisce. Validazione dei dati e dei parametri dei promemoria.
- Chiave di firma e password predefinite rimosse dal progetto consegnato; `.gitignore` esclude keystore e file locali. Non pubblicare il keystore originale.

## Build e firma
Aprire il progetto in Android Studio con JDK 17 e Android SDK 34. Il progetto originale non includeva Gradle Wrapper: usare Gradle 8.7 compatibile con AGP 8.5.2 oppure generare il wrapper con `gradle wrapper --gradle-version 8.7` in un ambiente configurato. Per una build debug: `gradle :app:assembleDebug` (o `./gradlew` se presente).

Per aggiornare una versione già installata senza perdere dati è indispensabile firmare con la medesima chiave usata nella release precedente. Recuperare la chiave dal proprio archivio originale, non da GitHub; non crearne una nuova per un aggiornamento in-place. Configurare tramite variabili d'ambiente/secret CI: `KS_FILE` (percorso assoluto o relativo al modulo app), `KS_PASS`, `KEY_PASS`, eventualmente `KEY_ALIAS` (default `acqua`). Senza tali variabili la release rimane non firmata. Esempio: `gradle :app:assembleRelease -Pvc=NUMERO_SUPERIORE -PghRepo=UTENTE/REPOSITORY` sostituendo i placeholder. Il valore della versione deve essere superiore a quello pubblicato. Se la chiave precedente è stata pubblicata, valutarne la compromissione e la procedura di rotazione appropriata al metodo di distribuzione; non cancellare la vecchia chiave prima di pianificare la migrazione.

## Verifiche svolte
`bash tests/run-logic-checks.sh` (richiede `kotlinc` e Java): 17 controlli eseguiti con esito positivo su parser offline e calendario, inclusi cambi d'ora e pausa. Non sono stati eseguiti build Android, test strumentali Room, OAuth/Drive, chiamate Gemini o test su smartphone: SDK Android e Gradle non sono presenti nell'ambiente di elaborazione.

## Checklist prima del rilascio
1. Compilare e installare l'APK di debug su un dispositivo di prova. Per provare l'aggiornamento della release, fare prima backup e utilizzare stessa firma e versionCode superiore.
2. Verificare che un database v1 con storico, obiettivi e cancellazioni migri correttamente a v2.
3. Registrare, modificare ed eliminare acqua e caffè; ripetere da widget, notifiche e AI; verificare quantità e tipi nello storico.
4. Provare due telefoni con lo stesso account Drive, inserimenti offline contemporanei, eliminazioni, ripristino e sincronizzazioni successive. Aggiornare entrambi alla nuova versione: le vecchie versioni non leggono i nuovi snapshot. Verificare i permessi OAuth con la firma di release.
5. Testare promemoria in pausa, fascia notturna, fine obiettivo, app chiusa, batteria ottimizzata e permessi negati. Testare notifiche su Android 13+.
6. Provare riconoscimento foto, comandi offline, conferma/annullamento, report PDF e CSV, aggiornamento meteo.

## Limiti residui / prossima fase
Room usa ancora query sincrone sul thread principale; una conversione completa a Flow/coroutine richiede ulteriori test di concorrenza. La sync è per snapshot in foreground, non push né background garantito; le impostazioni del profilo rimangono locali e lo storico obiettivi con conflitto nello stesso giorno non ha versioni per campo. Gli identificativi delle bevute restano timestamp per compatibilità con il formato esistente: una collisione esatta tra dispositivi non è completamente risolta. Gli snapshot non sono cifrati end-to-end dall'app e non sono automaticamente rimossi; la chiave API Gemini continua a essere conservata nelle preferenze private escluse dai backup, non in un keystore Android. Nessuna validazione clinica è stata effettuata. Queste aree richiedono ulteriori interventi prima della distribuzione commerciale.
