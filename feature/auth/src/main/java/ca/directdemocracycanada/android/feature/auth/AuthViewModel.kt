package ca.directdemocracycanada.android.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.BillsRepository
import ca.directdemocracycanada.android.core.datastore.PendingFirstVote
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.model.ApiBill
import ca.directdemocracycanada.android.core.model.LoginResult
import ca.directdemocracycanada.android.core.model.MfaLoginChallenge
import ca.directdemocracycanada.android.core.model.PostalCodeDistrictLookup
import ca.directdemocracycanada.android.core.model.RegisterOutcome
import ca.directdemocracycanada.android.core.model.VoteChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AuthScreenStage {
    WELCOME,
    FIRST_VOTE,
    FIRST_VOTE_CELEBRATE,
    SIGN_IN,
    REGISTER,
    MP_EMAIL_VERIFY,
    RESET_PASSWORD,
}

data class AuthUiState(
    val stage: AuthScreenStage = AuthScreenStage.WELCOME,
    val sampleBill: ApiBill? = null,
    val isLoadingSampleBill: Boolean = false,
    val heldChoice: String? = null,
    val showSampleBillSummary: Boolean = false,
    val identifier: String = "",
    val password: String = "",
    val username: String = "",
    val displayName: String = "",
    val postalCode: String = "",
    val resolvedDistrict: PostalCodeDistrictLookup? = null,
    val isLookingUpDistrict: Boolean = false,
    val mfaChallenge: MfaLoginChallenge? = null,
    val mfaCode: String = "",
    val pendingMpEmail: String = "",
    val mpVerifyCode: String = "",
    val isResendingMpCode: Boolean = false,
    val resetStep: Int = 1,
    val resetMethod: String = "email",
    val resetCode: String = "",
    val newPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val billsRepository: BillsRepository,
    private val metadataStore: SessionMetadataStore,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        analytics.track(AnalyticsEvent.CivicPathStepCompleted("welcome_flow_opened"))
    }

    fun applyInitialSignInIfRequested(startAtSignIn: Boolean) {
        if (startAtSignIn && _uiState.value.stage == AuthScreenStage.WELCOME) {
            _uiState.update { it.copy(stage = AuthScreenStage.SIGN_IN, errorMessage = null, infoMessage = null) }
        }
    }

    fun startFirstVoteFlow() {
        analytics.track(AnalyticsEvent.CivicPathStepCompleted("welcome_flow_get_started"))
        _uiState.update { it.copy(stage = AuthScreenStage.FIRST_VOTE, heldChoice = null, errorMessage = null) }
        if (_uiState.value.sampleBill == null) {
            loadSampleBill()
        }
    }

    fun loadSampleBill() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSampleBill = true, errorMessage = null) }
            billsRepository.fetchBills(page = 1, limit = 15, status = "ACTIVE")
                .onSuccess { list ->
                    val picked = list.firstOrNull { !it.glanceSummary.isNullOrBlank() } ?: list.firstOrNull()
                    _uiState.update { it.copy(isLoadingSampleBill = false, sampleBill = picked) }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingSampleBill = false, sampleBill = null) }
                }
        }
    }

    fun selectHeldChoice(choice: String) {
        _uiState.update { it.copy(heldChoice = choice) }
    }

    fun toggleSampleBillSummary() {
        _uiState.update { it.copy(showSampleBillSummary = !it.showSampleBillSummary) }
    }

    fun commitHeldFirstVote() {
        val choice = _uiState.value.heldChoice ?: return
        val bill = _uiState.value.sampleBill
        analytics.track(AnalyticsEvent.CivicPathStepCompleted("welcome_flow_first_vote_held"))
        if (bill != null) {
            viewModelScope.launch {
                metadataStore.savePendingFirstVote(
                    PendingFirstVote(
                        billId = bill.id,
                        externalBillId = bill.billNumber,
                        choice = choice,
                        title = bill.title,
                        summary = bill.glanceSummary,
                        parliamentSession = bill.parliamentSession,
                    ),
                )
            }
        }
        _uiState.update { it.copy(stage = AuthScreenStage.FIRST_VOTE_CELEBRATE) }
    }

    fun continueAsGuestAfterVote() {
        analytics.track(AnalyticsEvent.GuestActCompleted("bill"))
        analytics.track(AnalyticsEvent.CivicPathStepCompleted("welcome_flow_guest"))
        authRepository.continueAsGuest()
    }

    fun goToStage(stage: AuthScreenStage) {
        if (stage == AuthScreenStage.SIGN_IN) {
            analytics.track(AnalyticsEvent.CivicPathStepCompleted("welcome_flow_sign_in"))
        } else if (stage == AuthScreenStage.REGISTER) {
            analytics.track(AnalyticsEvent.CivicPathStepCompleted("welcome_flow_save_vote"))
        }
        _uiState.update {
            it.copy(
                stage = stage,
                mfaChallenge = null,
                mfaCode = "",
                resetStep = 1,
                errorMessage = null,
                infoMessage = null,
            )
        }
    }

    fun stepBack(): Boolean {
        val current = _uiState.value
        return when {
            current.mfaChallenge != null -> {
                _uiState.update { it.copy(mfaChallenge = null, mfaCode = "", errorMessage = null) }
                true
            }
            current.stage == AuthScreenStage.FIRST_VOTE_CELEBRATE -> {
                _uiState.update { it.copy(stage = AuthScreenStage.FIRST_VOTE) }
                true
            }
            current.stage == AuthScreenStage.MP_EMAIL_VERIFY -> {
                _uiState.update { it.copy(stage = AuthScreenStage.REGISTER, errorMessage = null) }
                true
            }
            current.stage != AuthScreenStage.WELCOME -> {
                goToStage(AuthScreenStage.WELCOME)
                true
            }
            else -> false
        }
    }

    fun onIdentifierChanged(value: String) = _uiState.update { it.copy(identifier = value, errorMessage = null) }
    fun onPasswordChanged(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun onUsernameChanged(value: String) = _uiState.update { it.copy(username = value, errorMessage = null) }
    fun onDisplayNameChanged(value: String) = _uiState.update { it.copy(displayName = value, errorMessage = null) }
    fun onPostalCodeChanged(value: String) = _uiState.update { it.copy(postalCode = value, resolvedDistrict = null, errorMessage = null) }
    fun onMfaCodeChanged(value: String) = _uiState.update { it.copy(mfaCode = value, errorMessage = null) }
    fun onMpVerifyCodeChanged(value: String) = _uiState.update { it.copy(mpVerifyCode = value, errorMessage = null) }
    fun onResetMethodChanged(method: String) = _uiState.update { it.copy(resetMethod = method, resetStep = 1, errorMessage = null, infoMessage = null) }
    fun onResetCodeChanged(value: String) = _uiState.update { it.copy(resetCode = value, errorMessage = null) }
    fun onNewPasswordChanged(value: String) = _uiState.update { it.copy(newPassword = value, errorMessage = null) }

    fun lookupPostalCode() {
        val code = _uiState.value.postalCode
        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUpDistrict = true, errorMessage = null) }
            authRepository.lookupDistrictByPostalCode(code)
                .onSuccess { district ->
                    if (district == null) {
                        _uiState.update { it.copy(isLookingUpDistrict = false, errorMessage = "No electoral district found for that postal code.") }
                    } else {
                        _uiState.update { it.copy(isLookingUpDistrict = false, resolvedDistrict = district) }
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLookingUpDistrict = false, errorMessage = e.message) }
                }
        }
    }

    fun submitSignIn() {
        val state = _uiState.value
        if (state.identifier.isBlank() || state.password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your email/username and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.login(state.identifier, state.password)
                .onSuccess { result ->
                    when (result) {
                        is LoginResult.Authenticated -> {
                            flushHeldFirstVoteIfAny()
                            _uiState.update { it.copy(isLoading = false) }
                        }
                        is LoginResult.MfaRequired -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    mfaChallenge = result.challenge,
                                    infoMessage = result.challenge.message ?: "Enter the 6-digit verification code sent to you.",
                                )
                            }
                        }
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "Sign in failed.") }
                }
        }
    }

    fun submitMfa() {
        val challenge = _uiState.value.mfaChallenge ?: return
        val code = _uiState.value.mfaCode
        if (code.trim().length < 4) {
            _uiState.update { it.copy(errorMessage = "Enter your verification code.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.verifyMfa(challenge.sessionId, code)
                .onSuccess {
                    flushHeldFirstVoteIfAny()
                    _uiState.update { it.copy(isLoading = false, mfaChallenge = null) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "Verification failed.") }
                }
        }
    }

    fun submitRegister() {
        val s = _uiState.value
        if (s.identifier.isBlank() || s.username.isBlank() || s.displayName.isBlank() || s.password.length < 8) {
            _uiState.update { it.copy(errorMessage = "Complete all fields (password must be at least 8 characters).") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.register(
                email = s.identifier,
                username = s.username,
                password = s.password,
                displayName = s.displayName,
                districtId = s.resolvedDistrict?.id,
                postalCode = s.postalCode.takeIf { it.isNotBlank() },
            )
                .onSuccess { outcome ->
                    when (outcome) {
                        is RegisterOutcome.Created -> {
                            flushHeldFirstVoteIfAny()
                            _uiState.update { it.copy(isLoading = false) }
                        }
                        is RegisterOutcome.PendingMpSignup -> _uiState.update {
                            it.copy(
                                isLoading = false,
                                stage = AuthScreenStage.MP_EMAIL_VERIFY,
                                pendingMpEmail = outcome.email,
                                mpVerifyCode = "",
                                infoMessage = "We sent a 6-digit code to ${outcome.email}.",
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "Registration failed.") }
                }
        }
    }

    fun submitMpSignupConfirm() {
        val s = _uiState.value
        if (s.mpVerifyCode.trim().length < 4) {
            _uiState.update { it.copy(errorMessage = "Enter the 6-digit code from your official email.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.confirmMpSignupEmail(s.pendingMpEmail, s.mpVerifyCode)
                .onSuccess {
                    flushHeldFirstVoteIfAny()
                    _uiState.update { it.copy(isLoading = false) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "Confirmation failed.") }
                }
        }
    }

    fun resendMpSignupCode() {
        val email = _uiState.value.pendingMpEmail
        if (email.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isResendingMpCode = true, errorMessage = null, infoMessage = null) }
            authRepository.resendMpSignupEmail(email)
                .onSuccess {
                    _uiState.update { it.copy(isResendingMpCode = false, infoMessage = "A new code is on its way.") }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isResendingMpCode = false, errorMessage = e.message ?: "Could not resend code.") }
                }
        }
    }

    fun submitPasswordResetStep() {
        val s = _uiState.value
        val method = s.resetMethod
        when (s.resetStep) {
            1 -> if (s.identifier.isBlank()) {
                _uiState.update { it.copy(errorMessage = "Enter your account email first.") }
                return
            }
            2 -> if (s.resetCode.trim().length < 4) {
                _uiState.update { it.copy(errorMessage = "Enter the 6-digit reset code.") }
                return
            }
            else -> if (s.newPassword.length < 8) {
                _uiState.update { it.copy(errorMessage = "New password must be at least 8 characters.") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (s.resetStep) {
                1 -> authRepository.requestPasswordReset(s.identifier, method)
                    .onSuccess {
                        val dest = if (method == "sms") "your phone" else "your email"
                        _uiState.update {
                            it.copy(isLoading = false, resetStep = 2, infoMessage = "Check $dest for the 6-digit code.")
                        }
                    }
                    .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
                2 -> authRepository.verifyPasswordReset(s.identifier, s.resetCode, method)
                    .onSuccess {
                        _uiState.update { it.copy(isLoading = false, resetStep = 3, infoMessage = "Code verified. Choose a new password.") }
                    }
                    .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
                else -> authRepository.completePasswordReset(s.identifier, s.resetCode, s.newPassword, method)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                stage = AuthScreenStage.SIGN_IN,
                                resetStep = 1,
                                infoMessage = "Password updated. You can sign in now.",
                            )
                        }
                    }
                    .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
            }
        }
    }

    fun continueAsGuest() {
        analytics.track(AnalyticsEvent.CivicPathStepCompleted("welcome_flow_guest"))
        authRepository.continueAsGuest()
    }

    private suspend fun flushHeldFirstVoteIfAny() {
        val stored = metadataStore.getPendingFirstVote()
        val bill = _uiState.value.sampleBill
        val externalId = stored?.externalBillId ?: bill?.billNumber ?: return
        val billId = stored?.billId ?: bill?.id ?: return
        val rawChoice = stored?.choice ?: _uiState.value.heldChoice ?: return
        val choice = VoteChoice.fromRaw(rawChoice) ?: return
        runCatching {
            billsRepository.submitVote(
                externalBillId = externalId,
                billId = billId,
                choice = choice,
                title = stored?.title ?: bill?.title,
                summary = stored?.summary ?: bill?.glanceSummary,
                introducedDate = bill?.introducedDate,
                parliamentSession = stored?.parliamentSession ?: bill?.parliamentSession,
            )
            metadataStore.clearPendingFirstVote()
        }
    }
}
