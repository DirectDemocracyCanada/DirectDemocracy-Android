package ca.directdemocracycanada.android

import ca.directdemocracycanada.android.notifications.AskForNotificationsOnce
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ca.directdemocracycanada.android.account.AccountScreen
import ca.directdemocracycanada.android.account.AccountViewModel
import ca.directdemocracycanada.android.account.PhoneVerificationSheet
import ca.directdemocracycanada.android.account.PersonalizationRoadmapScreen
import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.data.AuthSessionState
import ca.directdemocracycanada.android.core.designsystem.DDAppThemeMode
import ca.directdemocracycanada.android.core.designsystem.DDAppTopBar
import ca.directdemocracycanada.android.core.designsystem.DDBrandWatermarkBackground
import ca.directdemocracycanada.android.core.designsystem.DDFloatingTabBar
import ca.directdemocracycanada.android.core.designsystem.DDFloatingTabItem
import ca.directdemocracycanada.android.core.designsystem.DDProfileAvatarStyle
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.designsystem.DirectDemocracyTheme
import ca.directdemocracycanada.android.feature.auth.AuthScreen
import ca.directdemocracycanada.android.feature.bills.BillDetailScreen
import ca.directdemocracycanada.android.feature.bills.BillsScreen
import ca.directdemocracycanada.android.feature.briefing.BriefingScreen
import ca.directdemocracycanada.android.feature.home.BeaverTourOverlay
import ca.directdemocracycanada.android.feature.home.BeaverTourStep
import ca.directdemocracycanada.android.feature.home.HomeScreen
import ca.directdemocracycanada.android.feature.mp.MpScoreboardScreen
import ca.directdemocracycanada.android.feature.polls.CanadaMapScreen
import ca.directdemocracycanada.android.feature.polls.GlobalSearchSheet
import ca.directdemocracycanada.android.feature.polls.InitiativesScreen
import ca.directdemocracycanada.android.feature.polls.PollsScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable data object HomeRoute
@Serializable data object BillsRoute
@Serializable data object BriefRoute
@Serializable data object MpsRoute
@Serializable data object PollsRoute
@Serializable data object InitiativesRoute
@Serializable data class CanadaMapRoute(val ridingName: String? = null)
@Serializable data class AccountRoute(val initialTab: String = "progress")
@Serializable data object PersonalizationRoadmapRoute
@Serializable data class BillDetailRoute(val externalBillId: String, val parliamentSession: String? = null)

private data class PrimaryTab(
    val id: String,
    val label: String,
    val pageTitle: String,
    val icon: ImageVector,
    val route: Any,
    val analyticsName: String,
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var analyticsTracker: AnalyticsTracker

    private val pendingDeepLinkUri = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkUri.value = intent?.data
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val avatarStyle by mainViewModel.avatarStyle.collectAsStateWithLifecycle()
            val deepLinkUri by pendingDeepLinkUri.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                DDAppThemeMode.SYSTEM -> isSystemInDarkTheme()
                DDAppThemeMode.LIGHT -> false
                DDAppThemeMode.DARK -> true
            }
            DirectDemocracyTheme(
                darkTheme = darkTheme,
                accentStyle = avatarStyle,
            ) {
                DirectDemocracyAppRoot(
                    analyticsTracker = analyticsTracker,
                    avatarStyle = avatarStyle,
                    pendingDeepLinkUri = deepLinkUri,
                    onDeepLinkConsumed = { pendingDeepLinkUri.value = null },
                    mainViewModel = mainViewModel,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { pendingDeepLinkUri.value = it }
    }
}

@Composable
private fun DirectDemocracyAppRoot(
    analyticsTracker: AnalyticsTracker,
    avatarStyle: DDProfileAvatarStyle,
    pendingDeepLinkUri: Uri?,
    onDeepLinkConsumed: () -> Unit,
    mainViewModel: MainViewModel,
) {
    val sessionState by mainViewModel.sessionState.collectAsStateWithLifecycle()
    val openSignInRequested by mainViewModel.openSignInRequested.collectAsStateWithLifecycle()
    val phonePromptPending by mainViewModel.phonePromptPending.collectAsStateWithLifecycle()
    val colors = DDTheme.colors

    when (val session = sessionState) {
        AuthSessionState.Loading -> {
            SystemBarAppearance(darkIcons = false)
            Box(
                modifier = Modifier.fillMaxSize().background(colors.welcomeIndigo),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colors.onInk)
            }
        }

        AuthSessionState.Unauthenticated -> {
            AuthScreen(
                startAtSignIn = openSignInRequested,
                onInitialStageConsumed = mainViewModel::consumeSignInRequest,
            )
        }

        AuthSessionState.Guest, is AuthSessionState.Authenticated -> {
            val overlayState by mainViewModel.overlayState.collectAsStateWithLifecycle()
            MainShell(
                session = session,
                overlayState = overlayState,
                avatarStyle = avatarStyle,
                analyticsTracker = analyticsTracker,
                pendingDeepLinkUri = pendingDeepLinkUri,
                onDeepLinkConsumed = onDeepLinkConsumed,
                onLoadNotifications = mainViewModel::loadNotifications,
                onMarkNotificationRead = mainViewModel::markNotificationRead,
                onMarkAllNotificationsRead = mainViewModel::markAllNotificationsRead,
                onRequireSignIn = mainViewModel::requestSignIn,
                onSignOut = mainViewModel::signOut,
                phonePromptPending = phonePromptPending,
                onPhonePromptDone = mainViewModel::finishPhonePrompt,
            )
        }
    }
}

