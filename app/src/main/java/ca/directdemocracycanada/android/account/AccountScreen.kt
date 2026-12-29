package ca.directdemocracycanada.android.account

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.directdemocracycanada.android.core.designsystem.DDAppThemeMode
import ca.directdemocracycanada.android.core.designsystem.DDBillNumberTile
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCapsuleSwitch
import ca.directdemocracycanada.android.core.designsystem.DDLedgerDivider
import ca.directdemocracycanada.android.core.designsystem.DDLedgerGroupCard
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDProfileAvatarStyle
import ca.directdemocracycanada.android.core.designsystem.DDProfileBeaverAvatar
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.XpSummary

private enum class AccountTab(val label: String) {
    PROGRESS("Progress"),
    ACTIVITIES("Activities"),
    SETTINGS("Settings"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    equippedAvatarStyle: DDProfileAvatarStyle,
    initialTab: String = "progress",
    onOpenBill: (String, String?) -> Unit,
    onOpenRoadmap: () -> Unit,
    onRequireSignIn: () -> Unit = {},
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val analyticsConsent by viewModel.analyticsConsent.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var activeTab by remember {
        mutableStateOf(
            when (initialTab.lowercase()) {
                "activities" -> AccountTab.ACTIVITIES
                "settings" -> AccountTab.SETTINGS
                else -> AccountTab.PROGRESS
            },
        )
    }
    var showEditSheet by remember { mutableStateOf(false) }
    var showPhoneSheet by remember { mutableStateOf(false) }
    var showInterestsSheet by remember { mutableStateOf(false) }
    var showPasswordSheet by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }
    var showDataSheet by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    val phoneAlerts by viewModel.phoneAlerts.collectAsStateWithLifecycle()

