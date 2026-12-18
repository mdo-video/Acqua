# Acqua

App Android per registrare bevande e monitorare l'idratazione. Sorgenti Kotlin e Jetpack Compose; APK firmati tramite GitHub Actions.

## Aggiornamento
- Latte (codice categoria 7, già usato per latte e bevande vegetali): volume originale conservato, 90% arrotondato al ml per l’obiettivo (350 ml → 315 ml). Ricalcolo anche dello storico, senza modificare i dati salvati; nessuna stima automatica delle calorie o dell’assorbimento.
- Dashboard con volume effettivo, contributo stimato, registrazione rapida e andamento settimanale.
- Statistiche per tipo di bevanda e impostazioni raggruppate.
- Pausa promemoria 15/30/60 minuti e riprogrammazione dopo modifiche delle bevute.
- Health Connect non ancora integrato. Le stime non sono prescrizioni mediche.

Test logici: `bash tests/run-logic-checks.sh` (richiede kotlinc e Java).

## Hydration Coach
Opt-in per adulti sani. Piano locale con porzioni suggerite fino a 200 ml, almeno un'ora dopo una registrazione, senza recuperi forzati in tarda giornata. Limiti di prodotto, non soglie mediche. Gemini facoltativo su richiesta: riceve percentuali aggregate per fascia e sceglie un suggerimento verificato tra cinque opzioni, mai quantità o modifiche al target. Fonti: [NHS](https://www.nhs.uk/live-well/eat-well/food-guidelines-and-food-labels/water-drinks-nutrition/), [EFSA](https://doi.org/10.2903/j.efsa.2010.1459), [BDA](https://www.bda.uk.com/resource/fluid-water-drinks.html). Nessuna ricerca web automatica sui dati personali. I coefficienti storici e il target esistente non vengono cambiati in questa versione.


## Piano dinamico
La home e WorkManager condividono CoachPlanner: elenco orari e porzioni, ricalcolo dopo registrazioni, pause, correzioni, sync. Finestra attiva e limiti prudenziali applicati anche dopo notifiche ritardate. I ml non programmati sono espliciti. Personalizzazione AI automatica opt-in con una richiesta al giorno e sole statistiche aggregate su abitudini feriali/festive; l'intervallo validato cambia realmente il piano. Ricerca scientifica separata e facoltativa con Gemini Google Search (Interactions API), mostra solo citazioni HTTPS di domini istituzionali e non modifica il piano. Necessaria chiave valida e modello compatibile; fallback locale. I test logici vengono eseguiti prima della build. Health Connect, meteo integrato nel piano e previsione statistica di assunzione effettiva non ancora presenti.


## Motore scientifico e predittivo
Nuovi profili: scelta esplicita di un riferimento generale 1500/1750/2000 ml, non più peso × 30 o incrementi automatici per attività. I target esistenti non vengono sovrascritti. Volume delle bevande analcoliche classificate conteggiato integralmente, salvo latte e bevande vegetali (90%); alcol escluso dal target ma conservato nello storico. I valori grezzi, i timestamp e la cronologia obiettivi restano intatti; statistiche e report storici vengono ricalcolati con la nuova convenzione. Fonti: https://www.efsa.europa.eu/it/safe2eat/your-nutrition-needs e https://www.nhs.uk/live-well/eat-well/food-guidelines-and-food-labels/water-drinks-nutrition/. Nessuna stima clinica di assorbimento. Forecast locale empirico da almeno 5 giorni con registrazioni, confronto per ora e giorni feriali/festivi quando disponibili, mediana e intervallo centrale. Porzioni tipiche e concentrazione serale incidono sul piano, entro i vincoli preesistenti. Il meteo non impone aumenti in ml. Gemini continua a personalizzare gli intervalli su consenso.


## Context Engine (prima parte)
Modalità standard, lavoro, riposo e automatico feriale/festivo; finestre configurabili indipendenti, usate da coach e promemoria, incluso il passaggio al giorno successivo. Sessione di attività con pausa dei promemoria ordinari indipendente dallo snooze. Esposizione al caldo confermata dall'utente, valida solo per il giorno: modifica esclusivamente l'intervallo del coach, mai l'obiettivo; la massima prevista è un dato contestuale, non esposizione misurata. Cache meteo giornaliera. Health Connect non ancora integrato: la versione stabile richiede compileSdk 36 e AGP >=8.9.1, migrazione separata. Fonti: https://developer.android.com/health-and-fitness/health-connect/get-started e https://www.cdc.gov/extreme-heat/prevention/.


