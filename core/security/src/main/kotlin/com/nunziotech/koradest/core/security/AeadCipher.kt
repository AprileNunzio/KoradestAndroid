package com.nunziotech.koradest.core.security

import com.google.crypto.tink.Aead
import java.util.Base64

class AeadCipher(source: () -> Aead) {

    constructor(aead: Aead) : this({ aead })

    private val aead: Aead by lazy(source)

    fun encrypt(plain: ByteArray, associatedData: String): ByteArray =
        aead.encrypt(plain, associatedData.toByteArray(Charsets.UTF_8))

    fun decrypt(cipher: ByteArray, associatedData: String): ByteArray =
        aead.decrypt(cipher, associatedData.toByteArray(Charsets.UTF_8))

    fun encryptString(plain: String, associatedData: String): String =
        Base64.getEncoder().encodeToString(encrypt(plain.toByteArray(Charsets.UTF_8), associatedData))

    fun decryptString(cipher: String, associatedData: String): String =
        String(decrypt(Base64.getDecoder().decode(cipher), associatedData), Charsets.UTF_8)
}
