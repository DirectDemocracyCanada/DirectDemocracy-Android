package ca.directdemocracycanada.android.feature.bills

import ca.directdemocracycanada.android.core.model.BillDeepDivePayload
import ca.directdemocracycanada.android.core.model.BillDetailPayload
import ca.directdemocracycanada.android.core.model.BillJurisdiction

enum class BreakdownSide {
    FOR,
    AGAINST,
}

data class BreakdownCitation(
    val tag: String,
    val text: String,
    val sourceUrl: String? = null,
    val sourceLabel: String? = null,
)

data class BreakdownTurnItem(
    val id: String,
    val side: BreakdownSide,
    val topic: String,
    val speech: String,
    val citations: List<BreakdownCitation>,
)

data class BreakdownQuickCheckItem(
    val question: String,
    val optionA: String,
    val optionB: String,
    val correctOption: String,
    val explain: String,
)

data class BillBreakdownScript(
    val billBadge: String,
    val billLabel: String,
    val headline: String,
    val legislatureLine: String,
    val statusLine: String,
    val sponsorLine: String?,
    val turns: List<BreakdownTurnItem>,
    val quickCheck: BreakdownQuickCheckItem?,
    val forRecapPoints: List<String>,
    val againstRecapPoints: List<String>,
    val isLiveDeepDive: Boolean,
) {
    /** Number of arguments per side for subtitle ("3 arguments each" / "2 arguments each"). */
    val argumentsPerSide: Int
        get() {
            val f = turns.count { it.side == BreakdownSide.FOR }
            val a = turns.count { it.side == BreakdownSide.AGAINST }
            return minOf(f, a).coerceAtLeast(1)
        }

    /** Claims sources only for a researched debate. */
    val subtitle: String
        get() {
            val each = "$argumentsPerSide argument${if (argumentsPerSide == 1) "" else "s"} each"
            return if (isLiveDeepDive) "$each, every one sourced. About 2 minutes." else "$each. AI-written common arguments, not quotes."
        }
}

object BillBreakdownScriptFactory {

