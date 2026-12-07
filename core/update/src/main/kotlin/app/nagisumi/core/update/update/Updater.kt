// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.update.update

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import app.nagisumi.core.common.Outcome
import app.nagisumi.core.update.R
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

/** Checks all three identities supplied by the catalog before Android sees an APK. */
class ApkVerifier(context: Context) {
    private val context = context.applicationContext

    fun verify(
        file: File,
        expectedPackage: String,
        expectedSha256: String,
        expectedCertSha256: String,
    ): Outcome<Unit> {
        if (!file.isFile) return failure(R.string.update_file_unreadable)
        val actualSha256 = try {
            sha256(file)
        } catch (error: IOException) {
            return Outcome.Err(error, context.getString(R.string.update_file_unreadable))
        } catch (error: SecurityException) {
            return Outcome.Err(error, context.getString(R.string.update_file_unreadable))
        }
        if (!digestsEqual(actualSha256, expectedSha256)) {
            return failure(R.string.update_sha_mismatch)
        }
        val flags = PackageManager.PackageInfoFlags.of(
            PackageManager.GET_SIGNING_CERTIFICATES.toLong(),
        )
        val archive = try {
            context.packageManager.getPackageArchiveInfo(file.path, flags)
        } catch (error: RuntimeException) {
            return Outcome.Err(error, context.getString(R.string.update_invalid_apk))
        } ?: return failure(R.string.update_invalid_apk)
        val actualPackage = archive.packageName
        if (actualPackage.isNullOrBlank()) return failure(R.string.update_invalid_apk)
        if (actualPackage != expectedPackage) {
            val message = context.getString(
                R.string.update_package_mismatch,
                actualPackage,
                expectedPackage,
            )
            return Outcome.Err(IOException(message), message)
        }
        // A single catalog digest describes exactly one signer; do not accept extra signers.
        val signer = archive.signingInfo?.apkContentsSigners?.singleOrNull()
            ?: return failure(R.string.update_certificate_mismatch)
        val actualCertSha256 = sha256(signer.toByteArray())
        if (!digestsEqual(actualCertSha256, expectedCertSha256)) {
            return failure(R.string.update_certificate_mismatch)
        }
        return Outcome.Ok(Unit)
    }

    private fun failure(resource: Int): Outcome.Err {
        val message = context.getString(resource)
        return Outcome.Err(IOException(message), message)
    }

    companion object {
        internal fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(COPY_BUFFER)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count > 0) digest.update(buffer, 0, count)
                }
            }
            return digest.digest().hex()
        }

        internal fun sha256(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).hex()

        private fun ByteArray.hex(): String = joinToString("") { byte ->
            "%02x".format(Locale.ROOT, byte.toInt() and 0xff)
        }

        private fun digestsEqual(actual: String, expected: String): Boolean =
            actual.equals(normalizeDigest(expected), ignoreCase = true)

        private fun normalizeDigest(value: String): String {
            val normalized = value.replace(":", "").replace(" ", "")
            if (normalized.length != SHA256_HEX_LENGTH) return ""
            return if (normalized.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                normalized
            } else {
                ""
            }
        }
    }
}

sealed interface InstallState {
    data object Preparing : InstallState
    data class Writing(val doneBytes: Long, val totalBytes: Long) : InstallState
    data object Committing : InstallState
    data object AwaitingUserAction : InstallState
    data object Success : InstallState
    data class Failure(val message: String) : InstallState
}

/** Installs one already-verified APK, without requiring an application-global DI container. */
class SuiteInstaller(context: Context) {
    private val context = context.applicationContext

