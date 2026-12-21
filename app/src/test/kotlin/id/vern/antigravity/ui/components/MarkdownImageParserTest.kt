package id.vern.antigravity.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MarkdownImageParserTest {

    @Test
    fun `parseMarkdown extracts standalone and inline images cleanly`() {
        val md = """
            Here is my recommended icon:
            ![Recommended TravelHisab HQ Icon](/data/user/0/id.ikram.antigravity/files/icon.png)
            Would you like me to apply it?
        """.trimIndent()

        val elements = parseMarkdown(md)
        assertEquals(3, elements.size)
        assertEquals(MarkdownElement.Paragraph("Here is my recommended icon:"), elements[0])
        assertEquals(
            MarkdownElement.Image(
                alt = "Recommended TravelHisab HQ Icon",
                url = "/data/user/0/id.ikram.antigravity/files/icon.png"
            ),
            elements[1]
        )
        assertEquals(MarkdownElement.Paragraph("Would you like me to apply it?"), elements[2])
    }

    @Test
    fun `parseMarkdown splits inline image inside a paragraph`() {
        val md = "Before ![Preview](file:///storage/emulated/0/test.png) After"
        val elements = parseMarkdown(md)
        assertEquals(3, elements.size)
        assertEquals(MarkdownElement.Paragraph("Before"), elements[0])
        assertEquals(MarkdownElement.Image("Preview", "file:///storage/emulated/0/test.png"), elements[1])
        assertEquals(MarkdownElement.Paragraph("After"), elements[2])
    }

    @Test
    fun `resolveMarkdownImageModel maps local paths to File and keeps http urls`() {
        assertTrue(resolveMarkdownImageModel("/data/local/pic.png") is File)
        assertEquals(
            "/storage/emulated/0/pic.png",
            (resolveMarkdownImageModel("file:///storage/emulated/0/pic.png") as File).path
        )
        assertEquals("https://example.com/a.png", resolveMarkdownImageModel("https://example.com/a.png"))
    }
}
