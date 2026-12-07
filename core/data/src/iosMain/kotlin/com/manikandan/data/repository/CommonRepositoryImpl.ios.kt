package com.manikandan.data.repository

import com.manikandan.domain.data.model.cookie.CookieItem
import platform.Foundation.*

actual fun setProxyAuthenticator(username: String, password: String) {
    // iOS NSURLSession does not expose JVM java.net.Authenticator; proxy URL creds remain in config
}

actual fun clearProxyAuthenticator() {
    // No-op on iOS
}

actual fun getCookies(url: String, packageName: String): CookieItem {
    val nsUrl = NSURL.URLWithString(url) ?: return CookieItem(url, emptyList())
    val cookies =
        NSHTTPCookieStorage.sharedHTTPCookieStorage
            .cookiesForURL(nsUrl)
            ?.mapNotNull { entry ->
                val cookie = entry as? NSHTTPCookie ?: return@mapNotNull null
                val domain = cookie.domain
                CookieItem.Content(
                    domain = domain,
                    name = cookie.name,
                    value = cookie.value,
                    isSecure = cookie.isSecure(),
                    expiresUtc = cookie.expiresDate?.timeIntervalSince1970?.toLong() ?: 0L,
                    hostKey = domain,
                    path = cookie.path,
                )
            }.orEmpty()
    return CookieItem(url, cookies)
}
