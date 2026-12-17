package com.nunziotech.koradest.games

import com.nunziotech.koradest.core.domain.ApplicationScope
import com.nunziotech.koradest.core.games.GameSettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@Singleton
class GameReminderCoordinator @Inject constructor(
    private val settingsRepository: GameSettingsRepository,
    private val scheduler: GameReminderScheduler,
    @ApplicationScope private val applicationScope: CoroutineScope,
) {
    private var started = false

    @Synchronized
    fun start() {
        if (started) return
        started = true
        settingsRepository.settings
            .distinctUntilChanged()
            .onEach(scheduler::apply)
            .launchIn(applicationScope)
    }
}
