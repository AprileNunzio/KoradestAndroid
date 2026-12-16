<div align="center">

<img src="docs/assets/hero-banner.svg" alt="Koradest Android" width="100%" />

<br />

[![Android CI](https://img.shields.io/github/actions/workflow/status/AprileNunzio/KoradestAndroid/android.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=CI%20Build)](https://github.com/AprileNunzio/KoradestAndroid/actions/workflows/android.yml)
[![Latest Release](https://img.shields.io/github/v/release/AprileNunzio/KoradestAndroid?style=for-the-badge&logo=android&logoColor=white&color=10B981&label=APK%20Release)](https://github.com/AprileNunzio/KoradestAndroid/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/AprileNunzio/KoradestAndroid/total?style=for-the-badge&logo=github&logoColor=white&color=6366F1&label=Download)](https://github.com/AprileNunzio/KoradestAndroid/releases)
[![Stars](https://img.shields.io/github/stars/AprileNunzio/KoradestAndroid?style=for-the-badge&logo=github&logoColor=white&color=F59E0B&label=Stars)](https://github.com/AprileNunzio/KoradestAndroid/stargazers)
[![License](https://img.shields.io/github/license/AprileNunzio/KoradestAndroid?style=for-the-badge&color=0EA5E9)](LICENSE)

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Android Min SDK](https://img.shields.io/badge/Android-11%2B%20(API%2030)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/targetSdk-37.2-3DDC84?style=flat-square&logo=android&logoColor=white)
![Zero Server](https://img.shields.io/badge/Privacy-Zero%20Server%20%C2%B7%20100%25%20Locale-10B981?style=flat-square&logo=shield&logoColor=white)
![Kora Assistant](https://img.shields.io/badge/Assistente%20Kora-Consulente%20730%20%26%20Espero-0D9488?style=flat-square)
![Languages](https://img.shields.io/badge/Lingue-IT%20%7C%20EN-64748B?style=flat-square)

<br />

<img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_happy.webp" alt="Kora, la mascotte consulente di Koradest" width="96" />

<h3>
  L'app Android nativa, privata e cifrata pensata per il personale della scuola italiana (ATA &amp; Docenti), con <strong>Kora</strong> come consulente fiscale e previdenziale sempre al tuo fianco.
</h3>

<p>
  <a href="#-download-e-installazione-apk"><strong>Download APK</strong></a>
  &nbsp;·&nbsp;
  <a href="#-conosci-kora-il-tuo-consulente-fiscale--diritti">Consulente &amp; Kora</a>
  &nbsp;·&nbsp;
  <a href="#-funzionalità-principali">Funzionalità</a>
  &nbsp;·&nbsp;
  <a href="#-sicurezza-e-privacy-by-design">Sicurezza</a>
  &nbsp;·&nbsp;
  <a href="#-design-system-e-screenshot">Screenshot</a>
  &nbsp;·&nbsp;
  <a href="#-architettura">Architettura</a>
  &nbsp;·&nbsp;
  <a href="#-compilazione-e-test">Compilazione</a>
  &nbsp;·&nbsp;
  <a href="CONTRIBUTING.md">Contribuire</a>
</p>

</div>

---

## ✨ Perché Koradest?

<table>
  <tr>
    <td width="33.3%" valign="top">
      <h3>🔒 Zero Server, Zero Tracking</h3>
      <p>Nessun backend dello sviluppatore, nessuna telemetria, nessuna pubblicità. Il tuo telefono parla <strong>direttamente</strong> con i portali ufficiali NoiPA e conserva tutto in locale.</p>
    </td>
    <td width="33.3%" valign="top">
      <h3>🛡️ Crittografia Hardware</h3>
      <p>Database <strong>SQLCipher AES-256</strong>, chiavi in <strong>Google Tink + Android Keystore / StrongBox</strong>, Cassaforte in <strong>Streaming AEAD</strong>, Widget cifrato e backup <code>.kdx</code> v4.</p>
    </td>
    <td width="33.3%" valign="top">
      <h3>🎓 Pensata per la Scuola</h3>
      <p>Rate e arretrati <strong>supplenti brevi</strong>, Audit busta paga, catalogo offline di <strong>62.783 scuole MIM</strong>, punteggi <strong>ATA 24 mesi &amp; Docenti GPS</strong>, NASpI e <strong>730 Pro</strong>.</p>
    </td>
  </tr>
</table>

> [!IMPORTANT]
> **Avviso di indipendenza** — Koradest è un progetto open source indipendente sviluppato da Nunzio Aprile (NunzioTech). **Non è un'applicazione ufficiale** e non è affiliata, approvata o collegata al Ministero dell'Economia e delle Finanze (MEF), a NoiPA, al Ministero dell'Istruzione e del Merito (MIM), ad AgID o ai gestori SPID/CIE. I dati scaricati restano esclusivamente sul dispositivo dell'utente.

---

## 📲 Download e Installazione APK

<p align="center">
  <img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_celebrating.webp" alt="Kora festeggia l'installazione dell'APK" width="76" />
</p>

Gli APK firmati vengono compilati automaticamente da GitHub Actions con **build riproducibili** (`dependenciesInfo` disabilitato) e pubblicati con impronta **SHA-256** verificabile:

<div align="center">

[![Scarica ultima release APK](https://img.shields.io/badge/Scarica%20l'ultimo%20APK%20firmato-GitHub%20Releases-10B981?style=for-the-badge&logo=android&logoColor=white)](https://github.com/AprileNunzio/KoradestAndroid/releases/latest)

</div>

```bash
# Verifica l'integrità dell'APK scaricato tramite il file .sha256 allegato alla release
sha256sum -c Koradest-*.apk.sha256
```

---

## 🦉 Conosci Kora: il tuo Consulente Fiscale & Diritti

**Kora** è la mascotte animata originale di Koradest: ti accompagna in ogni sezione dell'app con popup contestuali (disattivabili in qualsiasi momento da *Impostazioni → Aspetto → Assistente Kora*) e guida il **Consulente Fiscale & Diritti**, un vero commercialista tascabile basato su **TUIR, Leggi di Bilancio, INPS e CCNL/ARAN** che legge e confronta tutta la tua storia (cedolini, CU, 730, servizi, assenze e spese mediche) 100% offline.

<div align="center">

| Accogliente & Guida | Credito 730 & Opportunità | Analisi ARAN & Servizi | Avviso Conguaglio & Rischi |
| :---: | :---: | :---: | :---: |
| <img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_happy.webp" alt="Kora sorridente - guida e consigli" width="110" /> | <img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_celebrating.webp" alt="Kora esultante - rimborso 730 e Fondo Espero" width="110" /> | <img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_thinking.webp" alt="Kora riflessivo - calcolo anzianità e tabelle ARAN" width="110" /> | <img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_concerned.webp" alt="Kora attento - rischio conguaglio multi-CU" width="110" /> |
| `HAPPY` · Consigli rapidi in tutta l'app | `CELEBRATING` · Crediti, rimborsi e vantaggi | `THINKING` · Verifica busta paga & servizi | `CONCERNED` · Rischi debito IRPEF & scadenze |

</div>

- **Hai diritto a dei soldi o devi darne allo Stato?**: stima 730 multi-anno con incrocio di CU NoiPA + CU extra (es. NASpI), **importazione offline da PDF CU e 730**, alert conguaglio multi-CU, franchigia spese mediche (129,11 €, esenzione Legge 104, tracciabilità), affitti, ISEE e **esportazione Fascicolo CAF in PDF**.
- **Verifica Stipendio vs Tabelle ARAN (con anzianità automatica)**: calcola automaticamente la tua fascia stipendiale (`0, 9, 15, 21, 28, 35` anni) dai servizi e dalle assenze inserite in app e controlla tabellare, RPD/CIA e prossimo scatto.
- **Fondo Espero spiegato semplice**: verdetto personalizzato *"A te conviene davvero?"* in base ad anni alla pensione e contratto (ruolo/precario), conteggio mensile in euro (*quanto metti tu → +1% gratis Stato → sconto IRPEF*), **confronto diretto Espero vs TFR INPS**, regola silenzio-assenso 9 mesi ARAN e FAQ pratiche.
- **Simulatore *What-If* & Scadenzario**: calcola quanto entra davvero **netto** da incarichi PNRR/FIS/Esami o versamenti aggiuntivi Espero e tiene sotto controllo scadenze fiscali e scolastiche.

---

## 🚀 Funzionalità principali

### 🏠 Home, Ricerca Globale, Widget & Onboarding
- **Panoramica giornaliera compatta**: saluto personalizzato, **Prossimo pagamento & Arretrati** da NoiPA, **Disponibilità del mese** del bilancio familiare, scadenze imminenti, riepilogo del servizio scolastico in corso e giorni di malattia.
- **Ricerca Globale Unificata**: interroga istantaneamente in locale cedolini, pagamenti e rate NoiPA, movimenti del bilancio, assenze, servizi e titoli scolastici, documenti della cassaforte cifrata e le **62.783 scuole del catalogo MIM**.
- **Widget Android cifrato & Azioni rapide**: widget nativo ridimensionabile con stato salvato in **Tink AEAD** (nessun importo in chiaro su disco), pulsante rapido **Nascondi/Mostra (`•••••`)** direttamente sul widget, **Quick Settings Tile** nella tendina Android e **App Shortcuts** sull'icona (Cedolino, Bilancio, Carriera, Ricerca).
- **Modalità privacy globale persistente**: maschera istantaneamente tutti gli importi sensibili (`•••••`) su Home, NoiPA, Bilancio, Assenze, Ricerca e Widget.
- **AutoFill & Il mio percorso (`Journey`)**: importazione guidata dei dati NoiPA verso Profilo, Carriera e conto stipendio nel Bilancio, più ricostruzione cronologica della carriera scolastica e traguardo 24 mesi.

### 💼 NoiPA Pro, Rate Supplenti Brevi & Audit Busta Paga
- **Accesso ufficiale SPID e CIE**: autenticazione tramite finestra interna HTTPS isolata verso i portali ufficiali NoiPA, con supporto al flusso CIE tramite app `CieID` e sincronizzazione locale offline.
- **Monitoraggio Contratti Scuola & Supplenti Brevi**:
  - **Prossimo pagamento & Arretrati in Home**: mostra sia gli accrediti con data confermata sia tutte le **rate ancora da pagare e gli arretrati** dei mesi precedenti (anche quando l'importo è ancora in calcolo o manca la data di esigibilità), con stato in tempo reale (*In elaborazione*, *Accettato scuola*, *In attesa di fondi*, *Autorizzato pagamento*).
  - **Vista Rate completa (*Da pagare* vs *Pagate*)**: riepilogo immediato di quante rate e quanti euro risultano già pagati rispetto a quelli ancora in sospeso, filtri rapidi (`Tutte`, `Da pagare`, `Pagate`) e arretrati sempre in cima tra tutti gli anni.
  - **Dettaglio Rata completo (stile NoiPA + Timeline 5 step)**:
    - **Timeline a 5 step**: *Rata maturata (con avviso arretrato)* → *Accettazione scuola (`Data autoriz. scuola`)* → *Approvazione e fondi MIM/MEF* → *Esigibilità* → *Riscossione/Pagato*.
    - **Quadro completo della rata**: Contratto, Periodo da/a, Stato lavorazione ufficiale, Data autoriz. scuola, Capitolo di bilancio, Importo lordo, Ritenute Prev. Lav., Ritenute Prev. Dat., Ritenute IRAP, Ritenute fiscali, Conguaglio e Netto stimato.
    - **Tabelle analitiche**: **Voci retribuite**, **Ritenute** e **Riduzioni** (assenze malattia, visite mediche, ecc.), più ordini di pagamento, coordinate di accredito (solo ultime 4 cifre), estremi contabili, contratti attivi e cedolini collegati.
- **Lettore PDF Cedolini, Audit automatico & Confronto mese su mese**: estrazione locale sul dispositivo (`FlateDecode` e `ASCII85Decode`), **Controllo automatico busta paga** (verifica Brunetta su malattie esenti, RPD/CIA mancanti su supplenze brevi, cali netti anomali ≥ 15%, conguagli IRPEF e trattenute prestiti/Fondo Espero) e confronto mese/anno.
- **Compensi Accessori (FIS / MOF / PNRR / Ore Eccedenti)**: stima lordo dipendente → netto (INPS + IRPEF marginale) con distinzione tra compensi da liquidare e liquidati.
- **Cedolini, CU, Retribuzione annua, TFR & Scatto di anzianità**: grafici lordo/netto, visualizzatore PDF con zoom/stampa e stima del prossimo scatto di anzianità per personale di ruolo.

### 🎓 Carriera Scolastica 360°, Docenti GPS Pro & Assenze / NASpI Pro
- **Importazione da NoiPA e PDF Istanze Online (POLIS)**: classificazione automatica per singolo contratto del profilo ATA/scolastico e importazione offline di servizi e titoli dai PDF POLIS con anteprima e deduplicazione.
- **Servizi, Titoli & Graduatorie ATA (3ª fascia & 24 mesi)**: catalogo offline indicizzato per provincia/regione di **62.783 scuole MIM**, calcolo trasparente Terza Fascia e Graduatoria Permanente 24 mesi (O.M. 21/2009), simulatore *"Cosa succede se..."* e **Checklist Requisiti ATA** (voto di accesso, certificazione **CIAD**, soglia 23 mesi e 16 giorni).
- **Docenti GPS Pro (O.M. 88/2024) & Pianificatore 150 Scuole**: valutazione per **Classe di Concorso** (servizio specifico/aspecifico, data scrutinio personalizzabile, tabella titoli docenti) e pianificatore ordinabile fino a **150 preferenze GPS / 20 GI** con esportazione CSV.
- **Fascicolo Carriera in PDF**: generazione multipagina A4 ordinata cronologicamente pronta per sindacati, segreterie e controllo domande POLIS.
- **Assenze, Ferie, Permessi 104, Brunetta & Assistente NASpI Pro**:
  - Calcolo automatico **Ferie maturate/residue** (30/32 giorni + 4 festività soppresse) e stima monetizzabilità a fine supplenza.
  - Contatori **Permessi retribuiti CCNL** (motivi personali, esami/concorsi, lutto, matrimonio, **Legge 104** mensile), evidenza **decurtazione Brunetta** e comporto triennale.
  - **Assistente Fine Contratto & NASpI**: soglie INPS storicizzate per anno, proiezione **décalage −3% dal 6°/8° mese** ed esportazione diretta delle scadenze in calendario **`.ics`** (RFC 5545).

### 💶 Bilancio Familiare Pro, Patrimonio, Sync P2P Wi-Fi & 730 Pro
- **Singolo, Conto Unico o Spese Condivise (Coppia)**: usabile da soli o in famiglia/coppia con attribuzione per persona su ogni entrata/uscita, regole di divisione (`50/50`, proporzionale al reddito, personale 100%) e **Conguaglio Coppia** automatico con saldo in 1 tap.
- **Sync P2P Wi-Fi Locale Crittografato (Zero-Server)**: associazione via **QR / codice temporaneo** (chiave 256-bit, fingerprint SHA-256, scadenza 2 min), scambio **AES-256-GCM** sulla LAN senza server esterni, **scanner mDNS in background** che gestisce IP DHCP dinamici e **risoluzione interattiva dei conflitti dello stesso giorno** (*Tieni mio*, *Partner*, *Entrambi*).
- **Patrimonio Netto, Autonomia & Salvadanai Condivisi**: calcolo in tempo reale del **Patrimonio Netto** (conti + salvadanai + depositi/ETF/immobili/fondo pensione − debiti), **Mesi di Autonomia di Emergenza**, obiettivi condivisi (Vacanze, Emergenza, Casa, Auto, Figli) e **Fondi Spese Annuali (Sinking Funds)** per bollo, assicurazione e TARI.
- **Ponte 1-tap NoiPA → Bilancio & Importazione CSV**: registra con un tocco gli accrediti NoiPA o importa estratti conto bancari CSV con auto-categorizzazione, deduplicazione e ricerca istantanea.
- **Sezione "Pronto per il 730 Pro" & Fondo Estate / Precari**: interessi mutuo (ammortamento alla francese), filtro tracciabilità `#contanti`, tetto assicurazioni 530 €, deducibilità **Fondo Espero**, export **Riepilogo CAF (`.txt`)** e piano risparmio **Fondo Estate**.
- **Conti, Carte, Casa, Debiti e Analisi**: saldi multi-conto, carte di debito/credito, affitti, mutui/prestiti, simulatore estinzione **Valanga / Palla di neve**, regola 50/30/20 e andamento 12 mesi.

### 🔐 Cassaforte Documenti, Backup `.kdx` v4 & Centro Privacy GDPR
- **Cassaforte Documenti Cifrata**: archivio locale protetto con Streaming AEAD per contratti firmati, certificati di servizio, diplomi/CIAD, documenti d'identità e ricevute 730, con promemoria Doze-safe ripristinati automaticamente dopo il riavvio del dispositivo.
- **Backup & Ripristino completo `.kdx` v4**: esportazione cifrata (`PBKDF2-HMAC-SHA512` + `AES-256-GCM`) comprensiva di **documenti della Cassaforte e PDF NoiPA salvati**, con verifica frase segreta e anteprima dettagliata prima del ripristino.
- **Anagrafica locale & Centro Privacy GDPR**: validazione codice fiscale e IBAN italiano, consensi granulari separati (art. 6.1.a e art. 9.2.a), retention configurabile (1–10 anni), audit log locale e cancellazione irreversibile di tutti i dati.

---

## 🛡️ Sicurezza e Privacy by Design

<p>
  <img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_concerned.webp" alt="Kora vigila sulla sicurezza e privacy dei tuoi dati" width="68" align="right" />
  <strong>Privacy senza compromessi:</strong> ogni calcolo di Kora (730, Fondo Espero, tabelle ARAN, cedolini e Cassaforte) viene eseguito esclusivamente sul tuo dispositivo, protetto da crittografia hardware.
</p>

<br clear="right" />

| Livello | Meccanismo implementato |
| :--- | :--- |
| **Database** | Room cifrato con **SQLCipher** (`AES-256`), passphrase gestita tramite **Google Tink** con chiave master nell'**Android Keystore** (**StrongBox** quando disponibile, vincolo dispositivo sbloccato). |
| **Preferenze & Archivio** | DataStore cifrato con **AEAD** autenticato legato al nome della chiave. |
| **Documenti PDF & Cassaforte** | Cedolini, CU e documenti della Cassaforte salvati localmente con **Streaming AEAD**; backup cloud disabilitato (`allowBackup=false`). |
| **Sync P2P Famiglia** | Scambio diretto LAN crittografato **AES-256-GCM** con associazione QR/fingerprint SHA-256, validazione IP privato e discovery locale mDNS (`_koradest._tcp.`) — zero server esterni. |
| **Rete** | **OkHttp** con TLS 1.2/1.3, redirect automatici disabilitati e **Certificate Pinning** su `noipa.mef.gov.it` e `accessnoipa.mef.gov.it` con pin di backup. WebView di login isolata (`file://` e `content://` disabilitati, errori SSL bloccati). |
| **Accesso & Schermo** | Blocco biometrico di Classe 3 (o credenziali del dispositivo) attivo di default con timeout configurabile, `FLAG_SECURE` globale contro screenshot, **Widget cifrato con Tink AEAD** e modalità privacy persistente (Widget + Quick Settings Tile). |
| **Backup & Ripristino** | Formato `.kdx` v4 cifrato con frase segreta utente (**PBKDF2-HMAC-SHA512**, 600.000 iterazioni + **AES-256-GCM**) completo di Cassaforte e PDF NoiPA. Specifica in [`docs/export-format.md`](docs/export-format.md). |
| **Permessi Android** | Solo `INTERNET`, `ACCESS_NETWORK_STATE` (vincolo rete `JobScheduler`), `POST_NOTIFICATIONS` (opzionale) e `RECEIVE_BOOT_COMPLETED` (ripristino promemoria locali). Build riproducibili (`dependenciesInfo` disabilitato). |

Per segnalare una vulnerabilità consulta la nostra [Security Policy](SECURITY.md).

---

## 🎨 Design System e Screenshot

Material 3 nativo con supporto completo a **Chiaro**, **Scuro**, **Dynamic Color (Android 12+)**, **Alto Contrasto**, scalatura font fino al **200%** e layout adattivo smartphone/tablet. Tutti gli screenshot sono generati direttamente dal codice Jetpack Compose reale con **dati 100% fittizi**:

### 📱 Schermate Principali (Smartphone)

| Home (Chiaro) | Home (Scuro) | NoiPA · Stipendi & Hub |
| :---: | :---: | :---: |
| <img src="docs/screenshots/screen_home_light.png" alt="Home Tema Chiaro" width="240" /> | <img src="docs/screenshots/screen_home_dark.png" alt="Home Tema Scuro" width="240" /> | <img src="docs/screenshots/screen_noipa_hub.png" alt="NoiPA Hub" width="240" /> |

| NoiPA · Rate & Arretrati | Bilancio · Oggi | Bilancio · Patrimonio & Salvadanai |
| :---: | :---: | :---: |
| <img src="docs/screenshots/screen_noipa_payments.png" alt="NoiPA Rate e Pagamenti" width="240" /> | <img src="docs/screenshots/screen_bilancio_today.png" alt="Bilancio Oggi" width="240" /> | <img src="docs/screenshots/screen_bilancio_wealth.png" alt="Bilancio Patrimonio e Salvadanai" width="240" /> |

| Bilancio · Famiglia & Sync P2P | Carriera Scuola · ATA & GPS | Assenze, Ferie & NASpI |
| :---: | :---: | :---: |
| <img src="docs/screenshots/screen_bilancio_family_sync.png" alt="Bilancio Famiglia e Sync P2P" width="240" /> | <img src="docs/screenshots/screen_career.png" alt="Carriera Scolastica" width="240" /> | <img src="docs/screenshots/screen_absences.png" alt="Assenze e NASpI" width="240" /> |

### ♿ Accessibilità & Tablet Adattivo

| Alto Contrasto (WCAG) | Scalatura Font 200% | Tablet Adattivo (1280×800dp) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/phone_high_contrast.png" alt="Alto Contrasto" width="240" /> | <img src="docs/screenshots/phone_font_200.png" alt="Scalatura Font 200%" width="240" /> | <img src="docs/screenshots/screen_tablet_home.png" alt="Layout Tablet Home" width="320" /> |

---

## 🏗️ Architettura

Progetto **multi-modulo Gradle** basato su **Clean Architecture** e **MVI** (`UiState` + `Event` + `StateFlow`) con convention plugin centralizzati in `build-logic`:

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

<details>
<summary><strong>📦 Esplora tutti i 21 moduli Gradle</strong></summary>

<br />

| Modulo | Responsabilità |
| :--- | :--- |
| `:app` | Entry point Android, navigazione adattiva, blocco biometrico, widget, tile, promemoria e DI root (Hilt). |
| `:core:model` | Modelli di dominio puri, `Outcome`, `AppError`, serializzazione e strutture dati NoiPA/Bilancio/Scuola. |
| `:core:domain` | Use case, contratti repository e motori di calcolo puri (bilancio, 730 Pro, debiti, comporto, NASpI, Audit busta paga, FIS, `.ics`, stato rate). |
| `:core:data` | Implementazioni repository, cache cifrata PDF, archivio NoiPA, backup/ripristino `.kdx` v4 e retention. |
| `:core:database` | Database Room + SQLCipher, DAO, entità, migrazioni e schemi esportati. |
| `:core:network` | Client `OkHttpNoipaApi`, certificate pinning MEF con backup, sessione NoiPA/Monitoraggio Contratti e parser `Dettaglio Rata`. |
| `:core:security` | Android Keystore / StrongBox, Tink AEAD / Streaming AEAD, `PassphraseCipher` e cancellazione sicura. |
| `:core:designsystem` | Tema Material 3 (Chiaro, Scuro, Alto contrasto, Dynamic Color), componenti adattivi, grafici e `MoneyFormatter`. |
| `:feature:home` | Dashboard Home (Prossimo pagamento e arretrati), Ricerca Globale, `AutoFill`, `Journey` e hub rapido. |
| `:feature:noipa` | Login SPID/CIE, Cedolini con Audit, CU, Pagamenti e Rate (*Da pagare* vs *Pagate*, Timeline 5 step, Dettaglio Rata), Retribuzione, TFR e Scatto. |
| `:feature:bilancio` | Bilancio familiare completo: Oggi, Movimenti, Conti, Carte, Affitti, Mutui/Prestiti, Analisi, Piano e 730 Pro (export CAF). |
| `:feature:servizi` | Carriera scolastica, servizi, titoli, graduatorie ATA 3ª fascia / 24 mesi e supporto Docenti GPS. |
| `:feature:assenze` | Registro assenze, ferie, permessi, comporto malattia e Assistente NASpI con décalage ed export `.ics`. |
| `:feature:anagrafica` | Profilo personale, Cassaforte documenti cifrata, indirizzi, contatti e coordinate bancarie. |
| `:feature:famiglia` | Conti, obiettivi, previsioni e flussi di cassa familiari. |
| `:feature:privacy` | Impostazioni, consensi GDPR, informativa legale, sicurezza biometrica, backup/ripristino `.kdx` v4 e cancellazione dati. |
| `:module:profile` | Logica e validatori di profilo personale, codice fiscale e IBAN italiano. |
| `:module:family` | Motore statistico e proiezioni finanziarie familiari. |
| `:module:schools` | Catalogo offline compresso delle 62.783 scuole italiane indicizzato per provincia/regione. |
| `:module:scoring` | Motore punteggi ATA (O.M. 21/2009), Docenti GPS Pro (O.M. 88/2024) e Pianificatore 150 Scuole. |
| `build-logic` | Convention plugin Gradle (Java 21, `allWarningsAsErrors`, Lint strict, Compose, Hilt). |

</details>

<details>
<summary><strong>🛠️ Stack tecnologico completo</strong></summary>

<br />

- **Linguaggio & Build**: Kotlin `2.4.21` · Java `21` · Gradle `9.9.2` · AGP `9.5.2` · KSP `2.3.14`
- **UI**: Jetpack Compose (BOM `2026.11.01`) · Material 3 · Adaptive Navigation Suite · Localizzazione **IT / EN**
- **DI & Async**: Dagger Hilt `2.60.1` · Kotlin Coroutines `1.11.0` · `kotlinx.serialization` · `kotlinx.collections.immutable`
- **Sicurezza & Storage**: Room `2.8.5` · SQLCipher `4.20.0` · DataStore `1.3.0` · Google Tink `1.24.0` · AndroidX Biometric `1.1.0`
- **Rete**: OkHttp `5.5.1`
- **Testing**: JUnit 4 · MockK · Turbine · OkHttp MockWebServer · Robolectric (inclusi test WCAG contrasto e screenshot del design system)

</details>

---

## 🧪 Compilazione e Test

<p>
  <img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_thinking.webp" alt="Kora controlla build, test unitari e Lint" width="68" align="right" />
  Tutti i motori di calcolo (730, Fondo Espero, ARAN, NASpI, graduatorie) e i componenti UI sono coperti da test unitari e verifiche automatiche di accessibilità.
</p>

<br clear="right" />

### Prerequisiti
- **JDK 21** (es. Eclipse Temurin 21)
- **Android SDK** con `platforms;android-37.2` e `ANDROID_HOME` configurata

```bash
# Build completa, test unitari e Android Lint (warning trattati come errori)
./gradlew build :app:assembleRelease --no-daemon

# Solo test unitari di debug
./gradlew testDebugUnitTest --no-daemon

# APK di debug
./gradlew :app:assembleDebug --no-daemon
```

> [!NOTE]
> Il progetto imposta `allWarningsAsErrors = true` (Kotlin) e `warningsAsErrors = true` / `abortOnError = true` (Android Lint) su tutti i moduli. La pipeline [`.github/workflows/android.yml`](.github/workflows/android.yml) verifica automaticamente ogni PR e rilascia l'APK firmato su `main`.

---

## 📚 Documentazione & Open Data

- 📄 [`docs/export-format.md`](docs/export-format.md) — Specifica binaria e decifratura del formato `.kdx` v4
- 🔑 [`docs/release-setup.md`](docs/release-setup.md) — Configurazione keystore e secret GitHub Actions per release firmate
- 📋 [`docs/report-finale.md`](docs/report-finale.md) — Riepilogo architetturale e audit tecnico di sicurezza/qualità
- 🤝 [`CONTRIBUTING.md`](CONTRIBUTING.md) · [`SECURITY.md`](SECURITY.md) · [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) · [`LICENSE`](LICENSE)

Il catalogo offline degli istituti scolastici in `:module:schools` è generato tramite [`tools/schools/build_catalog.py`](tools/schools/build_catalog.py) dai dataset open data ufficiali del **Ministero dell'Istruzione e del Merito** (`SCUANAGRAFESTAT`, `SCUANAAUTSTAT`, `SCUANAGRAFEPAR`, `SCUANAAUTPAR`) pubblicati sul [Portale Unico dei Dati della Scuola](https://dati.istruzione.it/opendata/opendata/catalogo/) con licenza **IODL 2.0**.

---

<div align="center">

<img src="core/designsystem/src/main/res/drawable-nodpi/mascot_kora_celebrating.webp" alt="Kora ti ringrazia per il supporto a Koradest" width="92" />

### ⭐ Ti è utile Koradest?

Se Koradest e **Kora** ti aiutano a monitorare rate, cedolini, punteggi, Fondo Espero o 730 in totale privacy, **lascia una stella su GitHub** per aiutare altri colleghi della scuola a scoprirla!

[![Star su GitHub](https://img.shields.io/badge/Lascia%20una%20Stella%20⭐-AprileNunzio%2FKoradestAndroid-F59E0B?style=for-the-badge&logo=github&logoColor=white)](https://github.com/AprileNunzio/KoradestAndroid)

<sub>Sviluppato con cura da <strong>Nunzio Aprile (NunzioTech)</strong> · Rilasciato con licenza <a href="LICENSE">Apache-2.0</a></sub>

</div>