    /** Null when there is no honest debate to show: no research, and a side with no arguments. */
    fun from(
        detail: BillDetailPayload,
        deepDive: BillDeepDivePayload? = null,
    ): BillBreakdownScript? {
        val jurisdiction = BillJurisdiction.of(detail.billNumber)
        val billBadge = detail.billNumber.uppercase().ifBlank { "BILL" }
        val billLabel = BillJurisdiction.billLabel(detail.billNumber)
        val headline = detail.displayHeadline
        val sessionPart = detail.parliamentSession?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
        val legislatureLine = "${jurisdiction.bandTitle} · ${jurisdiction.houseName}$sessionPart"
        val stages = detail.progress?.stages.orEmpty()
        val completedCount = stages.count { it.completed == true }
        val currentStageName = stages.firstOrNull { it.completed != true }?.name
            ?: stages.lastOrNull()?.name
            ?: "In Progress"
        val statusLine = deepDive?.statusLine?.takeIf { it.isNotBlank() }
            ?: if (stages.isNotEmpty()) {
                "$currentStageName · Step ${minOf(completedCount + 1, stages.size)} of ${stages.size}"
            } else {
                currentStageName
            }
        val sponsorLine = detail.sponsor?.name?.takeIf { it.isNotBlank() }?.let { name ->
            val meta = listOfNotNull(detail.sponsor?.role, detail.sponsor?.party)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (meta.isNotBlank()) "$name ($meta)" else name
        }

        // Priority 1: Live backend GET /bills/{uuid}/deep-dive payload (matches website 1:1!)
        if (deepDive != null && deepDive.turns.isNotEmpty()) {
            val mappedTurns = deepDive.turns.mapIndexed { idx, t ->
                val side = if (t.side.equals("AGAINST", ignoreCase = true)) BreakdownSide.AGAINST else BreakdownSide.FOR
                BreakdownTurnItem(
                    id = "dd-$billBadge-$idx",
                    side = side,
                    topic = t.topic.ifBlank { if (side == BreakdownSide.FOR) "Case for $billBadge" else "Case against $billBadge" },
                    speech = t.speech.trim(),
                    citations = t.citations
                        .filter { it.text.isNotBlank() }
                        .map { c ->
                            BreakdownCitation(
                                tag = normalizeTag(c.tag),
                                text = c.text.trim(),
                                sourceUrl = c.source?.url?.takeIf { it.isNotBlank() },
                                sourceLabel = c.source?.label?.takeIf { it.isNotBlank() },
                            )
                        },
                )
            }

            val qc = deepDive.quickCheck?.takeIf {
                it.question.isNotBlank() &&
                    !it.options["A"].isNullOrBlank() &&
                    !it.options["B"].isNullOrBlank()
            }?.let { q ->
                BreakdownQuickCheckItem(
                    question = q.question.trim(),
                    optionA = q.options["A"].orEmpty().trim(),
                    optionB = q.options["B"].orEmpty().trim(),
                    correctOption = q.correct.uppercase().takeIf { it == "A" || it == "B" } ?: "A",
                    explain = q.explain.trim(),
                )
            }

            val forRecap = mappedTurns
                .filter { it.side == BreakdownSide.FOR }
                .map { "${it.topic}: ${firstSentence(it.speech)}" }
                .ifEmpty { detail.analysis?.pros.orEmpty().take(2) }

            val againstRecap = mappedTurns
                .filter { it.side == BreakdownSide.AGAINST }
                .map { "${it.topic}: ${firstSentence(it.speech)}" }
                .ifEmpty { detail.analysis?.cons.orEmpty().take(2) }

            return BillBreakdownScript(
                billBadge = billBadge,
                billLabel = billLabel,
                headline = headline,
                legislatureLine = legislatureLine,
                statusLine = statusLine,
                sponsorLine = sponsorLine,
                turns = mappedTurns,
                quickCheck = qc,
                forRecapPoints = forRecap,
                againstRecapPoints = againstRecap,
                isLiveDeepDive = true,
            )
        }

        // No researched page: the bill's own pros and cons, as many turns per side.
        // They have no sources, so none are claimed. Same rule as the website.
        val pros = detail.analysis?.pros.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        val cons = detail.analysis?.cons.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        val pairs = pros.zip(cons)
        if (pairs.isEmpty()) return null
        return BillBreakdownScript(
            billBadge = billBadge,
            billLabel = billLabel,
            headline = headline,
            legislatureLine = legislatureLine,
            statusLine = statusLine,
            sponsorLine = sponsorLine,
            turns = pairs.flatMapIndexed { i, (pro, con) ->
                listOf(
                    BreakdownTurnItem("fb-$billBadge-for-$i", BreakdownSide.FOR, topic = "", speech = pro, citations = emptyList()),
                    BreakdownTurnItem("fb-$billBadge-against-$i", BreakdownSide.AGAINST, topic = "", speech = con, citations = emptyList()),
                )
            },
            quickCheck = null,
            forRecapPoints = pairs.map { it.first },
            againstRecapPoints = pairs.map { it.second },
            isLiveDeepDive = false,
        )
    }

    private fun normalizeTag(raw: String): String = when (raw.trim().uppercase()) {
        "CLAUSE", "BILL", "IN_THE_BILL", "IN THE BILL" -> "In the bill"
        "SUPPORTERS", "FOR", "PRO" -> "Supporters"
        "CRITICS", "AGAINST", "CON" -> "Critics"
        "TIMELINE" -> "Timeline"
        "WARNINGS" -> "Warnings"
        else -> raw.trim().lowercase().replaceFirstChar { it.uppercaseChar() }.ifBlank { "In the bill" }
    }

    private fun firstSentence(text: String): String {
        val clean = text.trim()
        val idx = clean.indexOfFirst { it == '.' || it == '!' || it == '?' }
        val sentence = if (idx in 12..140) clean.substring(0, idx + 1) else clean
        return if (sentence.length <= 125) sentence else sentence.take(122).trimEnd() + "…"
    }
}

/**
 * XP for hearing both sides of a bill. Same numbers as the website and iPhone;
 * the server keeps the best score per bill and caps it.
 * [answeredRight] is null when there was no question.
 */
internal fun debateXp(points: Int, sources: Int, answeredRight: Boolean?): Int =
    points * 10 + sources * 5 + when (answeredRight) {
        null -> 0
        true -> 15
        false -> 5
    }
