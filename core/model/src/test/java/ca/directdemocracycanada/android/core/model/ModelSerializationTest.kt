package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelSerializationTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `decodes bill statistics with both web and legacy field names`() {
        val raw = """
            {
              "success": true,
              "data": {
                "bills": [
                  {
                    "id": "bill-uuid-1",
                    "externalBillId": "C-5",
                    "title": "An Act respecting civic transparency",
                    "shortTitle": "Civic Transparency Act",
                    "parliamentSession": "45-1",
                    "statistics": { "yesCount": 75, "noCount": 25 }
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = json.decodeFromString<ApiResponse<BillsListData>>(raw)
        assertTrue(parsed.success)
        val bill = parsed.data!!.bills!!.single()
        assertEquals("C-5", bill.billNumber)
        assertEquals("Civic Transparency Act", bill.displayHeadline)
        assertEquals(100, bill.statistics!!.resolvedTotal)
        assertEquals(75.0, bill.statistics!!.yesPercentage, 0.01)
    }

    @Test
    fun `derives accented MP slug cleanly`() {
        assertEquals("francois-philippe-champagne", ApiMp.deriveSlugFromName("François-Philippe Champagne"))
    }
}
