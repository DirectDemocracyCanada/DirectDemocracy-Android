package ca.directdemocracycanada.android.feature.polls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import kotlin.math.roundToInt

data class PulseIssueDefinition(
    val key: String,
    val label: String,
    val prompt: String,
)

val canadianPulseIssues = listOf(
    PulseIssueDefinition("housing", "Housing Affordability", "Home prices, rent, and housing supply in your riding"),
    PulseIssueDefinition("cost_of_living", "Cost of Living", "Groceries, fuel, utilities, and household budgets"),
    PulseIssueDefinition("healthcare", "Healthcare Access", "Family doctors, ER wait times, and mental health care"),
    PulseIssueDefinition("economy", "Jobs & Economy", "Wages, small businesses, and economic growth"),
    PulseIssueDefinition("taxation", "Taxes & Spending", "Income taxes, carbon pricing, and public debt"),
    PulseIssueDefinition("climate", "Climate & Environment", "Emissions, wildfires, clean energy, and conservation"),
    PulseIssueDefinition("crime", "Public Safety", "Community policing, bail reform, and neighbourhood safety"),
    PulseIssueDefinition("immigration", "Immigration & Housing Capacity", "Targets, skilled workers, and settlement services"),
    PulseIssueDefinition("education", "Education & Skills", "Schools, post-secondary tuition, and trades training"),
    PulseIssueDefinition("infrastructure", "Transit & Infrastructure", "Public transit, highways, broadband, and water"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DistrictPulseIssuesSheet(
    ratings: Map<String, Int>,
    isSaving: Boolean,
    statusMessage: String?,
    isAuthenticated: Boolean,
    onRatingChanged: (key: String, value: Int) -> Unit,
    onSave: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Rate Riding Issues", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                    Text("How urgent is each issue in your community? (0–100)", style = DDTheme.typography.caption, color = colors.textSecondary)
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                }
            }

            statusMessage?.let { msg ->
                Text(msg, style = DDTheme.typography.bodySecondary, color = colors.green, fontWeight = FontWeight.SemiBold)
            }

            canadianPulseIssues.forEach { issue ->
                val value = ratings[issue.key] ?: 50
                val severityColor = severityColorFor(value)
                val severityLabel = when {
                    value >= 75 -> "Critical ($value)"
                    value >= 45 -> "Moderate ($value)"
                    else -> "Low ($value)"
                }

                DDCard(cornerRadius = 16.dp, elevation = 0.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(issue.label, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                            DDPillBadge(severityLabel, severityColor.copy(alpha = 0.16f), severityColor)
                        }
                        Text(issue.prompt, style = DDTheme.typography.caption, color = colors.textSecondary)
                        Slider(
                            value = value.toFloat(),
                            onValueChange = { onRatingChanged(issue.key, it.roundToInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = severityColor,
                                activeTrackColor = severityColor,
                                inactiveTrackColor = colors.secondaryBackground,
                            ),
                        )
                    }
                }
            }

            DDChunkyButton(
                text = if (isAuthenticated) "Save Riding Pulse" else "Save Locally",
                isLoading = isSaving,
                onClick = onSave,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun severityColorFor(score: Int): Color = when {
    score >= 75 -> Color(0xFFEF4444)
    score >= 50 -> Color(0xFFF59E0B)
    else -> Color(0xFF22C55E)
}
