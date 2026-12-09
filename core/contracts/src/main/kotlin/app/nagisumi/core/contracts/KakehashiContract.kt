// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.contracts

/**
 * Contract for Kakehashi, the standalone AI gateway companion app. The same
 * values are mirrored in Kakehashi's `KakehashiContract.kt`; both sides pin
 * them with tests so the protocol cannot drift silently. Provider API keys
 * live only in Kakehashi: Nagisumi sends requests over a pairing-gated
 * bound service and never sees credentials. See docs/KAKEHASHI.md.
 *
 * Kakehashi is deliberately not a [SuiteApp] yet: its application ID and
 * signing do not meet suite assumptions (`.debug` suffix, shared key,
 * release catalog). It is an optional companion; Nagisumi works fully
 * without it.
 */
object KakehashiContract {
    const val PACKAGE_NAME = "app.nagisumi.kakehashi"
    const val SERVICE_ACTION = "app.nagisumi.kakehashi.action.INTEGRATION"
    const val PAIR_ACTION = "app.nagisumi.kakehashi.action.PAIR"
    const val PROTOCOL_VERSION = 1

    /** Messenger message types. */
    const val MSG_REQUEST = 1
    const val MSG_RESPONSE = 2
    const val MSG_CANCEL = 3

    /** Bundle key holding the JSON payload string. */
    const val KEY_PAYLOAD = "payload"

    /** Pairing intent extra: requested capability wire names (StringArrayList). */
    const val EXTRA_CAPABILITIES = "app.nagisumi.kakehashi.extra.CAPABILITIES"

    const val MAX_CHAT_INPUT_CHARS = 32_000
    const val MAX_REWRITE_INPUT_CHARS = 8_000
    const val MAX_IN_FLIGHT_PER_CALLER = 1

    /** Capability wire names; no tool capability exists in protocol v1. */
    const val CAPABILITY_STATUS = "status"
    const val CAPABILITY_CHAT = "chat"
    const val CAPABILITY_REWRITE = "rewrite"

    val capabilities: List<String> = listOf(
        CAPABILITY_STATUS,
        CAPABILITY_CHAT,
        CAPABILITY_REWRITE,
    )

    /** Typed error codes Kakehashi may return; never raw provider bodies. */
    val errorCodes: List<String> = listOf(
        "PAIRING_REQUIRED",
        "CAPABILITY_DENIED",
        "UNSUPPORTED_PROTOCOL",
        "INVALID_REQUEST",
        "TOO_LARGE",
        "RATE_LIMITED",
        "NO_PROVIDER",
        "PROVIDER_ERROR",
        "TIMEOUT",
        "CANCELLED",
        "NOT_IMPLEMENTED",
    )

    /** Rewrite style wire names, matching voice RewriteStyle entries. */
    val rewriteStyles: List<String> = listOf(
        "FIX",
        "SHORTER",
        "FORMAL",
        "FRIENDLY",
        "LIST",
        "CUSTOM",
    )

    fun isCapability(value: String): Boolean = value in capabilities

    fun isErrorCode(value: String): Boolean = value in errorCodes
}
