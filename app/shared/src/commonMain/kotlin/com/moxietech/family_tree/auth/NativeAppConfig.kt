package com.moxietech.family_tree.auth

/**
 * FT-020/FT-021: the settings of a native app (Android, iOS), from its build configuration.
 * [redirectUri] is the custom-scheme redirect registered for the app's Keycloak client;
 * [config] must name the API explicitly (an app has no origin) and pass
 * [WebAppConfig.isUsable] (HTTPS, or HTTP on loopback).
 */
class NativeAppConfig(val issuer: String, val clientId: String, val apiBaseUrl: String, val redirectUri: String) {
    val config: WebAppConfig get() = WebAppConfig(issuer = issuer, clientId = clientId, apiBaseUrl = apiBaseUrl)

    val isUsable: Boolean get() = apiBaseUrl.isNotBlank() && redirectUri.isNotBlank() && config.isUsable()

    /** Whether [url] is [redirectUri] itself, with only a query or fragment after it. */
    fun isRedirect(url: String): Boolean =
        url == redirectUri || url.startsWith("$redirectUri#") || url.startsWith("$redirectUri?")
}
