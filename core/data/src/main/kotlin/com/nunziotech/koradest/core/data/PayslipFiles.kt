package com.nunziotech.koradest.core.data

import java.io.File
import java.security.MessageDigest

internal object PayslipFiles {
    private const val Directory = "payslips"
    private const val MessagesDirectory = "payslip_messages"
    private const val SelfDeclarationDirectory = "self_declarations"
    private const val CertificateDirectory = "certificates"

    fun file(secureDirectory: File, payslipId: String): File = File(secureDirectory, "$Directory/${key(payslipId)}.enc")

    fun message(secureDirectory: File, payslipId: String, messageId: String): File =
        File(secureDirectory, "$MessagesDirectory/${key("$payslipId:$messageId")}.enc")

    fun selfDeclaration(secureDirectory: File, declarationId: String): File =
        File(secureDirectory, "$SelfDeclarationDirectory/${key(declarationId)}.enc")

    fun certificate(secureDirectory: File, certificateId: String): File =
        File(secureDirectory, "$CertificateDirectory/${key(certificateId)}.enc")

    fun certificates(secureDirectory: File): File = File(secureDirectory, CertificateDirectory)

    fun key(payslipId: String): String =
        MessageDigest.getInstance("SHA-256").digest(payslipId.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
