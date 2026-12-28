package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.datastore.PendingFirstVote
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.model.AfterVoteSummary
import ca.directdemocracycanada.android.core.model.ApiBill
import ca.directdemocracycanada.android.core.model.BillDeepDiveResponseData
import ca.directdemocracycanada.android.core.model.BillDetailPayload
import ca.directdemocracycanada.android.core.model.BillJurisdiction
import ca.directdemocracycanada.android.core.model.BillSessionsData
import ca.directdemocracycanada.android.core.model.BillVoteMetadata
import ca.directdemocracycanada.android.core.model.MpBillOpinion
import ca.directdemocracycanada.android.core.model.PersonalSummaryRequest
import ca.directdemocracycanada.android.core.model.PostBillVoteBody
import ca.directdemocracycanada.android.core.model.VoteChoice
import ca.directdemocracycanada.android.core.network.ApiErrorMapper
import ca.directdemocracycanada.android.core.network.ApiException
import ca.directdemocracycanada.android.core.network.BillsApi
import ca.directdemocracycanada.android.core.network.InflightCoalescer
import ca.directdemocracycanada.android.core.network.VotesApi
import ca.directdemocracycanada.android.core.network.runApiCatching
import kotlinx.serialization.builtins.ListSerializer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BillsRepository @Inject constructor(
    private val billsApi: BillsApi,
    private val votesApi: VotesApi,
    private val coalescer: InflightCoalescer,
    private val voteStore: CivicVoteStore,
    private val analytics: AnalyticsTracker,
    private val metadataStore: SessionMetadataStore,
    private val apiCacheStore: ApiCacheStore,
) {
    suspend fun fetchBills(
        page: Int = 1,
        limit: Int = 25,
        search: String? = null,
        status: String? = null,
        type: String? = null,
        category: String? = null,
        parliamentSession: String? = null,
        jurisdiction: BillJurisdiction = BillJurisdiction.FEDERAL,
        forceRefresh: Boolean = false,
    ): Result<List<ApiBill>> = runApiCatching {
        val cleanSearch = search?.trim()?.ifBlank { null }
        val cleanSession = parliamentSession?.trim()?.ifBlank { null }
        val jur = jurisdiction.apiCode
        val key = "GET:/bills:$page:$limit:$cleanSearch:$status:$type:$category:$cleanSession:$jur"
        val load: suspend () -> List<ApiBill> = { coalescer.run(key) {
            val res = billsApi.fetchBills(
                page = page,
                limit = limit,
                search = cleanSearch,
                status = status,
                type = type,
                category = category,
                parliamentSession = cleanSession,
                jurisdiction = jur,
            )
            res.data?.bills.orEmpty()
        } }
        // Searches aren't saved; list pages are, for 10 minutes (bills sync from Parliament once a day).
        if (cleanSearch != null) load()
        else apiCacheStore.cachedOrFetch(key, ListSerializer(ApiBill.serializer()), BILLS_TTL_MS, forceRefresh = forceRefresh, fetch = load)
    }

    suspend fun fetchBillSessions(jurisdiction: BillJurisdiction): Result<BillSessionsData> = runApiCatching {
        val code = jurisdiction.apiCode ?: "federal"
        apiCacheStore.cachedOrFetch("GET:/bills/sessions:$code", BillSessionsData.serializer(), SESSIONS_TTL_MS) {
            coalescer.run("GET:/bills/sessions:$code") {
                billsApi.fetchBillSessions(code).data
                    ?: throw ApiException.ServerError(404, "No sessions available.")
            }
        }
    }

    suspend fun fetchBillDetail(
        externalBillId: String,
        parliamentSession: String? = null,
    ): Result<BillDetailPayload> = runApiCatching {
        val cleanSession = parliamentSession?.trim()?.ifBlank { null }
        val key = "GET:/votes/bill/$externalBillId:$cleanSession"
        coalescer.run(key) {
            val res = billsApi.fetchBillDetail(externalBillId, cleanSession)
            res.data?.bill ?: throw ApiException.ServerError(404, res.error ?: "Bill not found")
        }
    }

    suspend fun fetchBillDeepDive(billId: String): BillDeepDiveResponseData? = runApiCatching {
        val key = "GET:/bills/$billId/deep-dive"
        coalescer.run(key) {
            billsApi.fetchBillDeepDive(billId).data
        }
    }.getOrNull()

    suspend fun fetchMpOpinions(
        billId: String,
        parliamentSession: String? = null,
    ): List<MpBillOpinion> = runApiCatching {
        billsApi.fetchMpBillOpinions(billId, parliamentSession).data?.opinions.orEmpty()
    }.getOrDefault(emptyList())

    suspend fun fetchFollowedBillIds(): Set<String> = runApiCatching {
        billsApi.fetchFollowedBillIds().ids.toSet()
    }.getOrDefault(emptySet())

    suspend fun setFollowBill(billId: String, follow: Boolean) {
        runApiCatching {
            if (follow) billsApi.followBill(billId) else billsApi.unfollowBill(billId)
        }
    }

    suspend fun fetchPersonalSummary(billId: String, consent: Boolean): Result<String> = runApiCatching {
        val res = billsApi.fetchPersonalSummary(billId, PersonalSummaryRequest(consent = consent))
        val text = res.data?.personalSummary?.takeIf { it.isNotBlank() }
            ?: throw ApiException.ServerError(400, res.error ?: "Personal summary unavailable right now.")
        text
    }

    suspend fun fetchAfterVote(billId: String): Result<AfterVoteSummary> = runApiCatching {
        val res = votesApi.fetchAfterVote(billId)
        res.data ?: throw ApiException.ServerError(404, res.error ?: "After-vote summary unavailable.")
    }

    suspend fun setMpVoteAlert(billId: String, enabled: Boolean): Result<Unit> = runApiCatching {
        val res = if (enabled) votesApi.enableMpAlert(billId) else votesApi.disableMpAlert(billId)
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not update MP vote alert.")
        }
    }

    /**
     * Casts a ballot directly to POST /votes (never retried automatically).
     * Parses structured JSON error messages cleanly, updates CivicVoteStore, and emits `vote_cast`.
     */
    suspend fun submitVote(
        externalBillId: String,
        billId: String,
        choice: VoteChoice,
        title: String? = null,
        summary: String? = null,
        introducedDate: String? = null,
        parliamentSession: String? = null,
    ): Result<Unit> = runApiCatching {
        val body = PostBillVoteBody(
            externalBillId = externalBillId,
            parliamentSession = parliamentSession,
            choice = choice.apiValue,
            billMetadata = BillVoteMetadata(
                title = title,
                summary = summary,
                introducedDate = introducedDate,
            ),
        )
        val response = votesApi.submitVote(body)
        if (!response.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(
                response = response,
                fallbackMessage = "Could not record your vote (${response.code()}).",
            )
        }
        voteStore.markLocalVote(
            billId = billId,
            externalBillId = externalBillId,
            choice = choice,
            title = title,
            parliamentSession = parliamentSession,
        )
        voteStore.persistCurrentVotes()
        analytics.track(AnalyticsEvent.VoteCast(choice.apiValue.lowercase()))
    }

    /**
     * A guest tapped a vote. Keep it on the device until they sign in or sign up
     * (the latest tap wins), then [submitHeldVote] sends it. Same idea as iOS
     * `PendingFirstVote` and the web's held votes on /my-mp.
     */
    suspend fun holdGuestVote(
        externalBillId: String,
        billId: String,
        choice: VoteChoice,
        title: String? = null,
        summary: String? = null,
        parliamentSession: String? = null,
    ) = metadataStore.savePendingFirstVote(
        PendingFirstVote(
            billId = billId,
            externalBillId = externalBillId,
            choice = choice.apiValue,
            title = title,
            summary = summary,
            parliamentSession = parliamentSession,
        ),
    )

    /**
     * Sends the held guest vote right after sign-in. Returns null when nothing was held.
     * See [keepHeldVoteAfter] for when the vote is kept for the next sign-in.
     */
    suspend fun submitHeldVote(): Result<Unit>? {
        val held = metadataStore.getPendingFirstVote() ?: return null
        val choice = VoteChoice.fromRaw(held.choice)
        if (choice == null) {
            metadataStore.clearPendingFirstVote()
            return null
        }
        val result = submitVote(
            externalBillId = held.externalBillId,
            billId = held.billId,
            choice = choice,
            title = held.title,
            summary = held.summary,
            parliamentSession = held.parliamentSession,
        )
        if (!keepHeldVoteAfter(result)) metadataStore.clearPendingFirstVote()
        return result
    }
}

/**
 * Keep a held vote only when the network failed, so the next sign-in can send it.
 * Once the server has answered (recorded, already voted, closed, rejected), sending
 * it again can't help, so it is cleared.
 */
internal fun keepHeldVoteAfter(result: Result<Unit>): Boolean =
    result.exceptionOrNull() is ApiException.NetworkError

private const val BILLS_TTL_MS = 10L * 60 * 1000
private const val SESSIONS_TTL_MS = 24L * 60 * 60 * 1000
