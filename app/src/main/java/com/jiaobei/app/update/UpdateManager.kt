package com.jiaobei.app.update

import android.content.Context
import com.jiaobei.app.core.update.GitHubReleaseClient
import com.jiaobei.app.core.update.SemVer
import com.jiaobei.app.core.update.UpdateCancelledException
import com.jiaobei.app.core.update.UpdateDownloader
import com.jiaobei.app.core.update.UpdateException
import com.jiaobei.app.core.update.UpdateRelease
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: SemVer, val latestVersion: SemVer) : UpdateState
    data class Available(val release: UpdateRelease, val sha256: String) : UpdateState
    data class Downloading(
        val release: UpdateRelease,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateState {
        val percent: Int?
            get() = if (totalBytes > 0L) {
                ((downloadedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            } else {
                null
            }
    }
    data class Verifying(val release: UpdateRelease) : UpdateState
    data class Ready(val release: UpdateRelease, val apkFile: File) : UpdateState
    data class Failed(val message: String, val canRetry: Boolean = false) : UpdateState
}

/**
 * In-app updater backed by GitHub Releases:
 * check latest -> resolve SHA-256 -> download with progress -> verify checksum -> verify APK -> install.
 */
class UpdateManager(
    context: Context,
    private val client: GitHubReleaseClient,
    private val currentVersion: SemVer,
    private val currentVersionCode: Long,
    private val scope: CoroutineScope,
    private val downloader: UpdateDownloader = UpdateDownloader(),
    private val apkVerifier: ApkVerifier = ApkVerifier(context),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val updateDir: File = File(context.applicationContext.cacheDir, UPDATE_DIR_NAME),
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    val sourceLabel: String get() = client.repositorySlug

    private var lastAvailable: UpdateState.Available? = null
    private var workJob: Job? = null

    fun checkForUpdate() {
        if (workJob?.isActive == true) return
        workJob = scope.launch {
            _state.value = UpdateState.Checking
            try {
                val outcome = withContext(ioDispatcher) {
                    val release = client.latestRelease()
                    if (release.version <= currentVersion) {
                        CheckOutcome.UpToDate(release.version)
                    } else {
                        CheckOutcome.Available(UpdateState.Available(release, client.resolveSha256(release)))
                    }
                }
                when (outcome) {
                    is CheckOutcome.UpToDate -> {
                        lastAvailable = null
                        _state.value = UpdateState.UpToDate(currentVersion, outcome.latest)
                    }
                    is CheckOutcome.Available -> {
                        lastAvailable = outcome.available
                        _state.value = outcome.available
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.value = UpdateState.Failed(describe(error), canRetry = false)
            }
        }
    }

    fun downloadUpdate() {
        if (workJob?.isActive == true) return
        val available = lastAvailable ?: return
        val release = available.release
        val expectedSha256 = available.sha256
        workJob = scope.launch {
            _state.value = UpdateState.Downloading(
                release = release,
                downloadedBytes = 0L,
                totalBytes = release.apk.sizeBytes.coerceAtLeast(0L),
            )
            val job = coroutineContext[Job]
            try {
                val destination = File(updateDir, release.apk.name)
                val result = withContext(ioDispatcher) {
                    downloader.download(
                        url = release.apk.downloadUrl,
                        destination = destination,
                        expectedSha256 = expectedSha256,
                        expectedTotalBytes = release.apk.sizeBytes,
                        onProgress = { downloaded, total ->
                            if (job?.isActive == true) {
                                val totalBytes = if (total > 0L) total else release.apk.sizeBytes
                                _state.value = UpdateState.Downloading(release, downloaded, totalBytes)
                            }
                        },
                        isCancelled = { job?.isActive != true },
                    )
                }
                _state.value = UpdateState.Verifying(release)
                val verification = withContext(ioDispatcher) {
                    apkVerifier.verify(
                        apkFile = result.file,
                        expectedPackage = appContext.packageName,
                        currentVersionCode = currentVersionCode,
                    )
                }
                when (verification) {
                    ApkVerification.Valid -> _state.value = UpdateState.Ready(release, result.file)
                    is ApkVerification.Invalid -> {
                        result.file.delete()
                        _state.value = UpdateState.Failed(verification.reason, canRetry = true)
                    }
                }
            } catch (cancel: CancellationException) {
                if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Verifying) {
                    _state.value = available
                }
                throw cancel
            } catch (_: UpdateCancelledException) {
                if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Verifying) {
                    _state.value = available
                }
            } catch (error: Exception) {
                _state.value = UpdateState.Failed(describe(error), canRetry = true)
            }
        }
    }

    fun cancelDownload() {
        workJob?.cancel()
        val available = lastAvailable
        if (available != null && (_state.value is UpdateState.Downloading || _state.value is UpdateState.Verifying)) {
            _state.value = available
        }
    }

    fun clearFailure() {
        if (_state.value is UpdateState.Failed) {
            _state.value = lastAvailable ?: UpdateState.Idle
        }
    }

    val isBusy: Boolean
        get() = _state.value is UpdateState.Checking ||
            _state.value is UpdateState.Downloading ||
            _state.value is UpdateState.Verifying

    private fun describe(error: Exception): String = when (error) {
        is UpdateException -> error.message ?: "更新失败，请稍后重试"
        is IOException -> "网络连接失败，请检查网络后重试"
        else -> "更新失败：${error.message ?: error.javaClass.simpleName}"
    }

    private sealed interface CheckOutcome {
        data class UpToDate(val latest: SemVer) : CheckOutcome
        data class Available(val available: UpdateState.Available) : CheckOutcome
    }

    companion object {
        const val UPDATE_DIR_NAME: String = "updates"
    }
}