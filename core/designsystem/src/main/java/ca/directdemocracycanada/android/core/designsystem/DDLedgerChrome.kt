package ca.directdemocracycanada.android.core.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Port of iOS LedgerTopBand: dark charcoal (#1C1C1E) top surface that scrolls with
 * Home, Brief, and MP Scoreboard content and fades smoothly into the monochrome watermark canvas.
 */
@Composable
fun DDLedgerTopBand(
    modifier: Modifier = Modifier,
    bandColor: Color = DDTheme.colors.ledgerTopBand,
    fadeHeight: Dp = 48.dp,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.matchParentSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(bandColor),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(fadeHeight)
                    .background(Brush.verticalGradient(listOf(bandColor, Color.Transparent))),
            )
        }
        content()
    }
}

/**
 * Port of iOS LedgerCapsuleSwitch: pill-track segmented control used on
 * MPs (Your MP | All MPs), Brief (General | Personalized), Bills topics, and How Others Voted.
 */
@Composable
fun <T> DDLedgerCapsuleSwitch(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    onDarkBand: Boolean = false,
) {
    val colors = DDTheme.colors
    val haptics = LocalHapticFeedback.current
    val trackColor = if (onDarkBand) Color.White.copy(alpha = 0.14f) else colors.secondaryBackground
    val activeFill = if (onDarkBand) Color.White else colors.cardBackground
    val activeInk = if (onDarkBand) Color(0xFF0F172A) else colors.textPrimary
    val inactiveInk = if (onDarkBand) Color.White.copy(alpha = 0.78f) else colors.textSecondary
    val shape = RoundedCornerShape(999.dp)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = trackColor,
        border = if (onDarkBand) null else BorderStroke(1.dp, colors.cardEdge),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(shape)
                        .background(if (isSelected) activeFill else Color.Transparent)
                        .clickable {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(value)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) activeInk else inactiveInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Port of iOS BillNumberTile (DesignSystemComponents.swift):
 * 40x40 square continuous-corner badge filled with textPrimary (#0F172A light / #FFFFFF dark)
 * and onPrimaryFill ink (#FFFFFF light / #0A0A0A dark). Auto-splits "ON Bill 12" onto 2 lines.
 */
@Composable
fun DDBillNumberTile(
    billNumber: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    muted: Boolean = false,
) {
    val colors = DDTheme.colors
    val lines = remember(billNumber) { splitBillNumberLines(billNumber) }
    val bg = if (muted) colors.secondaryBackground else colors.textPrimary
    val ink = if (muted) colors.textSecondary else colors.onPrimaryFill

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(bg)
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            lines.forEach { line ->
                Text(
                    text = line,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (lines.size > 1) 10.sp else 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    lineHeight = 12.sp,
                )
            }
        }
    }
}

private fun splitBillNumberLines(raw: String): List<String> {
    val idx = raw.indexOf("Bill ")
    if (idx < 0) return listOf(raw)
    val rest = raw.substring(idx + 5).trim()
    if (rest.isEmpty()) return listOf(raw)
    return listOf(raw.substring(0, idx) + "Bill", rest)
}

/**
 * Port of iOS ProfileBeaverAvatar:
 * - Shows grey locked silhouette + circular progress ring + % badge while profile setup is incomplete
 * - Shows unlocked color beaver framed in the user's equipped accent theme once unlocked
 */
@Composable
fun DDProfileBeaverAvatar(
    isAuthenticated: Boolean,
    isUnlocked: Boolean,
    style: DDProfileAvatarStyle,
    progress: Float,
    onClick: (() -> Unit)? = null,
    size: Dp = 42.dp,
    showsPercentBadge: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val accent = style.base(colors.isDark)
    val clampedProgress = progress.coerceIn(0f, 1f)
    val grayscale = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val ringColor = if (isAuthenticated) accent else colors.cardEdge
    val containerFill = when {
        !isAuthenticated -> colors.secondaryBackground
        isUnlocked -> accent.copy(alpha = 0.16f)
        else -> colors.secondaryBackground
    }

    Box(
        modifier = modifier
            .size(size)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(containerFill)
                .border(
                    width = if (isAuthenticated && isUnlocked) 2.dp else 1.dp,
                    color = if (isAuthenticated && isUnlocked) accent else colors.cardEdge,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.dd_beaver_mascot),
                contentDescription = if (isAuthenticated) "Profile" else "Sign in",
                contentScale = ContentScale.Crop,
                colorFilter = if (!isAuthenticated || !isUnlocked) grayscale else null,
                alpha = if (!isAuthenticated) 0.72f else if (isUnlocked) 1f else 0.78f,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(CircleShape),
            )
        }

        // Open circular profile-completion progress arc when authenticated & incomplete
        if (isAuthenticated && clampedProgress < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 2.5.dp.toPx()
                drawArc(
                    color = colors.cardEdge.copy(alpha = 0.45f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke),
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clampedProgress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }

        if (showsPercentBadge && isAuthenticated && clampedProgress < 0.99f) {
            val pct = (clampedProgress * 100).toInt().coerceIn(5, 99)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "$pct%",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    color = style.onInk(colors.isDark),
                    lineHeight = 9.sp,
                )
            }
        }
    }
}

