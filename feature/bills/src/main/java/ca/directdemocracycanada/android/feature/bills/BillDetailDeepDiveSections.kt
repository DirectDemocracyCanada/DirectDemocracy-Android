package ca.directdemocracycanada.android.feature.bills

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.BillDeepDiveDispute
import ca.directdemocracycanada.android.core.model.BillDeepDiveIfYou
import ca.directdemocracycanada.android.core.model.BillDeepDivePart
import ca.directdemocracycanada.android.core.model.BillDeepDiveSides
import ca.directdemocracycanada.android.core.model.BillDeepDiveSource
import ca.directdemocracycanada.android.core.model.BillDeepDiveTimelineEvent

/**
 * Horizontal numbered in-page jump strip matching the website's "On this page" nav:
 * 1 Question · 2 Both sides · 3 Changes · 4 The debate · 5 For you · 6 Who's who · 7 Timeline
 */
@Composable
internal fun BillJumpNavStrip(
    items: List<Pair<String, Int>>,
    activeSectionIndex: Int,
    onJumpToIndex: (Int) -> Unit,
) {
    val colors = DDTheme.colors
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        itemsIndexed(items) { idx, (label, targetIndex) ->
            val selected = idx == activeSectionIndex
            Surface(
                onClick = { onJumpToIndex(targetIndex) },
                shape = CircleShape,
                color = if (selected) colors.textPrimary else colors.cardBackground,
                border = if (selected) null else BorderStroke(1.dp, colors.cardEdge),
            ) {
                Text(
                    text = "${idx + 1} $label",
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) colors.background else colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
    }
}

/**
 * Section 1 — "THE REAL QUESTION" card with Debate Heat Pill (Heavily debated / Some public debate / Little public debate so far).
 */
@Composable
internal fun RealQuestionCard(
    realQuestion: String,
    plainSummary: String?,
    debateLevel: String?,
    debateNote: String?,
    onHearBothSides: () -> Unit,
) {
    val colors = DDTheme.colors
    var showDebateNote by remember { mutableStateOf(false) }

    val (heatLabel, heatBg, heatFg) = when (debateLevel?.uppercase()) {
        "HIGH" -> Triple("Heavily debated", CrimsonBright.copy(alpha = 0.14f), CrimsonSolid)
        "MEDIUM" -> Triple("Some public debate", GoldSolid.copy(alpha = 0.16f), GoldDeep)
        "LOW" -> Triple("Little public debate so far", colors.secondaryBackground, colors.textSecondary)
        else -> Triple(null, Color.Transparent, Color.Transparent)
    }

    DDCard(cornerRadius = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.brandPurple.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "THE REAL QUESTION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.brandPurple,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                if (heatLabel != null) {
                    Surface(
                        onClick = { if (!debateNote.isNullOrBlank()) showDebateNote = !showDebateNote },
                        shape = CircleShape,
                        color = heatBg,
                    ) {
                        Text(
                            text = heatLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = heatFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showDebateNote && !debateNote.isNullOrBlank()) {
                Text(
                    text = "Based on ${debateNote.orEmpty()}",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = colors.textSecondary,
                )
            }

            Text(
                text = realQuestion,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )

            if (!plainSummary.isNullOrBlank()) {
                Text(
                    text = plainSummary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = colors.textSecondary,
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onHearBothSides)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Hear both sides",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.brandPurple,
                )
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = colors.brandPurple,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Section 3 — "What actually changes" legislative part breakdown cards.
 */
@Composable
internal fun WhatActuallyChangesSection(parts: List<BillDeepDivePart>) {
    val colors = DDTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "What actually changes",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
        )
        parts.forEach { part ->
            DDCard(cornerRadius = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = part.name,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    part.inForce?.takeIf { it.isNotBlank() }?.let { inForce ->
                        Text(
                            text = "In force: $inForce",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.brandPurple,
                        )
                    }
                    part.points.forEach { pt ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("•", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
                            Text(
                                text = pt,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = colors.textPrimary.copy(alpha = 0.90f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Section 4 — "The debate" numbered interactive dispute tabs matching website #fight.
 */
@Composable
internal fun TheDebateTabsCard(disputes: List<BillDeepDiveDispute>) {
    val colors = DDTheme.colors
    var selectedIdx by remember(disputes) { mutableIntStateOf(0) }
    val active = disputes.getOrNull(selectedIdx) ?: return

    DDCard(cornerRadius = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "The debate",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${disputes.size} parts people disagree about",
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                )
            }

            // 2-column grid of numbered dispute tabs (01, 02, 03, 04)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                disputes.chunked(2).forEachIndexed { rowIdx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEachIndexed { colIdx, dispute ->
                            val idx = rowIdx * 2 + colIdx
                            val isSelected = idx == selectedIdx
                            Surface(
                                onClick = { selectedIdx = idx },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) colors.textPrimary else colors.secondaryBackground,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "%02d".format(idx + 1),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) colors.background.copy(alpha = 0.70f) else colors.textSecondary,
                                    )
                                    Text(
                                        text = dispute.title,
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) colors.background else colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.borderSubtle)

            // 5 Standardized Dispute Blocks
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (active.question.isNotBlank()) {
                    DisputeBlock("The question", active.question, colors.textPrimary)
                }
                if (active.whatTheLawSays.isNotBlank()) {
                    DisputeBlock("What the bill says", active.whatTheLawSays, colors.brandPurple)
                }
                active.supporters?.takeIf { it.claim.isNotBlank() }?.let { sup ->
                    DisputeAttributedBlock(
                        label = "Supporters say",
                        claim = sup.claim,
                        who = sup.who,
                        bg = EmeraldBright.copy(alpha = 0.10f),
                        accent = EmeraldSolid,
                    )
                }
                active.critics?.takeIf { it.claim.isNotBlank() }?.let { crit ->
                    DisputeAttributedBlock(
                        label = "Critics say",
                        claim = crit.claim,
                        who = crit.who,
                        bg = CrimsonBright.copy(alpha = 0.09f),
                        accent = CrimsonSolid,
                    )
                }
                if (active.whereItLanded.isNotBlank()) {
                    DisputeBlock("Where it stands", active.whereItLanded, colors.textSecondary)
                }
            }

            if (disputes.size > 1) {
                val nextIdx = (selectedIdx + 1) % disputes.size
                val nextTitle = disputes[nextIdx].title
                Surface(
                    onClick = { selectedIdx = nextIdx },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Next: $nextTitle",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = colors.brandPurple,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DisputeBlock(label: String, body: String, labelColor: Color) {
    val colors = DDTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = labelColor)
        Text(body, fontSize = 14.sp, lineHeight = 20.sp, color = colors.textPrimary)
    }
}

@Composable
private fun DisputeAttributedBlock(
    label: String,
    claim: String,
    who: String,
    bg: Color,
    accent: Color,
) {
    val colors = DDTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(claim, fontSize = 14.sp, lineHeight = 20.sp, color = colors.textPrimary)
            if (who.isNotBlank()) {
                Text("— $who", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
            }
        }
    }
}

/**
 * Section 5 — "What it means for you" persona scenario cards ("If you ...").
 */
@Composable
internal fun IfYouScenariosSection(scenarios: List<BillDeepDiveIfYou>) {
    val colors = DDTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "What it means for you",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
        )
        scenarios.forEach { item ->
            DDCard(cornerRadius = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "If you ${item.who}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = item.effect,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

/**
 * Section 6 — "Who's on each side" stakeholder breakdown cards.
 */
@Composable
internal fun WhosOnEachSideSection(sides: BillDeepDiveSides) {
    val colors = DDTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Who’s on each side",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
        )

        DDCard(
            cornerRadius = 18.dp,
            borderColor = EmeraldBright.copy(alpha = 0.35f),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("For", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EmeraldSolid)
                if (sides.forActors.isEmpty()) {
                    Text("No party, minister or organization on record yet.", fontSize = 13.sp, color = colors.textSecondary)
                } else {
                    sides.forActors.forEach { actor ->
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.textPrimary)) {
                                    append(actor.who)
                                }
                                append(" · ")
                                withStyle(SpanStyle(color = colors.textSecondary)) {
                                    append(actor.position)
                                }
                            },
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }
            }
        }

        DDCard(
            cornerRadius = 18.dp,
            borderColor = CrimsonBright.copy(alpha = 0.35f),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Against or seeking changes", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CrimsonSolid)
                if (sides.againstActors.isEmpty()) {
                    Text("No party, minister or organization found.", fontSize = 13.sp, color = colors.textSecondary)
                } else {
                    sides.againstActors.forEach { actor ->
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.textPrimary)) {
                                    append(actor.who)
                                }
                                append(" · ")
                                withStyle(SpanStyle(color = colors.textSecondary)) {
                                    append(actor.position)
                                }
                            },
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Section 8 — "How it got here" chronological timeline with 5-event collapse/expand toggle.
 */
@Composable
internal fun HowItGotHereTimelineCard(events: List<BillDeepDiveTimelineEvent>) {
    val colors = DDTheme.colors
    var expanded by remember(events) { mutableStateOf(false) }
    val visible = if (expanded || events.size <= 5) events else events.take(5)

    DDCard(cornerRadius = 18.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "How it got here",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            visible.forEach { ev ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = ev.date,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.brandPurple,
                        modifier = Modifier.width(86.dp),
                    )
                    Text(
                        text = ev.event,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (events.size > 5) {
                Text(
                    text = if (expanded) "Show fewer events" else "Show all ${events.size} events",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.brandPurple,
                    modifier = Modifier
                        .clickable { expanded = !expanded }
                        .padding(top = 4.dp),
                )
            }
        }
    }
}

/**
 * Section 9 — "Still unknown" open questions & missing cost/regulation list.
 */
@Composable
internal fun StillUnknownCard(items: List<String>) {
    val colors = DDTheme.colors
    DDCard(cornerRadius = 18.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Still unknown",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            items.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
                    Text(item, fontSize = 13.sp, lineHeight = 19.sp, color = colors.textSecondary)
                }
            }
        }
    }
}

