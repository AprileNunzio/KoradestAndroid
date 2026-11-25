package com.nunziotech.koradest.core.security

import com.google.crypto.tink.Aead

fun interface MasterAeadProvider {
    fun aead(): Aead
}
