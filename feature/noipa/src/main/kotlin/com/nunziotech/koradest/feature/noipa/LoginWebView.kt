package com.nunziotech.koradest.feature.noipa

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.net.http.SslError
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AppError
import java.net.URI
import java.net.URISyntaxException

private const val NoipaHost = "noipa.mef.gov.it"
private const val FallbackExtra = "browser_fallback_url"
private val SignedInPaths = listOf("/mobile", "/spa", "/profilo", "/group")
private val BlockedSchemes = setOf("file", "content", "javascript", "data")

internal fun isSignedInPage(url: String?): Boolean {
    val target = url?.let { runCatching { URI(it) }.getOrNull() } ?: return false
    return target.scheme == "https" && target.host == NoipaHost &&
        SignedInPaths.any { target.path.orEmpty().startsWith(it) }
}

@Composable
internal fun LoginScreen(
    provider: LoginProvider,
    busy: Boolean,
    failure: AppError?,
    onPageReached: () -> Unit,
    onFeedbackShown: () -> Unit,
    onCompleted: () -> Unit,
    onCancelled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onCancelled)
    val pageReached by rememberUpdatedState(onPageReached)
    val holder = remember { WebViewHolder(provider.url) { pageReached() } }
    val snackbar = remember { SnackbarHostState() }
    val message = failure?.message()
    LaunchedEffect(failure) {
        if (message != null) {
            snackbar.showSnackbar(message)
            onFeedbackShown()
        }
    }
    DisposableEffect(Unit) {
        onDispose { holder.destroy() }
    }
    ScreenScaffold(
        title = stringResource(R.string.noipa_login_title),
        modifier = modifier,
        onBack = onCancelled,
        snackbarHostState = snackbar,
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            Text(
                text = stringResource(R.string.noipa_login_instructions),
                modifier = Modifier.padding(Spacing.M),
            )
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { context -> holder.create(context) },
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                OutlinedButton(
                    onClick = onCancelled,
                    modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.noipa_cancel)) }
                Button(
                    onClick = onCompleted,
                    enabled = !busy,
                    modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
                ) { Text(stringResource(R.string.noipa_login_done)) }
            }
        }
    }
}

private class WebViewHolder(
    private val loginUrl: String,
    private val onSignedInPage: () -> Unit,
) {
    private var view: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun create(context: android.content.Context): WebView {
        val webView = WebView(context)
        webView.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            safeBrowsingEnabled = true
            setGeolocationEnabled(false)
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(true)
            loadWithOverviewMode = true
            useWideViewPort = true
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                val popup = WebView(view.context)
                popup.settings.javaScriptEnabled = false
                popup.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(popupView: WebView, request: WebResourceRequest): Boolean {
                        val target = request.url
                        if (target.scheme == "https") view.loadUrl(target.toString())
                        popupView.post { popupView.destroy() }
                        return true
                    }
                }
                transport.webView = popup
                resultMsg.sendToTarget()
                return true
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val target = request.url
                return when (target.scheme) {
                    "https" -> false
                    "about", "blob", "data", "javascript", "file", "content" -> true
                    else -> {
                        if (request.isForMainFrame && (request.hasGesture() || request.isRedirect)) {
                            openExternal(view, target)
                        }
                        true
                    }
                }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                if (isSignedInPage(url)) onSignedInPage()
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
            }
        }
        webView.loadUrl(loginUrl)
        view = webView
        return webView
    }

    private fun openExternal(view: WebView, target: Uri) {
        val parsed = try {
            if (target.scheme == "intent") {
                Intent.parseUri(target.toString(), Intent.URI_INTENT_SCHEME)
            } else {
                Intent(Intent.ACTION_VIEW, target)
            }
        } catch (_: URISyntaxException) {
            return
        }
        val data = parsed.data ?: return
        if (data.scheme in BlockedSchemes) return
        val safe = Intent(Intent.ACTION_VIEW, data)
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(parsed.`package`)
        try {
            view.context.startActivity(safe)
        } catch (_: ActivityNotFoundException) {
            val fallback = parsed.getStringExtra(FallbackExtra)
            if (fallback != null && fallback.startsWith("https://")) view.loadUrl(fallback)
        } catch (_: SecurityException) {
            return
        }
    }

    fun destroy() {
        view?.apply {
            stopLoading()
            loadUrl("about:blank")
            clearHistory()
            clearCache(true)
            destroy()
        }
        view = null
    }
}
