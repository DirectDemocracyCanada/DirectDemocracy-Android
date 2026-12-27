package ca.directdemocracycanada.android.core.model

import kotlinx.serialization.Serializable

@Serializable
data class BriefingStory(
    val title: String = "",
    val source: String = "",
    val url: String = "",
    val snippet: String = "",
)

@Serializable
data class BriefingStructured(
    val tldr: String = "",
    val takeaways: List<String> = emptyList(),
    val watchThis: String = "",
)

@Serializable
data class DailyBriefingData(
    val headline: String? = null,
    val summary: String? = null,
    val structured: BriefingStructured? = null,
    val stories: List<BriefingStory>? = null,
)

@Serializable
data class IntelIndicator(
    val key: String = "",
    val label: String = "",
    val value: Double = 0.0,
    val unit: String? = null,
    val date: String? = null,
    val source: String? = null,
) {
    val shortLabel: String
        get() = when (key.uppercase()) {
            "FXCADUSD" -> "CAD/USD"
            "STATIC_ATABLE_V39079" -> "Policy rate"
            "BD.CDN.5YR.DQ.YLD" -> "5-yr bond"
            "STATCAN-UNEMPLOYMENT" -> "Unemployment"
            else -> label
        }

    val formattedValue: String
        get() = if (unit == "%") {
            String.format(java.util.Locale.US, "%.2f%%", value)
        } else {
            String.format(java.util.Locale.US, "%.4f", value)
        }
}

@Serializable
data class IntelEconomicSnapshot(
    val asOf: String? = null,
    val indicators: List<IntelIndicator> = emptyList(),
)

@Serializable
data class IntelDigestStory(
    val storyId: String = "",
    val title: String = "",
    val summary: String = "",
    val importance: Double = 0.0,
    val category: String = "",
    val impactLevel: String? = null,
    val impactSummary: String? = null,
    val canadaRelevance: String? = null,
    val sourceCount: Int = 0,
    val topics: List<String> = emptyList(),
    val mood: String? = null,
)

@Serializable
data class IntelDigestSection(
    val id: String = "",
    val label: String = "",
    val emoji: String = "",
    val insight: String? = null,
    val watchThis: String? = null,
    val stories: List<IntelDigestStory> = emptyList(),
)

@Serializable
data class IntelDigest(
    val id: String = "",
    val date: String = "",
    val headline: String = "",
    val tldr: String = "",
    val takeaways: List<String> = emptyList(),
    val watchThis: String? = null,
    val mood: String? = null,
    val sections: List<IntelDigestSection> = emptyList(),
    val articleCount: Int = 0,
    val sourceCount: Int = 0,
    val storyCount: Int = 0,
    val economicSnapshot: IntelEconomicSnapshot? = null,
)

@Serializable
data class BriefingArchiveItem(
    val id: String = "",
    val date: String = "",
    val headline: String = "",
    val tldr: String? = null,
    val mood: String? = null,
    val storyCount: Int = 0,
    val sourceCount: Int = 0,
) {
    val isoDateOnly: String
        get() = date.trim().take(10)
}

@Serializable
data class BriefingArchiveEnvelope(
    val briefings: List<BriefingArchiveItem> = emptyList(),
)

@Serializable
data class BriefingFeedbackData(
    val rating: Int = 0,
    val comment: String? = null,
    val type: String? = null,
)

@Serializable
data class BriefingFeedbackBody(
    val rating: Int,
    val comment: String? = null,
    val type: String = "daily",
)

