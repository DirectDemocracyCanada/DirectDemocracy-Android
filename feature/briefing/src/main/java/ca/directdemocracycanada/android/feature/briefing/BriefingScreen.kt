package ca.directdemocracycanada.android.feature.briefing

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.directdemocracycanada.android.core.designsystem.DDBillNumberTile
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCapsuleSwitch
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCircleButton
import ca.directdemocracycanada.android.core.designsystem.DDLedgerDivider
import ca.directdemocracycanada.android.core.designsystem.DDLedgerGroupCard
import ca.directdemocracycanada.android.core.designsystem.DDLedgerSectionTitle
import ca.directdemocracycanada.android.core.designsystem.DDLedgerTopBand
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import kotlinx.coroutines.launch

@Composable
fun BriefingScreen(
    onRequireSignIn: () -> Unit = {},
    viewModel: BriefingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.reloadIfNewDay()
        onPauseOrDispose { }
    }
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var showArchiveSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showEconomySheet by remember { mutableStateOf(false) }
    var showFinanceSheet by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == 1) {
            viewModel.loadPersonalBriefIfNeeded()
        }
    }

    val daily = state.bundle?.daily
    val intel = state.bundle?.intel
    val headline = intel?.headline?.takeIf { it.isNotBlank() } ?: daily?.headline ?: "Today in Canada"
    val takeaways = intel?.takeaways?.takeIf { it.isNotEmpty() } ?: daily?.structured?.takeaways.orEmpty()
    val dateLabel = formatBriefDate(intel?.date) ?: "Today"

    val isGeneral = pagerState.currentPage == 0
    val topBandTint = if (isGeneral) colors.ledgerTopBand else colors.brandPurple.copy(alpha = 0.24f)

    Column(modifier = Modifier.fillMaxSize()) {
        // iOS BriefDigestHeader + BriefDigestModeSwitch on smooth top band
        DDLedgerTopBand(bandColor = topBandTint, fadeHeight = 28.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenInset)
                    .padding(top = 6.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = dateLabel,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isGeneral) Color.White else colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    DDLedgerCircleButton(
                        icon = Icons.Default.History,
                        contentDescription = "Past briefs",
                        onClick = {
                            viewModel.loadArchive()
                            showArchiveSheet = true
                        },
                    )
                    DDLedgerCircleButton(
                        icon = Icons.Default.Share,
                        contentDescription = "Share brief",
                        onClick = {
                            viewModel.trackShareOpened()
                            showShareSheet = true
                        },
                    )
                }

                DDLedgerCapsuleSwitch(
                    options = listOf(0 to "General", 1 to "For you"),
                    selected = pagerState.currentPage,
                    onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
                    onDarkBand = isGeneral,
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            if (page == 0) {
                GeneralBriefPage(
                    state = state,
                    onRefresh = { viewModel.load(isPullRefresh = true) },
                    onRetry = { viewModel.load(isPullRefresh = false) },
                    onOpenEconomy = {
                        viewModel.loadEconomyDashboard()
                        showEconomySheet = true
                    },
                    onOpenFinance = {
                        viewModel.loadFinanceDashboard()
                        showFinanceSheet = true
                    },
                    onSubmitFeedback = { rating, comment -> viewModel.submitFeedback(rating, comment, "daily") },
                )
            } else {
                PersonalizedBriefPage(
                    state = state,
                    onRequireSignIn = onRequireSignIn,
                    onRetry = { viewModel.loadPersonalBriefIfNeeded(force = true) },
                )
            }
        }
    }

    if (showArchiveSheet) {
        BriefingArchiveSheet(
            items = state.archiveItems,
            isLoading = state.isLoadingArchive,
            selectedDate = state.selectedArchiveDate,
            selectedBrief = state.selectedArchiveBrief,
            isLoadingDetail = state.isLoadingArchiveBrief,
            onSelectDate = viewModel::openArchiveDate,
            onBackToList = viewModel::clearSelectedArchiveDate,
            onDismiss = {
                viewModel.clearSelectedArchiveDate()
                showArchiveSheet = false
            },
        )
    }

    if (showShareSheet) {
        BriefShareSheet(
            dateLabel = dateLabel,
            headline = headline,
            takeaways = takeaways,
            onShared = { viewModel.trackShareCompleted() },
            onDismiss = { showShareSheet = false },
        )
    }

    if (showEconomySheet) {
        EconomicIndicatorsSheet(
            data = state.economyData,
            isLoading = state.isLoadingEconomy,
            onSelectIndicator = viewModel::selectIndicator,
            onDismiss = { showEconomySheet = false },
        )
    }

    state.selectedIndicator?.let { selected ->
        IndicatorDetailSheet(
            indicator = selected,
            series = state.indicatorSeries,
            isLoading = state.isLoadingIndicatorSeries,
            onDismiss = viewModel::dismissIndicatorDetail,
        )
    }

    if (showFinanceSheet) {
        TransparencyFinanceSheet(
            data = state.financeData,
            isLoading = state.isLoadingFinance,
            onDismiss = { showFinanceSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeneralBriefPage(
    state: BriefingUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onOpenEconomy: () -> Unit,
    onOpenFinance: () -> Unit,
    onSubmitFeedback: (Int, String?) -> Unit,
) {
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    val uriHandler = LocalUriHandler.current
    var expandedIds by remember { mutableStateOf(emptySet<String>()) }

    when {
        state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.brandPurple)
            }
        }

        state.bundle == null -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.errorMessage ?: "Today's briefing is unavailable.", style = DDTheme.typography.body, color = colors.textSecondary)
                    DDSecondaryButton(text = "Try again", onClick = onRetry)
                }
            }
        }

        else -> {
            val daily = state.bundle.daily
            val intel = state.bundle.intel
            val headline = intel?.headline?.takeIf { it.isNotBlank() } ?: daily?.headline ?: "Today in Canada"
            val tldr = intel?.tldr?.takeIf { it.isNotBlank() } ?: daily?.structured?.tldr ?: daily?.summary
            val takeaways = intel?.takeaways?.takeIf { it.isNotEmpty() } ?: daily?.structured?.takeaways.orEmpty()
            val watchThis = intel?.watchThis?.takeIf { it.isNotBlank() } ?: daily?.structured?.watchThis
            val sections = intel?.sections.orEmpty()

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = spacing.screenInset, end = spacing.screenInset, top = 12.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
                ) {
                item {
                    DDCard(cornerRadius = spacing.heroCardCorner, elevation = if (colors.isDark) 0.dp else 8.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DDPillBadge("TOP STORY", colors.brandPurple.copy(alpha = 0.14f), colors.brandPurple)
                            Text(headline, fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            if (!tldr.isNullOrBlank()) {
                                Text(tldr, style = DDTheme.typography.body, color = colors.textSecondary)
                            }
                        }
                    }
                }

                if (takeaways.isNotEmpty() || !watchThis.isNullOrBlank()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DDLedgerSectionTitle(title = "3 things to know")
                            DDLedgerGroupCard {
                                takeaways.forEachIndexed { idx, bullet ->
                                    if (idx > 0) DDLedgerDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        DDBillNumberTile(billNumber = "${idx + 1}", size = 32.dp)
                                        Text(bullet, style = DDTheme.typography.body, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    }
                                }
                                if (!watchThis.isNullOrBlank()) {
                                    if (takeaways.isNotEmpty()) DDLedgerDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colors.closingSoon.copy(alpha = 0.08f))
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, tint = colors.closingSoon, modifier = Modifier.size(19.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Watch this", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.closingSoon)
                                            Text(watchThis, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                sections.forEach { section ->
                    if (section.stories.isNotEmpty()) {
                        item(key = "sec-${section.id}") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DDLedgerSectionTitle(
                                    title = "${section.emoji} ${section.label}".trim(),
                                    countText = "${section.stories.size}",
                                )
                                DDLedgerGroupCard {
                                    section.stories.forEachIndexed { idx, story ->
                                        if (idx > 0) DDLedgerDivider()
                                        val isOpen = story.storyId in expandedIds
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandedIds = if (isOpen) expandedIds - story.storyId else expandedIds + story.storyId
                                                }
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Text(story.title, style = DDTheme.typography.cardTitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                                Icon(
                                                    imageVector = if (isOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = colors.slate400,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            AnimatedVisibility(visible = isOpen) {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(story.summary, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                                    story.impactSummary?.takeIf { it.isNotBlank() }?.let { imp ->
                                                        Text(imp, style = DDTheme.typography.caption, color = colors.brandPurple)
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

                // Compact iOS BriefIndicatorsRow + Federal Finances grouped ledger card
                item {
                    val indicators = intel?.economicSnapshot?.indicators.orEmpty()
                    val indicatorPreview = indicators.take(2)
                        .joinToString(" · ") { "${it.shortLabel} ${it.formattedValue}" }
                        .ifBlank { "Bank of Canada & Statistics Canada data" }
                    DDLedgerGroupCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenEconomy)
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.brandPurple.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = colors.brandPurple, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Economic indicators", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                                Text(indicatorPreview, fontSize = 12.sp, color = colors.textSecondary)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400, modifier = Modifier.size(16.dp))
                        }
                        DDLedgerDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenFinance)
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.brandPurple.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = colors.brandPurple, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Federal finances", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                                Text("Revenue, spending & budget flow", fontSize = 12.sp, color = colors.textSecondary)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                val stories = daily?.stories.orEmpty()
                if (sections.isEmpty() && stories.isNotEmpty()) {
                    item { Text("Top Stories", style = DDTheme.typography.sectionTitle, color = colors.textPrimary) }
                    items(stories, key = { it.url + it.title }) { story ->
                        DDCard(
                            onClick = if (story.url.isNotBlank()) {
                                { runCatching { uriHandler.openUri(story.url) } }
                            } else {
                                null
                            },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(story.source.uppercase(), style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                    if (story.url.isNotBlank()) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = colors.slate400, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Text(story.title, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                if (story.snippet.isNotBlank()) {
                                    Text(story.snippet, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }

                item {
                    DailyBriefingFeedbackCard(
                        initialRating = state.feedbackRating,
                        submitted = state.feedbackSubmitted,
                        isSubmitting = state.isSubmittingFeedback,
                        isAuthenticated = state.isAuthenticated,
                        onSubmit = onSubmitFeedback,
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun PersonalizedBriefPage(
    state: BriefingUiState,
    onRequireSignIn: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = spacing.screenInset, end = spacing.screenInset, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            !state.isAuthenticated -> {
                item {
                    DDCard(cornerRadius = spacing.heroCardCorner) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DDPillBadge("PERSONALIZED BRIEF", colors.brandPurple.copy(alpha = 0.14f), colors.brandPurple)
                            Text("Your news, filtered for your riding & interests", style = DDTheme.typography.sectionTitle, color = colors.textPrimary)
                            Text("Sign in to unlock a daily Canadian briefing tailored to your province, industry, and policy interests.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                            DDSecondaryButton(text = "Sign In or Create Account", onClick = onRequireSignIn)
                        }
                    }
                }
            }

            state.isLoadingPersonal -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.brandPurple)
                    }
                }
            }

            state.personalBrief != null -> {
                val brief = state.personalBrief
                item {
                    DDCard(cornerRadius = spacing.heroCardCorner) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DDPillBadge("FOR YOU TODAY", colors.brandPurple.copy(alpha = 0.14f), colors.brandPurple)
                            Text(brief.headline ?: "Your Personal Brief", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            val tldr = brief.structured?.tldr ?: brief.summary
                            if (!tldr.isNullOrBlank()) {
                                Text(tldr, style = DDTheme.typography.body, color = colors.textSecondary)
                            }
                        }
                    }
                }
                val takeaways = brief.structured?.takeaways.orEmpty()
                if (takeaways.isNotEmpty()) {
                    item {
                        DDCard(cornerRadius = spacing.heroCardCorner) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("KEY TAKEAWAYS FOR YOU", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                takeaways.forEach { bullet ->
                                    Text("• $bullet", style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }
                items(brief.stories.orEmpty(), key = { it.url + it.title }) { story ->
                    DDCard(
                        onClick = if (story.url.isNotBlank()) {
                            { runCatching { uriHandler.openUri(story.url) } }
                        } else {
                            null
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(story.source.uppercase(), style = DDTheme.typography.statLabel, color = colors.brandPurple)
                            Text(story.title, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                            if (story.snippet.isNotBlank()) {
                                Text(story.snippet, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    DDCard(cornerRadius = spacing.heroCardCorner) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DDPillBadge("PRO PERSONALIZED BRIEF", colors.brandPurple.copy(alpha = 0.14f), colors.brandPurple)
                            Text("Personalize your daily Canadian brief", style = DDTheme.typography.sectionTitle, color = colors.textPrimary)
                            Text(
                                text = state.personalError ?: "Complete your interests and upgrade to free Beta Pro in Account to receive a daily brief curated for your riding and life.",
                                style = DDTheme.typography.bodySecondary,
                                color = colors.textSecondary,
                            )
                            DDSecondaryButton(text = "Retry", onClick = onRetry)
                        }
                    }
                }
            }
        }
    }
}
