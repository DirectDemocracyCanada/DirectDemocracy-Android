package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.model.ApiMp
import ca.directdemocracycanada.android.core.model.MpBillVote
import ca.directdemocracycanada.android.core.model.MpClaimInitiateBody
import ca.directdemocracycanada.android.core.model.MpClaimInitiateResponse
import ca.directdemocracycanada.android.core.model.MpCreateNoticeBody
import ca.directdemocracycanada.android.core.model.MpCreateQuestionBody
import ca.directdemocracycanada.android.core.model.MpInboxThread
import ca.directdemocracycanada.android.core.model.MpNotice
import ca.directdemocracycanada.android.core.model.MpOpenLedger
import ca.directdemocracycanada.android.core.model.MpPlatformData
import ca.directdemocracycanada.android.core.model.MpQuestion
import ca.directdemocracycanada.android.core.network.ApiException
import ca.directdemocracycanada.android.core.network.InflightCoalescer
import ca.directdemocracycanada.android.core.network.MpApi
import ca.directdemocracycanada.android.core.network.runApiCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.builtins.ListSerializer
import javax.inject.Inject
import javax.inject.Singleton

data class MpDeepDetail(
    val profile: ApiMp,
    val votes: List<MpBillVote>,
    val platform: MpPlatformData?,
    val openLedger: MpOpenLedger?,
    val questions: List<MpQuestion>,
    val notices: List<MpNotice>,
)

@Singleton
class MpRepository @Inject constructor(
    private val mpApi: MpApi,
    private val coalescer: InflightCoalescer,
    private val apiCacheStore: ApiCacheStore,
) {
    /**
     * Loads all 343 federal MPs concurrently across 4 pages (limit=100),
     * backed by Room L2 cache for instant subsequent opens.
     */
    suspend fun fetchAllMps(forceRefresh: Boolean = false): Result<List<ApiMp>> = runApiCatching {
        if (!forceRefresh) {
            val cached = apiCacheStore.get(
                key = ALL_MPS_CACHE_KEY,
                serializer = ListSerializer(ApiMp.serializer()),
                maxStaleMillis = ALL_MPS_MAX_STALE_MS,
            )
            if (cached != null && cached.value.size >= 100 && !cached.isStale) {
                return@runApiCatching cached.value
            }
        }
        coalescer.run("GET:/api/mp/all-343") {
            coroutineScope {
                val p1 = async { runApiCatching { mpApi.fetchMps(page = 1, limit = 100).data?.mps.orEmpty() }.getOrDefault(emptyList()) }
                val p2 = async { runApiCatching { mpApi.fetchMps(page = 2, limit = 100).data?.mps.orEmpty() }.getOrDefault(emptyList()) }
                val p3 = async { runApiCatching { mpApi.fetchMps(page = 3, limit = 100).data?.mps.orEmpty() }.getOrDefault(emptyList()) }
                val p4 = async { runApiCatching { mpApi.fetchMps(page = 4, limit = 100).data?.mps.orEmpty() }.getOrDefault(emptyList()) }
                val all = (p1.await() + p2.await() + p3.await() + p4.await())
                    .distinctBy { it.id.ifBlank { it.name } }
                if (all.isNotEmpty()) {
                    apiCacheStore.put(
                        key = ALL_MPS_CACHE_KEY,
                        value = all,
                        serializer = ListSerializer(ApiMp.serializer()),
                        ttlMillis = ALL_MPS_TTL_MS,
                        source = "api/mp",
                    )
                }
                all
            }
        }
    }

    suspend fun fetchMps(
        page: Int = 1,
        limit: Int = 30,
        search: String? = null,
        province: String? = null,
        party: String? = null,
        district: String? = null,
    ): Result<List<ApiMp>> = runApiCatching {
        val cleanSearch = search?.trim()?.ifBlank { null }
        val key = "GET:/api/mp:$page:$limit:$cleanSearch:$province:$party:$district"
        coalescer.run(key) {
            mpApi.fetchMps(page, limit, cleanSearch, province, party, district).data?.mps.orEmpty()
        }
    }

    suspend fun fetchMpDeepDetail(mp: ApiMp): Result<MpDeepDetail> = runApiCatching {
        val slug = mp.profileSlug()
        coroutineScope {
            val profileDeferred = async { runApiCatching { mpApi.fetchMpProfile(slug).data }.getOrNull() ?: mp }
            val votesDeferred = async { runApiCatching { mpApi.fetchMpVotes(slug).data.orEmpty() }.getOrDefault(emptyList()) }
            val platformDeferred = async { runApiCatching { mpApi.fetchMpPlatform(slug).data }.getOrNull() }
            val ledgerDeferred = async {
                if (mp.id.isNotBlank()) runApiCatching { mpApi.fetchMpOpenLedger(mp.id).data }.getOrNull() else null
            }
            val questionsDeferred = async {
                runApiCatching { mpApi.fetchMpQuestions(slug).data?.items.orEmpty() }.getOrDefault(emptyList())
            }
            val noticesDeferred = async {
                runApiCatching { mpApi.fetchMpNotices(slug).data?.items.orEmpty() }.getOrDefault(emptyList())
            }
            MpDeepDetail(
                profile = profileDeferred.await(),
                votes = votesDeferred.await(),
                platform = platformDeferred.await(),
                openLedger = ledgerDeferred.await(),
                questions = questionsDeferred.await(),
                notices = noticesDeferred.await(),
            )
        }
    }

    suspend fun createQuestion(slug: String, title: String, body: String): Result<MpQuestion> = runApiCatching {
        val res = mpApi.createMpQuestion(slug, MpCreateQuestionBody(title.trim(), body.trim()))
        res.data ?: throw ApiException.ServerError(400, res.error ?: "Could not post question.")
    }

    suspend fun upvoteQuestion(questionId: String): Result<Unit> = runApiCatching {
        mpApi.upvoteMpQuestion(questionId)
        Unit
    }

    suspend fun initiateClaim(slug: String, evidenceNote: String?): Result<MpClaimInitiateResponse> = runApiCatching {
        val res = mpApi.initiateMpClaim(slug, MpClaimInitiateBody(evidenceNote = evidenceNote?.trim()?.ifBlank { null }))
        res.data ?: throw ApiException.ServerError(400, res.error ?: "Could not start MP verification claim.")
    }

    suspend fun fetchMpInbox(): Result<List<MpInboxThread>> = runApiCatching {
        mpApi.fetchMpInbox().data?.threads.orEmpty()
    }

    suspend fun postMpNotice(kind: String, title: String?, body: String): Result<MpNotice> = runApiCatching {
        val res = mpApi.createMpNotice(MpCreateNoticeBody(kind = kind, title = title?.trim()?.ifBlank { null }, body = body.trim()))
        res.data ?: throw ApiException.ServerError(400, res.error ?: "Could not publish notice.")
    }

    companion object {
        private const val ALL_MPS_CACHE_KEY = "public:all_mps_343"
        private const val ALL_MPS_TTL_MS = 15L * 60L * 1000L
        private const val ALL_MPS_MAX_STALE_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
