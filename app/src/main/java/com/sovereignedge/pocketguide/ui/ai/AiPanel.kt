package com.sovereignedge.pocketguide.ui.ai

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.sovereignedge.pocketguide.R
import com.sovereignedge.pocketguide.ui.common.AppIconButton

/**
 * The player's own assistant, inside the app: the provider's real website in a browser panel. The player signs in
 * to their own subscription on the provider's page, exactly as in a browser, and the sign-in is remembered by the
 * panel's cookie store. The app only chooses the address to open (a new chat with [prompt] typed in); it never
 * reads the page, the account or the answers, and it runs no script of its own in it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AiPanel(provider: AiProvider, prompt: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var progress by remember { mutableIntStateOf(0) }
    var view by remember { mutableStateOf<WebView?>(null) }
    val start = remember(provider, prompt) {
        if (prompt.isBlank()) provider.site
        else provider.prefill?.takeIf { prompt.length <= MAX_LINK_TEXT }?.let { it + Uri.encode(prompt) } ?: provider.site
    }

    // Back steps through the chat site's own history first, then leaves the panel.
    BackHandler { if (view?.canGoBack() == true) view?.goBack() else onBack() }
    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().flush()
            view?.destroy()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(provider.label.uppercase())
                        Text("Your own ${provider.maker} account", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { AppIconButton(R.drawable.ic_close, "Close", onClick = onBack) },
                actions = {
                    if (prompt.isNotBlank()) AppIconButton(R.drawable.ic_copy, "Copy my question") {
                        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Question for ${provider.label}", prompt))
                        Toast.makeText(context, "Question copied. Paste it into the chat.", Toast.LENGTH_SHORT).show()
                    }
                    AppIconButton(R.drawable.ic_open, "Open in browser") {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(view?.url ?: start))) }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (progress in 1..99) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        // The panel shows websites only: no access to this app's files or to content providers.
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.setSupportMultipleWindows(false)
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(web: WebView, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(web: WebView, request: WebResourceRequest): Boolean {
                                // Only web pages load here; anything else (mail links, app links) goes to the system.
                                val scheme = request.url.scheme
                                if (scheme == "https") return false
                                if (scheme != "http") runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, request.url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                return true
                            }

                            override fun onPageStarted(web: WebView, url: String?, favicon: Bitmap?) {
                                progress = 1
                            }
                        }
                        loadUrl(start)
                        view = this
                    }
                },
            )
        }
    }
}
