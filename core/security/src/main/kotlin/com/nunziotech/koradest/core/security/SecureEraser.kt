package com.nunziotech.koradest.core.security

import java.io.File
import java.io.RandomAccessFile
import java.security.SecureRandom

class SecureEraser(
    private val targets: () -> List<File>,
    private val keyRemovers: List<() -> Unit>,
    private val random: SecureRandom = SecureRandom(),
) {
    fun eraseAll(): ErasureReport {
        var files = 0
        var failures = 0
        targets().forEach { target ->
            target.walkBottomUp().forEach { entry ->
                if (entry.isFile) {
                    if (overwriteAndDelete(entry)) files++ else failures++
                } else if (entry != target && !entry.delete()) {
                    failures++
                }
            }
        }
        keyRemovers.forEach { remover ->
            try {
                remover()
            } catch (_: java.security.GeneralSecurityException) {
                failures++
            } catch (_: java.io.IOException) {
                failures++
            }
        }
        return ErasureReport(filesErased = files, failures = failures)
    }

    private fun overwriteAndDelete(file: File): Boolean {
        val overwritten = try {
            RandomAccessFile(file, "rw").use { handle ->
                val buffer = ByteArray(BufferBytes)
                var remaining = handle.length()
                handle.seek(0)
                while (remaining > 0) {
                    random.nextBytes(buffer)
                    val chunk = minOf(remaining, buffer.size.toLong()).toInt()
                    handle.write(buffer, 0, chunk)
                    remaining -= chunk
                }
                handle.fd.sync()
            }
            true
        } catch (_: java.io.IOException) {
            false
        }
        return file.delete() && overwritten
    }

    data class ErasureReport(val filesErased: Int, val failures: Int) {
        val complete: Boolean get() = failures == 0
    }

    private companion object {
        const val BufferBytes = 8192
    }
}
