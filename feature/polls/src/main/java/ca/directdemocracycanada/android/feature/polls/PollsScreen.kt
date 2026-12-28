package ca.directdemocracycanada.android.feature.polls

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.PollsRepository
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.designsystem.R
import ca.directdemocracycanada.android.core.model.PollTopic
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import kotlin.math.roundToInt

data class PollsUiState(
    val topics: List<PollTopic> = emptyList(),
    val isAuthenticated: Boolean = false,
    val isLoading: Boolean = true,
    val submittingTopicId: String? = null,
    val revealedTopicId: String? = null,
    val issueRatings: Map<String, Int> = emptyMap(),
    val isSavingRatings: Boolean = false,
    val ratingsMessage: String? = null,
    val errorMessage: String? = null,
) {
    val activeDeckTopic: PollTopic?
        get() = topics.firstOrNull { it.id == revealedTopicId }
            ?: topics.firstOrNull { it.userVote == null }

    val answeredTopics: List<PollTopic>
        get() = topics.filter { it.userVote != null }
}

@HiltViewModel
class PollsViewModel @Inject constructor(
    private val pollsRepository: PollsRepository,
    private val authRepository: AuthRepository,
    private val metadataStore: SessionMetadataStore,
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }

    private val _uiState = MutableStateFlow(PollsUiState())
    val uiState: StateFlow<PollsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val isAuth = authRepository.isAuthenticated
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, isAuthenticated = isAuth) }
            pollsRepository.fetchTopics()
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, topics = list) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }

            if (isAuth) {
                pollsRepository.fetchIssueRatings()
                    .onSuccess { map -> if (map.isNotEmpty()) _uiState.update { it.copy(issueRatings = map) } }
            } else {
                metadataStore.getGuestPulseRatingsJson()?.let { raw ->
                    runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrNull()?.let { map ->
                        _uiState.update { it.copy(issueRatings = map) }
                    }
                }
            }
        }
    }

    fun vote(topicId: String, choice: String, onRequireSignIn: () -> Unit) {
        if (!authRepository.isAuthenticated) {
            onRequireSignIn()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(submittingTopicId = topicId, errorMessage = null) }
            pollsRepository.submitTopicVote(topicId, choice)
                .onSuccess { tallies ->
                    _uiState.update { s ->
                        s.copy(
                            submittingTopicId = null,
                            revealedTopicId = topicId,
                            topics = s.topics.map { topic ->
                                if (topic.id == topicId) {
                                    topic.copy(userVote = choice, tallies = tallies, totalVotes = tallies.total)
                                } else {
                                    topic
                                }
                            },
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(submittingTopicId = null, errorMessage = e.message) }
                }
        }
    }

    fun advanceDeck() {
        _uiState.update { it.copy(revealedTopicId = null) }
    }

    fun updateIssueRating(key: String, value: Int) {
        _uiState.update { it.copy(issueRatings = it.issueRatings + (key to value), ratingsMessage = null) }
    }

    fun saveIssueRatings() {
        val current = _uiState.value.issueRatings.ifEmpty {
            canadianPulseIssues.associate { it.key to 50 }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRatings = true, ratingsMessage = null) }
            if (authRepository.isAuthenticated) {
                pollsRepository.submitIssueRatings(current)
                    .onSuccess { _uiState.update { it.copy(isSavingRatings = false, ratingsMessage = "Saved to your riding's pulse!") } }
                    .onFailure { e -> _uiState.update { it.copy(isSavingRatings = false, ratingsMessage = e.message) } }
            } else {
                runCatching { metadataStore.saveGuestPulseRatingsJson(json.encodeToString(current)) }
                _uiState.update { it.copy(isSavingRatings = false, ratingsMessage = "Saved locally — sign in anytime to include your riding.") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollsScreen(
    onBack: () -> Unit,
    onRequireSignIn: () -> Unit,
    viewModel: PollsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    val context = LocalContext.current
    var showIssuesSheet by remember { mutableStateOf(false) }
    var showArchiveSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text("Daily Pulse Polls", style = DDTheme.typography.cardTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::load) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh polls", tint = colors.textPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textPrimary,
                    navigationIconContentColor = colors.textPrimary,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = spacing.screenInset, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            state.errorMessage?.let { err ->
                Text(err, style = DDTheme.typography.bodySecondary, color = colors.red)
            }

            // Segmented Poll Deck Progress Rail (matching iOS PollDeckView)
            if (state.topics.isNotEmpty()) {
                val activeId = state.activeDeckTopic?.id
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    state.topics.forEach { t ->
                        val isAnswered = t.userVote != null
                        val isCurrent = t.id == activeId
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when {
                                        isAnswered -> colors.brandPurple
                                        isCurrent -> colors.brandPurple.copy(alpha = 0.45f)
                                        else -> colors.cardEdge
                                    },
                                ),
                        )
                    }
                }
            }

            // Main Swipeable Poll Deck Area
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    state.isLoading -> {
                        CircularProgressIndicator(color = colors.brandPurple)
                    }

                    state.topics.isEmpty() -> {
                        DDCard(cornerRadius = 22.dp) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            ) {
                                Text("No active polls right now.", style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                DDSecondaryButton(text = "Refresh", onClick = viewModel::load)
                            }
                        }
                    }

                    state.activeDeckTopic == null -> {
                        // PollDayCompleteCard matching iOS
                        DDCard(cornerRadius = 24.dp, elevation = if (colors.isDark) 0.dp else 10.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.dd_beaver_jump),
                                    contentDescription = "All caught up",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(132.dp),
                                )
                                DDPillBadge("ALL CAUGHT UP", colors.green.copy(alpha = 0.16f), colors.green)
                                Text(
                                    text = "You answered today's pulse!",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Rate the top issues facing your riding or review how Canada voted below.",
                                    style = DDTheme.typography.bodySecondary,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                                DDChunkyButton(text = "Rate Riding Issues", onClick = { showIssuesSheet = true })
                            }
                        }
                    }

                    else -> {
                        val topic = state.activeDeckTopic!!
                        val isRevealed = topic.id == state.revealedTopicId && topic.userVote != null
                        val isBusy = state.submittingTopicId == topic.id
                        var dragX by remember(topic.id) { mutableFloatStateOf(0f) }
                        val animatedDrag by animateFloatAsState(targetValue = dragX, label = "pollSwipe")
                        val dragBorder = when {
                            animatedDrag > 60f -> colors.voteYes
                            animatedDrag < -60f -> colors.voteNo
                            else -> colors.cardEdge
                        }

                        DDCard(
                            cornerRadius = 24.dp,
                            borderColor = dragBorder,
                            elevation = if (colors.isDark) 0.dp else 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(animatedDrag.roundToInt(), 0) }
                                .graphicsLayer { rotationZ = (animatedDrag / 45f).coerceIn(-8f, 8f) }
                                .pointerInput(topic.id, isRevealed, isBusy) {
                                    if (!isRevealed && !isBusy) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                when {
                                                    dragX > 160f -> viewModel.vote(topic.id, "FOR", onRequireSignIn)
                                                    dragX < -160f -> viewModel.vote(topic.id, "AGAINST", onRequireSignIn)
                                                }
                                                dragX = 0f
                                            },
                                            onDragCancel = { dragX = 0f },
                                            onHorizontalDrag = { _, amount -> dragX += amount },
                                        )
                                    }
                                },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    when {
                                        animatedDrag > 60f -> DDPillBadge("SUPPORT →", colors.voteYes.copy(alpha = 0.18f), colors.voteYes)
                                        animatedDrag < -60f -> DDPillBadge("← OPPOSE", colors.voteNo.copy(alpha = 0.18f), colors.voteNo)
                                        else -> DDPillBadge(
                                            text = topic.category.ifBlank { "NATIONAL PULSE" }.uppercase(),
                                            backgroundColor = colors.brandPurple.copy(alpha = 0.14f),
                                            contentColor = colors.brandPurple,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Daily Pulse on DirectDemocracy Canada:\n\"${topic.question}\"\nhttps://www.directdemocracycanada.ca/polls",
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Poll"))
                                        },
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "Share poll", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                Text(
                                    text = topic.question,
                                    fontSize = 22.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary,
                                )
                                topic.context?.takeIf { it.isNotBlank() }?.let { ctx ->
                                    Text(ctx, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                }

                                if (isRevealed) {
                                    val total = topic.tallies.total.coerceAtLeast(1)
                                    val forPct = (topic.tallies.forCount * 100) / total
                                    val againstPct = (topic.tallies.against * 100) / total
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("HOW CANADA VOTED (${topic.tallies.total} RESPONSES)", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                        PollResultMeter("Support", forPct, colors.voteYes)
                                        PollResultMeter("Oppose", againstPct, colors.voteNo)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        DDChunkyButton(text = "Next Poll", onClick = viewModel::advanceDeck)
                                    }
                                } else {
                                    Text(
                                        text = "Swipe right to Support · Swipe left to Oppose",
                                        style = DDTheme.typography.caption,
                                        color = colors.textSecondary,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PollOptionButton(
                                            label = "Support",
                                            selected = false,
                                            activeColor = colors.voteYes,
                                            enabled = !isBusy,
                                            onClick = { viewModel.vote(topic.id, "FOR", onRequireSignIn) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        PollOptionButton(
                                            label = "Oppose",
                                            selected = false,
                                            activeColor = colors.voteNo,
                                            enabled = !isBusy,
                                            onClick = { viewModel.vote(topic.id, "AGAINST", onRequireSignIn) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        PollOptionButton(
                                            label = "Skip",
                                            selected = false,
                                            activeColor = colors.voteAbstain,
                                            enabled = !isBusy,
                                            onClick = { viewModel.vote(topic.id, "SKIP", onRequireSignIn) },
                                            modifier = Modifier.weight(0.75f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom 2-Tile Shortcut Rail matching iOS PollsView
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DDCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showIssuesSheet = true },
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = colors.brandPurple, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Riding Issues", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text("Rate 10 priorities", style = DDTheme.typography.caption, color = colors.textSecondary)
                }
                DDCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showArchiveSheet = true },
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = colors.brandPurple, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Past Polls", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text("${state.answeredTopics.size} answered", style = DDTheme.typography.caption, color = colors.textSecondary)
                }
            }

            Text(
                text = "Answers are anonymous. Aggregate results are published in the weekly Trending digest.",
                fontSize = 10.sp,
                color = colors.slate400,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
        }
    }

    if (showIssuesSheet) {
        DistrictPulseIssuesSheet(
            ratings = state.issueRatings,
            isSaving = state.isSavingRatings,
            statusMessage = state.ratingsMessage,
            isAuthenticated = state.isAuthenticated,
            onRatingChanged = viewModel::updateIssueRating,
            onSave = viewModel::saveIssueRatings,
            onDismiss = { showIssuesSheet = false },
        )
    }

    if (showArchiveSheet) {
        ModalBottomSheet(onDismissRequest = { showArchiveSheet = false }, containerColor = colors.background) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text("Answered Polls", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                }
                if (state.answeredTopics.isEmpty()) {
                    item {
                        DDCard(elevation = 0.dp) {
                            Text("Answer a poll in the deck above to see your history here.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                        }
                    }
                } else {
                    items(state.answeredTopics, key = { it.id }) { topic ->
                        val total = topic.tallies.total.coerceAtLeast(1)
                        val forPct = (topic.tallies.forCount * 100) / total
                        DDCard(elevation = 0.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(topic.question, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                Text(
                                    text = "You voted ${topic.userVote} · $forPct% Support (${topic.tallies.total} total)",
                                    style = DDTheme.typography.caption,
                                    color = colors.brandPurple,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PollResultMeter(label: String, percent: Int, color: Color) {
    val colors = DDTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            Text("$percent%", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = color)
        }
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = colors.secondaryBackground,
        )
    }
}

@Composable
private fun PollOptionButton(
    label: String,
    selected: Boolean,
    activeColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) activeColor else activeColor.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, activeColor.copy(alpha = if (selected) 1f else 0.45f)),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = DDTheme.typography.buttonLabel,
                color = if (selected) Color.White else activeColor,
            )
        }
    }
}
