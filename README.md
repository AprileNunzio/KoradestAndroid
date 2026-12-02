# Koradest Android

[![Android CI](https://github.com/AprileNunzio/KoradestAndroid/actions/workflows/android.yml/badge.svg)](https://github.com/AprileNunzio/KoradestAndroid/actions/workflows/android.yml)
[![Latest Release](https://img.shields.io/github/v/release/AprileNunzio/KoradestAndroid?label=APK%20Release)](https://github.com/AprileNunzio/KoradestAndroid/releases/latest)
![Android Min SDK](https://img.shields.io/badge/minSdk-30%20(Android%2011)-3DDC84?logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/targetSdk-37.2-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)

**Koradest** è un'applicazione Android nativa, privata e cifrata progettata per il personale della scuola italiana (ATA e docenti). Riunisce in un unico spazio locale la consultazione **NoiPA**, la gestione della **carriera scolastica** (servizi, punteggi 24 mesi, scatti di anzianità, assenze e comporto) e il **bilancio familiare**, senza server intermedi e con crittografia end-to-end sul dispositivo.

> **Avviso di indipendenza**
> Koradest è un progetto indipendente sviluppato da Nunzio Aprile (NunzioTech). **Non è un'applicazione ufficiale** e non è affiliata, approvata o collegata al Ministero dell'Economia e delle Finanze (MEF), a NoiPA, al Ministero dell'Istruzione e del Merito (MIM), ad AgID o ai gestori SPID/CIE. I dati scaricati restano esclusivamente sul telefono dell'utente.

---

## Funzionalità principali

### Home & Compilazione automatica
- **Panoramica giornaliera compatta**: saluto personalizzato, **Prossimo accredito** (o ultimo accredito) da NoiPA, **Disponibilità del mese** del bilancio familiare, scadenze imminenti, riepilogo del servizio scolastico in corso e giorni di malattia.
- **Modalità privacy rapida (icona occhio)**: nasconde e mostra istantaneamente tutti gli importi sensibili (`•••••`) direttamente dalla Home, da NoiPA e dal Bilancio.
- **Compilazione automatica (`AutoFill`)**: propone l'importazione guidata dei dati già letti da NoiPA verso Profilo personale, Carriera e conto dello stipendio nel Bilancio.
- **Il mio percorso (`Journey`)**: ricostruzione cronologica della carriera scolastica, traguardo 24 mesi, passaggi di ruolo e punteggio graduatoria ATA (O.M. 21/2009).

### NoiPA
- **Accesso ufficiale SPID e CIE**: autenticazione tramite finestra interna HTTPS verso i portali ufficiali NoiPA, con supporto al flusso CIE tramite app `CieID`.
- **Sincronizzazione locale cifrata**: pannello **Aggiorna (Dati salvati sul telefono)** in evidenza in cima alla schermata principale, con consultazione offline dei dati salvati.
- **Cedolini e Certificazione Unica (CU)**: elenco per anno, visualizzazione PDF integrata con zoom, stampa e salvataggio sicuro.
- **Pagamenti e Rate (Monitoraggio Contratti Scuola)**:
  - **Prossimo pagamento** e **Ordini di pagamento** con timeline di emissione, data di esigibilità e data di riscossione, importo netto, IRPEF netta, coordinate di accredito (solo ultime 4 cifre del conto), estremi contabili, contratti e riduzioni collegate.
  - **Rate di competenza** cliccabili con schermata dedicata **Dettaglio rata**: mostra stato di autorizzazione/ordine di pagamento, timeline completa, date di esigibilità e riscossione, ordini collegati, contratti attivi nel periodo, voci della rata e cedolini collegati.
- **Retribuzione annua, Contratti, TFR e Scatto di anzianità**: grafici di ripartizione lordo/netto, andamento mensile, stima del prossimo scatto di anzianità per personale di ruolo e suggerimenti contestuali.

### Carriera scolastica e Assenze
- **Servizi e contratti**: gestione dei servizi scolastici con ricerca istantanea nel catalogo pubblico ufficiale delle scuole italiane (62.783 istituti statali e paritari, inclusi codici meccanografici).
- **Titoli e punteggi**: calcolo del punteggio per graduatoria 24 mesi ATA secondo le tabelle A/1–A/5 dell'O.M. 21/2009.
- **Assenze e comporto malattia**: tracciamento di ferie, permessi e malattia con calcolo automatico del periodo di comporto negli ultimi 3 anni e delle fasce retributive.

### Bilancio familiare e Gestione debiti
- **Oggi e Movimenti**: calcolo automatico di quanto resta disponibile nel mese e della quota giornaliera spendibile, con integrazione opzionale degli stipendi e pagamenti attesi da NoiPA.
- **Conti, Carte e Trasferimenti**: saldi multi-conto, carte di debito e credito (plafond, estratti conto, addebiti, interessi stimati) e trasferimenti interni.
- **Casa e Debiti**: gestione affitti, mutui e prestiti (inclusa cessione del quinto), piano di ammortamento e simulatore di estinzione debiti con strategia **Valanga** o **Palla di neve**.
- **Analisi e Piano**: distribuzione spese per categoria, regola 50/30/20, andamento 12 mesi, voci ricorrenti, limiti di spesa mensili e consigli personalizzati.
- **Privacy importi**: pulsante occhio nella barra superiore per mascherare tutti i valori in tutte le schede e nei dettagli finanziamento.

### Profilo personale, Privacy e Sicurezza
- **Anagrafica locale**: dati personali, documenti di identità, titoli di studio, contatti, riferimenti bancari e nucleo familiare con validazione di codice fiscale e IBAN italiano.
- **Centro Privacy & GDPR**: consensi granulari separati (sincronizzazione NoiPA art. 6.1.a e dati sulla salute art. 9.2.a), retention automatica configurabile (1–10 anni), registro locale degli accessi, esportazione cifrata e cancellazione irreversibile di tutti i dati.

---

## Sicurezza e Privacy by Design

Koradest adotta un'architettura **offline-first / zero-server** (nessun backend dello sviluppatore, nessuna telemetria, nessuna pubblicità):

| Livello | Meccanismo implementato |
| --- | --- |
| **Database** | Room cifrato con **SQLCipher** (`AES-256`), passphrase gestita tramite **Google Tink** con chiave master nell'**Android Keystore** (con supporto **StrongBox** quando disponibile e vincolo dispositivo sbloccato). |
| **Preferenze e Archivio** | DataStore cifrato con **AEAD** autenticato legato al nome della chiave. |
| **Documenti PDF** | Cedolini e CU salvati localmente con **Streaming AEAD**; nessun backup cloud (`allowBackup=false`). |
| **Rete** | **OkHttp** con TLS 1.2/1.3, redirect automatici disabilitati e **Certificate Pinning** su `noipa.mef.gov.it` e `accessnoipa.mef.gov.it` con pin di backup. WebView di login isolata (`file://` e `content://` disabilitati, errori SSL bloccati). |
| **Accesso e Schermo** | Blocco biometrico di Classe 3 (o credenziali del dispositivo) attivo di default con timeout configurabile e `FLAG_SECURE` globale contro screenshot di sistema. |
| **Esportazione** | File `.kdx` cifrato con frase segreta utente (**PBKDF2-HMAC-SHA512**, 600.000 iterazioni + **AES-256-GCM**). Specifica completa in [`docs/export-format.md`](docs/export-format.md). |
| **Permessi Android** | Solo `INTERNET` e `USE_BIOMETRIC` (più promemoria opzionali). |

---

## Architettura

Il progetto è strutturato in un'architettura **multi-modulo Gradle** basata su **Clean Architecture** e **MVI** (`UiState` + `Event` + `StateFlow`) con convention plugin dedicati in `build-logic`:

```mermaid
flowchart TD
    app[":app"] --> features[":feature:*"]
    app --> coreData[":core:data"]
    app --> coreSec[":core:security"]
    app --> coreNet[":core:network"]
    app --> coreDb[":core:database"]

    features --> coreDomain[":core:domain"]
    features --> coreDs[":core:designsystem"]
    features --> modules[":module:*"]

    coreData --> coreDomain
    coreData --> coreDb
    coreData --> coreNet
    coreData --> coreSec

    coreDomain --> coreModel[":core:model"]
    coreDb --> coreModel
    coreNet --> coreModel
    modules --> coreModel
```

### Elenco moduli

| Modulo | Responsabilità |
| --- | --- |
| `:app` | Entry point Android, navigazione top-level adattiva, blocco biometrico, promemoria e DI root (Hilt). |
| `:core:model` | Modelli di dominio puri, `Outcome`, `AppError`, serializzazione e strutture dati NoiPA/Bilancio/Scuola. |
| `:core:domain` | Use case, contratti dei repository e motori di calcolo puri (bilancio familiare, debiti, comporto, record NoiPA, crediti). |
| `:core:data` | Implementazioni dei repository, cache cifrata dei PDF, archivio NoiPA, esportazione JSON/PDF cifrata `.kdx` e retention. |
| `:core:database` | Database Room + SQLCipher, DAO, entità, migrazioni e schemi esportati. |
| `:core:network` | Client `OkHttpNoipaApi`, pinning certificati MEF, gestione sessione NoiPA/Monitoraggio Contratti Scuola e parser risposte. |
| `:core:security` | Wrapper Android Keystore / StrongBox, Tink AEAD / Streaming AEAD, `PassphraseCipher` e cancellazione sicura file/chiavi. |
| `:core:designsystem` | Tema Material 3 (Chiaro, Scuro, Alto contrasto, Dynamic Color), componenti adattivi, grafici, guide e `MoneyFormatter`. |
| `:feature:home` | Dashboard Home, Compilazione automatica (`AutoFill`), Percorso di carriera (`Journey`) e hub collegamenti. |
| `:feature:noipa` | Login SPID/CIE, sincronizzazione NoiPA, Cedolini, CU, Pagamenti, Dettaglio Rate, Retribuzione, Contratti, TFR e Scatto di anzianità. |
| `:feature:bilancio` | Bilancio familiare completo: Oggi, Movimenti, Conti, Carte, Affitti, Mutui/Prestiti, Analisi e Piano. |
| `:feature:servizi` | Gestione carriera scolastica, servizi, titoli e calcolo punteggi graduatoria 24 mesi. |
| `:feature:assenze` | Registro assenze, ferie, permessi e calcolo comporto malattia. |
| `:feature:anagrafica` | Profilo personale, documenti, indirizzi, contatti e coordinate bancarie. |
| `:feature:famiglia` | Conti, obiettivi, previsioni e flussi di cassa familiari. |
| `:feature:privacy` | Impostazioni, consensi GDPR, informativa legale, sicurezza biometrica, esportazione `.kdx` e cancellazione dati. |
| `:module:profile` | Logica e validatori di profilo personale, codice fiscale e IBAN italiano. |
| `:module:family` | Motore statistico e proiezioni finanziarie familiari. |
| `:module:schools` | Catalogo offline compresso delle scuole italiane e ricerca full-text normalizzata. |
| `:module:scoring` | Motore di calcolo punteggi ATA (O.M. 21/2009) e stime temporali di carriera. |
| `build-logic` | Convention plugin Gradle centralizzati (Kotlin 21, `allWarningsAsErrors`, Lint strict, Compose, Hilt). |

---

## Stack tecnologico

- **Linguaggio e Build**: Kotlin `2.4.21`, Java `21`, Gradle `9.9.2`, Android Gradle Plugin `9.5.2`, KSP `2.3.14`
- **UI**: Jetpack Compose (BOM `2026.11.01`), Material 3, Material 3 Adaptive Navigation Suite, supporto localizzazione **Italiano** e **Inglese**
- **DI & Concorrenza**: Dagger Hilt `2.60.1`, Kotlin Coroutines `1.11.0`, `kotlinx.serialization`, `kotlinx.collections.immutable`
- **Persistenza & Sicurezza**: Room `2.8.5`, SQLCipher `4.20.0`, DataStore `1.3.0`, Google Tink `1.24.0`, AndroidX Biometric `1.1.0`
- **Rete**: OkHttp `5.5.1`
- **Testing**: JUnit 4, MockK, Turbine, OkHttp MockWebServer, Robolectric (inclusi test WCAG contrasto e screenshot del design system)

---

## Compilazione, Test e Verifica

### Prerequisiti
- **JDK 21** (es. Eclipse Temurin 21)
- **Android SDK** con `platforms;android-37.2`
- Variabile d'ambiente `ANDROID_HOME` configurata

### Comandi principali

```bash
# Build completa, test unitari e Android Lint (warning trattati come errori)
./gradlew build --no-daemon

# Solo test unitari di debug
./gradlew testDebugUnitTest --no-daemon

# Build APK di debug
./gradlew :app:assembleDebug --no-daemon

# Build APK di release (richiede le variabili di firma se si vuole l'APK firmato)
./gradlew :app:assembleRelease --no-daemon
```

> Il progetto imposta `allWarningsAsErrors = true` per Kotlin e `warningsAsErrors = true` / `abortOnError = true` per Android Lint su tutti i moduli.

---

## CI/CD e Release APK automatiche

La pipeline [`.github/workflows/android.yml`](.github/workflows/android.yml) su GitHub Actions esegue automaticamente:
1. **`verify`**: installa la piattaforma Android 37.2 ed esegue `./gradlew build :app:assembleRelease`.
2. **`release`**: su `push` o `workflow_dispatch` sul branch `main`, firma l'APK release con la keystore configurata nei GitHub Secrets, verifica la firma tramite `apksigner` e pubblica una nuova GitHub Release `v2.0.<run_number>` con l'APK e il relativo file `.sha256`.

I dettagli per configurare la firma sono documentati in [`docs/release-setup.md`](docs/release-setup.md).

---

## Open Data e Attribuzioni

Il catalogo offline degli istituti scolastici in `:module:schools` è generato tramite [`tools/schools/build_catalog.py`](tools/schools/build_catalog.py) dai dataset open data ufficiali del **Ministero dell'Istruzione e del Merito** (`SCUANAGRAFESTAT`, `SCUANAAUTSTAT`, `SCUANAGRAFEPAR`, `SCUANAAUTPAR`) pubblicati sul [Portale Unico dei Dati della Scuola](https://dati.istruzione.it/opendata/opendata/catalogo/) con licenza **IODL 2.0 (Italian Open Data License 2.0)**.

---

## Design System e Accessibilità

L'interfaccia supporta temi Chiaro, Scuro, Dynamic Color (Android 12+), Alto Contrasto, scalatura font fino al 200% e layout adattivo smartphone/tablet. Gli screenshot di verifica del Design System sono disponibili in [`docs/screenshots/`](docs/screenshots/):

| Chiaro | Scuro | Alto contrasto | Tablet |
| :---: | :---: | :---: | :---: |
| ![Light](docs/screenshots/phone_light.png) | ![Dark](docs/screenshots/phone_dark.png) | ![High Contrast](docs/screenshots/phone_high_contrast.png) | ![Tablet](docs/screenshots/tablet_light.png) |

---

## Documentazione aggiuntiva

- [`docs/export-format.md`](docs/export-format.md) — Specifica binaria e script di decifratura del formato di esportazione `.kdx`
- [`docs/release-setup.md`](docs/release-setup.md) — Configurazione della keystore e dei secret GitHub Actions per le release firmate
- [`docs/report-finale.md`](docs/report-finale.md) — Riepilogo architetturale e audit tecnico di sicurezza/qualità
