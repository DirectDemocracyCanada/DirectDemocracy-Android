package ca.directdemocracycanada.android

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.AuthSessionState
import ca.directdemocracycanada.android.core.data.UserCivicRepository
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.designsystem.DDAppThemeMode
import ca.directdemocracycanada.android.core.designsystem.DDProfileAvatarStyle
import ca.directdemocracycanada.android.core.model.ApiNotification
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShellOverlayState(
    val notifications: List<ApiNotification> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val isLoadingNotifications: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userCivicRepository: UserCivicRepository,
    private val metadataStore: SessionMetadataStore,
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = authRepository.sessionState

    /** Null until loaded, so neither the phone sheet nor the notification prompt jumps the gun. */
    val phonePromptPending: StateFlow<Boolean?> = metadataStore.phonePromptPendingFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun finishPhonePrompt() {
        viewModelScope.launch { metadataStore.setPhonePromptPending(false) }
    }

    val themeMode: StateFlow<DDAppThemeMode> = metadataStore.themeModeFlow
        .map { DDAppThemeMode.fromKey(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DDAppThemeMode.SYSTEM)

    val avatarStyle: StateFlow<DDProfileAvatarStyle> = sessionState
        .flatMapLatest { session ->
            val userId = (session as? AuthSessionState.Authenticated)?.user?.id
            metadataStore.avatarStyleFlow(userId).map { DDProfileAvatarStyle.fromKey(it) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DDProfileAvatarStyle.CLASSIC)

    private val _overlayState = MutableStateFlow(ShellOverlayState())
    val overlayState: StateFlow<ShellOverlayState> = _overlayState.asStateFlow()

    private val _openSignInRequested = MutableStateFlow(false)
    val openSignInRequested: StateFlow<Boolean> = _openSignInRequested.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.bootstrapSession()
        }
        viewModelScope.launch {
            sessionState.collect { state ->
                if (state is AuthSessionState.Authenticated) {
                    refreshUnreadCount()
                } else if (state is AuthSessionState.Unauthenticated || state is AuthSessionState.Guest) {
                    _overlayState.value = ShellOverlayState()
                }
            }
        }
    }

    fun refreshUnreadCount() {
        if (!authRepository.isAuthenticated) return
        viewModelScope.launch {
            userCivicRepository.fetchUnreadNotificationCount()
                .onSuccess { count ->
                    _overlayState.update { it.copy(unreadNotificationCount = count) }
                }
        }
    }

    fun loadNotifications() {
        if (!authRepository.isAuthenticated) return
        viewModelScope.launch {
            _overlayState.update { it.copy(isLoadingNotifications = true) }
            userCivicRepository.fetchNotifications()
                .onSuccess { list ->
                    _overlayState.update {
                        it.copy(
                            isLoadingNotifications = false,
                            notifications = list,
                            unreadNotificationCount = list.count { n -> !n.isRead },
                        )
                    }
                }
                .onFailure { _overlayState.update { it.copy(isLoadingNotifications = false) } }
        }
    }

    fun markNotificationRead(id: String) {
        if (!authRepository.isAuthenticated) return
        _overlayState.update { state ->
            val updated = state.notifications.map { if (it.id == id) it.copy(isRead = true) else it }
            state.copy(
                notifications = updated,
                unreadNotificationCount = updated.count { !it.isRead },
            )
        }
        viewModelScope.launch {
            userCivicRepository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            userCivicRepository.markAllNotificationsRead()
                .onSuccess {
                    _overlayState.update { state ->
                        state.copy(
                            notifications = state.notifications.map { it.copy(isRead = true) },
                            unreadNotificationCount = 0,
                        )
                    }
                }
        }
    }

    fun setThemeMode(mode: DDAppThemeMode) {
        viewModelScope.launch { metadataStore.setThemeMode(mode.storageKey) }
    }

    fun requestSignIn() {
        _openSignInRequested.value = true
        viewModelScope.launch {
            _overlayState.value = ShellOverlayState()
            authRepository.signOut()
        }
    }

    fun consumeSignInRequest() {
        _openSignInRequested.value = false
    }

    fun signOut() {
        _openSignInRequested.value = false
        viewModelScope.launch {
            _overlayState.value = ShellOverlayState()
            authRepository.signOut()
        }
    }
}
