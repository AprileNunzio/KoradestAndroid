# Informativa Privacy & Privacy Policy — Koradest Android

**Versione 3 — 9 dicembre 2026**  
**App:** Koradest (`com.nunziotech.koradest`)  
**Sviluppatore / Titolare:** Nunzio Aprile (NunzioTech)  
**Repository & Contatti:** https://github.com/AprileNunzio/KoradestAndroid (e contatti sviluppatore nella scheda Google Play)

> **Avviso di indipendenza (Google Play Government Apps Policy):**  
> **Koradest NON è un'applicazione ufficiale** e non rappresenta, non è affiliata, approvata o collegata al Ministero dell'Economia e delle Finanze (MEF), a NoiPA, al Ministero dell'Istruzione e del Merito (MIM), ad AgID o ai gestori SPID/CIE.  
> La fonte ufficiale dei dati NoiPA consultati dall'utente è il portale pubblico [https://noipa.mef.gov.it](https://noipa.mef.gov.it).

---

## 🇮🇹 Versione Italiana (Artt. 13 e 14 Regolamento UE 2016/679 — GDPR)

### 1. Titolare del trattamento e architettura zero-server
Koradest è sviluppata da **Nunzio Aprile (NunzioTech)**.  
L'applicazione funziona secondo un'architettura **100% locale / zero-server**: lo sviluppatore non gestisce alcun server backend, non riceve, non raccoglie, non visualizza e non può recuperare i dati personali inseriti o scaricati dall'utente. Tutti i dati restano esclusivamente cifrati sul dispositivo dell'utente.

Per l'uso strettamente personale e familiare da parte dell'utente opera altresì l'esenzione di cui all'art. 2, paragrafo 2, lettera c) del GDPR. La presente informativa viene comunque resa disponibile per massima trasparenza e conformità alle norme Google Play.

### 2. Responsabile della protezione dei dati (DPO)
Non è stato nominato un DPO ai sensi dell'art. 37 GDPR in quanto lo sviluppatore non effettua alcun trattamento su larga scala di dati personali degli utenti.

### 3. Categorie di dati trattati sul dispositivo
Ogni inserimento di dati è **facoltativo**; senza un determinato dato o consenso non funziona esclusivamente la sezione che lo richiede:
- **Profilo e famiglia:** dati anagrafici, codice fiscale, indirizzi, contatti, documenti di identità, titoli di studio, coordinate bancarie parziali, composizione del nucleo familiare.
- **Carriera scolastica:** istituti, contratti, periodi di servizio, titoli valutabili e simulazioni punteggi.
- **Assenze e dati sulla salute (art. 9 GDPR):** ferie, permessi, malattia, visite mediche, permessi Legge 104/1992 (trattati solo previa attivazione del consenso esplicito separato).
- **Dati NoiPA:** cedolini, Certificazioni Uniche (CU), pagamenti, rate, contratti scuola, TFR, deleghe/trattenute, sessione tecnica cifrata (trattati solo previo consenso separato).
- **Bilancio familiare:** entrate, uscite, conti, ultime cifre carte, mutui/prestiti, affitto, salvadanai e dispositivi familiari associati via QR.
- **Impostazioni e registro locale (audit log):** preferenze, storico dei consensi con data/versione, registro locale delle operazioni e stato sintetico delle rate per inviare promemoria senza importi in schermata di blocco.

### 4. Finalità e basi giuridiche
- **Esecuzione del servizio richiesto dall'utente** (art. 6.1.b GDPR): gestione locale di profilo, carriera, bilancio, documenti e calcoli.
- **Consenso facoltativo e revocabile** (art. 6.1.a GDPR): connessione e sincronizzazione locale con il proprio account NoiPA.
- **Consenso esplicito, separato e revocabile** (art. 9.2.a GDPR): registrazione locale di assenze legate alla salute (malattia, visite, Legge 104).
- **Nessuna pubblicità, profilazione o analisi:** l'app non integra SDK di analytics, tracciamento pubblicitario, crash reporter esterni o telemetria. Non esistono decisioni automatizzate ai sensi dell'art. 22 GDPR.

### 5. Destinatari, connessioni di rete e trasferimenti extra-UE
- Lo sviluppatore **non comunica né vende dati a terzi**.
- Quando l'utente avvia l'accesso o la sincronizzazione NoiPA, l'app si collega direttamente via HTTPS (con verifica e pinning dei certificati) ai portali ufficiali NoiPA (`noipa.mef.gov.it`, `accessnoipa.mef.gov.it`) e, in fase di autenticazione, al gestore SPID o al servizio CIE (`CieID`) scelto dall'utente. Tali soggetti operano quali titolari autonomi del trattamento. Le credenziali SPID/CIE sono inserite esclusivamente nelle pagine ufficiali e **non sono mai lette né salvate da Koradest**.
- Solo se l'utente attiva volontariamente la **sincronizzazione P2P del bilancio familiare**, i dati del bilancio condiviso vengono scambiati cifrati (**AES-256-GCM**) esclusivamente sulla rete Wi-Fi domestica locale con i dispositivi associati via codice QR (discovery mDNS locale `_koradest._tcp.`), senza transitare su alcun server esterno.
- **Avvisi urgenti (Firebase Cloud Messaging):** per ricevere notifiche immediate l'app si iscrive in forma anonima all'argomento "avvisi" tramite Firebase Cloud Messaging di Google, che tratta un identificativo tecnico di installazione per consegnare i messaggi. Nessun dato personale dell'utente viene inviato e lo sviluppatore non riceve né memorizza token o identificativi. Puoi disattivare le notifiche dalle impostazioni di sistema.
- L'app **non trasferisce dati fuori dallo Spazio Economico Europeo (SEE)**.

