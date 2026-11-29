package com.nunziotech.koradest.feature.noipa.pdf

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import java.io.FileNotFoundException
import java.util.UUID

private const val PdfType = "application/pdf"

private class SharedPdf(val token: String, val name: String, val bytes: ByteArray)

class PdfShareProvider : ContentProvider() {

    private val handler by lazy { Handler(HandlerThread("pdf-share").apply { start() }.looper) }

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String = PdfType

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val document = find(uri) ?: return null
        val columns = projection?.toList() ?: listOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return MatrixCursor(columns.toTypedArray()).apply {
            addRow(
                columns.map { column ->
                    when (column) {
                        OpenableColumns.DISPLAY_NAME -> document.name
                        OpenableColumns.SIZE -> document.bytes.size.toLong()
                        else -> null
                    }
                },
            )
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val document = find(uri)
        if (document == null || mode != "r") throw FileNotFoundException()
        val storage = checkNotNull(context).getSystemService(StorageManager::class.java)
        val callback = object : ProxyFileDescriptorCallback() {
            override fun onGetSize(): Long = document.bytes.size.toLong()

            override fun onRead(offset: Long, size: Int, data: ByteArray): Int {
                val start = offset.coerceIn(0L, document.bytes.size.toLong()).toInt()
                val count = minOf(size, document.bytes.size - start)
                document.bytes.copyInto(data, 0, start, start + count)
                return count
            }

            override fun onRelease() = Unit
        }
        return storage.openProxyFileDescriptor(ParcelFileDescriptor.MODE_READ_ONLY, callback, handler)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    private fun find(uri: Uri): SharedPdf? = current?.takeIf { uri.pathSegments.firstOrNull() == it.token }

    companion object {
        @Volatile
        private var current: SharedPdf? = null

        fun publish(context: Context, name: String, bytes: ByteArray): Uri {
            val document = SharedPdf(UUID.randomUUID().toString(), name, bytes.copyOf())
            current = document
            return Uri.Builder()
                .scheme("content")
                .authority("${context.packageName}.noipa.pdf")
                .appendPath(document.token)
                .appendPath(name)
                .build()
        }
    }
}
