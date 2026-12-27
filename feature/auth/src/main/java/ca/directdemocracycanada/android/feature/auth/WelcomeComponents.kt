package ca.directdemocracycanada.android.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDTheme

@Composable
internal fun StepProgressTrack(progress: Float, modifier: Modifier = Modifier) {
    val colors = DDTheme.colors
    Box(
        modifier = modifier
            .height(14.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(colors.cardEdge.copy(alpha = 0.6f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(14.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.brandPurple),
        )
    }
}

@Composable
internal fun BeaverSpeechRow(line: String, drawableRes: Int) {
    val colors = DDTheme.colors
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(96.dp),
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.cardBackground,
            border = BorderStroke(2.dp, colors.cardEdge),
            modifier = Modifier.weight(1f).padding(bottom = 14.dp),
        ) {
            Text(
                text = line,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
internal fun FirstVoteAnswerTile(
    title: String,
    isYes: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DDTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val lipColor = if (selected) colors.brandPurple else colors.cardEdge
    val faceColor = if (selected) colors.brandPurple.copy(alpha = 0.10f) else colors.cardBackground

    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 3.dp)
                .clip(shape)
                .background(lipColor),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .clip(shape)
                .background(colors.cardBackground)
                .background(faceColor)
                .border(2.dp, if (selected) colors.brandPurple else colors.cardEdge, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.brandPurple else Color.Transparent)
                        .border(2.dp, if (selected) colors.brandPurple else colors.cardEdge, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isYes) Icons.Default.Check else Icons.Default.Close,
                        contentDescription = null,
                        tint = if (selected) Color.White else colors.slate400,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) colors.brandPurple else colors.textPrimary,
                )
            }
        }
    }
}

@Composable
internal fun CelebrateStatTile(
    title: String,
    value: String,
    tint: Color,
    showFlame: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .border(2.dp, tint, shape)
            .background(colors.cardBackground),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().background(tint).padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                color = Color.White,
            )
        }
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showFlame) {
                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = colors.textPrimary,
            )
        }
    }
}
