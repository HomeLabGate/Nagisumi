// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.web

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse
import java.io.File

/** Owns one private session; the engine runtime itself is process-wide. */
internal class BrowserTab(runtime: GeckoRuntime) {
    var location by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var canGoBack by mutableStateOf(false)
        private set
    var canGoForward by mutableStateOf(false)
        private set
    var dismissedPage by mutableStateOf(false)
        private set
    @get:StringRes
    var message by mutableStateOf<Int?>(null)
        private set
    private var retryUrl: String? = null
    private var closed = false

    val session = GeckoSession(GeckoSessionSettings.Builder().usePrivateMode(true).build())

    init {
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest,
            ): GeckoResult<AllowOrDeny>? {
                val popup = request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW
                val allowed = allowedHttps(request.uri) || request.uri == "about:blank"
                if (!allowed || popup) {
                    message = if (popup) R.string.web_popup else R.string.web_blocked
                    loading = false
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                return null
            }

            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean,
            ) {
                if (url != null && allowedHttps(url)) location = url
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                this@BrowserTab.canGoBack = canGoBack
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                this@BrowserTab.canGoForward = canGoForward
            }

            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError,
            ): GeckoResult<String>? {
                retryUrl = uri?.takeIf(::allowedHttps)
                message = if (error.category in setOf(
                        WebRequestError.ERROR_CATEGORY_SECURITY,
                        WebRequestError.ERROR_CATEGORY_SAFEBROWSING,
                    )
                ) R.string.web_security else R.string.web_failed
                dismissedPage = true
                loading = false
                // Do not render an exception page or permit a failed-certificate override.
                return null
            }
        }
        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                if (!allowedHttps(url)) return
                loading = true
                dismissedPage = false
                message = null
                retryUrl = url
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                loading = false
                if (!success && message == null && retryUrl != null) {
                    message = R.string.web_failed
                    dismissedPage = true
                }
            }
        }
        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                // Never hand the engine response, cookies, or request headers to another app.
                runCatching { response.body?.close() }
                loading = false
                message = R.string.web_download
            }

            override fun onCrash(session: GeckoSession) = onEngineLost()
            override fun onKill(session: GeckoSession) = onEngineLost()
        }
        session.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission,
            ): GeckoResult<Int> = GeckoResult.fromValue(
                GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY,
            )
        }
        session.open(runtime)
    }

    fun navigate(url: String) {
        if (!allowedHttps(url) || !session.isOpen || closed) return
        retryUrl = url
        message = null
        loading = true
        session.loadUri(url)
    }

    fun back() {
        if (canGoBack && session.isOpen) {
            message = null
            dismissedPage = false
            session.goBack()
        }
    }

    fun forward() {
        if (canGoForward && session.isOpen) {
            message = null
            dismissedPage = false
            session.goForward()
        }
    }

    fun stopOrReload() {
        if (loading) {
            session.stop()
            loading = false
        } else if (dismissedPage) {
            retryUrl?.let(::navigate)
        } else if (session.isOpen && location != null) {
            session.reload()
        }
    }

    fun close() {
        closed = true
        session.navigationDelegate = null
        session.progressDelegate = null
        session.contentDelegate = null
        session.permissionDelegate = null
        if (session.isOpen) session.close()
    }

    private fun onEngineLost() {
        loading = false
        dismissedPage = true
        message = R.string.web_engine_error
    }
}

private var processRuntime: GeckoRuntime? = null

/** Call from the main thread. The fixed file is private to this app and not a user setting. */
internal suspend fun openBrowserTab(context: Context): BrowserTab {
    val application = context.applicationContext
    val runtime = processRuntime ?: run {
        val config = withContext(Dispatchers.IO) {
            File(application.noBackupFilesDir, "engine-config.yaml").apply {
                writeText(
                    """
                    prefs:
                      security.webauth.webauthn: false
                      datareporting.healthreport.uploadEnabled: false
                      toolkit.telemetry.enabled: false
                    """.trimIndent() + "\n",
                )
            }
        }
        // LaunchedEffects can overlap recreation; recheck on the main thread after I/O.
        processRuntime ?: GeckoRuntime.create(
            application,
            GeckoRuntimeSettings.Builder()
                .configFilePath(config.absolutePath)
                .allowInsecureConnections(GeckoRuntimeSettings.HTTPS_ONLY)
                .setLnaEnabled(true)
                .setLnaBlocking(true)
                .aboutConfigEnabled(false)
                .extensionsWebAPIEnabled(false)
                .remoteDebuggingEnabled(false)
                .build(),
        ).also { processRuntime = it }
    }
    return BrowserTab(runtime)
}
