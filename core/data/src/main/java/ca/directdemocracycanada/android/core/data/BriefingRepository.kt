package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.model.BriefingArchiveItem
import ca.directdemocracycanada.android.core.model.BriefingFeedbackBody
import ca.directdemocracycanada.android.core.model.BriefingFeedbackData
import ca.directdemocracycanada.android.core.model.DailyBriefingData
import ca.directdemocracycanada.android.core.model.FinanceSnapshotData
import ca.directdemocracycanada.android.core.model.FiscalAiAnalysis
import ca.directdemocracycanada.android.core.model.IndicatorSeriesData
import ca.directdemocracycanada.android.core.model.IndicatorSnapshot
import ca.directdemocracycanada.android.core.model.IntelDigest
import ca.directdemocracycanada.android.core.model.PoliticalSignal
import ca.directdemocracycanada.android.core.model.SankeyBudgetFlow
import ca.directdemocracycanada.android.core.model.TopicsHeatmapResponse
import ca.directdemocracycanada.android.core.model.TrendAnalysis
import ca.directdemocracycanada.android.core.network.ApiException
import ca.directdemocracycanada.android.core.network.BriefingApi
import ca.directdemocracycanada.android.core.network.InflightCoalescer
import ca.directdemocracycanada.android.core.network.runApiCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

data class BriefingBundle(
    val daily: DailyBriefingData?,
    val intel: IntelDigest?,
)

data class EconomyDashboardData(
    val indicators: List<IndicatorSnapshot>,
    val signal: PoliticalSignal?,
    val topics: TopicsHeatmapResponse?,
    val analysis: TrendAnalysis?,
)

data class FederalFinanceDashboardData(
    val finance: FinanceSnapshotData?,
    val budgetFlow: SankeyBudgetFlow?,
    val aiAnalysis: FiscalAiAnalysis?,
)

@Singleton
class BriefingRepository @Inject constructor(
    private val briefingApi: BriefingApi,
    private val coalescer: InflightCoalescer,
) {
    suspend fun fetchTodayBundle(): Result<BriefingBundle> = runApiCatching {
        coroutineScope {
            val dailyDeferred = async {
                runApiCatching {
                    coalescer.run("GET:/briefing/today") { briefingApi.fetchBriefingToday().data }
                }.getOrNull()
            }
            val intelDeferred = async {
                runApiCatching {
                    coalescer.run("GET:/briefing/intel") { briefingApi.fetchIntelDigest().data }
                }.getOrNull()
            }
            val daily = dailyDeferred.await()
            val intel = intelDeferred.await()
            if (daily == null && intel == null) {
                throw IllegalStateException("Today's briefing is not available yet.")
            }
            BriefingBundle(daily = daily, intel = intel)
        }
    }

    suspend fun fetchPersonalBrief(): Result<DailyBriefingData> = runApiCatching {
        val res = briefingApi.fetchBriefingPersonal()
        res.data ?: throw ApiException.ServerError(403, res.error ?: "Personalized briefing unavailable.")
    }

    suspend fun fetchArchive(limit: Int = 20): Result<List<BriefingArchiveItem>> = runApiCatching {
        briefingApi.fetchBriefingArchive(limit = limit).data.orEmpty()
    }

    suspend fun fetchByDate(date: String): Result<IntelDigest> = runApiCatching {
        val cleanDate = date.trim().take(10)
        briefingApi.fetchBriefingByDate(cleanDate).data
            ?: throw ApiException.ServerError(404, "Briefing not found for $cleanDate")
    }

    suspend fun fetchFeedback(type: String = "daily"): BriefingFeedbackData? = runApiCatching {
        briefingApi.fetchBriefingFeedback(type).data
    }.getOrNull()

    suspend fun submitFeedback(rating: Int, comment: String?, type: String = "daily"): Result<BriefingFeedbackData> =
        runApiCatching {
            val res = briefingApi.submitBriefingFeedback(BriefingFeedbackBody(rating, comment?.trim()?.ifBlank { null }, type))
            res.data ?: BriefingFeedbackData(rating = rating, comment = comment, type = type)
        }

    suspend fun fetchEconomyDashboard(): Result<EconomyDashboardData> = runApiCatching {
        coroutineScope {
            val indDeferred = async { runApiCatching { briefingApi.fetchIndicatorsSnapshot().data.orEmpty() }.getOrDefault(emptyList()) }
            val sigDeferred = async { runApiCatching { briefingApi.fetchTodaySignal().data }.getOrNull() }
            val topDeferred = async { runApiCatching { briefingApi.fetchTopicHeatmap(14).data }.getOrNull() }
            val anaDeferred = async { runApiCatching { briefingApi.fetchLatestTrendAnalysis().data }.getOrNull() }
            EconomyDashboardData(
                indicators = indDeferred.await(),
                signal = sigDeferred.await(),
                topics = topDeferred.await(),
                analysis = anaDeferred.await(),
            )
        }
    }

    suspend fun fetchIndicatorSeries(key: String, days: Int = 90): Result<IndicatorSeriesData> = runApiCatching {
        briefingApi.fetchIndicatorSeries(key, days).data
            ?: throw ApiException.ServerError(404, "Series unavailable")
    }

    suspend fun fetchFederalFinanceDashboard(): Result<FederalFinanceDashboardData> = runApiCatching {
        coroutineScope {
            val finDeferred = async { runApiCatching { briefingApi.fetchFederalFinanceSnapshot().data }.getOrNull() }
            val flowDeferred = async { runApiCatching { briefingApi.fetchFederalBudgetFlow().data }.getOrNull() }
            val aiDeferred = async { runApiCatching { briefingApi.fetchFiscalAiAnalysis().data }.getOrNull() }
            FederalFinanceDashboardData(
                finance = finDeferred.await(),
                budgetFlow = flowDeferred.await(),
                aiAnalysis = aiDeferred.await(),
            )
        }
    }
}
