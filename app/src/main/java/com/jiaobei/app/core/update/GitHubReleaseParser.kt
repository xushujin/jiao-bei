package com.jiaobei.app.core.update

import java.net.URI
import org.json.JSONException
import org.json.JSONObject

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val digestRaw: String?,
) {
    /** Normalized lowercase SHA-256 from GitHub's `digest: "sha256:..."`, or null when absent/invalid. */
    val embeddedSha256: String?
        get() {
            val raw = digestRaw?.trim() ?: return null
            if (!raw.startsWith("sha256:", ignoreCase = true)) return null
            val hex = raw.substringAfter(':').trim().lowercase()
            return hex.takeIf { Sha256.isValidHex(it) }
        }

    val hasMalformedDigest: Boolean
        get() = digestRaw != null && embeddedSha256 == null
}

data class UpdateRelease(
    val tagName: String,
    val version: SemVer,
    val title: String,
    val notes: String,
    val releaseUrl: String,
    val publishedAt: String,
    val apk: ReleaseAsset,
    val checksumAsset: ReleaseAsset?,
    val embeddedSha256: String?,
)

/** Parses GitHub REST API `GET /repos/{owner}/{repo}/releases/latest` responses. */
object GitHubReleaseParser {

    fun parseRelease(json: String): UpdateRelease {
        val root = try {
            JSONObject(json)
        } catch (error: JSONException) {
            throw UpdateParseException("GitHub Release 响应不是有效 JSON")
        }

        val tagName = root.stringOrNull("tag_name")?.trim().orEmpty()
        if (tagName.isEmpty()) throw UpdateParseException("Release 缺少 tag_name")
        val version = SemVer.parse(tagName)
            ?: throw UpdateParseException("Release 标签不是 vX.Y.Z 语义化版本：$tagName")

        val assetsArray = root.optJSONArray("assets")
            ?: throw UpdateParseException("Release 缺少 assets")
        val assets = buildList {
            for (index in 0 until assetsArray.length()) {
                val item = assetsArray.optJSONObject(index) ?: continue
                val name = item.stringOrNull("name")?.trim().orEmpty()
                val url = item.stringOrNull("browser_download_url")?.trim().orEmpty()
                if (name.isEmpty() || url.isEmpty()) continue
                add(
                    ReleaseAsset(
                        name = name,
                        downloadUrl = url,
                        sizeBytes = item.optLong("size", -1L),
                        digestRaw = item.stringOrNull("digest"),
                    ),
                )
            }
        }

        val apk = assets
            .filter { it.name.endsWith(".apk", ignoreCase = true) }
            .sortedWith(
                compareByDescending<ReleaseAsset> { it.name.startsWith("JiaoBei-", ignoreCase = true) }
                    .thenBy { it.name },
            )
            .firstOrNull()
            ?: throw UpdateParseException("Release 中没有可用的 APK 资产")
        if (!UpdateUrls.isHttps(apk.downloadUrl)) {
            throw UpdateParseException("APK 下载地址必须使用 HTTPS")
        }
        if (apk.hasMalformedDigest) {
            throw UpdateParseException("APK 资产的 digest 字段格式无效")
        }

        val checksumAsset = assets.firstOrNull {
            it.name.equals(CHECKSUM_FILE_NAME, ignoreCase = true) && UpdateUrls.isHttps(it.downloadUrl)
        }

        val releaseUrl = root.stringOrNull("html_url")?.trim()?.takeIf(UpdateUrls::isHttps)
            ?: "https://github.com/"
        return UpdateRelease(
            tagName = tagName,
            version = version,
            title = root.stringOrNull("name")?.trim().orEmpty().ifEmpty { tagName },
            notes = root.stringOrNull("body").orEmpty(),
            releaseUrl = releaseUrl,
            publishedAt = root.stringOrNull("published_at").orEmpty(),
            apk = apk,
            checksumAsset = checksumAsset,
            embeddedSha256 = apk.embeddedSha256,
        )
    }

    const val CHECKSUM_FILE_NAME: String = "SHA256SUMS.txt"

    private fun JSONObject.stringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key, "")
}

/** Parses `sha256sum` output: "<64 hex>  <filename>" or "<64 hex> *<filename>". */
object ChecksumFile {
    private val LINE = Regex("""^([0-9a-fA-F]{64})\s+\*?(.+?)\s*$""")

    fun findSha256(text: String, fileName: String): String? {
        val target = fileName.substringAfterLast('/').trim()
        for (line in text.lineSequence()) {
            val match = LINE.matchEntire(line.trim()) ?: continue
            val listed = match.groupValues[2].trim().trimStart('*').substringAfterLast('/')
            if (listed == target) return match.groupValues[1].lowercase()
        }
        return null
    }
}

object UpdateUrls {
    fun isHttps(url: String): Boolean = try {
        val uri = URI(url)
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() && uri.userInfo == null
    } catch (_: Exception) {
        false
    }
}