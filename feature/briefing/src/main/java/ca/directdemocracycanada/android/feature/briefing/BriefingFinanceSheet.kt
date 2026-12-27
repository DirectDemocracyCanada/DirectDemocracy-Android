package ca.directdemocracycanada.android.feature.briefing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.data.FederalFinanceDashboardData
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransparencyFinanceSheet(
    data: FederalFinanceDashboardData?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Federal Finances", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                    Text("Government of Canada revenue, spending & budget flow", style = DDTheme.typography.caption, color = colors.textSecondary)
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", color = colors.brandPurple, fontWeight = FontWeight.Bold)
                }
            }

            if (isLoading && data == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.brandPurple)
                }
            } else if (data != null) {
                data.finance?.let { fin ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DDCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp), elevation = 0.dp) {
                            Text("REVENUE (${fin.year})", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                            Text(String.format(Locale.US, "$%.1fB", fin.revenue), style = DDTheme.typography.statValue, color = colors.green)
                        }
                        DDCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp), elevation = 0.dp) {
                            Text("SPENDING", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                            Text(String.format(Locale.US, "$%.1fB", fin.expense), style = DDTheme.typography.statValue, color = colors.textPrimary)
                        }
                    }

                    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                        val isDeficit = fin.balance < 0
                        Text("NET OPERATING BALANCE", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "%s$%.1fB CAD", if (isDeficit) "-" else "+", kotlin.math.abs(fin.balance)),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isDeficit) colors.red else colors.green,
                        )
                        Text(
                            text = String.format(Locale.US, "Revenue YoY trend: %+.1f%%", fin.trend),
                            style = DDTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                }

                // Budget Flow visual breakdown from Sankey nodes & links
                data.budgetFlow?.takeIf { it.links.isNotEmpty() }?.let { flow ->
                    val nodeById = flow.nodes.associateBy { it.id }
                    val maxFlow = flow.links.maxOf { it.value }.coerceAtLeast(1.0)
                    val topLinks = flow.links.sortedByDescending { it.value }.take(10)

                    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("FEDERAL BUDGET FLOW (CAD BILLIONS)", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                            topLinks.forEach { link ->
                                val src = nodeById[link.source]?.name ?: link.source
                                val dst = nodeById[link.target]?.name ?: link.target
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "$src → $dst",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = String.format(Locale.US, "$%.1fB", link.value),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.brandPurple,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (link.value / maxFlow).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                                        color = colors.brandPurple,
                                        trackColor = colors.secondaryBackground,
                                    )
                                }
                            }
                        }
                    }
                }

                // AI Fiscal Analysis
                data.aiAnalysis?.let { ai ->
                    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("AI FISCAL COMMENTARY", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                            Text(ai.summary, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                            if (ai.impact.isNotEmpty()) {
                                Text("Key Impacts", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                ai.impact.forEach { line ->
                                    Text("• $line", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                }
                            }
                            if (ai.recommendations.isNotEmpty()) {
                                Text("Policy Takeaways", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                ai.recommendations.forEach { line ->
                                    Text("• $line", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
