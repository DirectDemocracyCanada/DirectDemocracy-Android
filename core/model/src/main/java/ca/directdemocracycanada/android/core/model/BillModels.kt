package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ApiBillStage(
    val name: String? = null,
    val date: String? = null,
    val completed: Boolean? = null,
)

@Serializable
data class BillStatistics(
    val yesVotes: Int? = null,
    val noVotes: Int? = null,
    val abstainVotes: Int? = null,
    val totalVotes: Int? = null,
    val yesCount: Int? = null,
    val noCount: Int? = null,
    val abstainCount: Int? = null,
) {
    val resolvedYes: Int get() = yesVotes ?: yesCount ?: 0
    val resolvedNo: Int get() = noVotes ?: noCount ?: 0
    val resolvedAbstain: Int get() = abstainVotes ?: abstainCount ?: 0
    val resolvedTotal: Int
        get() = (totalVotes?.takeIf { it > 0 }) ?: (resolvedYes + resolvedNo + resolvedAbstain)

    val yesPercentage: Double
        get() = if (resolvedTotal > 0) (resolvedYes.toDouble() / resolvedTotal) * 100.0 else 0.0

    val noPercentage: Double
        get() = if (resolvedTotal > 0) (resolvedNo.toDouble() / resolvedTotal) * 100.0 else 0.0
}

@Serializable
data class ApiBill(
    val id: String = "",
    val externalBillId: String? = null,
    val title: String = "Untitled Bill",
    val description: String? = null,
    val summary: String? = null,
    val status: String? = null,
    val category: String? = null,
    val introducedDate: String? = null,
    val sponsorName: String? = null,
    val sponsorParty: String? = null,
    val parliamentSession: String? = null,
    val tags: List<String>? = null,
    val statistics: BillStatistics? = null,
    val shortTitle: String? = null,
    val shortSummary: String? = null,
    val analysisStatus: String? = null,
    val unverifiedPlaceholder: Boolean? = null,
    val sponsorRole: String? = null,
    val lastStages: List<ApiBillStage>? = null,
    val legisStatus: String? = null,
    val billKind: String? = null,
    val inOrderOfPrecedence: Boolean? = null,
) {
    val billNumber: String get() = externalBillId?.takeIf { it.isNotBlank() } ?: id.take(8)
    val displayStatus: String get() = legisStatus ?: status ?: "In Progress"
    val displayHeadline: String
        get() = shortTitle?.trim()?.takeIf { it.isNotEmpty() && !it.equals(title, ignoreCase = true) } ?: title
    val glanceSummary: String?
        get() = shortSummary?.takeIf { it.isNotBlank() }
            ?: summary?.takeIf { it.isNotBlank() }
            ?: description?.takeIf { it.isNotBlank() }
}

@Serializable
data class BillsListData(
    val bills: List<ApiBill>? = null,
    val total: Int? = null,
    val page: Int? = null,
)

@Serializable
data class BillDetailAnalysis(
    val shortSummary: String? = null,
    val aiSummary: String? = null,
    val summary: String? = null,
    val pros: List<String>? = null,
    val cons: List<String>? = null,
    val tags: List<String>? = null,
    val averageCanadian: String? = null,
)

@Serializable
data class BillDetailSponsor(
    val name: String? = null,
    val role: String? = null,
    val party: String? = null,
    val photoUrl: String? = null,
) {
    /** The API says "Unknown Sponsor" when a legislature names none. */
    val knownName: String?
        get() = name?.trim()?.takeIf { it.isNotEmpty() && !it.equals("Unknown Sponsor", ignoreCase = true) }
}

@Serializable
data class BillDetailStage(
    val name: String = "",
    val completed: Boolean? = null,
)

@Serializable
data class BillDetailProgress(
    val stages: List<BillDetailStage>? = null,
)

@Serializable
data class BillDetailPayload(
    val id: String? = null,
    val uuid: String? = null,
    val externalBillId: String? = null,
    val parliamentSession: String? = null,
    val title: String = "Untitled Bill",
    val shortTitle: String? = null,
    val analysisStatus: String? = null,
    val legisinfoUrl: String? = null,
    val sponsor: BillDetailSponsor? = null,
    val analysis: BillDetailAnalysis? = null,
    val progress: BillDetailProgress? = null,
    val daysLeft: Int? = null,
    val userChoice: String? = null,
    val voted: Boolean? = null,
    val introducedDate: String? = null,
    val personalSummary: String? = null,
    val officialNote: String? = null,
    val statistics: BillStatistics? = null,
    val billStatus: String? = null,
    val statusNote: String? = null,
) {
    /** Why voting is closed: the bill never passed before its session ended. Null while voting is open. */
    val closedNote: String?
        get() = if (billStatus == "INACTIVE") statusNote ?: "Died when the session ended" else null
    val displayHeadline: String
        get() = shortTitle?.trim()?.takeIf { it.isNotEmpty() && !it.equals(title, ignoreCase = true) } ?: title
    val billNumber: String
        get() = externalBillId?.takeIf { it.isNotBlank() } ?: id?.take(8).orEmpty()
}

@Serializable
data class BillDeepDiveSource(
    val url: String = "",
    val label: String = "",
)

@Serializable
data class BillDeepDiveCitation(
    val tag: String = "CLAUSE",
    val text: String = "",
    val source: BillDeepDiveSource? = null,
)

@Serializable
data class BillDeepDiveTurn(
    val side: String = "FOR",
    val topic: String = "",
    val speech: String = "",
    val citations: List<BillDeepDiveCitation> = emptyList(),
)

