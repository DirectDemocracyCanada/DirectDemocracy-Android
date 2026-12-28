package ca.directdemocracycanada.android.feature.mp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDLedgerProgressBar
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.ApiMp
import ca.directdemocracycanada.android.core.model.MpPartyPalette
import coil3.compose.SubcomposeAsyncImage

/**
 * Port of iOS MPAvatar: circular MP portrait with party-colored initials fallback.
 */
@Composable
internal fun MpAvatar(
    mp: ApiMp,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val partyColor = Color(MpPartyPalette.colorHex(mp.party))
    val initials = remember(mp.name) {
        mp.name.trim()
            .split(Regex("\\s+"))
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifEmpty { "?" }
    }

    @Composable
    fun InitialsBadge() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(partyColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                fontSize = (size.value * 0.35f).sp,
                fontWeight = FontWeight.Bold,
                color = partyColor,
            )
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    ) {
        if (!mp.photoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = mp.photoUrl,
                contentDescription = mp.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { InitialsBadge() },
                error = { InitialsBadge() },
            )
        } else {
            InitialsBadge()
        }
    }
}

/**
 * Port of iOS MPBoardYourMPCard (MPBoardComponents.swift):
 * Hero card featuring portrait, role, party dot, large 44sp tabular alignment score
 * with progress bar (or unrated CTA), and 3 compact stat tiles.
 */
@Composable
internal fun MpBoardYourMpCard(
    mp: ApiMp,
    rank: Int?,
    totalMps: Int,
    onOpen: () -> Unit,
    onVoteBills: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val partyColor = Color(MpPartyPalette.colorHex(mp.party))
    val voters = mp.voterCount ?: 0

    DDCard(
        modifier = modifier,
        cornerRadius = DDTheme.spacing.heroCardCorner,
        elevation = if (colors.isDark) 0.dp else 8.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MpAvatar(mp = mp, size = 56.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = mp.name,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    mp.details?.parliamentaryRole?.trim()?.takeIf { it.isNotEmpty() }?.let { role ->
                        Text(
                            text = role,
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(partyColor),
                        )
                        Text(
                            text = listOfNotNull(MpPartyPalette.shortCode(mp.party), mp.district).joinToString(" · "),
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open MP profile",
                    tint = colors.slate400,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (mp.isRated && mp.score != null) {
                val score = mp.score!!.toInt().coerceIn(0, 100)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "$score",
                                fontSize = 42.sp,
                                lineHeight = 44.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "/ 100",
                                fontSize = 14.sp,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Matches their area",
                                fontSize = 12.sp,
                                color = colors.textSecondary,
                            )
                            if (rank != null) {
                                Text(
                                    text = "#$rank of ${totalMps.coerceAtLeast(1)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    }
                    DDLedgerProgressBar(fraction = score / 100f)
                    Text(
                        text = if (voters == 1) "Based on 1 voter in ${mp.district ?: "your riding"}"
                        else "Based on $voters voters in ${mp.district ?: "your riding"}",
                        fontSize = 12.sp,
                        color = if (voters < 5) colors.closingSoon else colors.textSecondary,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "No score yet",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "An MP gets a score once 10 verified people in ${mp.district ?: "their riding"} have voted. Vote on open bills to help start it.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = colors.textSecondary,
                    )
                    Surface(
                        onClick = onVoteBills,
                        shape = RoundedCornerShape(999.dp),
                        color = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 11.dp)) {
                            Text(
                                text = "Vote on open bills",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryFill,
                            )
                        }
                    }
                }
            }

            // Optional 3-tile stats strip from enriched profile
            val tiles = buildList {
                mp.stats?.alignment?.takeIf { it.isNotBlank() }?.let { add(it to "Agrees with area") }
                mp.stats?.participation?.takeIf { it.isNotBlank() }?.let { add(it to "Shows up") }
                mp.stats?.votedCount?.let { add("$it" to "Bills tracked") }
            }
            if (tiles.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tiles.forEach { (value, label) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.secondaryBackground)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = value,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                maxLines = 2,
                                lineHeight = 14.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Port of iOS MPBoardRow: compact grouped ledger row inside a shared DDLedgerGroupCard.
 */
@Composable
internal fun MpBoardRow(
    mp: ApiMp,
    rank: Int?,
    isYours: Boolean,
    onClick: () -> Unit,
) {
    val colors = DDTheme.colors
    val voters = mp.voterCount ?: 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isYours) colors.brandPurple.copy(alpha = 0.09f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (rank != null) {
            Text(
                text = "$rank",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary,
                modifier = Modifier.widthIn(min = 22.dp),
            )
        }
        MpAvatar(mp = mp, size = 40.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = mp.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = buildString {
                append(listOfNotNull(MpPartyPalette.shortCode(mp.party), mp.district).joinToString(" · "))
                if (isYours) append(" · your MP")
            }
            Text(
                text = sub,
                fontSize = 12.sp,
                color = if (isYours) colors.brandPurple else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (mp.isRated && mp.score != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${mp.score!!.toInt()}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (voters == 1) "1 voter" else "$voters voters",
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                )
            }
        } else {
            Text(
                text = "No score yet",
                fontSize = 12.sp,
                color = colors.textSecondary,
            )
        }
    }
}

/**
 * Port of iOS MPBoardActionRow: quick-jump action row under Your MP card.
 */
@Composable
internal fun MpBoardActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    count: Int? = null,
    onClick: () -> Unit,
) {
    val colors = DDTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.brandPurple.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.brandPurple, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (count != null) {
            Text(
                text = "$count",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colors.slate400,
            modifier = Modifier.size(16.dp),
        )
    }
}
