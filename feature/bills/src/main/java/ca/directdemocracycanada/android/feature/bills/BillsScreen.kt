package ca.directdemocracycanada.android.feature.bills

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDEmptyState
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCapsuleSwitch
import ca.directdemocracycanada.android.core.designsystem.DDLedgerDivider
import ca.directdemocracycanada.android.core.designsystem.DDLedgerGroupCard
import ca.directdemocracycanada.android.core.designsystem.DDLedgerSectionTitle
import ca.directdemocracycanada.android.core.designsystem.DDLedgerTopBand
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.BillJurisdiction

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsScreen(
    onOpenBill: (externalBillId: String, parliamentSession: String?) -> Unit,
    viewModel: BillsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    var showLegislatureSheet by remember { mutableStateOf(false) }
    var showSessionSheet by remember { mutableStateOf(false) }
    val homeProvince = remember(state.userProvince, state.userPostalCode) {
        BillJurisdiction.provinceLegislature(state.userProvince, state.userPostalCode)
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.loadBills(reset = true, isPullRefresh = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        // Dark Ledger Top Band matching iOS Bills B2 Ledger
        item {
            DDLedgerTopBand {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenInset, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = { showLegislatureSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.cardEdge),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(state.selectedJurisdiction.tintHex)),
                                )
                                Text(
                                    text = state.selectedJurisdiction.fullName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }

                        if (state.sessions.isNotEmpty()) {
                            Surface(
                                onClick = { showSessionSheet = true },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                                    Text(
                                        text = state.selectedSession?.let { "Session $it" } ?: "Current",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "${state.voteRecords.size} voted",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.bandDateInk,
                        )
                    }

                    DDLedgerCapsuleSwitch(
                        options = listOf(
                            BillsLedgerTab.UP_NEXT to BillsLedgerTab.UP_NEXT.label,
                            BillsLedgerTab.RECORD to "My Record (${state.voteRecords.size})",
                        ),
                        selected = state.selectedTab,
                        onSelect = viewModel::selectTab,
                        onDarkBand = true,
                    )

                    if (state.selectedTab == BillsLedgerTab.UP_NEXT) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::onSearchChanged,
                            placeholder = { Text("Search bills or bill number (e.g. C-5)…") },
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
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.loadBills(reset = true) }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (state.selectedTab == BillsLedgerTab.RECORD) {
            if (state.voteRecords.isEmpty()) {
                item {
                    DDEmptyState(
                        icon = Icons.Default.Description,
                        title = "No bills voted yet",
                        message = "Cast a Yes, No, or Abstain vote on any bill and it will appear here in your permanent civic record.",
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                    )
                }
            } else {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DDLedgerSectionTitle(title = "Your voting record", countText = "${state.voteRecords.size}")
                        DDLedgerGroupCard {
                            state.voteRecords.forEachIndexed { idx, rec ->
                                if (idx > 0) DDLedgerDivider()
                                VotingRecordRowCard(
                                    record = rec,
                                    onClick = { onOpenBill(rec.externalBillId ?: rec.billId, rec.parliamentSession) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Status pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenInset),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(null to "All", "ACTIVE" to "Active", "PASSED" to "Passed").forEach { (status, label) ->
                        val selected = state.selectedStatus == status
                        Surface(
                            onClick = { viewModel.onStatusSelected(status) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) colors.brandPurple else colors.cardBackground,
                            border = BorderStroke(1.dp, if (selected) colors.brandPurple else colors.cardEdge),
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) colors.onInk else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            // Compact single-row horizontal topic chip rail so live bills stay above the fold
            if (state.searchQuery.isBlank() && state.selectedSession == null) {
                item {
                    BillsTopicChipRow(
                        selectedCategory = state.selectedCategory,
                        onSelectCategory = viewModel::onCategorySelected,
                        horizontalPadding = PaddingValues(horizontal = spacing.screenInset),
                    )
                }
            }

            // Bills list states
            when {
                state.isLoading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colors.brandPurple)
                        }
                    }
                }

                state.errorMessage != null -> {
                    item {
                        DDCard(
                            modifier = Modifier.padding(horizontal = spacing.screenInset),
                            borderColor = colors.red.copy(alpha = 0.4f),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(text = state.errorMessage!!, style = DDTheme.typography.body, color = colors.red)
                                DDSecondaryButton(text = "Try again", onClick = { viewModel.loadBills(reset = true) })
                            }
                        }
                    }
                }

                state.bills.isEmpty() -> {
                    item {
                        DDEmptyState(
                            icon = Icons.Default.Description,
                            title = "No matching bills",
                            message = "Try clearing your topic filter or switching legislatures.",
                            modifier = Modifier.padding(horizontal = spacing.screenInset),
                        )
                    }
                }

                else -> {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = spacing.screenInset),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DDLedgerSectionTitle(
                                    title = buildString {
                                        append(state.selectedCategory ?: state.selectedJurisdiction.fullName)
                                        append(" bills")
                                    },
                                    countText = "${state.bills.size}",
                                    isLive = state.selectedSession == null,
                                    modifier = Modifier.weight(1f),
                                )
                                if (state.selectedCategory != null) {
                                    Surface(
                                        onClick = { viewModel.onCategorySelected(null) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.brandPurple.copy(alpha = 0.14f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text("Clear", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.brandPurple)
                                            Icon(Icons.Default.Close, contentDescription = "Clear topic", tint = colors.brandPurple, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }

                            DDLedgerGroupCard {
                                state.bills.forEachIndexed { idx, bill ->
                                    if (idx > 0) DDLedgerDivider()
                                    BillLedgerRowCard(
                                        bill = bill,
                                        userChoice = viewModel.voteForBill(bill),
                                        onClick = { onOpenBill(bill.billNumber, bill.parliamentSession) },
                                    )
                                }
                            }
                        }
                    }

                    if (state.hasMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.screenInset, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(color = colors.brandPurple, modifier = Modifier.size(28.dp))
                                } else {
                                    DDSecondaryButton(
                                        text = "Load more bills",
                                        onClick = { viewModel.loadBills(reset = false) },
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

    if (showLegislatureSheet) {
        LegislaturePickerSheet(
            jurisdictions = state.availableJurisdictions,
            selected = state.selectedJurisdiction,
            homeProvince = homeProvince,
            onSelect = viewModel::selectJurisdiction,
            onDismiss = { showLegislatureSheet = false },
        )
    }

    if (showSessionSheet) {
        SessionPickerSheet(
            sessions = state.sessions,
            selectedSession = state.selectedSession,
            onSelect = viewModel::selectSession,
            onDismiss = { showSessionSheet = false },
        )
    }
}
