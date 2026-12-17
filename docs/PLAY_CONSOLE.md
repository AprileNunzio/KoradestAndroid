# Google Play Console — testi pronti da incollare

## 1. File da caricare
- **App bundle firmato (.aab)**: la CI (`Signed APK release`) allega `Koradest-<versione>.aab` alla GitHub Release a ogni push su `main`.
  Scaricalo da https://github.com/AprileNunzio/KoradestAndroid/releases e caricalo in *Produzione → Crea release*.
- Abilita **Play App Signing** al primo caricamento (la chiave del workflow diventa la chiave di upload).
- Secret GitHub: `KORADEST_KEYSTORE_*` (APK) e `KORADEST_PLAY_KEYSTORE_BASE64`, `KORADEST_PLAY_KEYSTORE_PASSWORD`, `KORADEST_PLAY_KEY_ALIAS` (chiave di upload RSA 4096 per l AAB; Play rifiuta chiavi EC).

## 2. URL Privacy Policy
https://github.com/AprileNunzio/KoradestAndroid/blob/main/PRIVACY_POLICY.md
(il repository deve essere **pubblico**; in alternativa abilita GitHub Pages).

## 3. Sicurezza dei dati (Data Safety)
- Raccolta dati: **No, lo sviluppatore non raccoglie dati**.
- Condivisione dati con terze parti: **No**.
- Dati trattati solo sul dispositivo, cifrati (SQLCipher / Android Keystore).
- La sincronizzazione P2P avviene solo in rete locale, direttamente tra dispositivi dell'utente, senza server dello sviluppatore.
- Crittografia in transito: Sì. Richiesta di eliminazione dati: l'utente cancella i dati dalle impostazioni o disinstallando l'app.
- Il login NoiPA invia le credenziali direttamente al portale ufficiale scelto dall'utente; non transitano da server dello sviluppatore.

## 4. Dichiarazione app governativa / indipendenza
> Koradest è un'app indipendente e **non è un'applicazione governativa né ufficiale**. Non è affiliata, approvata o collegata a MEF, NoiPA, MIM, AgID o gestori SPID/CIE. La fonte ufficiale dei dati NoiPA è https://noipa.mef.gov.it.

Inserisci questa frase anche all'inizio della descrizione estesa dello store.
Nella sezione *Contenuti dell'app → App governative* seleziona **"Non è un'app governativa"**.

## 5. Accesso all'app (App access / note per il revisore)
> L'app funziona senza account. L'accesso a NoiPA è **facoltativo**: nella schermata di login premere **"Continua senza accedere"** per usare tutte le funzioni (Bilancio, scadenze, promemoria) senza credenziali. Non sono necessarie credenziali di test.

## 6. Email di contatto
La privacy policy attuale indica come contatto il repository GitHub e la scheda Play. Inserisci in Play Console
*lo stesso indirizzo email pubblico* che vuoi mostrare e aggiungilo a `PRIVACY_POLICY.md` (sezione Contatti) prima della pubblicazione,
così i due coincidono. Non è stata inventata nessuna email nel repository.

## 7. Altre dichiarazioni
- Classificazione contenuti: nessun contenuto sensibile; app finanziaria/utility. Pubblico: adulti (18+), non per bambini.
- Categoria: Finanza / Produttività. Nessuna pubblicità. Nessun acquisto in-app.
- App finanziaria: dichiarare che non offre prestiti né consulenza finanziaria (solo gestione personale del bilancio).
