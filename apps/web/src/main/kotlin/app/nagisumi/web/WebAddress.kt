// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.web

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

internal sealed interface WebAddress {
    data object Empty : WebAddress
    data object Invalid : WebAddress
    data class Navigation(val url: String) : WebAddress
}

private val scheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")
private val webScheme = Regex("^https?://", RegexOption.IGNORE_CASE)
private const val MAX_INPUT = 8_192

/** Do not send malformed explicit addresses (which may contain secrets) to the search engine. */
internal fun resolveWebAddress(raw: String): WebAddress {
    val input = raw.trim()
    if (input.isEmpty()) return WebAddress.Empty
    if (input.length > MAX_INPUT || input.any { it.isISOControl() }) return WebAddress.Invalid
    if (webScheme.containsMatchIn(input)) {
        val url = input.replaceFirst(webScheme, "https://")
        return if (allowedHttps(url)) WebAddress.Navigation(url) else WebAddress.Invalid
    }
    val candidate = "https://$input"
    if (allowedHttps(candidate) && URI(candidate).host.contains('.')) {
        return WebAddress.Navigation(candidate)
    }
    if (scheme.containsMatchIn(input) || input.startsWith('/') || input.startsWith('\\') ||
        "://" in input || ('@' in input && ' ' !in input)
    ) {
        return WebAddress.Invalid
    }
    val query = URLEncoder.encode(input, StandardCharsets.UTF_8)
    return WebAddress.Navigation("https://duckduckgo.com/?q=$query")
}

internal fun allowedHttps(url: String): Boolean {
    if (url.length > MAX_INPUT || url.any { it.isISOControl() || it == '\\' }) return false
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme.equals("https", ignoreCase = true) &&
        !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
        (uri.port == -1 || uri.port in 1..65_535)
}
