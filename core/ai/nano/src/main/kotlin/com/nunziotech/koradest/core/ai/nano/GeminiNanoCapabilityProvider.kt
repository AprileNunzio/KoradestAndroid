package com.nunziotech.koradest.core.ai.nano

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.nunziotech.koradest.core.ai.api.AiCapability
import com.nunziotech.koradest.core.ai.api.AiCapabilityProvider
import com.nunziotech.koradest.core.ai.api.AiSupportStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

/**
 * Real ML Kit GenAI Prompt API / AICore capability detector for Gemini Nano.
 * Safely degrades to [AiSupportStatus.UNAVAILABLE] when AICore is absent or unsupported.
 */
@Singleton
class GeminiNanoCapabilityProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : AiCapabilityProvider {

    private val mutableCapability = MutableStateFlow(initialEstimate())
    override val capability: StateFlow<AiCapability> = mutableCapability.asStateFlow()

    internal val client: GenerativeModel? by lazy {
        runCatching { Generation.getClient() }.getOrNull()
    }

    override suspend fun refresh(): AiCapability {
        val next = probeWithMlKit()
        mutableCapability.value = next
        return next
    }

    override fun requestModelDownload(): Flow<AiCapability> = flow {
        val model = client
        if (model == null) {
            emit(refresh())
            return@flow
        }
        try {
            model.download().collect { status ->
                val cap = when (status) {
                    is DownloadStatus.DownloadStarted -> AiCapability(
                        status = AiSupportStatus.DOWNLOADING,
                        engineName = NANO_ENGINE_NAME,
                        supportsStreaming = true,
                        supportsSummarization = true,
                        supportsStructuredJson = true,
                        downloadProgress = 0f,
                    )
                    is DownloadStatus.DownloadProgress -> AiCapability(
                        status = AiSupportStatus.DOWNLOADING,
                        engineName = NANO_ENGINE_NAME,
                        supportsStreaming = true,
                        supportsSummarization = true,
                        supportsStructuredJson = true,
                        downloadProgress = null,
                    )
                    is DownloadStatus.DownloadCompleted -> AiCapability(
                        status = AiSupportStatus.AVAILABLE,
                        engineName = NANO_ENGINE_NAME,
                        supportsStreaming = true,
                        supportsSummarization = true,
                        supportsStructuredJson = true,
                        downloadProgress = 1f,
                    )
                    is DownloadStatus.DownloadFailed -> unavailableCapability()
                }
                mutableCapability.value = cap
                emit(cap)
            }
        } catch (_: Exception) {
            val fallback = unavailableCapability()
            mutableCapability.value = fallback
            emit(fallback)
        }
    }

    private suspend fun probeWithMlKit(): AiCapability {
        val model = client ?: return unavailableCapability()
        return try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> AiCapability(
                    status = AiSupportStatus.AVAILABLE,
                    engineName = NANO_ENGINE_NAME,
                    supportsStreaming = true,
                    supportsSummarization = true,
                    supportsStructuredJson = true,
                )
                FeatureStatus.DOWNLOADABLE -> AiCapability(
                    status = AiSupportStatus.DOWNLOADABLE,
                    engineName = NANO_ENGINE_NAME,
                    supportsStreaming = true,
                    supportsSummarization = true,
                    supportsStructuredJson = true,
                )
                FeatureStatus.DOWNLOADING -> AiCapability(
                    status = AiSupportStatus.DOWNLOADING,
                    engineName = NANO_ENGINE_NAME,
                    supportsStreaming = true,
                    supportsSummarization = true,
                    supportsStructuredJson = true,
                )
                else -> unavailableCapability()
            }
        } catch (_: Exception) {
            unavailableCapability()
        }
    }

    private fun initialEstimate(): AiCapability {
        val hasAiCore = isPackageInstalled(AICORE_PACKAGE)
        val sdkSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        return if (hasAiCore && sdkSupported) {
            AiCapability(
                status = AiSupportStatus.DOWNLOADABLE,
                engineName = NANO_ENGINE_NAME,
                supportsStreaming = true,
                supportsSummarization = true,
                supportsStructuredJson = true,
            )
        } else {
            unavailableCapability()
        }
    }

    private fun unavailableCapability(): AiCapability = AiCapability(
        status = AiSupportStatus.UNAVAILABLE,
        engineName = FALLBACK_ENGINE_NAME,
        supportsStreaming = true,
        supportsSummarization = true,
        supportsStructuredJson = false,
    )

    private fun isPackageInstalled(packageName: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
        }
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    companion object {
        const val AICORE_PACKAGE = "com.google.android.aicore"
        const val NANO_ENGINE_NAME = "Gemini Nano (AICore)"
        const val FALLBACK_ENGINE_NAME = "Kora Rules (Locale)"
    }
}
