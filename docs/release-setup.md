# Release automatiche su GitHub

Il workflow `.github/workflows/android.yml` a ogni push su `main` esegue build, test e lint. Se tutto passa, firma l'APK e lo pubblica nelle Releases con versione `2.0.<numero esecuzione>` e `versionCode` uguale al numero di esecuzione, quindi sempre crescente.

## Configurazione una tantum

1. Crea la keystore di firma (conservala fuori dal repository):

```
keytool -genkeypair -v -keystore koradest-release.jks -alias koradest -keyalg EC -groupname secp384r1 -sigalg SHA384withECDSA -validity 10000
```

2. In GitHub apri Settings, Secrets and variables, Actions e crea questi secret:

| Secret | Contenuto |
| :--- | :--- |
| `KORADEST_KEYSTORE_BASE64` | `base64 -w0 koradest-release.jks` |
| `KORADEST_KEYSTORE_PASSWORD` | password della keystore |
| `KORADEST_KEY_ALIAS` | `koradest` |
| `KORADEST_KEY_PASSWORD` | password della chiave |

3. In Settings, Actions, General, Workflow permissions, lascia i permessi di lettura: il job di release richiede da solo `contents: write`.

Senza i secret il job di release fallisce con un messaggio esplicito, mentre il job di verifica funziona comunque.
