package com.nunziotech.koradest.core.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import dagger.Module
import dagger.multibindings.Multibinds
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SecureFiles

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ErasableTargets

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    private const val MasterKeyAlias = "koradest_master_v1"
    private const val PreferencesKeyset = "preferences"
    private const val FilesKeyset = "files"
    private const val DatabaseKeyset = "database"

    @Provides
    @Singleton
    fun masterAeadProvider(): MasterAeadProvider = KeystoreMasterAeadProvider(MasterKeyAlias)

    @Provides
    @Singleton
    fun keysetVault(@ApplicationContext context: Context, master: MasterAeadProvider): KeysetVault =
        KeysetVault(File(context.noBackupFilesDir, "security/keysets"), master)

    @Provides
    @Singleton
    fun securePreferences(@ApplicationContext context: Context, vault: KeysetVault): SecurePreferences {
        val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.noBackupFilesDir, "security/secure_preferences.preferences_pb") },
        )
        return SecurePreferences(store, AeadCipher { vault.aead(PreferencesKeyset) })
    }

    @Provides
    @Singleton
    fun databasePassphraseProvider(@ApplicationContext context: Context, vault: KeysetVault): DatabasePassphraseProvider =
        DatabasePassphraseProvider(
            file = File(context.noBackupFilesDir, "security/database_passphrase.bin"),
            cipher = AeadCipher { vault.aead(DatabaseKeyset) },
        )

    @Provides
    @Singleton
    fun passphraseCipher(): PassphraseCipher = PassphraseCipher()

    @Provides
    @Singleton
    @SecureFiles
    fun secureFilesDirectory(@ApplicationContext context: Context): File =
        File(context.noBackupFilesDir, "secure_files")

    @Provides
    @Singleton
    fun streamingFileCipher(vault: KeysetVault): StreamingFileCipher =
        StreamingFileCipher { vault.streamingAead(FilesKeyset) }

    @Provides
    @Singleton
    fun secureEraser(
        @ApplicationContext context: Context,
        @ErasableTargets extra: Set<@JvmSuppressWildcards File>,
    ): SecureEraser = SecureEraser(
        targets = {
            listOf(
                File(context.noBackupFilesDir, "security"),
                File(context.noBackupFilesDir, "secure_files"),
                context.cacheDir,
                context.codeCacheDir,
                File(context.filesDir, "datastore"),
            ) + extra
        },
        keyRemovers = listOf({ KeystoreMasterAeadProvider.delete(MasterKeyAlias) }),
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ErasableTargetsModule {
    @Multibinds
    @ErasableTargets
    abstract fun erasableTargets(): Set<File>
}
