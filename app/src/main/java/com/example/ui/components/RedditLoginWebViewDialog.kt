package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private const val MOBILE_CHROME_UA =
  "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedditLoginWebViewDialog(
  onDismiss: () -> Unit,
  onBrowseWithoutAccount: () -> Unit,
  onCookiesCaptured: (cookieHeader: String, redditSession: String?, tokenV2: String?) -> Unit,
) {
  var isLoading by remember { mutableStateOf(true) }
  var completed by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "Log in to Reddit",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Session cookies stay on-device",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("webview_close_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Close login")
            }
          },
          actions = {
            TextButton(
              onClick = {
                onBrowseWithoutAccount()
                onDismiss()
              },
              modifier = Modifier.testTag("webview_browse_guest_button"),
            ) {
              Text("Browse without account")
            }
          },
        )
      }
    ) { innerPadding ->
      Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isLoading) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          RedditLoginWebView(
            onPageLoadingChanged = { isLoading = it },
            onAuthenticated = { cookieHeader, redditSession, tokenV2 ->
              if (!completed) {
                completed = true
                onCookiesCaptured(cookieHeader, redditSession, tokenV2)
              }
            },
          )
        }
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RedditLoginWebView(
  onPageLoadingChanged: (Boolean) -> Unit,
  onAuthenticated: (String, String?, String?) -> Unit,
) {
  AndroidView(
    modifier = Modifier.fillMaxSize().testTag("reddit_login_webview"),
    factory = { context ->
      val cookieManager = CookieManager.getInstance()
      cookieManager.setAcceptCookie(true)

      WebView(context).apply {
        cookieManager.setAcceptThirdPartyCookies(this, true)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.userAgentString = MOBILE_CHROME_UA

        webChromeClient = WebChromeClient()
        webViewClient =
          object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val url = request?.url ?: return false
              val host = url.host?.lowercase().orEmpty()
              // Only allow Reddit HTTPS navigation inside the login WebView
              if (url.scheme != "https" || (!host.endsWith("reddit.com") && !host.endsWith("redditstatic.com"))) {
                return true
              }
              return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
              onPageLoadingChanged(true)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              onPageLoadingChanged(false)
              checkAndExtractCookies(url, onAuthenticated)
            }
          }

        loadUrl("https://www.reddit.com/login/")
      }
    },
  )
}

private fun checkAndExtractCookies(
  currentUrl: String?,
  onAuthenticated: (String, String?, String?) -> Unit,
) {
  val uri = currentUrl?.let { runCatching { Uri.parse(it) }.getOrNull() } ?: return
  val host = uri.host?.lowercase().orEmpty()
  val path = uri.path?.lowercase().orEmpty()
  val isOnRedditHome =
    (host == "www.reddit.com" || host == "old.reddit.com" || host == "reddit.com") &&
      !path.startsWith("/login") &&
      !path.startsWith("/register")

  val cookieManager = CookieManager.getInstance()
  val rawCookies =
    listOfNotNull(
      cookieManager.getCookie("https://www.reddit.com"),
      cookieManager.getCookie("https://old.reddit.com"),
    ).joinToString("; ")

  val parsedMap = parseCookieHeader(rawCookies)
  val redditSession = parsedMap["reddit_session"]
  val tokenV2 = parsedMap["token_v2"]

  if ((isOnRedditHome && (!redditSession.isNullOrBlank() || !tokenV2.isNullOrBlank())) ||
    (!redditSession.isNullOrBlank() && !tokenV2.isNullOrBlank() && isOnRedditHome)
  ) {
    cookieManager.flush()
    val mergedHeader =
      parsedMap.entries.joinToString("; ") { "${it.key}=${it.value}" }
    onAuthenticated(mergedHeader, redditSession, tokenV2)
  }
}

private fun parseCookieHeader(raw: String): Map<String, String> {
  if (raw.isBlank()) return emptyMap()
  val map = linkedMapOf<String, String>()
  raw.split(";").forEach { part ->
    val trimmed = part.trim()
    val eqIdx = trimmed.indexOf('=')
    if (eqIdx > 0) {
      val name = trimmed.substring(0, eqIdx).trim()
      val value = trimmed.substring(eqIdx + 1).trim()
      if (name.isNotEmpty() && value.isNotEmpty()) {
        map[name] = value
      }
    }
  }
  return map
}
