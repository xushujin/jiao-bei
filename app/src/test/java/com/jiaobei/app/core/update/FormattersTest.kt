package com.jiaobei.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FormattersTest {

    @Test
    fun releaseNotes_stripsMarkdownMarkersAndKeepsLines() {
        val notes = """
            ## 更新内容
            - 新增四套民俗配色
            - 修复更新进度显示

            **校验**：SHA-256
        """.trimIndent()
        val plain = ReleaseNotesFormatter.plain(notes, maxChars = 200)

        assertEquals("更新内容\n新增四套民俗配色\n修复更新进度显示\n校验：SHA-256", plain)
    }

    @Test
    fun releaseNotes_truncatesWithEllipsisAtLimit() {
        val notes = "第一行内容\n第二行内容很长很长"
        val plain = ReleaseNotesFormatter.plain(notes, maxChars = 8)

        assertEquals(9, plain.length)
        assertEquals("第一行内容\n第二…", plain)
        assertFalse(plain.contains("很长"))
    }

    @Test
    fun releaseNotes_handlesEmptyNotesAndNonPositiveLimit() {
        assertEquals("", ReleaseNotesFormatter.plain("", 100))
        assertEquals("", ReleaseNotesFormatter.plain("内容", 0))
        assertEquals("", ReleaseNotesFormatter.plain("内容", -5))
    }

    @Test
    fun byteSize_formatsBoundaries() {
        assertEquals("0 B", ByteSizeFormatter.format(0))
        assertEquals("大小未知", ByteSizeFormatter.format(-1))
        assertEquals("512 B", ByteSizeFormatter.format(512))
        assertEquals("1.0 KB", ByteSizeFormatter.format(1024))
        assertEquals("1.5 KB", ByteSizeFormatter.format(1536))
        assertEquals("1.00 MB", ByteSizeFormatter.format(1024L * 1024L))
        assertEquals("2.50 MB", ByteSizeFormatter.format(2_621_440))
    }

    @Test
    fun shortSha_shortensOnlyLongDigests() {
        val sha = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        assertEquals("0123456789…abcdef", ByteSizeFormatter.shortSha(sha))
        assertEquals("abc123", ByteSizeFormatter.shortSha("abc123"))
        assertEquals("short", ByteSizeFormatter.shortSha("  short  "))
    }
}