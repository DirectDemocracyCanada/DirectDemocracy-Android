package ca.directdemocracycanada.android.feature.bills

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDChunkyStyle
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.designsystem.R
import ca.directdemocracycanada.android.core.model.AfterVoteSummary
import ca.directdemocracycanada.android.core.model.VoteChoice
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BillVoteMomentDialog(
    billNumber: String,
    choice: VoteChoice,
    afterVote: AfterVoteSummary?,
    onSeeComparison: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = DDTheme.colors
    val accent = when (choice) {
        VoteChoice.YES -> colors.voteYes
        VoteChoice.NO -> colors.voteNo
        VoteChoice.ABSTAIN -> colors.voteAbstain
    }
    val infinite = rememberInfiniteTransition(label = "voteMoment")
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringPulse",
    )

    Dialog(onDismissRequest = onDone) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.cardBackground,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f
                        drawCircle(
                            color = accent.copy(alpha = 0.14f),
                            radius = maxR * 0.72f * pulse,
                            center = center,
                        )
                        drawCircle(
                            color = accent.copy(alpha = 0.25f),
                            radius = maxR * 0.86f * pulse,
                            center = center,
                            style = Stroke(width = 3f),
                        )
                        val confettiColors = listOf(
                            Color(0xFF635BFF), Color(0xFF22C55E), Color(0xFFF59E0B),
                            Color(0xFFEF4444), Color(0xFF0EA5E9), Color(0xFFEC4899),
                        )
                        for (i in 0 until 28) {
                            val angle = (i * 12.85) * Math.PI / 180.0
                            val r = maxR * (0.68f + (i % 4) * 0.08f)
                            val dx = center.x + (cos(angle) * r).toFloat()
                            val dy = center.y + (sin(angle) * r).toFloat()
                            drawCircle(
                                color = confettiColors[i % confettiColors.size],
                                radius = if (i % 2 == 0) 4.5f else 3f,
                                center = Offset(dx, dy),
                            )
                        }
                    }
                    Image(
                        painter = painterResource(id = R.drawable.dd_beaver_jump),
                        contentDescription = "Celebrating beaver",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(118.dp),
                    )
                }

                DDPillBadge(
                    text = "VOTED ${choice.displayLabel.uppercase()} · $billNumber",
                    backgroundColor = accent.copy(alpha = 0.16f),
                    contentColor = accent,
                )

                Text(
                    text = "Your voice is on the ledger!",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )

                val areaLine = afterVote?.area?.let { area ->
                    if (area.shown && !area.name.isNullOrBlank()) {
                        "${area.total} people in ${area.name} have weighed in so far."
                    } else {
                        "Your ballot is counted and synced across DirectDemocracy."
                    }
                } ?: "Your ballot is counted and synced across DirectDemocracy."

                Text(
                    text = areaLine,
                    style = DDTheme.typography.bodySecondary,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))
                DDChunkyButton(text = "See how your area & MP compare", onClick = onSeeComparison)
                DDChunkyButton(text = "Done", onClick = onDone, style = DDChunkyStyle.OUTLINE)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AfterVoteSheet(
    summary: AfterVoteSummary?,
    isLoading: Boolean,
    isTogglingAlert: Boolean,
    onToggleMpAlert: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    var showMore by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "How others voted",
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
            )

            when {
                isLoading && summary == null -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.brandPurple)
                    }
                }

                summary == null -> {
                    DDCard(elevation = 0.dp) {
                        Text(
                            text = "Comparison data is still updating for this bill. Check back shortly.",
                            style = DDTheme.typography.bodySecondary,
                            color = colors.textSecondary,
                        )
                    }
                }

                else -> {
                    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AfterVoteRow(
                                label = "You",
                                value = formatChoice(summary.you),
                                valueColor = toneColor(summary.you),
                            )
                            HorizontalDivider(color = colors.borderSubtle)
                            val area = summary.area
                            val areaLabel = area?.name?.takeIf { it.isNotBlank() } ?: "Your riding"
                            val areaValue = when {
                                area == null -> "Add your riding"
                                !area.shown -> "Too early to tell"
                                area.yesPercent > area.noPercent -> "${area.yesPercent}% Yes"
                                area.noPercent > area.yesPercent -> "${area.noPercent}% No"
                                else -> "Split"
                            }
                            AfterVoteRow(
                                label = areaLabel,
                                value = areaValue,
                                valueColor = if (area?.shown == true) {
                                    if (area.yesPercent >= area.noPercent) colors.voteYes else colors.voteNo
                                } else {
                                    colors.textSecondary
                                },
                            )
                            HorizontalDivider(color = colors.borderSubtle)
                            val mp = summary.mp
                            AfterVoteRow(
                                label = mp?.let { "${it.name}${it.party?.let { p -> " ($p)" }.orEmpty()}" } ?: "Your MP",
                                value = when {
                                    mp == null -> "Add your riding"
                                    mp.vote.isNullOrBlank() -> "Hasn't voted yet"
                                    else -> mp.vote.orEmpty()
                                },
                                valueColor = toneColor(mp?.vote),
                            )
                        }
                    }

                    // MP Vote Alert toggle when MP exists and hasn't voted yet
                    summary.mp?.takeIf { it.vote.isNullOrBlank() }?.let { mp ->
                        DDCard(cornerRadius = 16.dp, elevation = 0.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (summary.alertOn) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                        contentDescription = null,
                                        tint = colors.brandPurple,
                                    )
                                    Column {
                                        Text(
                                            text = "Tell me how ${mp.firstName} votes",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = "Get notified when Parliament votes on this bill",
                                            fontSize = 12.sp,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                                Switch(
                                    checked = summary.alertOn,
                                    enabled = !isTogglingAlert,
                                    onCheckedChange = { onToggleMpAlert() },
                                    colors = SwitchDefaults.colors(checkedTrackColor = colors.brandPurple),
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = { showMore = !showMore },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            text = if (showMore) "Hide national & House numbers" else "See national & House numbers",
                            color = colors.brandPurple,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    if (showMore) {
                        DDCard(cornerRadius = 16.dp, elevation = 0.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                summary.more.youAndMp?.takeIf { it.total > 0 }?.let { agr ->
                                    val name = summary.mp?.firstName ?: "your MP"
                                    Text(
                                        text = "You and $name agree on ${agr.agree} of ${agr.total} bills",
                                        style = DDTheme.typography.bodySecondary,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                summary.more.national?.let { nat ->
                                    val natText = if (nat.shown) {
                                        "${nat.yesPercent}% Yes · ${nat.noPercent}% No (${nat.total} votes)"
                                    } else {
                                        "Too early to tell"
                                    }
                                    AfterVoteRow("Everyone in DirectDemocracy", natText, colors.textPrimary)
                                }
                                val house = summary.more.house
                                val houseText = when {
                                    house == null -> "Not voted yet"
                                    house.yeas == null || house.nays == null -> "Voted · count coming"
                                    else -> "${house.yeas} Yes · ${house.nays} No"
                                }
                                AfterVoteRow("House of Commons", houseText, colors.textPrimary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
internal fun PersonalAiConsentDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = { Text("Personalize this bill?", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
        text = {
            Text(
                "DirectDemocracy can use your riding and demographic profile (such as housing, income range, and industry) to ask our AI how this bill may affect you personally. You can delete AI summaries anytime in Data Management.",
                color = colors.textSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onAllow) {
                Text("Allow & Generate", color = colors.brandPurple, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not now", color = colors.textSecondary)
            }
        },
    )
}

@Composable
private fun AfterVoteRow(label: String, value: String, valueColor: Color) {
    val colors = DDTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun toneColor(raw: String?): Color {
    val colors = DDTheme.colors
    return when (raw?.trim()?.uppercase()) {
        "YES", "YEA" -> colors.voteYes
        "NO", "NAY" -> colors.voteNo
        else -> colors.textSecondary
    }
}

private fun formatChoice(raw: String?): String = when (raw?.trim()?.uppercase()) {
    "YES", "YEA" -> "Yes"
    "NO", "NAY" -> "No"
    "ABSTAIN" -> "Abstain"
    else -> "—"
}
