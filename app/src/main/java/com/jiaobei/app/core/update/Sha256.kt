package com.jiaobei.app.core.update

import java.security.MessageDigest

object Sha256 {
    private const val HEX = "0123456789abcdef"
    private val HEX_PATTERN = Regex("^[0-9a-fA-F]{64}$")

    fun toHex(bytes: ByteArray): String {
        val output = CharArray(bytes.size * 2)
        for ((index, byte) in bytes.withIndex()) {
            val value = byte.toInt() and 0xFF
            output[index * 2] = HEX[value ushr 4]
            output[index * 2 + 1] = HEX[value and 0x0F]
        }
        return String(output)
    }

    fun isValidHex(value: String): Boolean = HEX_PATTERN.matches(value)

    fun ofFile(file: java.io.File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return toHex(digest.digest())
    }
}