package ca.directdemocracycanada.android.feature.home

import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
data class PoliticalAlignmentQuestion(
    val id: String,
    val prompt: String,
)

@Serializable
data class PoliticalAlignmentResult(
    val recommendedParty: String,
    val scores: Map<String, Double>,
    val completedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class PoliticalAlignmentDraft(
    val answers: Map<String, Int> = emptyMap(),
    val currentIndex: Int = 0,
    val result: PoliticalAlignmentResult? = null,
)

/**
 * Direct Kotlin port of iOS PoliticalAlignmentEngine (PoliticalAlignmentModels.swift v2).
 * 20 Canadian federal policy questions scored on a -2..+2 matrix across LPC, CPC, NDP, BQ, GPC.
 */
object PoliticalAlignmentEngine {
    val partyOrder = listOf("LPC", "CPC", "NDP", "BQ", "GPC")

    val partyNames = mapOf(
        "LPC" to "Liberal Party",
        "CPC" to "Conservative Party",
        "NDP" to "New Democratic Party",
        "BQ" to "Bloc Québécois",
        "GPC" to "Green Party",
    )

    val partyHex = mapOf(
        "LPC" to 0xFFD71920L,
        "CPC" to 0xFF1A4782L,
        "NDP" to 0xFFF37021L,
        "BQ" to 0xFF33B2CCL,
        "GPC" to 0xFF3D9B35L,
    )

    val questions: List<PoliticalAlignmentQuestion> = listOf(
        PoliticalAlignmentQuestion("q1", "Canada should increase taxes on very high incomes to fund social programs."),
        PoliticalAlignmentQuestion("q2", "Keeping balanced budgets should take priority over expanding public services."),
        PoliticalAlignmentQuestion("q3", "Canada should expand public housing, even if federal spending increases."),
        PoliticalAlignmentQuestion("q4", "More private-sector competition in healthcare would improve outcomes."),
        PoliticalAlignmentQuestion("q5", "Labour unions are important for protecting workers."),
        PoliticalAlignmentQuestion("q6", "Major industries should face stronger regulation to protect consumers."),
        PoliticalAlignmentQuestion("q7", "Reducing business taxes is an effective way to grow jobs."),
        PoliticalAlignmentQuestion("q8", "Post-secondary tuition should be lowered through public subsidies."),
        PoliticalAlignmentQuestion("q9", "Corporations should pay a larger share of climate transition costs than households."),
        PoliticalAlignmentQuestion("q10", "Trade policy should prioritize Canadian workers, even if consumer prices rise."),
        PoliticalAlignmentQuestion("q11", "Canada should make immigration pathways easier for skilled workers."),
        PoliticalAlignmentQuestion("q12", "Governments should limit personal freedoms only when necessary, including during emergencies."),
        PoliticalAlignmentQuestion("q13", "Stronger gun regulations would improve public safety."),
        PoliticalAlignmentQuestion("q14", "Schools should include equity and inclusion education in the curriculum."),
        PoliticalAlignmentQuestion("q15", "A larger share of public safety funding should go to prevention and mental health supports."),
        PoliticalAlignmentQuestion("q16", "Religious beliefs should have limited influence on public policy."),
        PoliticalAlignmentQuestion("q17", "Governments should regulate online misinformation more strictly."),
        PoliticalAlignmentQuestion("q18", "Canada should prioritize Indigenous reconciliation policies, even if they require significant public spending."),
        PoliticalAlignmentQuestion("q19", "Criminal sentencing should place more emphasis on rehabilitation than punishment."),
        PoliticalAlignmentQuestion("q20", "Federal law should expand protections for gender identity."),
    )

    private val stanceByQuestion: Map<String, Map<String, Int>> = mapOf(
        "q1" to mapOf("LPC" to 1, "CPC" to -2, "NDP" to 2, "BQ" to 1, "GPC" to 2),
        "q2" to mapOf("LPC" to -1, "CPC" to 2, "NDP" to -2, "BQ" to 0, "GPC" to -1),
        "q3" to mapOf("LPC" to 1, "CPC" to -1, "NDP" to 2, "BQ" to 1, "GPC" to 2),
        "q4" to mapOf("LPC" to -1, "CPC" to 2, "NDP" to -2, "BQ" to -1, "GPC" to -1),
        "q5" to mapOf("LPC" to 1, "CPC" to -1, "NDP" to 2, "BQ" to 1, "GPC" to 1),
        "q6" to mapOf("LPC" to 1, "CPC" to -2, "NDP" to 2, "BQ" to 1, "GPC" to 2),
        "q7" to mapOf("LPC" to 0, "CPC" to 2, "NDP" to -2, "BQ" to 0, "GPC" to -1),
        "q8" to mapOf("LPC" to 1, "CPC" to -1, "NDP" to 2, "BQ" to 1, "GPC" to 2),
        "q9" to mapOf("LPC" to 1, "CPC" to -2, "NDP" to 2, "BQ" to 1, "GPC" to 2),
        "q10" to mapOf("LPC" to 0, "CPC" to 0, "NDP" to 2, "BQ" to 1, "GPC" to 1),
        "q11" to mapOf("LPC" to 2, "CPC" to 1, "NDP" to 1, "BQ" to -1, "GPC" to 1),
        "q12" to mapOf("LPC" to 0, "CPC" to 1, "NDP" to 0, "BQ" to 0, "GPC" to 1),
        "q13" to mapOf("LPC" to 2, "CPC" to -2, "NDP" to 1, "BQ" to 1, "GPC" to 2),
        "q14" to mapOf("LPC" to 1, "CPC" to -2, "NDP" to 2, "BQ" to 0, "GPC" to 2),
        "q15" to mapOf("LPC" to 1, "CPC" to -1, "NDP" to 2, "BQ" to 1, "GPC" to 2),
        "q16" to mapOf("LPC" to 1, "CPC" to -1, "NDP" to 1, "BQ" to 2, "GPC" to 1),
        "q17" to mapOf("LPC" to 2, "CPC" to -2, "NDP" to 1, "BQ" to 1, "GPC" to 1),
        "q18" to mapOf("LPC" to 2, "CPC" to -1, "NDP" to 2, "BQ" to 0, "GPC" to 2),
        "q19" to mapOf("LPC" to 1, "CPC" to -2, "NDP" to 2, "BQ" to 1, "GPC" to 2),
        "q20" to mapOf("LPC" to 2, "CPC" to -2, "NDP" to 2, "BQ" to 1, "GPC" to 2),
    )

    fun resolve(answers: Map<String, Int>, nowMillis: Long = System.currentTimeMillis()): PoliticalAlignmentResult {
        val totals = partyOrder.associateWith { 0.0 }.toMutableMap()
        val maxTotals = partyOrder.associateWith { 0.0 }.toMutableMap()

        for (q in questions) {
            val response1to5 = answers[q.id] ?: continue
            val stances = stanceByQuestion[q.id] ?: continue
            val user = response1to5.coerceIn(1, 5) - 3
            for (party in partyOrder) {
                val stance = stances[party] ?: 0
                val closeness = 4 - abs(user - stance)
                totals[party] = (totals[party] ?: 0.0) + closeness.toDouble()
                maxTotals[party] = (maxTotals[party] ?: 0.0) + 4.0
            }
        }

        val normalized = partyOrder.associateWith { party ->
            val maxV = maxTotals[party]?.takeIf { it > 0.0 } ?: 1.0
            ((totals[party] ?: 0.0) / maxV) * 100.0
        }

        val recommended = normalized.maxByOrNull { it.value }?.key ?: "LPC"
        return PoliticalAlignmentResult(
            recommendedParty = recommended,
            scores = normalized,
            completedAtMillis = nowMillis,
        )
    }
}
