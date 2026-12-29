package ca.directdemocracycanada.android.feature.bills

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.VoteChoice
import kotlinx.coroutines.delay
import ca.directdemocracycanada.android.core.designsystem.R as DesignSystemR

enum class BeaverPose(@DrawableRes val drawableRes: Int) {
    IDLE(DesignSystemR.drawable.dd_beaver_idle),
    WAVE(DesignSystemR.drawable.dd_beaver_wave),
    POINT(DesignSystemR.drawable.dd_beaver_point),
    JUMP(DesignSystemR.drawable.dd_beaver_jump),
}

internal val EmeraldSolid = Color(0xFF059669)
internal val EmeraldBright = Color(0xFF10B981)
internal val EmeraldDeep = Color(0xFF047857)
internal val CrimsonSolid = Color(0xFFDC2626)
internal val CrimsonBright = Color(0xFFEF4444)
internal val CrimsonDeep = Color(0xFFB91C1C)
internal val GoldSolid = Color(0xFFD97706)
internal val GoldDeep = Color(0xFFB45309)
internal val SlateInk = Color(0xFF0F172A)

private enum class DebateStage {
    INTRO,
    POINT,
    QUICK_CHECK,
    RECAP,
}

/**
 * Authentic untouched monochrome DirectDemocracy Canada beaver seated inside a refined
 * emerald-green (FOR) or crimson-red (AGAINST) circular medallion.
 */
@Composable
internal fun BeaverMedallion(
    side: BreakdownSide,
    pose: BeaverPose,
    size: Dp,
    modifier: Modifier = Modifier,
    activeBounce: Boolean = false,
    celebrating: Boolean = false,
    dimmed: Boolean = false,
    enableTapBounce: Boolean = true,
) {
    val colors = DDTheme.colors
    val isFor = side == BreakdownSide.FOR
    val ringColor = if (isFor) EmeraldBright else CrimsonBright
    val radialColors = if (isFor) {
        if (colors.isDark) {
            listOf(EmeraldBright.copy(alpha = 0.28f), EmeraldSolid.copy(alpha = 0.16f), colors.cardBackground)
        } else {
            listOf(Color(0xFFECFDF5), Color(0xFFD1FAE5), Color(0xFFA7F3D0))
        }
    } else {
        if (colors.isDark) {
            listOf(CrimsonBright.copy(alpha = 0.26f), CrimsonSolid.copy(alpha = 0.16f), colors.cardBackground)
        } else {
            listOf(Color(0xFFFEF2F2), Color(0xFFFEE2E2), Color(0xFFFECACA))
        }
    }

    var bounceTick by remember { mutableIntStateOf(0) }
    val tapScale by animateFloatAsState(
        targetValue = if (bounceTick % 2 == 1) 1.09f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "beaverTapScale",
    )
    LaunchedEffect(bounceTick) {
        if (bounceTick % 2 == 1) {
            delay(180)
            bounceTick++
        }
    }

    val activeLift by animateFloatAsState(
        targetValue = if (activeBounce) -5f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "beaverActiveLift",
    )

    val infinite = rememberInfiniteTransition(label = "beaverMotion")
    val floatY by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (celebrating) -7f else -2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (celebrating) 440 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "beaverFloatY",
    )

    val ringWidth = if (size >= 64.dp) 3.dp else 2.dp
    val imgSize = size * 0.82f

    Box(
        modifier = modifier
            .size(size)
            .alpha(if (dimmed) 0.40f else 1f)
            .clip(CircleShape)
            .background(Brush.radialGradient(radialColors))
            .border(ringWidth, ringColor, CircleShape)
            .then(
                if (enableTapBounce) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { bounceTick++ }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = pose.drawableRes),
            contentDescription = if (isFor) "DirectDemocracy beaver for perspective" else "DirectDemocracy beaver against perspective",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(imgSize)
                .graphicsLayer {
                    scaleX = (if (isFor) 1f else -1f) * tapScale
                    scaleY = tapScale
                    translationY = (floatY + activeLift).dp.toPx()
                },
        )
    }
}

