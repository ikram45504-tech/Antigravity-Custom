package id.vern.antigravity.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewConsoleBufferTest {

    @Test
    fun `evicts oldest entries when exceeding maxEntries`() {
        val buffer = PreviewConsoleBuffer(maxEntries = 3)
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.INFO, "msg1"))
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.WARN, "msg2"))
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.ERROR, "msg3"))
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.HTTP, "msg4"))

        val snap = buffer.snapshot()
        assertEquals(3, snap.size)
        assertEquals(listOf("msg2", "msg3", "msg4"), snap.map { it.message })
    }

    @Test
    fun `counts errors http errors and warnings accurately`() {
        val buffer = PreviewConsoleBuffer()
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.INFO, "loaded"))
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.WARN, "deprecated api"))
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.ERROR, "TypeError: boom"))
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.HTTP, "404 /missing.js"))

        assertEquals(2, buffer.errorCount())
        assertEquals(1, buffer.warnCount())
        assertEquals(4, buffer.size())

        buffer.clear()
        assertEquals(0, buffer.size())
        assertEquals(0, buffer.errorCount())
        assertEquals(0, buffer.warnCount())
    }

    @Test
    fun `formatForAgent prioritizes errors and warnings and includes location`() {
        val buffer = PreviewConsoleBuffer()
        buffer.record(PreviewConsoleEntry(PreviewConsoleLevel.INFO, "app booted"))
        buffer.record(
            PreviewConsoleEntry(
                level = PreviewConsoleLevel.ERROR,
                message = "Uncaught ReferenceError: foo is not defined",
                source = "http://127.0.0.1:5173/src/main.js",
                lineNumber = 42
            )
        )
        buffer.record(
            PreviewConsoleEntry(
                level = PreviewConsoleLevel.HTTP,
                message = "HTTP 404 Not Found",
                source = "http://127.0.0.1:5173/favicon.ico"
            )
        )

        val prompt = buffer.formatForAgent("http://127.0.0.1:5173")
        assertTrue(prompt.contains("http://127.0.0.1:5173"))
        assertTrue(prompt.contains("[ERR] Uncaught ReferenceError: foo is not defined (http://127.0.0.1:5173/src/main.js:42)"))
        assertTrue(prompt.contains("[HTTP] HTTP 404 Not Found (http://127.0.0.1:5173/favicon.ico)"))
        assertFalse(prompt.contains("app booted"))
    }

    @Test
    fun `redacts secrets in recorded console output and agent prompt`() {
        val buffer = PreviewConsoleBuffer()
        buffer.record(
            PreviewConsoleEntry(
                level = PreviewConsoleLevel.ERROR,
                message = "Auth failed with Bearer secret_token_12345 and key ghp_1234567890abcdef"
            )
        )

        val stored = buffer.snapshot().single().message
        assertFalse(stored.contains("secret_token_12345"))
        assertFalse(stored.contains("ghp_1234567890abcdef"))
        assertTrue(stored.contains("[REDACTED]"))

        val prompt = buffer.formatForAgent("http://127.0.0.1:3000")
        assertFalse(prompt.contains("secret_token_12345"))
        assertFalse(prompt.contains("ghp_1234567890abcdef"))
    }

    @Test
    fun `returns empty prompt when buffer is empty`() {
        assertEquals("", PreviewConsoleBuffer().formatForAgent("http://127.0.0.1:3000"))
    }
}
