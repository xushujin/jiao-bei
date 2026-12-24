package com.jiaobei.app.core.share

import java.io.File
import java.nio.file.Files
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultImageFileNamerTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun `file name contains Chinese prefix pattern title and readable timestamp`() {
        // 2026-12-24 02:30:15 UTC
        val millis = 1798079415000L
        assertEquals(
            "筊杯_圣杯_20261224_023015.png",
            ResultImageFileNamer.fileName("圣杯", millis, utc),
        )
        assertEquals(
            "筊杯_笑杯_20261224_023015.png",
            ResultImageFileNamer.fileName("笑杯", millis, utc),
        )
    }

    @Test
    fun `unsafe path characters are removed from pattern title`() {
        val name = ResultImageFileNamer.fileName("../圣/杯:*?", 1798079415000L, utc)
        assertTrue(name.startsWith("筊杯_圣杯_"))
        assertFalse(name.contains("/"))
        assertFalse(name.contains(":"))
        assertTrue(name.endsWith(".png"))
    }

    @Test
    fun `empty title falls back to generic pattern label`() {
        assertEquals(
            "筊杯_卦象_20261224_023015.png",
            ResultImageFileNamer.fileName("   ", 1798079415000L, utc),
        )
    }

    @Test
    fun `unique file appends numeric suffix instead of overwriting`() {
        val dir = Files.createTempDirectory("jiaobei-names").toFile()
        try {
            val first = ResultImageFileNamer.uniqueFile(dir, "圣杯", 1798079415000L, utc)
            assertTrue(first.createNewFile())
            val second = ResultImageFileNamer.uniqueFile(dir, "圣杯", 1798079415000L, utc)
            assertEquals("筊杯_圣杯_20261224_023015_1.png", second.name)
            assertTrue(second.createNewFile())
            val third = ResultImageFileNamer.uniqueFile(dir, "圣杯", 1798079415000L, utc)
            assertEquals("筊杯_圣杯_20261224_023015_2.png", third.name)
            assertTrue(File(dir, "筊杯_圣杯_20261224_023015.png").isFile)
        } finally {
            dir.deleteRecursively()
        }
    }
}
