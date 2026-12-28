package ca.directdemocracycanada.android.feature.briefing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.AuthSessionState
import ca.directdemocracycanada.android.core.data.BriefingBundle
import ca.directdemocracycanada.android.core.data.BriefingRepository
import ca.directdemocracycanada.android.core.data.EconomyDashboardData
import ca.directdemocracycanada.android.core.data.FederalFinanceDashboardData
import ca.directdemocracycanada.android.core.model.BriefingArchiveItem
import ca.directdemocracycanada.android.core.model.DailyBriefingData
import ca.directdemocracycanada.android.core.model.IndicatorSeriesData
import ca.directdemocracycanada.android.core.model.IndicatorSnapshot
import ca.directdemocracycanada.android.core.model.IntelDigest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BriefingUiState(
    val bundle: BriefingBundle? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isAuthenticated: Boolean = false,
    val isPremium: Boolean = false,
    val personalBrief: DailyBriefingData? = null,
    val isLoadingPersonal: Boolean = false,
    val personalError: String? = null,
    val archiveItems: List<BriefingArchiveItem> = emptyList(),
    val isLoadingArchive: Boolean = false,
    val selectedArchiveDate: String? = null,
    val selectedArchiveBrief: IntelDigest? = null,
    val isLoadingArchiveBrief: Boolean = false,
    val feedbackRating: Int = 0,
    val feedbackSubmitted: Boolean = false,
    val isSubmittingFeedback: Boolean = false,
    val economyData: EconomyDashboardData? = null,
    val isLoadingEconomy: Boolean = false,
    val selectedIndicator: IndicatorSnapshot? = null,
    val indicatorSeries: IndicatorSeriesData? = null,
    val isLoadingIndicatorSeries: Boolean = false,
    val financeData: FederalFinanceDashboardData? = null,
    val isLoadingFinance: Boolean = false,
)

@HiltViewModel
class BriefingViewModel @Inject constructor(
    private val briefingRepository: BriefingRepository,
    private val authRepository: AuthRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BriefingUiState())
    val uiState: StateFlow<BriefingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                val user = (session as? AuthSessionState.Authenticated)?.user
                _uiState.update {
                    it.copy(
                        isAuthenticated = user != null,
                        isPremium = user?.isPremium == true,
                    )
                }
            }
        }
        load()
    }

    private var loadedDay = java.time.LocalDate.now()

    /** Back from the background on a new day: fetch today's brief. */
    fun reloadIfNewDay() {
        if (java.time.LocalDate.now() != loadedDay) load()
    }

    fun load(isPullRefresh: Boolean = false) {
        loadedDay = java.time.LocalDate.now()
        val user = authRepository.currentUser
        val isAuth = authRepository.isAuthenticated
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isPullRefresh && it.bundle == null,
                    isRefreshing = isPullRefresh,
                    errorMessage = null,
                    isAuthenticated = isAuth,
                    isPremium = user?.isPremium == true,
                )
            }
            briefingRepository.fetchTodayBundle(forceRefresh = isPullRefresh)
                .onSuccess { bundle -> _uiState.update { it.copy(isLoading = false, isRefreshing = false, bundle = bundle) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = e.message) } }

            if (isAuth) {
                briefingRepository.fetchFeedback("daily")?.let { fb ->
                    if (fb.rating > 0) {
                        _uiState.update { it.copy(feedbackRating = fb.rating, feedbackSubmitted = true) }
                    }
                }
            }
        }
    }

    fun loadPersonalBriefIfNeeded(force: Boolean = false) {
        if (!authRepository.isAuthenticated) return
        if (!force && (_uiState.value.personalBrief != null || _uiState.value.isLoadingPersonal)) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPersonal = true, personalError = null) }
            briefingRepository.fetchPersonalBrief()
                .onSuccess { data -> _uiState.update { it.copy(isLoadingPersonal = false, personalBrief = data) } }
                .onFailure { e -> _uiState.update { it.copy(isLoadingPersonal = false, personalError = e.message) } }
        }
    }

    fun loadArchive() {
        if (_uiState.value.archiveItems.isNotEmpty() || _uiState.value.isLoadingArchive) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingArchive = true) }
            briefingRepository.fetchArchive()
                .onSuccess { list -> _uiState.update { it.copy(isLoadingArchive = false, archiveItems = list) } }
                .onFailure { _uiState.update { it.copy(isLoadingArchive = false) } }
        }
    }

    fun openArchiveDate(date: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedArchiveDate = date, isLoadingArchiveBrief = true, selectedArchiveBrief = null) }
            briefingRepository.fetchByDate(date)
                .onSuccess { data -> _uiState.update { it.copy(isLoadingArchiveBrief = false, selectedArchiveBrief = data) } }
                .onFailure { _uiState.update { it.copy(isLoadingArchiveBrief = false) } }
        }
    }

    fun clearSelectedArchiveDate() {
        _uiState.update { it.copy(selectedArchiveDate = null, selectedArchiveBrief = null) }
    }

    fun submitFeedback(rating: Int, comment: String?, type: String = "daily") {
        if (!authRepository.isAuthenticated) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingFeedback = true, feedbackRating = rating) }
            briefingRepository.submitFeedback(rating, comment, type)
                .onSuccess { _uiState.update { it.copy(isSubmittingFeedback = false, feedbackSubmitted = true) } }
                .onFailure { _uiState.update { it.copy(isSubmittingFeedback = false) } }
        }
    }

    fun loadEconomyDashboard() {
        if (_uiState.value.economyData != null || _uiState.value.isLoadingEconomy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEconomy = true) }
            briefingRepository.fetchEconomyDashboard()
                .onSuccess { data -> _uiState.update { it.copy(isLoadingEconomy = false, economyData = data) } }
                .onFailure { _uiState.update { it.copy(isLoadingEconomy = false) } }
        }
    }

    fun selectIndicator(indicator: IndicatorSnapshot) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedIndicator = indicator, indicatorSeries = null, isLoadingIndicatorSeries = true) }
            briefingRepository.fetchIndicatorSeries(indicator.indicatorKey, days = 90)
                .onSuccess { series -> _uiState.update { it.copy(isLoadingIndicatorSeries = false, indicatorSeries = series) } }
                .onFailure { _uiState.update { it.copy(isLoadingIndicatorSeries = false) } }
        }
    }

    fun dismissIndicatorDetail() {
        _uiState.update { it.copy(selectedIndicator = null, indicatorSeries = null) }
    }

    fun loadFinanceDashboard() {
        if (_uiState.value.financeData != null || _uiState.value.isLoadingFinance) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFinance = true) }
            briefingRepository.fetchFederalFinanceDashboard()
                .onSuccess { data -> _uiState.update { it.copy(isLoadingFinance = false, financeData = data) } }
                .onFailure { _uiState.update { it.copy(isLoadingFinance = false) } }
        }
    }

    fun trackShareOpened() {
        analytics.track(AnalyticsEvent.BriefShareOpened)
    }

    fun trackShareCompleted(platform: String = "android_sheet") {
        analytics.track(AnalyticsEvent.BriefShareCompleted(platform))
    }
}
