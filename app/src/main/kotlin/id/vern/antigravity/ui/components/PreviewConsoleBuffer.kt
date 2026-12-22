package id.vern.antigravity.ui.components

import id.vern.antigravity.util.AppLogger

enum class PreviewConsoleLevel(val label: String) {
    ERROR("ERR"),
    HTTP("HTTP"),
    WARN("WARN"),
    INFO("LOG")
}

data class PreviewConsoleEntry(
    val level: PreviewConsoleLevel,
    val message: String,
    val source: String? = null,
    val lineNumber: Int? = null,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun isError(): Boolean = level == PreviewConsoleLevel.ERROR || level == PreviewConsoleLevel.HTTP

    fun formattedLocation(): String? {
        val cleanSource = source?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return if (lineNumber != null && lineNumber > 0) {
            "$cleanSource:$lineNumber"
        } else {
            cleanSource
        }
    }

    fun formatLine(): String {
        val loc = formattedLocation()
        val body = AppLogger.redactSecrets(message.trim())
        return if (loc != null) {
            "[${level.label}] $body ($loc)"
        } else {
            "[${level.label}] $body"
        }
    }
}

/**
 * Bounded FIFO ring buffer for localhost WebView console messages and HTTP/subresource errors.
 * Pure Kotlin so it can be unit-tested on the JVM without Android framework dependencies.
 */
class PreviewConsoleBuffer(private val maxEntries: Int = 80) {
    private val entries = ArrayDeque<PreviewConsoleEntry>()

    @Synchronized
    fun record(entry: PreviewConsoleEntry) {
        if (entry.message.isBlank()) return
        if (maxEntries <= 0) return
        val sanitized = entry.copy(message = AppLogger.redactSecrets(entry.message))
        while (entries.size >= maxEntries) {
            entries.removeFirst()
        }
        entries.addLast(sanitized)
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    @Synchronized
    fun snapshot(): List<PreviewConsoleEntry> = entries.toList()

    @Synchronized
    fun errorCount(): Int = entries.count { it.isError() }

    @Synchronized
    fun warnCount(): Int = entries.count { it.level == PreviewConsoleLevel.WARN }

    @Synchronized
    fun size(): Int = entries.size

    @Synchronized
    fun formatForAgent(url: String, maxLines: Int = 20): String {
        val current = entries.toList()
        if (current.isEmpty()) return ""
        val prioritized = current.filter { it.isError() || it.level == PreviewConsoleLevel.WARN }
            .ifEmpty { current }
        val selected = prioritized.takeLast(maxLines.coerceAtLeast(1))
        val body = selected.joinToString("\n") { it.formatLine() }
        return buildString {
            append("Please diagnose and fix these runtime issues from the localhost preview at `")
            append(url.trim())
            append("`:\n\n```text\n")
            append(body)
            append("\n```")
        }
    }
}
