package com.pulse.music.expect.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.readValue
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSDate
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieStorage
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject

actual fun createWebViewCookieManager(): WebViewCookieManager =
    object : WebViewCookieManager {
        override fun getCookie(url: String): String {
            val nsUrl = NSURL.URLWithString(url) ?: return ""
            val cookies = NSHTTPCookieStorage.sharedHTTPCookieStorage.cookiesForURL(nsUrl).orEmpty()
            return cookies
                .mapNotNull { it as? NSHTTPCookie }
                .joinToString("; ") { "${it.name}=${it.value}" }
        }

        override fun removeAllCookies() {
            val storage = NSHTTPCookieStorage.sharedHTTPCookieStorage
            storage.cookies?.forEach { (it as? NSHTTPCookie)?.let(storage::deleteCookie) }
            val store = WKWebsiteDataStore.defaultDataStore()
            store.removeDataOfTypes(
                dataTypes = WKWebsiteDataStore.allWebsiteDataTypes(),
                modifiedSince = NSDate(timeIntervalSinceReferenceDate = 0.0),
                completionHandler = {},
            )
        }
    }

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformWebView(
    state: MutableState<WebViewState>,
    initUrl: String,
    aboveContent: @Composable (BoxScope.() -> Unit),
    onPageFinished: (String) -> Unit,
) {
    val delegate =
        remember(onPageFinished) {
            IosWebViewNavigationDelegate(
                onProgress = { progress -> state.value = WebViewState.Loading(progress) },
                onFinished = { webView, url ->
                    syncWebKitCookiesToSharedStorage {
                        state.value = WebViewState.Finished
                        if (!url.isNullOrBlank()) {
                            onPageFinished(url)
                        }
                    }
                },
            )
        }

    Box(modifier = Modifier.fillMaxSize()) {
        UIKitView(
            factory = {
                val config =
                    WKWebViewConfiguration().apply {
                        websiteDataStore = WKWebsiteDataStore.defaultDataStore()
                        defaultWebpagePreferences.allowsContentJavaScript = true
                    }
                WKWebView(frame = CGRectZero.readValue(), configuration = config).apply {
                    navigationDelegate = delegate
                    allowsBackForwardNavigationGestures = true
                    NSURL.URLWithString(initUrl)?.let { nsUrl ->
                        loadRequest(NSURLRequest.requestWithURL(nsUrl))
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
            onRelease = { webView ->
                webView.navigationDelegate = null
                webView.stopLoading()
            },
        )
        aboveContent()
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun DiscordWebView(
    state: MutableState<WebViewState>,
    aboveContent: @Composable (BoxScope.() -> Unit),
    onLoginDone: (token: String) -> Unit,
) {
    val loginUrl = "https://discord.com/login"
    var tokenDispatched = remember { false }
    val delegate =
        remember(onLoginDone) {
            IosWebViewNavigationDelegate(
                onProgress = { progress -> state.value = WebViewState.Loading(progress) },
                onFinished = { webView, url ->
                    state.value = WebViewState.Finished
                    if (!tokenDispatched && url != null && url.endsWith("/app")) {
                        val script =
                            "(function(){try{var i=document.createElement('iframe');document.body.appendChild(i);var t=i.contentWindow.localStorage.token;return t?t.slice(1,-1):'';}catch(e){return '';}})()"
                        webView.evaluateJavaScript(script) { result, _ ->
                            val token = (result as? String)?.trim().orEmpty()
                            if (token.isNotEmpty() && !tokenDispatched) {
                                tokenDispatched = true
                                onLoginDone(token)
                            }
                        }
                    }
                },
            )
        }

    Box(modifier = Modifier.fillMaxSize()) {
        UIKitView(
            factory = {
                val config =
                    WKWebViewConfiguration().apply {
                        websiteDataStore = WKWebsiteDataStore.defaultDataStore()
                        defaultWebpagePreferences.allowsContentJavaScript = true
                    }
                WKWebView(frame = CGRectZero.readValue(), configuration = config).apply {
                    navigationDelegate = delegate
                    NSURL.URLWithString(loginUrl)?.let { nsUrl ->
                        loadRequest(NSURLRequest.requestWithURL(nsUrl))
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
            onRelease = { webView ->
                webView.navigationDelegate = null
                webView.stopLoading()
            },
        )
        aboveContent()
    }
}

private fun syncWebKitCookiesToSharedStorage(onDone: () -> Unit) {
    WKWebsiteDataStore.defaultDataStore().httpCookieStore.getAllCookies { cookies ->
        val shared = NSHTTPCookieStorage.sharedHTTPCookieStorage
        cookies?.forEach { cookie ->
            (cookie as? NSHTTPCookie)?.let(shared::setCookie)
        }
        onDone()
    }
}

private class IosWebViewNavigationDelegate(
    private val onProgress: (Int) -> Unit,
    private val onFinished: (WKWebView, String?) -> Unit,
) : NSObject(), WKNavigationDelegateProtocol {
    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didStartProvisionalNavigation: WKNavigation?,
    ) {
        onProgress(15)
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didCommitNavigation: WKNavigation?,
    ) {
        onProgress(65)
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFinishNavigation: WKNavigation?,
    ) {
        onFinished(webView, webView.URL?.absoluteString)
    }
}
