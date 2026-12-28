package ca.directdemocracycanada.android.feature.mp

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.data.MpDeepDetail
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCapsuleSwitch
import ca.directdemocracycanada.android.core.designsystem.DDLedgerDivider
import ca.directdemocracycanada.android.core.designsystem.DDLedgerProgressBar
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.ApiMp
import ca.directdemocracycanada.android.core.model.MpBillVote
import ca.directdemocracycanada.android.core.model.MpPartyPalette
import ca.directdemocracycanada.android.core.model.VoteChoice
import java.util.Locale

private enum class MpProfileTab(val label: String) {
    VOTES("How they vote"),
    PLATFORM("Stands"),
    QA("Q&A"),
    NOTICES("Notices"),
    LEDGER("Open Ledger"),
    BIO("Bio"),
}

private enum class MpVoteFilter(val label: String) {
    ALL("All votes"),
    AGAINST_AREA("Against area"),
}

/**
 * Port of iOS MPScoreDetailView + MPScoreDetailView+Tabs:
 * - Identity header with 64dp MpAvatar
 * - "Three Things" plain-language scorecard (Votes like the area, Agrees with you, Shows up to vote)
 * - 3-column bill vote comparison cards ([MP] | [Area] | [You]) with All / Against Area filter
 * - Sticky bottom "Contact <FirstName>" dark capsule button
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MpDetailSheet(
    mp: ApiMp,
    detail: MpDeepDetail?,
    initialTabIndex: Int = 0,
    isLoading: Boolean,
    isAuthenticated: Boolean,
    userVoteForBill: (String?) -> VoteChoice?,
    questionStatus: String?,
    claimStatus: String?,
    onOpenBill: (externalBillId: String, parliamentSession: String?) -> Unit,
    onAskQuestion: (title: String, body: String) -> Unit,
    onUpvoteQuestion: (String) -> Unit,
    onInitiateClaim: (String) -> Unit,
    onRequireSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember(mp.id, initialTabIndex) {
        mutableStateOf(MpProfileTab.entries.getOrElse(initialTabIndex) { MpProfileTab.VOTES })
    }
    var voteFilter by remember(mp.id) { mutableStateOf(MpVoteFilter.ALL) }
    var showAskForm by remember(mp.id) { mutableStateOf(false) }
    var qTitle by remember { mutableStateOf("") }
    var qBody by remember { mutableStateOf("") }
    var showClaimForm by remember(mp.id) { mutableStateOf(false) }
    var claimNote by remember { mutableStateOf("") }

    val firstName = mp.name.trim().substringBefore(" ").ifBlank { mp.name }
    val votes = detail?.votes.orEmpty()
    val voters = mp.voterCount ?: mp.stats?.userCount ?: 0

    // Compute live "Agrees with you" & "Shows up to vote" matching iOS MPScoreSummary
    val (youAgreed, youTotal) = remember(votes, isAuthenticated) {
        if (!isAuthenticated) 0 to 0
        else {
            var agreed = 0
            var compared = 0
            votes.forEach { v ->
                val mpChoice = normalizeMpVote(v.mpVote)
                val userChoice = userVoteForBill(v.billId)
                if (mpChoice != null && (userChoice == VoteChoice.YES || userChoice == VoteChoice.NO)) {
                    compared++
                    if ((mpChoice == "YES" && userChoice == VoteChoice.YES) ||
                        (mpChoice == "NO" && userChoice == VoteChoice.NO)
                    ) {
                        agreed++
                    }
                }
            }
            agreed to compared
        }
    }
    val attendancePct = remember(votes, mp.stats?.participation) {
        if (votes.isNotEmpty()) {
            val present = votes.count { normalizeMpVote(it.mpVote) != null }
            "${(present * 100) / votes.size}%"
        } else {
            mp.stats?.participation?.takeIf { it.isNotBlank() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Identity Header (matching iOS identityHeader)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MpAvatar(mp = mp, size = 64.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = mp.name,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Black,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = listOfNotNull(MpPartyPalette.shortCode(mp.party), mp.district).joinToString(" · "),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary,
                            )
                            mp.details?.parliamentaryRole?.trim()?.takeIf { it.isNotEmpty() }?.let { role ->
                                Text(role, fontSize = 12.sp, color = colors.textSecondary)
                            }
                            if (mp.hasFloorCrossed == true) {
                                DDPillBadge("Floor crossed", colors.streakOrange.copy(alpha = 0.16f), colors.streakOrange)
                            }
                        }
                    }
                }

                // "Three Things" Plain-Language Scorecard Card (exact iOS threeThingsCard)
                item {
                    DDCard(cornerRadius = 22.dp, elevation = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (mp.isRated && mp.score != null) {
                                    val scoreInt = mp.score!!.toInt().coerceIn(0, 100)
                                    ThreeThingsRow(
                                        label = "Votes like the area",
                                        value = "$scoreInt",
                                        unit = "/ 100",
                                    )
                                    DDLedgerProgressBar(
                                        fraction = scoreInt / 100f,
                                        fillColor = when {
                                            scoreInt >= 70 -> colors.green
                                            scoreInt >= 45 -> colors.streakOrange
                                            else -> colors.red
                                        },
                                    )
                                    Text(
                                        text = if (voters == 1) "Based on 1 person in ${mp.district ?: "their area"}"
                                        else "Based on $voters people in ${mp.district ?: "their area"}",
                                        fontSize = 12.sp,
                                        color = colors.textSecondary,
                                    )
                                } else {
                                    ThreeThingsRow(
                                        label = "Votes like the area",
                                        placeholder = "Too early to tell",
                                    )
                                    Text(
                                        text = "Once 10 people in ${mp.district ?: "this riding"} vote on bills, you'll see how often $firstName matches them.",
                                        fontSize = 12.sp,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                            DDLedgerDivider()
                            ThreeThingsRow(
                                label = "Agrees with you",
                                value = if (youTotal > 0) "$youAgreed of $youTotal" else null,
                                placeholder = if (isAuthenticated) "Vote on a bill to see" else "Sign in to see",
                            )
                            DDLedgerDivider()
                            ThreeThingsRow(
                                label = "Shows up to vote",
                                value = attendancePct,
                                placeholder = if (isLoading) "…" else "—",
                            )
                        }
                    }
                }

                // Section Tab Strip
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // ponytail: Open Ledger hidden until the server has MP expense data (plan: After launch).
                        items(MpProfileTab.entries.filter { it != MpProfileTab.LEDGER }) { tab ->
                            val selected = tab == activeTab
                            Surface(
                                onClick = { activeTab = tab },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) colors.textPrimary else colors.cardBackground,
                                border = BorderStroke(1.dp, if (selected) colors.textPrimary else colors.cardEdge),
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) colors.onPrimaryFill else colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (isLoading && detail == null) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brandPurple)
                        }
                    }
                } else {
                    when (activeTab) {
                        MpProfileTab.VOTES -> {
                            item {
                                DDLedgerCapsuleSwitch(
                                    options = MpVoteFilter.entries.map { it to it.label },
                                    selected = voteFilter,
                                    onSelect = { voteFilter = it },
                                    onDarkBand = false,
                                )
                            }
                            val displayedVotes = if (voteFilter == MpVoteFilter.AGAINST_AREA) {
                                votes.filter { voteDisagreedWithArea(it) }
                            } else {
                                votes
                            }
                            if (displayedVotes.isEmpty()) {
                                item {
                                    DDCard(elevation = 0.dp) {
                                        Text(
                                            text = if (voteFilter == MpVoteFilter.AGAINST_AREA) {
                                                "No votes against the riding's majority recorded yet."
                                            } else {
                                                "No recorded parliamentary bill votes yet."
                                            },
                                            style = DDTheme.typography.bodySecondary,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    displayedVotes.take(30),
                                    key = { idx, v -> "$idx-${v.billId ?: v.billTitle.orEmpty()}-${v.date.orEmpty()}" },
                                ) { _, vote ->
                                    MpVoteComparisonCard(
                                        firstName = firstName,
                                        vote = vote,
                                        userChoice = userVoteForBill(vote.billId),
                                        onClick = vote.billId?.takeIf { it.isNotBlank() }?.let { billId ->
                                            {
                                                onDismiss()
                                                onOpenBill(billId, vote.session)
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        MpProfileTab.PLATFORM -> {
                            val platform = detail?.platform
                            item {
                                if (platform == null || (platform.summary.isNullOrBlank() && platform.stances.isEmpty() && platform.priorities.isEmpty())) {
                                    DDCard(elevation = 0.dp) {
                                        Text("No verified platform stances published yet.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        platform.summary?.takeIf { it.isNotBlank() }?.let {
                                            DDCard(elevation = 0.dp) {
                                                Text(it, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                                            }
                                        }
                                        platform.stances.forEach { st ->
                                            DDCard(elevation = 0.dp) {
                                                Text(st.topic.uppercase(), style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(st.summary, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        MpProfileTab.QA -> {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    DDSecondaryButton(
                                        text = if (showAskForm) "Hide question form" else "Ask $firstName a question",
                                        onClick = {
                                            if (!isAuthenticated) onRequireSignIn() else showAskForm = !showAskForm
                                        },
                                    )
                                    questionStatus?.let {
                                        Text(it, style = DDTheme.typography.caption, color = colors.brandPurple)
                                    }
                                    if (showAskForm) {
                                        DDCard(elevation = 0.dp) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                OutlinedTextField(
                                                    value = qTitle,
                                                    onValueChange = { qTitle = it },
                                                    label = { Text("Question title (10+ chars)") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                OutlinedTextField(
                                                    value = qBody,
                                                    onValueChange = { qBody = it },
                                                    label = { Text("Details (20+ chars)") },
                                                    minLines = 3,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                val questionValid = qTitle.trim().length >= 10 && qBody.trim().length >= 20
                                                DDChunkyButton(
                                                    text = "Post Question",
                                                    enabled = questionValid,
                                                    onClick = {
                                                        if (questionValid) {
                                                            onAskQuestion(qTitle, qBody)
                                                            qTitle = ""
                                                            qBody = ""
                                                            showAskForm = false
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val questions = detail?.questions.orEmpty()
                            if (questions.isEmpty()) {
                                item {
                                    DDCard(elevation = 0.dp) {
                                        Text("No constituent questions yet. Be the first to ask!", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                    }
                                }
                            } else {
                                items(questions, key = { it.id }) { q ->
                                    DDCard(elevation = 0.dp) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(q.title, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                            Text(q.body, style = DDTheme.typography.bodySecondary, color = colors.textSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = q.author?.displayName ?: q.author?.username ?: "Citizen",
                                                    style = DDTheme.typography.caption,
                                                    color = colors.textSecondary,
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable {
                                                            if (!isAuthenticated) onRequireSignIn() else onUpvoteQuestion(q.id)
                                                        }
                                                        .background(colors.secondaryBackground)
                                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(Icons.Default.ThumbUp, contentDescription = "Upvote", tint = colors.brandPurple, modifier = Modifier.size(14.dp))
                                                    Text("${q.upvoteCount}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        MpProfileTab.NOTICES -> {
                            val notices = detail?.notices.orEmpty()
                            if (notices.isEmpty()) {
                                item {
                                    DDCard(elevation = 0.dp) {
                                        Text("No official notices posted by this MP yet.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                    }
                                }
                            } else {
                                items(notices, key = { it.id }) { notice ->
                                    DDCard(elevation = 0.dp) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            DDPillBadge(notice.kind, colors.brandPurple.copy(alpha = 0.14f), colors.brandPurple)
                                            notice.title?.takeIf { it.isNotBlank() }?.let {
                                                Text(it, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                            }
                                            Text(notice.body, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                        }
                                    }
                                }
                            }
                        }

                        MpProfileTab.LEDGER -> {
                            val ledger = detail?.openLedger
                            item {
                                if (ledger == null || (ledger.totalExpenses == null && ledger.expenses.isEmpty())) {
                                    DDCard(elevation = 0.dp) {
                                        Text("House of Commons expense ledger data is currently syncing for this MP.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        ledger.totalExpenses?.let { total ->
                                            DDCard(elevation = 0.dp) {
                                                Text("PUBLIC EXPENSE DISCLOSURES", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                                Text(String.format(Locale.CANADA, "$%,.0f CAD", total), style = DDTheme.typography.statValue, color = colors.textPrimary)
                                                ledger.period?.let { Text(it, style = DDTheme.typography.caption, color = colors.textSecondary) }
                                            }
                                        }
                                        ledger.expenses.take(12).forEach { exp ->
                                            DDCard(elevation = 0.dp) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(exp.category, style = DDTheme.typography.bodySecondary, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                                        Text(exp.quarter, style = DDTheme.typography.caption, color = colors.textSecondary)
                                                    }
                                                    Text(String.format(Locale.CANADA, "$%,.0f", exp.amount), fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        MpProfileTab.BIO -> {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    DDCard(elevation = 0.dp) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            mp.details?.parliamentaryRole?.takeIf { it.isNotBlank() }?.let {
                                                Text(it, style = DDTheme.typography.cardTitle, color = colors.brandPurple)
                                            }
                                            Text(
                                                text = mp.details?.biography?.takeIf { it.isNotBlank() }
                                                    ?: "Member of Parliament representing ${mp.district ?: "Canada"}.",
                                                style = DDTheme.typography.bodySecondary,
                                                color = colors.textPrimary,
                                            )
                                            mp.website?.takeIf { it.isNotBlank() }?.let { url ->
                                                TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                                                    Text("Official Parliamentary Website →", color = colors.brandPurple, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }

                                    DDCard(elevation = 0.dp) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("ARE YOU ${mp.name.uppercase()}?", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                            Text(
                                                "Verified MPs can publish riding notices, answer constituent questions, and share official bill positions.",
                                                style = DDTheme.typography.caption,
                                                color = colors.textSecondary,
                                            )
                                            claimStatus?.let { Text(it, style = DDTheme.typography.caption, color = colors.green) }
                                            if (showClaimForm) {
                                                OutlinedTextField(
                                                    value = claimNote,
                                                    onValueChange = { claimNote = it },
                                                    label = { Text("Optional note for verification") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                DDChunkyButton(
                                                    text = "Send Verification to @parl.gc.ca",
                                                    onClick = {
                                                        onInitiateClaim(claimNote)
                                                        showClaimForm = false
                                                    },
                                                )
                                            } else {
                                                DDSecondaryButton(
                                                    text = "Claim this MP Profile",
                                                    onClick = { if (!isAuthenticated) onRequireSignIn() else showClaimForm = true },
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

            // Sticky Bottom Contact Capsule (matching iOS MPScoreDetailView safeAreaInset)
            mp.resolvedEmail?.let { email ->
                DDLedgerDivider()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Surface(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                            runCatching { context.startActivity(intent) }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = colors.textPrimary,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null, tint = colors.onPrimaryFill, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Contact $firstName", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = colors.onPrimaryFill)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreeThingsRow(
    label: String,
    value: String? = null,
    unit: String? = null,
    placeholder: String = "—",
) {
    val colors = DDTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        if (!value.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(value, fontSize = 23.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
                if (!unit.isNullOrBlank()) {
                    Text(unit, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.slate400, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
        } else {
            Text(placeholder, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
        }
    }
}

@Composable
private fun MpVoteComparisonCard(
    firstName: String,
    vote: MpBillVote,
    userChoice: VoteChoice?,
    onClick: (() -> Unit)?,
) {
    val colors = DDTheme.colors
    val mpChoice = normalizeMpVote(vote.mpVote)
    val disagreed = voteDisagreedWithArea(vote)
    val agreed = voteAgreedWithArea(vote)

    val mpLabel = when (mpChoice) {
        "YES" -> "Yes"
        "NO" -> "No"
        else -> "Didn't vote"
    }
    val mpColor = when (mpChoice) {
        "YES" -> colors.voteYes
        "NO" -> colors.voteNo
        else -> colors.slate400
    }

    val areaLabel = when {
        (vote.districtVoteCount ?: 0) <= 0 -> "No votes"
        (vote.districtYesPercent ?: 0) > (vote.districtNoPercent ?: 0) -> "${vote.districtYesPercent ?: 0}% Yes"
        (vote.districtNoPercent ?: 0) > (vote.districtYesPercent ?: 0) -> "${vote.districtNoPercent ?: 0}% No"
        else -> "Split"
    }
    val areaColor = when {
        (vote.districtVoteCount ?: 0) <= 0 -> colors.textSecondary
        (vote.districtYesPercent ?: 0) > (vote.districtNoPercent ?: 0) -> colors.voteYes
        (vote.districtNoPercent ?: 0) > (vote.districtYesPercent ?: 0) -> colors.voteNo
        else -> colors.textSecondary
    }

    val youLabel = when (userChoice) {
        VoteChoice.YES -> "Yes"
        VoteChoice.NO -> "No"
        VoteChoice.ABSTAIN -> "Abstain"
        null -> "—"
    }
    val youColor = when (userChoice) {
        VoteChoice.YES -> colors.voteYes
        VoteChoice.NO -> colors.voteNo
        else -> colors.textSecondary
    }

    DDCard(
        cornerRadius = 18.dp,
        borderColor = if (disagreed) colors.red.copy(alpha = 0.45f) else colors.cardEdge,
        elevation = 0.dp,
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = vote.billTitle ?: vote.billId ?: "Parliamentary vote",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOfNotNull(
                        vote.billId?.let { "Bill $it" },
                        vote.date?.take(10),
                    ).joinToString(" · ")
                    if (meta.isNotEmpty()) {
                        Text(meta, fontSize = 12.sp, color = colors.textSecondary)
                    }
                }
                Spacer(modifier = Modifier.size(8.dp))
                when {
                    agreed -> DDPillBadge("Agreed", colors.green.copy(alpha = 0.14f), colors.green)
                    disagreed -> DDPillBadge("Against area", colors.red.copy(alpha = 0.14f), colors.red)
                    mpChoice == null -> DDPillBadge("Didn't vote", colors.secondaryBackground, colors.slate400)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VoteCompareCell(firstName, mpLabel, mpColor, Modifier.weight(1f))
                VoteCompareCell("Area", areaLabel, areaColor, Modifier.weight(1f))
                VoteCompareCell("You", youLabel, youColor, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun VoteCompareCell(title: String, value: String, valueColor: Color, modifier: Modifier) {
    val colors = DDTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.secondaryBackground)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun normalizeMpVote(raw: String?): String? = when (raw?.trim()?.uppercase()) {
    "YES", "YEA", "FOR" -> "YES"
    "NO", "NAY", "AGAINST" -> "NO"
    else -> null
}

private fun areaMajority(vote: MpBillVote): String? {
    if ((vote.districtVoteCount ?: 0) <= 0) return null
    val y = vote.districtYesPercent ?: 0
    val n = vote.districtNoPercent ?: 0
    return when {
        y > n -> "YES"
        n > y -> "NO"
        else -> null
    }
}

private fun voteAgreedWithArea(vote: MpBillVote): Boolean {
    val mp = normalizeMpVote(vote.mpVote) ?: return false
    val area = areaMajority(vote) ?: return false
    return mp == area
}

private fun voteDisagreedWithArea(vote: MpBillVote): Boolean {
    val mp = normalizeMpVote(vote.mpVote) ?: return false
    val area = areaMajority(vote) ?: return false
    return mp != area
}