/**
 * Port of iOS DDSectionHeader: bold section title with optional subtitle and trailing action.
 */
@Composable
fun DDSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = DDTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                )
            }
        }
        if (actionTitle != null && onAction != null) {
            Text(
                text = actionTitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.brandPurple,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Port of iOS DDEmptyState: centered icon + title + optional message and primary/secondary actions.
 */
@Composable
fun DDEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    primaryTitle: String? = null,
    onPrimary: (() -> Unit)? = null,
) {
    val colors = DDTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.slate400,
            modifier = Modifier.size(44.dp),
        )
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        if (!message.isNullOrBlank()) {
            Text(
                text = message,
                fontSize = 14.sp,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        if (primaryTitle != null && onPrimary != null) {
            Spacer(modifier = Modifier.height(4.dp))
            DDPrimaryButton(text = primaryTitle, onClick = onPrimary)
        }
    }
}

/**
 * Port of iOS FeedCardSkeleton / ShimmerModifier: smooth horizontal shimmer placeholder.
 */
@Composable
fun DDShimmerSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 128.dp,
    cornerRadius: Dp = DDTheme.spacing.cardCorner,
) {
    val colors = DDTheme.colors
    val transition = rememberInfiniteTransition(label = "dd_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = DDTheme.motion.shimmerMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )
    val base = colors.secondaryBackground
    val highlight = if (colors.isDark) Color.White.copy(alpha = 0.12f) else colors.cardBackground
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 0f),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush),
    )
}

/**
 * Port of iOS LedgerCircleButton (BillsLedgerComponents.swift):
 * 44dp circular icon button used in MPs, Brief, and Bills ledger headers,
 * with an optional purple active-filter badge dot at top-end.
 */
@Composable
fun DDLedgerCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showActiveDot: Boolean = false,
) {
    val colors = DDTheme.colors
    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.cardEdge),
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showActiveDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(colors.brandPurple),
            )
        }
    }
}

/**
 * Port of iOS BillsLedgerGroupCard: single elevated 24dp card holding hairline-divided
 * rows so mobile lists stay calm, scannable, and dense like iOS.
 */
@Composable
fun DDLedgerGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DDCard(
        modifier = modifier,
        cornerRadius = DDTheme.spacing.heroCardCorner,
        contentPadding = PaddingValues(0.dp),
        elevation = if (DDTheme.colors.isDark) 0.dp else 4.dp,
        content = content,
    )
}

/**
 * Port of iOS BillsLedgerDivider: crisp hairline row divider inside grouped ledger cards.
 */
@Composable
fun DDLedgerDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = DDTheme.colors.cardEdge,
    )
}

/**
 * Port of iOS BillsLedgerSectionTitle: 22sp semibold title with optional live dot and right count.
 */
@Composable
fun DDLedgerSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    countText: String? = null,
    isLive: Boolean = false,
) {
    val colors = DDTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isLive || !countText.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isLive) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.green),
                    )
                }
                if (!countText.isNullOrBlank()) {
                    Text(
                        text = countText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

/**
 * Port of iOS BillsLedgerProgressBar: 6dp split capsule progress bar.
 */
@Composable
fun DDLedgerProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = DDTheme.colors.brandPurple,
) {
    val colors = DDTheme.colors
    val clamped = fraction.coerceIn(0f, 1f)
    Row(
        modifier = modifier.fillMaxWidth().height(6.dp),
        horizontalArrangement = Arrangement.spacedBy(if (clamped > 0f && clamped < 1f) 3.dp else 0.dp),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .weight(clamped)
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(fillColor),
            )
        }
        if (clamped < 1f) {
            Box(
                modifier = Modifier
                    .weight(1f - clamped)
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(colors.secondaryBackground),
            )
        }
    }
}

/**
 * Port of iOS BillsLedgerStageTrack: 5-step legislative stage mini-bars.
 */
@Composable
fun DDLedgerStageTrack(
    step: Int,
    totalSteps: Int = 5,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        for (i in 1..totalSteps) {
            Box(
                modifier = Modifier
                    .size(width = 8.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (i <= step) colors.brandPurple else colors.cardEdge),
            )
        }
    }
}
