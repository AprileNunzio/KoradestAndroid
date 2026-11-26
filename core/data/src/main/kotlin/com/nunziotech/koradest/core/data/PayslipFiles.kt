package com.nunziotech.koradest.core.data

import java.io.File
import java.security.MessageDigest

internal object PayslipFiles {
    private const val Directory = "payslips"

    fun file(secureDirectory: File, payslipId: String): File = File(secureDirectory, "$Directory/${key(payslipId)}.enc")

    fun key(payslipId: String): String =
        MessageDigest.getInstance("SHA-256").digest(payslipId.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
