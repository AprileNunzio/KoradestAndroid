package com.nunziotech.koradest.feature.noipa

import android.content.Intent
import androidx.core.net.toUri
import java.net.URI

internal object CieSignIn {

    const val Package = "it.ipzs.cieid"
    const val StoreUrl = "https://play.google.com/store/apps/details?id=$Package"
    const val ResultUrl = "URL"
    const val ResultError = "ERROR"
    const val NotRegistered = 1
    const val InsecureDevice = 3

    private const val Activity = "it.ipzs.cieid.BaseActivity"
    private const val Provider = "idserver.servizicie.interno.gov.it"
    private const val Domain = ".interno.gov.it"
    private val Steps = listOf("OpenApp", "login/livello1", "login/livello2")

    fun isRequest(url: String): Boolean {
        val target = parse(url) ?: return false
        return target.scheme == "https" && target.host == Provider && Steps.any { it in url }
    }

    fun isReturn(url: String): Boolean {
        val target = parse(url) ?: return false
        return target.scheme == "https" && target.host.orEmpty().endsWith(Domain)
    }

    fun intent(url: String): Intent = Intent(Intent.ACTION_VIEW, url.toUri()).setClassName(Package, Activity)

    private fun parse(url: String): URI? = runCatching { URI(url) }.getOrNull()
}
