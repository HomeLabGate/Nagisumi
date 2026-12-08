// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.accounts

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import app.nagisumi.core.contracts.AccountsContract
import app.nagisumi.core.servers.accounts.AccountStore
import app.nagisumi.core.servers.accounts.CredentialStore
import app.nagisumi.core.servers.accounts.ServerAccount

/**
 * Shared server accounts for suite apps (task 069, Q5). Read-only and gated
 * by the signature-level suite permission in the manifest, so only apps
 * signed with the suite key can query it. Credentials are decrypted from
 * [CredentialStore] on request and returned in the secret column; plaintext
 * is never stored or logged. Accounts are managed in Settings → Servers.
 */
class AccountsProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val ctx = context ?: return MatrixCursor(emptyArray())
        // Read fresh on every query: this provider may run in a process where
        // the container's AccountStore has not loaded the latest accounts.
        val store = AccountStore(ctx, CredentialStore(ctx))
        val segments = uri.pathSegments
        val accounts = when {
            segments == listOf(AccountsContract.PATH_ACCOUNTS) -> store.accounts.value
            segments.size == 2 && segments.first() == AccountsContract.PATH_ACCOUNTS ->
                listOfNotNull(store.get(segments[1]))
            else -> emptyList()
        }
        val columns = projection?.filter { it in AccountsContract.COLUMNS }
            ?.takeIf { it.isNotEmpty() } ?: AccountsContract.COLUMNS
        val cursor = MatrixCursor(columns.toTypedArray())
        accounts.forEach { account ->
            cursor.addRow(columns.map { column -> value(store, account, column) }.toTypedArray())
        }
        cursor.setNotificationUri(ctx.contentResolver, uri)
        return cursor
    }

    private fun value(store: AccountStore, account: ServerAccount, column: String): Any? =
        when (column) {
            AccountsContract.COL_ID -> account.id
            AccountsContract.COL_TYPE -> account.type.id
            AccountsContract.COL_BASE_URL -> account.baseUrl
            AccountsContract.COL_LOGIN_NAME -> account.loginName
            AccountsContract.COL_USER_ID -> account.userId
            AccountsContract.COL_DISPLAY_NAME -> account.displayName
            AccountsContract.COL_SYNC_ENABLED -> if (account.syncEnabled) 1 else 0
            AccountsContract.COL_HOST_KEY -> account.hostKey
            AccountsContract.COL_ALT_URL -> account.altUrl
            AccountsContract.COL_PREFER_ALT -> if (account.preferAlt) 1 else 0
            AccountsContract.COL_SECRET -> store.secret(account.id)
            else -> null
        }

    override fun getType(uri: Uri): String? = when (uri.pathSegments.size) {
        1 -> "vnd.android.cursor.dir/vnd.${AccountsContract.AUTHORITY}"
        2 -> "vnd.android.cursor.item/vnd.${AccountsContract.AUTHORITY}"
        else -> null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri =
        throw UnsupportedOperationException("Accounts are managed in Settings → Servers")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("Accounts are managed in Settings → Servers")

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("Accounts are managed in Settings → Servers")
}
