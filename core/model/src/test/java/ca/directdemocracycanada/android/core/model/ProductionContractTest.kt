package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract validation tests using real production payload shapes recorded from
 * https://api.directdemocracycanada.ca across every MVP domain.
 */
class ProductionContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `decodes production upcoming votes payload including uuid`() {
        val raw = """
            {
              "success": true,
              "data": {
                "votes": [
                  {
                    "id": "C-298",
                    "externalBillId": "C-298",
                    "uuid": "32263389-d5db-4651-8d74-6b1d72feffe8",
                    "parliamentSession": "45-1",
                    "title": "An Act respecting civic housing",
                    "analysisStatus": "GENERATED",
                    "officialNote": null,
                    "daysLeft": 4
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = json.decodeFromString<ApiResponse<UpcomingVotesData>>(raw)
        assertTrue(parsed.success)
        val vote = parsed.data!!.votes!!.single()
        assertEquals("C-298", vote.voteIdentifier)
        assertEquals("32263389-d5db-4651-8d74-6b1d72feffe8", vote.uuid)
        assertEquals("45-1", vote.parliamentSession)
        assertEquals(4, vote.daysLeft)
    }

    @Test
    fun `decodes production bill detail payload with uuid and analysis`() {
        val raw = """
            {
              "success": true,
              "data": {
                "bill": {
                  "id": "C-299",
                  "externalBillId": "C-299",
                  "uuid": "59be513f-aea2-4190-9e7a-861e0d6d7f2c",
                  "parliamentSession": "45-1",
                  "title": "An Act to amend the Canada Student Financial Assistance Act",
                  "shortTitle": null,
                  "analysis": {
                    "shortSummary": "Expands student loan repayment assistance.",
                    "pros": ["Lowers monthly payments"],
                    "cons": ["Higher federal program cost"]
                  },
                  "progress": {
                    "stages": [
                      { "name": "First Reading", "completed": true },
                      { "name": "Second Reading", "completed": false }
                    ]
                  }
                }
              }
            }
        """.trimIndent()

        val parsed = json.decodeFromString<ApiResponse<BillDetailWrapper>>(raw)
        assertTrue(parsed.success)
        val bill = parsed.data!!.bill!!
        assertEquals("59be513f-aea2-4190-9e7a-861e0d6d7f2c", bill.uuid)
        assertEquals("C-299", bill.billNumber)
        assertEquals(1, bill.analysis!!.pros!!.size)
        assertEquals(2, bill.progress!!.stages!!.size)
    }

    @Test
    fun `decodes production MP list, profile, and voting record`() {
        val listRaw = """
            {
              "success": true,
              "data": {
                "total": 343,
                "page": 1,
                "limit": 2,
                "data": [
                  {
                    "id": "50e95b63-b310-4ef6-92f5-4afb64353eed",
                    "name": "Aaron Gunn",
                    "party": "Conservative",
                    "district": "North Island—Powell River",
                    "score": 100,
                    "voterCount": 0
                  }
                ]
              }
            }
        """.trimIndent()

        val listParsed = json.decodeFromString<ApiResponse<MpListResponse>>(listRaw)
        val mp = listParsed.data!!.mps.single()
        assertEquals("aaron-gunn", mp.profileSlug())
        assertFalse(mp.isRated)

        val votesRaw = """
            {
              "success": true,
              "data": [
                {
                  "billId": "C-221",
                  "billTitle": "An Act to amend the Corrections and Conditional Release Act",
                  "mpVote": "Yes",
                  "date": "2026-11-25T00:00:00.000Z",
                  "session": "1",
                  "parliament": "45",
                  "districtVoteCount": 0,
                  "districtYesPercent": 0,
                  "districtNoPercent": 0
                }
              ]
            }
        """.trimIndent()
        val votesParsed = json.decodeFromString<ApiResponse<List<MpBillVote>>>(votesRaw)
        assertEquals("C-221", votesParsed.data!!.single().billId)
        assertEquals("Yes", votesParsed.data!!.single().mpVote)
    }

    @Test
    fun `decodes production postal lookup, polls, and daily briefing`() {
        val postalRaw = """
            {
              "success": true,
              "data": {
                "district": {
                  "id": "3e83ee8b-78fd-4503-82cf-dadfa7c69cdf",
                  "name": "Ottawa Centre",
                  "province": "Ontario"
                }
              }
            }
        """.trimIndent()
        val postal = json.decodeFromString<ApiResponse<PostalCodeLookupData>>(postalRaw)
        assertEquals("Ottawa Centre", postal.data!!.district!!.name)

        val pollsRaw = """
            {
              "success": true,
              "data": {
                "topics": [
                  {
                    "id": "d4d42544-9951-4b55-b957-d605d4f15c39",
                    "question": "Should transit funding increase?",
                    "category": "Infrastructure",
                    "source": "admin",
                    "status": "ACTIVE",
                    "tallies": { "for": 42, "against": 18, "skip": 5 },
                    "totalVotes": 65
                  }
                ]
              }
            }
        """.trimIndent()
        val polls = json.decodeFromString<ApiResponse<PollTopicsListEnvelope>>(pollsRaw)
        assertEquals(65, polls.data!!.topics.single().tallies.total)

        val briefRaw = """
            {
              "success": true,
              "data": {
                "headline": "Bill 21 Ruling & Economic Outlook",
                "summary": "Summary line",
                "structured": {
                  "tldr": "Short TLDR",
                  "takeaways": ["One", "Two", "Three"],
                  "watchThis": "Watch next week."
                }
              }
            }
        """.trimIndent()
        val brief = json.decodeFromString<ApiResponse<DailyBriefingData>>(briefRaw)
        assertNotNull(brief.data!!.structured)
        assertEquals(3, brief.data!!.structured!!.takeaways.size)
    }

    @Test
    fun `maps UI and server vote choice aliases accurately`() {
        assertEquals(VoteChoice.YES, VoteChoice.fromRaw("yea"))
        assertEquals(VoteChoice.YES, VoteChoice.fromRaw("YES"))
        assertEquals(VoteChoice.NO, VoteChoice.fromRaw("nay"))
        assertEquals(VoteChoice.NO, VoteChoice.fromRaw("no"))
        assertEquals(VoteChoice.ABSTAIN, VoteChoice.fromRaw("abstain"))
        assertEquals(null, VoteChoice.fromRaw("invalid"))
    }
}
