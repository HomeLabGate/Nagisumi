// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.servers.accounts.ServerAccount
import app.nagisumi.core.servers.accounts.SharedAccountsClient
import app.nagisumi.core.servers.remote.ProbeKind
import app.nagisumi.core.servers.ui.ServersCallbacks
import app.nagisumi.core.servers.ui.ServersScreen
import app.nagisumi.player.AppContainer
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Settings → Servers: Jellyfin sign-in here is what Watch plays from. */
@Composable
internal fun PlayerServersScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val accounts by container.accounts.accounts.collectAsStateWithLifecycle()
    val callbacks = remember(container, context) {
        ServersCallbacks(
            onSetSyncEnabled = { id, enabled ->
                container.accounts.update(id) { it.copy(syncEnabled = enabled) }
            },
            onSyncNow = { null },
            onAddMusicSource = container.musicServers::addSource,
            onSignOut = { id ->
                container.library.removeAccountSources(id)
                container.servers.remove(id)
                container.library.invalidateSources()
            },
            onTestConnection = container.servers::testConnection,
            onEnsureLocalNetwork = { urls ->
                container.localNetwork.ensure(*urls.toTypedArray())
            },
            onResolveAddress = { kind, url ->
                withContext(Dispatchers.IO) { container.servers.resolveNewAddress(kind, url) }
            },
            onSaveAlternate = container.servers::setAlternate,
            onAddNextcloud = { url -> addNextcloud(container, context, url) },
            onAddMusicServer = { type, url, user, password ->
                container.localNetwork.require(url)
                container.musicServers.signIn(type, url, user, password)
            },
        )
    }
    ServersScreen(
        accounts = accounts,
        callbacks = callbacks,
        onBack = onBack,
        onBrowseNextcloud = {},
        onImportShared = { SharedAccountsClient.importInto(context, container.accounts) },
    )
}

/** Resolve the real server address before using the same base for browser login and polling. */
private suspend fun addNextcloud(
    container: AppContainer,
    context: Context,
    url: String,
): ServerAccount {
    container.localNetwork.require(url)
    val probe = withContext(Dispatchers.IO) {
        container.servers.resolveNewAddress(ProbeKind.NEXTCLOUD, url)
    }
    if (!probe.reachable) throw IOException(probe.problem ?: "Server not reachable")
    val base = if (probe.recognised) probe.canonical ?: probe.address else probe.address
    val start = try {
        withContext(Dispatchers.IO) { container.servers.loginFlow.start(base) }
    } catch (failure: app.nagisumi.core.servers.remote.HttpException) {
        throw IOException(probe.problem ?: failure.message)
    }
    context.startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse(start.loginUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    val result = withContext(Dispatchers.IO) { container.servers.loginFlow.poll(start) }
    return container.servers.addNextcloud(result, start.base)
}
