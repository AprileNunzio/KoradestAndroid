# Contribuire a Koradest Android

Grazie per il tuo interesse nel migliorare **Koradest**! Ogni segnalazione, idea, miglioramento documentale o Pull Request è benvenuta.

## Regola d'oro sulla Privacy

> [!CAUTION]
> **Non includere mai dati personali o reali** in commit, test, issue o screenshot (nomi reali, codici fiscali, IBAN, numeri di contratto NoiPA, importi reali di cedolini/rate o cookie di sessione). Usa sempre dati sintetici fittizi.

## Come iniziare

1. Fai il **fork** del repository e crea un branch dedicato (`feat/nome-funzionalita` o `fix/nome-bug`).
2. Assicurati di avere **JDK 21** e **Android SDK** con `platforms;android-37.2`.
3. Esegui la verifica completa prima di aprire la Pull Request:

```bash
./gradlew build :app:assembleRelease --no-daemon
```

## Standard di qualità richiesti

Il progetto applica controlli rigorosi in CI su tutti i moduli:
- **Zero warning Kotlin**: `allWarningsAsErrors = true`
- **Zero warning Android Lint**: `warningsAsErrors = true` e `abortOnError = true`
- **Localizzazione allineata**: ogni stringa aggiunta in `res/values/strings.xml` (Italiano) deve avere la corrispondente traduzione in `res/values-en/strings.xml` (Inglese), usando `<plurals>` per i conteggi.
- **Policy di sicurezza del Manifest**: `ManifestSecurityPolicyTest` verifica `allowBackup="false"`, `usesCleartextTraffic="false"`, zero `<provider>` esposti e pin SHA-256 validi.
- **Test unitari**: ogni bug fix o nuova regola di calcolo (`:core:domain`, `:module:scoring`, ecc.) deve includere test unitari dedicati.

## Convenzioni dei commit

Usa messaggi brevi, chiari e descrittivi (es. `fix(noipa): handle unpaid arrears without payment date` o `feat(bilancio): add CAF summary export`).

## Segnalare bug o proporre funzionalità

- **Bug**: usa il template [Bug Report](https://github.com/AprileNunzio/KoradestAndroid/issues/new?template=bug_report.yml).
- **Nuove idee**: usa il template [Feature Request](https://github.com/AprileNunzio/KoradestAndroid/issues/new?template=feature_request.yml) oppure apri una discussione in [GitHub Discussions](https://github.com/AprileNunzio/KoradestAndroid/discussions).
