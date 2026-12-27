package ca.directdemocracycanada.android.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PoliticalAlignmentEngineTest {

    @Test
    fun `contains exact 20 v2 prompts matching iOS`() {
        assertEquals(20, PoliticalAlignmentEngine.questions.size)
        assertEquals("q1", PoliticalAlignmentEngine.questions.first().id)
        assertEquals("q20", PoliticalAlignmentEngine.questions.last().id)
    }

    @Test
    fun `strongly fiscal-conservative answers recommend CPC`() {
        val cpcLike = mapOf(
            "q1" to 1, "q2" to 5, "q3" to 2, "q4" to 5, "q5" to 2,
            "q6" to 1, "q7" to 5, "q8" to 2, "q9" to 1, "q10" to 3,
            "q11" to 4, "q12" to 4, "q13" to 1, "q14" to 1, "q15" to 2,
            "q16" to 2, "q17" to 1, "q18" to 2, "q19" to 1, "q20" to 1,
        )
        val result = PoliticalAlignmentEngine.resolve(cpcLike)
        assertEquals("CPC", result.recommendedParty)
        assertEquals(100.0, result.scores["CPC"] ?: 0.0, 0.01)
    }

    @Test
    fun `strongly progressive answers recommend NDP`() {
        val ndpLike = mapOf(
            "q1" to 5, "q2" to 1, "q3" to 5, "q4" to 1, "q5" to 5,
            "q6" to 5, "q7" to 1, "q8" to 5, "q9" to 5, "q10" to 5,
            "q11" to 4, "q12" to 3, "q13" to 4, "q14" to 5, "q15" to 5,
            "q16" to 4, "q17" to 4, "q18" to 5, "q19" to 5, "q20" to 5,
        )
        val result = PoliticalAlignmentEngine.resolve(ndpLike)
        assertEquals("NDP", result.recommendedParty)
        assertTrue((result.scores["NDP"] ?: 0.0) > 95.0)
    }
}