/**
 * Website-matched inline "Hear both sides" interactive Two-Beaver card.
 * Mirrors https://www.directdemocracycanada.ca/bills/{id}#debate:
 * Intro -> Alternating FOR/AGAINST Points with inline "Check the source" drawers -> Quick Check -> Recap + Inline Vote.
 */
@Composable
internal fun HearBothSidesCard(
    script: BillBreakdownScript,
    currentVote: VoteChoice?,
    closedNote: String?,
    isVoting: Boolean,
    onVote: (VoteChoice) -> Unit,
    onScrollToChanges: () -> Unit,
    onFinish: (xp: Int) -> Unit,
    xpAwarded: Int?,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val uriHandler = LocalUriHandler.current

    var stage by remember(script.billBadge, script.isLiveDeepDive) { mutableStateOf(DebateStage.INTRO) }
    var pointIndex by remember(script.billBadge, script.isLiveDeepDive) { mutableIntStateOf(0) }
    var sourcesExpanded by remember(script.billBadge, script.isLiveDeepDive) { mutableStateOf(false) }
    var quizSelection by remember(script.billBadge, script.isLiveDeepDive) { mutableStateOf<String?>(null) }

    // What earned XP. Replaying never counts a point twice, and only the first
    // answer to the question counts.
    val pointsRead = remember(script.billBadge, script.isLiveDeepDive) { mutableSetOf<Int>() }
    val sourcesOpened = remember(script.billBadge, script.isLiveDeepDive) { mutableSetOf<Int>() }
    var firstAnswer by remember(script.billBadge, script.isLiveDeepDive) { mutableStateOf<String?>(null) }

    fun answer(option: String) {
        if (firstAnswer == null) firstAnswer = option
        quizSelection = option
    }

    fun finish() {
        stage = DebateStage.RECAP
        onFinish(debateXp(pointsRead.size, sourcesOpened.size, firstAnswer?.let { it == script.quickCheck?.correctOption }))
    }

    val totalTurns = script.turns.size
    val hasQuickCheck = script.quickCheck != null
    val totalSteps = totalTurns + (if (hasQuickCheck) 1 else 0) + 1 // turns + quickCheck + recap

    val stageBadgeText: String? = when (stage) {
        DebateStage.INTRO -> null
        DebateStage.POINT -> "Point ${pointIndex + 1} of $totalTurns"
        DebateStage.QUICK_CHECK -> "Quick check"
        DebateStage.RECAP -> "Recap"
    }

    val progressFraction by animateFloatAsState(
        targetValue = when (stage) {
            DebateStage.INTRO -> 0f
            DebateStage.POINT -> ((pointIndex + 1).toFloat() / (totalSteps + 1).toFloat()).coerceIn(0.10f, 0.80f)
            DebateStage.QUICK_CHECK -> 0.88f
            DebateStage.RECAP -> 1f
        },
        animationSpec = tween(300),
        label = "debateProgress",
    )

    val activeTurn = script.turns.getOrNull(pointIndex)
    val leftPose = when (stage) {
        DebateStage.INTRO -> BeaverPose.IDLE
        DebateStage.POINT -> if (activeTurn?.side == BreakdownSide.FOR) BeaverPose.POINT else BeaverPose.IDLE
        DebateStage.QUICK_CHECK -> BeaverPose.IDLE
        DebateStage.RECAP -> if (currentVote == VoteChoice.YES) BeaverPose.JUMP else BeaverPose.WAVE
    }
    val rightPose = when (stage) {
        DebateStage.INTRO -> BeaverPose.IDLE
        DebateStage.POINT -> if (activeTurn?.side == BreakdownSide.AGAINST) BeaverPose.POINT else BeaverPose.IDLE
        DebateStage.QUICK_CHECK -> BeaverPose.IDLE
        DebateStage.RECAP -> if (currentVote == VoteChoice.NO) BeaverPose.JUMP else BeaverPose.WAVE
    }
    val leftDimmed = stage == DebateStage.POINT && activeTurn?.side == BreakdownSide.AGAINST
    val rightDimmed = stage == DebateStage.POINT && activeTurn?.side == BreakdownSide.FOR
    val leftActive = stage == DebateStage.POINT && activeTurn?.side == BreakdownSide.FOR
    val rightActive = stage == DebateStage.POINT && activeTurn?.side == BreakdownSide.AGAINST

    DDCard(
        modifier = modifier,
        cornerRadius = 22.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Persistent Header: Title + Subtitle + Stage Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Hear both sides",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = script.subtitle,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.textSecondary,
                    )
                }
                if (stageBadgeText != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = colors.brandPurple.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = stageBadgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.brandPurple,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Progress Bar (hidden on Intro, animates across Points -> Quick Check -> Recap)
            if (stage != DebateStage.INTRO) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(colors.secondaryBackground),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.brandPurple),
                    )
                }
            }

            // Persistent 3-Column Monochrome Beaver Arena
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BeaverMedallion(
                        side = BreakdownSide.FOR,
                        pose = leftPose,
                        size = 82.dp,
                        activeBounce = leftActive,
                        celebrating = stage == DebateStage.RECAP && currentVote == VoteChoice.YES,
                        dimmed = leftDimmed,
                    )
                    Text(
                        text = "For ${script.billBadge}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSolid,
                    )
                }

                Text(
                    text = "vs",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BeaverMedallion(
                        side = BreakdownSide.AGAINST,
                        pose = rightPose,
                        size = 82.dp,
                        activeBounce = rightActive,
                        celebrating = stage == DebateStage.RECAP && currentVote == VoteChoice.NO,
                        dimmed = rightDimmed,
                    )
                    Text(
                        text = "Against",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonSolid,
                    )
                }
            }

            // Swappable Interactive Stage Body
            when (stage) {
                DebateStage.INTRO -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "One beaver argues for ${script.billBadge}, the other against." +
                                if (script.isLiveDeepDive) " Tap Check the source under any point to see the clause or the person behind it." else "",
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Surface(
                            onClick = {
                                pointIndex = 0
                                sourcesExpanded = false
                                stage = DebateStage.POINT
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.brandPurple,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Start the debate",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onInk,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.onInk,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                DebateStage.POINT -> {
                    val turn = activeTurn
                    if (turn != null) {
                        val isFor = turn.side == BreakdownSide.FOR
                        val bubbleBg = if (isFor) EmeraldBright.copy(alpha = 0.11f) else CrimsonBright.copy(alpha = 0.09f)
                        val bubbleBorder = if (isFor) EmeraldBright.copy(alpha = 0.38f) else CrimsonBright.copy(alpha = 0.34f)
                        val headingColor = if (isFor) EmeraldSolid else CrimsonSolid

                        Surface(
                            shape = RoundedCornerShape(
                                topStart = if (isFor) 6.dp else 18.dp,
                                topEnd = if (isFor) 18.dp else 6.dp,
                                bottomStart = 18.dp,
                                bottomEnd = 18.dp,
                            ),
                            color = bubbleBg,
                            border = BorderStroke(1.dp, bubbleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(15.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = listOf(if (isFor) "For" else "Against", turn.topic).filter { it.isNotBlank() }.joinToString(" · "),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = headingColor,
                                )
                                Text(
                                    text = turn.speech,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = colors.textPrimary,
                                )

                                if (turn.citations.isNotEmpty()) {
                                    // Inline "Check the source · N" accordion
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                sourcesOpened += pointIndex
                                                sourcesExpanded = !sourcesExpanded
                                            }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Check the source · ${turn.citations.size}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.brandPurple,
                                        )
                                        Icon(
                                            imageVector = if (sourcesExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = colors.brandPurple,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = sourcesExpanded,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut(),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            turn.citations.forEach { citation ->
                                                CitationPillCard(
                                                    citation = citation,
                                                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Point Footer Controls: Back | Next point
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = {
                                    sourcesExpanded = false
                                    if (pointIndex > 0) {
                                        pointIndex--
                                    } else {
                                        stage = DebateStage.INTRO
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = colors.secondaryBackground,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(15.dp))
                                    Text("Back", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                }
                            }

                            val isLastTurn = pointIndex >= totalTurns - 1
                            val nextLabel = when {
                                !isLastTurn -> "Next point"
                                hasQuickCheck -> "Quick check"
                                else -> "See the recap"
                            }

                            Surface(
                                onClick = {
                                    sourcesExpanded = false
                                    pointsRead += pointIndex
                                    if (!isLastTurn) {
                                        pointIndex++
                                    } else if (hasQuickCheck) {
                                        stage = DebateStage.QUICK_CHECK
                                    } else {
                                        finish()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = colors.brandPurple,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(nextLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onInk)
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = colors.onInk, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }

                DebateStage.QUICK_CHECK -> {
                    val qc = script.quickCheck
                    if (qc != null) {
                        val answered = quizSelection != null
                        val isCorrect = quizSelection == qc.correctOption

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "QUICK CHECK",
                                style = DDTheme.typography.statLabel,
                                color = colors.brandPurple,
                            )
                            Text(
                                text = qc.question,
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )

                            InlineQuizOption(
                                key = "A",
                                label = qc.optionA,
                                selectedKey = quizSelection,
                                correctKey = qc.correctOption,
                                onSelect = { answer("A") },
                            )
                            InlineQuizOption(
                                key = "B",
                                label = qc.optionB,
                                selectedKey = quizSelection,
                                correctKey = qc.correctOption,
                                onSelect = { answer("B") },
                            )

                            if (answered) {
                                val fbColor = if (isCorrect) EmeraldSolid else GoldDeep
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCorrect) EmeraldBright.copy(alpha = 0.11f) else GoldSolid.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, fbColor.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isCorrect) Icons.Default.Check else Icons.Default.Info,
                                                contentDescription = null,
                                                tint = fbColor,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (isCorrect) "Right." else "Not quite.",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = fbColor,
                                            )
                                        }
                                        Text(
                                            text = qc.explain,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = {
                                        pointIndex = (totalTurns - 1).coerceAtLeast(0)
                                        stage = DebateStage.POINT
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.secondaryBackground,
                                    border = BorderStroke(1.dp, colors.borderSubtle),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(15.dp))
                                        Text("Back", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                    }
                                }

                                Surface(
                                    onClick = { finish() },
                                    enabled = answered,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (answered) colors.brandPurple else colors.secondaryBackground,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "See the recap",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (answered) colors.onInk else colors.textSecondary,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = if (answered) colors.onInk else colors.textSecondary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DebateStage.RECAP -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (xpAwarded != null && xpAwarded > 0) {
                            Text(
                                text = "+$xpAwarded XP for hearing both sides",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.brandPurple,
                            )
                        }
                        // The case for
                        RecapCaseBox(
                            title = "The case for",
                            points = script.forRecapPoints,
                            bg = EmeraldBright.copy(alpha = 0.11f),
                            accent = EmeraldSolid,
                        )
                        // The case against
                        RecapCaseBox(
                            title = "The case against",
                            points = script.againstRecapPoints,
                            bg = CrimsonBright.copy(alpha = 0.09f),
                            accent = CrimsonSolid,
                        )

                        HorizontalDivider(color = colors.borderSubtle)

                        // Inline Decision Prompt
                        Text(
                            text = closedNote?.let { "$it. Voting is closed." } ?: "Now you've heard both sides: should ${script.billBadge} become law?",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )

                        if (closedNote == null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RecapVotePill(
                                    label = "Yes",
                                    icon = Icons.Default.ThumbUp,
                                    tint = EmeraldSolid,
                                    selected = currentVote == VoteChoice.YES,
                                    enabled = !isVoting,
                                    onClick = { onVote(VoteChoice.YES) },
                                    modifier = Modifier.weight(1f),
                                )
                                RecapVotePill(
                                    label = "No",
                                    icon = Icons.Default.ThumbDown,
                                    tint = CrimsonSolid,
                                    selected = currentVote == VoteChoice.NO,
                                    enabled = !isVoting,
                                    onClick = { onVote(VoteChoice.NO) },
                                    modifier = Modifier.weight(1f),
                                )
                                RecapVotePill(
                                    label = "Abstain",
                                    icon = null,
                                    tint = GoldSolid,
                                    selected = currentVote == VoteChoice.ABSTAIN,
                                    enabled = !isVoting,
                                    onClick = { onVote(VoteChoice.ABSTAIN) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Footer Links: Or read the details first | Replay
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Or read the details first ↓",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.brandPurple,
                                modifier = Modifier
                                    .clickable(onClick = onScrollToChanges)
                                    .padding(vertical = 4.dp),
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        pointIndex = 0
                                        sourcesExpanded = false
                                        quizSelection = null
                                        stage = DebateStage.INTRO
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                                Text("Replay", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CitationPillCard(
    citation: BreakdownCitation,
    onOpenUrl: (String) -> Unit,
) {
    val colors = DDTheme.colors
    val tagLower = citation.tag.lowercase()
    val (tagBg, tagFg) = when {
        tagLower.contains("support") -> EmeraldBright.copy(alpha = 0.16f) to EmeraldSolid
        tagLower.contains("critic") -> CrimsonBright.copy(alpha = 0.14f) to CrimsonSolid
        tagLower.contains("bill") || tagLower.contains("clause") -> colors.brandPurple.copy(alpha = 0.14f) to colors.brandPurple
        else -> colors.secondaryBackground to colors.textSecondary
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(shape = RoundedCornerShape(6.dp), color = tagBg) {
                Text(
                    text = citation.tag,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = tagFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Text(
                text = citation.text,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = colors.textPrimary,
            )
            val url = citation.sourceUrl
            val label = citation.sourceLabel ?: url
            if (!url.isNullOrBlank() && !label.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .clickable { onOpenUrl(url) }
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.brandPurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open source",
                        tint = colors.brandPurple,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineQuizOption(
    key: String,
    label: String,
    selectedKey: String?,
    correctKey: String,
    onSelect: () -> Unit,
) {
    val colors = DDTheme.colors
    val isPicked = selectedKey == key
    val isCorrect = key == correctKey
    val answered = selectedKey != null

    val border = when {
        answered && isCorrect -> EmeraldSolid
        answered && isPicked && !isCorrect -> CrimsonSolid
        isPicked -> colors.brandPurple
        else -> colors.cardEdge
    }
    val bg = when {
        answered && isCorrect -> EmeraldBright.copy(alpha = 0.11f)
        answered && isPicked && !isCorrect -> CrimsonBright.copy(alpha = 0.10f)
        else -> colors.secondaryBackground.copy(alpha = 0.65f)
    }

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (isPicked || (answered && isCorrect)) 1.5.dp else 1.dp, border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when {
                    answered && isCorrect -> EmeraldSolid
                    answered && isPicked -> CrimsonSolid
                    else -> colors.cardBackground
                },
                border = if (!answered) BorderStroke(1.dp, colors.borderSubtle) else null,
            ) {
                Text(
                    text = key,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (answered && (isCorrect || isPicked)) Color.White else colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
            Text(
                text = label,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RecapCaseBox(
    title: String,
    points: List<String>,
    bg: Color,
    accent: Color,
) {
    val colors = DDTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accent)
            points.forEach { pt ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("•", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accent)
                    Text(pt, fontSize = 13.sp, lineHeight = 18.sp, color = colors.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun RecapVotePill(
    label: String,
    icon: ImageVector?,
    tint: Color,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) tint else tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, if (selected) tint else tint.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (selected) Color.White else tint, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else tint,
                maxLines = 1,
            )
        }
    }
}
