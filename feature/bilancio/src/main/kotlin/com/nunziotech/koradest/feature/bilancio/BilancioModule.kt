package com.nunziotech.koradest.feature.bilancio

import android.content.Context
import androidx.core.net.toUri
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun interface BudgetCsvSource {
    suspend fun readText(uri: String): String?
}

@Module
@InstallIn(SingletonComponent::class)
internal object BilancioModule {

    private const val MaxCsvBytes = 10 * 1024 * 1024
    private const val BufferSize = 16_384

    @Provides
    fun budgetCsvSource(@ApplicationContext context: Context): BudgetCsvSource = BudgetCsvSource { uri ->
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri.toUri())?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(BufferSize)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    total += read
                    if (total > MaxCsvBytes) return@use null
                    out.write(buf, 0, read)
                }
                out.toByteArray().toString(Charsets.UTF_8)
            }
        }
    }
}
