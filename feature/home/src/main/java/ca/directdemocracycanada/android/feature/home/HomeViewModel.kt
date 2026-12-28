package ca.directdemocracycanada.android.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.AuthSessionState
import ca.directdemocracycanada.android.core.data.BillsRepository
import ca.directdemocracycanada.android.core.data.CivicVoteStore
import ca.directdemocracycanada.android.core.data.HomeRepository
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.model.ApiUser
import ca.directdemocracycanada.android.core.model.ApiVote
import ca.directdemocracycanada.android.core.model.BillJurisdiction
import ca.directdemocracycanada.android.core.model.DailyActionPayload
import ca.directdemocracycanada.android.core.model.IntelDigest
import ca.directdemocracycanada.android.core.model.StreakPayload
import ca.directdemocracycanada.android.core.model.UserVoteRecord
import ca.directdemocracycanada.android.core.model.VoteChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import javax.inject.Inject

data class ActionCelebration(
    val title: String,
    val choiceLabel: String,
    val streakCount: Int,
    val rewardPoints: Int,
)

data class HouseStoryItem(
    val id: String,
    val title: String,
    val meta: String,
)

data class HomeUiState(
    val greeting: String = "Good day",
    val today: java.time.LocalDate = java.time.LocalDate.now(),
    val user: ApiUser? = null,
    val isAuthenticated: Boolean = false,
    val showWelcomeCard: Boolean = false,
    val streak: StreakPayload? = null,
    val dailyAction: DailyActionPayload? = null,
    val heroVote: ApiVote? = null,
    val totalOpenVotesCount: Int = 0,
    val nextUpVote: ApiVote? = null,
    val closingSoonVotes: List<ApiVote> = emptyList(),
    val houseStories: List<HouseStoryItem> = emptyList(),
    val recentVotes: List<UserVoteRecord> = emptyList(),
    val userVotesByKey: Map<String, VoteChoice> = emptyMap(),
    val compassDraft: PoliticalAlignmentDraft = PoliticalAlignmentDraft(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isVoting: Boolean = false,
    val errorMessage: String? = null,
    /** Today's votes couldn't load (offline): show a retry card, not "caught up". */
    val offlineMessage: String? = null,
    val celebration: ActionCelebration? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val homeRepository: HomeRepository,
    private val billsRepository: BillsRepository,
    private val voteStore: CivicVoteStore,
    private val metadataStore: SessionMetadataStore,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var firstTapLogged = false
    private var cachedFederalVotes: List<ApiVote> = emptyList()
    private var cachedProvincialVotes: List<ApiVote> = emptyList()

    init {
        observeAuthAndVotes()
        loadLocalPreferences()
        refresh()
    }

    private fun compassUserKey(): String = authRepository.currentUser?.id?.takeIf { it.isNotBlank() } ?: "guest"

    private fun loadLocalPreferences() {
        viewModelScope.launch {
            val userId = authRepository.currentUser?.id?.takeIf { it.isNotBlank() } ?: "anon"
            val welcomeDismissed = metadataStore.isHomeWelcomeDismissed(userId)
            val savedCompass = metadataStore.getCompassDraftJson(compassUserKey())
                ?.let { raw -> runCatching { json.decodeFromString<PoliticalAlignmentDraft>(raw) }.getOrNull() }
                ?: PoliticalAlignmentDraft()
            _uiState.update {
                it.copy(
                    showWelcomeCard = !welcomeDismissed,
                    compassDraft = savedCompass,
                )
            }
        }
    }

    private fun observeAuthAndVotes() {
        viewModelScope.launch {
            var lastProvinceKey: String? = null
            var lastUserId: String? = null
            authRepository.sessionState.collect { session ->
                val user = (session as? AuthSessionState.Authenticated)?.user
                val isAuth = user != null
                _uiState.update {
                    it.copy(
                        user = user,
                        isAuthenticated = isAuth,
                        greeting = computeGreeting(user?.resolvedName),
                    )
                }
                val newUserId = user?.id
                val newProvinceKey = "${user?.province.orEmpty()}|${user?.postalCode.orEmpty()}"
                if (lastUserId != null && lastUserId != newUserId) {
                    loadLocalPreferences()
                }
                if (lastProvinceKey != null && lastProvinceKey != newProvinceKey) {
                    refresh(isPullRefresh = true)
                }
                lastUserId = newUserId
                lastProvinceKey = newProvinceKey
            }
        }
        viewModelScope.launch {
            var lastVoteCount = -1
            voteStore.choicesByKey.collect { choices ->
                // A vote recorded anywhere (a bill page, or the guest vote saved at sign-in)
                // changes the streak, so reload it instead of waiting for a manual refresh.
                // One new vote, not the whole history arriving at sign-in/startup (Home loads the streak then).
                if (lastVoteCount >= 0 && choices.size == lastVoteCount + 1 && authRepository.isAuthenticated) {
                    viewModelScope.launch {
                        homeRepository.fetchStreak().getOrNull()?.let { s -> _uiState.update { it.copy(streak = s) } }
                    }
                }
                lastVoteCount = choices.size
                _uiState.update { state ->
                    val updated = state.copy(
                        userVotesByKey = choices,
                        recentVotes = voteStore.records.value.take(4),
                    )
                    if (cachedFederalVotes.isNotEmpty() && state.isAuthenticated) {
                        recomputeFeedLists(updated, state.dailyAction, cachedFederalVotes, cachedProvincialVotes, true)
                    } else {
                        updated
                    }
                }
            }
        }
        viewModelScope.launch {
            voteStore.records.collect { records ->
                _uiState.update { it.copy(recentVotes = records.take(4)) }
            }
        }
    }

    fun onHomeAppeared() {
        analytics.markSessionStart()
        analytics.track(AnalyticsEvent.HomeAppeared)
    }

    fun logFirstTap(target: String) {
        if (!firstTapLogged) {
            firstTapLogged = true
            analytics.track(AnalyticsEvent.HomeFirstTap(target))
        }
    }

    fun dismissWelcomeCard() {
        _uiState.update { it.copy(showWelcomeCard = false) }
        viewModelScope.launch {
            val userId = authRepository.currentUser?.id?.takeIf { it.isNotBlank() } ?: "anon"
            metadataStore.dismissHomeWelcome(userId)
        }
    }

    fun answerCompassQuestion(questionId: String, value: Int) {
        _uiState.update { state ->
            val updatedAnswers = state.compassDraft.answers + (questionId to value)
            val nextIdx = (state.compassDraft.currentIndex + 1).coerceAtMost(PoliticalAlignmentEngine.questions.lastIndex)
            val nextDraft = state.compassDraft.copy(
                answers = updatedAnswers,
                currentIndex = nextIdx,
            )
            persistCompassDraft(nextDraft)
            state.copy(compassDraft = nextDraft)
        }
    }

    fun jumpCompassIndex(index: Int) {
        _uiState.update { state ->
            val nextDraft = state.compassDraft.copy(
                currentIndex = index.coerceIn(0, PoliticalAlignmentEngine.questions.lastIndex),
            )
            persistCompassDraft(nextDraft)
            state.copy(compassDraft = nextDraft)
        }
    }

    fun finishCompassQuiz() {
        _uiState.update { state ->
            val result = PoliticalAlignmentEngine.resolve(state.compassDraft.answers)
            val nextDraft = state.compassDraft.copy(result = result)
            persistCompassDraft(nextDraft)
            state.copy(compassDraft = nextDraft)
        }
    }

    fun retakeCompassQuiz() {
        val empty = PoliticalAlignmentDraft()
        persistCompassDraft(empty)
        _uiState.update { it.copy(compassDraft = empty) }
    }

    private fun persistCompassDraft(draft: PoliticalAlignmentDraft) {
        viewModelScope.launch {
            val payload = runCatching { json.encodeToString(draft) }.getOrNull() ?: return@launch
            metadataStore.saveCompassDraftJson(compassUserKey(), payload)
        }
    }

    /** The app can sit in the background overnight: on return, reload today's vote, date and greeting. */
    fun refreshIfNewDay() {
        if (java.time.LocalDate.now() != _uiState.value.today) {
            refresh()
        } else {
            _uiState.update { it.copy(greeting = computeGreeting(it.user?.resolvedName)) }
        }
    }

    fun refresh(isPullRefresh: Boolean = false) {
        viewModelScope.launch {
            val user = authRepository.currentUser
            val isAuth = authRepository.isAuthenticated
            _uiState.update {
                it.copy(
                    isLoading = !isPullRefresh && it.heroVote == null,
                    isRefreshing = isPullRefresh,
                    errorMessage = null,
                    user = user,
                    isAuthenticated = isAuth,
                    greeting = computeGreeting(user?.resolvedName),
                    today = java.time.LocalDate.now(),
                )
            }

            val data = homeRepository.bootstrap(
                isAuthenticated = isAuth,
                province = user?.province,
                postalCode = user?.postalCode,
            )
            cachedFederalVotes = data.upcomingVotes
            cachedProvincialVotes = data.provincialUpcomingVotes
            val houseStories = pickHouseStories(data.intelDigest)

            _uiState.update { state ->
                recomputeFeedLists(
                    state = state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        streak = data.streak,
                        dailyAction = data.dailyAction,
                        houseStories = houseStories,
                        offlineMessage = data.offlineMessage,
                    ),
                    dailyAction = data.dailyAction,
                    federalUpcoming = data.upcomingVotes,
                    provincialUpcoming = data.provincialUpcomingVotes,
                    isAuth = isAuth,
                )
            }

            val heroVote = _uiState.value.heroVote
            val primaryType = data.dailyAction?.type ?: if (heroVote != null) "bill" else "caught_up"
            analytics.track(AnalyticsEvent.HomePrimaryActVisible(primaryType))
            data.dailyAction?.let { analytics.track(AnalyticsEvent.DailyActionViewed(it.type)) }
        }
    }

    private fun isUnvoted(v: ApiVote): Boolean =
        !voteStore.hasVoted(v.id, v.uuid, v.externalBillId, v.voteIdentifier) &&
            v.voted != true && v.userChoice == null

    private fun recomputeFeedLists(
        state: HomeUiState,
        dailyAction: DailyActionPayload?,
        federalUpcoming: List<ApiVote>,
        provincialUpcoming: List<ApiVote>,
        isAuth: Boolean,
    ): HomeUiState {
        val combined = federalUpcoming + provincialUpcoming
        val openPool = if (isAuth) combined.filter(::isUnvoted) else combined
        val heroVote = resolveHeroVote(dailyAction, federalUpcoming, provincialUpcoming, isAuth)
        val heroKeys = buildSet {
            dailyAction?.billId?.lowercase()?.let(::add)
            heroVote?.externalBillId?.lowercase()?.let(::add)
            heroVote?.voteIdentifier?.lowercase()?.let(::add)
        }
        val heroJurisdiction = heroVote?.let { BillJurisdiction.of(it.voteIdentifier) }

        val remainingPool = openPool.filter { vote ->
            val ext = vote.externalBillId?.lowercase()
            val vid = vote.voteIdentifier.lowercase()
            ext !in heroKeys && vid !in heroKeys
        }

        // Canvas H1: prefer the other government's next bill in Next Up when available
        val nextUp = remainingPool.firstOrNull { vote ->
            heroJurisdiction != null && BillJurisdiction.of(vote.voteIdentifier) != heroJurisdiction
        } ?: remainingPool.firstOrNull()

        val nextUpKey = nextUp?.voteIdentifier?.lowercase()
        val closingSoon = remainingPool
            .filter { it.voteIdentifier.lowercase() != nextUpKey }
            .take(5)

        return state.copy(
            heroVote = heroVote,
            totalOpenVotesCount = openPool.size,
            nextUpVote = nextUp,
            closingSoonVotes = closingSoon,
        )
    }

    fun castHeroVote(vote: ApiVote, choiceRaw: String, onRequireSignIn: () -> Unit) {
        val choice = VoteChoice.fromRaw(choiceRaw) ?: return
        if (!authRepository.isAuthenticated) {
            // Hold the vote, then sign in; it's sent once they're signed in.
            viewModelScope.launch {
                billsRepository.holdGuestVote(
                    externalBillId = vote.voteIdentifier,
                    billId = vote.uuid ?: vote.billId ?: vote.id,
                    choice = choice,
                    title = vote.title,
                    summary = vote.glanceSummary,
                    parliamentSession = vote.parliamentSession,
                )
                onRequireSignIn()
            }
            return
        }
        logFirstTap("daily_action")
        analytics.track(AnalyticsEvent.DailyActionStarted(_uiState.value.dailyAction?.type ?: "bill"))

        viewModelScope.launch {
            _uiState.update { it.copy(isVoting = true, errorMessage = null) }
            billsRepository.submitVote(
                externalBillId = vote.voteIdentifier,
                billId = vote.uuid ?: vote.billId ?: vote.id,
                choice = choice,
                title = vote.title,
                summary = vote.glanceSummary,
                introducedDate = vote.introducedDate,
                parliamentSession = vote.parliamentSession,
            ).onSuccess {
                val updatedStreak = homeRepository.fetchStreak().getOrNull() ?: _uiState.value.streak
                val streakCount = updatedStreak?.currentStreak ?: 1
                analytics.track(AnalyticsEvent.ActionCompleteShown("bill"))
                if (streakCount > 0) {
                    analytics.track(AnalyticsEvent.StreakSecured(streakCount))
                }
                _uiState.update {
                    it.copy(
                        isVoting = false,
                        streak = updatedStreak,
                        celebration = ActionCelebration(
                            title = vote.displayHeadline,
                            choiceLabel = choice.displayLabel,
                            streakCount = streakCount,
                            rewardPoints = _uiState.value.dailyAction?.rewardPoints ?: 10,
                        ),
                    )
                }
                refresh(isPullRefresh = true)
            }.onFailure { e ->
                _uiState.update { it.copy(isVoting = false, errorMessage = e.message ?: "Could not submit vote.") }
            }
        }
    }

    fun dismissCelebration() {
        _uiState.update { it.copy(celebration = null) }
    }

    private fun resolveHeroVote(
        action: DailyActionPayload?,
        federalUpcoming: List<ApiVote>,
        provincialUpcoming: List<ApiVote>,
        isAuth: Boolean,
    ): ApiVote? {
        val all = federalUpcoming + provincialUpcoming
        if (action?.type == "bill" && !action.billId.isNullOrBlank()) {
            val target = action.billId!!.trim().lowercase()
            all.firstOrNull {
                (it.externalBillId?.lowercase() == target || it.voteIdentifier.lowercase() == target || it.uuid?.lowercase() == target) &&
                    (!isAuth || isUnvoted(it))
            }?.let { return it }
        }
        return if (isAuth) {
            all.firstOrNull(::isUnvoted)
        } else {
            all.firstOrNull()
        }
    }

    companion object {
        private val houseSectionOrder = listOf("policy", "politics")

        fun pickHouseStories(digest: IntelDigest?): List<HouseStoryItem> {
            if (digest == null) return emptyList()
            val picked = houseSectionOrder.flatMap { sectionId ->
                digest.sections.firstOrNull { it.id.equals(sectionId, ignoreCase = true) }?.stories.orEmpty()
            }
            return picked.take(3).map { story ->
                val meta = buildString {
                    if (story.category.isNotBlank()) append(story.category.replaceFirstChar { it.uppercase() })
                    if (story.sourceCount > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${story.sourceCount} sources")
                    }
                }
                HouseStoryItem(
                    id = story.storyId.ifBlank { story.title },
                    title = story.title,
                    meta = meta,
                )
            }
        }

        fun computeGreeting(name: String?, hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
            val prefix = when (hourOfDay) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                else -> "Good evening"
            }
            val firstName = name?.trim()?.substringBefore(" ")?.takeIf { it.isNotEmpty() }
            return if (firstName != null) "$prefix, $firstName" else prefix
        }
    }
}
