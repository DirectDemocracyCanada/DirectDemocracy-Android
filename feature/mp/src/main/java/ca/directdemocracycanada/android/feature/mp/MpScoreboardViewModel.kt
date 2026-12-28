package ca.directdemocracycanada.android.feature.mp

import ca.directdemocracycanada.android.core.model.slugifyMp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.AuthSessionState
import ca.directdemocracycanada.android.core.data.CivicVoteStore
import ca.directdemocracycanada.android.core.data.MpDeepDetail
import ca.directdemocracycanada.android.core.data.MpRepository
import ca.directdemocracycanada.android.core.model.ApiMp
import ca.directdemocracycanada.android.core.model.MpInboxThread
import ca.directdemocracycanada.android.core.model.MpPartyPalette
import ca.directdemocracycanada.android.core.model.VoteChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MpBoardSegment(val label: String) {
    YOUR_MP("Your MP"),
    ALL_MPS("All MPs"),
}

data class PartySeatCount(
    val party: String,
    val count: Int,
    val ratedCount: Int,
    val colorHex: Long,
)

data class MpScoreboardUiState(
    val segment: MpBoardSegment = MpBoardSegment.YOUR_MP,
    val allMps: List<ApiMp> = emptyList(),
    val yourMp: ApiMp? = null,
    val userDistrictName: String? = null,
    val isAuthenticated: Boolean = false,
    val isVerifiedMpOrAdmin: Boolean = false,
    val partySeats: List<PartySeatCount> = emptyList(),
    val searchQuery: String = "",
    val selectedPartyFilter: String? = null,
    val awaitingVisibleCount: Int = 30,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val selectedMp: ApiMp? = null,
    val selectedMpInitialTabIndex: Int = 0,
    val selectedDetail: MpDeepDetail? = null,
    val isLoadingDetail: Boolean = false,
    val questionSubmitMessage: String? = null,
    val claimStatusMessage: String? = null,
    val inboxThreads: List<MpInboxThread> = emptyList(),
    val isLoadingPortal: Boolean = false,
    val portalStatusMessage: String? = null,
) {
    val ratedAllMps: List<ApiMp>
        get() = allMps
            .filter { it.isRated && it.score != null }
            .sortedWith(compareByDescending<ApiMp> { it.score ?: -1.0 }.thenByDescending { it.voterCount ?: 0 }.thenBy { it.name })

    val awaitingAllMps: List<ApiMp>
        get() = allMps
            .filterNot { it.isRated && it.score != null }
            .sortedBy { it.name }

    val filteredMps: List<ApiMp>
        get() {
            val q = searchQuery.trim().lowercase()
            return allMps.filter { mp ->
                val matchesParty = selectedPartyFilter == null ||
                    MpPartyPalette.shortCode(mp.party).equals(selectedPartyFilter, ignoreCase = true)
                val matchesSearch = q.isEmpty() ||
                    mp.name.lowercase().contains(q) ||
                    (mp.district?.lowercase()?.contains(q) == true) ||
                    (mp.province?.lowercase()?.contains(q) == true) ||
                    (mp.party?.lowercase()?.contains(q) == true)
                matchesParty && matchesSearch
            }
        }

    val filteredRatedMps: List<ApiMp>
        get() = filteredMps
            .filter { it.isRated && it.score != null }
            .sortedWith(compareByDescending<ApiMp> { it.score ?: -1.0 }.thenByDescending { it.voterCount ?: 0 }.thenBy { it.name })

    val filteredAwaitingMps: List<ApiMp>
        get() = filteredMps
            .filterNot { it.isRated && it.score != null }
            .sortedBy { it.name }

    val topRankedMps: List<ApiMp>
        get() = ratedAllMps.take(8)

    fun rankOf(mp: ApiMp): Int? {
        if (!mp.isRated || mp.score == null) return null
        val idx = ratedAllMps.indexOfFirst { it.id == mp.id || it.name == mp.name }
        return if (idx >= 0) idx + 1 else null
    }
}

