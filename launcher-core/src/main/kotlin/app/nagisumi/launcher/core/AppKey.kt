// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** Stable identity for one activity within one Android user profile. */
data class AppKey(
    val packageName: String,
    val activityName: String,
    val userId: Long,
) {
    init {
        require(packageName.isNotBlank()) { "packageName must not be blank" }
        require(activityName.isNotBlank()) { "activityName must not be blank" }
        require(SEPARATOR !in packageName) { "packageName contains the key separator" }
        require(SEPARATOR !in activityName) { "activityName contains the key separator" }
    }

    /** Component names cannot contain '|', so this format remains stable without escaping. */
    fun serialize(): String = "$packageName$SEPARATOR$activityName$SEPARATOR$userId"

    companion object {
        private const val SEPARATOR = '|'

        /** Returns null for malformed persisted keys instead of breaking launcher startup. */
        fun parse(serialized: String): AppKey? {
            val parts = serialized.split(SEPARATOR)
            if (parts.size != 3) return null
            val userId = parts[2].toLongOrNull() ?: return null
            return runCatching { AppKey(parts[0], parts[1], userId) }.getOrNull()
        }
    }
}
