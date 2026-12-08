# Formato dell'esportazione cifrata

Il file `.kdx` contiene un JSON o un PDF cifrato con una frase segreta scelta dall'utente.

Layout binario:

| Byte | Contenuto |
| --- | --- |
| 0-3 | Magic `KDX1` |
| 4-7 | Iterazioni PBKDF2 (big endian) |
| 8-23 | Salt (16 byte) |
| 24-35 | Nonce AES-GCM (12 byte) |
| 36-fine | Testo cifrato più tag di autenticazione (16 byte) |

Chiave: PBKDF2WithHmacSHA512, 600000 iterazioni, 256 bit. Cifratura: AES-256-GCM, dati autenticati aggiuntivi uguali ai primi 36 byte.

Decifratura di esempio:

```python
import sys, getpass
from hashlib import pbkdf2_hmac
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

data = open(sys.argv[1], "rb").read()
assert data[:4] == b"KDX1"
iterations = int.from_bytes(data[4:8], "big")
salt, nonce = data[8:24], data[24:36]
key = pbkdf2_hmac("sha512", getpass.getpass().encode(), salt, iterations, 32)
sys.stdout.buffer.write(AESGCM(key).decrypt(nonce, data[36:], data[:36]))
```

## Versione del documento JSON

La versione 2 aggiunge i campi opzionali `personalProfile` (dati personali) e `familyLedger` (bilancio familiare). La versione 3 aggiunge il campo opzionale `scoringProfile` (titoli e servizi per il calcolo dei punteggi). La versione 4 aggiunge i campi opzionali `vaultDocuments`, `vaultFilesBase64`, `payslipPdfsBase64` e `certificatePdfsBase64` per includere nel backup cifrato anche i documenti della Cassaforte e i PDF NoiPA salvati localmente (fino a 32 MB di allegati binari). Le versioni precedenti restano pienamente compatibili in ripristino.
