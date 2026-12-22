package com.jiaobei.app.core.update

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.nio.charset.StandardCharsets

fun interface TextFetcher {
    fun fetch(url: String): String
}

/** Small HTTP GET helper built on HttpURLConnection; only HTTPS (or explicit test loopback) is allowed. */
internal object HttpSupport {
    const val USER_AGENT: String = "JiaoBei-Android-Updater"

    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    private val LOOPBACK_HOSTS = setOf("127.0.0.1", "localhost", "::1", "[::1]")

    fun validateUrl(url: String, allowLoopbackHttp: Boolean = false): URI {
        val uri = try {
            URI(url)
        } catch (error: Exception) {
            throw UpdateException("更新地址格式无效", error)
        }
        val scheme = uri.scheme?.lowercase()
        val host = uri.host
        val schemeAllowed = scheme == "https" ||
            (allowLoopbackHttp && scheme == "http" && host in LOOPBACK_HOSTS)
        if (!schemeAllowed || host.isNullOrBlank() || uri.userInfo != null) {
            throw UpdateException("更新地址必须使用 HTTPS")
        }
        return uri
    }

    fun openFollowingRedirects(
        url: String,
        accept: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        extraHeaders: Map<String, String> = emptyMap(),
        maxRedirects: Int = 5,
        allowLoopbackHttp: Boolean = false,
    ): HttpURLConnection {
        var current = validateUrl(url, allowLoopbackHttp)
        var redirects = 0
        while (true) {
            val connection = try {
                current.toURL().openConnection() as HttpURLConnection
            } catch (error: Exception) {
                throw UpdateHttpException("无法创建网络连接：${error.message ?: error.javaClass.simpleName}", error)
            }
            connection.instanceFollowRedirects = false
            connection.requestMethod = "GET"
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.useCaches = false
            connection.setRequestProperty("Accept", accept)
            connection.setRequestProperty("User-Agent", USER_AGENT)
            for ((name, value) in extraHeaders) connection.setRequestProperty(name, value)

            val code = try {
                connection.responseCode
            } catch (error: IOException) {
                connection.disconnect()
                throw UpdateHttpException("网络连接失败：${error.message ?: error.javaClass.simpleName}", error)
            }

            if (code in REDIRECT_CODES) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                redirects += 1
                if (location.isNullOrBlank()) throw UpdateHttpException("服务器返回重定向但缺少 Location")
                if (redirects > maxRedirects) throw UpdateHttpException("更新地址重定向次数过多")
                current = try {
                    current.resolve(location.trim())
                } catch (error: Exception) {
                    throw UpdateHttpException("重定向地址无效", error)
                }
                validateUrl(current.toString(), allowLoopbackHttp)
                continue
            }
            return connection
        }
    }

    fun readUtf8(input: InputStream, limitBytes: Int = Int.MAX_VALUE): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            val allowed = minOf(read, limitBytes - total)
            if (allowed > 0) {
                output.write(buffer, 0, allowed)
                total += allowed
            }
            if (total >= limitBytes) break
        }
        return String(output.toByteArray(), StandardCharsets.UTF_8)
    }

    fun errorBody(connection: HttpURLConnection): String? = try {
        connection.errorStream?.use { readUtf8(it, limitBytes = 32 * 1024) }
    } catch (_: IOException) {
        null
    }
}

class UrlConnectionTextFetcher(
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 20_000,
    private val extraHeaders: Map<String, String> = emptyMap(),
    private val allowLoopbackHttpForTests: Boolean = false,
) : TextFetcher {
    override fun fetch(url: String): String {
        val connection = HttpSupport.openFollowingRedirects(
            url = url,
            accept = "application/json, text/plain, */*",
            connectTimeoutMs = connectTimeoutMs,
            readTimeoutMs = readTimeoutMs,
            extraHeaders = extraHeaders,
            allowLoopbackHttp = allowLoopbackHttpForTests,
        )
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val body = HttpSupport.errorBody(connection)
                throw HttpStatusException(code, body, "HTTP $code")
            }
            return connection.inputStream.use { HttpSupport.readUtf8(it) }
        } catch (error: UpdateException) {
            throw error
        } catch (error: IOException) {
            throw UpdateHttpException("读取响应失败：${error.message ?: error.javaClass.simpleName}", error)
        } finally {
            connection.disconnect()
        }
    }
}

/** Resolves GitHub Releases and the SHA-256 of the release APK. */
class GitHubReleaseClient(
    private val owner: String,
    private val repo: String,
    private val fetcher: TextFetcher = defaultFetcher(),
    private val apiBase: String = "https://api.github.com",
) {
    val repositorySlug: String get() = "$owner/$repo"

    val isConfigured: Boolean
        get() = owner != PLACEHOLDER_OWNER &&
            SLUG_PATTERN.matches(owner) &&
            SLUG_PATTERN.matches(repo)

    fun latestRelease(): UpdateRelease {
        if (!isConfigured) {
            throw UpdateException("尚未配置更新仓库：请在 gradle.properties 设置 jiaobei.updateRepo 后重新构建")
        }
        val url = "${apiBase.trimEnd('/')}/repos/$owner/$repo/releases/latest"
        val body = try {
            fetcher.fetch(url)
        } catch (error: HttpStatusException) {
            throw mapStatus(error, "检查更新")
        }
        return GitHubReleaseParser.parseRelease(body)
    }

    fun resolveSha256(release: UpdateRelease): String {
        release.embeddedSha256?.let { return it }
        val checksumAsset = release.checksumAsset
            ?: throw UpdateException("更新包缺少 SHA-256 校验信息，已拒绝更新")
        val text = try {
            fetcher.fetch(checksumAsset.downloadUrl)
        } catch (error: HttpStatusException) {
            throw mapStatus(error, "下载校验文件")
        }
        return ChecksumFile.findSha256(text, release.apk.name)
            ?: throw UpdateException("SHA256SUMS.txt 中没有 ${release.apk.name} 的校验值")
    }

    private fun mapStatus(error: HttpStatusException, action: String): UpdateException = when (error.statusCode) {
        404 -> UpdateException("未找到已发布的 Release，请确认更新仓库地址且已发布首个版本", error)
        403, 429 -> UpdateException("GitHub API 访问受限（HTTP ${error.statusCode}），请稍后再试", error)
        else -> UpdateException("${action}失败（HTTP ${error.statusCode}）", error)
    }

    companion object {
        const val PLACEHOLDER_OWNER: String = "your-github-owner"
        private val SLUG_PATTERN = Regex("^[A-Za-z0-9_.-]+$")
        private val API_HEADERS = mapOf(
            "Accept" to "application/vnd.github+json",
            "X-GitHub-Api-Version" to "2022-11-28",
        )

        private fun defaultFetcher(): TextFetcher {
            val base = UrlConnectionTextFetcher(extraHeaders = API_HEADERS)
            return TextFetcher { url ->
                if (url.startsWith("https://api.github.com/")) {
                    base.fetch(url)
                } else {
                    UrlConnectionTextFetcher().fetch(url)
                }
            }
        }
    }
}