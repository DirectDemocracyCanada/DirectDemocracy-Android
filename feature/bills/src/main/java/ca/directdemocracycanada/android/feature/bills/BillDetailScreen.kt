package ca.directdemocracycanada.android.feature.bills

import android.net.Uri
import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.directdemocracycanada.android.core.designsystem.DDBillNumberTile
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDLedgerDivider
import ca.directdemocracycanada.android.core.designsystem.DDLedgerGroupCard
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.designsystem.DDVoteActionBar
import ca.directdemocracycanada.android.core.model.BillDetailStage
import ca.directdemocracycanada.android.core.model.BillJurisdiction
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillDetailScreen(
    externalBillId: String,
    parliamentSession: String?,
    onBack: () -> Unit,
    onRequireSignIn: () -> Unit,
    viewModel: BillDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var stagesExpanded by remember(externalBillId) { mutableStateOf(false) }

    LaunchedEffect(externalBillId, parliamentSession) {
        viewModel.load(externalBillId, parliamentSession)
    }

    val breakdownScript = remember(state.detail, state.deepDive) {
        state.detail?.let { BillBreakdownScriptFactory.from(it, state.deepDive) }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(BillJurisdiction.billLabel(externalBillId), style = DDTheme.typography.cardTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.detail != null) {
                        IconButton(onClick = { viewModel.toggleFollow(onRequireSignIn) }) {
                            Icon(
                                imageVector = if (state.isFollowing) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                contentDescription = if (state.isFollowing) "Unfollow bill" else "Follow bill updates",
                                tint = if (state.isFollowing) colors.brandPurple else colors.textPrimary,
                            )
                        }
                        IconButton(
                            onClick = {
                                val d = state.detail ?: return@IconButton
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${BillJurisdiction.billLabel(d.billNumber)}: ${d.displayHeadline}\nhttps://www.directdemocracycanada.ca/bills/${Uri.encode(d.externalBillId?.takeIf { it.isNotBlank() } ?: d.id)}" +
                                            (d.parliamentSession?.let { "?session=${Uri.encode(it)}" } ?: ""),
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share bill"))
                            },
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share bill", tint = colors.textPrimary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textPrimary,
                    navigationIconContentColor = colors.textPrimary,
                ),
            )
        },
        bottomBar = {
            val detail = state.detail
            if (detail != null) {
                Surface(
                    color = colors.cardBackground,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val closedNote = detail.closedNote
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.userChoice?.let { "Your vote: ${it.displayLabel}" }
                                    ?: closedNote?.let { "$it. Voting is closed." }
                                    ?: "Should ${BillJurisdiction.billLabel(detail.billNumber)} become law?",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.userChoice != null) colors.green else colors.textSecondary,
                            )
                            if (state.userChoice != null) {
                                Text(
                                    text = if (closedNote == null) "Tap to change" else "Voting is closed",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.brandPurple,
                                )
                            }
                        }
                        state.errorMessage?.let { err ->
                            Text(
                                text = err,
                                style = DDTheme.typography.caption,
                                color = colors.red,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (closedNote == null) DDVoteActionBar(
                            selectedChoice = state.userChoice?.apiValue,
                            isSubmitting = state.isVoting,
                            onVote = { choice -> viewModel.castVote(choice, onRequireSignIn) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.brandPurple)
                }
            }

            state.detail == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = state.errorMessage ?: "Bill details unavailable.",
                            style = DDTheme.typography.body,
                            color = colors.red,
                        )
                        DDSecondaryButton(
                            text = "Try again",
                            onClick = { viewModel.load(externalBillId, parliamentSession, force = true) },
                        )
                    }
                }
            }

            else -> {
                val detail = state.detail!!
                val deepDive = state.deepDive
                val jurisdiction = BillJurisdiction.of(detail.billNumber)
                val jurTint = Color(jurisdiction.tintHex)
                val plainSummary = detail.analysis?.aiSummary?.takeIf { it.isNotBlank() }
                    ?: detail.analysis?.summary?.takeIf { it.isNotBlank() }
                    ?: detail.analysis?.shortSummary?.takeIf { it.isNotBlank() }
                    ?: detail.officialNote?.takeIf { it.isNotBlank() }
                val stages = detail.progress?.stages.orEmpty()

                val realQuestionText = deepDive?.realQuestion?.takeIf { it.isNotBlank() }
                val deepDiveSides = deepDive?.sides
                val hasRealQuestion = realQuestionText != null
                val hasParts = deepDive != null && deepDive.parts.isNotEmpty()
                val hasDisputes = deepDive != null && deepDive.disputes.isNotEmpty()
                val hasIfYou = deepDive != null && deepDive.ifYou.isNotEmpty()
                val hasSides = deepDiveSides != null && (deepDiveSides.forActors.isNotEmpty() || deepDiveSides.againstActors.isNotEmpty())
                val hasTimeline = deepDive != null && deepDive.timeline.isNotEmpty()
                val hasStillUnknown = deepDive != null && deepDive.stillUnknown.isNotEmpty()
                val hasTransparency = deepDive != null && (deepDive.sources.isNotEmpty() || deepDive.conflicts.isNotEmpty())

                // Compute LazyColumn item indices dynamically for the website-matched jump strip
                var cursor = 0
                val headerIdx = cursor++
                val jumpNavIdx = if (deepDive != null) cursor++ else -1
                val questionIdx = if (hasRealQuestion) cursor++ else -1
                val debateIdx = if (breakdownScript != null) cursor++ else -1
                val changesIdx = if (hasParts) cursor++ else -1
                val fightIdx = if (hasDisputes) cursor++ else -1
                val forYouIdx = cursor++ // IfYou scenarios + UnifiedImpactCard
                val sidesIdx = if (hasSides) cursor++ else -1
                val timelineIdx = if (stages.isNotEmpty() || hasTimeline) cursor++ else -1

                val jumpTargets = remember(questionIdx, debateIdx, changesIdx, fightIdx, forYouIdx, sidesIdx, timelineIdx) {
                    buildList {
                        if (questionIdx >= 0) add("Question" to questionIdx)
                        if (debateIdx >= 0) add("Both sides" to debateIdx)
                        if (changesIdx >= 0) add("Changes" to changesIdx)
                        if (fightIdx >= 0) add("The debate" to fightIdx)
                        add("For you" to forYouIdx)
                        if (sidesIdx >= 0) add("Who's who" to sidesIdx)
                        if (timelineIdx >= 0) add("Timeline" to timelineIdx)
                    }
                }

                val activeJumpIdx by remember(jumpTargets) {
                    derivedStateOf {
                        val firstVis = listState.firstVisibleItemIndex
                        val matched = jumpTargets.indexOfLast { (_, target) -> firstVis >= target }
                        if (matched >= 0) matched else 0
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(
                            Brush.verticalGradient(
                                listOf(jurTint.copy(alpha = 0.07f), colors.background, colors.background),
                            ),
                        ),
                    contentPadding = PaddingValues(horizontal = spacing.screenInset, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header (Legislature + Bill Tile + Title + StatusLine / Official Title Disclaimer)
                    item(key = "header") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = jurTint.copy(alpha = 0.12f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = jurTint, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "${jurisdiction.bandTitle} · ${jurisdiction.houseName}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = jurTint,
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    detail.parliamentSession?.takeIf { it.isNotBlank() }?.let { sess ->
                                        Text("Session $sess", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = jurTint)
                                    }
                                }
                            }

                            if (state.isVisitorJurisdiction) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.streakOrange.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = "You're viewing ${jurisdiction.fullName} from outside this ${if (jurisdiction.isTerritory) "territory" else "province"}. You can still vote — it's tracked separately from local resident totals.",
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                DDBillNumberTile(billNumber = detail.billNumber, size = 48.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = detail.displayHeadline,
                                        style = DDTheme.typography.displayTitle,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = deepDive?.statusLine?.takeIf { it.isNotBlank() } ?: jurisdiction.affectsLine,
                                        style = DDTheme.typography.caption,
                                        color = colors.textSecondary,
                                    )
                                }
                            }

                            // Fallback plain summary right under title when /deep-dive isn't available yet
                            if (!hasRealQuestion && !plainSummary.isNullOrBlank()) {
                                Text(
                                    text = plainSummary,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = colors.textPrimary.copy(alpha = 0.92f),
                                )
                            }

                            if (!detail.title.equals(detail.displayHeadline, ignoreCase = true)) {
                                Text(
                                    text = "Official title: ${detail.title}. AI-assisted summary, not legal advice.",
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }

                    // In-Page Jump Strip ("On this page": 1 Question · 2 Both sides · 3 Changes · 4 The debate ...)
                    if (deepDive != null && jumpTargets.size > 1) {
                        item(key = "jump_nav") {
                            BillJumpNavStrip(
                                items = jumpTargets,
                                activeSectionIndex = activeJumpIdx,
                                onJumpToIndex = { targetIdx ->
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(targetIdx)
                                    }
                                },
                            )
                        }
                    }

                    // Section 1 — THE REAL QUESTION + Debate Heat Pill
                    if (realQuestionText != null && deepDive != null) {
                        item(key = "question") {
                            RealQuestionCard(
                                realQuestion = realQuestionText,
                                plainSummary = deepDive.plainSummary?.takeIf { it.isNotBlank() } ?: plainSummary,
                                debateLevel = deepDive.debateLevel,
                                debateNote = deepDive.debateNote,
                                onHearBothSides = {
                                    if (debateIdx >= 0) {
                                        coroutineScope.launch { listState.animateScrollToItem(debateIdx) }
                                    }
                                },
                            )
                        }
                    }

                    // Section 2 — Inline Website-Matched "Hear both sides" Interactive Two-Beaver Card
                    if (breakdownScript != null) {
                        item(key = "debate") {
                            HearBothSidesCard(
                                script = breakdownScript,
                                closedNote = state.detail?.closedNote,
                                currentVote = state.userChoice,
                                isVoting = state.isVoting,
                                onVote = { choice -> viewModel.castVote(choice.apiValue, onRequireSignIn) },
                                onFinish = viewModel::recordDebateXp,
                                xpAwarded = state.debateXpAwarded,
                                onScrollToChanges = {
                                    val target = if (changesIdx >= 0) changesIdx else forYouIdx
                                    coroutineScope.launch { listState.animateScrollToItem(target) }
                                },
                            )
                        }
                    }

                    // Section 3 — "What actually changes" (Legislative parts + In force dates)
                    if (hasParts) {
                        item(key = "changes") {
                            WhatActuallyChangesSection(parts = deepDive!!.parts)
                        }
                    }

                    // Section 4 — "The debate" (Numbered interactive dispute tabs: 01, 02, 03, 04)
                    if (hasDisputes) {
                        item(key = "fight") {
                            TheDebateTabsCard(disputes = deepDive!!.disputes)
                        }
                    }

                    // Section 5 — "What it means for you" (Persona scenarios + Unified Household/Personalize card)
                    item(key = "for_you") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (hasIfYou) {
                                IfYouScenariosSection(scenarios = deepDive!!.ifYou)
                            }
                            UnifiedImpactCard(
                                averageCanadian = detail.analysis?.averageCanadian?.takeIf { it.isNotBlank() },
                                fallbackSummary = plainSummary,
                                personalSummary = state.personalSummary?.takeIf { it.isNotBlank() },
                                isLoadingPersonal = state.isLoadingPersonalSummary,
                                personalError = state.personalSummaryError,
                                onGeneratePersonal = { viewModel.requestPersonalSummary(onRequireSignIn) },
                            )
                        }
                    }

                    // Section 6 — "Who's on each side" (Named stakeholders For & Against)
                    if (hasSides && deepDiveSides != null) {
                        item(key = "sides") {
                            WhosOnEachSideSection(sides = deepDiveSides)
                        }
                    }

                    // Section 7 & 8 — "Where it is" (Compact 1-line stage bar) + "How it got here" (Chronological timeline)
                    if (stages.isNotEmpty() || hasTimeline) {
                        item(key = "timeline") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (stages.isNotEmpty()) {
                                    CompactParliamentStageBar(
                                        stages = stages,
                                        expanded = stagesExpanded,
                                        onToggle = { stagesExpanded = !stagesExpanded },
                                    )
                                }
                                if (hasTimeline) {
                                    HowItGotHereTimelineCard(events = deepDive!!.timeline)
                                }
                            }
                        }
                    }

                    // Section 9 — "Still unknown"
                    if (hasStillUnknown) {
                        item(key = "still_unknown") {
                            StillUnknownCard(items = deepDive!!.stillUnknown)
                        }
                    }

                    // Public MP Opinions (when MPs have posted positions)
                    if (state.mpOpinions.isNotEmpty()) {
                        item(key = "mp_opinions_header") {
                            Text(
                                text = "MP Positions (${state.mpOpinions.size})",
                                style = DDTheme.typography.sectionTitle,
                                color = colors.textPrimary,
                            )
                        }
                        items(state.mpOpinions, key = { it.id }) { opinion ->
                            val posColor = when (opinion.position.uppercase()) {
                                "SUPPORT", "YES" -> colors.voteYes
                                "OPPOSE", "NO" -> colors.voteNo
                                else -> colors.streakOrange
                            }
                            DDCard(cornerRadius = 16.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(opinion.mpProfile.name, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                            val meta = listOfNotNull(opinion.mpProfile.party, opinion.mpProfile.districtDisplay).joinToString(" · ")
                                            if (meta.isNotBlank()) {
                                                Text(meta, style = DDTheme.typography.caption, color = colors.textSecondary)
                                            }
                                        }
                                        DDPillBadge(opinion.position.uppercase(), posColor.copy(alpha = 0.16f), posColor)
                                    }
                                    if (opinion.body.isNotBlank()) {
                                        Text(opinion.body, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    // Section 12 — Expandable "How we built this page" (Sources & Disagreements)
                    if (hasTransparency) {
                        item(key = "transparency") {
                            HowWeBuiltThisPageCard(
                                sources = deepDive!!.sources,
                                conflicts = deepDive.conflicts,
                                generatedAt = state.deepDiveGeneratedAt,
                            )
                        }
                    }

                    // Grouped Community Pulse ("How Canadians & your MP stand") + Sponsor + LEGISinfo Source
                    item(key = "ledger_footer") {
                        val voted = state.userChoice != null
                        val stats = detail.statistics
                        val hasSourceUrl = !detail.legisinfoUrl.isNullOrBlank()
                        val sponsorName = detail.sponsor?.knownName
                        val sponsorMeta = listOfNotNull(detail.sponsor?.role, detail.sponsor?.party)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")

                        DDLedgerGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = voted) { viewModel.openAfterVoteSheet() }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = if (voted) Icons.Default.CheckCircle else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = if (voted) colors.green else colors.brandPurple,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "How Canadians & your MP stand",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                        )
                                    }
                                    Text(
                                        text = if (voted) "Compare →" else "Vote below",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (voted) colors.green else colors.brandPurple,
                                    )
                                }

                                if (voted && stats != null && stats.resolvedTotal > 0) {
                                    val yesPct = stats.yesPercentage.toInt().coerceIn(0, 100)
                                    val noPct = stats.noPercentage.toInt().coerceIn(0, 100 - yesPct)
                                    val absPct = (100 - yesPct - noPct).coerceAtLeast(0)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.secondaryBackground),
                                    ) {
                                        if (yesPct > 0) Box(modifier = Modifier.weight(yesPct.toFloat()).fillMaxSize().background(colors.voteYes))
                                        if (noPct > 0) Box(modifier = Modifier.weight(noPct.toFloat()).fillMaxSize().background(colors.voteNo))
                                        if (absPct > 0) Box(modifier = Modifier.weight(absPct.toFloat()).fillMaxSize().background(colors.streakOrange))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("$yesPct% Yes", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.voteYes)
                                        Text("$noPct% No", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.voteNo)
                                        Text("${stats.resolvedTotal} votes", fontSize = 11.sp, color = colors.textSecondary)
                                    }
                                } else {
                                    Text(
                                        text = if (voted) {
                                            "Tap to compare your vote with your riding, your MP, and Canada."
                                        } else {
                                            "What others think opens after you vote, so it can't sway you."
                                        },
                                        style = DDTheme.typography.caption,
                                        color = colors.textSecondary,
                                    )
                                }
                            }

                            if (sponsorName != null) {
                                DDLedgerDivider()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text("Who's behind it", fontSize = 11.sp, color = colors.textSecondary)
                                    Text(
                                        text = if (sponsorMeta.isNotBlank()) "$sponsorName · $sponsorMeta" else sponsorName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                    )
                                }
                            }

                            DDLedgerDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = hasSourceUrl) {
                                        detail.legisinfoUrl?.let { url -> runCatching { uriHandler.openUri(url) } }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Official parliamentary text", fontSize = 11.sp, color = colors.textSecondary)
                                    Text(
                                        text = "Read the official text on ${jurisdiction.officialSourceName}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hasSourceUrl) colors.brandPurple else colors.textPrimary,
                                    )
                                }
                                if (hasSourceUrl) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open official source",
                                        tint = colors.brandPurple,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Quiet 1-line privacy footer
                    item(key = "privacy_note") {
                        Text(
                            text = "Your ballot is anonymous in public tallies and saved to your civic record.",
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }
    }

    if (state.needsAiConsentPrompt) {
        PersonalAiConsentDialog(
            onAllow = viewModel::confirmAiConsentAndGenerate,
            onDismiss = viewModel::dismissAiConsentPrompt,
        )
    }

    if (state.showVoteMoment && state.userChoice != null && state.detail != null) {
        BillVoteMomentDialog(
            billNumber = BillJurisdiction.billLabel(state.detail!!.billNumber),
            choice = state.userChoice!!,
            afterVote = state.afterVoteSummary,
            onSeeComparison = { viewModel.dismissVoteMoment(openAfterVote = true) },
            onDone = { viewModel.dismissVoteMoment(openAfterVote = false) },
        )
    }

    if (state.showAfterVoteSheet) {
        AfterVoteSheet(
            summary = state.afterVoteSummary,
            isLoading = state.isLoadingAfterVote,
            isTogglingAlert = state.isTogglingMpAlert,
            onToggleMpAlert = viewModel::toggleMpVoteAlert,
            onDismiss = viewModel::dismissAfterVoteSheet,
        )
    }
}

