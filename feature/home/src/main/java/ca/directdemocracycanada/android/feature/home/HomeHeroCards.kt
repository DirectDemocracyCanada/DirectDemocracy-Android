package ca.directdemocracycanada.android.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDChunkyStyle
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDPrimaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.designsystem.DDVoteActionBar
import ca.directdemocracycanada.android.core.designsystem.R
import ca.directdemocracycanada.android.core.model.ApiVote
import ca.directdemocracycanada.android.core.model.BillJurisdiction
import ca.directdemocracycanada.android.core.model.DailyActionPayload

@Composable
internal fun HomeWelcomeCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    DDCard(
        modifier = modifier,
        cornerRadius = DDTheme.spacing.heroCardCorner,
        borderColor = colors.brandPurple.copy(alpha = 0.28f),
        elevation = if (colors.isDark) 0.dp else 6.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.dd_beaver_wave),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(56.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "WELCOME",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp,
                        color = colors.brandPurple,
                    )
                    Text(
                        text = "Welcome to Direct Democracy",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = colors.textPrimary,
                    )
                }
            }
            Text(
                text = "Share your voice on bills before Parliament, see how your MP votes, and take one civic act a day.",
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = colors.textSecondary,
            )
            DDPrimaryButton(text = "Got it", onClick = onDismiss)
        }
    }
}

@Composable
internal fun HomeJurisdictionBand(
    jurisdiction: BillJurisdiction,
    cornerRadius: Dp = DDTheme.spacing.heroCardCorner,
) {
    val tint = Color(jurisdiction.tintHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius))
            .background(tint.copy(alpha = 0.16f))
            .heightIn(min = 42.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.AccountBalance,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = jurisdiction.placeName.uppercase(),
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
            color = tint,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = jurisdiction.houseName,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
        )
    }
}

@Composable
internal fun HomeJurisdictionBadge(jurisdiction: BillJurisdiction) {
    val tint = Color(jurisdiction.tintHex)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.16f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.AccountBalance,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = jurisdiction.placeName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
            )
        }
    }
}

@Composable
internal fun TodayBillHeroCard(
    vote: ApiVote,
    totalOpenVotesCount: Int,
    dailyAction: DailyActionPayload?,
    isVoting: Boolean,
    onVote: (String) -> Unit,
    onReadBill: () -> Unit,
) {
    val colors = DDTheme.colors
    val jurisdiction = BillJurisdiction.of(vote.voteIdentifier)
    val heroCorner = DDTheme.spacing.heroCardCorner

    DDCard(
        cornerRadius = heroCorner,
        contentPadding = PaddingValues(0.dp),
        elevation = if (colors.isDark) 0.dp else 10.dp,
        onClick = onReadBill,
    ) {
        HomeJurisdictionBand(jurisdiction = jurisdiction, cornerRadius = heroCorner)

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val countLabel = if (totalOpenVotesCount > 1) {
                    "Today's vote · 1 of $totalOpenVotesCount"
                } else {
                    "Today · ${BillJurisdiction.billLabel(vote.voteIdentifier)}"
                }
                Text(
                    text = countLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.brandPurple,
                )
                val pts = dailyAction?.rewardPoints?.takeIf { it > 0 } ?: 10
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = colors.brandPurple, modifier = Modifier.size(14.dp))
                    Text(
                        text = "+$pts",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.brandPurple,
                    )
                }
            }
            Text(
                text = vote.displayHeadline,
                fontSize = 20.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            val matchingActionPrompt = dailyAction?.takeIf {
                it.type == "bill" && !it.billId.isNullOrBlank() &&
                    (it.billId.equals(vote.externalBillId, ignoreCase = true) ||
                        it.billId.equals(vote.voteIdentifier, ignoreCase = true) ||
                        it.billId.equals(vote.uuid, ignoreCase = true))
            }?.prompt?.takeIf { it.isNotBlank() }
            (matchingActionPrompt ?: vote.glanceSummary)?.let { summary ->
                Text(
                    text = summary,
                    style = DDTheme.typography.bodySecondary,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DDVoteActionBar(
                selectedChoice = vote.userChoice,
                isSubmitting = isVoting,
                onVote = onVote,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${BillJurisdiction.billLabel(vote.voteIdentifier)} · ${jurisdiction.affectsLine}",
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Read full bill →",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.brandPurple,
                )
            }
        }
    }
}

@Composable
internal fun HomeNextUpCard(
    vote: ApiVote,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val jurisdiction = BillJurisdiction.of(vote.voteIdentifier)

    DDCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "NEXT UP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = colors.textSecondary,
                    )
                    HomeJurisdictionBadge(jurisdiction = jurisdiction)
                }
                Text(
                    text = vote.displayHeadline,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = colors.slate400,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
internal fun HomeInTheHouseSection(
    stories: List<HouseStoryItem>,
    onOpenBrief: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (stories.isEmpty()) return
    val colors = DDTheme.colors

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "In the House",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
            )
            Text(
                text = "Daily Brief →",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.brandPurple,
                modifier = Modifier.clickable(onClick = onOpenBrief),
            )
        }

        DDCard(
            cornerRadius = DDTheme.spacing.heroCardCorner,
            contentPadding = PaddingValues(0.dp),
        ) {
            stories.forEachIndexed { index, story ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBrief)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = story.title,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (story.meta.isNotBlank()) {
                            Text(
                                text = story.meta,
                                fontSize = 12.sp,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = colors.slate400,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (index < stories.lastIndex) {
                    HorizontalDivider(color = colors.cardEdge)
                }
            }
        }
    }
}

@Composable
internal fun TodayGenericActionCard(
    action: DailyActionPayload,
    onStart: () -> Unit,
) {
    val colors = DDTheme.colors
    DDCard(
        cornerRadius = DDTheme.spacing.heroCardCorner,
        elevation = if (colors.isDark) 0.dp else 10.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Today · Civic Action",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.brandPurple,
            )
            Text(text = action.title, style = DDTheme.typography.sectionTitle, color = colors.textPrimary)
            if (action.prompt.isNotBlank()) {
                Text(text = action.prompt, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
            }
            DDPrimaryButton(text = "Take today's action", onClick = onStart)
        }
    }
}

@Composable
internal fun CaughtUpHeroCard(
    onOpenPolls: () -> Unit,
    onOpenBrief: () -> Unit,
) {
    val colors = DDTheme.colors
    DDCard(
        cornerRadius = DDTheme.spacing.heroCardCorner,
        elevation = if (colors.isDark) 0.dp else 10.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DDPillBadge(
                text = "CAUGHT UP FOR TODAY",
                backgroundColor = colors.green.copy(alpha = 0.15f),
                contentColor = colors.green,
            )
            Text(
                text = "You've weighed in on today's priority legislation.",
                style = DDTheme.typography.sectionTitle,
                color = colors.textPrimary,
            )
            Text(
                text = "Answer today's national pulse polls or read the non-partisan parliamentary brief.",
                style = DDTheme.typography.bodySecondary,
                color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            DDChunkyButton(text = "Vote on Polls", onClick = onOpenPolls)
            DDChunkyButton(text = "Read Today's Brief", onClick = onOpenBrief, style = DDChunkyStyle.OUTLINE)
        }
    }
}
