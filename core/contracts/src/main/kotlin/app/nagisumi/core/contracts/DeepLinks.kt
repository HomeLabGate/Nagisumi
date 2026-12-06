// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.contracts

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class SuiteDeepLink(
    val app: SuiteApp,
    val route: String,
    val params: Map<String, String> = emptyMap(),
)

/** Builds and parses suite links without Android Uri, keeping the contract JVM-testable. */
object DeepLinks {
    const val SCHEME = "nagisumi"

    fun build(
        app: SuiteApp,
        route: String,
        params: Map<String, String> = emptyMap(),
    ): String {
        val segments = route.split('/').filter { it.isNotEmpty() }
        require(segments.isNotEmpty()) { "A deep link route is required" }
        val path = segments.joinToString("/") { encode(it) }
        val query = params.entries.joinToString("&") { (key, value) ->
            "${encode(key)}=${encode(value)}"
        }
        return "$SCHEME://${app.role.linkName}/$path" +
            if (query.isEmpty()) "" else "?$query"
    }

    fun parse(value: String): SuiteDeepLink? {
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        if (uri.scheme != SCHEME || uri.rawFragment != null || uri.rawAuthority != uri.host) {
            return null
        }
        val app = SuiteApp.entries.firstOrNull { it.role.linkName == uri.host } ?: return null
        val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotEmpty() }
        if (segments.isEmpty()) return null

        return runCatching {
            SuiteDeepLink(
                app = app,
                route = segments.joinToString("/") { decode(it) },
                params = parseParams(uri.rawQuery),
            )
        }.getOrNull()
    }

    private fun parseParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrEmpty()) return emptyMap()
        return buildMap {
            rawQuery.split('&').filter { it.isNotEmpty() }.forEach { part ->
                val separator = part.indexOf('=')
                val key = if (separator < 0) part else part.substring(0, separator)
                val value = if (separator < 0) "" else part.substring(separator + 1)
                put(decode(key), decode(value))
            }
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20")

    private fun decode(value: String): String = URLDecoder.decode(value, StandardCharsets.UTF_8)
}
