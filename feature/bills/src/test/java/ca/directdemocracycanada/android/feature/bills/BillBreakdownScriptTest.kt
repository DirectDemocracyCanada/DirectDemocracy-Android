package ca.directdemocracycanada.android.feature.bills

import ca.directdemocracycanada.android.core.model.BillDeepDiveCitation
import ca.directdemocracycanada.android.core.model.BillDeepDivePayload
import ca.directdemocracycanada.android.core.model.BillDeepDiveQuickCheck
import ca.directdemocracycanada.android.core.model.BillDeepDiveSource
import ca.directdemocracycanada.android.core.model.BillDeepDiveTurn
import ca.directdemocracycanada.android.core.model.BillDetailAnalysis
import ca.directdemocracycanada.android.core.model.BillDetailPayload
import ca.directdemocracycanada.android.core.model.BillDetailProgress
import ca.directdemocracycanada.android.core.model.BillDetailSponsor
import ca.directdemocracycanada.android.core.model.BillDetailStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillBreakdownScriptTest {

    @Test
    fun liveDeepDivePayloadMapsTurnsCitationsAndQuickCheck() {
        val detail = BillDetailPayload(
            externalBillId = "C-22",
            parliamentSession = "45-1",
            title = "An Act respecting lawful access",
            shortTitle = "Lawful Access Act, 2026",
            sponsor = BillDetailSponsor(name = "Gary Anandasangaree", role = "Minister of Public Safety", party = "Liberal"),
        )
        val deepDive = BillDeepDivePayload(
            statusLine = "Royal assent Dec 16, 2026. Part 1 takes effect Jun 14, 2027.",
            debateLevel = "HIGH",
            realQuestion = "How much access should police and CSIS get?",
            turns = listOf(
                BillDeepDiveTurn(
                    side = "FOR",
                    topic = "Closing the Spencer gap",
                    speech = "Public Safety says confirmation demands ask one yes-or-no question.",
                    citations = listOf(
                        BillDeepDiveCitation(
                            tag = "CLAUSE",
                            text = "Confirmation demand due in 24 hours.",
                            source = BillDeepDiveSource(url = "https://www.parl.ca/c22", label = "C-22 — text at Royal Assent"),
                        ),
                    ),
                ),
                BillDeepDiveTurn(
                    side = "AGAINST",
                    topic = "A low bar for identity data",
                    speech = "The bar for subscriber orders is reasonable grounds to suspect.",
                    citations = listOf(
                        BillDeepDiveCitation(
                            tag = "CRITICS",
                            text = "CBA warns of the low threshold.",
                            source = BillDeepDiveSource(url = "https://cba.org/c22", label = "cba.org"),
                        ),
                    ),
                ),
            ),
            quickCheck = BillDeepDiveQuickCheck(
                question = "How long may cabinet require metadata retention?",
                options = mapOf("A" to "Up to six months", "B" to "Up to one year"),
                correct = "A",
                explain = "Part 2 limits metadata retention to six months.",
            ),
        )

        val script = BillBreakdownScriptFactory.from(detail, deepDive)

        assertTrue(script.isLiveDeepDive)
        assertEquals("C-22", script.billBadge)
        assertEquals(2, script.turns.size)
        assertEquals(1, script.argumentsPerSide)
        assertEquals("In the bill", script.turns[0].citations.first().tag)
        assertEquals("https://www.parl.ca/c22", script.turns[0].citations.first().sourceUrl)
        assertEquals("Critics", script.turns[1].citations.first().tag)
        assertNotNull(script.quickCheck)
        assertEquals("A", script.quickCheck!!.correctOption)
    }

    @Test
    fun genericProvincialBillFallsBackCleanlyWithoutDeepDive() {
        val detail = BillDetailPayload(
            externalBillId = "ON-158",
            parliamentSession = "44-1",
            title = "Strengthening Sovereignty and Affordability Act, 2026",
            analysis = BillDetailAnalysis(
                summary = "Rules electricity costs for data centres.",
                pros = listOf(
                    "Makes large data centres pay their fair share of electricity costs.",
                    "Improves safety rules for mining waste facilities.",
                ),
                cons = listOf(
                    "Could increase setup costs for new technology companies in Ontario.",
                    "Adds heavier reporting rules for mining operators.",
                ),
            ),
            progress = BillDetailProgress(
                stages = listOf(
                    BillDetailStage("First Reading", true),
                    BillDetailStage("Second Reading", false),
                ),
            ),
        )

        val script = BillBreakdownScriptFactory.from(detail, deepDive = null)

        assertFalse(script.isLiveDeepDive)
        assertTrue(script.turns.any { it.side == BreakdownSide.FOR })
        assertTrue(script.turns.any { it.side == BreakdownSide.AGAINST })
        assertNotNull(script.quickCheck)
        assertTrue(script.forRecapPoints.isNotEmpty())
        assertTrue(script.againstRecapPoints.isNotEmpty())
    }

    @Test
    fun billWithoutProsOrConsStillBuildsGracefulScript() {
        val detail = BillDetailPayload(
            externalBillId = "C-999",
            title = "Placeholder Bill",
        )

        val script = BillBreakdownScriptFactory.from(detail, deepDive = null)

        assertEquals(2, script.turns.size)
        assertNotNull(script.quickCheck)
    }
}
