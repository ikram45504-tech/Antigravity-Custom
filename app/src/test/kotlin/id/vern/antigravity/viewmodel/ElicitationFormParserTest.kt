package id.vern.antigravity.viewmodel

import id.vern.antigravity.data.ElicitationFieldType
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElicitationFormParserTest {

    @Test
    fun `containsInteractiveSlashCommand detects grill-me even after punctuation or newline`() {
        assertTrue(containsInteractiveSlashCommand("/grill-me"))
        assertTrue(containsInteractiveSlashCommand("can't we make it like official?/grill-me"))
        assertTrue(containsInteractiveSlashCommand("/ask\n/grill-me"))
        assertTrue(containsInteractiveSlashCommand("please /plan this"))
        assertFalse(containsInteractiveSlashCommand("regular chat prompt"))
    }

    @Test
    fun `parseElicitationForm handles single select and multi select schemas`() {
        val params = JSONObject().apply {
            put("message", "Choose your setup")
            put(
                "requestedSchema",
                JSONObject().apply {
                    put("type", "object")
                    put(
                        "properties",
                        JSONObject().apply {
                            put(
                                "mode",
                                JSONObject().apply {
                                    put("type", "string")
                                    put("title", "Execution mode")
                                    put("enum", JSONArray(listOf("acp", "print")))
                                    put("enumNames", JSONArray(listOf("ACP (Recommended)", "Print")))
                                }
                            )
                            put(
                                "features",
                                JSONObject().apply {
                                    put("type", "array")
                                    put("title", "Features")
                                    put(
                                        "items",
                                        JSONObject().apply {
                                            put(
                                                "oneOf",
                                                JSONArray().apply {
                                                    put(JSONObject().put("const", "other").put("title", "Custom Other"))
                                                    put(JSONObject().put("const", "proceed").put("title", "Proceed Button"))
                                                }
                                            )
                                        }
                                    )
                                }
                            )
                        }
                    )
                    put("required", JSONArray(listOf("mode")))
                }
            )
        }

        val (msg, fields) = parseElicitationForm(params)
        assertEquals("Choose your setup", msg)
        assertEquals(2, fields.size)

        val modeField = fields.first { it.key == "mode" }
        assertEquals(ElicitationFieldType.SINGLE_SELECT, modeField.type)
        assertTrue(modeField.required)
        assertEquals("ACP (Recommended)", modeField.options[0].label)

        val featField = fields.first { it.key == "features" }
        assertEquals(ElicitationFieldType.MULTI_SELECT, featField.type)
        assertFalse(featField.required)
        assertEquals("proceed", featField.options[1].value)
    }

    @Test
    fun `buildElicitationResult formats accept and decline payloads`() {
        val declined = buildElicitationResult(null)
        assertEquals("decline", declined.getString("action"))

        val accepted = buildElicitationResult(
            mapOf(
                "mode" to "acp",
                "features" to listOf("other", "proceed")
            )
        )
        assertEquals("accept", accepted.getString("action"))
        val content = accepted.getJSONObject("content")
        assertEquals("acp", content.getString("mode"))
        assertEquals(2, content.getJSONArray("features").length())
    }
}