@Composable
private fun CompactParliamentStageBar(
    stages: List<BillDetailStage>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = DDTheme.colors
    val completedCount = stages.count { it.completed == true }
    val currentStage = stages.firstOrNull { it.completed != true }?.name ?: stages.last().name

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.cardEdge),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Where it is · $currentStage",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "$completedCount of ${stages.size} done",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.brandPurple,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.brandPurple,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                stages.forEachIndexed { i, stage ->
                    val done = stage.completed == true
                    val active = !done && i == completedCount
                    val segColor = when {
                        done -> colors.green
                        active -> colors.brandPurple
                        else -> colors.borderSubtle
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(segColor),
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    stages.forEach { st ->
                        val done = st.completed == true
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (done) colors.green else colors.borderSubtle,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = st.name,
                                fontSize = 12.sp,
                                fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (done) colors.textPrimary else colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedImpactCard(
    averageCanadian: String?,
    fallbackSummary: String?,
    personalSummary: String?,
    isLoadingPersonal: Boolean,
    personalError: String?,
    onGeneratePersonal: () -> Unit,
) {
    val colors = DDTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.cardEdge),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (personalSummary != null) "TAILORED TO YOUR PROFILE" else "TYPICAL HOUSEHOLD IMPACT",
                    style = DDTheme.typography.statLabel,
                    color = if (personalSummary != null) colors.brandPurple else colors.textSecondary,
                )
                when {
                    isLoadingPersonal -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.brandPurple)
                            Text("Analyzing how this bill affects you…", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                        }
                    }

                    personalSummary != null -> {
                        Text(personalSummary, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                    }

                    averageCanadian != null -> {
                        Text(averageCanadian, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                    }

                    fallbackSummary != null -> {
                        Text(
                            text = "Generate a tailored impact note based on your riding, household, and work profile.",
                            style = DDTheme.typography.bodySecondary,
                            color = colors.textSecondary,
                        )
                    }

                    else -> {
                        Text(
                            text = "Get a plain-language breakdown tailored to your riding, household, and work profile.",
                            style = DDTheme.typography.bodySecondary,
                            color = colors.textSecondary,
                        )
                    }
                }
                personalError?.let { err ->
                    Text(err, style = DDTheme.typography.caption, color = colors.red)
                }
            }

            HorizontalDivider(color = colors.borderSubtle)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.secondaryBackground.copy(alpha = 0.65f))
                    .clickable(enabled = !isLoadingPersonal && personalSummary == null) { onGeneratePersonal() }
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = colors.brandPurple,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (personalSummary != null) "Tailored to your riding & profile" else "Want to know how this hits your household?",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (personalSummary == null && !isLoadingPersonal) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Personalize",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.brandPurple,
                    )
                }
            }
        }
    }
}
