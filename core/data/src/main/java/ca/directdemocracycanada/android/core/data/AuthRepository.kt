package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.datastore.SecureTokenStore
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.model.ApiUser
import ca.directdemocracycanada.android.core.model.LoginRequest
import ca.directdemocracycanada.android.core.model.LoginResult
import ca.directdemocracycanada.android.core.model.MfaLoginChallenge
import ca.directdemocracycanada.android.core.model.MfaVerifyRequest
import ca.directdemocracycanada.android.core.model.MpSignupConfirmBody
import ca.directdemocracycanada.android.core.model.MpSignupResendBody
import ca.directdemocracycanada.android.core.model.PasswordResetCompleteBody
import ca.directdemocracycanada.android.core.model.PasswordResetRequestBody
import ca.directdemocracycanada.android.core.model.PasswordResetVerifyBody
import ca.directdemocracycanada.android.core.model.PostalCodeDistrictLookup
import ca.directdemocracycanada.android.core.model.RegisterOutcome
import ca.directdemocracycanada.android.core.model.RegisterRequest
import ca.directdemocracycanada.android.core.network.ApiErrorMapper
import ca.directdemocracycanada.android.core.network.ApiException
import ca.directdemocracycanada.android.core.network.AuthApi
import ca.directdemocracycanada.android.core.network.SessionExpiryBus
import ca.directdemocracycanada.android.core.network.UserCivicApi
import ca.directdemocracycanada.android.core.network.VotesApi
import ca.directdemocracycanada.android.core.network.runApiCatching
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data object Guest : AuthSessionState
    data class Authenticated(val user: ApiUser) : AuthSessionState
}

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val votesApi: VotesApi,
    private val userCivicApi: UserCivicApi,
    private val tokenStore: SecureTokenStore,
    private val metadataStore: SessionMetadataStore,
    private val voteStore: CivicVoteStore,
    private val apiCacheStore: ApiCacheStore,
    private val sessionExpiryBus: SessionExpiryBus,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Loading)
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    val currentUser: ApiUser?
        get() = (_sessionState.value as? AuthSessionState.Authenticated)?.user

    val isAuthenticated: Boolean
        get() = _sessionState.value is AuthSessionState.Authenticated

    init {
        scope.launch {
            sessionExpiryBus.expired.collect {
                if (_sessionState.value is AuthSessionState.Authenticated) {
                    signOut()
                }
            }
        }
    }

    /**
     * Startup bootstrap matching iOS Networking/README.md:
     * 1. Run cache schema migration
     * 2. Restore cached user + cached vote spine if within 90-day offline grace window
     * 3. Validate via GET /auth/me -> hydrate live vote history
     */
    suspend fun bootstrapSession() {
        metadataStore.runCacheMigrationIfNeeded()
        val token = tokenStore.getToken()
        if (token.isNullOrBlank()) {
            _sessionState.value =
                if (metadataStore.isGuest()) AuthSessionState.Guest else AuthSessionState.Unauthenticated
            return
        }

        val cachedUser = metadataStore.getCachedUser()
        val inGrace = tokenStore.isWithinOfflineGraceWindow()
        if (cachedUser != null && inGrace) {
            _sessionState.value = AuthSessionState.Authenticated(cachedUser)
            if (cachedUser.id.isNotBlank()) {
                voteStore.hydrateFromCache(cachedUser.id)
            }
        }

        try {
            val response = authApi.me()
            val user = response.data?.user
            if (response.success && user != null) {
                saveRenewedToken(response.data?.token, sentToken = token)
                metadataStore.saveCachedUser(user)
                _sessionState.value = AuthSessionState.Authenticated(user)
                hydrateVoteHistoryQuietly()
            } else if (!inGrace || cachedUser == null) {
                signOut()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val mapped = ApiErrorMapper.map(t)
            if (mapped is ApiException.Unauthorized) {
                signOut()
            } else if (cachedUser != null && inGrace) {
                _sessionState.value = AuthSessionState.Authenticated(cachedUser)
            } else {
                _sessionState.value = AuthSessionState.Unauthenticated
            }
        }
    }

    suspend fun refreshCurrentUser(): Result<ApiUser> = runApiCatching {
        val token = tokenStore.getToken()
        val response = authApi.me()
        val user = response.data?.user
            ?: throw ApiException.ServerError(400, response.error ?: "Unable to refresh user")
        saveRenewedToken(response.data?.token, sentToken = token)
        metadataStore.saveCachedUser(user)
        _sessionState.value = AuthSessionState.Authenticated(user)
        user
    }

    /** Not if the person signed out or switched accounts while the request ran. */
    private suspend fun saveRenewedToken(renewed: String?, sentToken: String?) {
        if (renewed != null && tokenStore.getToken() == sentToken) tokenStore.saveToken(renewed)
    }

    fun updateCachedUserLocally(user: ApiUser) {
        if (_sessionState.value is AuthSessionState.Authenticated) {
            _sessionState.value = AuthSessionState.Authenticated(user)
            scope.launch { metadataStore.saveCachedUser(user) }
        }
    }

    fun continueAsGuest() {
        voteStore.clear()
        _sessionState.value = AuthSessionState.Guest
        scope.launch { metadataStore.setGuest(true) }
    }

    suspend fun login(identifier: String, password: String): Result<LoginResult> = runApiCatching {
        val response = authApi.login(LoginRequest(identifier.trim(), password))
        if (!response.success || response.data == null) {
            throw ApiException.ServerError(400, response.error ?: response.message ?: "Login failed")
        }
        val payload = response.data!!
        val token = payload.token
        val user = payload.user
        if (!token.isNullOrBlank() && user != null) {
            completeAuthentication(token, user)
            return@runApiCatching LoginResult.Authenticated(user)
        }
        val mfaSid = payload.resolveMfaSessionId()
        if (payload.indicatesMfa() && mfaSid != null) {
            return@runApiCatching LoginResult.MfaRequired(
                MfaLoginChallenge(sessionId = mfaSid, message = response.message),
            )
        }
        throw ApiException.ServerError(400, response.error ?: "Unexpected login response")
    }

    suspend fun verifyMfa(sessionId: String, code: String): Result<ApiUser> = runApiCatching {
        val trimmed = code.trim()
        val response = authApi.verifyMfa(
            MfaVerifyRequest(code = trimmed, sessionId = sessionId, mfaToken = sessionId),
        )
        val data = response.data
        if (!response.success || data == null) {
            throw ApiException.ServerError(400, response.error ?: "Verification failed")
        }
        completeAuthentication(data.token, data.user)
        data.user
    }

    suspend fun register(
        email: String,
        username: String,
        password: String,
        displayName: String,
        districtId: String? = null,
        postalCode: String? = null,
    ): Result<RegisterOutcome> = runApiCatching {
        val response = authApi.register(
            RegisterRequest(
                email = email.trim(),
                username = username.trim(),
                password = password,
                displayName = displayName.trim(),
                districtId = districtId,
                postalCode = postalCode?.trim()?.uppercase()?.ifBlank { null },
                agreedToPolicies = true,
            ),
        )
        val data = response.data
        if (!response.success || data == null) {
            throw ApiException.ServerError(400, response.error ?: "Registration failed")
        }
        if (data.pendingMpSignup == true) {
            return@runApiCatching RegisterOutcome.PendingMpSignup(data.email ?: email.trim())
        }
        val token = data.token
        val user = data.user
        if (token.isNullOrBlank() || user == null) {
            throw ApiException.ServerError(400, response.error ?: "Registration incomplete")
        }
        completeAuthentication(token, user)
        RegisterOutcome.Created(token, user)
    }

    suspend fun confirmMpSignupEmail(email: String, code: String): Result<ApiUser> = runApiCatching {
        val response = authApi.confirmMpSignup(MpSignupConfirmBody(email.trim(), code.trim()))
        val data = response.data
        if (!response.success || data == null) {
            throw ApiException.ServerError(400, response.error ?: "Invalid or expired confirmation code.")
        }
        completeAuthentication(data.token, data.user)
        data.user
    }

    suspend fun resendMpSignupEmail(email: String): Result<Unit> = runApiCatching {
        val res = authApi.resendMpSignup(MpSignupResendBody(email.trim()))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not resend confirmation code.")
        }
    }

    suspend fun lookupDistrictByPostalCode(postalCode: String): Result<PostalCodeDistrictLookup?> = runApiCatching {
        val cleaned = postalCode.filter { it.isLetterOrDigit() }.uppercase()
        val regex = Regex("^[A-Z][0-9][A-Z][0-9][A-Z][0-9]$")
        if (!regex.matches(cleaned)) {
            throw ApiException.ServerError(400, "Enter a valid Canadian postal code (e.g. K1A 0A9).")
        }
        val response = userCivicApi.lookupDistrictByPostcode(cleaned)
        response.data?.district
    }

    suspend fun requestPasswordReset(email: String, method: String = "email"): Result<Unit> = runApiCatching {
        val res = authApi.requestPasswordReset(PasswordResetRequestBody(email.trim(), method))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not send reset code.")
        }
    }

    suspend fun verifyPasswordReset(email: String, code: String, method: String = "email"): Result<Unit> = runApiCatching {
        val res = authApi.verifyPasswordReset(PasswordResetVerifyBody(email.trim(), code.trim(), method))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Invalid or expired code.")
        }
    }

    suspend fun completePasswordReset(
        email: String,
        code: String,
        newPassword: String,
        method: String = "email",
    ): Result<Unit> = runApiCatching {
        val res = authApi.completePasswordReset(
            PasswordResetCompleteBody(email.trim(), code.trim(), newPassword, method),
        )
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not update password.")
        }
    }

    suspend fun signOut() {
        tokenStore.clearSession()
        metadataStore.clearAll()
        voteStore.clearPersistedCache()
        apiCacheStore.deleteByPrefix("user:")
        _sessionState.value = AuthSessionState.Unauthenticated
    }

    /**
     * Post-sign-in hydrate order:
     * 1. Save JWT + cached user
     * 2. Hydrate vote ledger from GET /votes/history and persist to L2 cache
     */
    private suspend fun completeAuthentication(token: String, user: ApiUser) {
        tokenStore.saveToken(token)
        metadataStore.saveCachedUser(user)
        _sessionState.value = AuthSessionState.Authenticated(user)
        hydrateVoteHistoryQuietly()
    }

    suspend fun hydrateVoteHistoryQuietly() {
        runApiCatching {
            val response = votesApi.fetchVoteHistory()
            if (response.success) {
                val records = response.data.orEmpty()
                val uid = currentUser?.id
                if (!uid.isNullOrBlank()) {
                    voteStore.replaceAndPersist(uid, records)
                } else {
                    voteStore.replaceFromHistory(records)
                }
            }
        }
    }
}
