package ca.directdemocracycanada.android.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.designsystem.R

/**
 * Port of iOS BeaverTourStep.swift: short, skippable guided walkthrough across Home & Bills.
 */
enum class BeaverTourStep(
    val analyticsId: String,
    val title: String,
    val speech: String,
    val primaryActionTitle: String,
    @DrawableRes val beaverRes: Int,
) {
    WAVE_IN(
        analyticsId = "wave_in",
        title = "Welcome aboard",
        speech = "Hey — I'm your guide. I'll keep this short.",
        primaryActionTitle = "Next",
        beaverRes = R.drawable.dd_beaver_wave,
    ),
    LAND_HOME(
        analyticsId = "land_home",
        title = "Today's civic act",
        speech = "This card is today's one civic act. Vote Yes, No, or Abstain in a minute a day.",
        primaryActionTitle = "Next",
        beaverRes = R.drawable.dd_beaver_land,
    ),
    POINT_BILLS(
        analyticsId = "point_bills",
        title = "Parliamentary Bills",
        speech = "Bills live in the Bills tab — real federal and provincial legislation, not headlines.",
        primaryActionTitle = "Show me Bills",
        beaverRes = R.drawable.dd_beaver_point,
    ),
    EXPLAIN_SUMMARY(
        analyticsId = "explain_summary",
        title = "Plain-language story",
        speech = "Every bill opens with what it means for you, both sides of the debate, and official sources.",
        primaryActionTitle = "Next",
        beaverRes = R.drawable.dd_beaver_point,
    ),
    EXPLAIN_DEBATE(
        analyticsId = "explain_for",
        title = "Both sides & your MP",
        speech = "See supporters and critics side by side, then compare your vote directly with your riding's MP.",
        primaryActionTitle = "Next",
        beaverRes = R.drawable.dd_beaver_idle,
    ),
    WRAP(
        analyticsId = "wrap",
        title = "You're all set",
        speech = "That's the tour. I'll cheer — never nag. Skip a day whenever you need.",
        primaryActionTitle = "Let's go",
        beaverRes = R.drawable.dd_beaver_jump,
    );

    fun next(): BeaverTourStep? = entries.getOrNull(ordinal + 1)
}

@Composable
fun BeaverTourOverlay(
    step: BeaverTourStep,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = DDTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        DDCard(
            cornerRadius = 24.dp,
            elevation = 14.dp,
            borderColor = colors.brandPurple.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        BeaverTourStep.entries.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .size(width = if (item == step) 20.dp else 6.dp, height = 6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (item.ordinal <= step.ordinal) colors.brandPurple else colors.borderSubtle,
                                    ),
                            )
                        }
                    }
                    TextButton(onClick = onSkip) {
                        Text("Skip tour", color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }

                AnimatedContent(targetState = step, label = "beaverTourStep") { activeStep ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.brandPurple.copy(alpha = 0.12f),
                            modifier = Modifier.size(84.dp),
                        ) {
                            Image(
                                painter = painterResource(id = activeStep.beaverRes),
                                contentDescription = "Beaver tour guide",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = activeStep.title.uppercase(),
                                style = DDTheme.typography.statLabel,
                                color = colors.brandPurple,
                            )
                            Text(
                                text = activeStep.speech,
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                DDChunkyButton(
                    text = step.primaryActionTitle,
                    onClick = onNext,
                )
            }
        }
    }
}
