package com.jiaobei.app.core.update

import com.sun.net.httpserver.HttpServer
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.security.MessageDigest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Exercises the real HTTP download pipeline against a local server with a binary payload. */
class UpdateDownloaderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: HttpServer
    private lateinit var baseUrl: String
    private val payload: ByteArray = ByteArray(256 * 1024 + 137) { index -> ((index * 31 + 7) and 0xFF).toByte() }
    private val payloadSha: String = Sha256.toHex(MessageDigest.getInstance("SHA-256").digest(payload))

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/JiaoBei-1.2.0.apk") { exchange ->
            exchange.responseHeaders.add("Content-Type", "application/vnd.android.package-archive")
            exchange.sendResponseHeaders(200, payload.size.toLong())
            try {
                exchange.responseBody.use { it.write(payload) }
            } catch (_: IOException) {
                // Client cancelled early; nothing to do on the test server.
            }
        }
        server.createContext("/redirect") { exchange ->
            exchange.responseHeaders.add("Location", "/JiaoBei-1.2.0.apk")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        server.createContext("/missing") { exchange ->
            val body = "not found".toByteArray()
            exchange.sendResponseHeaders(404, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        baseUrl = "http://127.0.0.1:${server.address.port}"
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun downloader() = UpdateDownloader(allowLoopbackHttpForTests = true)

    @Test
    fun `downloads binary payload with monotonic progress and verified checksum`() {
        val destination = File(tempFolder.newFolder("updates"), "JiaoBei-1.2.0.apk")
        val progress = mutableListOf<Pair<Long, Long>>()

        val result = downloader().download(
            url = "$baseUrl/JiaoBei-1.2.0.apk",
            destination = destination,
            expectedSha256 = payloadSha,
            onProgress = { done, total -> progress += done to total },
        )

        assertEquals(payload.size.toLong(), result.bytesWritten)
        assertEquals(payloadSha, result.sha256)
        assertArrayEquals(payload, destination.readBytes())
        assertFalse(File(destination.parentFile, destination.name + ".part").exists())
        assertTrue(progress.size >= 4)
        assertEquals(0L to payload.size.toLong(), progress.first())
        assertEquals(payload.size.toLong() to payload.size.toLong(), progress.last())
        assertTrue(progress.zipWithNext().all { (previous, next) -> next.first >= previous.first })
    }

    @Test
    fun `follows relative https style redirect`() {
        val destination = File(tempFolder.newFolder("redirect"), "JiaoBei-1.2.0.apk")

        val result = downloader().download(
            url = "$baseUrl/redirect",
            destination = destination,
            expectedSha256 = payloadSha,
        )

        assertEquals(payloadSha, result.sha256)
        assertArrayEquals(payload, destination.readBytes())
    }

    @Test
    fun `checksum mismatch deletes partial and final files`() {
        val destination = File(tempFolder.newFolder("mismatch"), "JiaoBei-1.2.0.apk")

        assertThrows(ChecksumMismatchException::class.java) {
            downloader().download(
                url = "$baseUrl/JiaoBei-1.2.0.apk",
                destination = destination,
                expectedSha256 = "0".repeat(64),
            )
        }

        assertFalse(destination.exists())
        assertFalse(File(destination.parentFile, destination.name + ".part").exists())
    }

    @Test
    fun `cancellation leaves no partial files`() {
        val destination = File(tempFolder.newFolder("cancel"), "JiaoBei-1.2.0.apk")

        assertThrows(UpdateCancelledException::class.java) {
            downloader().download(
                url = "$baseUrl/JiaoBei-1.2.0.apk",
                destination = destination,
                expectedSha256 = payloadSha,
                isCancelled = { true },
            )
        }

        assertFalse(destination.exists())
        assertFalse(File(destination.parentFile, destination.name + ".part").exists())
    }

    @Test
    fun `http errors are surfaced with status code`() {
        val destination = File(tempFolder.newFolder("missing"), "JiaoBei-1.2.0.apk")
        val error = assertThrows(HttpStatusException::class.java) {
            downloader().download(
                url = "$baseUrl/missing",
                destination = destination,
                expectedSha256 = payloadSha,
            )
        }
        assertEquals(404, error.statusCode)
        assertFalse(destination.exists())
    }

    @Test
    fun `production downloader refuses plain http urls`() {
        val destination = File(tempFolder.newFolder("https"), "JiaoBei-1.2.0.apk")
        val error = assertThrows(UpdateException::class.java) {
            UpdateDownloader().download(
                url = "$baseUrl/JiaoBei-1.2.0.apk",
                destination = destination,
                expectedSha256 = payloadSha,
            )
        }
        assertTrue(error.message.orEmpty().contains("HTTPS"))
        assertFalse(destination.exists())
    }

    @Test
    fun `invalid expected checksum is rejected before network access`() {
        val destination = File(tempFolder.newFolder("badsha"), "JiaoBei-1.2.0.apk")
        assertThrows(UpdateException::class.java) {
            downloader().download(
                url = "$baseUrl/JiaoBei-1.2.0.apk",
                destination = destination,
                expectedSha256 = "not-a-sha256",
            )
        }
        assertFalse(destination.exists())
    }
}