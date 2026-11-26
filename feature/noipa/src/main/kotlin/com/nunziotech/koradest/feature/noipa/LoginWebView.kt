package com.nunziotech.koradest.feature.noipa

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Message
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.net.http.SslError
import android.view.ViewGroup
import android.webkit.SslErrorHandler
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing

private const val LoginUrl = "https://noipa.mef.gov.it/"

@Composable
internal fun LoginScreen(
    busy: Boolean,
    onCompleted: () -> Unit,
    onCancelled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onCancelled)
    val holder = remember { WebViewHolder() }
    DisposableEffect(Unit) {
        onDispose { holder.destroy() }
    }
    ScreenScaffold(
        title = stringResource(R.string.noipa_login_title),
        modifier = modifier,
        onBack = onCancelled,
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

private class WebViewHolder {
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
                    "about", "blob", "data", "javascript" -> true
                    else -> {
                        if (request.hasGesture()) {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, target).addCategory(Intent.CATEGORY_BROWSABLE)
                                intent.component = null
                                intent.selector = null
                                view.context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                            }
                        }
                        true
                    }
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
            }
        }
        webView.loadUrl(LoginUrl)
        view = webView
        return webView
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
