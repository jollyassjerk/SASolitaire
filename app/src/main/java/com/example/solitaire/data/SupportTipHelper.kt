package com.example.solitaire.data

import java.net.URI

object SupportTipHelper {

    private val VENMO_HANDLE_REGEX = Regex("^[A-Za-z0-9._-]{2,40}$")

    /**
     * Normalizes a creator tip link or Venmo handle into a safe HTTPS URL suitable
     * for launching an external browser via Intent.ACTION_VIEW.
     *
     * Supported inputs:
     * - Venmo handle: "@myhandle" -> "https://venmo.com/u/myhandle"
     * - Venmo URL: "venmo.com/u/myhandle" or "https://venmo.com/myhandle"
     * - Buy Me a Coffee / Ko-fi / PayPal.me / other HTTPS tip pages
     */
    fun normalizeTipUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.startsWith("@")) {
            val handle = trimmed.removePrefix("@").trim()
            return if (VENMO_HANDLE_REGEX.matches(handle)) {
                "https://venmo.com/u/$handle"
            } else {
                null
            }
        }

        val withScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
            trimmed.contains("://") -> return null
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> return null
        }

        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (scheme != "https" || host.isBlank() || !host.contains('.')) return null

        // Canonicalize venmo.com/handle -> https://venmo.com/u/handle while preserving query parameters
        if (host == "venmo.com" || host == "www.venmo.com" || host == "account.venmo.com") {
            val pathSegments = (uri.path ?: "")
                .split('/')
                .filter { it.isNotBlank() }
            val querySuffix = uri.rawQuery?.takeIf { it.isNotBlank() }?.let { "?$it" }.orEmpty()
            if (pathSegments.size == 1 && VENMO_HANDLE_REGEX.matches(pathSegments[0])) {
                return "https://venmo.com/u/${pathSegments[0]}$querySuffix"
            }
            if (pathSegments.size >= 2 && pathSegments[0] == "u" && VENMO_HANDLE_REGEX.matches(pathSegments[1])) {
                return "https://venmo.com/u/${pathSegments[1]}$querySuffix"
            }
        }

        return uri.toASCIIString()
    }

    fun providerLabel(normalizedUrl: String): String {
        val host = runCatching { URI(normalizedUrl).host?.lowercase() }.getOrNull().orEmpty()
        return when {
            "venmo.com" in host -> "Venmo"
            "buymeacoffee.com" in host -> "Buy Me a Coffee"
            "ko-fi.com" in host -> "Ko-fi"
            "paypal." in host -> "PayPal"
            else -> "Browser"
        }
    }
}
