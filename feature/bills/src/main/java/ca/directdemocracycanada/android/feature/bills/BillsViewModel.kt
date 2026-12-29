package ca.directdemocracycanada.android.feature.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.AuthSessionState
import ca.directdemocracycanada.android.core.data.BillsRepository
import ca.directdemocracycanada.android.core.data.CivicVoteStore
import ca.directdemocracycanada.android.core.data.UserCivicRepository
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.model.AfterVoteSummary
import ca.directdemocracycanada.android.core.model.ApiBill
import ca.directdemocracycanada.android.core.model.BillDeepDivePayload
import ca.directdemocracycanada.android.core.model.BillDetailPayload
import ca.directdemocracycanada.android.core.model.BillJurisdiction
import ca.directdemocracycanada.android.core.model.BillSessionInfo
import ca.directdemocracycanada.android.core.model.MpBillOpinion
import ca.directdemocracycanada.android.core.model.UserVoteRecord
import ca.directdemocracycanada.android.core.model.VoteChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class BillsLedgerTab(val label: String) {
    UP_NEXT("Browse"),
    RECORD("My Record"),
}

data class BillsUiState(
    val selectedTab: BillsLedgerTab = BillsLedgerTab.UP_NEXT,
    val selectedJurisdiction: BillJurisdiction = BillJurisdiction.FEDERAL,
    val availableJurisdictions: List<BillJurisdiction> = BillJurisdiction.entries,
    val userProvince: String? = null,
    val userPostalCode: String? = null,
    val sessions: List<BillSessionInfo> = emptyList(),
    val selectedSession: String? = null,
    val bills: List<ApiBill> = emptyList(),
    val voteRecords: List<UserVoteRecord> = emptyList(),
    val searchQuery: String = "",
    val selectedStatus: String? = null,
    val selectedCategory: String? = null,
    val userVotes: Map<String, VoteChoice> = emptyMap(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class BillsViewModel @Inject constructor(
    private val billsRepository: BillsRepository,
    private val authRepository: AuthRepository,
    private val voteStore: CivicVoteStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BillsUiState())
    val uiState: StateFlow<BillsUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                val user = (session as? AuthSessionState.Authenticated)?.user
                _uiState.update {
                    it.copy(
                        userProvince = user?.province,
                        userPostalCode = user?.postalCode,
                        availableJurisdictions = BillJurisdiction.menuFor(user?.province, user?.postalCode),
                    )
                }
            }
        }
        viewModelScope.launch {
            voteStore.choicesByKey.collect { votes ->
                _uiState.update { it.copy(userVotes = votes) }
            }
        }
        viewModelScope.launch {
            voteStore.records.collect { records ->
                _uiState.update { it.copy(voteRecords = records) }
            }
        }
        loadSessions(BillJurisdiction.FEDERAL)
        loadBills(reset = true)
    }

    fun selectTab(tab: BillsLedgerTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectJurisdiction(jurisdiction: BillJurisdiction) {
        if (_uiState.value.selectedJurisdiction == jurisdiction) return
        _uiState.update {
            it.copy(
                selectedJurisdiction = jurisdiction,
                selectedSession = null,
                sessions = emptyList(),
            )
        }
        loadSessions(jurisdiction)
        loadBills(reset = true)
    }

    fun selectSession(session: String?) {
        _uiState.update { it.copy(selectedSession = session) }
        loadBills(reset = true)
    }

    fun onSearchChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(250)
            loadBills(reset = true)
        }
    }

    fun onStatusSelected(status: String?) {
        _uiState.update { it.copy(selectedStatus = status) }
        loadBills(reset = true)
    }

    fun onCategorySelected(category: String?) {
        _uiState.update { it.copy(selectedCategory = category) }
        loadBills(reset = true)
    }

    private fun loadSessions(jurisdiction: BillJurisdiction) {
        viewModelScope.launch {
            billsRepository.fetchBillSessions(jurisdiction)
                .onSuccess { data ->
                    _uiState.update { it.copy(sessions = data.sessions) }
                }
        }
    }

    fun loadBills(reset: Boolean = true, isPullRefresh: Boolean = false) {
        val s = _uiState.value
        val nextPage = if (reset) 1 else s.page + 1
        viewModelScope.launch {
            _uiState.update {
                if (reset) {
                    it.copy(
                        isLoading = !isPullRefresh,
                        isRefreshing = isPullRefresh,
                        errorMessage = null,
                        page = 1,
                    )
                } else {
                    it.copy(isLoadingMore = true, errorMessage = null)
                }
            }
            billsRepository.fetchBills(
                page = nextPage,
                limit = PAGE_SIZE,
                search = s.searchQuery.takeIf { it.isNotBlank() },
                status = s.selectedStatus,
                category = s.selectedCategory,
                parliamentSession = s.selectedSession,
                jurisdiction = s.selectedJurisdiction,
                forceRefresh = isPullRefresh,
            )
                .onSuccess { list ->
                    _uiState.update { state ->
                        val merged = if (reset) list else (state.bills + list).distinctBy { it.id.ifBlank { it.billNumber } }
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            bills = merged,
                            page = nextPage,
                            hasMore = list.size >= PAGE_SIZE,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = e.message ?: "Failed to load bills.",
                        )
                    }
                }
        }
    }

    fun voteForBill(bill: ApiBill): VoteChoice? =
        voteStore.choiceFor(bill.id, bill.externalBillId, bill.billNumber)

    companion object {
        private const val PAGE_SIZE = 25
    }
}

