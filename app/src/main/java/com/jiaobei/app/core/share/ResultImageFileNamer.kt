package com.jiaobei.app.core.share

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Pure naming rules for downloaded result images (unit-testable, no Android dependencies). */
object ResultImageFileNamer {
    const val PREFIX: String = "筊杯"
    const val EXTENSION: String = ".png"

    private val UNSAFE_CHARS = Regex("[^\\p{IsHan}A-Za-z0-9_-]")

    fun baseName(
        patternTitle: String,
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val safeTitle = patternTitle.trim()
            .replace(UNSAFE_CHARS, "")
            .ifEmpty { "卦象" }
        val format = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).apply {
            this.timeZone = timeZone
        }
        return "${PREFIX}_${safeTitle}_${format.format(Date(timestampMillis))}"
    }

    fun fileName(
        patternTitle: String,
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String = baseName(patternTitle, timestampMillis, timeZone) + EXTENSION

    /** Returns a non-existing file inside [directory], appending _1, _2... when needed. */
    fun uniqueFile(
        directory: File,
        patternTitle: String,
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): File {
        val base = baseName(patternTitle, timestampMillis, timeZone)
        var candidate = File(directory, base + EXTENSION)
        var index = 1
        while (candidate.exists()) {
            candidate = File(directory, "${base}_$index$EXTENSION")
            index++
        }
        return candidate
    }
}