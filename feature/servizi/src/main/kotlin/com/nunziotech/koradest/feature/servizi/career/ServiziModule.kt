package com.nunziotech.koradest.feature.servizi.career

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

fun interface PolisPdfSource {
    suspend fun readBytes(uri: String): ByteArray?
}

fun interface CareerPdfSink {
    suspend fun open(uri: String): OutputStream?
}

@Module
@InstallIn(SingletonComponent::class)
internal object ServiziModule {

    private const val MaxPdfBytes = 25 * 1024 * 1024
    private const val BufferSize = 16_384

    @Provides
    fun polisPdfSource(@ApplicationContext context: Context): PolisPdfSource = PolisPdfSource { uri ->
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri.toUri())?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(BufferSize)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    total += read
                    if (total > MaxPdfBytes) return@use null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }
    }

    @SuppressLint("Recycle")
    @Provides
    fun careerPdfSink(@ApplicationContext context: Context): CareerPdfSink = CareerPdfSink { uri ->
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri.toUri(), "wt")
        }
    }
}