@Serializable
data class BillDeepDiveQuickCheck(
    val question: String = "",
    val options: Map<String, String> = emptyMap(),
    val correct: String = "A",
    val explain: String = "",
)

@Serializable
data class BillDeepDivePart(
    val name: String = "",
    val inForce: String? = null,
    val points: List<String> = emptyList(),
)

@Serializable
data class BillDeepDiveClaim(
    val who: String = "",
    val claim: String = "",
)

@Serializable
data class BillDeepDiveDispute(
    val title: String = "",
    val question: String = "",
    val whatTheLawSays: String = "",
    val supporters: BillDeepDiveClaim? = null,
    val critics: BillDeepDiveClaim? = null,
    val whereItLanded: String = "",
)

@Serializable
data class BillDeepDiveIfYou(
    val who: String = "",
    val effect: String = "",
)

@Serializable
data class BillDeepDiveActor(
    val who: String = "",
    val position: String = "",
)

@Serializable
data class BillDeepDiveSides(
    @kotlinx.serialization.SerialName("for")
    val forActors: List<BillDeepDiveActor> = emptyList(),
    @kotlinx.serialization.SerialName("against")
    val againstActors: List<BillDeepDiveActor> = emptyList(),
)

@Serializable
data class BillDeepDiveTimelineEvent(
    val date: String = "",
    val event: String = "",
)

@Serializable
data class BillDeepDivePayload(
    val version: Int = 1,
    val statusLine: String? = null,
    val debateLevel: String? = null,
    val debateNote: String? = null,
    val realQuestion: String? = null,
    val plainSummary: String? = null,
    val turns: List<BillDeepDiveTurn> = emptyList(),
    val quickCheck: BillDeepDiveQuickCheck? = null,
    val parts: List<BillDeepDivePart> = emptyList(),
    val disputes: List<BillDeepDiveDispute> = emptyList(),
    val ifYou: List<BillDeepDiveIfYou> = emptyList(),
    val sides: BillDeepDiveSides? = null,
    val timeline: List<BillDeepDiveTimelineEvent> = emptyList(),
    val stillUnknown: List<String> = emptyList(),
    val conflicts: List<String> = emptyList(),
    val sources: List<BillDeepDiveSource> = emptyList(),
)

@Serializable
data class BillDeepDiveResponseData(
    val available: Boolean = false,
    val deepDive: BillDeepDivePayload? = null,
    val generatedAt: String? = null,
)

@Serializable
data class BillDetailWrapper(
    val bill: BillDetailPayload? = null,
)

@Serializable
data class MpBillOpinionDistrict(
    val name: String? = null,
    val province: String? = null,
)

@Serializable
data class MpBillOpinionProfile(
    val id: String? = null,
    val name: String = "MP",
    val party: String? = null,
    val photoUrl: String? = null,
    val openParliamentSlug: String? = null,
    val district: MpBillOpinionDistrict? = null,
) {
    val districtDisplay: String?
        get() = district?.let { d ->
            val n = d.name?.takeIf { it.isNotBlank() } ?: return@let null
            val p = d.province?.takeIf { it.isNotBlank() }
            if (p != null) "$n, $p" else n
        }
}

@Serializable
data class MpBillOpinion(
    val id: String = "",
    val position: String = "NEUTRAL",
    val body: String = "",
    val mpProfile: MpBillOpinionProfile = MpBillOpinionProfile(),
)

@Serializable
data class MpBillOpinionsData(
    val opinions: List<MpBillOpinion>? = null,
)

@Serializable
data class BillSessionInfo(
    val session: String = "",
    val live: Boolean = false,
    val start: String? = null,
    val end: String? = null,
    val billCount: Int = 0,
    val backfilledAt: String? = null,
)

@Serializable
data class BillSessionsData(
    val jurisdiction: String = "federal",
    val live: String = "",
    val sessions: List<BillSessionInfo> = emptyList(),
)

@Serializable
data class FollowedBillIdsResponse(
    val ids: List<String> = emptyList(),
)

@Serializable
data class PersonalSummaryRequest(
    val consent: Boolean = true,
)

@Serializable
data class PersonalSummaryData(
    val personalSummary: String = "",
    val billId: String? = null,
    val externalBillId: String? = null,
)

@Serializable
data class AfterVoteBill(
    val id: String = "",
    val externalBillId: String = "",
    val title: String = "",
)

@Serializable
data class AfterVoteArea(
    val name: String? = null,
    val total: Int = 0,
    val yesPercent: Int = 0,
    val noPercent: Int = 0,
    val shown: Boolean = false,
)

@Serializable
data class AfterVoteMP(
    val name: String = "",
    val slug: String? = null,
    val party: String? = null,
    val photoUrl: String? = null,
    val vote: String? = null,
    val votedOn: String? = null,
) {
    val firstName: String get() = name.trim().substringBefore(" ").ifBlank { name }
}

@Serializable
data class AfterVoteAgreement(
    val agree: Int = 0,
    val total: Int = 0,
)

@Serializable
data class AfterVoteHouse(
    val date: String? = null,
    val yeas: Int? = null,
    val nays: Int? = null,
)

@Serializable
data class AfterVoteMore(
    val youAndMp: AfterVoteAgreement? = null,
    val national: AfterVoteArea? = null,
    val house: AfterVoteHouse? = null,
)

@Serializable
data class AfterVoteSummary(
    val bill: AfterVoteBill = AfterVoteBill(),
    val you: String? = null,
    val area: AfterVoteArea? = null,
    val mp: AfterVoteMP? = null,
    val alertOn: Boolean = false,
    val more: AfterVoteMore = AfterVoteMore(),
)
