# Acqua

App Android per registrare bevande e monitorare l'idratazione. Sorgenti Kotlin e Jetpack Compose; APK firmati tramite GitHub Actions.

## Aggiornamento
- Dashboard con volume effettivo, contributo stimato, registrazione rapida e andamento settimanale.
- Statistiche per tipo di bevanda e impostazioni raggruppate.
- Pausa promemoria 15/30/60 minuti e riprogrammazione dopo modifiche delle bevute.
- Health Connect non ancora integrato. Le stime non sono prescrizioni mediche.

Test logici: `bash tests/run-logic-checks.sh` (richiede kotlinc e Java).

## Hydration Coach
Opt-in per adulti sani. Piano locale con porzioni suggerite fino a 200 ml, almeno un'ora dopo una registrazione, senza recuperi forzati in tarda giornata. Limiti di prodotto, non soglie mediche. Gemini facoltativo su richiesta: riceve percentuali aggregate per fascia e sceglie un suggerimento verificato tra cinque opzioni, mai quantità o modifiche al target. Fonti: [NHS](https://www.nhs.uk/live-well/eat-well/food-guidelines-and-food-labels/water-drinks-nutrition/), [EFSA](https://doi.org/10.2903/j.efsa.2010.1459), [BDA](https://www.bda.uk.com/resource/fluid-water-drinks.html). Nessuna ricerca web automatica sui dati personali. I coefficienti storici e il target esistente non vengono cambiati in questa versione.


## Piano dinamico
La home e WorkManager condividono CoachPlanner: elenco orari e porzioni, ricalcolo dopo registrazioni, pause, correzioni, sync. Finestra attiva e limiti prudenziali applicati anche dopo notifiche ritardate. I ml non programmati sono espliciti. Personalizzazione AI automatica opt-in con una richiesta al giorno e sole statistiche aggregate su abitudini feriali/festive; l'intervallo validato cambia realmente il piano. Ricerca scientifica separata e facoltativa con Gemini Google Search (Interactions API), mostra solo citazioni HTTPS di domini istituzionali e non modifica il piano. Necessaria chiave valida e modello compatibile; fallback locale. I test logici vengono eseguiti prima della build. Health Connect, meteo integrato nel piano e previsione statistica di assunzione effettiva non ancora presenti.
