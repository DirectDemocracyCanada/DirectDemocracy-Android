package ca.directdemocracycanada.android.core.network

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Broadcasts mid-session HTTP 401 token expiry from OkHttp's [JwtAuthInterceptor]
 * to [AuthRepository] so the UI can cleanly transition to soft re-authentication.
 */
@Singleton
class SessionExpiryBus @Inject constructor() {
    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val expired: SharedFlow<Unit> = _expired.asSharedFlow()

    fun notifyExpired() {
        _expired.tryEmit(Unit)
    }
}
