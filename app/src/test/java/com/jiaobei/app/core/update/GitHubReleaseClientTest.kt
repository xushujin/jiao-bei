package com.jiaobei.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubReleaseClientTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource("fixtures/$name")) { "missing fixture $name" }.readText()

    @Test
    fun `latest release calls the GitHub API and resolves embedded digest`() {
        val requested = mutableListOf<String>()
        val fetcher = TextFetcher { url ->
            requested += url
            fixture("github_release_latest.json")
        }
        val client = GitHubReleaseClient("hatim", "JiaoBei", fetcher)

        val release = client.latestRelease()

        assertEquals(listOf("https://api.github.com/repos/hatim/JiaoBei/releases/latest"), requested)
        assertEquals("a".repeat(64), client.resolveSha256(release))
        assertEquals("hatim/JiaoBei", client.repositorySlug)
    }

    @Test
    fun `checksum file is fetched when release has no embedded digest`() {
        val requested = mutableListOf<String>()
        val fetcher = TextFetcher { url ->
            requested += url
            if (url.endsWith("SHA256SUMS.txt")) {
                fixture("SHA256SUMS.txt")
            } else {
                fixture("github_release_checksum_only.json")
            }
        }
        val client = GitHubReleaseClient("hatim", "JiaoBei", fetcher)

        val release = client.latestRelease()
        val sha = client.resolveSha256(release)

        assertEquals("b".repeat(64), sha)
        assertEquals(2, requested.size)
        assertTrue(requested[1].endsWith("/SHA256SUMS.txt"))
    }

    @Test
    fun `missing checksum blocks update`() {
        val release = GitHubReleaseParser.parseRelease(fixture("github_release_checksum_only.json"))
            .copy(checksumAsset = null)
        val client = GitHubReleaseClient("hatim", "JiaoBei", TextFetcher { "" })

        val error = assertThrows(UpdateException::class.java) { client.resolveSha256(release) }
        assertTrue(error.message.orEmpty().contains("SHA-256"))
    }

    @Test
    fun `checksum file without the apk entry blocks update`() {
        val release = GitHubReleaseParser.parseRelease(fixture("github_release_checksum_only.json"))
        val client = GitHubReleaseClient("hatim", "JiaoBei", fetcher = TextFetcher { "not-a-checksum-file" })

        val error = assertThrows(UpdateException::class.java) { client.resolveSha256(release) }
        assertTrue(error.message.orEmpty().contains("SHA256SUMS.txt"))
    }

    @Test
    fun `placeholder repository is rejected before any network call`() {
        var calls = 0
        val client = GitHubReleaseClient(
            owner = GitHubReleaseClient.PLACEHOLDER_OWNER,
            repo = "JiaoBei",
            fetcher = TextFetcher { calls += 1; "{}" },
        )

        val error = assertThrows(UpdateException::class.java) { client.latestRelease() }
        assertTrue(error.message.orEmpty().contains("尚未配置更新仓库"))
        assertEquals(0, calls)
    }

    @Test
    fun `http status errors are mapped to actionable messages`() {
        val notFound = GitHubReleaseClient("hatim", "JiaoBei", TextFetcher { throw HttpStatusException(404, "{}", "HTTP 404") })
        assertTrue(assertThrows(UpdateException::class.java) { notFound.latestRelease() }.message.orEmpty().contains("未找到已发布的 Release"))

        val limited = GitHubReleaseClient("hatim", "JiaoBei", TextFetcher { throw HttpStatusException(403, "{}", "HTTP 403") })
        assertTrue(assertThrows(UpdateException::class.java) { limited.latestRelease() }.message.orEmpty().contains("访问受限"))

        val serverError = GitHubReleaseClient("hatim", "JiaoBei", TextFetcher { throw HttpStatusException(502, "{}", "HTTP 502") })
        assertEquals("检查更新失败（HTTP 502）", assertThrows(UpdateException::class.java) { serverError.latestRelease() }.message)
    }
}