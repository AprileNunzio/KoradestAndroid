package com.nunziotech.koradest.feature.noipa

import android.annotation.SuppressLint
import android.app.Activity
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
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AppError
import java.net.URI
import java.net.URISyntaxException
import kotlinx.coroutines.launch

private const val NoipaHost = "noipa.mef.gov.it"
private const val FallbackExtra = "browser_fallback_url"
private val SignedInPaths = listOf("/mobile", "/spa", "/profilo", "/group")
private val BlockedSchemes = setOf("about", "blob", "file", "content", "javascript", "data")
private const val RefusedPage = "navigazione-non-consentita"
private val WebViewTokenRegex = Regex(";\\s*wv\\b", RegexOption.IGNORE_CASE)
private val WebViewVersionRegex = Regex("\\bVersion/\\d+(?:\\.\\d+)*\\s*", RegexOption.IGNORE_CASE)

/**
 * Strips the WebView-specific `; wv` and `Version/x.y` tokens from the default User-Agent
 * so SPID Identity Providers (e.g. PosteID) expose the native "Apri app" quick sign-in option
 * just like in standard mobile Chrome.
 */
internal fun sanitizeWebViewUserAgent(defaultUserAgent: String): String =
    defaultUserAgent
        .replace(WebViewTokenRegex, "")
        .replace(WebViewVersionRegex, "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()

internal fun isSignedInPage(url: String?): Boolean {
    val target = url?.let { runCatching { URI(it) }.getOrNull() } ?: return false
    return target.scheme == "https" && target.host == NoipaHost &&
        SignedInPaths.any { target.path.orEmpty().startsWith(it) }
}

internal fun isRefusedPage(url: String?): Boolean {
    val target = url?.let { runCatching { URI(it) }.getOrNull() } ?: return false
    return target.scheme == "https" && target.host == NoipaHost && target.path.orEmpty().contains(RefusedPage)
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
    onExternalSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageReached by rememberUpdatedState(onPageReached)
    val leaving by rememberUpdatedState(onExternalSignIn)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val missing = stringResource(R.string.noipa_cie_missing)
    val cancelled = stringResource(R.string.noipa_cie_cancelled)
    val unregistered = stringResource(R.string.noipa_cie_unregistered)
    val insecure = stringResource(R.string.noipa_cie_insecure)
    val failed = stringResource(R.string.noipa_cie_failed)
    val tell: (String) -> Unit = { text -> scope.launch { snackbar.showSnackbar(text) } }
    var returned by remember { mutableStateOf<String?>(null) }
    val cie = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val url = result.data?.getStringExtra(CieSignIn.ResultUrl)
        when {
            result.resultCode == Activity.RESULT_CANCELED -> tell(cancelled)
            result.resultCode == Activity.RESULT_OK && url != null && CieSignIn.isReturn(url) -> returned = url
            else -> when (result.data?.getIntExtra(CieSignIn.ResultError, 0)) {
                CieSignIn.NotRegistered -> tell(unregistered)
                CieSignIn.InsecureDevice -> tell(insecure)
                else -> tell(failed)
            }
        }
    }
    val context = LocalContext.current
    var started by rememberSaveable { mutableStateOf(false) }
    val holder = remember {
        WebViewHolder(
            loginUrl = provider.url,
            fresh = !started,
            onSignedInPage = { pageReached() },
            onLeaving = { leaving() },
            onCie = { url ->
                try {
                    leaving()
                    cie.launch(CieSignIn.intent(url))
                } catch (_: ActivityNotFoundException) {
                    tell(missing)
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, CieSignIn.StoreUrl.toUri())) }
                }
            },
        )
    }
    BackHandler {
        if (!holder.goBack()) onCancelled()
    }
    LaunchedEffect(Unit) { started = true }
    LaunchedEffect(returned) {
        returned?.let {
            holder.load(it)
            returned = null
        }
    }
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
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { context -> holder.create(context) },
            )
            ResponsiveRowOrColumn(
                modifier = Modifier.padding(Spacing.M),
                horizontalSpacing = Spacing.S,
                first = { itemModifier ->
                    OutlinedButton(
                        onClick = onCancelled,
                        modifier = itemModifier.heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.noipa_cancel),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                },
                second = { itemModifier ->
                    Button(
                        onClick = onCompleted,
                        enabled = !busy,
                        modifier = itemModifier.heightIn(min = Dimensions.MinTouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.noipa_login_done),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        }
    }
}