@Serializable
data class IndicatorSnapshot(
    val id: String = "",
    val indicatorKey: String = "",
    val date: String = "",
    val value: Double = 0.0,
    val unit: String? = null,
    val source: String? = null,
    val previousValue: Double? = null,
    val delta: Double? = null,
    val deltaPercent: Double? = null,
    val direction: String? = null,
    val ma7: Double? = null,
    val ma30: Double? = null,
) {
    val displayLabel: String
        get() = when (indicatorKey.uppercase()) {
            "FXCADUSD" -> "CAD / USD"
            "STATIC_ATABLE_V39079" -> "BoC Policy Rate"
            "BD.CDN.5YR.DQ.YLD" -> "5-Year Bond Yield"
            "BD.CDN.10YR.DQ.YLD" -> "10-Year Bond Yield"
            "STATCAN-UNEMPLOYMENT" -> "Unemployment"
            "STATCAN-CPI" -> "Inflation (CPI)"
            "STATCAN-GDP" -> "Real GDP Growth"
            "STATCAN-HOUSING" -> "Housing Starts"
            else -> indicatorKey.replace("_", " ").replace("-", " ")
        }
}

@Serializable
data class PoliticalSignal(
    val date: String = "",
    val mood: String? = null,
    val sentimentScore: Double? = null,
    val tensionIndex: Double? = null,
    val topTopics: List<String> = emptyList(),
    val totalArticles: Int? = null,
    val totalStories: Int? = null,
    val highImpactCount: Int? = null,
)

@Serializable
data class IndicatorPoint(
    val date: String = "",
    val value: Double = 0.0,
    val delta: Double? = null,
    val deltaPercent: Double? = null,
    val direction: String? = null,
)

@Serializable
data class IndicatorTrend(
    val startValue: Double? = null,
    val endValue: Double? = null,
    val totalDelta: Double? = null,
    val totalDeltaPercent: Double? = null,
    val direction: String? = null,
    val dataPoints: Int? = null,
)

@Serializable
data class IndicatorSeriesData(
    val key: String = "",
    val points: List<IndicatorPoint> = emptyList(),
    val trend: IndicatorTrend? = null,
)

@Serializable
data class TopicHeatItem(
    val topic: String = "",
    val totalMentions: Int = 0,
    val avgPerDay: Double = 0.0,
)

@Serializable
data class TopicsPeriod(
    val from: String = "",
    val days: Int = 14,
)

@Serializable
data class TopicsHeatmapResponse(
    val period: TopicsPeriod = TopicsPeriod(),
    val daily: List<PoliticalSignal> = emptyList(),
    val topTopics: List<TopicHeatItem> = emptyList(),
)

@Serializable
data class TrendCorrelation(
    val observation: String = "",
    val evidence: String = "",
    val significance: String? = null,
)

@Serializable
data class TrendForecast(
    val prediction: String = "",
    val confidence: String = "medium",
    val timeframe: String? = null,
    val basis: String? = null,
)

@Serializable
data class TrendAnalysis(
    val id: String = "",
    val periodStart: String = "",
    val periodEnd: String = "",
    val periodType: String = "",
    val headline: String = "",
    val summary: String = "",
    val avgMoodScore: Double? = null,
    val moodTrend: String? = null,
    val correlations: List<TrendCorrelation> = emptyList(),
    val forecast: List<TrendForecast> = emptyList(),
    val generatedAt: String = "",
)

@Serializable
data class FinanceSnapshotData(
    val revenue: Double = 0.0,
    val expense: Double = 0.0,
    val balance: Double = 0.0,
    val year: String = "",
    val trend: Double = 0.0,
    val lastUpdated: String = "",
)

@Serializable
data class SankeyNode(
    val id: String = "",
    val name: String = "",
    val color: String? = null,
)

@Serializable
data class SankeyLink(
    val source: String = "",
    val target: String = "",
    val value: Double = 0.0,
)

@Serializable
data class SankeyBudgetFlow(
    val nodes: List<SankeyNode> = emptyList(),
    val links: List<SankeyLink> = emptyList(),
)

@Serializable
data class FiscalRelatedLink(
    val text: String = "",
    val type: String = "",
    val id: String = "",
)

@Serializable
data class FiscalAiAnalysis(
    val summary: String = "",
    val impact: List<String> = emptyList(),
    val recommendations: List<String> = emptyList(),
    val links: List<FiscalRelatedLink> = emptyList(),
)
