package ca.directdemocracycanada.android.feature.bills

import ca.directdemocracycanada.android.core.model.BillDeepDiveCitation
import ca.directdemocracycanada.android.core.model.BillDeepDivePayload
import ca.directdemocracycanada.android.core.model.BillDeepDiveQuickCheck
import ca.directdemocracycanada.android.core.model.BillDeepDiveSource
import ca.directdemocracycanada.android.core.model.BillDeepDiveTurn
import ca.directdemocracycanada.android.core.model.BillDetailAnalysis
import ca.directdemocracycanada.android.core.model.BillDetailPayload
import ca.directdemocracycanada.android.core.model.BillDetailSponsor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

        val script = BillBreakdownScriptFactory.from(detail, deepDive)!!

        assertTrue(script.isLiveDeepDive)
        assertEquals("1 argument each, every one sourced. About 2 minutes.", script.subtitle)
        assertEquals("C-22", script.billBadge)
        assertEquals(2, script.turns.size)
        assertEquals(1, script.argumentsPerSide)
        assertEquals("In the bill", script.turns[0].citations.first().tag)
        assertEquals("https://www.parl.ca/c22", script.turns[0].citations.first().sourceUrl)
        assertEquals("Critics", script.turns[1].citations.first().tag)
        assertNotNull(script.quickCheck)
        assertEquals("A", script.quickCheck!!.correctOption)
    }

    private fun unresearched(pros: List<String>, cons: List<String>) = BillBreakdownScriptFactory.from(
        BillDetailPayload(
            externalBillId = "ON-158",
            parliamentSession = "44-1",
            title = "Strengthening Sovereignty and Affordability Act, 2026",
            sponsor = BillDetailSponsor(name = "Stephen Lecce"),
            analysis = BillDetailAnalysis(summary = "Rules electricity costs for data centres.", pros = pros, cons = cons),
        ),
        deepDive = null,
    )

    @Test
    fun billWithoutResearchDebatesItsOwnProsAndConsEqually() {
        val script = unresearched(pros = listOf("Fair costs.", " ", "Safer mines.", "Third."), cons = listOf("Higher setup costs.", "More reports."))!!

        assertFalse(script.isLiveDeepDive)
        assertEquals(listOf("Fair costs.", "Higher setup costs.", "Safer mines.", "More reports."), script.turns.map { it.speech })
        assertEquals(
            listOf(BreakdownSide.FOR, BreakdownSide.AGAINST, BreakdownSide.FOR, BreakdownSide.AGAINST),
            script.turns.map { it.side },
        )
        assertEquals(listOf("Fair costs.", "Safer mines."), script.forRecapPoints)
        assertEquals(listOf("Higher setup costs.", "More reports."), script.againstRecapPoints)
    }

    @Test
    fun billWithoutResearchClaimsNoSourcesAndAsksNoFillerQuestion() {
        val script = unresearched(pros = listOf("Fair costs."), cons = listOf("Higher setup costs."))!!

        assertTrue(script.turns.all { it.citations.isEmpty() })
        assertNull(script.quickCheck)
        assertEquals("1 argument each. AI-written common arguments, not quotes.", script.subtitle)
    }

    @Test
    fun noDebateIsInventedWhenOneSideIsEmpty() {
        assertNull(unresearched(pros = listOf("Fair costs."), cons = emptyList()))
        assertNull(unresearched(pros = emptyList(), cons = listOf("Higher setup costs.")))
    }

    @Test
    fun votingClosesOnlyOnABillWhoseSessionEnded() {
        val dead = BillDetailPayload(billStatus = "INACTIVE", statusNote = "Died when the election was called")
        assertEquals("Died when the election was called", dead.closedNote)
        assertEquals("Died when the session ended", dead.copy(statusNote = null).closedNote)
        assertNull(BillDetailPayload(billStatus = "ACTIVE").closedNote)
        assertNull(BillDetailPayload().closedNote)
    }

    @Test
    fun debateXpMatchesTheWebsiteAndIphone() {
        assertEquals(85, debateXp(points = 6, sources = 2, answeredRight = true))
        assertEquals(65, debateXp(points = 6, sources = 0, answeredRight = false))
        assertEquals(20, debateXp(points = 2, sources = 0, answeredRight = null))
    }
}
