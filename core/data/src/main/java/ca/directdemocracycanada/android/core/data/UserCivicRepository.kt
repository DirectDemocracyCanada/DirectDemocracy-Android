package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.datastore.SecureTokenStore
import ca.directdemocracycanada.android.core.model.ApiNotification
import ca.directdemocracycanada.android.core.model.BetaFeedbackBody
import ca.directdemocracycanada.android.core.model.ChangePasswordBody
import ca.directdemocracycanada.android.core.model.NotificationChannelPrefs
import ca.directdemocracycanada.android.core.model.PremiumUpgradeBody
import ca.directdemocracycanada.android.core.model.SmsVerifyConfirmBody
import ca.directdemocracycanada.android.core.model.SmsVerifySendBody
import ca.directdemocracycanada.android.core.model.UpdateDistrictBody
import ca.directdemocracycanada.android.core.model.UpdateInterestsBody
import ca.directdemocracycanada.android.core.model.UpdateNotificationPrefsBody
import ca.directdemocracycanada.android.core.model.UpdateProfileBody
import ca.directdemocracycanada.android.core.model.UserStats
import ca.directdemocracycanada.android.core.model.DebateXpBody
import ca.directdemocracycanada.android.core.model.XpSummary
import ca.directdemocracycanada.android.core.network.ApiErrorMapper
import ca.directdemocracycanada.android.core.network.AuthApi
import ca.directdemocracycanada.android.core.network.UserCivicApi
import ca.directdemocracycanada.android.core.network.VotesApi
import ca.directdemocracycanada.android.core.network.runApiCatching
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserCivicRepository @Inject constructor(
    private val userCivicApi: UserCivicApi,
    private val authApi: AuthApi,
    private val votesApi: VotesApi,
    private val tokenStore: SecureTokenStore,
) {
    suspend fun fetchUserStats(): Result<UserStats?> = runApiCatching {
        userCivicApi.fetchUserStats().data
    }

    suspend fun fetchXp(): Result<XpSummary?> = runApiCatching {
        userCivicApi.fetchXp().data
    }

    /** Returns what the server added: 0 when this score was already beaten. */
    suspend fun sendDebateXp(billId: String, xp: Int): Result<Int> = runApiCatching {
        userCivicApi.sendDebateXp(DebateXpBody(billId, xp)).data?.awarded ?: 0
    }

    suspend fun fetchNotifications(): Result<List<ApiNotification>> = runApiCatching {
        userCivicApi.fetchNotifications().data.orEmpty()
    }

    suspend fun fetchUnreadNotificationCount(): Result<Int> = runApiCatching {
        userCivicApi.fetchUnreadNotificationCount().data?.count ?: 0
    }

    suspend fun markNotificationRead(id: String): Result<Unit> = runApiCatching {
        userCivicApi.markNotificationRead(id)
        Unit
    }

    suspend fun markAllNotificationsRead(): Result<Unit> = runApiCatching {
        userCivicApi.markAllNotificationsRead()
        Unit
    }

    suspend fun updateProfile(body: UpdateProfileBody): Result<Unit> = runApiCatching {
        val res = userCivicApi.updateProfile(body)
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not update profile.")
        }
    }

    suspend fun updateDistrict(districtId: String): Result<Unit> = runApiCatching {
        val res = userCivicApi.updateDistrict(UpdateDistrictBody(districtId.trim()))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not update riding (30-day cooldown may apply).")
        }
    }

    suspend fun updateInterests(interests: List<String>): Result<Unit> = runApiCatching {
        val res = userCivicApi.updateInterests(UpdateInterestsBody(interests))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not update interests.")
        }
    }

    suspend fun fetchEmailAlertsEnabled(): Result<Boolean> = runApiCatching {
        userCivicApi.fetchNotificationPrefs().data?.email ?: true
    }

    suspend fun updateNotificationPrefs(email: Boolean?, push: Boolean?, sms: Boolean?): Result<Unit> = runApiCatching {
        val res = userCivicApi.updateNotificationPrefs(
            UpdateNotificationPrefsBody(NotificationChannelPrefs(email = email, push = push, sms = sms)),
        )
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not update notification settings.")
        }
    }

    suspend fun activateFreeBetaPro(): Result<Unit> = runApiCatching {
        val intentId = "pi_beta_android_" + UUID.randomUUID().toString().take(12)
        val res = userCivicApi.activateFreeBetaPro(PremiumUpgradeBody(intentId))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not activate Beta Pro.")
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = runApiCatching {
        val res = authApi.changePassword(ChangePasswordBody(currentPassword, newPassword))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not change password.")
        }
        // A password change ends every session; this one replaces ours.
        res.body()?.data?.token?.let { tokenStore.saveToken(it) }
    }

    suspend fun sendPhoneVerificationCode(rawPhone: String): Result<Unit> = runApiCatching {
        val normalized = normalizeCanadianPhone(rawPhone)
        val res = authApi.sendSmsVerification(SmsVerifySendBody(normalized))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not send SMS code. Please use a valid Canadian phone number.")
        }
    }

    suspend fun confirmPhoneVerificationCode(rawPhone: String, code: String): Result<Unit> = runApiCatching {
        val normalized = normalizeCanadianPhone(rawPhone)
        val res = authApi.confirmSmsVerification(SmsVerifyConfirmBody(normalized, code.trim()))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Invalid or expired SMS code.")
        }
    }

    suspend fun exportCivicRecordCsv(): Result<String> = runApiCatching {
        val res = votesApi.exportVoteHistoryCsv()
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not export civic record CSV.")
        }
        res.body()?.string().orEmpty()
    }

    suspend fun deletePersonalAiSummaries(): Result<Unit> = runApiCatching {
        val res = userCivicApi.deletePersonalAiSummaries()
        if (!res.isSuccessful && res.code() != 404) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not clear AI summaries.")
        }
    }

    suspend fun deleteAccount(): Result<Unit> = runApiCatching {
        val res = userCivicApi.deleteAccount()
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not delete account.")
        }
    }

    suspend fun submitBetaFeedback(type: String, title: String, message: String): Result<Unit> = runApiCatching {
        val res = userCivicApi.submitBetaFeedback(
            BetaFeedbackBody(type = type, title = title.trim(), message = message.trim()),
        )
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not send feedback.")
        }
    }

    companion object {
        fun normalizeCanadianPhone(raw: String): String {
            val trimmed = raw.trim()
            val digits = trimmed.filter { it.isDigit() }
            return when {
                trimmed.startsWith("+") -> "+$digits"
                digits.length == 10 -> "+1$digits"
                digits.length == 11 && digits.startsWith("1") -> "+$digits"
                else -> trimmed
            }
        }
    }
}
