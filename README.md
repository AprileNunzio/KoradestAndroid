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

### Home, Ricerca Globale, Widget & Onboarding
- **Panoramica giornaliera compatta**: saluto personalizzato, **Prossimo accredito** (o ultimo accredito) da NoiPA, **Disponibilità del mese** del bilancio familiare, scadenze imminenti, riepilogo del servizio scolastico in corso e giorni di malattia.
- **Ricerca Globale Unificata (icona lente)**: interroga istantaneamente in locale cedolini, pagamenti e rate NoiPA, movimenti del bilancio, assenze, servizi e titoli scolastici, documenti della cassaforte cifrata e le **62.783 scuole del catalogo MIM**.
- **Widget Android cifrato & Azioni rapide**: widget nativo ridimensionabile con stato salvato in **Tink AEAD** (nessun importo in chiaro su disco), pulsante rapido **Nascondi/Mostra (`•••••`)** direttamente sul widget, **Quick Settings Tile** nella tendina Android e **App Shortcuts** sull'icona (Cedolino, Bilancio, Carriera, Ricerca).
- **Checklist "Configura Koradest in 3 minuti"**: scheda iniziale discreta e nascondibile che guida tra blocco biometrico, sincronizzazione NoiPA, servizi Carriera e avvio Bilancio.
- **Modalità privacy globale persistente (icona occhio)**: impostazione sincronizzata e ricordata tra le sessioni per mascherare istantaneamente tutti gli importi sensibili (`•••••`) su Home, NoiPA, Bilancio, Assenze, Ricerca e Widget.
- **Compilazione automatica (`AutoFill`)**: propone l'importazione guidata dei dati già letti da NoiPA verso Profilo personale, Carriera e conto dello stipendio nel Bilancio.
- **Il mio percorso (`Journey`)**: ricostruzione cronologica della carriera scolastica, traguardo 24 mesi, passaggi di ruolo e punteggio graduatoria ATA (O.M. 21/2009).

