package com.nunziotech.koradest.core.coins

import java.security.GeneralSecurityException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class WalletState(val balance: Int = 0, val remainingToday: Int = CoinRules.DailyEarnCap, val loaded: Boolean = false)

@Singleton
class CoinWallet @Inject constructor(
    private val storage: WalletStorage,
    private val clock: WalletClock,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var ledger: CoinLedger? = null
    private val mutableState = MutableStateFlow(WalletState())
    val state: StateFlow<WalletState> = mutableState.asStateFlow()

    init {
        scope.launch { mutex.withLock { current() } }
    }

    fun reward(playSeconds: Int, won: Boolean) {
        val amount = CoinRules.roundReward(playSeconds, won)
        if (amount > 0) scope.launch { earn(amount) }
    }

    suspend fun earn(amount: Int): Int = mutex.withLock {
        val (next, granted) = current().earn(amount, clock.epochDay())
        if (granted > 0) commit(next) else publish(next)
        granted
    }

    suspend fun spend(cost: Int): Boolean = mutex.withLock {
        val next = current().spend(cost, clock.epochDay()) ?: return@withLock false
        commit(next)
        true
    }

    private suspend fun current(): CoinLedger {
        ledger?.let { return it.rolled(clock.epochDay()).also(::publish) }
        val today = clock.epochDay()
        val raw = try {
            storage.read()
        } catch (e: GeneralSecurityException) {
            ""
        } catch (e: IllegalArgumentException) {
            ""
        }
        val loaded = when (raw) {
            null -> CoinLedger.starting(today)
            "" -> CoinLedger.decode("invalid", today)
            else -> CoinLedger.decode(raw, today)
        }.rolled(today)
        if (raw == null) storage.write(loaded.encode())
        publish(loaded)
        return loaded
    }

    private suspend fun commit(next: CoinLedger) {
        storage.write(next.encode())
        publish(next)
    }

    private fun publish(value: CoinLedger) {
        ledger = value
        mutableState.value = WalletState(value.balance, value.remainingToday, loaded = true)
    }
}
