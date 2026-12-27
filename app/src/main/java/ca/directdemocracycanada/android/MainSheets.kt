package ca.directdemocracycanada.android

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tour
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDProfileAvatarStyle
import ca.directdemocracycanada.android.core.designsystem.DDProfileBeaverAvatar
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.ApiNotification
import ca.directdemocracycanada.android.core.model.ApiUser
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsSheet(
    notifications: List<ApiNotification>,
    isLoading: Boolean,
    onNotificationClick: (ApiNotification) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Notifications", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                if (notifications.any { !it.isRead }) {
                    TextButton(onClick = onMarkAllRead) {
                        Text("Mark all read", color = colors.brandPurple, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.brandPurple)
                    }
                }
                notifications.isEmpty() -> {
                    DDCard(elevation = 0.dp) {
                        Text("You're all caught up — no notifications right now.", style = DDTheme.typography.body, color = colors.textSecondary)
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(notifications, key = { it.id }) { item ->
                            DDCard(
                                backgroundColor = if (item.isRead) colors.cardBackground else colors.brandPurple.copy(alpha = 0.08f),
                                elevation = 0.dp,
                                onClick = { onNotificationClick(item) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.type.replace("_", " ").uppercase(),
                                        style = DDTheme.typography.statLabel,
                                        color = colors.brandPurple,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val ago = relativeTimeAgo(item.createdAt)
                                        if (ago.isNotEmpty()) {
                                            Text(ago, style = DDTheme.typography.caption, color = colors.textSecondary)
                                        }
                                        if (!item.isRead) {
                                            DDPillBadge("NEW", colors.brandPurple, colors.onInk)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.message, style = DDTheme.typography.bodySecondary, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoreMenuSheet(
    user: ApiUser?,
    avatarStyle: DDProfileAvatarStyle,
    onOpenProfile: () -> Unit,
    onOpenPolls: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenCompass: () -> Unit,
    onOpenTour: () -> Unit,
    onOpenInitiatives: () -> Unit,
    onOpenMpPortal: () -> Unit,
    onOpenHelp: () -> Unit,
    onSignOutConfirmed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    var confirmSignOut by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "More",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            // Section: You
            MoreSection(title = "You") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            onOpenProfile()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (user != null) {
                        DDProfileBeaverAvatar(
                            isUnlocked = user.isAvatarUnlocked,
                            style = avatarStyle,
                            progress = user.profileStrength,
                            isAuthenticated = true,
                            size = 38.dp,
                            showsPercentBadge = !user.isAvatarUnlocked,
                        )
                    } else {
                        Icon(Icons.Default.Person, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (user != null) "${user.resolvedName} · Civic record" else "Sign in / Create account",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        val sub = user?.districtName ?: user?.email ?: "Save votes & track your MP"
                        Text(text = sub, fontSize = 12.sp, color = colors.textSecondary)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400, modifier = Modifier.size(18.dp))
                }
            }

            // Section: Understand (matches iOS MoreMenuSheet)
            MoreSection(title = "Understand") {
                MoreMenuRow(
                    icon = Icons.Default.Search,
                    label = "Search",
                    subtitle = "Bills, MPs, and ridings across Canada",
                    onClick = { onDismiss(); onOpenSearch() },
                )
                HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 18.dp))
                MoreMenuRow(
                    icon = Icons.Default.Map,
                    label = "Canada map",
                    subtitle = "343 federal ridings · Pulse, Party & Income",
                    onClick = { onDismiss(); onOpenMap() },
                )
                HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 18.dp))
                MoreMenuRow(
                    icon = Icons.Default.Explore,
                    label = "Political compass",
                    subtitle = "20-question Canadian policy alignment",
                    onClick = { onDismiss(); onOpenCompass() },
                )
                HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 18.dp))
                MoreMenuRow(
                    icon = Icons.Default.Tour,
                    label = "App tour",
                    subtitle = "Quick guided walkthrough with our beaver",
                    onClick = { onDismiss(); onOpenTour() },
                )
            }

            // Section: Act more
            MoreSection(title = "Act more") {
                MoreMenuRow(
                    icon = Icons.Default.BarChart,
                    label = "All polls",
                    subtitle = "Daily national pulse & riding issues",
                    onClick = { onDismiss(); onOpenPolls() },
                )
                HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 18.dp))
                MoreMenuRow(
                    icon = Icons.Default.Campaign,
                    label = "Initiatives",
                    subtitle = "Community proposals & petitions",
                    onClick = { onDismiss(); onOpenInitiatives() },
                )
            }

            if (user?.isVerifiedMp == true || user?.isAdmin == true) {
                MoreSection(title = "Parliamentary") {
                    MoreMenuRow(
                        icon = Icons.Default.AccountBalance,
                        label = "MP Portal",
                        subtitle = "Constituent inbox, notices & vote prep",
                        onClick = { onDismiss(); onOpenMpPortal() },
                    )
                }
            }

            // Section: Help
            MoreSection(title = "Help") {
                MoreMenuRow(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    label = "Help & about",
                    subtitle = "Transparency, sources & beta feedback",
                    onClick = { onDismiss(); onOpenHelp() },
                )
                HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 18.dp))
                MoreMenuRow(
                    icon = Icons.Default.Info,
                    label = "DirectDemocracy Canada",
                    subtitle = "v${BuildConfig.VERSION_NAME} · Connected to live parliamentary ledger",
                    onClick = onDismiss,
                )
            }

            if (user != null) {
                Surface(
                    onClick = { confirmSignOut = true },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Sign out",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.red,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            containerColor = colors.cardBackground,
            title = { Text("Sign out?", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = {
                Text(
                    "Your voting record stays safely stored on your DirectDemocracy account.",
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSignOut = false
                        onDismiss()
                        onSignOutConfirmed()
                    },
                ) {
                    Text("Sign out", color = colors.red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun MoreSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = DDTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        DDCard(
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(0.dp),
            elevation = 0.dp,
        ) {
            content()
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    val colors = DDTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, fontSize = 12.sp, color = colors.textSecondary)
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400, modifier = Modifier.size(18.dp))
    }
}

private fun relativeTimeAgo(isoTimestamp: String): String {
    if (isoTimestamp.isBlank()) return ""
    val instant = runCatching { Instant.parse(isoTimestamp) }.getOrNull() ?: return ""
    val seconds = Duration.between(instant, Instant.now()).seconds.coerceAtLeast(0)
    return when {
        seconds < 60 -> "now"
        seconds < 3600 -> "${seconds / 60}m ago"
        seconds < 86400 -> "${seconds / 3600}h ago"
        seconds < 604800 -> "${seconds / 86400}d ago"
        else -> "${seconds / 604800}w ago"
    }
}