### NoiPA Pro, Audit Busta Paga & Compensi Accessori
- **Accesso ufficiale SPID e CIE**: autenticazione tramite finestra interna HTTPS verso i portali ufficiali NoiPA, con supporto al flusso CIE tramite app `CieID`.
- **Sincronizzazione locale cifrata**: pannello **Aggiorna (Dati salvati sul telefono)** in evidenza in cima alla schermata principale, con consultazione offline dei dati salvati.
- **Lettore intelligente PDF Cedolini, Audit automatico & Confronto mese su mese**: estrazione locale sul dispositivo (con supporto `FlateDecode` e `ASCII85Decode`), **Controllo automatico busta paga** (verifica Brunetta su malattie esenti, RPD/CIA mancanti su supplenze brevi, cali netti anomali ≥ 15%, conguagli IRPEF e trattenute prestiti/Fondo Espero) e confronto con il mese precedente e lo stesso mese dell'anno scorso.
- **Calcolatore Compensi Accessori (FIS / MOF / PNRR / Ore Eccedenti)**: stima lordo dipendente → netto (INPS + IRPEF marginale) con distinzione tra compensi da liquidare e liquidati.
- **Cedolini e Certificazione Unica (CU)**: elenco per anno, visualizzazione PDF integrata con zoom, stampa e salvataggio sicuro.
- **Pagamenti e Rate (Monitoraggio Contratti Scuola & Supplenti Brevi)**:
  - **Prossimo pagamento & Arretrati in Home**: mostra sia gli accrediti con data confermata sia tutte le **rate ancora da pagare e gli arretrati** dei mesi precedenti (anche quando l'importo è ancora in calcolo o manca la data di esigibilità), con stato in tempo reale (*In elaborazione*, *Accettato scuola*, *In attesa di fondi*, *Autorizzato pagamento*).
  - **Vista Rate completa (*Da pagare* vs *Pagate*)**: riepilogo immediato di quante rate e quanti euro risultano già pagati rispetto a quelli ancora in sospeso, filtri rapidi (`Tutte`, `Da pagare`, `Pagate`), arretrati sempre in cima tra tutti gli anni e badge dedicati.
  - **Dettaglio Rata completo (stile NoiPA + Timeline 5 step)**:
    - **Timeline a 5 step**: *Rata maturata (con avviso arretrato)* → *Accettazione scuola (con Data autoriz. scuola)* → *Approvazione e fondi MIM/MEF* → *Esigibilità* → *Riscossione/Pagato*.
    - **Dati della rata**: Contratto, Periodo da/a, Stato lavorazione ufficiale, Data autoriz. scuola, Capitolo di bilancio, Importo lordo, Ritenute Prev. Lav., Ritenute Prev. Dat., Ritenute IRAP, Ritenute fiscali, Conguaglio e Netto stimato.
    - **Tabelle analitiche**: **Voci retribuite**, **Ritenute** e **Riduzioni** (assenze malattia, visite mediche, ecc.), più ordini di pagamento, coordinate di accredito (solo ultime 4 cifre), estremi contabili, contratti attivi e cedolini collegati.
- **Retribuzione annua, Contratti, TFR e Scatto di anzianità**: grafici di ripartizione lordo/netto, andamento mensile, stima del prossimo scatto di anzianità per personale di ruolo e suggerimenti contestuali.

### Carriera Scolastica 360°, Docenti GPS Pro & Assenze Pro
- **Importazione da NoiPA e da PDF Istanze Online (POLIS)**: classificazione automatica per singolo contratto del profilo ATA/scolastico, importazione offline di servizi e titoli dai PDF di Istanze Online con anteprima e deduplicazione intelligente.
- **Servizi, Titoli e Graduatorie ATA (3ª fascia & 24 mesi)**: catalogo offline indicizzato per provincia/regione di 62.783 scuole statali e paritarie MIM, calcolo trasparente Terza Fascia e Graduatoria Permanente 24 mesi (O.M. 21/2009), simulatore *"Cosa succede se..."* e **Checklist Requisiti ATA** (voto di accesso, certificazione **CIAD**, soglia 23 mesi e 16 giorni, codici meccanografici).
- **Docenti GPS Pro (O.M. 88/2024) & Pianificatore 150 Scuole**: valutazione per **Classe di Concorso** (servizio specifico/aspecifico, data scrutinio personalizzabile, tabella titoli docenti) e pianificatore ordinabile fino a 150 preferenze GPS / 20 GI con esportazione CSV.
- **Esportazione Fascicolo Carriera in PDF**: generazione multipagina A4 ordinata cronologicamente pronta per sindacati, segreterie e controllo domande POLIS.
- **Assenze, Ferie, Permessi 104, Brunetta & Assistente NASpI Pro**:
  - Calcolo automatico **Ferie maturate/residue** (30 o 32 giorni/anno + 4 festività soppresse) e stima monetizzabilità a fine supplenza.
  - Contatori **Permessi retribuiti CCNL** (motivi personali, esami/concorsi, lutto, matrimonio, **Legge 104** mensile), evidenza **decurtazione Brunetta** (primi 10 giorni di malattia) e calcolo comporto triennale.
  - **Assistente Fine Contratto & NASpI con Décalage e Calendario `.ics`**: soglie INPS storicizzate per anno, proiezione **décalage −3% dal 6°/8° mese** ed esportazione diretta delle scadenze in formato **`.ics`** (RFC 5545).

### Bilancio Familiare Pro, "Pronto per il 730 Pro" & Gestione Debiti
- **Ponte 1-tap NoiPA → Bilancio**: propone la registrazione con un tocco degli stipendi/pagamenti NoiPA già riscossi con deduplicazione automatica.
- **Importazione estratti conto bancari (CSV) & Ricerca movimenti**: importazione da file CSV bancari italiani con auto-rilevamento delimitatore, auto-categorizzazione, tag automatico `#730`, deduplicazione e barra di ricerca istantanea nei movimenti.
- **Sezione "Pronto per il 730 Pro" & Fondo Estate / Precari**: calcolo reale interessi mutuo tramite **ammortamento alla francese**, filtro **tracciabilità `#contanti`** (con eccezione farmacie/SSN), tetto assicurazioni 530 €, **deducibilità Fondo Espero** ad aliquota marginale IRPEF rilevata dai cedolini NoiPA, esportazione **Riepilogo CAF (`.txt`)** e piano risparmio **Fondo Estate**.
- **Conti, Carte, Casa, Debiti e Analisi**: saldi multi-conto, carte di debito/credito, affitti, mutui/prestiti (inclusa cessione del quinto), simulatore **Valanga / Palla di neve**, regola 50/30/20 e andamento 12 mesi.

### Cassaforte Documenti, Ripristino Backup `.kdx` v4 & Privacy GDPR
- **Cassaforte Documenti Cifrata (con Scadenzario & Promemoria post-riavvio)**: archivio locale protetto con Streaming AEAD per contratti firmati, certificati di servizio, diplomi/CIAD, documenti d'identità e ricevute 730, con avvisi automatici Doze-safe ripristinati dopo riavvio/aggiornamento del dispositivo.
- **Backup & Ripristino completo `.kdx` v4**: esportazione cifrata (`PBKDF2-HMAC-SHA512` + `AES-256-GCM`) comprensiva di **documenti della Cassaforte e PDF NoiPA salvati**, con verifica frase segreta e anteprima dettagliata prima del ripristino.
- **Anagrafica locale, Build Riproducibili & Centro Privacy GDPR**: validazione codice fiscale e IBAN italiano, consensi granulari separati (art. 6.1.a e art. 9.2.a), retention configurabile (1–10 anni), audit log locale, `dependenciesInfo` disabilitato per build riproducibili e cancellazione irreversibile di tutti i dati.

---

## Sicurezza e Privacy by Design

Koradest adotta un'architettura **offline-first / zero-server** (nessun backend dello sviluppatore, nessuna telemetria, nessuna pubblicità):

| Livello | Meccanismo implementato |
| --- | --- |
| **Database** | Room cifrato con **SQLCipher** (`AES-256`), passphrase gestita tramite **Google Tink** con chiave master nell'**Android Keystore** (con supporto **StrongBox** quando disponibile e vincolo dispositivo sbloccato). |
| **Preferenze e Archivio** | DataStore cifrato con **AEAD** autenticato legato al nome della chiave. |
| **Documenti PDF & Cassaforte** | Cedolini, CU e documenti della Cassaforte salvati localmente con **Streaming AEAD**; nessun backup cloud (`allowBackup=false`). |
| **Rete** | **OkHttp** con TLS 1.2/1.3, redirect automatici disabilitati e **Certificate Pinning** su `noipa.mef.gov.it` e `accessnoipa.mef.gov.it` con pin di backup. WebView di login isolata (`file://` e `content://` disabilitati, errori SSL bloccati). |
| **Accesso e Schermo** | Blocco biometrico di Classe 3 (o credenziali del dispositivo) attivo di default con timeout configurabile, `FLAG_SECURE` globale contro screenshot, stato del **Widget cifrato con Tink AEAD** e modalità privacy persistente (Widget + Quick Settings Tile). |
| **Backup & Ripristino** | File `.kdx` v4 cifrato con frase segreta utente (**PBKDF2-HMAC-SHA512**, 600.000 iterazioni + **AES-256-GCM**) completo di Cassaforte e PDF NoiPA salvati, con importazione e ripristino verificato. Specifica in [`docs/export-format.md`](docs/export-format.md). |
| **Permessi Android** | Solo `INTERNET`, `POST_NOTIFICATIONS` (opzionale) e `RECEIVE_BOOT_COMPLETED` (ripristino promemoria locali dopo riavvio). Build riproducibili (`dependenciesInfo` disabilitato). |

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
| `:core:domain` | Use case, contratti dei repository e motori di calcolo puri (bilancio familiare, 730 Pro, debiti, comporto, NASpI con décalage, Audit busta paga, FIS, `.ics`, record NoiPA e stato rate). |
| `:core:data` | Implementazioni dei repository, cache cifrata dei PDF, archivio NoiPA, esportazione/ripristino `.kdx` v4 (inclusi Cassaforte e PDF) e retention. |
| `:core:database` | Database Room + SQLCipher, DAO, entità, migrazioni e schemi esportati. |
| `:core:network` | Client `OkHttpNoipaApi`, pinning certificati MEF con pin di backup, gestione sessione NoiPA/Monitoraggio Contratti Scuola e parser `Dettaglio Rata`. |
| `:core:security` | Wrapper Android Keystore / StrongBox, Tink AEAD / Streaming AEAD, `PassphraseCipher` e cancellazione sicura file/chiavi. |
| `:core:designsystem` | Tema Material 3 (Chiaro, Scuro, Alto contrasto, Dynamic Color), componenti adattivi, grafici, guide e `MoneyFormatter`. |
| `:feature:home` | Dashboard Home (inclusi Prossimo pagamento e arretrati rate), Ricerca Globale, `AutoFill`, `Journey` e hub collegamenti. |
| `:feature:noipa` | Login SPID/CIE, sincronizzazione NoiPA, Cedolini con Audit automatico, CU, Pagamenti e Rate (*Da pagare* vs *Pagate*, Timeline 5 step, Dettaglio Rata completo), Retribuzione, Contratti, TFR e Scatto di anzianità. |
| `:feature:bilancio` | Bilancio familiare completo: Oggi, Movimenti, Conti, Carte, Affitti, Mutui/Prestiti, Analisi, Piano e 730 Pro (export CAF). |
| `:feature:servizi` | Gestione carriera scolastica, servizi, titoli, graduatorie ATA 3ª fascia / 24 mesi e supporto Docenti GPS. |
| `:feature:assenze` | Registro assenze, ferie, permessi, comporto malattia e Assistente NASpI con décalage ed export `.ics`. |
| `:feature:anagrafica` | Profilo personale, Cassaforte documenti cifrata, indirizzi, contatti e coordinate bancarie. |
| `:feature:famiglia` | Conti, obiettivi, previsioni e flussi di cassa familiari. |
| `:feature:privacy` | Impostazioni, consensi GDPR, informativa legale, sicurezza biometrica, backup/ripristino `.kdx` v4 e cancellazione dati. |
| `:module:profile` | Logica e validatori di profilo personale, codice fiscale e IBAN italiano. |
| `:module:family` | Motore statistico e proiezioni finanziarie familiari. |
| `:module:schools` | Catalogo offline compresso delle 62.783 scuole italiane indicizzato per provincia/regione. |
| `:module:scoring` | Motore di calcolo punteggi ATA (O.M. 21/2009), Docenti GPS Pro (O.M. 88/2024) e Pianificatore 150 Scuole. |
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
