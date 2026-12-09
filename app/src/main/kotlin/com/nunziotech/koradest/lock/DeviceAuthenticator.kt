package com.nunziotech.koradest.lock

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.nunziotech.koradest.R
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

fun interface AuthAvailability {
    fun isAvailable(): Boolean
}

data class AuthFailure(
    val cancelled: Boolean,
    val message: String? = null,
)

@Singleton
class DeviceAuthenticator @Inject constructor(@ApplicationContext private val context: Context) : AuthAvailability {

    override fun isAvailable(): Boolean =
        BiometricManager.from(context).canAuthenticate(Authenticators) == BiometricManager.BIOMETRIC_SUCCESS

    fun authenticate(activity: FragmentActivity, onSuccess: () -> Unit, onFailure: (AuthFailure) -> Unit) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val cancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    onFailure(
                        AuthFailure(
                            cancelled = cancelled,
                            message = errString.toString().takeIf { it.isNotBlank() },
                        ),
                    )
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.lock_prompt_title))
            .setSubtitle(activity.getString(R.string.lock_prompt_subtitle))
            .setAllowedAuthenticators(Authenticators)
            .setConfirmationRequired(false)
            .build()
        runCatching { prompt.authenticate(info) }.onFailure {
            onFailure(AuthFailure(cancelled = false, message = null))
        }
    }

    private companion object {
        const val Authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class LockModule {
    @Binds
    abstract fun availability(impl: DeviceAuthenticator): AuthAvailability
}
