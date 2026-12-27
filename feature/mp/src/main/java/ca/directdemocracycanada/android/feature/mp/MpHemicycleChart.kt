package ca.directdemocracycanada.android.feature.mp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDLedgerDivider
import ca.directdemocracycanada.android.core.designsystem.DDLedgerGroupCard
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Port of iOS MPHemicycleChart + MPPartyKeyRow (MPHemicycle.swift):
 * Half-circle of seats with big centered total tucked inside the bottom arch,
 * followed by hairline-divided party key rows inside a shared DDLedgerGroupCard.
 */
@Composable
internal fun MpHemicycleCard(
    partySeats: List<PartySeatCount>,
    totalSeats: Int,
    onPartyTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val seatColors = remember(partySeats) {
        buildList {
            partySeats.forEach { entry ->
                val c = Color(entry.colorHex)
                repeat(entry.count) { add(c) }
            }
        }
    }

    DDLedgerGroupCard(modifier = modifier) {
        if (seatColors.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 14.dp)
                    .aspectRatio(2f),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val total = seatColors.size
                    val rows = sqrt(total / 6.0).roundToInt().coerceIn(1, 10)
                    val innerRFrac = 0.40
                    val radius = size.width / 2.0
                    val rowGap = radius * (1.0 - innerRFrac) / (rows - 1).coerceAtLeast(1)
                    val dotRadius = (minOf(rowGap * 0.78, radius * 0.06) / 2.0).toFloat()

                    val radiiFrac = (0 until rows).map { i ->
                        if (rows == 1) 1.0 else innerRFrac + (1.0 - innerRFrac) * i / (rows - 1)
                    }
                    val sumR = radiiFrac.sum()
                    val perRow = radiiFrac.map { floor(total * it / sumR).toInt() }.toMutableList()
                    var remainder = total - perRow.sum()
                    var rIdx = rows - 1
                    while (remainder > 0) {
                        perRow[rIdx]++
                        remainder--
                        rIdx = if (rIdx == 0) rows - 1 else rIdx - 1
                    }

                    data class SeatPt(val angle: Double, val row: Int, val x: Float, val y: Float)
                    val pts = ArrayList<SeatPt>(total)
                    for (row in 0 until rows) {
                        val count = perRow[row]
                        if (count <= 0) continue
                        val r = radiiFrac[row]
                        for (j in 0 until count) {
                            val angle = if (count == 1) PI / 2.0 else PI * (1.0 - j.toDouble() / (count - 1))
                            val x = (0.5 + 0.5 * r * cos(angle)) * size.width
                            val y = size.height - (r * sin(angle)) * radius - dotRadius
                            pts.add(SeatPt(angle, row, x.toFloat(), y.toFloat()))
                        }
                    }
                    pts.sortWith(compareByDescending<SeatPt> { it.angle }.thenBy { it.row })
                    pts.forEachIndexed { idx, pt ->
                        drawCircle(
                            color = seatColors.getOrElse(idx) { Color.Gray },
                            radius = dotRadius,
                            center = Offset(pt.x, pt.y),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$totalSeats",
                        fontSize = 28.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "MPs",
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        partySeats.forEach { seat ->
            DDLedgerDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPartyTap(seat.party) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(seat.colorHex)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = seat.party,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (seat.ratedCount == 0) "None rated yet"
                        else "${seat.ratedCount} rated by constituents",
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                    )
                }
                Text(
                    text = "${seat.count}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Filter by ${seat.party}",
                    tint = colors.slate400,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
