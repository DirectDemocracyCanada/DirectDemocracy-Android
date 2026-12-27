package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.model.ApiVote
import ca.directdemocracycanada.android.core.model.BillJurisdiction
import ca.directdemocracycanada.android.core.model.DailyActionPayload
import ca.directdemocracycanada.android.core.model.IntelDigest
import ca.directdemocracycanada.android.core.model.StreakPayload
import ca.directdemocracycanada.android.core.network.BriefingApi
import ca.directdemocracycanada.android.core.network.InflightCoalescer
import ca.directdemocracycanada.android.core.network.UserCivicApi
import ca.directdemocracycanada.android.core.network.VotesApi
import ca.directdemocracycanada.android.core.network.runApiCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

data class HomeBootstrapData(
    val streak: StreakPayload?,
    val dailyAction: DailyActionPayload?,
    val upcomingVotes: List<ApiVote>,
    val provincialUpcomingVotes: List<ApiVote> = emptyList(),
    val intelDigest: IntelDigest? = null,
)

@Singleton
class HomeRepository @Inject constructor(
    private val userCivicApi: UserCivicApi,
    private val votesApi: VotesApi,
    private val briefingApi: BriefingApi,
    private val coalescer: InflightCoalescer,
    private val voteStore: CivicVoteStore,
    private val analytics: AnalyticsTracker,
) {
    suspend fun fetchUpcomingVotes(jurisdiction: BillJurisdiction = BillJurisdiction.FEDERAL): Result<List<ApiVote>> =
        runApiCatching {
            val code = jurisdiction.apiCode
            coalescer.run("GET:/votes/upcoming:${code ?: "federal"}") {
                votesApi.fetchUpcomingVotes(code).data?.votes.orEmpty()
            }
        }

    suspend fun fetchStreak(): Result<StreakPayload?> = runApiCatching {
        userCivicApi.fetchStreak().data
    }

    suspend fun fetchDailyAction(): Result<DailyActionPayload?> = runApiCatching {
        val action = userCivicApi.fetchDailyAction().data?.action
        if (action != null && action.type == "bill" && !action.billId.isNullOrBlank()) {
            if (voteStore.hasVoted(action.billId)) {
                analytics.track(
                    AnalyticsEvent.RecommendedAlreadyVotedShown(
                        billId = action.billId!!,
                        surface = "home_daily_action",
                    ),
                )
                return@runApiCatching null
            }
        }
        action
    }

    suspend fun fetchIntelQuietly(): IntelDigest? =
        runApiCatching {
            coalescer.run("GET:/briefing/intel") { briefingApi.fetchIntelDigest().data }
        }.getOrNull()

    /**
     * Fetches Home bootstrap feeds concurrently (federal + user's synced province + intel digest + streak/daily action).
     */
    suspend fun bootstrap(
        isAuthenticated: Boolean,
        province: String? = null,
        postalCode: String? = null,
    ): HomeBootstrapData = coroutineScope {
        val provincialJurisdiction = BillJurisdiction.provinceLegislature(province, postalCode)
        val federalDeferred = async { fetchUpcomingVotes(BillJurisdiction.FEDERAL).getOrDefault(emptyList()) }
        val provincialDeferred = async {
            if (provincialJurisdiction != null) {
                fetchUpcomingVotes(provincialJurisdiction).getOrDefault(emptyList())
            } else {
                emptyList()
            }
        }
        val intelDeferred = async { fetchIntelQuietly() }

        if (!isAuthenticated) {
            return@coroutineScope HomeBootstrapData(
                streak = null,
                dailyAction = null,
                upcomingVotes = federalDeferred.await(),
                provincialUpcomingVotes = provincialDeferred.await(),
                intelDigest = intelDeferred.await(),
            )
        }
        val streakDeferred = async { fetchStreak().getOrNull() }
        val dailyActionDeferred = async { fetchDailyAction().getOrNull() }
        HomeBootstrapData(
            streak = streakDeferred.await(),
            dailyAction = dailyActionDeferred.await(),
            upcomingVotes = federalDeferred.await(),
            provincialUpcomingVotes = provincialDeferred.await(),
            intelDigest = intelDeferred.await(),
        )
    }
}