    fun install(file: File): Flow<InstallState> = callbackFlow {
        var sessionId = INVALID_SESSION_ID
        var committed = false
        val receiver = InstallResultReceiver(
            activeSessionId = { sessionId },
            onPendingUserAction = { confirmation ->
                trySend(InstallState.AwaitingUserAction)
                try {
                    confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirmation)
                } catch (error: ActivityNotFoundException) {
                    trySend(failure(PackageInstaller.STATUS_FAILURE, error.message))
                    close()
                }
            },
            onResult = { status, message ->
                sessionId = INVALID_SESSION_ID
                if (status == PackageInstaller.STATUS_SUCCESS) {
                    trySend(InstallState.Success)
                } else {
                    trySend(failure(status, message))
                }
                close()
            },
        )
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(INSTALL_RESULT_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        try {
            trySend(InstallState.Preparing)
            if (!file.isFile) throw IOException(context.getString(R.string.update_file_unreadable))
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL,
            ).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
                setPackageSource(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
            }
            // Keep the newly-created ID so a concurrent cancellation can still abandon it.
            sessionId = withContext(NonCancellable + Dispatchers.IO) {
                installer.createSession(params)
            }
            val result = Intent(INSTALL_RESULT_ACTION)
                .setPackage(context.packageName)
                .putExtra(EXTRA_SESSION_ID, sessionId)
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                result,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            withContext(Dispatchers.IO) {
                installer.openSession(sessionId).use { session ->
                    session.openWrite(APK_NAME, 0, file.length()).use { output ->
                        file.inputStream().buffered().use { input ->
                            val buffer = ByteArray(COPY_BUFFER)
                            val total = file.length()
                            var done = 0L
                            var lastEmit = 0L
                            trySend(InstallState.Writing(0, total))
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                done += count
                                if (done - lastEmit >= PROGRESS_INTERVAL) {
                                    lastEmit = done
                                    trySend(InstallState.Writing(done, total))
                                }
                            }
                            trySend(InstallState.Writing(done, total))
                        }
                        session.fsync(output)
                    }
                    trySend(InstallState.Committing)
                    committed = true
                    session.commit(pending.intentSender)
                }
            }
        } catch (cancelled: CancellationException) {
            if (!committed && sessionId != INVALID_SESSION_ID) {
                context.packageManager.packageInstaller.abandonSession(sessionId)
            }
            throw cancelled
        } catch (error: Exception) {
            if (sessionId != INVALID_SESSION_ID) {
                context.packageManager.packageInstaller.abandonSession(sessionId)
            }
            sessionId = INVALID_SESSION_ID
            trySend(failure(PackageInstaller.STATUS_FAILURE, error.message))
            close()
        }
        awaitClose {
            context.unregisterReceiver(receiver)
            if (!committed && sessionId != INVALID_SESSION_ID) {
                context.packageManager.packageInstaller.abandonSession(sessionId)
            }
        }
    }

    private fun failure(status: Int, detail: String?): InstallState.Failure {
        val resource = when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED -> R.string.update_install_cancelled
            PackageInstaller.STATUS_FAILURE_CONFLICT,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE,
            -> R.string.update_install_conflict
            PackageInstaller.STATUS_FAILURE_STORAGE -> R.string.update_install_storage
            else -> R.string.update_install_failed
        }
        val message = if (resource == R.string.update_install_failed && !detail.isNullOrBlank()) {
            context.getString(R.string.update_install_failed_detail, detail)
        } else {
            context.getString(resource)
        }
        return InstallState.Failure(message)
    }
}

private class InstallResultReceiver(
    private val activeSessionId: () -> Int,
    private val onPendingUserAction: (Intent) -> Unit,
    private val onResult: (status: Int, message: String?) -> Unit,
) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val active = activeSessionId()
        val resultSession = intent.getIntExtra(EXTRA_SESSION_ID, INVALID_SESSION_ID)
        if (active != INVALID_SESSION_ID && active != resultSession) return
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE,
        )
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirmation = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            if (confirmation == null) {
                onResult(PackageInstaller.STATUS_FAILURE, null)
            } else {
                onPendingUserAction(confirmation)
            }
            return
        }
        onResult(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
    }
}

private const val INVALID_SESSION_ID = -1
private const val INSTALL_RESULT_ACTION = "app.nagisumi.core.update.action.INSTALL_RESULT"
private const val EXTRA_SESSION_ID = "app.nagisumi.core.update.extra.SESSION_ID"
private const val APK_NAME = "base.apk"
private const val SHA256_HEX_LENGTH = 64
private const val COPY_BUFFER = 64 * 1024
private const val PROGRESS_INTERVAL = 256 * 1024
