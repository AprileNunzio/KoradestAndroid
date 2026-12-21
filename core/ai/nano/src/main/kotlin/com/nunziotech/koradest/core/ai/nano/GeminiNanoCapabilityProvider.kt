package com.nunziotech.koradest.core.ai.nano

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
 * Runtime capability detector for Android AICore / Gemini Nano.
 * Reports exact status without bundling any heavy model or adding cloud dependencies.
 */
@Singleton
class GeminiNanoCapabilityProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : AiCapabilityProvider {

    private val mutableCapability = MutableStateFlow(probe())
    override val capability: StateFlow<AiCapability> = mutableCapability.asStateFlow()

    override suspend fun refresh(): AiCapability {
        val next = probe()
        mutableCapability.value = next
        return next
    }

    override fun requestModelDownload(): Flow<AiCapability> = flow {
        val current = refresh()
        emit(current)
    }

    private fun probe(): AiCapability {
        val hasAiCore = isPackageInstalled(AICORE_PACKAGE)
        val sdkSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        return if (hasAiCore && sdkSupported) {
            AiCapability(
                status = AiSupportStatus.DOWNLOADABLE,
                engineName = "Gemini Nano (AICore)",
                supportsStreaming = true,
                supportsSummarization = true,
                supportsStructuredJson = true,
                estimatedDownloadMb = 0L,
            )
        } else {
            AiCapability(
                status = AiSupportStatus.UNAVAILABLE,
                engineName = "Kora Rules (Locale)",
                supportsStreaming = true,
                supportsSummarization = true,
                supportsStructuredJson = false,
            )
        }
    }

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
    }
}
