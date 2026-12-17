package com.nunziotech.koradest.core.coins

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoinWalletTest {

    private class MemoryStorage(var value: String?) : WalletStorage {
        override suspend fun read(): String? = value
        override suspend fun write(value: String) {
            this.value = value
        }
    }

    @Test
    fun rewardGrowsWithPlayTime() {
        assertEquals(0, CoinRules.roundReward(5, true))
        assertEquals(1, CoinRules.roundReward(30, false))
        assertEquals(3, CoinRules.roundReward(30, true))
        assertEquals(CoinRules.MaxRoundSeconds / CoinRules.SecondsPerCoin, CoinRules.roundReward(100_000, false))
    }

    @Test
    fun dailyCapLimitsEarnings() {
        val ledger = CoinLedger(0, 10, 0)
        val (afterFirst, first) = ledger.earn(1_000, 10)
        assertEquals(CoinRules.DailyEarnCap, first)
        val (_, second) = afterFirst.earn(50, 10)
        assertEquals(0, second)
        val (nextDay, third) = afterFirst.earn(50, 11)
        assertEquals(50, third)
        assertEquals(50, nextDay.earnedToday)
    }

    @Test
    fun rolledBackClockDoesNotResetTheCap() {
        val ledger = CoinLedger(0, 10, CoinRules.DailyEarnCap)
        val (_, granted) = ledger.earn(10, 3)
        assertEquals(0, granted)
    }

    @Test
    fun spendRequiresFunds() {
        val ledger = CoinLedger(20, 1, 0)
        assertNull(ledger.spend(21, 1))
        assertNull(ledger.spend(0, 1))
        assertEquals(5, ledger.spend(15, 1)?.balance)
    }

    @Test
    fun corruptedDataIsRejected() {
        assertEquals(0, CoinLedger.decode("v1|99999|1|0", 5).balance)
        assertEquals(0, CoinLedger.decode("garbage", 5).balance)
        assertEquals(CoinRules.StartingBalance, CoinLedger.decode(null, 5).balance)
        val ledger = CoinLedger(77, 4, 12)
        assertEquals(ledger, CoinLedger.decode(ledger.encode(), 4))
    }

    @Test
    fun walletPersistsAndSpends() = runTest {
        val storage = MemoryStorage(null)
        val wallet = CoinWallet(storage) { 100L }
        assertEquals(10, wallet.earn(10))
        assertTrue(wallet.spend(30))
        assertFalse(wallet.spend(1_000))
        assertEquals(20, CoinLedger.decode(storage.value, 100).balance)
        assertEquals(20, wallet.state.value.balance)
    }
}
