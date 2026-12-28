package ca.directdemocracycanada.android.feature.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.directdemocracycanada.android.core.designsystem.DDBillNumberTile
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenBill: (externalBillId: String, parliamentSession: String?) -> Unit,
    onOpenAllBills: () -> Unit,
    onOpenPolls: () -> Unit,
    onOpenBrief: () -> Unit,
    onOpenMps: () -> Unit = {},
    onRequireSignIn: () -> Unit,
    openCompassExternal: Boolean = false,
    onCompassExternalConsumed: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    var showCompassSheet by remember { mutableStateOf(false) }

    val todayDateLabel = remember(state.today) {
        SimpleDateFormat("EEEE, MMMM d", Locale.CANADA).format(Date())
    }
    LifecycleResumeEffect(Unit) {
        viewModel.refreshIfNewDay()
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) {
        viewModel.onHomeAppeared()
    }

    LaunchedEffect(openCompassExternal) {
        if (openCompassExternal) {
            showCompassSheet = true
            onCompassExternalConsumed()
        }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh(isPullRefresh = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            // Dark grey top band fading into the monochrome canvas behind Today's Civic Act
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.matchParentSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(colors.ledgerTopBand),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(colors.ledgerTopBand, Color.Transparent),
                                    ),
                                ),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenInset)
                            .padding(top = 6.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = todayDateLabel,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.bandDateInk,
                                )
                                Text(
                                    text = state.greeting,
                                    fontSize = 27.sp,
                                    lineHeight = 32.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 2,
                                )
                            }
                        }

                        if (state.showWelcomeCard) {
                            HomeWelcomeCard(onDismiss = viewModel::dismissWelcomeCard)
                        }

                        when {
                            state.isLoading -> {
                                DDCard(cornerRadius = spacing.heroCardCorner, elevation = 8.dp) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(color = colors.brandPurple)
                                    }
                                }
                            }

                            state.heroVote != null -> {
                                TodayBillHeroCard(
                                    vote = state.heroVote!!,
                                    totalOpenVotesCount = state.totalOpenVotesCount,
                                    dailyAction = state.dailyAction,
                                    isVoting = state.isVoting,
                                    onVote = { choice -> viewModel.castHeroVote(state.heroVote!!, choice, onRequireSignIn) },
                                    onReadBill = {
                                        viewModel.logFirstTap("daily_action_detail")
                                        onOpenBill(state.heroVote!!.voteIdentifier, state.heroVote!!.parliamentSession)
                                    },
                                )
                            }

                            state.dailyAction != null -> {
                                val action = state.dailyAction!!
                                TodayGenericActionCard(
                                    action = action,
                                    onStart = {
                                        viewModel.logFirstTap("daily_action")
                                        when (action.type.lowercase()) {
                                            "bill" -> action.billId?.let { onOpenBill(it, null) } ?: onOpenAllBills()
                                            "poll", "sentiment", "initiative" -> onOpenPolls()
                                            "mp", "mp_score", "score" -> onOpenMps()
                                            else -> onOpenBrief()
                                        }
                                    },
                                )
                            }

                            state.offlineMessage != null -> {
                                DDCard(borderColor = colors.red.copy(alpha = 0.45f)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(text = state.offlineMessage!!, style = DDTheme.typography.body, color = colors.red)
                                        DDSecondaryButton(text = "Try again", onClick = { viewModel.refresh() })
                                    }
                                }
                            }

                            else -> {
                                CaughtUpHeroCard(
                                    onOpenPolls = {
                                        viewModel.logFirstTap("poll")
                                        onOpenPolls()
                                    },
                                    onOpenBrief = {
                                        viewModel.logFirstTap("brief_chip")
                                        onOpenBrief()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Canvas H1: Next up card (preferring the other government's next bill)
            state.nextUpVote?.let { nextVote ->
                item {
                    HomeNextUpCard(
                        vote = nextVote,
                        onOpen = {
                            viewModel.logFirstTap("next_up_bill")
                            onOpenBill(nextVote.voteIdentifier, nextVote.parliamentSession)
                        },
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                    )
                }
            }

            state.errorMessage?.let { err ->
                item {
                    DDCard(
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                        borderColor = colors.red.copy(alpha = 0.45f),
                    ) {
                        Text(text = err, style = DDTheme.typography.bodySecondary, color = colors.red)
                    }
                }
            }

            // Mon-Sun HomeWeekStreak strip
            if (state.isAuthenticated) {
                // Hidden until loaded, so it never flashes "0-day streak".
                state.streak?.let { streak ->
                    item {
                        HomeWeekStreakRow(
                            streak = streak,
                            modifier = Modifier.padding(horizontal = spacing.screenInset),
                        )
                    }
                }
            } else {
                item {
                    DDCard(
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                        cornerRadius = spacing.heroCardCorner,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Make your vote count in your riding",
                                style = DDTheme.typography.cardTitle,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Sign in to record votes on your civic record, sync across your devices, and build your daily streak.",
                                style = DDTheme.typography.bodySecondary,
                                color = colors.textSecondary,
                            )
                            DDChunkyButton(text = "Sign In or Create Account", onClick = onRequireSignIn)
                        }
                    }
                }
            }

            // In the House (Policy & Parliament + Politics stories from today's digest)
            if (state.houseStories.isNotEmpty()) {
                item {
                    HomeInTheHouseSection(
                        stories = state.houseStories,
                        onOpenBrief = {
                            viewModel.logFirstTap("in_the_house")
                            onOpenBrief()
                        },
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                    )
                }
            }

            // Closing soon unified grouped card
            if (state.closingSoonVotes.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Closing soon",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.cardBackground,
                                border = BorderStroke(1.dp, colors.cardEdge),
                            ) {
                                Text(
                                    text = "This week",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        DDCard(
                            cornerRadius = spacing.heroCardCorner,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            state.closingSoonVotes.forEach { vote ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.logFirstTap("upcoming_bill")
                                            onOpenBill(vote.voteIdentifier, vote.parliamentSession)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    DDBillNumberTile(billNumber = vote.voteIdentifier)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = vote.displayHeadline,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val closingLabel = vote.daysLeft?.let { d ->
                                            if (d <= 1) "Closes soon" else "Closes in ${d}d"
                                        } ?: "Open for voting"
                                        Text(
                                            text = closingLabel,
                                            fontSize = 13.sp,
                                            color = if ((vote.daysLeft ?: 99) <= 3) colors.closingSoon else colors.textSecondary,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = colors.slate400,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                HorizontalDivider(color = colors.cardEdge)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenAllBills)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "All bills",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Daily Pulse Polls entry card
            item {
                DDCard(
                    modifier = Modifier.padding(horizontal = spacing.screenInset),
                    cornerRadius = spacing.heroCardCorner,
                    onClick = {
                        viewModel.logFirstTap("poll")
                        onOpenPolls()
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "DAILY PULSE POLLS",
                                style = DDTheme.typography.statLabel,
                                color = colors.brandPurple,
                            )
                            Text(
                                text = "Vote on today's national topics",
                                style = DDTheme.typography.cardTitle,
                                color = colors.textPrimary,
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400)
                    }
                }
            }

            // 20-question Political Compass card
            item {
                PoliticalCompassCard(
                    draft = state.compassDraft,
                    onOpenQuiz = {
                        viewModel.logFirstTap("political_compass")
                        showCompassSheet = true
                    },
                    modifier = Modifier.padding(horizontal = spacing.screenInset),
                )
            }

            // Recent voting activity
            if (state.recentVotes.isNotEmpty()) {
                item {
                    Text(
                        text = "Your recent votes",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                    )
                }
                items(state.recentVotes, key = { it.id }) { rec ->
                    val badgeColor = when (rec.choice.uppercase()) {
                        "YES" -> colors.voteYes
                        "NO" -> colors.voteNo
                        else -> colors.voteAbstain
                    }
                    DDCard(
                        modifier = Modifier.padding(horizontal = spacing.screenInset),
                        onClick = { onOpenBill(rec.externalBillId ?: rec.billId, rec.parliamentSession) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.externalBillId ?: rec.billId,
                                    style = DDTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = rec.billTitle ?: "Parliamentary Bill",
                                    style = DDTheme.typography.cardTitle,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                            DDPillBadge(
                                text = rec.choice.uppercase(),
                                backgroundColor = badgeColor.copy(alpha = 0.16f),
                                contentColor = badgeColor,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCompassSheet) {
        PoliticalAlignmentQuizSheet(
            draft = state.compassDraft,
            onAnswer = viewModel::answerCompassQuestion,
            onJumpToIndex = viewModel::jumpCompassIndex,
            onFinish = viewModel::finishCompassQuiz,
            onRetake = viewModel::retakeCompassQuiz,
            onDismiss = { showCompassSheet = false },
        )
    }

    state.celebration?.let { celebration ->
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissCelebration,
            containerColor = colors.cardBackground,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(56.dp),
                )
                Text(
                    text = "Vote Recorded",
                    style = DDTheme.typography.displayTitle,
                    color = colors.textPrimary,
                )
                Text(
                    text = "You voted ${celebration.choiceLabel} on ${celebration.title}.",
                    style = DDTheme.typography.body,
                    color = colors.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DDPillBadge(
                        text = "${celebration.streakCount}-day streak",
                        backgroundColor = colors.brandPurple.copy(alpha = 0.14f),
                        contentColor = colors.brandPurple,
                    )
                    DDPillBadge(
                        text = "+${celebration.rewardPoints} credits",
                        backgroundColor = colors.green.copy(alpha = 0.14f),
                        contentColor = colors.green,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                DDChunkyButton(text = "Continue", onClick = viewModel::dismissCelebration)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
