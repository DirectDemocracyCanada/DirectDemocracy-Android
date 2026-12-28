package ca.directdemocracycanada.android.feature.briefing

import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDBrandLogoTile
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.BriefingArchiveItem
import ca.directdemocracycanada.android.core.model.IntelDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun formatBriefDate(raw: String?): String? {
    val iso = raw?.trim()?.take(10)?.takeIf { it.length == 10 } ?: return raw?.takeIf { it.isNotBlank() }
    return runCatching {
        LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.CANADA))
    }.getOrDefault(iso)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BriefingArchiveSheet(
    items: List<BriefingArchiveItem>,
    isLoading: Boolean,
    selectedDate: String?,
    selectedBrief: IntelDigest?,
    isLoadingDetail: Boolean,
    onSelectDate: (String) -> Unit,
    onBackToList: () -> Unit,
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedDate != null) {
                        IconButton(onClick = onBackToList) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                        }
                    }
                    Text(
                        text = formatBriefDate(selectedDate) ?: "Briefing Archive",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = colors.brandPurple, fontWeight = FontWeight.Bold)
                }
            }

            if (selectedDate != null) {
                when {
                    isLoadingDetail -> {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brandPurple)
                        }
                    }
                    selectedBrief == null -> {
                        DDCard(elevation = 0.dp) {
                            Text("Briefing unavailable for ${formatBriefDate(selectedDate) ?: selectedDate}.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                        }
                    }
                    else -> {
                        DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(selectedBrief.headline.ifBlank { formatBriefDate(selectedDate) ?: selectedDate }, style = DDTheme.typography.sectionTitle, color = colors.textPrimary)
                                if (selectedBrief.tldr.isNotBlank()) {
                                    Text(selectedBrief.tldr, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                }
                                selectedBrief.takeaways.forEach { bullet ->
                                    Text("• $bullet", style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                                }
                                selectedBrief.watchThis?.takeIf { it.isNotBlank() }?.let { watch ->
                                    HorizontalDivider(color = colors.borderSubtle)
                                    Text("WATCH THIS", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                    Text(watch, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }
            } else {
                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brandPurple)
                        }
                    }
                    items.isEmpty() -> {
                        DDCard(elevation = 0.dp) {
                            Text("No past briefings available yet.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                        }
                    }
                    else -> {
                        DDCard(cornerRadius = 18.dp, contentPadding = PaddingValues(0.dp), elevation = 0.dp) {
                            items.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectDate(item.isoDateOnly) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        val meta = buildString {
                                            append(formatBriefDate(item.date) ?: item.isoDateOnly)
                                            if (item.storyCount > 0) append(" · ${item.storyCount} stories")
                                        }
                                        Text(meta, style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                        Text(item.headline.ifBlank { "Daily Parliamentary Brief" }, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400)
                                }
                                if (idx < items.lastIndex) {
                                    HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BriefShareSheet(
    dateLabel: String,
    headline: String,
    takeaways: List<String>,
    onShared: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    val context = LocalContext.current

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Share Today's Brief", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)

            // Styled brand poster preview card matching iOS BriefShareCard
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(listOf(colors.welcomeIndigo, Color(0xFF141229))),
                    )
                    .padding(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DDBrandLogoTile(size = 26.dp)
                        Text("DIRECTDEMOCRACY CANADA", fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = Color.White)
                        Spacer(modifier = Modifier.weight(1f))
                        Text(dateLabel, fontSize = 11.sp, color = Color.White.copy(alpha = 0.72f))
                    }
                    Text(
                        text = headline,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    takeaways.take(3).forEachIndexed { idx, line ->
                        Text(
                            text = "${idx + 1}. $line",
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                    Text(
                        text = "directdemocracycanada.ca/briefing",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentOnDark,
                    )
                }
            }

            DDChunkyButton(
                text = "Share Brief",
                onClick = {
                    val shareText = buildString {
                        append("DirectDemocracy Canada — Daily Brief ($dateLabel)\n\n")
                        append("$headline\n\n")
                        takeaways.take(3).forEachIndexed { i, b -> append("${i + 1}. $b\n") }
                        append("\nRead more at https://www.directdemocracycanada.ca/briefing")
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Daily Brief"))
                    onShared()
                    onDismiss()
                },
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
internal fun DailyBriefingFeedbackCard(
    initialRating: Int,
    submitted: Boolean,
    isSubmitting: Boolean,
    isAuthenticated: Boolean,
    onSubmit: (rating: Int, comment: String?) -> Unit,
) {
    val colors = DDTheme.colors
    var rating by remember(initialRating) { mutableIntStateOf(initialRating) }
    var comment by remember { mutableStateOf("") }

    DDCard(cornerRadius = 20.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("HOW WAS TODAY'S BRIEF?", style = DDTheme.typography.statLabel, color = colors.brandPurple)
            if (submitted) {
                Text(
                    text = "Thanks for rating today's briefing ($rating/5). Your feedback helps keep it clear and balanced.",
                    style = DDTheme.typography.bodySecondary,
                    color = colors.green,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (star in 1..5) {
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) colors.streakOrange else colors.slate400,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
                if (rating > 0 && isAuthenticated) {
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        placeholder = { Text("Optional note…") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DDSecondaryButton(
                        text = if (isSubmitting) "Sending…" else "Submit feedback",
                        enabled = !isSubmitting,
                        onClick = { onSubmit(rating, comment) },
                    )
                } else if (rating > 0) {
                    Text("Sign in to save your briefing rating.", style = DDTheme.typography.caption, color = colors.textSecondary)
                }
            }
        }
    }
}
