# Koradest Android 2.0: report finale

## Architettura
- Gradle multi-modulo con convention plugin in `build-logic`: `app`, `core:{model,domain,data,database,network,security,designsystem}`, `feature:{home,scuola,assenze,bilancio,noipa,privacy}`.
- Clean Architecture: casi d'uso e interfacce dei repository nel dominio, implementazioni in `core:data`, schermate MVI (stato, eventi, StateFlow) nelle feature.
- minSdk 30, targetSdk 37, Kotlin con warning come errori, lint con warning come errori.

## Sicurezza e privacy
- Database Room cifrato con SQLCipher, passphrase protetta da Tink con chiave master nel Keystore (StrongBox se disponibile, dispositivo sbloccato richiesto).
- Preferenze cifrate con AEAD legato al nome della chiave, PDF dei cedolini cifrati con Streaming AEAD, nessuna condivisione esterna.
- Manifest: nessun backup, nessun traffico in chiaro, un solo componente esportato, nessun FileProvider, FLAG_SECURE globale, permessi solo INTERNET e USE_BIOMETRIC.
- Rete: OkHttp con pinning su `noipa.mef.gov.it` e `accessnoipa.mef.gov.it`, solo TLS 1.2 e 1.3, nessun redirect automatico. WebView di accesso con file e contenuti disabilitati, solo https, errori SSL rifiutati.
- Consensi separati per sincronizzazione NoiPA e dati sulla salute (art. 9). La revoca elimina i dati sanitari o chiude la sessione.
- Esportazione JSON o PDF cifrata con frase segreta (PBKDF2-HMAC-SHA512 600000 iterazioni e AES-256-GCM), formato in `docs/export-format.md`.
- Cancellazione irreversibile con sovrascrittura dei file e rimozione delle chiavi, retention configurabile da 1 a 10 anni, registro locale degli accessi.
- Blocco biometrico (classe 3 con credenziali del dispositivo) attivo per impostazione predefinita, con timeout configurabile.

## Audit finale
- Commenti nel codice: nessuno (verificato con ricerca nei sorgenti Kotlin e Gradle).
- File più lungo: 357 righe, nessun file sopra 500.
- Blocchi catch: tutti convertono l'errore in un `AppError` tipizzato, in un conteggio di fallimenti o in un fallback esplicito. Nessuno è vuoto.
- Nessun TODO, log, println o dato finto nel codice di produzione.
- Test unitari eseguiti: 203, tutti verdi. Lint e build release R8 verdi.

## Limiti noti
- Nessun emulatore disponibile: la UI è verificata con test Compose e screenshot Robolectric, non con Accessibility Scanner su dispositivo. Contrasti WCAG, dimensioni minime e semantica sono coperti da test.
- Il wrapper del Keystore non è coperto da test JVM, solo la logica Tink sopra di esso.
- La struttura JSON di NoiPA non è verificabile senza una sessione autenticata: il parsing usa chiavi alternative e fallisce in modo esplicito.
- Il pinning copre solo `noipa.mef.gov.it` e `accessnoipa.mef.gov.it`; gli altri host del flusso di accesso, come `accessdag.mef.gov.it`, usano la validazione di sistema.
- Il simulatore IRPEF è stato eliminato di proposito.
- La Release firmata dipende dai quattro secrets descritti in `docs/release-setup.md`.
- Senza biometria o blocco schermo sul dispositivo il blocco non può attivarsi: l'app lo segnala nel Centro privacy.
