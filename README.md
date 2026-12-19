# ⚡ Sto Cazzando — Android 2.0.1 beta

Progetto Android nativo in Java, senza WebView, browser incorporato o framework web.
Interfaccia nera/neon, componenti Android, navigazione a cinque schede. Android 8 (API 26) o successivo.

## Compilazione automatica su GitHub

Il progetto include `.github/workflows/android.yml`, che usa Java 17, Android SDK 35 e Gradle 8.9.
Caricare **il contenuto di questa cartella** nella radice di un repository GitHub (preferibilmente privato), ramo `main`.

1. In GitHub andare in **Actions → Build Android APK**.
2. Avviare il workflow con **Run workflow**, oppure attendere il build al push su main.
3. Una volta completato con successo, scaricare l'artefatto **Sto-Cazzando-Android-APK**.
4. Estrarre `app-debug.apk` dallo ZIP e installarlo sul proprio telefono Android.
   Consentire l'installazione da quella sorgente solo se ci si fida del file e del repository.

È un APK di test firmato automaticamente con la chiave debug. Per una distribuzione continuativa occorre una propria chiave di firma release da conservare: aggiornamenti con chiavi diverse non possono sovrascrivere l'installazione.

## Compilazione su PC

Aprire la cartella in Android Studio (JDK 17 e SDK 35).
Sincronizzare Gradle, poi scegliere **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
Con Gradle 8.9 installato localmente si può anche eseguire:

```sh
gradle :app:assembleDebug
```

Risultato previsto: `app/build/outputs/apk/debug/app-debug.apk`.
La build Android deve ancora essere effettuata e collaudata su un telefono; in questo ambiente mancavano Android SDK, Gradle e gli strumenti di packaging.

## Funzioni

- Accesso con soprannome e codice gruppo; gruppi multipli salvati sul dispositivo.
- Contatore condiviso con refresh ogni 5 secondi mentre l'app è visibile.
- Storico con autore, ora, nota facoltativa, annullamento della propria segnalazione.
- Combo: dal terzo evento della stessa coppia autore/destinatario in 120 secondi, +2 punti di gioco. Il numero di sto cazzate rimane +1.
- Scudo: attivabile una volta per giorno (fuso Europe/Rome), blocca il prossimo evento ricevuto; non altera il contatore.
- Tribunale: solo il destinatario può contestare un evento non bloccato; un voto per membro già presente all'apertura; maggioranza assoluta annulla/conferma; parità o caso scaduto dopo 24 ore confermano il punto.
- Re degli ultimi 7 giorni in base ai punti; classifica totale, ultime 24 ore, 7 giorni e punti.
- Hall of Fame dei mesi UTC conclusi; statistiche personali per 7 giorni UTC; rivalità aggregate.
- Trofei raggiungendo 1, 10, 50, 100 segnalazioni ricevute attive; titoli e temi sbloccabili.
- Avatar emoji o foto JPEG quadrata ridotta a 160px; quattro temi, soprannome e titoli.
- Animazione +1 / combo, suoni sintetici, vibrazione disattivabili.
- Avvisi in-app e notifiche Android periodiche tramite JobScheduler: il sistema può ritardare il controllo in background, normalmente non prima di 15 minuti. Non è stato configurato un servizio push FCM; notifiche istantanee a app chiusa non sono garantite.
- Recupero profilo tramite il codice personale segreto. Conservarlo privatamente; non è il codice d'invito del gruppo.

## Server

Il progetto usa le API HTTPS di Sto Cazzando già pubblicate:
`https://sto-cazzando.forgivinggown1.chatgpt.site/api/group`
Questo è un endpoint dati, non un sito caricato nell'app. I gruppi e gli eventi sono persistenti nel database condiviso. La versione 2 del backend conserva i dati già presenti.

La richiesta è POST JSON con `action`, `version: 2` e (dopo l'accesso) `token`.
Il codice personale è un token di accesso; viene memorizzato privatamente dall'app, non nei file di progetto.

Azioni: create, join, recover, state, add, undo, shield, contest, vote, profile.

Le API aggiornate sono state validate tramite test del codice server con database SQLite locale (gruppo con tre profili, conteggi, combo, idempotenza, scudo, contestazione, voto, profilo, recupero, trofei e annullamento). La build server è stata pubblicata. L'app Android è stata verificata sintatticamente, ma non ancora compilata o provata su Android.

## 2.0.1 — Correzione avvio
- Permesso ACCESS_NETWORK_STATE richiesto dalle operazioni JobScheduler con vincolo di rete.
- Il servizio notifiche opzionale non blocca più l'apertura dell'app e si attiva solo dopo il primo accesso a un gruppo.
- Smoke test Android 15 in CI: installazione e apertura della schermata iniziale.
