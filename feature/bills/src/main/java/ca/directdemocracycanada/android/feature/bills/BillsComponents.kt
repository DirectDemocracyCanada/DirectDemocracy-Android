package ca.directdemocracycanada.android.feature.bills

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDBillNumberTile
import ca.directdemocracycanada.android.core.designsystem.DDBillStagePill
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDLedgerStageTrack
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.ApiBill
import ca.directdemocracycanada.android.core.model.BillJurisdiction
import ca.directdemocracycanada.android.core.model.BillSessionInfo
import ca.directdemocracycanada.android.core.model.UserVoteRecord
import ca.directdemocracycanada.android.core.model.VoteChoice

internal data class BillTopicTileItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val tintHex: Long,
)

internal val billTopicCatalog = listOf(
    BillTopicTileItem("Economy", "Economy", Icons.AutoMirrored.Filled.TrendingUp, 0xFF635BFF),
    BillTopicTileItem("Housing", "Housing", Icons.Default.HomeWork, 0xFF007AFF),
    BillTopicTileItem("Health", "Healthcare", Icons.Default.HealthAndSafety, 0xFF22C55E),
    BillTopicTileItem("Environment", "Climate", Icons.Default.Eco, 0xFF10B981),
    BillTopicTileItem("Justice", "Safety & Law", Icons.Default.Security, 0xFFF59E0B),
    BillTopicTileItem("Taxation", "Taxes", Icons.Default.Payments, 0xFFEC4899),
    BillTopicTileItem("Education", "Education", Icons.Default.School, 0xFF8B5CF6),
    BillTopicTileItem("Rights", "Rights", Icons.Default.Gavel, 0xFFEF4444),
)

@Composable
internal fun BillsTopicChipRow(
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit,
    horizontalPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    val colors = DDTheme.colors
    LazyRow(
        contentPadding = horizontalPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(billTopicCatalog, key = { it.key }) { topic ->
            val isSelected = selectedCategory.equals(topic.key, ignoreCase = true)
            val tint = Color(topic.tintHex)
            Surface(
                onClick = { onSelectCategory(if (isSelected) null else topic.key) },
                shape = RoundedCornerShape(999.dp),
                color = if (isSelected) tint.copy(alpha = 0.16f) else colors.cardBackground,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) tint else colors.cardEdge,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(topic.icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                    Text(
                        text = topic.label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) tint else colors.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Port of iOS BillLedgerRowHeader (BillLedgerRow.swift):
 * Compact grouped ledger row inside a shared DDLedgerGroupCard with 44dp bill tile,
 * 2-line title + plain metadata, and trailing vote badge or status + 5-step stage track.
 */
@Composable
internal fun BillLedgerRowCard(
    bill: ApiBill,
    userChoice: VoteChoice?,
    onClick: () -> Unit,
) {
    val colors = DDTheme.colors
    val stageStep = billStageStep(bill.status)
    val meta = buildString {
        append(bill.displayStatus)
        bill.category?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
        bill.statistics?.takeIf { it.resolvedTotal > 0 }?.let {
            append(" · ${it.resolvedTotal} votes")
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DDBillNumberTile(billNumber = bill.billNumber, size = 44.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = bill.displayHeadline,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                fontSize = 12.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (userChoice != null) {
                val choiceColor = when (userChoice) {
                    VoteChoice.YES -> colors.voteYes
                    VoteChoice.NO -> colors.voteNo
                    VoteChoice.ABSTAIN -> colors.voteAbstain
                }
                DDPillBadge(
                    text = userChoice.displayLabel,
                    backgroundColor = choiceColor.copy(alpha = 0.16f),
                    contentColor = choiceColor,
                )
            } else if (stageStep > 0) {
                DDLedgerStageTrack(step = stageStep)
            } else {
                DDBillStagePill(statusLabel = bill.displayStatus, rawStatus = bill.status)
            }
        }
    }
}

private fun billStageStep(rawStatus: String?): Int {
    val s = rawStatus.orEmpty().lowercase()
    return when {
        s.contains("royal") || s.contains("passed") || s.contains("law") -> 5
        s.contains("third") || s.contains("senate") -> 4
        s.contains("committee") || s.contains("report") -> 3
        s.contains("second") -> 2
        s.contains("first") || s.contains("active") || s.contains("introduced") -> 1
        else -> 1
    }
}

@Composable
internal fun VotingRecordRowCard(
    record: UserVoteRecord,
    onClick: () -> Unit,
) {
    val colors = DDTheme.colors
    val badgeColor = when (record.choice.uppercase()) {
        "YES" -> colors.voteYes
        "NO" -> colors.voteNo
        else -> colors.voteAbstain
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DDBillNumberTile(billNumber = record.externalBillId ?: record.billId.take(6), size = 44.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = record.billTitle ?: "Parliamentary Bill",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            record.parliamentSession?.takeIf { it.isNotBlank() }?.let {
                Text("Session $it", fontSize = 12.sp, color = colors.textSecondary)
            }
        }
        DDPillBadge(
            text = record.choice.uppercase(),
            backgroundColor = badgeColor.copy(alpha = 0.16f),
            contentColor = badgeColor,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LegislaturePickerSheet(
    jurisdictions: List<BillJurisdiction>,
    selected: BillJurisdiction,
    homeProvince: BillJurisdiction?,
    onSelect: (BillJurisdiction) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Choose Legislature",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            DDCard(cornerRadius = 18.dp, contentPadding = PaddingValues(0.dp), elevation = 0.dp) {
                jurisdictions.forEachIndexed { idx, jur ->
                    val tint = Color(jur.tintHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(jur)
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(tint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.AccountBalance, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(jur.fullName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                if (jur == homeProvince) {
                                    DDPillBadge(if (jur.isTerritory) "Your territory" else "Your province", colors.brandPurple.copy(alpha = 0.14f), colors.brandPurple)
                                }
                            }
                            Text(jur.houseName, fontSize = 12.sp, color = colors.textSecondary)
                        }
                        if (jur == selected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = colors.brandPurple)
                        }
                    }
                    if (idx < jurisdictions.lastIndex) {
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SessionPickerSheet(
    sessions: List<BillSessionInfo>,
    selectedSession: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Parliamentary Sessions",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            DDCard(cornerRadius = 18.dp, contentPadding = PaddingValues(0.dp), elevation = 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(null); onDismiss() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Current Session", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Text("Active legislation before the house", fontSize = 12.sp, color = colors.textSecondary)
                    }
                    if (selectedSession == null) {
                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = colors.brandPurple)
                    }
                }
                sessions.forEach { info ->
                    HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(if (info.live) null else info.session); onDismiss() }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Session ${info.session}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                if (info.live) {
                                    DDPillBadge("Live", colors.green.copy(alpha = 0.16f), colors.green)
                                }
                            }
                            Text("${info.billCount} bills recorded", fontSize = 12.sp, color = colors.textSecondary)
                        }
                        if (selectedSession == info.session) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = colors.brandPurple)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
