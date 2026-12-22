package com.jiaobei.app.core.update

/** Turns GitHub release notes (a small Markdown subset) into compact plain text for the UI. */
object ReleaseNotesFormatter {
    fun plain(notes: String, maxChars: Int = 360): String {
        if (maxChars <= 0) return ""
        val cleaned = notes.lineSequence()
            .map { line ->
                line.trim()
                    .trimStart('#')
                    .trim()
                    .trimStart('-', '*', ' ')
                    .trim()
                    .replace("**", "")
            }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        return if (cleaned.length <= maxChars) cleaned else cleaned.take(maxChars).trimEnd() + "…"
    }
}