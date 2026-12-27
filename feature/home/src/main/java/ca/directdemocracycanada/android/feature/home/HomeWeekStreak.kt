package ca.directdemocracycanada.android.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.StreakPayload
import java.util.Calendar

private enum class StreakDayState { DONE, TODAY, OTHER }

/**
 * Port of iOS HomeWeekStreak (HomeWeekStreak.swift):
 * Left: "X-day streak" + calm invitational status; Right: Mon–Sun circular day dots.
 */
@Composable
internal fun HomeWeekStreakRow(
    streak: StreakPayload,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val statusText = remember(streak) {
        val base = when {
            streak.actedToday -> "Done for today"
            streak.currentStreak == 0 -> "Start when ready"
            else -> "One act when ready"
        }
        if (streak.streakFreezesAvailable > 0) "$base · ${streak.streakFreezesAvailable} freeze" else base
    }
    val weekDays = remember(streak.currentStreak, streak.actedToday) {
        buildStreakWeek(streak.currentStreak, streak.actedToday)
    }

    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${streak.currentStreak}-day streak",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Text(
                text = statusText,
                fontSize = 14.sp,
                color = colors.textSecondary,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            weekDays.forEach { (initial, state) ->
                Box(
                    modifier = Modifier.size(26.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (state) {
                        StreakDayState.DONE -> {
                            Box(
                                modifier = Modifier.fillMaxSize().clip(CircleShape).background(colors.brandPurple),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(initial, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.onInk)
                            }
                        }
                        StreakDayState.TODAY -> {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = colors.slate400,
                                    style = Stroke(
                                        width = 1.3.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)),
                                    ),
                                )
                            }
                            Text(initial, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        }
                        StreakDayState.OTHER -> {
                            Box(
                                modifier = Modifier.fillMaxSize().clip(CircleShape).background(colors.secondaryBackground),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(initial, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildStreakWeek(currentStreak: Int, actedToday: Boolean): List<Pair<String, StreakDayState>> {
    val initials = listOf("M", "T", "W", "T", "F", "S", "S")
    val cal = Calendar.getInstance()
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, ..., Sat=7
    val todayIndex = (dayOfWeek + 5) % 7 // Mon=0 ... Sun=6
    val runEnd = if (actedToday) todayIndex else todayIndex - 1
    val runStart = runEnd - (currentStreak - 1)

    return initials.mapIndexed { idx, letter ->
        val state = when {
            currentStreak > 0 && idx in runStart..runEnd -> StreakDayState.DONE
            idx == todayIndex -> StreakDayState.TODAY
            else -> StreakDayState.OTHER
        }
        letter to state
    }
}