### 6. Sicurezza e conservazione dei dati
- Database locale cifrato con **SQLCipher (AES-256)**; file, PDF e Cassaforte cifrati con **Google Tink Streaming AEAD**; chiavi protette da **Android Keystore / StrongBox**.
- Backup cloud Android e trasferimento automatico disabilitati (`allowBackup="false"`).
- Blocco biometrico / credenziali dispositivo attivo di default e protezione schermate (`FLAG_SECURE`).
- **Conservazione:** i dati restano sul dispositivo fino a eliminazione manuale, disinstallazione o scadenza automatica configurabile dall'utente (1, 2, 3, 5 o 10 anni).

### 7. Diritti dell'interessato e cancellazione completa (Artt. 15–22 GDPR)
Direttamente dall'app (*Impostazioni → Privacy e dati*) puoi in ogni momento:
- **Accesso e portabilità (artt. 15, 20):** esportare tutti i tuoi dati in formato **JSON cifrato** o **PDF cifrato** (`.kdx`).
- **Rettifica (art. 16):** modificare qualsiasi dato locale o aggiornare i dati da NoiPA.
- **Revoca dei consensi (art. 7):** revocare il consenso NoiPA (chiude la sessione) o il consenso dati sanitari (elimina definitivamente le assenze sanitarie).
- **Cancellazione totale (art. 17):** usare **Impostazioni → Elimina tutti i dati** per sovrascrivere e cancellare irreversibilmente database, documenti, preferenze, widget, promemoria e chiavi crittografiche del Keystore (oppure disinstallare l'app). Non esistendo account sui server dello sviluppatore, non restano copie esterne.
- **Reclamo (art. 77):** puoi proporre reclamo al Garante per la protezione dei dati personali (Piazza Venezia 11, 00187 Roma — [www.garanteprivacy.it](https://www.garanteprivacy.it)).

---

## 🇬🇧 English Version (Articles 13 & 14 EU GDPR)

### 1. Data Controller & Zero-Server Architecture
Koradest is developed by **Nunzio Aprile (NunzioTech)**.  
Koradest operates on a **100% local, zero-server architecture**: the developer operates no backend servers, does not collect, receive, view, or store any user data, and cannot recover your data. All data remains encrypted solely on your device.

### 2. Data Stored Locally on Your Device
All data entry is **optional**:
- Profile, family details, school career services & qualifications, absences and health leave (explicit consent under Art. 9.2.a GDPR), NoiPA payslips/certificates/payments (separate consent under Art. 6.1.a GDPR), family budget entries/accounts, local settings, consent history, and audit log.
- **No ads, no analytics, no telemetry, no third-party tracking SDKs, no automated decision-making (Art. 22 GDPR).**

### 3. Network Connections & Recipients
- The developer shares no data with any third party.
- When you choose to connect NoiPA, the app communicates directly over TLS (with certificate pinning) with official NoiPA endpoints (`noipa.mef.gov.it`, `accessnoipa.mef.gov.it`) and, during authentication, with your chosen SPID or CIE identity provider. SPID/CIE credentials are entered only on official provider pages and are never read or stored by Koradest.
- **Urgent alerts (Firebase Cloud Messaging):** to deliver immediate notifications the app anonymously subscribes to the "avvisi" topic through Google's Firebase Cloud Messaging, which processes a technical installation identifier to deliver messages. No personal data is sent and the developer neither receives nor stores tokens or identifiers. You can turn notifications off in system settings.
- Only if you explicitly enable **P2P Family Budget Sync**, shared budget data is exchanged end-to-end encrypted (**AES-256-GCM**) strictly over your local Wi-Fi network with QR-paired household devices (via local mDNS discovery), with zero cloud servers involved.
- No personal data is transferred outside the European Economic Area (EEA).

### 4. Security, Retention & Data Deletion
- Local database encrypted with **SQLCipher (AES-256)**; documents encrypted with **Google Tink Streaming AEAD**; keys stored in **Android Keystore / StrongBox**; cloud backup disabled (`allowBackup="false"`); biometric lock enabled by default; `FLAG_SECURE` enabled.
- **Data Deletion:** You can delete individual items, configure automatic retention purge (1–10 years), revoke consents, or permanently erase all local data and cryptographic keys anytime via **Settings → Delete all data** (or by uninstalling the app). Because no developer servers exist, no server-side copy exists.

### 5. Contact & Supervisory Authority
- Developer contact: via the Google Play Store listing or [https://github.com/AprileNunzio/KoradestAndroid](https://github.com/AprileNunzio/KoradestAndroid).
- Security reports: via [GitHub Security Advisories](https://github.com/AprileNunzio/KoradestAndroid/security/advisories/new).
- Supervisory authority: Italian Garante per la protezione dei dati personali ([www.garanteprivacy.it](https://www.garanteprivacy.it)) or your local EU supervisory authority.
