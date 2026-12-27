package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiVoteSponsor(
    val name: String? = null,
    val role: String? = null,
    val photoUrl: String? = null,
)

@Serializable
data class ApiVoteAnalysis(
    val shortSummary: String? = null,
    val aiSummary: String? = null,
    val summary: String? = null,
    val averageCanadian: String? = null,
    val pros: List<String>? = null,
    val cons: List<String>? = null,
    val tags: List<String>? = null,
)

@Serializable
data class ApiVoteStage(
    val date: String? = null,
    val name: String? = null,
    val completed: Boolean? = null,
)

@Serializable
data class ApiVoteProgress(
    val stages: List<ApiVoteStage>? = null,
)

@Serializable
data class ApiVote(
    val id: String = "",
    val uuid: String? = null,
    val externalBillId: String? = null,
    val parliamentSession: String? = null,
    val title: String = "Untitled Vote",
    val billId: String? = null,
    val type: String? = null,
    val status: String? = null,
    val billStatus: String? = null,
    val voted: Boolean? = null,
    val userChoice: String? = null,
    val personalSummary: String? = null,
    val daysLeft: Int? = null,
    val introducedDate: String? = null,
    val legisinfoUrl: String? = null,
    val sponsor: ApiVoteSponsor? = null,
    val analysis: ApiVoteAnalysis? = null,
    val progress: ApiVoteProgress? = null,
    val shortTitle: String? = null,
    @SerialName("category") val topic: String? = null,
    val legisStatus: String? = null,
    val billKind: String? = null,
    val inOrderOfPrecedence: Boolean? = null,
) {
    val voteIdentifier: String get() = externalBillId?.takeIf { it.isNotBlank() } ?: id
    val displayHeadline: String
        get() = shortTitle?.trim()?.takeIf { it.isNotEmpty() && !it.equals(title, ignoreCase = true) } ?: title
    val glanceSummary: String?
        get() = analysis?.shortSummary?.takeIf { it.isNotBlank() }
            ?: analysis?.summary?.takeIf { it.isNotBlank() }
}

@Serializable
data class UpcomingVotesData(
    val votes: List<ApiVote>? = null,
)

@Serializable
data class UserVoteRecord(
    val id: String = "",
    val billId: String = "",
    val choice: String = "",
    val createdAt: String? = null,
    val billTitle: String? = null,
    val externalBillId: String? = null,
    val parliamentSession: String? = null,
    val verified: Boolean? = null,
    val status: String? = null,
    val tags: List<String>? = null,
    val introducedDate: String? = null,
)

@Serializable
data class BillVoteMetadata(
    val title: String? = null,
    val summary: String? = null,
    val introducedDate: String? = null,
    val stages: List<String>? = null,
)

@Serializable
data class PostBillVoteBody(
    val externalBillId: String,
    val parliamentSession: String? = null,
    val choice: String,
    val billMetadata: BillVoteMetadata? = null,
)

enum class VoteChoice(val apiValue: String, val displayLabel: String) {
    YES("YES", "Yes"),
    NO("NO", "No"),
    ABSTAIN("ABSTAIN", "Abstain");

    companion object {
        fun fromRaw(raw: String?): VoteChoice? = when (raw?.trim()?.lowercase()) {
            "yes", "yea", "for" -> YES
            "no", "nay", "against" -> NO
            "abstain" -> ABSTAIN
            else -> null
        }
    }
}
