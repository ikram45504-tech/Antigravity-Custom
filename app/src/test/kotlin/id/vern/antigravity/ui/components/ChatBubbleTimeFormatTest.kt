package id.vern.antigravity.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class ChatBubbleTimeFormatTest {

    @Test
    fun `formatMessageEndTime formats 12h and 24h cleanly`() {
        val utc = TimeZone.getTimeZone("UTC")
        // 2026-12-07T07:57:00Z
        val sampleMs = 1796630220000L

        assertEquals("07:57", formatMessageEndTime(sampleMs, is24Hour = true, locale = Locale.US, timeZone = utc))
        assertEquals("7:57 AM", formatMessageEndTime(sampleMs, is24Hour = false, locale = Locale.US, timeZone = utc))
        assertEquals("", formatMessageEndTime(0L, is24Hour = false, locale = Locale.US, timeZone = utc))
    }
}
