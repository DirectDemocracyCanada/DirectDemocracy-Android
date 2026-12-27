package ca.directdemocracycanada.android.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDChunkyStyle
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import kotlin.math.roundToInt

private val likertChoices = listOf(
    5 to "Strongly agree",
    4 to "Somewhat agree",
    3 to "Neutral / Unsure",
    2 to "Somewhat disagree",
    1 to "Strongly disagree",
)

@Composable
fun PoliticalCompassCard(
    draft: PoliticalAlignmentDraft,
    onOpenQuiz: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val result = draft.result
    val answered = draft.answers.size

    DDCard(
        modifier = modifier,
        cornerRadius = DDTheme.spacing.heroCardCorner,
        onClick = onOpenQuiz,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.brandPurple.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Explore,
                    contentDescription = null,
                    tint = colors.brandPurple,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "POLITICAL COMPASS",
                    style = DDTheme.typography.statLabel,
                    color = colors.brandPurple,
                )
                if (result != null) {
                    val topName = PoliticalAlignmentEngine.partyNames[result.recommendedParty] ?: result.recommendedParty
                    val topPct = (result.scores[result.recommendedParty] ?: 0.0).roundToInt()
                    Text(
                        text = "Closest match: $topName ($topPct%)",
                        style = DDTheme.typography.cardTitle,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Tap to view full party breakdown or retake",
                        style = DDTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                } else {
                    Text(
                        text = if (answered > 0) "Continue compass ($answered of 20)" else "Find where you stand",
                        style = DDTheme.typography.cardTitle,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "20 plain-language Canadian policy questions · Saved locally",
                        style = DDTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoliticalAlignmentQuizSheet(
    draft: PoliticalAlignmentDraft,
    onAnswer: (questionId: String, value: Int) -> Unit,
    onJumpToIndex: (Int) -> Unit,
    onFinish: () -> Unit,
    onRetake: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val questions = PoliticalAlignmentEngine.questions
    val total = questions.size
    val idx = draft.currentIndex.coerceIn(0, total - 1)
    val question = questions[idx]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Political Compass",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                )
                TextButton(onClick = onDismiss) {
                    Text("Close", color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                }
            }

            if (draft.result != null) {
                CompassResultsBody(
                    result = draft.result,
                    onRetake = onRetake,
                    onDone = onDismiss,
                )
            } else {
                val progress by animateFloatAsState(
                    targetValue = (idx + 1).toFloat() / total.toFloat(),
                    label = "compassProgress",
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Question ${idx + 1} of $total",
                            style = DDTheme.typography.caption,
                            color = colors.brandPurple,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${draft.answers.size} answered",
                            style = DDTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = colors.brandPurple,
                        trackColor = colors.secondaryBackground,
                    )
                }

                DDCard(cornerRadius = 20.dp, elevation = 0.dp) {
                    Text(
                        text = question.prompt,
                        fontSize = 19.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                }

                val selectedValue = draft.answers[question.id]
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    likertChoices.forEach { (score, label) ->
                        val isSelected = selectedValue == score
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) colors.brandPurple.copy(alpha = 0.14f) else colors.cardBackground,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) colors.brandPurple else colors.borderSubtle,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAnswer(question.id, score) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.brandPurple else colors.textPrimary,
                                )
                                if (isSelected) {
                                    DDPillBadge("Selected", colors.brandPurple, colors.onInk)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { onJumpToIndex((idx - 1).coerceAtLeast(0)) },
                        enabled = idx > 0,
                    ) {
                        Text("Previous", color = if (idx > 0) colors.textPrimary else colors.slate400)
                    }
                    if (idx < total - 1) {
                        TextButton(onClick = { onJumpToIndex(idx + 1) }) {
                            Text("Next", color = colors.brandPurple, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        TextButton(
                            onClick = onFinish,
                            enabled = draft.answers.isNotEmpty(),
                        ) {
                            Text("See my match", color = colors.brandPurple, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                if (draft.answers.size == total) {
                    DDChunkyButton(text = "See My Match", onClick = onFinish)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CompassResultsBody(
    result: PoliticalAlignmentResult,
    onRetake: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = DDTheme.colors
    val ranked = PoliticalAlignmentEngine.partyOrder
        .map { code -> code to (result.scores[code] ?: 0.0) }
        .sortedByDescending { it.second }
    val topParty = ranked.firstOrNull()

    if (topParty != null) {
        val accent = Color(PoliticalAlignmentEngine.partyHex[topParty.first] ?: 0xFF635BFFL)
        DDCard(cornerRadius = 20.dp, borderColor = accent.copy(alpha = 0.4f), elevation = 0.dp) {
            DDPillBadge(
                text = "CLOSEST FEDERAL MATCH",
                backgroundColor = accent.copy(alpha = 0.14f),
                contentColor = accent,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = PoliticalAlignmentEngine.partyNames[topParty.first] ?: topParty.first,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = colors.textPrimary,
            )
            Text(
                text = "${topParty.second.roundToInt()}% alignment across 20 federal policy questions.",
                style = DDTheme.typography.bodySecondary,
                color = colors.textSecondary,
            )
        }
    }

    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Full Party Breakdown",
                style = DDTheme.typography.cardTitle,
                color = colors.textPrimary,
            )
            ranked.forEach { (code, score) ->
                val partyColor = Color(PoliticalAlignmentEngine.partyHex[code] ?: 0xFF635BFFL)
                val pct = score.roundToInt().coerceIn(0, 100)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = PoliticalAlignmentEngine.partyNames[code] ?: code,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "$pct%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = partyColor,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = partyColor,
                        trackColor = colors.secondaryBackground,
                    )
                }
            }
        }
    }

    Text(
        text = "Scores are calculated locally on your device from published federal party platforms and caucus positions. Nothing is shared.",
        style = DDTheme.typography.caption,
        color = colors.textSecondary,
    )

    DDChunkyButton(text = "Done", onClick = onDone)
    DDChunkyButton(text = "Retake Compass", onClick = onRetake, style = DDChunkyStyle.OUTLINE)
}
