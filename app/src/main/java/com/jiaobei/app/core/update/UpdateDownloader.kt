package com.jiaobei.app.core.update

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

/**
 * Streams a release APK to disk with progress callbacks and mandatory SHA-256 verification.
 * A file only appears at [destination] after size and checksum checks pass.
 */
class UpdateDownloader(
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
    private val allowLoopbackHttpForTests: Boolean = false,
) {
    data class DownloadResult(
        val file: File,
        val bytesWritten: Long,
        val sha256: String,
    )

    fun download(
        url: String,
        destination: File,
        expectedSha256: String,
        expectedTotalBytes: Long = -1L,
        onProgress: (downloaded: Long, totalBytes: Long) -> Unit = { _, _ -> },
        isCancelled: () -> Boolean = { false },
    ): DownloadResult {
        val expected = expectedSha256.trim().lowercase()
        if (!Sha256.isValidHex(expected)) {
            throw UpdateException("更新包校验值格式无效，已拒绝下载")
        }
        val connection = HttpSupport.openFollowingRedirects(
            url = url,
            accept = "application/vnd.android.package-archive, application/octet-stream, */*",
            connectTimeoutMs = connectTimeoutMs,
            readTimeoutMs = readTimeoutMs,
            allowLoopbackHttp = allowLoopbackHttpForTests,
        )
        val parent = destination.parentFile
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            connection.disconnect()
            throw UpdateException("无法创建更新缓存目录")
        }
        val part = File(parent, destination.name + ".part")
        if (part.exists()) part.delete()

        try {
            val status = connection.responseCode
            if (status != HttpURLConnectionStatus.OK) {
                val body = HttpSupport.errorBody(connection)
                throw HttpStatusException(status, body, "下载更新包失败（HTTP $status）")
            }
            val declaredLength = connection.contentLengthLong
            val totalBytes = when {
                declaredLength > 0L -> declaredLength
                expectedTotalBytes > 0L -> expectedTotalBytes
                else -> -1L
            }
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            var downloaded = 0L
            var lastReported = 0L
            val reportStep = if (totalBytes > 0L) maxOf(64L * 1024L, totalBytes / 100L) else 64L * 1024L

            onProgress(0L, totalBytes)
            FileOutputStream(part).use { output ->
                connection.inputStream.use { input ->
                    while (true) {
                        if (isCancelled()) throw UpdateCancelledException()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastReported >= reportStep) {
                            lastReported = downloaded
                            onProgress(downloaded, totalBytes)
                        }
                    }
                }
                output.flush()
            }
            onProgress(downloaded, totalBytes)

            if (declaredLength > 0L && downloaded != declaredLength) {
                throw UpdateException("下载不完整：预期 $declaredLength 字节，实际 $downloaded 字节")
            }
            val actual = Sha256.toHex(digest.digest())
            if (actual != expected) {
                throw ChecksumMismatchException("更新包 SHA-256 校验失败，已删除下载文件")
            }
            if (destination.exists()) destination.delete()
            if (!part.renameTo(destination)) {
                part.copyTo(destination, overwrite = true)
                part.delete()
            }
            return DownloadResult(file = destination, bytesWritten = downloaded, sha256 = actual)
        } catch (error: Throwable) {
            if (part.exists()) part.delete()
            throw when (error) {
                is UpdateException -> error
                is IOException -> UpdateHttpException("下载中断：${error.message ?: error.javaClass.simpleName}", error)
                else -> error
            }
        } finally {
            connection.disconnect()
        }
    }

    private object HttpURLConnectionStatus {
        const val OK: Int = 200
    }
}