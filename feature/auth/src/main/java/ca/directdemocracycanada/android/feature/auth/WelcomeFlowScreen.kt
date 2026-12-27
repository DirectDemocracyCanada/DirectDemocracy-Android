package ca.directdemocracycanada.android.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDBrandLogoTile
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDChunkyStyle
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.designsystem.R
import ca.directdemocracycanada.android.core.model.ApiBill

/**
 * Port of iOS WelcomeFlowView (Design D):
 * 1. Deep Indigo Welcome hero with waving Beaver mascot + chunky buttons
 * 2. Guided First Vote on a live bill in Parliament (pointing Beaver)
 * 3. "You voted!" celebration (jumping Beaver + Your Vote / 1-Day Streak tiles)
 */
@Composable
internal fun WelcomeHeroStage(
    onGetStarted: () -> Unit,
    onHaveAccount: () -> Unit,
    onLookAround: () -> Unit,
) {
    val colors = DDTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.welcomeIndigo),
    ) {
        // Subtle 460dp architectural ring behind mascot (matching WelcomeFlowView.swift)
        Box(
            modifier = Modifier
                .size(460.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-40).dp)
                .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                // Top brand row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DDBrandLogoTile(size = 28.dp)
                    Text(
                        text = "DirectDemocracy",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(36.dp))

                // 236dp indigo disc with waving Beaver mascot
                Box(
                    modifier = Modifier
                        .size(236.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colors.welcomeIndigoDisc,
                                    Color(0xFF211D56),
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.dd_beaver_wave),
                        contentDescription = "DirectDemocracy beaver mascot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .offset(y = (-8).dp),
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "Democracy is\na daily act.",
                    fontSize = 34.sp,
                    lineHeight = 39.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Vote on real bills in a minute a day. See if your MP agrees.",
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.welcomeSubtitle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }

            // Bottom pinned chunky action stack
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DDChunkyButton(
                    text = "Get started",
                    onClick = onGetStarted,
                    style = DDChunkyStyle.ON_INDIGO,
                )
                DDChunkyButton(
                    text = "I have an account",
                    onClick = onHaveAccount,
                    style = DDChunkyStyle.OUTLINE_ON_INDIGO,
                )
                TextButton(onClick = onLookAround) {
                    Text(
                        text = "Look around first",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.welcomeSubtitle,
                    )
                }
            }
        }
    }
}

@Composable
internal fun FirstVoteStage(
    bill: ApiBill?,
    isLoading: Boolean,
    selectedChoice: String?,
    showSummary: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleSummary: () -> Unit,
    onSelectChoice: (String) -> Unit,
    onCast: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = DDTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.cardBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Top close + step progress bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.slate400)
                }
                StepProgressTrack(progress = 1f / 3f, modifier = Modifier.weight(1f))
            }

            when {
                isLoading -> {
                    BeaverSpeechRow(
                        line = "Finding a bill in Parliament right now…",
                        drawableRes = R.drawable.dd_beaver_point,
                    )
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.brandPurple)
                    }
                }

                bill == null -> {
                    BeaverSpeechRow(
                        line = "I couldn't reach Parliament just now. Check your connection and try again.",
                        drawableRes = R.drawable.dd_beaver_point,
                    )
                }

                else -> {
                    BeaverSpeechRow(
                        line = "This one's in Parliament right now. What do you think?",
                        drawableRes = R.drawable.dd_beaver_point,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "BILL ${bill.billNumber} · BEFORE PARLIAMENT",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp,
                            color = colors.brandPurple,
                        )
                        Text(
                            text = "Do you support Bill ${bill.billNumber}?",
                            fontSize = 25.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = bill.displayHeadline,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                        )
                        bill.glanceSummary?.let { summary ->
                            Row(
                                modifier = Modifier
                                    .clickable(onClick = onToggleSummary)
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (showSummary) "Hide details" else "What the bill does",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.brandPurple,
                                )
                                Icon(
                                    imageVector = if (showSummary) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.brandPurple,
                                )
                            }
                            if (showSummary) {
                                Text(
                                    text = summary,
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FirstVoteAnswerTile(
                            title = "Yes, I support it",
                            isYes = true,
                            selected = selectedChoice == "yes",
                            onClick = { onSelectChoice("yes") },
                        )
                        FirstVoteAnswerTile(
                            title = "No, I oppose it",
                            isYes = false,
                            selected = selectedChoice == "no",
                            onClick = { onSelectChoice("no") },
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                bill != null -> {
                    DDChunkyButton(
                        text = "Cast my vote",
                        onClick = onCast,
                        enabled = selectedChoice != null,
                        style = DDChunkyStyle.PRIMARY,
                    )
                }
                !isLoading -> {
                    DDChunkyButton(text = "Try again", onClick = onRetry, style = DDChunkyStyle.PRIMARY)
                    DDChunkyButton(text = "Skip for now", onClick = onSkip, style = DDChunkyStyle.OUTLINE)
                }
                else -> {
                    DDChunkyButton(text = "Skip for now", onClick = onSkip, style = DDChunkyStyle.OUTLINE)
                }
            }
        }
    }
}

@Composable
internal fun FirstVoteCelebrateStage(
    choice: String,
    onSaveMyVote: () -> Unit,
    onLater: () -> Unit,
) {
    val colors = DDTheme.colors
    val choiceLabel = if (choice.equals("no", ignoreCase = true)) "No" else "Yes"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.cardBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            StepProgressTrack(progress = 2f / 3f, modifier = Modifier.fillMaxWidth())

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(CircleShape)
                        .background(colors.brandPurple.copy(alpha = 0.10f)),
                )
                Image(
                    painter = painterResource(id = R.drawable.dd_beaver_jump),
                    contentDescription = "Celebrating beaver",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(220.dp),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "You voted!",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black,
                    color = colors.brandPurple,
                )
                Text(
                    text = "Save it with a free account so it counts.",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CelebrateStatTile(
                    title = "YOUR VOTE",
                    value = choiceLabel,
                    tint = colors.brandPurple,
                    showFlame = false,
                    modifier = Modifier.weight(1f),
                )
                CelebrateStatTile(
                    title = "DAY STREAK",
                    value = "1",
                    tint = colors.streakOrange,
                    showFlame = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DDChunkyButton(text = "Save my vote", onClick = onSaveMyVote, style = DDChunkyStyle.PRIMARY)
            TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "LATER",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = colors.brandPurple,
                )
            }
        }
    }
}
