package com.nunziotech.koradest.core.coins

import com.nunziotech.koradest.core.security.SecurePreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoinsModule {

    private const val WalletKey = "coins.wallet"

    @Provides
    @Singleton
    fun walletStorage(preferences: SecurePreferences): WalletStorage = object : WalletStorage {
        override suspend fun read(): String? = preferences.getString(WalletKey)
        override suspend fun write(value: String) = preferences.putString(WalletKey, value)
    }

    @Provides
    @Singleton
    fun walletClock(): WalletClock = WalletClock { LocalDate.now().toEpochDay() }
}