/**
 * Section 12 — Expandable "How we built this page" transparency card (AI provenance + source disagreements + source URLs).
 */
@Composable
internal fun HowWeBuiltThisPageCard(
    sources: List<BillDeepDiveSource>,
    conflicts: List<String>,
    generatedAt: String?,
) {
    val colors = DDTheme.colors
    val uriHandler = LocalUriHandler.current
    var expanded by remember { mutableStateOf(false) }

    val summaryTitle = buildString {
        append("How we built this page")
        if (sources.isNotEmpty()) append(" · ${sources.size} sources")
        if (conflicts.isNotEmpty()) append(" · ${conflicts.size} disagreements flagged")
    }

    DDCard(cornerRadius = 18.dp, contentPadding = PaddingValues(0.dp)) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = summaryTitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(color = colors.borderSubtle)

                    val dateSuffix = generatedAt?.take(10)?.let { ", last updated $it" }.orEmpty()
                    Text(
                        text = "Written by AI from the bill's text, the legislature's own records and a search of news and stakeholder coverage$dateSuffix. Every claim in the debate names its source. Where sources disagree, we show both rather than pick one. Not legal advice.",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = colors.textSecondary,
                    )

                    if (conflicts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "WHERE THE SOURCES DISAGREE",
                                style = DDTheme.typography.statLabel,
                                color = colors.textSecondary,
                            )
                            conflicts.forEach { conflict ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("•", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GoldDeep)
                                    Text(conflict, fontSize = 12.sp, lineHeight = 18.sp, color = colors.textPrimary)
                                }
                            }
                        }
                    }

                    if (sources.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SOURCES",
                                style = DDTheme.typography.statLabel,
                                color = colors.textSecondary,
                            )
                            sources.filter { it.url.isNotBlank() }.forEach { src ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { runCatching { uriHandler.openUri(src.url) } }
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = src.label.ifBlank { src.url },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.brandPurple,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open source",
                                        tint = colors.brandPurple,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
