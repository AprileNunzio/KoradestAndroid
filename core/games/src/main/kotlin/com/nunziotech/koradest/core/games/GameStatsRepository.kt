package com.nunziotech.koradest.core.games

import android.content.Context
import android.content.SharedPreferences
import com.nunziotech.koradest.core.coins.CoinWallet
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class GameStatsRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val wallet: CoinWallet,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    private val _stats = MutableStateFlow(load())
    val stats: StateFlow<Map<String, GameStats>> = _stats.asStateFlow()

    fun record(gameId: String, score: Int, won: Boolean, playSeconds: Int) {
        if (gameId.isBlank() || gameId.length > MaxIdLength) return
        wallet.reward(playSeconds, won)
        synchronized(lock) {
            val current = _stats.value[gameId] ?: GameStats(gameId)
            val updated = current.withRound(
                score = score,
                won = won,
                playSeconds = playSeconds,
                nowEpochMillis = System.currentTimeMillis(),
            )
            prefs.edit().apply {
                putString(KeyPrefix + gameId, updated.encode())
                apply()
            }
            _stats.update { it + (gameId to updated) }
        }
    }

    fun reset(gameId: String) {
        synchronized(lock) {
            prefs.edit().apply {
                remove(KeyPrefix + gameId)
                apply()
            }
            _stats.update { it - gameId }
        }
    }

    private fun load(): Map<String, GameStats> = prefs.all.mapNotNull { (key, value) ->
        if (!key.startsWith(KeyPrefix) || value !is String) return@mapNotNull null
        val id = key.removePrefix(KeyPrefix)
        id to GameStats.decode(id, value)
    }.toMap()

    private val lock = Any()

    private companion object {
        const val PrefsName = "koradest_games_stats"
        const val KeyPrefix = "stats."
        const val MaxIdLength = 48
    }
}