@Composable
private fun MainShell(
    session: AuthSessionState,
    overlayState: ShellOverlayState,
    avatarStyle: DDProfileAvatarStyle,
    analyticsTracker: AnalyticsTracker,
    pendingDeepLinkUri: Uri?,
    onDeepLinkConsumed: () -> Unit,
    onLoadNotifications: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onMarkAllNotificationsRead: () -> Unit,
    onRequireSignIn: () -> Unit,
    onSignOut: () -> Unit,
    phonePromptPending: Boolean?,
    onPhonePromptDone: () -> Unit,
) {
    val navController = rememberNavController()
    val colors = DDTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showGlobalSearchSheet by remember { mutableStateOf(false) }
    var openCompassOnHome by remember { mutableStateOf(false) }
    var openMpPortalExternal by remember { mutableStateOf(false) }
    var openMpNameExternal by remember { mutableStateOf<String?>(null) }
    var activeTourStep by remember { mutableStateOf<BeaverTourStep?>(null) }

    val primaryTabs = remember {
        listOf(
            PrimaryTab("home", "Home", "", Icons.Default.Home, HomeRoute, "home"),
            PrimaryTab("bills", "Bills", "Parliamentary Bills", Icons.Default.Description, BillsRoute, "bills"),
            PrimaryTab("brief", "Brief", "Daily Brief", Icons.Default.Newspaper, BriefRoute, "brief"),
            PrimaryTab("mps", "MPs", "MP Scoreboard", Icons.Default.Groups, MpsRoute, "score"),
        )
    }

    val floatingItems = remember(primaryTabs) {
        primaryTabs.map { DDFloatingTabItem(it.id, it.label, it.icon) } +
            DDFloatingTabItem("more", "More", Icons.Default.MoreHoriz)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    // hasRoute matches on the serializer's name; class names are renamed by R8 in release builds.
    val activeTab = primaryTabs.firstOrNull { backStackEntry?.destination?.hasRoute(it.route::class) == true }
    val isPrimaryShell = activeTab != null
    val authedUser = (session as? AuthSessionState.Authenticated)?.user
    val isAuthenticated = authedUser != null
    // Offered once, right after sign-up (iOS shows the same step). Skippable; Account settings has it too.
    val showPhonePrompt = isAuthenticated && phonePromptPending == true && authedUser?.isVerified != true
    if (showPhonePrompt) {
        val accountVm: AccountViewModel = hiltViewModel()
        val accountState by accountVm.uiState.collectAsStateWithLifecycle()
        PhoneVerificationSheet(
            smsCodeSent = accountState.smsCodeSent,
            isLoading = accountState.isLoading,
            errorMessage = accountState.errorMessage,
            onSendCode = accountVm::sendSmsCode,
            onConfirmCode = { phone, code -> accountVm.confirmSmsCode(phone, code, onPhonePromptDone) },
            onDismiss = {
                accountVm.clearBanner()
                onPhonePromptDone()
            },
            title = "Add your phone number",
            message = "We'll text a 6-digit code. It confirms one real Canadian per account and adds two-factor security. Standard messaging rates may apply.",
            skipLabel = "Not right now",
        )
    }
    // Wait until the phone step is done so the two prompts don't stack.
    AskForNotificationsOnce(enabled = isAuthenticated && phonePromptPending == false)
    val isDarkBandTab = activeTab != null
    val useDarkStatusBarIcons = !(isDarkBandTab || colors.isDark)
    SystemBarAppearance(darkIcons = useDarkStatusBarIcons)

    fun navigateToTab(tab: PrimaryTab) {
        val from = activeTab?.analyticsName ?: "other"
        analyticsTracker.track(AnalyticsEvent.TabSwitched(to = tab.analyticsName, from = from))
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun handleAppLink(path: String, session: String?) {
        when (val link = parseAppLink(path, session)) {
            AppLink.Home -> navigateToTab(primaryTabs[0])
            AppLink.Bills -> navigateToTab(primaryTabs[1])
            AppLink.Brief -> navigateToTab(primaryTabs[2])
            AppLink.Mps -> navigateToTab(primaryTabs[3])
            AppLink.Polls -> navController.navigate(PollsRoute)
            AppLink.Initiatives -> navController.navigate(InitiativesRoute)
            is AppLink.Bill -> navController.navigate(BillDetailRoute(link.id, link.session))
            is AppLink.Mp -> {
                openMpNameExternal = link.slug
                navigateToTab(primaryTabs[3])
            }
            is AppLink.Map -> navController.navigate(CanadaMapRoute(link.riding))
            is AppLink.Account -> navController.navigate(AccountRoute(link.tab))
            null -> Unit
        }
    }

    LaunchedEffect(pendingDeepLinkUri) {
        val uri = pendingDeepLinkUri ?: return@LaunchedEffect
        // directdemocracy://polls puts "polls" in the host; website links put it in the path.
        val path = if (uri.scheme == "directdemocracy") "/${uri.host.orEmpty()}${uri.path.orEmpty()}" else uri.path.orEmpty()
        handleAppLink(path, uri.sessionParam())
        onDeepLinkConsumed()
    }

    DDBrandWatermarkBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (isPrimaryShell) {
                    DDAppTopBar(
                        isHome = activeTab!!.id == "home",
                        pageTitle = activeTab.pageTitle,
                        isAuthenticated = isAuthenticated,
                        isDarkBand = isDarkBandTab,
                        unreadNotificationCount = overlayState.unreadNotificationCount,
                        avatarStyle = avatarStyle,
                        avatarUnlocked = authedUser?.isAvatarUnlocked ?: false,
                        avatarProgress = authedUser?.profileStrength ?: 0f,
                        onProfileClick = {
                            if (isAuthenticated) {
                                navController.navigate(AccountRoute("progress"))
                            } else {
                                onRequireSignIn()
                            }
                        },
                        onSecondaryActionClick = if (activeTab.id == "home" && isAuthenticated) {
                            {
                                onLoadNotifications()
                                showNotificationsSheet = true
                            }
                        } else if (activeTab.id == "bills" || activeTab.id == "mps") {
                            null // these tabs have their own search; two search buttons was confusing
                        } else {
                            { showGlobalSearchSheet = true }
                        },
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                onOpenBill = { extId, sess -> navController.navigate(BillDetailRoute(extId, sess)) },
                                onOpenAllBills = { navigateToTab(primaryTabs[1]) },
                                onOpenPolls = { navController.navigate(PollsRoute) },
                                onOpenBrief = { navigateToTab(primaryTabs[2]) },
                                onOpenMps = { navigateToTab(primaryTabs[3]) },
                                onRequireSignIn = onRequireSignIn,
                                openCompassExternal = openCompassOnHome,
                                onCompassExternalConsumed = { openCompassOnHome = false },
                            )
                        }
                        composable<BillsRoute> {
                            BillsScreen(
                                onOpenBill = { extId, sess -> navController.navigate(BillDetailRoute(extId, sess)) },
                            )
                        }
                        composable<BillDetailRoute> { entry ->
                            val route = entry.toRoute<BillDetailRoute>()
                            BillDetailScreen(
                                externalBillId = route.externalBillId,
                                parliamentSession = route.parliamentSession,
                                onBack = { navController.popBackStack() },
                                onRequireSignIn = onRequireSignIn,
                            )
                        }
                        composable<BriefRoute> {
                            BriefingScreen(onRequireSignIn = onRequireSignIn)
                        }
                        composable<MpsRoute> {
                            MpScoreboardScreen(
                                onOpenBill = { extId, sess -> navController.navigate(BillDetailRoute(extId, sess)) },
                                onOpenBills = { navigateToTab(primaryTabs[1]) },
                                onRequireSignIn = onRequireSignIn,
                                openPortalExternal = openMpPortalExternal,
                                onPortalExternalConsumed = { openMpPortalExternal = false },
                                openMpNameExternal = openMpNameExternal,
                                onMpNameExternalConsumed = { openMpNameExternal = null },
                            )
                        }
                        composable<PollsRoute> {
                            PollsScreen(
                                onBack = { navController.popBackStack() },
                                onRequireSignIn = onRequireSignIn,
                            )
                        }
                        composable<InitiativesRoute> {
                            InitiativesScreen(
                                onBack = { navController.popBackStack() },
                                onRequireSignIn = onRequireSignIn,
                            )
                        }
                        composable<CanadaMapRoute> { entry ->
                            val route = entry.toRoute<CanadaMapRoute>()
                            CanadaMapScreen(
                                initialRidingName = route.ridingName,
                                onOpenMp = { mpName ->
                                    openMpNameExternal = mpName
                                    navigateToTab(primaryTabs[3])
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable<AccountRoute> { entry ->
                            val route = entry.toRoute<AccountRoute>()
                            AccountScreen(
                                equippedAvatarStyle = avatarStyle,
                                initialTab = route.initialTab,
                                onOpenBill = { extId, sess -> navController.navigate(BillDetailRoute(extId, sess)) },
                                onOpenRoadmap = { navController.navigate(PersonalizationRoadmapRoute) },
                                onRequireSignIn = {
                                    navController.popBackStack()
                                    onRequireSignIn()
                                },
                                onSignOut = {
                                    navController.popBackStack()
                                    onSignOut()
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable<PersonalizationRoadmapRoute> {
                            val accountVm: AccountViewModel = hiltViewModel()
                            val accountState by accountVm.uiState.collectAsStateWithLifecycle()
                            PersonalizationRoadmapScreen(
                                user = accountState.user ?: authedUser,
                                onSaveField = accountVm::saveDemographicField,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }

                    if (isPrimaryShell) {
                        DDFloatingTabBar(
                            items = floatingItems,
                            selectedId = activeTab!!.id,
                            onSelect = { item ->
                                if (item.id == "more") {
                                    showMoreSheet = true
                                } else {
                                    primaryTabs.firstOrNull { it.id == item.id }?.let(::navigateToTab)
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            activeTourStep?.let { step ->
                BeaverTourOverlay(
                    step = step,
                    onNext = {
                        val next = step.next()
                        if (next == BeaverTourStep.EXPLAIN_SUMMARY) {
                            navigateToTab(primaryTabs[1])
                        }
                        if (next != null) {
                            analyticsTracker.track(AnalyticsEvent.BeaverTourStep(next.analyticsId))
                            activeTourStep = next
                        } else {
                            analyticsTracker.track(AnalyticsEvent.BeaverTourCompleted)
                            activeTourStep = null
                        }
                    },
                    onSkip = {
                        analyticsTracker.track(AnalyticsEvent.BeaverTourSkipped(step.analyticsId))
                        activeTourStep = null
                    },
                )
            }
        }
    }

    if (showMoreSheet) {
        MoreMenuSheet(
            user = authedUser,
            avatarStyle = avatarStyle,
            onOpenProfile = {
                if (authedUser != null) {
                    navController.navigate(AccountRoute("progress"))
                } else {
                    onRequireSignIn()
                }
            },
            onOpenPolls = { navController.navigate(PollsRoute) },
            onOpenSearch = { showGlobalSearchSheet = true },
            onOpenMap = { navController.navigate(CanadaMapRoute()) },
            onOpenCompass = {
                navigateToTab(primaryTabs[0])
                openCompassOnHome = true
            },
            onOpenTour = {
                navigateToTab(primaryTabs[0])
                analyticsTracker.track(AnalyticsEvent.BeaverTourAccepted)
                analyticsTracker.track(AnalyticsEvent.BeaverTourStep(BeaverTourStep.WAVE_IN.analyticsId))
                activeTourStep = BeaverTourStep.WAVE_IN
            },
            onOpenInitiatives = { navController.navigate(InitiativesRoute) },
            onOpenMpPortal = {
                navigateToTab(primaryTabs[3])
                openMpPortalExternal = true
            },
            onOpenHelp = {
                navController.navigate(AccountRoute("settings"))
            },
            onSignOutConfirmed = onSignOut,
            onDismiss = { showMoreSheet = false },
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = overlayState.notifications,
            isLoading = overlayState.isLoadingNotifications,
            onNotificationClick = { notification ->
                if (!notification.isRead) onMarkNotificationRead(notification.id)
                notification.link?.takeIf { it.isNotBlank() }?.let { link ->
                    showNotificationsSheet = false
                    val uri = Uri.parse(link)
                    handleAppLink(uri.path.orEmpty(), uri.sessionParam())
                }
            },
            onMarkAllRead = onMarkAllNotificationsRead,
            onDismiss = { showNotificationsSheet = false },
        )
    }

    if (showGlobalSearchSheet) {
        GlobalSearchSheet(
            onOpenBill = { extId -> navController.navigate(BillDetailRoute(extId)) },
            onOpenMp = { mpName ->
                openMpNameExternal = mpName
                navigateToTab(primaryTabs[3])
            },
            onOpenMap = { riding -> navController.navigate(CanadaMapRoute(riding)) },
            onOpenPolls = { navController.navigate(PollsRoute) },
            onDismiss = { showGlobalSearchSheet = false },
        )
    }
}

@Composable
private fun SystemBarAppearance(darkIcons: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkIcons
        }
    }
}

// getQueryParameter throws on opaque links like "directdemocracy:bills" (no "//"),
// which any page or app can send us.
private fun Uri.sessionParam(): String? = if (isHierarchical) getQueryParameter("session") else null
