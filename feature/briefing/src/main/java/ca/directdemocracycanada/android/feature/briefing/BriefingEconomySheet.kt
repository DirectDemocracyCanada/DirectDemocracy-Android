package ca.directdemocracycanada.android.feature.briefing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.data.EconomyDashboardData
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.IndicatorSeriesData
import ca.directdemocracycanada.android.core.model.IndicatorSnapshot
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EconomicIndicatorsSheet(
    data: EconomyDashboardData?,
    isLoading: Boolean,
    onSelectIndicator: (IndicatorSnapshot) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Canadian Economy & Pulse", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                    Text("Bank of Canada · StatCan · Political Signals", style = DDTheme.typography.caption, color = colors.textSecondary)
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", color = colors.brandPurple, fontWeight = FontWeight.Bold)
                }
            }

            if (isLoading && data == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.brandPurple)
                }
            } else if (data != null) {
                // Civic Mood + 0-10 Tension Index Gauge
                data.signal?.let { sig ->
                    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("CIVIC MOOD & TENSION INDEX", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                sig.mood?.let { mood ->
                                    DDPillBadge(mood.uppercase(), colors.brandPurple.copy(alpha = 0.14f), colors.brandPurple)
                                }
                            }
                            val tension = (sig.tensionIndex ?: 5.0).coerceIn(0.0, 10.0)
                            val gaugeColor = when {
                                tension >= 7.0 -> colors.red
                                tension >= 4.5 -> colors.streakOrange
                                else -> colors.green
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f / 10", tension),
                                    style = DDTheme.typography.statValue,
                                    color = gaugeColor,
                                )
                                Text(
                                    text = "${sig.totalStories ?: 0} stories · ${sig.totalArticles ?: 0} articles",
                                    style = DDTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (tension / 10.0).toFloat() },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                                color = gaugeColor,
                                trackColor = colors.secondaryBackground,
                            )
                        }
                    }
                }

                // 8 BoC / StatCan Indicator Tiles (2-column grid)
                if (data.indicators.isNotEmpty()) {
                    Text("Live Economic Indicators", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text("Tap any indicator to view its 90-day trend chart", style = DDTheme.typography.caption, color = colors.textSecondary)
                    data.indicators.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { ind ->
                                val deltaText = ind.deltaPercent?.let { dp ->
                                    val sign = if (dp >= 0) "+" else ""
                                    String.format(Locale.US, "%s%.2f%%", sign, dp)
                                }
                                val deltaColor = when (ind.direction?.lowercase()) {
                                    "up" -> colors.green
                                    "down" -> colors.red
                                    else -> colors.textSecondary
                                }
                                DDCard(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(14.dp),
                                    elevation = 0.dp,
                                    onClick = { onSelectIndicator(ind) },
                                ) {
                                    Text(
                                        text = ind.displayLabel.uppercase(),
                                        style = DDTheme.typography.statLabel,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val formatted = if (ind.unit == "%") {
                                        String.format(Locale.US, "%.2f%%", ind.value)
                                    } else {
                                        String.format(Locale.US, "%.3f", ind.value)
                                    }
                                    Text(formatted, style = DDTheme.typography.statValue, color = colors.textPrimary)
                                    if (deltaText != null) {
                                        Text(deltaText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = deltaColor)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // AI Trend Analysis & Forecast
                data.analysis?.let { analysis ->
                    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("AI TREND FORECAST", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                            Text(analysis.headline, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                            Text(analysis.summary, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                            analysis.forecast.take(3).forEach { item ->
                                DDCard(
                                    backgroundColor = colors.secondaryBackground,
                                    contentPadding = PaddingValues(12.dp),
                                    elevation = 0.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = item.timeframe ?: "Near-term",
                                            style = DDTheme.typography.statLabel,
                                            color = colors.textSecondary,
                                        )
                                        DDPillBadge(
                                            text = item.confidence.uppercase(),
                                            backgroundColor = colors.brandPurple.copy(alpha = 0.14f),
                                            contentColor = colors.brandPurple,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.prediction, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }

                // 14-day Topic Heatmap
                val topics = data.topics?.topTopics.orEmpty().take(8)
                if (topics.isNotEmpty()) {
                    val maxMentions = topics.maxOf { it.totalMentions }.coerceAtLeast(1)
                    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("14-DAY TOPIC HEATMAP", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                            topics.forEach { t ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(t.topic, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                        Text("${t.totalMentions} mentions", style = DDTheme.typography.caption, color = colors.textSecondary)
                                    }
                                    LinearProgressIndicator(
                                        progress = { t.totalMentions.toFloat() / maxMentions.toFloat() },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                        color = colors.brandPurple,
                                        trackColor = colors.secondaryBackground,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IndicatorDetailSheet(
    indicator: IndicatorSnapshot,
    series: IndicatorSeriesData?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(indicator.displayLabel, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            indicator.source?.let {
                Text("Source: $it · 90-day historical series", style = DDTheme.typography.caption, color = colors.textSecondary)
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.brandPurple)
                }
            } else {
                val points = series?.points.orEmpty()
                if (points.size >= 2) {
                    val minVal = points.minOf { it.value }
                    val maxVal = points.maxOf { it.value }
                    val span = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0
                    val lineColor = colors.brandPurple
                    val gridColor = colors.borderSubtle

                    DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                        Box(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                                val stepX = size.width / (points.size - 1).coerceAtLeast(1)
                                drawLine(gridColor, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1f)
                                drawLine(gridColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1f)
                                drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1f)

                                val path = Path()
                                points.forEachIndexed { idx, pt ->
                                    val x = idx * stepX
                                    val norm = ((pt.value - minVal) / span).toFloat()
                                    val y = size.height - (norm * size.height)
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path = path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatBriefDate(points.first().date) ?: points.first().date.take(10), style = DDTheme.typography.caption, color = colors.textSecondary)
                            Text(formatBriefDate(points.last().date) ?: points.last().date.take(10), style = DDTheme.typography.caption, color = colors.textSecondary)
                        }
                    }

                    series?.trend?.let { tr ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DDCard(modifier = Modifier.weight(1f), elevation = 0.dp) {
                                Text("90D LOW", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                Text(String.format(Locale.US, "%.2f", minVal), style = DDTheme.typography.statValue, color = colors.textPrimary)
                            }
                            DDCard(modifier = Modifier.weight(1f), elevation = 0.dp) {
                                Text("90D HIGH", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                Text(String.format(Locale.US, "%.2f", maxVal), style = DDTheme.typography.statValue, color = colors.textPrimary)
                            }
                            tr.totalDeltaPercent?.let { pct ->
                                DDCard(modifier = Modifier.weight(1f), elevation = 0.dp) {
                                    Text("CHANGE", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                    val sign = if (pct >= 0) "+" else ""
                                    Text(
                                        String.format(Locale.US, "%s%.1f%%", sign, pct),
                                        style = DDTheme.typography.statValue,
                                        color = if (pct >= 0) colors.green else colors.red,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    DDCard(elevation = 0.dp) {
                        Text("Not enough historical points to render a chart yet.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
