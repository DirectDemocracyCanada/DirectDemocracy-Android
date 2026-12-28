package ca.directdemocracycanada.android.core.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Port of iOS ChunkyButtonStyle (AuthChrome.swift):
 * Solid button standing on a 4dp darker lip; pressing physically pushes the face down onto it.
 * Heavy uppercase rounded label matching Design D.
 */
enum class DDChunkyStyle { PRIMARY, OUTLINE, ON_INDIGO, OUTLINE_ON_INDIGO }

@Composable
fun DDChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DDChunkyStyle = DDChunkyStyle.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val colors = DDTheme.colors
    val haptics = LocalHapticFeedback.current
    val depth = 4.dp
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressed = isPressed && enabled && !isLoading
    val offsetY by animateDpAsState(
        targetValue = if (pressed) depth else 0.dp,
        animationSpec = tween(durationMillis = DDTheme.motion.pressMs),
        label = "chunky_press",
    )

    val fill: Color
    val edge: Color
    val ink: Color
    val border: Color?
    when (style) {
        DDChunkyStyle.PRIMARY -> {
            fill = if (enabled) colors.brandPurple else colors.slate400
            edge = if (enabled) colors.brandPurpleDeep else colors.slate400.copy(alpha = 0.6f)
            ink = colors.onInk
            border = null
        }
        DDChunkyStyle.OUTLINE -> {
            fill = colors.cardBackground
            edge = colors.cardEdge
            ink = colors.textPrimary
            border = colors.cardEdge
        }
        DDChunkyStyle.ON_INDIGO -> {
            fill = Color.White
            edge = colors.welcomeIndigoEdge
            ink = colors.welcomeIndigo
            border = null
        }
        DDChunkyStyle.OUTLINE_ON_INDIGO -> {
            fill = colors.welcomeIndigo
            edge = Color.White.copy(alpha = 0.14f)
            ink = Color.White
            border = Color.White.copy(alpha = 0.28f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = depth),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = depth)
                .clip(shape)
                .background(edge),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .offset(y = offsetY)
                .clip(shape)
                .background(fill)
                .then(if (border != null) Modifier.border(2.dp, border, shape) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled && !isLoading,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    },
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = ink,
                    strokeWidth = 2.2.dp,
                )
            } else {
                Text(
                    text = text.uppercase(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Port of iOS AppTopBar (AppChrome.swift):
 * - Brand pill chip on the left (white logo tile + DirectDemocracy CANADA wordmark)
 * - Right side: circular bell with red unread dot (on Home) or global search + ProfileBeaverAvatar
 * - Optional centered heavy page title row below for non-Home tabs
 */
@Composable
fun DDAppTopBar(
    isHome: Boolean,
    pageTitle: String,
    isAuthenticated: Boolean,
    onProfileClick: () -> Unit,
    onSecondaryActionClick: (() -> Unit)? = null,
    isDarkBand: Boolean = isHome,
    unreadNotificationCount: Int = 0,
    avatarStyle: DDProfileAvatarStyle = DDProfileAvatarStyle.CLASSIC,
    avatarUnlocked: Boolean = isAuthenticated,
    avatarProgress: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val barBackground = if (isDarkBand) {
        colors.ledgerTopBand
    } else {
        colors.cardBackground.copy(alpha = 0.92f)
    }
    val titleColor = if (isDarkBand) Color.White else colors.textPrimary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barBackground)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.cardEdge),
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    DDBrandLogoTile(size = 34.dp)
                    DDBrandWordmark(nameSize = 15.sp)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (isHome && isAuthenticated && onSecondaryActionClick != null) {
                Box {
                    Surface(
                        onClick = onSecondaryActionClick,
                        shape = CircleShape,
                        color = colors.secondaryBackground,
                        border = BorderStroke(1.dp, colors.cardEdge),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = if (unreadNotificationCount > 0) {
                                    "Notifications, $unreadNotificationCount unread"
                                } else {
                                    "Notifications"
                                },
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (unreadNotificationCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-3).dp, y = 3.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(colors.red),
                        )
                    }
                }
            } else if (onSecondaryActionClick != null) {
                Surface(
                    onClick = onSecondaryActionClick,
                    shape = CircleShape,
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.cardEdge),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            DDProfileBeaverAvatar(
                isAuthenticated = isAuthenticated,
                isUnlocked = avatarUnlocked,
                style = avatarStyle,
                progress = avatarProgress,
                onClick = onProfileClick,
                size = 42.dp,
                showsPercentBadge = isAuthenticated && avatarProgress < 0.99f,
            )
        }

        if (!isHome && pageTitle.isNotBlank()) {
            Text(
                text = pageTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
            )
        }
        if (!isHome && !isDarkBand) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.borderSubtle),
            )
        }
    }
}

data class DDFloatingTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Port of iOS floating pill DDTabBar (MainHomeView.swift + DesignSystemSurfaces.swift):
 * Hovering rounded capsule with crisp translucent active pill fill.
 */
@Composable
fun DDFloatingTabBar(
    items: List<DDFloatingTabItem>,
    selectedId: String,
    onSelect: (DDFloatingTabItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val haptics = LocalHapticFeedback.current
    val capsuleShape = RoundedCornerShape(999.dp)
    val selectedPillFill = if (colors.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = capsuleShape,
            color = colors.cardBackground.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, colors.cardEdge),
            shadowElevation = if (colors.isDark) 0.dp else 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val isSelected = item.id == selectedId
                    val tint = if (isSelected) colors.textPrimary else colors.slate400
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(capsuleShape)
                            .background(if (isSelected) selectedPillFill else Color.Transparent)
                            .clickable {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(item)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                            DDMaxFontScale {
                                Text(
                                    text = item.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tint,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Port of web `.pill` / iOS inline bill number badge:
 * Uses `textPrimary` fill (#0F172A light / #FFFFFF dark) with `onPrimaryFill` ink (#FFFFFF light / #0A0A0A dark)
 * so contrast stays WCAG-safe in both light and dark modes.
 */
@Composable
fun DDBillNumberBadge(
    billNumber: String,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = colors.textPrimary,
    ) {
        Text(
            text = billNumber,
            style = DDTheme.typography.monoBillPill,
            color = colors.onPrimaryFill,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

/**
 * Port of iOS BillStagePill: status dot + semantic hue (purple = live, green = passed, red = defeated).
 */
@Composable
fun DDBillStagePill(
    statusLabel: String,
    rawStatus: String?,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val s = rawStatus.orEmpty().lowercase()
    val isLive = !s.contains("passed") && !s.contains("royal") && !s.contains("failed") &&
        !s.contains("defeated") && !s.contains("withdrawn") && !s.contains("inactive")
    val tone = when {
        s.contains("inactive") -> colors.textSecondary
        s.contains("passed") || s.contains("royal") -> colors.green
        s.contains("failed") || s.contains("defeated") || s.contains("withdrawn") -> colors.red
        else -> colors.brandPurple
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = tone.copy(alpha = if (isLive) 0.16f else 0.10f),
        border = BorderStroke(1.dp, if (isLive) tone.copy(alpha = 0.45f) else colors.cardEdge),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tone),
            )
            Text(
                text = statusLabel,
                fontSize = 10.sp,
                fontWeight = if (isLive) FontWeight.Bold else FontWeight.SemiBold,
                color = tone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
