package ca.directdemocracycanada.android.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.AuthSessionState
import ca.directdemocracycanada.android.core.data.CivicVoteStore
import ca.directdemocracycanada.android.core.data.UserCivicRepository
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.designsystem.DDAppThemeMode
import ca.directdemocracycanada.android.core.designsystem.DDProfileAvatarStyle
import ca.directdemocracycanada.android.core.model.ApiUser
import ca.directdemocracycanada.android.core.model.PostalCodeDistrictLookup
import ca.directdemocracycanada.android.core.model.UpdateProfileBody
import ca.directdemocracycanada.android.core.model.UserStats
import ca.directdemocracycanada.android.core.model.UserVoteRecord
import ca.directdemocracycanada.android.core.model.XpSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountUiState(
    val user: ApiUser? = null,
    val stats: UserStats? = null,
    val xp: XpSummary? = null,
    val voteRecords: List<UserVoteRecord> = emptyList(),
    val isLoading: Boolean = false,
    val emailAlerts: Boolean = true,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val resolvedDistrict: PostalCodeDistrictLookup? = null,
    val isLookingUpDistrict: Boolean = false,
    val smsCodeSent: Boolean = false,
    val exportedCsv: String? = null,
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userCivicRepository: UserCivicRepository,
    private val voteStore: CivicVoteStore,
    private val metadataStore: SessionMetadataStore,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    val themeMode: StateFlow<DDAppThemeMode> = metadataStore.themeModeFlow
        .map { DDAppThemeMode.fromKey(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DDAppThemeMode.SYSTEM)

    val analyticsConsent: StateFlow<Boolean> = metadataStore.analyticsConsentFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val phoneAlerts: StateFlow<Boolean> = metadataStore.phoneAlertsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _uiState = MutableStateFlow(AccountUiState())
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                val u = (session as? AuthSessionState.Authenticated)?.user
                _uiState.update { it.copy(user = u) }
            }
        }
        viewModelScope.launch {
            voteStore.records.collect { recs ->
                _uiState.update { it.copy(voteRecords = recs) }
            }
        }
        refresh()
    }

    fun refresh() {
        if (!authRepository.isAuthenticated) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.refreshCurrentUser()
            userCivicRepository.fetchUserStats()
                .onSuccess { stats -> _uiState.update { it.copy(isLoading = false, stats = stats) } }
                .onFailure { _uiState.update { it.copy(isLoading = false) } }
        }
        viewModelScope.launch {
            userCivicRepository.fetchXp().onSuccess { xp -> _uiState.update { it.copy(xp = xp ?: it.xp) } }
        }
        viewModelScope.launch {
            userCivicRepository.fetchEmailAlertsEnabled()
                .onSuccess { on -> _uiState.update { it.copy(emailAlerts = on) } }
        }
    }

    fun setEmailAlerts(enabled: Boolean) {
        _uiState.update { it.copy(emailAlerts = enabled) }
        updateNotificationPrefs(email = enabled, push = null, sms = null)
    }

    fun setPhoneAlerts(enabled: Boolean) {
        viewModelScope.launch { metadataStore.setPhoneAlerts(enabled) }
        updateNotificationPrefs(email = null, push = enabled, sms = null)
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun equipAvatarStyle(style: DDProfileAvatarStyle) {
        val uid = authRepository.currentUser?.id ?: return
        viewModelScope.launch {
            metadataStore.setEquippedAvatarStyle(uid, style.storageKey)
            _uiState.update { it.copy(statusMessage = "Equipped ${style.displayName} theme across the app!") }
        }
    }

    fun setThemeMode(mode: DDAppThemeMode) {
        viewModelScope.launch { metadataStore.setThemeMode(mode.storageKey) }
    }

    fun setAnalyticsConsent(enabled: Boolean) {
        viewModelScope.launch { metadataStore.setAnalyticsConsent(enabled) }
    }

    fun lookupPostalCode(postalCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUpDistrict = true, errorMessage = null) }
            authRepository.lookupDistrictByPostalCode(postalCode)
                .onSuccess { dist ->
                    _uiState.update {
                        it.copy(
                            isLookingUpDistrict = false,
                            resolvedDistrict = dist,
                            errorMessage = if (dist == null) "No riding found for that postal code." else null,
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(isLookingUpDistrict = false, errorMessage = e.message) } }
        }
    }

    fun saveProfile(displayName: String, username: String, bio: String, districtId: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            val profileResult = userCivicRepository.updateProfile(
                UpdateProfileBody(
                    displayName = displayName.trim().ifBlank { null },
                    username = username.trim().ifBlank { null },
                    bio = bio.trim(),
                ),
            )
            if (profileResult.isFailure) {
                _uiState.update { it.copy(isLoading = false, errorMessage = profileResult.exceptionOrNull()?.message) }
                return@launch
            }
            if (!districtId.isNullOrBlank()) {
                val distRes = userCivicRepository.updateDistrict(districtId)
                if (distRes.isFailure) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = distRes.exceptionOrNull()?.message) }
                    return@launch
                }
            }
            authRepository.refreshCurrentUser()
            _uiState.update { it.copy(isLoading = false, resolvedDistrict = null, statusMessage = "Profile saved!") }
            onDone()
        }
    }

    fun saveDemographicField(fieldId: String, value: String) {
        val body = when (fieldId) {
            "ageRange" -> UpdateProfileBody(ageRange = value)
            "gender" -> UpdateProfileBody(gender = value)
            "maritalStatus" -> UpdateProfileBody(maritalStatus = value)
            "children" -> UpdateProfileBody(hasChildren = value != "none" && value != "false")
            "income" -> UpdateProfileBody(incomeRange = value)
            "homeOwnership" -> UpdateProfileBody(homeOwnershipStatus = value)
            "employment" -> UpdateProfileBody(employmentStatus = value)
            "industry" -> UpdateProfileBody(industry = value)
            "employeeCount" -> UpdateProfileBody(employeeCount = value)
            "areaOfOperation" -> UpdateProfileBody(areaOfOperation = value)
            else -> return
        }
        viewModelScope.launch {
            analytics.track(AnalyticsEvent.ProfileLessonStepCompleted(fieldId))
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.updateProfile(body)
                .onSuccess {
                    authRepository.refreshCurrentUser()
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Saved to your profile!") }
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun saveInterests(interests: List<String>, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.updateInterests(interests)
                .onSuccess {
                    analytics.track(AnalyticsEvent.InterestSet(interests.size))
                    authRepository.refreshCurrentUser()
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Saved ${interests.size} civic interests!") }
                    onDone()
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    private fun updateNotificationPrefs(email: Boolean?, push: Boolean?, sms: Boolean?) {
        viewModelScope.launch {
            userCivicRepository.updateNotificationPrefs(email = email, push = push, sms = sms)
                .onSuccess { _uiState.update { it.copy(statusMessage = "Notification preferences updated.") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    fun activateFreeBetaPro() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.activateFreeBetaPro()
                .onSuccess {
                    authRepository.refreshCurrentUser()
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Welcome to DirectDemocracy Pro (Free Beta)!") }
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun sendSmsCode(phone: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            userCivicRepository.sendPhoneVerificationCode(phone)
                .onSuccess { _uiState.update { it.copy(isLoading = false, smsCodeSent = true, statusMessage = "6-digit SMS code sent!") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun confirmSmsCode(phone: String, code: String, onVerified: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.confirmPhoneVerificationCode(phone, code)
                .onSuccess {
                    authRepository.refreshCurrentUser()
                    _uiState.update { it.copy(isLoading = false, smsCodeSent = false, statusMessage = "Phone verified! You now carry the Verified Citizen badge.") }
                    onVerified()
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun changePassword(current: String, next: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.changePassword(current, next)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Password updated successfully.") }
                    onDone()
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun exportCsv() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.exportCivicRecordCsv()
                .onSuccess { csv -> _uiState.update { it.copy(isLoading = false, exportedCsv = csv) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun clearExportedCsv() {
        _uiState.update { it.copy(exportedCsv = null) }
    }

    fun submitBetaFeedback(type: String, title: String, message: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.submitBetaFeedback(type, title, message)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Thanks for sending beta feedback!") }
                    onDone()
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun clearAiSummaries() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.deletePersonalAiSummaries()
                .onSuccess { _uiState.update { it.copy(isLoading = false, statusMessage = "Cleared cached personal AI bill summaries.") } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userCivicRepository.deleteAccount()
                .onSuccess {
                    authRepository.signOut()
                    onDeleted()
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }
}