    LaunchedEffect(state.exportedCsv) {
        val csv = state.exportedCsv ?: return@LaunchedEffect
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "DirectDemocracy Canada — My Civic Record")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "Export Civic Record CSV"))
        viewModel.clearExportedCsv()
    }

    val user = state.user

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(if (user != null) "Your Account" else "Help & Settings", style = DDTheme.typography.cardTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textPrimary,
                    navigationIconContentColor = colors.textPrimary,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (user == null) {
                // Guest-friendly Settings & Transparency view
                item {
                    DDCard(cornerRadius = 22.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Browsing as Guest", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
                            Text(
                                "Sign in to record votes on your permanent civic ledger, match with your MP, and unlock beaver avatar themes.",
                                style = DDTheme.typography.bodySecondary,
                                color = colors.textSecondary,
                            )
                            DDChunkyButton(text = "Sign In or Create Account", onClick = onRequireSignIn)
                        }
                    }
                }
                item {
                    DDCard(cornerRadius = 18.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("APPEARANCE", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                            DDLedgerCapsuleSwitch(
                                options = DDAppThemeMode.entries.map { it to it.label },
                                selected = themeMode,
                                onSelect = viewModel::setThemeMode,
                                onDarkBand = false,
                            )
                        }
                    }
                }
                item {
                    DDCard(cornerRadius = 18.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("PRIVACY & TRANSPARENCY", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                            ToggleRow("Anonymous product analytics", analyticsConsent) {
                                viewModel.setAnalyticsConsent(it)
                            }
                            HorizontalDivider(color = colors.borderSubtle)
                            Text(
                                "DirectDemocracy Canada is independent and non-partisan. Parliamentary bill data is sourced from LEGISinfo, OpenParliament, provincial legislatures, Bank of Canada, and Statistics Canada.",
                                style = DDTheme.typography.bodySecondary,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
                item {
                    DDCard(cornerRadius = 18.dp, contentPadding = PaddingValues(0.dp)) {
                        SettingsRow(Icons.Default.Description, "Terms & Privacy Policy", "directdemocracycanada.ca") {
                            runCatching { uriHandler.openUri("https://www.directdemocracycanada.ca/privacy") }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
                return@LazyColumn
            }

            // Identity Hero Card
            item {
                DDCard(cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DDProfileBeaverAvatar(
                            isAuthenticated = true,
                            isUnlocked = user.isAvatarUnlocked,
                            style = equippedAvatarStyle,
                            progress = user.profileStrength,
                            size = 62.dp,
                            showsPercentBadge = !user.isAvatarUnlocked,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(user.resolvedName, fontSize = 20.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
                            Text("@${user.username} · ${user.email}", style = DDTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (user.isVerified) {
                                    DDPillBadge("Verified", colors.green.copy(alpha = 0.16f), colors.green)
                                }
                                if (user.isPremium) {
                                    DDPillBadge("Pro Beta", colors.brandPurple.copy(alpha = 0.16f), colors.brandPurple)
                                }
                                user.districtName?.let {
                                    DDPillBadge(it, colors.secondaryBackground, colors.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            state.statusMessage?.let { msg ->
                item { Text(msg, style = DDTheme.typography.bodySecondary, color = colors.green, fontWeight = FontWeight.SemiBold) }
            }
            state.errorMessage?.let { err ->
                item { Text(err, style = DDTheme.typography.bodySecondary, color = colors.red, fontWeight = FontWeight.SemiBold) }
            }

            // 3-Tab Underline Bar (matching iOS AccountView mainTabBar)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AccountTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeTab = tab }
                                    .padding(top = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .background(if (selected) colors.brandPurple else androidx.compose.ui.graphics.Color.Transparent),
                                )
                            }
                        }
                    }
                    DDLedgerDivider()
                }
            }

            when (activeTab) {
                AccountTab.PROGRESS -> {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AccountStatTile("VOTES", "${state.stats?.votesCast ?: state.voteRecords.size}", Modifier.weight(1f))
                            AccountStatTile("STREAK", "${state.stats?.streak?.currentStreak ?: 0}d", Modifier.weight(1f))
                            AccountStatTile("XP", "${state.stats?.streak?.civicCredits ?: 0}", Modifier.weight(1f))
                        }
                    }

                    state.xp?.let { xp -> item { XpCard(xp) } }

                    // Winding Personalization Path CTA
                    item {
                        DDCard(cornerRadius = 18.dp, onClick = onOpenRoadmap) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("PERSONALIZATION PATH", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                    Text("Complete your 10-step civic profile", style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                    Text("${((user?.profileStrength ?: 0f) * 100).toInt()}% strength · Unlocks tailored AI bill impacts", style = DDTheme.typography.caption, color = colors.textSecondary)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.brandPurple)
                            }
                        }
                    }

                    // 5-Style Unlockable Beaver Avatar & App Theme Board
                    item {
                        DDCard(cornerRadius = 20.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("BEAVER AVATAR & APP ACCENT THEMES", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                                Text(
                                    "Unlock civic milestones to retheme your avatar and accent color across the entire app.",
                                    style = DDTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                                DDProfileAvatarStyle.entries.forEach { style ->
                                    val unlocked = DDProfileAvatarStyle.isUnlocked(
                                        style = style,
                                        profileAvatarUnlocked = user?.isAvatarUnlocked == true,
                                        hasInterests = user?.resolvedInterests?.isNotEmpty() == true,
                                        phoneVerified = user?.isVerified == true,
                                        votesCast = state.stats?.votesCast ?: state.voteRecords.size,
                                        streakDays = state.stats?.streak?.currentStreak ?: 0,
                                        civicCredits = state.stats?.streak?.civicCredits ?: 0,
                                    )
                                    val isEquipped = style == equippedAvatarStyle
                                    val accent = style.base(colors.isDark)

                                    Surface(
                                        onClick = { if (unlocked) viewModel.equipAvatarStyle(style) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isEquipped) accent.copy(alpha = 0.14f) else colors.secondaryBackground,
                                        border = BorderStroke(if (isEquipped) 2.dp else 1.dp, if (isEquipped) accent else colors.borderSubtle),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            DDProfileBeaverAvatar(
                                                isAuthenticated = true,
                                                isUnlocked = unlocked,
                                                style = style,
                                                progress = 1f,
                                                size = 42.dp,
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(style.displayName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                                Text(
                                                    text = if (unlocked) "Unlocked · Tap to equip" else style.unlockHint,
                                                    fontSize = 12.sp,
                                                    color = if (unlocked) accent else colors.textSecondary,
                                                )
                                            }
                                            if (isEquipped) {
                                                Icon(Icons.Default.Check, contentDescription = "Equipped", tint = accent)
                                            } else if (!unlocked) {
                                                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = colors.slate400, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AccountTab.ACTIVITIES -> {
                    item {
                        DDCard(cornerRadius = 18.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Permanent Civic Record", style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                    Text("${state.voteRecords.size} votes recorded on your ledger", style = DDTheme.typography.caption, color = colors.textSecondary)
                                }
                                Surface(
                                    onClick = viewModel::exportCsv,
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.brandPurple,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, tint = colors.onInk, modifier = Modifier.size(15.dp))
                                        Text("Export CSV", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onInk)
                                    }
                                }
                            }
                        }
                    }
                    if (state.voteRecords.isEmpty()) {
                        item {
                            DDCard(elevation = 0.dp) {
                                Text("Your bill votes will appear here as soon as you cast your first ballot.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                            }
                        }
                    } else {
                        item {
                            DDLedgerGroupCard {
                                state.voteRecords.forEachIndexed { idx, rec ->
                                    if (idx > 0) DDLedgerDivider()
                                    val badgeColor = when (rec.choice.uppercase()) {
                                        "YES" -> colors.voteYes
                                        "NO" -> colors.voteNo
                                        else -> colors.voteAbstain
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenBill(rec.externalBillId ?: rec.billId, rec.parliamentSession) }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        DDBillNumberTile(billNumber = rec.externalBillId ?: rec.billId.take(6), size = 42.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rec.billTitle ?: "Parliamentary Bill", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            rec.parliamentSession?.let { Text("Session $it", fontSize = 12.sp, color = colors.textSecondary) }
                                        }
                                        DDPillBadge(rec.choice.uppercase(), badgeColor.copy(alpha = 0.16f), badgeColor)
                                    }
                                }
                            }
                        }
                    }
                }

                AccountTab.SETTINGS -> {
                    // Appearance Picker
                    item {
                        DDCard(cornerRadius = 18.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("APPEARANCE", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                DDLedgerCapsuleSwitch(
                                    options = DDAppThemeMode.entries.map { it to it.label },
                                    selected = themeMode,
                                    onSelect = viewModel::setThemeMode,
                                    onDarkBand = false,
                                )
                            }
                        }
                    }

                    // Profile & Civic Setup
                    item {
                        DDCard(cornerRadius = 18.dp, contentPadding = PaddingValues(0.dp)) {
                            SettingsRow(Icons.Default.Edit, "Edit Profile & Riding", user?.districtName ?: "Set your Canadian riding") { showEditSheet = true }
                            HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsRow(Icons.Default.Route, "Personalization Path", "10-step household & work profile") { onOpenRoadmap() }
                            HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsRow(Icons.Default.Interests, "Civic Interests", "${user?.resolvedInterests?.size ?: 0} selected") { showInterestsSheet = true }
                            HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsRow(
                                Icons.Default.PhoneAndroid,
                                "Canadian Phone Verification",
                                if (user?.isVerified == true) "Verified Citizen ✓" else "Tap to verify via SMS",
                            ) { if (user?.isVerified != true) showPhoneSheet = true }
                        }
                    }

                    // Pro Tier (Free Beta)
                    if (user?.isPremium != true) {
                        item {
                            DDCard(cornerRadius = 18.dp, borderColor = colors.brandPurple.copy(alpha = 0.35f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = colors.brandPurple)
                                        Text("DirectDemocracy Pro (Free Beta)", style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                    }
                                    Text("Unlock Personalized Daily Briefs and unlimited AI bill impact summaries free during beta.", style = DDTheme.typography.caption, color = colors.textSecondary)
                                    DDSecondaryButton(text = "Activate Free Beta Pro", onClick = viewModel::activateFreeBetaPro)
                                }
                            }
                        }
                    }

                    // Notifications & Privacy
                    item {
                        DDCard(cornerRadius = 18.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("NOTIFICATIONS & PRIVACY", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                ToggleRow("Email alerts", state.emailAlerts, viewModel::setEmailAlerts)
                                ToggleRow("Push notifications", phoneAlerts, viewModel::setPhoneAlerts)
                                ToggleRow("Anonymous product analytics", analyticsConsent) {
                                    viewModel.setAnalyticsConsent(it)
                                }
                            }
                        }
                    }

                    // Security, Feedback, Data & Sign Out
                    item {
                        DDCard(cornerRadius = 18.dp, contentPadding = PaddingValues(0.dp)) {
                            SettingsRow(Icons.Default.Lock, "Change Password", "Update your account password") { showPasswordSheet = true }
                            HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsRow(Icons.AutoMirrored.Filled.HelpOutline, "Transparency & Beta Feedback", "Sources, methodology & bug reports") { showFeedbackSheet = true }
                            HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsRow(Icons.Default.Description, "Terms & Privacy Policy", "directdemocracycanada.ca") {
                                runCatching { uriHandler.openUri("https://www.directdemocracycanada.ca/privacy") }
                            }
                            HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsRow(Icons.Default.DeleteOutline, "Data Management", "Clear AI summaries or delete account") { showDataSheet = true }
                        }
                    }

                    item {
                        Surface(
                            onClick = { confirmSignOut = true },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardBackground,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Sign out", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.red)
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            containerColor = colors.cardBackground,
            title = { Text("Sign out?", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = { Text("Your voting record stays safely stored on your DirectDemocracy account.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSignOut = false
                        onSignOut()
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

    if (showEditSheet && user != null) {
        EditAccountSheet(
            user = user,
            resolvedDistrict = state.resolvedDistrict,
            isLookingUpDistrict = state.isLookingUpDistrict,
            isSaving = state.isLoading,
            errorMessage = state.errorMessage,
            onLookupPostalCode = viewModel::lookupPostalCode,
            onSave = { name, uname, bio, distId ->
                viewModel.saveProfile(name, uname, bio, distId) { showEditSheet = false }
            },
            onDismiss = {
                viewModel.clearBanner()
                showEditSheet = false
            },
        )
    }

    if (showPhoneSheet) {
        PhoneVerificationSheet(
            smsCodeSent = state.smsCodeSent,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onSendCode = viewModel::sendSmsCode,
            onConfirmCode = { phone, code -> viewModel.confirmSmsCode(phone, code) { showPhoneSheet = false } },
            onDismiss = {
                viewModel.clearBanner()
                showPhoneSheet = false
            },
        )
    }

    if (showInterestsSheet && user != null) {
        InterestsPickerSheet(
            initialInterests = user.resolvedInterests,
            isSaving = state.isLoading,
            onSave = { list -> viewModel.saveInterests(list) { showInterestsSheet = false } },
            onDismiss = { showInterestsSheet = false },
        )
    }

    if (showPasswordSheet) {
        ChangePasswordSheet(
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onSubmit = { cur, nxt -> viewModel.changePassword(cur, nxt) { showPasswordSheet = false } },
            onDismiss = {
                viewModel.clearBanner()
                showPasswordSheet = false
            },
        )
    }

    if (showFeedbackSheet) {
        BetaFeedbackSheet(
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onSubmit = { t, title, msg -> viewModel.submitBetaFeedback(t, title, msg) { showFeedbackSheet = false } },
            onDismiss = {
                viewModel.clearBanner()
                showFeedbackSheet = false
            },
        )
    }

    if (showDataSheet) {
        DataManagementSheet(
            isLoading = state.isLoading,
            onClearAiSummaries = {
                viewModel.clearAiSummaries()
                showDataSheet = false
            },
            onDeleteAccountConfirmed = {
                showDataSheet = false
                viewModel.deleteAccount(onDeleted = onBack)
            },
            onDismiss = { showDataSheet = false },
        )
    }
}

@Composable
private fun AccountStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = DDTheme.colors
    DDCard(modifier = modifier, contentPadding = PaddingValues(14.dp), elevation = 0.dp) {
        Text(label, style = DDTheme.typography.statLabel, color = colors.textSecondary)
        Text(value, style = DDTheme.typography.statValue, color = colors.textPrimary)
    }
}

/** Total XP, level and what earned it. Same data as the website and iPhone. */
@Composable
private fun XpCard(xp: XpSummary) {
    val colors = DDTheme.colors
    val caption = DDTheme.typography.caption
    DDCard(cornerRadius = 18.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = colors.brandPurple, modifier = Modifier.size(16.dp))
                        Text("YOUR XP", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                    }
                    Text("%,d".format(xp.total), style = DDTheme.typography.displayTitle, color = colors.textPrimary)
                }
                DDPillBadge("Level ${xp.level}", colors.brandPurple.copy(alpha = 0.16f), colors.brandPurple)
            }
            LinearProgressIndicator(
                progress = { xp.levelProgress },
                modifier = Modifier.fillMaxWidth(),
                color = colors.brandPurple,
                trackColor = colors.secondaryBackground,
            )
            Text(
                "%,d XP to level %d · +%,d in the last 7 days".format(xp.nextLevelAt - xp.total, xp.level + 1, xp.last7Days),
                style = caption,
                color = colors.textSecondary,
            )
            HorizontalDivider(color = colors.borderSubtle)
            if (xp.recent.isEmpty()) {
                Text(
                    "Vote on a bill, answer a poll or hear both sides of a bill to earn XP.",
                    style = DDTheme.typography.bodySecondary,
                    color = colors.textSecondary,
                )
            }
            xp.recent.take(5).forEach { entry ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.label, style = DDTheme.typography.bodySecondary, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        entry.detail?.let {
                            Text(it, style = caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text("+${entry.amount}", style = DDTheme.typography.bodySecondary, fontWeight = FontWeight.Bold, color = colors.brandPurple)
                }
            }
            Text("XP never changes how much your vote counts.", style = caption, color = colors.textSecondary)
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val colors = DDTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text(subtitle, fontSize = 12.sp, color = colors.textSecondary)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = DDTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.brandPurple),
        )
    }
}
