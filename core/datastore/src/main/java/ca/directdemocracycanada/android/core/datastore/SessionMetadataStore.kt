package ca.directdemocracycanada.android.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ca.directdemocracycanada.android.core.model.ApiUser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dd_session_prefs",
    // A damaged file would otherwise crash every launch; start empty instead (user signs in again).
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

@Serializable
data class PendingFirstVote(
    val billId: String,
    val externalBillId: String,
    val choice: String,
    val title: String? = null,
    val summary: String? = null,
    val parliamentSession: String? = null,
)

/**
 * Mirrors iOS APIConfig + CacheMigration + UserDefaults preferences:
 * - Schema version migration
 * - Cached APIUser JSON for instant offline startup within the 7-day grace window
 * - App theme mode (system/light/dark) & per-user equipped avatar accent theme
 * - Persistent PendingFirstVote for guest-to-registered onboarding handoff
 * - Analytics consent toggle, Home welcome dismissal, Beaver tour completion, and compass drafts
 */
@Singleton
class SessionMetadataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val CURRENT_CACHE_SCHEMA_VERSION = 3
        private val KEY_SCHEMA_VERSION = intPreferencesKey("dd_cache_schema_version")
        private val KEY_CACHED_USER = stringPreferencesKey("dd_cached_user_v1")
        private val KEY_THEME_MODE = stringPreferencesKey("dd_theme_mode")
        private val KEY_ANALYTICS_CONSENT = booleanPreferencesKey("dd_analytics_consent")
        private val KEY_PHONE_ALERTS = booleanPreferencesKey("dd_phone_alerts")
        private val KEY_PHONE_PROMPT = booleanPreferencesKey("dd_phone_verify_prompt")
        private val KEY_GUEST = booleanPreferencesKey("dd_guest_mode")
        private val KEY_PENDING_FIRST_VOTE = stringPreferencesKey("dd_pending_first_vote_v1")
        private val KEY_RECENTLY_VIEWED = stringPreferencesKey("dd_recently_viewed_v1")
        private val KEY_GUEST_PULSE_RATINGS = stringPreferencesKey("dd_guest_pulse_ratings_v1")

        private fun avatarKey(userId: String) = stringPreferencesKey("dd_avatar_style_$userId")
        private fun welcomeDismissedKey(userId: String) = booleanPreferencesKey("dd_home_welcome_dismissed_$userId")
        private fun tourDoneKey(userId: String) = booleanPreferencesKey("dd_beaver_tour_done_$userId")
        private fun compassDraftKey(userKey: String) = stringPreferencesKey("dd_compass_draft_v2_$userKey")
        private fun aiConsentKey(userId: String) = booleanPreferencesKey("dd_personal_ai_consent_$userId")
        private fun tailoredGeneratedKey(userId: String) = booleanPreferencesKey("dd_tailored_impact_gen_$userId")
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    val themeModeFlow: Flow<String> = context.sessionPrefsDataStore.data
        .map { it[KEY_THEME_MODE] ?: "system" }

    val analyticsConsentFlow: Flow<Boolean> = context.sessionPrefsDataStore.data
        .map { it[KEY_ANALYTICS_CONSENT] ?: true }

    /** The account screen's "Push notifications" switch: whether the background check shows phone notifications. */
    val phoneAlertsFlow: Flow<Boolean> = context.sessionPrefsDataStore.data
        .map { it[KEY_PHONE_ALERTS] ?: true }

    fun avatarStyleFlow(userId: String?): Flow<String> = context.sessionPrefsDataStore.data
        .map { prefs ->
            if (userId.isNullOrBlank()) "classic" else prefs[avatarKey(userId)] ?: "classic"
        }

    suspend fun runCacheMigrationIfNeeded() {
        val storedVersion = context.sessionPrefsDataStore.data
            .map { it[KEY_SCHEMA_VERSION] ?: 0 }
            .first()
        if (storedVersion < CURRENT_CACHE_SCHEMA_VERSION) {
            context.sessionPrefsDataStore.edit { prefs ->
                if (storedVersion < 2) {
                    prefs.remove(KEY_CACHED_USER)
                }
                prefs[KEY_SCHEMA_VERSION] = CURRENT_CACHE_SCHEMA_VERSION
            }
        }
    }

    suspend fun getCachedUser(): ApiUser? {
        val raw = context.sessionPrefsDataStore.data
            .map { it[KEY_CACHED_USER] }
            .first()
            ?: return null
        return runCatching { json.decodeFromString<ApiUser>(raw) }.getOrNull()
    }

    suspend fun saveCachedUser(user: ApiUser) {
        val serialized = json.encodeToString(user)
        context.sessionPrefsDataStore.edit { prefs ->
            prefs[KEY_CACHED_USER] = serialized
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.sessionPrefsDataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    suspend fun setEquippedAvatarStyle(userId: String, styleKey: String) {
        context.sessionPrefsDataStore.edit { it[avatarKey(userId)] = styleKey }
    }

    suspend fun setAnalyticsConsent(enabled: Boolean) {
        context.sessionPrefsDataStore.edit { it[KEY_ANALYTICS_CONSENT] = enabled }
    }

    /** True from sign-up until the post-sign-up phone verification sheet is finished or skipped. */
    val phonePromptPendingFlow: Flow<Boolean> = context.sessionPrefsDataStore.data
        .map { it[KEY_PHONE_PROMPT] ?: false }

    /** "Look around first" survives Android closing the app in the background. */
    suspend fun isGuest(): Boolean = context.sessionPrefsDataStore.data.map { it[KEY_GUEST] ?: false }.first()

    suspend fun setGuest(guest: Boolean) {
        context.sessionPrefsDataStore.edit { it[KEY_GUEST] = guest }
    }

    suspend fun setPhonePromptPending(pending: Boolean) {
        context.sessionPrefsDataStore.edit { it[KEY_PHONE_PROMPT] = pending }
    }

    suspend fun setPhoneAlerts(enabled: Boolean) {
        context.sessionPrefsDataStore.edit { it[KEY_PHONE_ALERTS] = enabled }
    }

    suspend fun getPendingFirstVote(): PendingFirstVote? {
        val raw = context.sessionPrefsDataStore.data.map { it[KEY_PENDING_FIRST_VOTE] }.first() ?: return null
        return runCatching { json.decodeFromString<PendingFirstVote>(raw) }.getOrNull()
    }

    suspend fun savePendingFirstVote(vote: PendingFirstVote) {
        context.sessionPrefsDataStore.edit { it[KEY_PENDING_FIRST_VOTE] = json.encodeToString(vote) }
    }

    suspend fun clearPendingFirstVote() {
        context.sessionPrefsDataStore.edit { it.remove(KEY_PENDING_FIRST_VOTE) }
    }

    suspend fun isHomeWelcomeDismissed(userId: String): Boolean =
        context.sessionPrefsDataStore.data.map { it[welcomeDismissedKey(userId)] ?: false }.first()

    suspend fun dismissHomeWelcome(userId: String) {
        context.sessionPrefsDataStore.edit { it[welcomeDismissedKey(userId)] = true }
    }

    suspend fun isBeaverTourCompleted(userId: String?): Boolean {
        val key = userId?.takeIf { it.isNotBlank() } ?: "guest"
        return context.sessionPrefsDataStore.data.map { it[tourDoneKey(key)] ?: false }.first()
    }

    suspend fun markBeaverTourCompleted(userId: String?) {
        val key = userId?.takeIf { it.isNotBlank() } ?: "guest"
        context.sessionPrefsDataStore.edit { it[tourDoneKey(key)] = true }
    }

    suspend fun getCompassDraftJson(userKey: String): String? =
        context.sessionPrefsDataStore.data.map { it[compassDraftKey(userKey)] }.first()

    suspend fun saveCompassDraftJson(userKey: String, payload: String) {
        context.sessionPrefsDataStore.edit { it[compassDraftKey(userKey)] = payload }
    }

    suspend fun isPersonalAiConsentGranted(userId: String): Boolean =
        context.sessionPrefsDataStore.data.map { it[aiConsentKey(userId)] ?: false }.first()

    suspend fun setPersonalAiConsent(userId: String, granted: Boolean) {
        context.sessionPrefsDataStore.edit { it[aiConsentKey(userId)] = granted }
    }

    suspend fun isTailoredImpactGenerated(userId: String): Boolean =
        context.sessionPrefsDataStore.data.map { it[tailoredGeneratedKey(userId)] ?: false }.first()

    suspend fun markTailoredImpactGenerated(userId: String) {
        context.sessionPrefsDataStore.edit { it[tailoredGeneratedKey(userId)] = true }
    }

    suspend fun getRecentlyViewedJson(): String? =
        context.sessionPrefsDataStore.data.map { it[KEY_RECENTLY_VIEWED] }.first()

    suspend fun saveRecentlyViewedJson(payload: String) {
        context.sessionPrefsDataStore.edit { it[KEY_RECENTLY_VIEWED] = payload }
    }

    suspend fun getGuestPulseRatingsJson(): String? =
        context.sessionPrefsDataStore.data.map { it[KEY_GUEST_PULSE_RATINGS] }.first()

    suspend fun saveGuestPulseRatingsJson(payload: String) {
        context.sessionPrefsDataStore.edit { it[KEY_GUEST_PULSE_RATINGS] = payload }
    }

    suspend fun clearAll() {
        context.sessionPrefsDataStore.edit { prefs ->
            prefs.remove(KEY_CACHED_USER)
            prefs.remove(KEY_GUEST)
        }
    }
}
