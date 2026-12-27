package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PollTopicTallies(
    @SerialName("for") val forCount: Int = 0,
    val against: Int = 0,
    val skip: Int = 0,
    val verifiedFor: Int? = null,
    val verifiedAgainst: Int? = null,
    val verifiedSkip: Int? = null,
) {
    val total: Int get() = forCount + against + skip
}

@Serializable
data class PollTopicAuthor(
    val id: String = "",
    val name: String = "",
)

@Serializable
data class PollTopic(
    val id: String = "",
    val question: String = "",
    val context: String? = null,
    val category: String = "",
    val source: String = "",
    val status: String = "ACTIVE",
    val publishedAt: String? = null,
    val closesAt: String? = null,
    val author: PollTopicAuthor? = null,
    val tallies: PollTopicTallies = PollTopicTallies(),
    val totalVotes: Int = 0,
    val userVote: String? = null,
)

@Serializable
data class PollTopicsListEnvelope(
    val topics: List<PollTopic> = emptyList(),
)

@Serializable
data class PollTopicVoteSubmitRequest(
    val choice: String,
)

@Serializable
data class PollTopicVoteResponseData(
    val topicId: String = "",
    val choice: String = "",
    val tallies: PollTopicTallies = PollTopicTallies(),
)

@Serializable
data class PollHistoryEntry(
    val value: Int = 50,
    val updatedAt: String? = null,
)

@Serializable
data class PollSubmitRequest(
    val responses: Map<String, Int>,
)

@Serializable
data class InitiativeAuthorStub(
    val displayName: String? = null,
)

@Serializable
data class InitiativeVoteCountWrapper(
    val votes: Int? = null,
)

@Serializable
data class ApiInitiative(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String? = null,
    val scope: String? = null,
    val status: String? = null,
    val createdAt: String? = null,
    val author: InitiativeAuthorStub? = null,
    val userVote: String? = null,
    @SerialName("_count") val count: InitiativeVoteCountWrapper? = null,
) {
    val voteCount: Int get() = count?.votes ?: 0
}

@Serializable
data class InitiativesListData(
    val initiatives: List<ApiInitiative> = emptyList(),
)

@Serializable
data class InitiativeSubmitBody(
    val title: String,
    val description: String,
    val category: String? = null,
    val scope: String = "national",
)

@Serializable
data class InitiativeVoteBody(
    val choice: String,
)

@Serializable
data class GlobalSearchBillHit(
    val id: String = "",
    val externalBillId: String = "",
    val title: String = "",
    val status: String = "",
)

@Serializable
data class GlobalSearchMpHit(
    val id: String = "",
    val name: String = "",
    val party: String? = null,
    val district: String? = null,
)

@Serializable
data class GlobalSearchDistrictHit(
    val id: String = "",
    val name: String = "",
    val province: String? = null,
)

@Serializable
data class GlobalSearchPollHit(
    val id: String = "",
    val question: String = "",
    val category: String? = null,
)

@Serializable
data class GlobalSearchResults(
    val bills: List<GlobalSearchBillHit> = emptyList(),
    val mps: List<GlobalSearchMpHit> = emptyList(),
    val districts: List<GlobalSearchDistrictHit> = emptyList(),
    val polls: List<GlobalSearchPollHit> = emptyList(),
) {
    val isEmpty: Boolean
        get() = bills.isEmpty() && mps.isEmpty() && districts.isEmpty() && polls.isEmpty()
}

@Serializable
data class DistrictMapDataEntry(
    val party: String? = null,
    val mp: String? = null,
    val participation: Int? = null,
    val users: Int? = null,
    val votes: Int? = null,
    val photoUrl: String? = null,
    val topIssues: List<String> = emptyList(),
)

@Serializable
data class PollMapDataEnvelope(
    val success: Boolean = false,
    val data: Map<String, Int>? = null,
    val issue: String? = null,
)

@Serializable
data class BillDistrictSentiment(
    val yes: Int = 0,
    val no: Int = 0,
    val total: Int = 0,
    val percentage: Int? = null,
)

@Serializable
data class BillSentimentPayload(
    val billId: String = "",
    val districts: Map<String, BillDistrictSentiment>? = null,
)