## Assistente – revisione UX
Nuova schermata Compose con lista lazy, compositore multilinea, icone vettoriali, indicatore di elaborazione animato, conferme distinte e feedback specifico. Le vecchie frasi tecniche sono nascoste nella UI senza cancellare lo storico. Le domande dirette sul fabbisogno usano il riferimento generale EFSA offline; il target può essere cambiato solo su richiesta quantitativa esplicita e con conferma, non per suggerimento autonomo di Gemini. L'animazione indica l'attesa, non streaming della risposta. Nessuna nuova dipendenza.


## Health Connect e statistiche
Health Connect 1.1.0 stabile, compileSdk 36, AGP 8.10.1, Gradle 8.11.1, Kotlin 2.1.21 e Room 2.7.2. targetSdk e minSdk invariati. In Opzioni > Giornata lettura su richiesta dei soli passi aggregati, permesso READ_STEPS, informativa e gestione autorizzazioni. Nessun invio o persistenza dei passi, nessuna modifica automatica del target. Calendario mensile navigabile con modifica/aggiunta delle registrazioni, confronto di periodi completi uguali, copertura dati e distribuzione per fasce di tre ore. Riepilogo Gemini esplicito su statistiche aggregate, non Health Connect. Richiede verifica su dispositivo. Documentazione https://developer.android.com/health-and-fitness/health-connect/get-started.


## Performance & Security – prima parte
Release R8 e resource shrinking abilitati; keep mirati per Room e classi Worker persistite. Nessuna ABI eliminata, nessuna dipendenza funzionale rimossa. CI verifica la firma e misura le dimensioni effettive dell'APK per categorie rispetto alla v1.0.30 (29.999.645 byte). Cache del pattern delle abitudini per snapshot/minuto; niente transazioni Room o scritture chat inutili in sync; niente upload Drive se lo snapshot è identico; sync periodica in foreground ogni 5 minuti (scritture locali ancora richiedono sync immediata). Riprogrammazione promemoria centralizzata. Meteo deduplicato e limitato a 30 minuti dopo successo, 2 minuti dopo tentativo; aggiornamento manuale sempre possibile. Connessioni HTTP e stream chiusi, bitmap ruotate liberate, APK già installato rimosso dalla cache. Non sono state migrate le scritture Room fuori dal main thread; test di dispositivo e benchmark ancora necessari.

## Drink Engine – fase 1
Categorie estese con codici stabili (0–4 invariati), nome prodotto opzionale nel database Room v3 e backup JSON, inserimento manuale e catalogo offline iniziale con alias. Le frasi esplicite con più prodotti noti sono proposte in blocco per conferma. Le categorie sconosciute non sono conteggiate finché non classificate. Lo storico preesistente mantiene quantità, orari e categoria; aggiornare tutti i dispositivi prima di sincronizzare nuovi tipi, perché le versioni precedenti non li conoscono. Ricerca Open Food Facts strutturata, valori nutrizionali, scanner dedicato e test di migrazione su dispositivo sono fasi successive.

## Chat: continuità e allegati
Richieste in scope applicativo per continuare dopo cambio schermata, conversazione o Activity finché Android mantiene il processo. Stato e conferme persistenti per chat; dopo interruzione del processo riprova esplicita, senza duplicare il messaggio. Foto in memoria privata locale, non caricate su Drive; le vecchie foto non conservate non si possono recuperare. Copia e selezione testo, modifica e reinvio (fork se già risposto, nessuna cancellazione delle bevute confermate). Test su dispositivo necessari.

Per le richieste AI avviate dall'utente, un foreground service dataSync con notifica temporanea mantiene il processo attivo durante il normale passaggio in background; termina appena concluse tutte le richieste. Se Android arresta comunque il processo, è disponibile Riprova, non un reinvio automatico. Aggiunti test logici del formato allegati.

## AI locale (sperimentale)
Opzioni > App > AI locale e Vision: scarica e importa Gemma 4 E2B (2,6 GB, separato dall'APK, ARM64 e circa 8 GB di RAM). L'assistente usa il modello locale quando pronto e selezionato, anche per foto delle bevande ed etichette. Le foto non passano da Gemini né Open Food Facts nella modalità locale. Le proposte di registrazione testuali sono validate e richiedono conferma; dalle sole foto non vengono create registrazioni. Obiettivi e calcoli restano affidati alle regole esistenti. Coach e ricerca web restano separati. Gemini resta disponibile in alternativa. Nessun fallback cloud su errore locale. Verifica fisica necessaria.
