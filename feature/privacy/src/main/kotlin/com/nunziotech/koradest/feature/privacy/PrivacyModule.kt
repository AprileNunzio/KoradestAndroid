package com.nunziotech.koradest.feature.privacy

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.net.toUri
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Module
@InstallIn(SingletonComponent::class)
internal object PrivacyModule {
    @SuppressLint("Recycle")
    @Provides
    fun exportDestination(@ApplicationContext context: Context): ExportDestination =
        ExportDestination { destination ->
            withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(destination.toUri(), "wt") }
        }

    @SuppressLint("Recycle")
    @Provides
    fun restoreSource(@ApplicationContext context: Context): RestoreSource =
        RestoreSource { uri ->
            withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri.toUri()) }
        }
}