data class BillDetailUiState(
    val detail: BillDetailPayload? = null,
    val deepDive: BillDeepDivePayload? = null,
    val deepDiveGeneratedAt: String? = null,
    val isLoadingDeepDive: Boolean = false,
    val mpOpinions: List<MpBillOpinion> = emptyList(),
    val userChoice: VoteChoice? = null,
    val isFollowing: Boolean = false,
    val isVisitorJurisdiction: Boolean = false,
    val isAuthenticated: Boolean = false,
    val personalSummary: String? = null,
    val isLoadingPersonalSummary: Boolean = false,
    val personalSummaryError: String? = null,
    val needsAiConsentPrompt: Boolean = false,
    val afterVoteSummary: AfterVoteSummary? = null,
    val isLoadingAfterVote: Boolean = false,
    val isTogglingMpAlert: Boolean = false,
    val showVoteMoment: Boolean = false,
    val showAfterVoteSheet: Boolean = false,
    val isLoading: Boolean = true,
    val isVoting: Boolean = false,
    val voteJustRecorded: Boolean = false,
    /** What the server added for hearing both sides; null until it answers. */
    val debateXpAwarded: Int? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class BillDetailViewModel @Inject constructor(
    private val billsRepository: BillsRepository,
    private val userCivicRepository: UserCivicRepository,
    private val authRepository: AuthRepository,
    private val voteStore: CivicVoteStore,
    private val metadataStore: SessionMetadataStore,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BillDetailUiState())
    val uiState: StateFlow<BillDetailUiState> = _uiState.asStateFlow()

    private var loadedKey: String? = null
    private var unsentDebateXp: Int? = null

    init {
        // A guest who signs in from the bill keeps the XP they just earned.
        viewModelScope.launch {
            authRepository.sessionState.collect { if (it is AuthSessionState.Authenticated) sendDebateXp() }
        }
    }

    fun recordDebateXp(xp: Int) {
        unsentDebateXp = xp
        sendDebateXp()
    }

    private fun sendDebateXp() {
        val xp = unsentDebateXp?.takeIf { it > 0 } ?: return
        val billId = _uiState.value.detail?.let { it.uuid ?: it.id } ?: return
        if (!authRepository.isAuthenticated) return
        unsentDebateXp = null
        viewModelScope.launch {
            userCivicRepository.sendDebateXp(billId, xp)
                .onSuccess { awarded -> _uiState.update { it.copy(debateXpAwarded = awarded) } }
        }
    }

    fun load(
        externalBillId: String,
        parliamentSession: String?,
        source: String = "bills_list",
        force: Boolean = false,
    ) {
        val key = "$externalBillId|${parliamentSession.orEmpty()}"
        if (!force && loadedKey == key && _uiState.value.detail != null) return
        loadedKey = key
        analytics.track(AnalyticsEvent.BillOpen(externalBillId, source))

        val user = authRepository.currentUser
        val isAuth = authRepository.isAuthenticated
        val jurisdiction = BillJurisdiction.of(externalBillId)
        val isVisitor = isAuth && jurisdiction.isVisitor(user?.province, user?.postalCode)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    isAuthenticated = isAuth,
                    isVisitorJurisdiction = isVisitor,
                )
            }
            billsRepository.fetchBillDetail(externalBillId, parliamentSession)
                .onSuccess { detail ->
                    val existingChoice = voteStore.choiceFor(detail.uuid, detail.id, detail.externalBillId, externalBillId)
                        ?: VoteChoice.fromRaw(detail.userChoice)
                    val billKey = detail.uuid ?: detail.id ?: externalBillId
                    val followedIds = if (isAuth) billsRepository.fetchFollowedBillIds() else emptySet()
                    val isFollowed = billKey in followedIds || detail.id in followedIds || detail.uuid in followedIds

                    analytics.track(
                        AnalyticsEvent.BillImpactViewed(
                            hasAverage = !detail.analysis?.averageCanadian.isNullOrBlank(),
                            hasPersonal = !detail.personalSummary.isNullOrBlank(),
                        ),
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            detail = detail,
                            deepDive = null,
                            deepDiveGeneratedAt = null,
                            isLoadingDeepDive = true,
                            userChoice = existingChoice,
                            isFollowing = isFollowed,
                            personalSummary = detail.personalSummary,
                        )
                    }
                    // Fetch live deep-dive (structured debate, sources, disputes, timeline) in parallel
                    viewModelScope.launch {
                        val dd = billsRepository.fetchBillDeepDive(billKey)
                        _uiState.update {
                            it.copy(
                                deepDive = if (dd?.available == true) dd.deepDive else null,
                                deepDiveGeneratedAt = dd?.generatedAt,
                                isLoadingDeepDive = false,
                            )
                        }
                    }
                    val opinions = billsRepository.fetchMpOpinions(
                        billKey,
                        detail.parliamentSession ?: parliamentSession,
                    )
                    if (opinions.isNotEmpty()) {
                        analytics.track(AnalyticsEvent.BillMpOpinionsViewed(opinions.size))
                    }
                    _uiState.update { it.copy(mpOpinions = opinions) }
                    if (existingChoice != null && isAuth) {
                        loadAfterVoteQuietly(billKey)
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = e.message ?: "Could not load bill details.")
                    }
                }
        }
    }

    fun toggleFollow(onRequireSignIn: () -> Unit) {
        if (!authRepository.isAuthenticated) {
            onRequireSignIn()
            return
        }
        val billId = _uiState.value.detail?.uuid ?: _uiState.value.detail?.id ?: return
        val next = !_uiState.value.isFollowing
        _uiState.update { it.copy(isFollowing = next) }
        viewModelScope.launch {
            billsRepository.setFollowBill(billId, next)
        }
    }

    fun requestPersonalSummary(onRequireSignIn: () -> Unit) {
        if (!authRepository.isAuthenticated) {
            onRequireSignIn()
            return
        }
        val userId = authRepository.currentUser?.id ?: return
        viewModelScope.launch {
            val hasConsent = metadataStore.isPersonalAiConsentGranted(userId)
            if (!hasConsent) {
                _uiState.update { it.copy(needsAiConsentPrompt = true) }
            } else {
                generatePersonalSummaryInternal(consent = true)
            }
        }
    }

    fun confirmAiConsentAndGenerate() {
        val userId = authRepository.currentUser?.id ?: return
        _uiState.update { it.copy(needsAiConsentPrompt = false) }
        viewModelScope.launch {
            metadataStore.setPersonalAiConsent(userId, true)
            generatePersonalSummaryInternal(consent = true)
        }
    }

    fun dismissAiConsentPrompt() {
        _uiState.update { it.copy(needsAiConsentPrompt = false) }
    }

    private suspend fun generatePersonalSummaryInternal(consent: Boolean) {
        val billId = _uiState.value.detail?.uuid ?: _uiState.value.detail?.id ?: _uiState.value.detail?.externalBillId ?: return
        _uiState.update { it.copy(isLoadingPersonalSummary = true, personalSummaryError = null) }
        billsRepository.fetchPersonalSummary(billId, consent)
            .onSuccess { summary ->
                authRepository.currentUser?.id?.let { metadataStore.markTailoredImpactGenerated(it) }
                _uiState.update { it.copy(isLoadingPersonalSummary = false, personalSummary = summary) }
            }
            .onFailure { e ->
                _uiState.update {
                    it.copy(isLoadingPersonalSummary = false, personalSummaryError = e.message ?: "Unable to generate personal impact.")
                }
            }
    }

    fun castVote(
        choiceRaw: String,
        onRequireSignIn: () -> Unit,
        showMomentDialog: Boolean = true,
    ) {
        val detail = _uiState.value.detail ?: return
        val choice = VoteChoice.fromRaw(choiceRaw) ?: return
        val extId = detail.externalBillId ?: detail.id ?: return
        val billKey = detail.uuid ?: detail.id ?: extId
        val summary = detail.analysis?.aiSummary?.takeIf { it.isNotBlank() }
            ?: detail.analysis?.summary?.takeIf { it.isNotBlank() }
            ?: detail.analysis?.shortSummary
        if (!authRepository.isAuthenticated) {
            // Hold the vote, then sign in; it's sent once they're signed in.
            // Sign-in only after the save, since it tears this screen down.
            viewModelScope.launch {
                billsRepository.holdGuestVote(extId, billKey, choice, detail.title, summary, detail.parliamentSession)
                onRequireSignIn()
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isVoting = true, errorMessage = null, voteJustRecorded = false) }
            billsRepository.submitVote(
                externalBillId = extId,
                billId = billKey,
                choice = choice,
                title = detail.title,
                summary = summary,
                introducedDate = detail.introducedDate,
                parliamentSession = detail.parliamentSession,
            )
                .onSuccess {
                    analytics.track(AnalyticsEvent.ActionCompleteShown("bill_detail"))
                    _uiState.update {
                        it.copy(
                            isVoting = false,
                            userChoice = choice,
                            voteJustRecorded = true,
                            showVoteMoment = showMomentDialog,
                        )
                    }
                    loadAfterVoteQuietly(billKey)
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isVoting = false, errorMessage = e.message ?: "Vote failed.")
                    }
                }
        }
    }

    private fun loadAfterVoteQuietly(billId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAfterVote = true) }
            billsRepository.fetchAfterVote(billId)
                .onSuccess { summary ->
                    _uiState.update { it.copy(isLoadingAfterVote = false, afterVoteSummary = summary) }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingAfterVote = false) }
                }
        }
    }

    fun dismissVoteMoment(openAfterVote: Boolean) {
        _uiState.update { it.copy(showVoteMoment = false, showAfterVoteSheet = openAfterVote) }
    }

    fun openAfterVoteSheet() {
        val billId = _uiState.value.detail?.uuid ?: _uiState.value.detail?.id
        if (_uiState.value.afterVoteSummary == null && billId != null && _uiState.value.isAuthenticated) {
            loadAfterVoteQuietly(billId)
        }
        _uiState.update { it.copy(showAfterVoteSheet = true) }
    }

    fun dismissAfterVoteSheet() {
        _uiState.update { it.copy(showAfterVoteSheet = false) }
    }

    fun toggleMpVoteAlert() {
        val current = _uiState.value.afterVoteSummary ?: return
        val billId = current.bill.id.ifBlank { _uiState.value.detail?.uuid ?: _uiState.value.detail?.id ?: return }
        val next = !current.alertOn
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingMpAlert = true) }
            billsRepository.setMpVoteAlert(billId, next)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            isTogglingMpAlert = false,
                            afterVoteSummary = state.afterVoteSummary?.copy(alertOn = next),
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isTogglingMpAlert = false) }
                }
        }
    }
}
