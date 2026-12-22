package com.jiaobei.app.core.update

import java.util.Locale

/** Deterministic byte-count and digest labels used by the updater UI. */
object ByteSizeFormatter {
    fun format(bytes: Long): String {
        if (bytes <= 0L) return if (bytes == 0L) "0 B" else "大小未知"
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> String.format(Locale.US, "%.2f MB", bytes / mb)
        }
    }

    fun shortSha(sha256: String): String {
        val normalized = sha256.trim()
        if (normalized.length <= 18) return normalized
        return "${normalized.take(10)}…${normalized.takeLast(6)}"
    }
}