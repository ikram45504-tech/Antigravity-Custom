package id.vern.antigravity.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CloudCodeQuotaServiceTest {

    @Test
    fun `parseQuotaSummaryResponse treats missing remainingFraction with resetTime as zero percent`() {
        val quotaJson = """
            {
              "groups": [
                {
                  "displayName": "Gemini Models",
                  "modelIds": ["gemini-4-hydrogen-medium"],
                  "buckets": [
                    {
                      "bucketId": "gemini-weekly",
                      "displayName": "Weekly Limit Remaining",
                      "window": "weekly",
                      "resetTime": "2026-12-10T08:17:00Z"
                    },
                    {
                      "bucketId": "gemini-5h",
                      "displayName": "Five Hour Limit Remaining",
                      "window": "5h",
                      "remainingFraction": 1.0
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val summary = CloudCodeQuotaService.parseQuotaSummaryResponse(
            respStr = quotaJson,
            modelsRespStr = null,
            tier = null,
            modelsFetchFailed = true,
            context = null
        )

        assertNotNull(summary)
        val geminiGroup = summary!!.groups.first { it.displayName == "Gemini Models" }
        val weekly = geminiGroup.buckets.first { it.window == "weekly" }
        assertEquals(0.0, weekly.remainingFraction, 0.0001)
    }
}
