package com.jiaobei.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubReleaseParserTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource("fixtures/$name")) { "missing fixture $name" }.readText()

    @Test
    fun `parses GitHub release with embedded digest and prefers JiaoBei apk`() {
        val release = GitHubReleaseParser.parseRelease(fixture("github_release_latest.json"))

        assertEquals("v1.2.0", release.tagName)
        assertEquals(SemVer(1, 2, 0), release.version)
        assertEquals("JiaoBei v1.2.0", release.title)
        assertTrue(release.notes.contains("更新内容"))
        assertEquals("https://github.com/hatim/JiaoBei/releases/tag/v1.2.0", release.releaseUrl)
        assertEquals("2026-12-20T08:01:00Z", release.publishedAt)
        assertEquals("JiaoBei-1.2.0.apk", release.apk.name)
        assertEquals(12345678L, release.apk.sizeBytes)
        assertEquals("a".repeat(64), release.embeddedSha256)
        assertEquals("https://github.com/hatim/JiaoBei/releases/download/v1.2.0/JiaoBei-1.2.0.apk", release.apk.downloadUrl)
        assertNotNull(release.checksumAsset)
        assertEquals("SHA256SUMS.txt", release.checksumAsset?.name)
    }

    @Test
    fun `checksum asset is captured when digest field is absent`() {
        val release = GitHubReleaseParser.parseRelease(fixture("github_release_checksum_only.json"))

        assertNull(release.embeddedSha256)
        assertEquals("JiaoBei-1.2.0.apk", release.apk.name)
        assertEquals("SHA256SUMS.txt", release.checksumAsset?.name)
    }

    @Test
    fun `director style digest is normalized and blank name falls back to tag`() {
        val release = GitHubReleaseParser.parseRelease(fixture("github_release_upper_digest.json"))

        assertEquals("v1.2.0", release.title)
        assertEquals("b".repeat(64), release.embeddedSha256)
    }

    @Test
    fun `malformed digest is rejected instead of silently skipping verification`() {
        val error = assertThrows(UpdateParseException::class.java) {
            GitHubReleaseParser.parseRelease(fixture("github_release_bad_digest.json"))
        }
        assertTrue(error.message.orEmpty().contains("digest"))
    }

    @Test
    fun `release without apk is rejected`() {
        val error = assertThrows(UpdateParseException::class.java) {
            GitHubReleaseParser.parseRelease(fixture("github_release_no_apk.json"))
        }
        assertTrue(error.message.orEmpty().contains("APK"))
    }

    @Test
    fun `non https apk url is rejected`() {
        val error = assertThrows(UpdateParseException::class.java) {
            GitHubReleaseParser.parseRelease(fixture("github_release_insecure_apk.json"))
        }
        assertTrue(error.message.orEmpty().contains("HTTPS"))
    }

    @Test
    fun `invalid json and bad tag are rejected`() {
        assertThrows(UpdateParseException::class.java) { GitHubReleaseParser.parseRelease("{not json") }
        val badTag = """{"tag_name":"nightly","assets":[]}"""
        val error = assertThrows(UpdateParseException::class.java) { GitHubReleaseParser.parseRelease(badTag) }
        assertTrue(error.message.orEmpty().contains("语义化版本"))
    }

    @Test
    fun `checksum file finds the matching asset with binary and path markers`() {
        val text = fixture("SHA256SUMS.txt")
        assertEquals("b".repeat(64), ChecksumFile.findSha256(text, "JiaoBei-1.2.0.apk"))
        assertEquals("c".repeat(64), ChecksumFile.findSha256(text, "JiaoBei-1.2.0.aab"))
        assertNull(ChecksumFile.findSha256(text, "other.apk"))
    }

    @Test
    fun `checksum parser handles crlf dot slash and star markers`() {
        val hash = "d".repeat(64)
        val text = "noise\r\n$hash *./dist/JiaoBei-1.3.0.apk\r\n$hash  other.apk\r\n"
        assertEquals(hash, ChecksumFile.findSha256(text, "JiaoBei-1.3.0.apk"))
        assertNull(ChecksumFile.findSha256("garbage", "JiaoBei-1.3.0.apk"))
    }

    @Test
    fun `only https release links survive`() {
        assertTrue(UpdateUrls.isHttps("https://github.com/a/b/releases"))
        assertTrue(!UpdateUrls.isHttps("http://github.com/a/b"))
        assertTrue(!UpdateUrls.isHttps("https://user:pass@github.com/a/b"))
        assertTrue(!UpdateUrls.isHttps("not a url"))
        assertTrue(!UpdateUrls.isHttps("file:///tmp/x.apk"))
    }
}