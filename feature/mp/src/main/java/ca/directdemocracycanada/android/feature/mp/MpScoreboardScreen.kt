package ca.directdemocracycanada.android.feature.mp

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDEmptyState
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCapsuleSwitch
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCircleButton
import ca.directdemocracycanada.android.core.designsystem.DDLedgerDivider
import ca.directdemocracycanada.android.core.designsystem.DDLedgerGroupCard
import ca.directdemocracycanada.android.core.designsystem.DDLedgerSectionTitle
import ca.directdemocracycanada.android.core.designsystem.DDLedgerTopBand
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.MpPartyPalette

/**
 * Port of iOS MPScoreboardView + MPScoreboardView+Board ("B · Ledger"):
 * - Dark top band fading smoothly behind header, capsule switch, and hero card
 * - "Your MP": Hero scorecard, 3 quick-action grouped card, Top Rated grouped ledger, By-Party Hemicycle
 * - "All MPs": Search bar, removable party filter pill, Rated + Awaiting Votes grouped ledgers
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MpScoreboardScreen(
    onOpenBill: (externalBillId: String, parliamentSession: String?) -> Unit = { _, _ -> },
    onOpenBills: () -> Unit = {},
    onRequireSignIn: () -> Unit = {},
    openPortalExternal: Boolean = false,
    onPortalExternalConsumed: () -> Unit = {},
    openMpNameExternal: String? = null,
    onMpNameExternalConsumed: () -> Unit = {},
    viewModel: MpScoreboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    var showPortalSheet by remember { mutableStateOf(false) }
    var showPartyMenu by remember { mutableStateOf(false) }

    LaunchedEffect(openPortalExternal) {
        if (openPortalExternal && state.isVerifiedMpOrAdmin) {
            viewModel.loadPortalInbox()
            showPortalSheet = true
            onPortalExternalConsumed()
        }
    }

    LaunchedEffect(openMpNameExternal) {
        if (!openMpNameExternal.isNullOrBlank()) {
            viewModel.openMpByName(openMpNameExternal)
            onMpNameExternalConsumed()
        }
    }

    val totalCount = state.allMps.size
    val ratedCount = state.ratedAllMps.size
    val awaitingCount = state.awaitingAllMps.size

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.loadAllMps(forceRefresh = true, isPullRefresh = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            // Dark grey top band fading behind header, switch, and hero card (exact iOS ledgerTopBandBackground)
            item {
                DDLedgerTopBand(fadeHeight = 56.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenInset)
                            .padding(top = 6.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Header row: "343 MPs · X rated" + Search & Party Filter circles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (totalCount > 0) "$totalCount MPs · $ratedCount rated" else "House of Commons",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                                if (state.isVerifiedMpOrAdmin) {
                                    Surface(
                                        onClick = {
                                            viewModel.loadPortalInbox()
                                            showPortalSheet = true
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.brandPurple,
                                        modifier = Modifier.padding(top = 6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.Default.AccountBalance, contentDescription = null, tint = colors.onInk, modifier = Modifier.size(13.dp))
                                            Text("MP Portal", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onInk)
                                        }
                                    }
                                }
                            }
                            DDLedgerCircleButton(
                                icon = Icons.Default.Search,
                                contentDescription = "Search MPs",
                                onClick = { viewModel.selectSegment(MpBoardSegment.ALL_MPS) },
                            )
                            Box {
                                DDLedgerCircleButton(
                                    icon = Icons.Default.FilterList,
                                    contentDescription = "Filter by party",
                                    showActiveDot = state.selectedPartyFilter != null,
                                    onClick = { showPartyMenu = true },
                                )
                                DropdownMenu(
                                    expanded = showPartyMenu,
                                    onDismissRequest = { showPartyMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All parties") },
                                        trailingIcon = if (state.selectedPartyFilter == null) {
                                            { Icon(Icons.Default.Check, contentDescription = null, tint = colors.brandPurple) }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            showPartyMenu = false
                                            viewModel.showPartyInAll(null)
                                        },
                                    )
                                    state.partySeats.forEach { seat ->
                                        DropdownMenuItem(
                                            text = { Text("${seat.party} (${seat.count})") },
                                            trailingIcon = if (state.selectedPartyFilter == seat.party) {
                                                { Icon(Icons.Default.Check, contentDescription = null, tint = colors.brandPurple) }
                                            } else {
                                                null
                                            },
                                            onClick = {
                                                showPartyMenu = false
                                                viewModel.showPartyInAll(seat.party)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        DDLedgerCapsuleSwitch(
                            options = listOf(
                                MpBoardSegment.YOUR_MP to MpBoardSegment.YOUR_MP.label,
                                MpBoardSegment.ALL_MPS to MpBoardSegment.ALL_MPS.label,
                            ),
                            selected = state.segment,
                            onSelect = viewModel::selectSegment,
                            onDarkBand = true,
                        )

                        // Hero card sits right on the dark band fade just like iOS!
                        if (!state.isLoading && state.errorMessage == null && state.segment == MpBoardSegment.YOUR_MP) {
                            val yourMp = state.yourMp
                            if (yourMp != null) {
                                MpBoardYourMpCard(
                                    mp = yourMp,
                                    rank = state.rankOf(yourMp),
                                    totalMps = totalCount,
                                    onOpen = { viewModel.openMp(yourMp, initialTabIndex = 0) },
                                    onVoteBills = onOpenBills,
                                )
                            } else {
                                DDCard(
                                    cornerRadius = spacing.heroCardCorner,
                                    elevation = if (colors.isDark) 0.dp else 8.dp,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Find your MP",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = if (state.isAuthenticated) {
                                                "Add your Canadian postal code in Account settings to see who represents you and how they vote."
                                            } else {
                                                "Sign in with your riding to see who your MP is and how closely they vote with your area."
                                            },
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp,
                                            color = colors.textSecondary,
                                        )
                                        Surface(
                                            onClick = {
                                                if (state.isAuthenticated) viewModel.selectSegment(MpBoardSegment.ALL_MPS)
                                                else onRequireSignIn()
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.textPrimary,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 11.dp)) {
                                                Text(
                                                    text = if (state.isAuthenticated) "Browse All 343 MPs" else "Sign In to Find My MP",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onPrimaryFill,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (state.segment == MpBoardSegment.ALL_MPS) {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::onSearchChanged,
                                placeholder = { Text("Name or riding") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.textSecondary) },
                                trailingIcon = if (state.searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { viewModel.onSearchChanged("") }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                                        }
                                    }
                                } else {
                                    null
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colors.cardBackground,
                                    unfocusedContainerColor = colors.cardBackground,
                                    focusedBorderColor = colors.brandPurple,
                                    unfocusedBorderColor = colors.cardEdge,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            when {
                state.isLoading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brandPurple)
                        }
                    }
                }

                state.errorMessage != null -> {
                    item {
                        DDCard(modifier = Modifier.padding(horizontal = spacing.screenInset)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Couldn't load MPs", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text(state.errorMessage!!, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                DDSecondaryButton(text = "Try again", onClick = { viewModel.loadAllMps(forceRefresh = true) })
                            }
                        }
                    }
                }

                state.segment == MpBoardSegment.YOUR_MP -> {
                    // Quick Actions Grouped Card right under Your MP (matches iOS yourMPActions)
                    state.yourMp?.let { mp ->
                        val first = mp.name.trim().substringBefore(" ").ifBlank { mp.name }
                        item {
                            DDLedgerGroupCard(modifier = Modifier.padding(horizontal = spacing.screenInset)) {
                                MpBoardActionRow(
                                    icon = Icons.Default.CheckCircle,
                                    title = "How $first votes",
                                    subtitle = "Their vote next to your area's, bill by bill",
                                    onClick = { viewModel.openMp(mp, initialTabIndex = 0) },
                                )
                                DDLedgerDivider()
                                MpBoardActionRow(
                                    icon = Icons.Default.Description,
                                    title = "Stands & biography",
                                    subtitle = "Verified platform positions and parliamentary role",
                                    onClick = { viewModel.openMp(mp, initialTabIndex = 1) },
                                )
                                DDLedgerDivider()
                                MpBoardActionRow(
                                    icon = Icons.Default.AccountBalanceWallet,
                                    title = "Expenses & disclosures",
                                    subtitle = "House of Commons Open Ledger data",
                                    onClick = { viewModel.openMp(mp, initialTabIndex = 4) },
                                )
                            }
                        }
                    }

                    // Highest Rated MPs Grouped Ledger Card
                    val ranked = state.topRankedMps
                    if (ranked.isNotEmpty() || awaitingCount > 0) {
                        item {
                            Column(
                                modifier = Modifier.padding(horizontal = spacing.screenInset),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DDLedgerSectionTitle(
                                    title = if (ranked.isNotEmpty()) "Highest rated" else "Scoreboard",
                                    countText = "$ratedCount rated",
                                )
                                DDLedgerGroupCard {
                                    ranked.forEachIndexed { idx, mp ->
                                        if (idx > 0) DDLedgerDivider()
                                        MpBoardRow(
                                            mp = mp,
                                            rank = idx + 1,
                                            isYours = mp.id == state.yourMp?.id,
                                            onClick = { viewModel.openMp(mp) },
                                        )
                                    }
                                    if (awaitingCount > 0) {
                                        if (ranked.isNotEmpty()) DDLedgerDivider()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.showPartyInAll(null) }
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("Awaiting votes", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                                                Text("No constituent has rated these MPs yet", fontSize = 12.sp, color = colors.textSecondary)
                                            }
                                            Text("$awaitingCount", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // House of Commons "By party" Hemicycle Grouped Card
                    if (state.partySeats.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.padding(horizontal = spacing.screenInset),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DDLedgerSectionTitle(title = "By party")
                                MpHemicycleCard(
                                    partySeats = state.partySeats,
                                    totalSeats = totalCount,
                                    onPartyTap = { party -> viewModel.showPartyInAll(party) },
                                )
                            }
                        }
                    }
                }

                else -> {
                    // Active removable Party filter capsule (matches iOS allContent)
                    state.selectedPartyFilter?.let { activeParty ->
                        item {
                            Box(modifier = Modifier.padding(horizontal = spacing.screenInset)) {
                                Surface(
                                    onClick = { viewModel.onPartyFilterSelected(null) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.cardBackground,
                                    border = BorderStroke(1.dp, colors.cardEdge),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(Color(MpPartyPalette.colorHex(activeParty))),
                                        )
                                        Text(activeParty, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                        Icon(Icons.Default.Close, contentDescription = "Remove party filter", tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    val ratedFiltered = state.filteredRatedMps
                    val awaitingFiltered = state.filteredAwaitingMps

                    if (ratedFiltered.isEmpty() && awaitingFiltered.isEmpty()) {
                        item {
                            DDEmptyState(
                                icon = Icons.Default.Person,
                                title = "No matching MPs",
                                message = "Try clearing your search or choosing another party.",
                                primaryTitle = "Clear filters",
                                onPrimary = {
                                    viewModel.onSearchChanged("")
                                    viewModel.onPartyFilterSelected(null)
                                },
                                modifier = Modifier.padding(horizontal = spacing.screenInset),
                            )
                        }
                    }

                    if (ratedFiltered.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.padding(horizontal = spacing.screenInset),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DDLedgerSectionTitle(title = "Rated", countText = "${ratedFiltered.size}")
                                DDLedgerGroupCard {
                                    ratedFiltered.forEachIndexed { idx, mp ->
                                        if (idx > 0) DDLedgerDivider()
                                        MpBoardRow(
                                            mp = mp,
                                            rank = state.rankOf(mp),
                                            isYours = mp.id == state.yourMp?.id,
                                            onClick = { viewModel.openMp(mp) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (awaitingFiltered.isNotEmpty()) {
                        val shown = awaitingFiltered.take(state.awaitingVisibleCount)
                        val remaining = (awaitingFiltered.size - shown.size).coerceAtLeast(0)
                        item {
                            Column(
                                modifier = Modifier.padding(horizontal = spacing.screenInset),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DDLedgerSectionTitle(title = "Awaiting votes", countText = "${awaitingFiltered.size}")
                                DDLedgerGroupCard {
                                    shown.forEachIndexed { idx, mp ->
                                        if (idx > 0) DDLedgerDivider()
                                        MpBoardRow(
                                            mp = mp,
                                            rank = null,
                                            isYours = mp.id == state.yourMp?.id,
                                            onClick = { viewModel.openMp(mp) },
                                        )
                                    }
                                    if (remaining > 0) {
                                        DDLedgerDivider()
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = viewModel::showMoreAwaiting)
                                                .padding(vertical = 14.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Show ${minOf(30, remaining)} more",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary,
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
    }

    state.selectedMp?.let { mp ->
        MpDetailSheet(
            mp = mp,
            detail = state.selectedDetail,
            initialTabIndex = state.selectedMpInitialTabIndex,
            isLoading = state.isLoadingDetail,
            isAuthenticated = state.isAuthenticated,
            userVoteForBill = viewModel::userVoteForBill,
            questionStatus = state.questionSubmitMessage,
            claimStatus = state.claimStatusMessage,
            onOpenBill = onOpenBill,
            onAskQuestion = viewModel::submitQuestion,
            onUpvoteQuestion = viewModel::upvoteQuestion,
            onInitiateClaim = viewModel::initiateMpClaim,
            onRequireSignIn = onRequireSignIn,
            onDismiss = viewModel::closeMpSheet,
        )
    }

    if (showPortalSheet) {
        MpPortalSheet(
            threads = state.inboxThreads,
            isLoading = state.isLoadingPortal,
            statusMessage = state.portalStatusMessage,
            onPublishNotice = viewModel::publishNotice,
            onDismiss = { showPortalSheet = false },
        )
    }
}
