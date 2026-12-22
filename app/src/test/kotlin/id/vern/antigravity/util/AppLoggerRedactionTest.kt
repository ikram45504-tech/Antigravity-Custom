package id.vern.antigravity.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLoggerRedactionTest {

    @Test
    fun `redacts bearer tokens`() {
        val input = "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.abc123"
        val out = AppLogger.redactSecrets(input)
        assertTrue(out.contains("Bearer [REDACTED]"))
        assertFalse(out.contains("abc123"))
    }

    @Test
    fun `redacts github token variants`() {
        val samples = listOf(
            "ghp_1234567890abcdef",
            "gho_1234567890abcdef",
            "ghu_1234567890abcdef",
            "ghs_1234567890abcdef",
            "ghr_1234567890abcdef",
            "github_pat_11ABCDEFG_0123456789abcdef"
        )
        samples.forEach { token ->
            val out = AppLogger.redactSecrets("using token $token now")
            assertEquals("using token [REDACTED] now", out)
        }
    }

    @Test
    fun `redacts google openai anthropic supabase and vercel keys`() {
        val samples = listOf(
            "ya29.a0AfH6SMC_example_oauth_token",
            "AIzaSyD1234567890abcdefGHIJKLMNO",
            "sk-1234567890abcdefGHIJ",
            "sk-proj-1234567890abcdefGHIJ",
            "sk-ant-api03-1234567890abcdef",
            "sbp_1234567890abcdef1234",
            "vcp_1234567890abcdef1234"
        )
        samples.forEach { key ->
            val out = AppLogger.redactSecrets("key=$key done")
            assertEquals("key=[REDACTED] done", out)
        }
    }

    @Test
    fun `redacts three-segment jwt tokens`() {
        val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U"
        val out = AppLogger.redactSecrets("jwt=$jwt")
        assertEquals("jwt=[REDACTED_JWT]", out)
    }

    @Test
    fun `redacts key value secrets while ignoring short benign strings`() {
        assertEquals(
            "api_key=[REDACTED]&ok=true",
            AppLogger.redactSecrets("api_key=supersecretvalue&ok=true")
        )
        assertEquals(
            "client_secret: \"[REDACTED]\"",
            AppLogger.redactSecrets("client_secret: \"my_secret_12345\"")
        )
        assertEquals(
            "cf_api_token=[REDACTED]",
            AppLogger.redactSecrets("cf_api_token=cf_live_token_value")
        )
        assertEquals(
            "password=123",
            AppLogger.redactSecrets("password=123")
        )
    }

    @Test
    fun `redacts multiline pem private keys`() {
        val input = """
            before
            -----BEGIN PRIVATE KEY-----
            MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSj
            secondlineofsecretkeydata
            -----END PRIVATE KEY-----
            after
        """.trimIndent()
        val out = AppLogger.redactSecrets(input)
        assertTrue(out.contains("[REDACTED_PRIVATE_KEY]"))
        assertFalse(out.contains("MIIEvQIBADAN"))
        assertTrue(out.contains("before"))
        assertTrue(out.contains("after"))
    }

    @Test
    fun `leaves ordinary log lines untouched`() {
        val line = "CoreServerService running on ports 45158 & 45161 (version 2.0.4)"
        assertEquals(line, AppLogger.redactSecrets(line))
    }
}
