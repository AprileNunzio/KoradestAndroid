package com.nunziotech.koradest.feature.anagrafica

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.net.toUri
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PickedVaultFile(
    val bytes: ByteArray,
    val mimeType: String,
) {
    override fun equals(other: Any?): Boolean = other is PickedVaultFile && mimeType == other.mimeType && bytes.contentEquals(other.bytes)
    override fun hashCode(): Int = 31 * mimeType.hashCode() + bytes.contentHashCode()
}

interface VaultFileIo {
    suspend fun read(uri: String): PickedVaultFile?
    suspend fun openExport(uri: String): OutputStream?
}

@Module
@InstallIn(SingletonComponent::class)
internal object AnagraficaModule {

    private const val MaxBytes = 20 * 1024 * 1024
    private const val BufferSize = 16_384

    @Provides
    fun vaultFileIo(@ApplicationContext context: Context): VaultFileIo = object : VaultFileIo {
        override suspend fun read(uri: String): PickedVaultFile? = withContext(Dispatchers.IO) {
            val parsed = uri.toUri()
            val mime = context.contentResolver.getType(parsed).orEmpty().ifBlank { "application/pdf" }
            val bytes = context.contentResolver.openInputStream(parsed)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(BufferSize)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    total += read
                    if (total > MaxBytes) return@use null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext null
            PickedVaultFile(bytes, mime)
        }

        @SuppressLint("Recycle")
        override suspend fun openExport(uri: String): OutputStream? = withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri.toUri(), "wt")
        }
    }
}
