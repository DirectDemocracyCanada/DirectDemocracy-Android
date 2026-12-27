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
}

object BillBreakdownScriptFactory {

    fun from(
        detail: BillDetailPayload,
        deepDive: BillDeepDivePayload? = null,
    ): BillBreakdownScript {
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

        // Priority 2: Graceful dynamic fallback when /deep-dive is not yet available (e.g. provincial/new bills)
        return buildDynamicFallback(
            detail = detail,
            jurisdiction = jurisdiction,
            billBadge = billBadge,
            billLabel = billLabel,
            headline = headline,
            legislatureLine = legislatureLine,
            statusLine = statusLine,
            sponsorLine = sponsorLine,
        )
    }

    private fun buildDynamicFallback(
        detail: BillDetailPayload,
        jurisdiction: BillJurisdiction,
        billBadge: String,
        billLabel: String,
        headline: String,
        legislatureLine: String,
        statusLine: String,
        sponsorLine: String?,
    ): BillBreakdownScript {
        val pros = detail.analysis?.pros.orEmpty().map { it.trim() }.filter { it.isNotBlank() }
        val cons = detail.analysis?.cons.orEmpty().map { it.trim() }.filter { it.isNotBlank() }
        val plainSummary = detail.analysis?.aiSummary?.takeIf { it.isNotBlank() }
            ?: detail.analysis?.summary?.takeIf { it.isNotBlank() }
            ?: detail.analysis?.shortSummary?.takeIf { it.isNotBlank() }
            ?: detail.officialNote?.takeIf { it.isNotBlank() }
        val avgCanadian = detail.analysis?.averageCanadian?.takeIf { it.isNotBlank() }
        val sourceUrl = detail.legisinfoUrl?.takeIf { it.isNotBlank() }
        val sourceLabel = jurisdiction.officialSourceName

        val forMain = pros.firstOrNull()
            ?: plainSummary
            ?: "Supporters argue $billLabel addresses an active policy gap in ${jurisdiction.houseName}."
        val againstMain = cons.firstOrNull()
            ?: "Critics want closer scrutiny of costs, unintended impacts, and how $billLabel would be enforced in practice."

        val turns = mutableListOf<BreakdownTurnItem>()
        turns += BreakdownTurnItem(
            id = "fb-$billBadge-for-1",
            side = BreakdownSide.FOR,
            topic = "Why supporters back $billBadge",
            speech = forMain,
            citations = buildList {
                avgCanadian?.let { add(BreakdownCitation("In the bill", it, sourceUrl, sourceLabel)) }
                sponsorLine?.let { add(BreakdownCitation("Supporters", "Sponsored by $it.", sourceUrl, sourceLabel)) }
                if (isEmpty()) add(BreakdownCitation("In the bill", "$billLabel · $statusLine", sourceUrl, sourceLabel))
            },
        )
        turns += BreakdownTurnItem(
            id = "fb-$billBadge-against-1",
            side = BreakdownSide.AGAINST,
            topic = "Key concerns raised",
            speech = againstMain,
            citations = buildList {
                cons.drop(1).take(1).forEach { add(BreakdownCitation("Critics", it, sourceUrl, sourceLabel)) }
                add(BreakdownCitation("In the bill", "$statusLine in ${jurisdiction.houseName}.", sourceUrl, sourceLabel))
            },
        )

        if (pros.size > 1) {
            turns += BreakdownTurnItem(
                id = "fb-$billBadge-for-2",
                side = BreakdownSide.FOR,
                topic = "Additional case for $billBadge",
                speech = pros[1],
                citations = listOf(BreakdownCitation("Supporters", pros[1], sourceUrl, sourceLabel)),
            )
        }
        if (cons.size > 1) {
            turns += BreakdownTurnItem(
                id = "fb-$billBadge-against-2",
                side = BreakdownSide.AGAINST,
                topic = "Further watchouts",
                speech = cons[1],
                citations = listOf(BreakdownCitation("Critics", cons[1], sourceUrl, sourceLabel)),
            )
        }

        val isFederal = jurisdiction == BillJurisdiction.FEDERAL
        val qc = BreakdownQuickCheckItem(
            question = "Where is $billLabel being debated and who does it apply to?",
            optionA = "${jurisdiction.houseName} — ${jurisdiction.affectsLine}.",
            optionB = if (isFederal) {
                "Only municipal city councils — it does not apply nationally."
            } else {
                "Federal Parliament in Ottawa — it overrides all other provinces."
            },
            correctOption = "A",
            explain = "$billLabel is before ${jurisdiction.houseName} ($statusLine) and ${jurisdiction.affectsLine.replaceFirstChar { it.lowercaseChar() }}.",
        )

        return BillBreakdownScript(
            billBadge = billBadge,
            billLabel = billLabel,
            headline = headline,
            legislatureLine = legislatureLine,
            statusLine = statusLine,
            sponsorLine = sponsorLine,
            turns = turns,
            quickCheck = qc,
            forRecapPoints = pros.ifEmpty { listOf(forMain) }.take(3),
            againstRecapPoints = cons.ifEmpty { listOf(againstMain) }.take(3),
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
