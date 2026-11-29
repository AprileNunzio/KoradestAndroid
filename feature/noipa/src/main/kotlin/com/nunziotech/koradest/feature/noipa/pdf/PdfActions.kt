package com.nunziotech.koradest.feature.noipa.pdf

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object PdfActions {

    fun print(context: Context, name: String, bytes: ByteArray, pageCount: Int): Boolean {
        val manager = context.getSystemService(PrintManager::class.java) ?: return false
        manager.print(name, Adapter(name, bytes, pageCount), null)
        return true
    }

    fun share(context: Context, name: String, bytes: ByteArray, chooserTitle: String): Boolean {
        val uri = PdfShareProvider.publish(context, name, bytes)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(name, uri)
        return try {
            context.startActivity(Intent.createChooser(send, chooserTitle))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    suspend fun save(context: Context, target: Uri, bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openOutputStream(target, "wt")
            stream?.use { it.write(bytes) }
            stream != null
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private class Adapter(
        private val name: String,
        private val bytes: ByteArray,
        private val pageCount: Int,
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal,
            callback: LayoutResultCallback,
            extras: Bundle?,
        ) {
            if (cancellationSignal.isCanceled) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()
            callback.onLayoutFinished(info, oldAttributes != newAttributes)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal,
            callback: WriteResultCallback,
        ) {
            if (cancellationSignal.isCanceled) {
                callback.onWriteCancelled()
                return
            }
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(destination.dup()).use { it.write(bytes) }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (error: IOException) {
                callback.onWriteFailed(error.message)
            }
        }
    }
}