private class WebViewHolder(
    private val loginUrl: String,
    private val fresh: Boolean,
    private val onSignedInPage: () -> Unit,
    private val onLeaving: () -> Unit,
    private val onCie: (String) -> Unit,
) {
    private var view: WebView? = null
    private var restarted = false

    @SuppressLint("SetJavaScriptEnabled")
    fun create(context: android.content.Context): WebView {
        val webView = WebView(context)
        webView.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        webView.settings.apply {
            userAgentString = sanitizeWebViewUserAgent(userAgentString)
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
                        val scheme = target.scheme?.lowercase()
                        when {
                            scheme == "https" -> {
                                if (CieSignIn.isRequest(target.toString())) {
                                    onCie(target.toString())
                                } else if (target.host == NoipaHost || !openNativeAppLink(view, target)) {
                                    view.loadUrl(target.toString())
                                }
                            }
                            scheme != null && scheme !in BlockedSchemes -> openExternal(view, target)
                        }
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
                val scheme = target.scheme?.lowercase()
                return when (scheme) {
                    "https" -> when {
                        CieSignIn.isRequest(target.toString()) -> {
                            if (request.isForMainFrame) onCie(target.toString())
                            true
                        }
                        request.isForMainFrame && request.hasGesture() && target.host != NoipaHost -> {
                            openNativeAppLink(view, target)
                        }
                        else -> false
                    }
                    null -> true
                    in BlockedSchemes -> true
                    else -> {
                        if (request.isForMainFrame) {
                            openExternal(view, target)
                        }
                        true
                    }
                }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                if (isSignedInPage(url)) onSignedInPage()
                if (isRefusedPage(url) && !restarted) {
                    restarted = true
                    startClean(view)
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
            }
        }
        view = webView
        if (fresh) startClean(webView) else webView.loadUrl(loginUrl)
        return webView
    }

    private fun startClean(target: WebView) {
        WebStorage.getInstance().deleteAllData()
        CookieManager.getInstance().removeAllCookies {
            if (view === target) target.loadUrl(loginUrl)
        }
    }

    private fun openNativeAppLink(view: WebView, target: Uri): Boolean {
        val appLinkIntent = Intent(Intent.ACTION_VIEW, target)
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
        return try {
            onLeaving()
            view.context.startActivity(appLinkIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun openExternal(view: WebView, target: Uri) {
        val parsed = try {
            if (target.scheme.equals("intent", ignoreCase = true)) {
                Intent.parseUri(target.toString(), Intent.URI_INTENT_SCHEME)
            } else {
                Intent(Intent.ACTION_VIEW, target)
            }
        } catch (_: URISyntaxException) {
            return
        }
        val data = parsed.data
        if (data != null && data.scheme?.lowercase() in BlockedSchemes) return
        if (data == null && parsed.`package` == null) return
        val safe = Intent(Intent.ACTION_VIEW).apply {
            if (data != null) setData(data)
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage(parsed.`package`)
            parsed.extras?.let { extras ->
                putExtras(extras)
                removeExtra(FallbackExtra)
                removeExtra(Intent.EXTRA_INTENT)
            }
        }
        try {
            onLeaving()
            view.context.startActivity(safe)
        } catch (_: ActivityNotFoundException) {
            val fallback = parsed.getStringExtra(FallbackExtra)
            if (fallback != null && fallback.startsWith("https://")) view.loadUrl(fallback)
        } catch (_: SecurityException) {
            return
        }
    }

    fun goBack(): Boolean {
        val current = view ?: return false
        if (!current.canGoBack()) return false
        current.goBack()
        return true
    }

    fun load(url: String) {
        view?.loadUrl(url)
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
