package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.model.ApiInitiative
import ca.directdemocracycanada.android.core.model.BillDistrictSentiment
import ca.directdemocracycanada.android.core.model.DistrictMapDataEntry
import ca.directdemocracycanada.android.core.model.GlobalSearchResults
import ca.directdemocracycanada.android.core.model.InitiativeSubmitBody
import ca.directdemocracycanada.android.core.model.InitiativeVoteBody
import ca.directdemocracycanada.android.core.model.PollSubmitRequest
import ca.directdemocracycanada.android.core.model.PollTopic
import ca.directdemocracycanada.android.core.model.PollTopicTallies
import ca.directdemocracycanada.android.core.model.PollTopicVoteSubmitRequest
import ca.directdemocracycanada.android.core.network.ApiErrorMapper
import ca.directdemocracycanada.android.core.network.InflightCoalescer
import ca.directdemocracycanada.android.core.network.PollsApi
import ca.directdemocracycanada.android.core.network.runApiCatching
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PollsRepository @Inject constructor(
    private val pollsApi: PollsApi,
    private val coalescer: InflightCoalescer,
    private val analytics: AnalyticsTracker,
) {
    suspend fun fetchTopics(): Result<List<PollTopic>> = runApiCatching {
        coalescer.run("GET:/polls/topics") {
            pollsApi.fetchPollTopics().data?.topics.orEmpty()
        }
    }

    suspend fun submitTopicVote(topicId: String, choice: String): Result<PollTopicTallies> = runApiCatching {
        val normalized = choice.uppercase()
        val res = pollsApi.submitPollTopicVote(topicId, PollTopicVoteSubmitRequest(normalized))
        analytics.track(AnalyticsEvent.PollAnswered(normalized.lowercase()))
        res.data?.tallies ?: PollTopicTallies()
    }

    suspend fun fetchIssueRatings(): Result<Map<String, Int>> = runApiCatching {
        pollsApi.fetchPollHistory().data.orEmpty().mapValues { (_, entry) -> entry.value.coerceIn(0, 100) }
    }

    suspend fun submitIssueRatings(ratings: Map<String, Int>): Result<Unit> = runApiCatching {
        val cleaned = ratings.mapKeys { it.key.trim().lowercase() }
            .filterKeys { it.isNotEmpty() }
            .mapValues { it.value.coerceIn(0, 100) }
        val res = pollsApi.submitIssueRatings(PollSubmitRequest(cleaned))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not save your riding pulse ratings.")
        }
    }

    suspend fun fetchInitiatives(): Result<List<ApiInitiative>> = runApiCatching {
        coalescer.run("GET:/initiatives") {
            pollsApi.fetchInitiatives().data?.initiatives.orEmpty()
        }
    }

    suspend fun createInitiative(title: String, description: String, category: String?): Result<Unit> = runApiCatching {
        val res = pollsApi.createInitiative(
            InitiativeSubmitBody(title = title.trim(), description = description.trim(), category = category?.takeIf { it.isNotBlank() }),
        )
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not create initiative.")
        }
    }

    suspend fun voteInitiative(id: String, choice: String): Result<Unit> = runApiCatching {
        val res = pollsApi.voteInitiative(id, InitiativeVoteBody(choice.uppercase()))
        if (!res.isSuccessful) {
            throw ApiErrorMapper.fromFailedResponse(res, "Could not record vote.")
        }
    }

    suspend fun globalSearch(query: String): Result<GlobalSearchResults> = runApiCatching {
        val clean = query.trim()
        if (clean.length < 2) return@runApiCatching GlobalSearchResults()
        pollsApi.globalSearch(clean).data ?: GlobalSearchResults()
    }

    suspend fun fetchDistrictsMapData(): Result<Map<String, DistrictMapDataEntry>> = runApiCatching {
        coalescer.run("GET:/districts/map-data") {
            pollsApi.fetchDistrictsMapData().data.orEmpty()
        }
    }

    suspend fun fetchPollMapData(issue: String): Result<Map<String, Int>> = runApiCatching {
        coalescer.run("GET:/polls/map-data:$issue") {
            pollsApi.fetchPollMapData(issue).data.orEmpty()
        }
    }

    suspend fun fetchBillSentimentMap(billId: String): Result<Map<String, BillDistrictSentiment>> = runApiCatching {
        coalescer.run("GET:/bills/$billId/sentiment") {
            pollsApi.fetchBillSentimentMap(billId).data?.districts.orEmpty()
        }
    }
}
