package com.jiaobei.app.core.update

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Sha256Test {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `matches the standard NIST abc vector`() {
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest("abc".toByteArray())
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Sha256.toHex(digest))
    }

    @Test
    fun `hashes a real file identically to sha256sum`() {
        val file = tempFolder.newFile("payload.bin")
        val bytes = ByteArray(700_001) { index -> ((index * 13 + 5) and 0xFF).toByte() }
        file.writeBytes(bytes)
        val expected = Sha256.toHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes))
        assertEquals(expected, Sha256.ofFile(file))
    }

    @Test
    fun `hex validation requires exactly 64 hex characters`() {
        assertTrue(Sha256.isValidHex("a".repeat(64)))
        assertTrue(Sha256.isValidHex("0123456789abcdefABCDEF".repeat(3).substring(0, 64)))
        assertFalse(Sha256.isValidHex("a".repeat(63)))
        assertFalse(Sha256.isValidHex("g".repeat(64)))
        assertFalse(Sha256.isValidHex(""))
    }

    @Test
    fun `empty file has the well known sha256`() {
        val file = File(tempFolder.root, "empty.bin")
        file.writeBytes(ByteArray(0))
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Sha256.ofFile(file))
    }
}