@HiltViewModel
class MpScoreboardViewModel @Inject constructor(
    private val mpRepository: MpRepository,
    private val authRepository: AuthRepository,
    private val voteStore: CivicVoteStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MpScoreboardUiState())
    val uiState: StateFlow<MpScoreboardUiState> = _uiState.asStateFlow()

    private var pendingMpLookupName: String? = null

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                val user = (session as? AuthSessionState.Authenticated)?.user
                _uiState.update { state ->
                    val updatedYourMp = if (state.allMps.isNotEmpty()) {
                        findUserMp(state.allMps, user?.districtName)
                    } else {
                        state.yourMp
                    }
                    state.copy(
                        isAuthenticated = user != null,
                        userDistrictName = user?.districtName,
                        isVerifiedMpOrAdmin = user?.isVerifiedMp == true || user?.isAdmin == true,
                        yourMp = updatedYourMp,
                    )
                }
            }
        }
        loadAllMps()
    }

    fun selectSegment(segment: MpBoardSegment) {
        _uiState.update { it.copy(segment = segment) }
    }

    fun onSearchChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, awaitingVisibleCount = AWAITING_PAGE) }
    }

    fun onPartyFilterSelected(party: String?) {
        _uiState.update {
            it.copy(
                selectedPartyFilter = if (party == null) null else if (it.selectedPartyFilter == party) null else party,
                awaitingVisibleCount = AWAITING_PAGE,
            )
        }
    }

    fun showPartyInAll(party: String?) {
        _uiState.update {
            it.copy(
                selectedPartyFilter = party,
                segment = MpBoardSegment.ALL_MPS,
                awaitingVisibleCount = AWAITING_PAGE,
            )
        }
    }

    fun showMoreAwaiting() {
        _uiState.update { it.copy(awaitingVisibleCount = it.awaitingVisibleCount + AWAITING_PAGE) }
    }

    fun userVoteForBill(billId: String?): VoteChoice? {
        if (billId.isNullOrBlank()) return null
        return voteStore.choiceFor(billId)
    }

    fun openMpByName(name: String) {
        val target = name.trim()
        if (target.isBlank()) return
        val existing = _uiState.value.allMps
        val match = existing.firstOrNull { it.name.equals(target, ignoreCase = true) }
            ?: existing.firstOrNull { slugifyMp(it.name) == target }
            ?: existing.firstOrNull { it.name.contains(target, ignoreCase = true) }
        if (match != null) {
            pendingMpLookupName = null
            openMp(match)
        } else {
            pendingMpLookupName = target
            _uiState.update { it.copy(segment = MpBoardSegment.ALL_MPS, searchQuery = target) }
        }
    }

    fun loadAllMps(forceRefresh: Boolean = false, isPullRefresh: Boolean = false) {
        val user = authRepository.currentUser
        val isAuth = authRepository.isAuthenticated
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isPullRefresh && it.allMps.isEmpty(),
                    isRefreshing = isPullRefresh,
                    errorMessage = null,
                    isAuthenticated = isAuth,
                    userDistrictName = user?.districtName,
                    isVerifiedMpOrAdmin = user?.isVerifiedMp == true || user?.isAdmin == true,
                )
            }
            mpRepository.fetchAllMps(forceRefresh = forceRefresh)
                .onSuccess { list ->
                    val yourMp = findUserMp(list, user?.districtName)
                    val partySeats = computePartySeats(list)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            allMps = list,
                            yourMp = yourMp,
                            partySeats = partySeats,
                        )
                    }
                    pendingMpLookupName?.let { pending ->
                        pendingMpLookupName = null
                        val found = list.firstOrNull { it.name.equals(pending, ignoreCase = true) }
                            ?: list.firstOrNull { slugifyMp(it.name) == pending }
                            ?: list.firstOrNull { it.name.contains(pending, ignoreCase = true) }
                        if (found != null) openMp(found)
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = e.message ?: "Could not load MPs.") }
                }
        }
    }

    fun openMp(mp: ApiMp, initialTabIndex: Int = 0) {
        _uiState.update {
            it.copy(
                selectedMp = mp,
                selectedMpInitialTabIndex = initialTabIndex,
                selectedDetail = null,
                isLoadingDetail = true,
                questionSubmitMessage = null,
                claimStatusMessage = null,
            )
        }
        viewModelScope.launch {
            mpRepository.fetchMpDeepDetail(mp)
                .onSuccess { detail ->
                    _uiState.update {
                        it.copy(
                            selectedMp = detail.profile,
                            selectedDetail = detail,
                            isLoadingDetail = false,
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingDetail = false) }
                }
        }
    }

    fun closeMpSheet() {
        _uiState.update { it.copy(selectedMp = null, selectedDetail = null) }
    }

    fun submitQuestion(title: String, body: String) {
        val mp = _uiState.value.selectedMp ?: return
        if (title.trim().length < 10 || body.trim().length < 20) {
            _uiState.update { it.copy(questionSubmitMessage = "Title needs 10+ chars and question needs 20+ chars.") }
            return
        }
        viewModelScope.launch {
            mpRepository.createQuestion(mp.profileSlug(), title, body)
                .onSuccess { q ->
                    _uiState.update { state ->
                        val updatedDetail = state.selectedDetail?.copy(
                            questions = listOf(q) + state.selectedDetail.questions,
                        )
                        state.copy(
                            selectedDetail = updatedDetail,
                            questionSubmitMessage = "Question posted to ${mp.name}'s board!",
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(questionSubmitMessage = e.message ?: "Could not post question.") }
                }
        }
    }

    fun upvoteQuestion(questionId: String) {
        viewModelScope.launch {
            mpRepository.upvoteQuestion(questionId)
                .onSuccess {
                    _uiState.update { state ->
                        val updated = state.selectedDetail?.let { detail ->
                            detail.copy(
                                questions = detail.questions.map { q ->
                                    if (q.id == questionId) q.copy(upvoteCount = q.upvoteCount + 1) else q
                                },
                            )
                        }
                        state.copy(selectedDetail = updated)
                    }
                }
        }
    }

    fun initiateMpClaim(note: String) {
        val mp = _uiState.value.selectedMp ?: return
        viewModelScope.launch {
            mpRepository.initiateClaim(mp.profileSlug(), note)
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(claimStatusMessage = "Verification code sent to ${res.sentToEmail}. Check your official inbox.")
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(claimStatusMessage = e.message ?: "Could not start profile claim.") }
                }
        }
    }

    fun loadPortalInbox() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPortal = true, portalStatusMessage = null) }
            mpRepository.fetchMpInbox()
                .onSuccess { threads -> _uiState.update { it.copy(isLoadingPortal = false, inboxThreads = threads) } }
                .onFailure { e -> _uiState.update { it.copy(isLoadingPortal = false, portalStatusMessage = e.message) } }
        }
    }

    fun publishNotice(kind: String, title: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPortal = true, portalStatusMessage = null) }
            mpRepository.postMpNotice(kind, title.ifBlank { null }, body)
                .onSuccess {
                    _uiState.update { it.copy(isLoadingPortal = false, portalStatusMessage = "Official notice published to your riding.") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoadingPortal = false, portalStatusMessage = e.message ?: "Could not publish notice.") }
                }
        }
    }

    private fun findUserMp(list: List<ApiMp>, districtName: String?): ApiMp? {
        if (districtName.isNullOrBlank()) return null
        val target = normalizeDistrict(districtName)
        return list.firstOrNull { normalizeDistrict(it.district.orEmpty()) == target }
            ?: list.firstOrNull {
                val d = normalizeDistrict(it.district.orEmpty())
                d.isNotEmpty() && (d.contains(target) || target.contains(d))
            }
    }

    private fun normalizeDistrict(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]"), "")

    private fun computePartySeats(list: List<ApiMp>): List<PartySeatCount> {
        val grouped = list.groupBy { MpPartyPalette.shortCode(it.party) }
        val sortedKeys = grouped.entries
            .sortedByDescending { it.value.size }
            .map { it.key }
        return sortedKeys.map { party ->
            val members = grouped[party].orEmpty()
            PartySeatCount(
                party = party,
                count = members.size,
                ratedCount = members.count { it.isRated },
                colorHex = MpPartyPalette.colorHex(party),
            )
        }
    }

    companion object {
        private const val AWAITING_PAGE = 30
    }
}
