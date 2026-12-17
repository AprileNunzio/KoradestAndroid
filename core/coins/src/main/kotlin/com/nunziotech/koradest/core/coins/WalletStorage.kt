package com.nunziotech.koradest.core.coins

interface WalletStorage {
    suspend fun read(): String?
    suspend fun write(value: String)
}

fun interface WalletClock {
    fun epochDay(): Long
}
