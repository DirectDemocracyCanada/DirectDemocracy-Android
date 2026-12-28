package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ApiUserSettings(
    val interests: List<String>? = null,
    val onboardingCompleted: Boolean? = null,
)

@Serializable
data class ApiUser(
    val id: String = "",
    val email: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val isVerified: Boolean = false,
    val isPremium: Boolean = false,
    val role: String = "user",
    val districtId: String? = null,
    val districtName: String? = null,
    val province: String? = null,
    val postalCode: String? = null,
    val mpProfileId: String? = null,
    val mpClaimedAt: String? = null,
    val bio: String? = null,
    val profileVisibility: String? = null,
    val showCivicStats: Boolean? = null,
    val premiumExpiresAt: String? = null,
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
    val interests: List<String>? = null,
    val settings: ApiUserSettings? = null,
) {
    val resolvedName: String
        get() = displayName.ifBlank { username.ifBlank { email.substringBefore("@") } }

    val resolvedInterests: List<String>
        get() = interests ?: settings?.interests.orEmpty()

    val isVerifiedMp: Boolean
        get() = role == "MP" && !mpProfileId.isNullOrBlank()

    val isAdmin: Boolean
        get() = role == "ADMIN"

    /**
     * Profile strength (0f..1f) mirroring iOS UserProfileCompletion:
     * Riding + Age + Employment + Gender + Income + Housing + Marital + Children + Interests + Verified.
     */
    val profileStrength: Float
        get() {
            val checks = listOf(
                !districtId.isNullOrBlank(),
                !ageRange.isNullOrBlank(),
                !employmentStatus.isNullOrBlank(),
                !gender.isNullOrBlank(),
                !incomeRange.isNullOrBlank(),
                !homeOwnershipStatus.isNullOrBlank(),
                !maritalStatus.isNullOrBlank(),
                hasChildren != null,
                resolvedInterests.isNotEmpty(),
                isVerified,
            )
            return checks.count { it }.toFloat() / checks.size.toFloat()
        }

    /**
     * Unlocks the colour beaver avatar once riding + core personal impact fields (age, employment, gender/income) are set.
     */
    val isAvatarUnlocked: Boolean
        get() = !districtId.isNullOrBlank() &&
            !ageRange.isNullOrBlank() &&
            !employmentStatus.isNullOrBlank() &&
            (!gender.isNullOrBlank() || !incomeRange.isNullOrBlank())
}

@Serializable
data class LoginRequest(
    val identifier: String,
    val password: String,
)

@Serializable
data class LoginDataPayload(
    val token: String? = null,
    val user: ApiUser? = null,
    val mfaRequired: Boolean? = null,
    val requiresMfa: Boolean? = null,
    val mfaToken: String? = null,
    val sessionId: String? = null,
    val temporaryToken: String? = null,
    val pendingToken: String? = null,
    val challengeId: String? = null,
    val nextStep: String? = null,
) {
    fun resolveMfaSessionId(): String? = listOf(
        mfaToken,
        sessionId,
        temporaryToken,
        pendingToken,
        challengeId,
    ).firstOrNull { !it.isNullOrBlank() }

    fun indicatesMfa(): Boolean {
        val step = nextStep?.lowercase().orEmpty()
        val stepMfa = step.contains("mfa") || step.contains("two") ||
            step.contains("2fa") || step.contains("sms") || step.contains("otp")
        return mfaRequired == true || requiresMfa == true || stepMfa
    }
}

data class MfaLoginChallenge(
    val sessionId: String,
    val message: String?,
)

sealed interface LoginResult {
    data class Authenticated(val user: ApiUser) : LoginResult
    data class MfaRequired(val challenge: MfaLoginChallenge) : LoginResult
}

@Serializable
data class MfaVerifyRequest(
    val code: String,
    val sessionId: String,
    val mfaToken: String,
)

@Serializable
data class AuthResponseData(
    val token: String,
    val user: ApiUser,
)

@Serializable
data class AuthMeResponseData(
    val user: ApiUser,
    /** A fresh 90-day token, sent once the current one is over a day old. */
    val token: String? = null,
)

@Serializable
data class PasswordChangedData(
    val token: String? = null,
)

@Serializable
data class RegisterRequest(
    val email: String,
    val username: String,
    val password: String,
    val displayName: String,
    val districtId: String? = null,
    val postalCode: String? = null,
    val agreedToPolicies: Boolean = true,
)

@Serializable
data class RegisterResponseData(
    val token: String? = null,
    val user: ApiUser? = null,
    val pendingMpSignup: Boolean? = null,
    val email: String? = null,
)

sealed interface RegisterOutcome {
    data class Created(val token: String, val user: ApiUser) : RegisterOutcome
    data class PendingMpSignup(val email: String) : RegisterOutcome
}

@Serializable
data class PasswordResetRequestBody(
    val email: String,
    val method: String = "email",
)

@Serializable
data class PasswordResetVerifyBody(
    val email: String,
    val code: String,
    val method: String = "email",
)

@Serializable
data class PasswordResetCompleteBody(
    val email: String,
    val code: String,
    val newPassword: String,
    val method: String = "email",
)

@Serializable
data class MpSignupConfirmBody(
    val email: String,
    val code: String,
)

@Serializable
data class MpSignupResendBody(
    val email: String,
)
