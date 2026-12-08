package com.nunziotech.koradest.feature.noipa

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class PdfPages private constructor(
    private val renderer: PdfRenderer,
    private val descriptor: ParcelFileDescriptor,
) : AutoCloseable {

    private val lock = Mutex()
    private var closed = false

    val pageCount: Int = renderer.pageCount

    suspend fun render(index: Int, widthPx: Int): Bitmap = lock.withLock {
        if (closed) return@withLock createBitmap(1, 1)
        withContext(Dispatchers.Default) {
            renderer.openPage(index).use { page ->
                val scale = widthPx.toFloat() / page.width
                val bitmap = createBitmap(widthPx, (page.height * scale).toInt().coerceAtLeast(1))
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
    }

    suspend fun dispose() = lock.withLock { close() }

    override fun close() {
        if (closed) return
        closed = true
        renderer.close()
        descriptor.close()
    }

    companion object {
        suspend fun open(context: Context, bytes: ByteArray): PdfPages? = withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "pdf-" + UUID.randomUUID() + ".tmp")
            try {
                file.writeBytes(bytes)
                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                file.delete()
                try {
                    PdfPages(PdfRenderer(descriptor), descriptor)
                } catch (error: IOException) {
                    descriptor.close()
                    null
                } catch (error: SecurityException) {
                    descriptor.close()
                    null
                }
            } finally {
                file.delete()
            }
        }
    }
}
