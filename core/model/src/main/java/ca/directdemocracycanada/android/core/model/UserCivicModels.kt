package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.Serializable

@Serializable
data class StreakPayload(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val actedToday: Boolean = false,
    val civicCredits: Int = 0,
    val streakFreezesAvailable: Int = 0,
    val lastActionDate: String? = null,
    val timezone: String? = null,
    val hoursUntilReset: Double? = null,
)

/** `GET /user/me/xp`: the same total, level and history the website shows. */
@Serializable
data class XpSummary(
    val total: Int = 0,
    val level: Int = 1,
    val levelStart: Int = 0,
    val nextLevelAt: Int = 100,
    val last7Days: Int = 0,
    val recent: List<XpEntry> = emptyList(),
) {
    val levelProgress: Float get() = (total - levelStart).toFloat() / (nextLevelAt - levelStart).coerceAtLeast(1)
}

@Serializable
data class XpEntry(
    val id: String = "",
    val amount: Int = 0,
    val label: String = "",
    val detail: String? = null,
)

@Serializable
data class DebateXpBody(val billId: String, val xp: Int)

@Serializable
data class DebateXpResult(val awarded: Int = 0, val total: Int = 0)

@Serializable
data class DailyActionPayload(
    val type: String = "",
    val title: String = "",
    val prompt: String = "",
    val deepLink: String = "",
    val rewardPoints: Int = 0,
    val billId: String? = null,
    val topicId: String? = null,
    val initiativeId: String? = null,
    val mpName: String? = null,
    val issueId: String? = null,
    val category: String? = null,
)

@Serializable
data class DailyActionEnvelopeData(
    val action: DailyActionPayload? = null,
)

@Serializable
data class UserStats(
    val votesCast: Int = 0,
    val totalBills: Int = 0,
    val pendingVotes: Int = 0,
    val impactScore: Int = 0,
    val nationalParticipation: Double = 0.0,
    val districtConsensus: Int? = null,
    val streak: StreakPayload = StreakPayload(),
)

@Serializable
data class PostalCodeDistrictLookup(
    val id: String? = null,
    val name: String = "",
    val province: String? = null,
)

@Serializable
data class PostalCodeLookupData(
    val district: PostalCodeDistrictLookup? = null,
)

@Serializable
data class ApiNotification(
    val id: String = "",
    val type: String = "",
    val message: String = "",
    val link: String? = null,
    val isRead: Boolean = false,
    val createdAt: String = "",
)

@Serializable
data class UnreadNotificationCountData(
    val count: Int = 0,
)

@Serializable
data class UpdateProfileBody(
    val displayName: String? = null,
    val username: String? = null,
    val bio: String? = null,
    val profileVisibility: String? = null,
    val showCivicStats: Boolean? = null,
    val gender: String? = null,
    val ageRange: String? = null,
    val incomeRange: String? = null,
    val homeOwnershipStatus: String? = null,
    val maritalStatus: String? = null,
    val hasChildren: Boolean? = null,
    val employmentStatus: String? = null,
    val industry: String? = null,
    val employeeCount: String? = null,
    val areaOfOperation: String? = null,
)

@Serializable
data class UpdateTimezoneBody(
    val timezone: String,
)

@Serializable
data class UpdateDistrictBody(
    val districtId: String,
)

@Serializable
data class UpdateInterestsBody(
    val interests: List<String>,
)

@Serializable
data class NotificationPrefsData(
    val email: Boolean = true,
)

@Serializable
data class NotificationChannelPrefs(
    val email: Boolean? = null,
    val push: Boolean? = null,
    val sms: Boolean? = null,
)

@Serializable
data class UpdateNotificationPrefsBody(
    val notifications: NotificationChannelPrefs,
)

@Serializable
data class PremiumUpgradeBody(
    val paymentIntentId: String,
)

@Serializable
data class ChangePasswordBody(
    val currentPassword: String,
    val newPassword: String,
)

@Serializable
data class SmsVerifySendBody(
    val phoneNumber: String,
)

@Serializable
data class SmsVerifyConfirmBody(
    val phoneNumber: String,
    val code: String,
)

@Serializable
data class BetaFeedbackBody(
    val type: String,
    val title: String,
    val message: String,
    val source: String = "android-beta",
    val platform: String = "android",
    val appVersion: String = "1.0.0",
)
