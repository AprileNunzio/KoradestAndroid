package com.nunziotech.koradest.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nunziotech.koradest.ui.viewmodel.KoradestViewModel

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NoipaLoginScreen(
    viewModel: KoradestViewModel,
    onLoginCompletato: () -> Unit,
    onIndietro: () -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf("https://noipa.mef.gov.it/cl/") }
    var progressVal by remember { mutableIntStateOf(0) }
    var isAuthenticated by remember { mutableStateOf(false) }

    val spidProviders = listOf(
        "Accesso Dipendenti" to "https://noipa.mef.gov.it/cl/",
        "Portale NoiPA" to "https://noipa.mef.gov.it",
        "Servizi Stipendiali" to "https://noipa.mef.gov.it/spa/",
        "PosteID" to "https://posteid.poste.it",
        "CIE ID" to "https://idserver.servizicie.interno.gov.it/idp/profile/SAML2/Redirect/SSO"
    )

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onIndietro) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Indietro")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accesso NoiPA Istituzionale",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Autenticazione SPID livello 2 e CIE",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            try {
                                webViewRef?.reload()
                            } catch (_: Exception) {}
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Ricarica")
                        }
                        Button(
                            onClick = {
                                try {
                                    viewModel.caricaDatiNoipa(forzaSyncRemoto = true)
                                    onLoginCompletato()
                                } catch (_: Exception) {}
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sincronizza", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (progressVal in 1..99) {
                        LinearProgressIndicator(
                            progress = { progressVal / 100f },
                            modifier = Modifier.fillMaxWidth().height(2.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        spidProviders.forEach { (name, url) ->
                            SuggestionChip(
                                onClick = {
                                    try {
                                        currentUrl = url
                                        webViewRef?.loadUrl(url)
                                    } catch (_: Exception) {}
                                },
                                label = { Text(name, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 10 Pro XL) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progressVal = newProgress
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                currentUrl = url ?: ""
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                try {
                                    val cookies = cookieManager.getCookie("https://noipa.mef.gov.it") ?: ""
                                    if (cookies.contains("JSESSIONID") || (url != null && url.contains("noipa.mef.gov.it/spa"))) {
                                        isAuthenticated = true
                                    }
                                } catch (_: Exception) {}
                            }
                        }

                        webViewRef = this
                        loadUrl(currentUrl)
                    }
                }
            )

            if (isAuthenticated) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF10B981),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sessione NoiPA Rilevata!", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Tocca per scaricare cedolini e pagamenti", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                try {
                                    viewModel.caricaDatiNoipa(forzaSyncRemoto = true)
                                    onLoginCompletato()
                                } catch (_: Exception) {}
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                        ) {
                            Text("Scarica", color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
