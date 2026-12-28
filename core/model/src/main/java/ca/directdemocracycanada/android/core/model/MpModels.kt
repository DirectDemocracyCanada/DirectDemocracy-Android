package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.Serializable
import java.text.Normalizer

@Serializable
data class MpProfileStats(
    val participation: String? = null,
    val alignment: String? = null,
    val discipline: String? = null,
    val votedCount: Int? = null,
    val userCount: Int? = null,
)

@Serializable
data class MpProfileDetails(
    val twitter: String? = null,
    val facebook: String? = null,
    val instagram: String? = null,
    val email: String? = null,
    val biography: String? = null,
    val parliamentaryRole: String? = null,
)

@Serializable
data class ApiMp(
    val id: String = "",
    val name: String = "",
    val slug: String? = null,
    val party: String? = null,
    val district: String? = null,
    val province: String? = null,
    val photoUrl: String? = null,
    val score: Double? = null,
    val rating: String? = null,
    val totalVotes: Int? = null,
    val voterCount: Int? = null,
    val email: String? = null,
    val website: String? = null,
    val hasFloorCrossed: Boolean? = null,
    val previousParty: String? = null,
    val stats: MpProfileStats? = null,
    val details: MpProfileDetails? = null,
) {
    val resolvedEmail: String?
        get() = details?.email?.trim()?.takeIf { it.isNotEmpty() }
            ?: email?.trim()?.takeIf { it.isNotEmpty() }

    val isRated: Boolean get() = score != null && (voterCount ?: 0) > 0

    fun profileSlug(): String {
        slug?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        return deriveSlugFromName(name)
    }

    companion object {
        fun deriveSlugFromName(name: String): String {
            val normalized = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            return normalized.lowercase()
                .split(Regex("[^a-z0-9]+"))
                .filter { it.isNotEmpty() }
                .joinToString("-")
        }
    }
}

@Serializable
data class MpListResponse(
    val data: List<ApiMp>? = null,
    val total: Int? = null,
    val page: Int? = null,
    val limit: Int? = null,
) {
    val mps: List<ApiMp> get() = data.orEmpty()
}

@Serializable
data class MpBillVote(
    val billId: String? = null,
    val billTitle: String? = null,
    val mpVote: String? = null,
    val date: String? = null,
    val session: String? = null,
    val parliament: String? = null,
    val districtVoteCount: Int? = null,
    val districtYesPercent: Int? = null,
    val districtNoPercent: Int? = null,
)

@Serializable
data class MpPlatformStance(
    val topic: String = "",
    val summary: String = "",
    val sourceUrl: String? = null,
)

@Serializable
data class MpPlatformData(
    val summary: String? = null,
    val priorities: List<String> = emptyList(),
    val stances: List<MpPlatformStance> = emptyList(),
    val websiteUrl: String? = null,
)

@Serializable
data class MpLedgerExpense(
    val quarter: String = "",
    val category: String = "",
    val amount: Double = 0.0,
)

@Serializable
data class MpOpenLedger(
    val totalExpenses: Double? = null,
    val period: String? = null,
    val expenses: List<MpLedgerExpense> = emptyList(),
    val disclosuresCount: Int? = null,
)

@Serializable
data class MpAuthorSummary(
    val id: String = "",
    val displayName: String? = null,
    val username: String? = null,
)

@Serializable
data class MpQuestion(
    val id: String = "",
    val mpProfileId: String = "",
    val title: String = "",
    val body: String = "",
    val status: String = "OPEN",
    val upvoteCount: Int = 0,
    val answerCount: Int = 0,
    val isFromConstituent: Boolean = false,
    val createdAt: String = "",
    val author: MpAuthorSummary? = null,
)

@Serializable
data class MpQuestionListResponse(
    val items: List<MpQuestion> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class MpCreateQuestionBody(
    val title: String,
    val body: String,
)

@Serializable
data class MpNotice(
    val id: String = "",
    val kind: String = "GENERAL",
    val title: String? = null,
    val body: String = "",
    val link: String? = null,
    val eventStartsAt: String? = null,
    val eventLocation: String? = null,
    val isPinned: Boolean = false,
    val createdAt: String = "",
)

@Serializable
data class MpNoticeListResponse(
    val items: List<MpNotice> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class MpCreateNoticeBody(
    val kind: String = "ANNOUNCEMENT",
    val title: String?,
    val body: String,
)

@Serializable
data class MpClaimInitiateBody(
    val evidenceUrl: String? = null,
    val evidenceNote: String? = null,
)

@Serializable
data class MpClaimInitiateResponse(
    val claimId: String = "",
    val sentToEmail: String = "",
)

@Serializable
data class MpInboxThread(
    val threadUserId: String = "",
    val senderName: String? = null,
    val lastMessage: String? = null,
    val unreadCount: Int = 0,
    val updatedAt: String? = null,
)

@Serializable
data class MpInboxResponse(
    val threads: List<MpInboxThread> = emptyList(),
    val total: Int = 0,
)

object MpPartyPalette {
    fun colorHex(party: String?): Long {
        val p = party?.trim()?.lowercase().orEmpty()
        return when {
            p.contains("liberal") || p == "lpc" -> 0xFFD71920L
            p.contains("conservative") || p == "cpc" -> 0xFF1A4782L
            p.contains("new democratic") || p.contains("ndp") -> 0xFFF37021L
            p.contains("bloc") || p == "bq" -> 0xFF33B2CCL
            p.contains("green") || p == "gpc" -> 0xFF3D9B35L
            else -> 0xFF64748BL
        }
    }

    fun shortCode(party: String?): String {
        val p = party?.trim()?.lowercase().orEmpty()
        return when {
            p.contains("liberal") || p == "lpc" -> "Liberal"
            p.contains("conservative") || p == "cpc" -> "Conservative"
            p.contains("new democratic") || p.contains("ndp") -> "NDP"
            p.contains("bloc") || p == "bq" -> "Bloc Québécois"
            p.contains("green") || p == "gpc" -> "Green"
            else -> party?.takeIf { it.isNotBlank() } ?: "Independent"
        }
    }
}
