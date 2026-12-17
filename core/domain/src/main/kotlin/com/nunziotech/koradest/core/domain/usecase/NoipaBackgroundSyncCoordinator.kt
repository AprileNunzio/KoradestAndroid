package com.nunziotech.koradest.core.domain.usecase

import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val FullSyncTimeoutMillis = 150_000L
private const val InitialStageMaxWaitMillis = 3_500L

/**
 * Coordina la sincronizzazione NoiPA in background a livello applicativo, così che continui
 * anche dopo la chiusura della schermata di login e aggiorni in tempo reale tutte le pagine.
 */
@Singleton
class NoipaBackgroundSyncCoordinator private constructor(
    private val syncNoipa: SyncNoipaUseCase,
    private val observeProgress: ObserveNoipaSyncProgressUseCase,
    dispatcher: CoroutineDispatcher,
) {
    @Inject
    constructor(
        syncNoipa: SyncNoipaUseCase,
        observeProgress: ObserveNoipaSyncProgressUseCase,
    ) : this(syncNoipa, observeProgress, Dispatchers.IO)

    internal constructor(
        syncNoipa: SyncNoipaUseCase,
        observeProgress: ObserveNoipaSyncProgressUseCase,
        testDispatcher: CoroutineDispatcher,
        @Suppress("UNUSED_PARAMETER") forTests: Boolean,
    ) : this(syncNoipa, observeProgress, testDispatcher)

    private val scope = CoroutineScope(
        SupervisorJob() + dispatcher + CoroutineExceptionHandler { _, _ -> },
    )
    private val activeJob = AtomicReference<Job?>(null)

    /** Avvia il sync completo in background (idempotente se già in esecuzione). */
    fun start() {
        val existing = activeJob.get()
        if (existing != null && existing.isActive) return
        val job = scope.launch {
            try {
                withTimeoutOrNull(FullSyncTimeoutMillis) { syncNoipa() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep background sync failures from crashing the app process
            } finally {
                activeJob.compareAndSet(coroutineContext[Job], null)
            }
        }
        activeJob.set(job)
    }

    /**
     * Avvia il sync in background e attende solo i primi dati essenziali (profilo + ultimi cedolini,
     * Stage 1) entro [maxWaitMillis], poi lascia proseguire l'app mentre gli altri stadi completano.
     */
    suspend fun startAndAwaitInitialData(maxWaitMillis: Long = InitialStageMaxWaitMillis) {
        start()
        withTimeoutOrNull(maxWaitMillis) {
            observeProgress()
                .filter { it.completedSteps >= 1 || (!it.active && activeJob.get()?.isActive != true) }
                .first()
        }
    }
}
