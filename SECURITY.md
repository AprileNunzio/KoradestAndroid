# Security Policy

## Versioni supportate

Koradest segue un modello di rilascio continuo sul branch `main`. Solo l'ultima release firmata `2.0.x` riceve aggiornamenti di sicurezza.

| Versione | Supportata |
| :--- | :---: |
| `2.0.x` (ultima release) | ✅ |
| `< 2.0` | ❌ |

## Architettura di sicurezza

Koradest è progettata secondo il principio **offline-first / zero-server**:
- Nessun server intermedio, nessuna telemetria, nessun tracciamento.
- Database locale cifrato con **SQLCipher (AES-256)** e chiavi protette da **Google Tink** + **Android Keystore / StrongBox**.
- Documenti della Cassaforte e PDF NoiPA salvati con **Streaming AEAD**.
- Stato del Widget cifrato con **Tink AEAD**; `allowBackup="false"`, `FLAG_SECURE` globale e blocco biometrico di Classe 3.
- **Certificate Pinning** TLS su `noipa.mef.gov.it` e `accessnoipa.mef.gov.it` con pin di backup.
- Backup `.kdx` v4 protetto con **PBKDF2-HMAC-SHA512** (600.000 iterazioni) + **AES-256-GCM**.

## Segnalazione di una vulnerabilità

Se scopri una vulnerabilità di sicurezza, **non aprire una Issue pubblica**.

1. Usa la scheda **[Security Advisories](https://github.com/AprileNunzio/KoradestAndroid/security/advisories/new)** di GitHub per inviare una segnalazione privata e cifrata.
2. Includi una descrizione chiara del problema, i passaggi per riprodurlo e la versione dell'app interessata.
3. **Non allegare mai dati reali** (cedolini, codici fiscali, IBAN, cookie di sessione SPID/CIE o screenshot con importi reali).

Ci impegniamo a rispondere entro **72 ore** e a coordinare la pubblicazione di una patch prima di qualsiasi divulgazione pubblica.
