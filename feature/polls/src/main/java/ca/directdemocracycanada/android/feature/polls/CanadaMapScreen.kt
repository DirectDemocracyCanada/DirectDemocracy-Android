package ca.directdemocracycanada.android.feature.polls

import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import ca.directdemocracycanada.android.core.data.AuthRepository
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.data.PollsRepository
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.DistrictMapDataEntry
import ca.directdemocracycanada.android.core.model.MpPartyPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

enum class CanadaMapMode(val label: String) {
    PARTY("Party"),
    PULSE("Riding Pulse"),
    INCOME("Median Income"),
    PARTICIPATION("Participation"),
}

data class CanadaMapUiState(
    val mode: CanadaMapMode = CanadaMapMode.PARTY,
    val selectedPulseIssue: String = "housing",
    val geometry: CanadaMapGeometry? = null,
    val districtDataByNormKey: Map<String, DistrictMapDataEntry> = emptyMap(),
    val pulseByNormKey: Map<String, Int> = emptyMap(),
    val selectedRiding: RidingPolygonFeature? = null,
    val isLoading: Boolean = true,
    /** Where the map opens and where "your area" returns: the user's province, Ontario until known. */
    val homeBox: MapBox? = null,
    /** True when we don't know the user's riding, so the screen may ask for approximate location. */
    val wantsLocation: Boolean = false,
)

@HiltViewModel
class CanadaMapViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val pollsRepository: PollsRepository,
    private val analytics: AnalyticsTracker,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CanadaMapUiState())
    val uiState: StateFlow<CanadaMapUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    private fun loadAll() {
        val t0 = System.currentTimeMillis()
        viewModelScope.launch {
            val geom = CanadaMapParser.load(appContext)
            analytics.track(AnalyticsEvent.MapFirstPaint(System.currentTimeMillis() - t0))
            val myRiding = authRepository.currentUser?.districtName?.let { findRiding(geom, it) }
            _uiState.update {
                it.copy(
                    geometry = geom,
                    isLoading = false,
                    homeBox = myRiding?.let { r -> homeBoxFor(geom, r) } ?: provinceBox(geom, ONTARIO),
                    wantsLocation = myRiding == null,
                )
            }

            pollsRepository.fetchDistrictsMapData().onSuccess { map ->
                val normMap = map.mapKeys { (k, _) -> CanadaMapParser.normalizeRidingKey(k) }
                _uiState.update { it.copy(districtDataByNormKey = normMap) }
                analytics.track(AnalyticsEvent.MapOverlaysReady(System.currentTimeMillis() - t0))
            }
            loadPulseLayer("housing")
        }
    }

    fun selectMode(mode: CanadaMapMode) {
        _uiState.update { it.copy(mode = mode) }
        if (mode == CanadaMapMode.PULSE && _uiState.value.pulseByNormKey.isEmpty()) {
            loadPulseLayer(_uiState.value.selectedPulseIssue)
        }
    }

    fun selectPulseIssue(issue: String) {
        _uiState.update { it.copy(selectedPulseIssue = issue) }
        loadPulseLayer(issue)
    }

    private fun loadPulseLayer(issue: String) {
        viewModelScope.launch {
            pollsRepository.fetchPollMapData(issue).onSuccess { map ->
                val norm = map.mapKeys { (k, _) -> CanadaMapParser.normalizeRidingKey(k) }
                _uiState.update { it.copy(pulseByNormKey = norm) }
            }
        }
    }

    fun selectRiding(riding: RidingPolygonFeature?) {
        _uiState.update { it.copy(selectedRiding = riding) }
    }

    fun focusRidingByName(name: String?) {
        if (name.isNullOrBlank()) return
        val geom = _uiState.value.geometry ?: return
        val found = findRiding(geom, name) ?: return
        _uiState.update { it.copy(selectedRiding = found, homeBox = homeBoxFor(geom, found), wantsLocation = false) }
    }

    /** Called once approximate location permission is granted: zoom to the province the phone is in. */
    fun locateApproximately() {
        viewModelScope.launch {
            val geom = _uiState.value.geometry ?: return@launch
            val loc = approximateLocation(appContext) ?: return@launch
            val p = CanadaMapParser.project(loc.longitude, loc.latitude)
            val riding = CanadaMapParser.hitTest(geom, p.x, p.y) ?: return@launch // outside Canada: stay on Ontario
            _uiState.update { it.copy(homeBox = homeBoxFor(geom, riding), wantsLocation = false) }
        }
    }

    private fun findRiding(geom: CanadaMapGeometry, name: String): RidingPolygonFeature? {
        val key = CanadaMapParser.normalizeRidingKey(name)
        return geom.ridings.firstOrNull { it.normalizedName == key || it.normalizedName.contains(key) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanadaMapScreen(
    initialRidingName: String? = null,
    onOpenMp: (String) -> Unit = {},
    onBack: () -> Unit,
    viewModel: CanadaMapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var showRidingSearchSheet by remember { mutableStateOf(false) }
    var ridingQuery by remember { mutableStateOf("") }

    LaunchedEffect(initialRidingName, state.geometry) {
        if (state.geometry != null && !initialRidingName.isNullOrBlank()) {
            viewModel.focusRidingByName(initialRidingName)
        }
    }

    fun goHome() {
        val geom = state.geometry ?: return
        val box = state.homeBox ?: return
        if (canvasSize.width == 0) return
        viewFor(geom, canvasSize.width.toFloat(), canvasSize.height.toFloat(), box).let { (s, p) -> scale = s; pan = p }
    }
    LaunchedEffect(state.homeBox, canvasSize) { goHome() }

    // Guests and users without a riding: ask once (per install) for approximate location.
    val context = LocalContext.current
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.locateApproximately()
    }
    LaunchedEffect(state.wantsLocation, state.geometry, initialRidingName) {
        if (!state.wantsLocation || state.geometry == null || !initialRidingName.isNullOrBlank()) return@LaunchedEffect
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val prefs = context.getSharedPreferences("dd_map", Context.MODE_PRIVATE)
        when {
            granted -> viewModel.locateApproximately()
            !prefs.getBoolean("asked_location", false) -> {
                prefs.edit().putBoolean("asked_location", true).apply()
                locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Canada Electoral Map", style = DDTheme.typography.cardTitle)
                        Text("343 Federal Ridings · Pinch to zoom, tap a riding", fontSize = 11.sp, color = colors.textSecondary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showRidingSearchSheet = true }) {
                        Icon(Icons.Default.Search, contentDescription = "Find a riding", tint = colors.textPrimary)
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // 4-Mode Selector Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CanadaMapMode.entries) { mode ->
                    val selected = state.mode == mode
                    Surface(
                        onClick = { viewModel.selectMode(mode) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) colors.brandPurple else colors.cardBackground,
                        border = BorderStroke(1.dp, if (selected) colors.brandPurple else colors.cardEdge),
                    ) {
                        Text(
                            text = mode.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) colors.onInk else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            if (state.mode == CanadaMapMode.PULSE) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(canadianPulseIssues.take(6), key = { it.key }) { issue ->
                        val active = state.selectedPulseIssue == issue.key
                        Surface(
                            onClick = { viewModel.selectPulseIssue(issue.key) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) colors.textPrimary else colors.secondaryBackground,
                        ) {
                            Text(
                                text = issue.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) colors.onPrimaryFill else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // Interactive 343-Riding Choropleth Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(if (colors.isDark) Color(0xFF0E131F) else Color(0xFFEAF2FA)),
            ) {
                val geometry = state.geometry
                if (state.isLoading || geometry == null) {
                    CircularProgressIndicator(
                        color = colors.brandPurple,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    val strokeCol = if (colors.isDark) Color(0xFF1F2937) else Color.White
                    val highlightCol = colors.brandPurple
                    // Built once (map coordinates) and recoloured only when data/mode change; panning just
                    // moves the canvas. Rebuilding 343 ridings' paths every frame made panning lag.
                    val ridingPaths = remember(geometry) {
                        geometry.ridings.map { riding ->
                            riding.rings.map { ring ->
                                Path().apply {
                                    ring.forEachIndexed { idx, pt -> if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) }
                                    close()
                                }
                            }
                        }
                    }
                    val ridingFills = remember(geometry, state.mode, state.districtDataByNormKey, state.pulseByNormKey) {
                        geometry.ridings.map { ridingFillColor(it, state) }
                    }
                    val fillPaint = remember { Paint().apply { isAntiAlias = false } }
                    val selectedIndex = geometry.ridings.indexOfFirst { it.name == state.selectedRiding?.name }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, panChange, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 14f)
                                    pan += panChange
                                }
                            }
                            .pointerInput(geometry, scale, pan, canvasSize) {
                                detectTapGestures { tap ->
                                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                                    val (mapX, mapY) = screenToMap(tap, canvasSize, geometry, scale, pan)
                                    CanadaMapParser.hitTest(geometry, mapX, mapY)?.let { riding ->
                                        viewModel.selectRiding(riding)
                                    }
                                }
                            },
                    ) {
                        val mapW = (geometry.maxX - geometry.minX).coerceAtLeast(1f)
                        val mapH = (geometry.maxY - geometry.minY).coerceAtLeast(1f)
                        val baseScale = minOf((size.width - 24f) / mapW, (size.height - 24f) / mapH)
                        val effScale = baseScale * scale
                        val baseOffX = (size.width - mapW * baseScale) / 2f
                        val baseOffY = (size.height - mapH * baseScale) / 2f
                        // screen = map * effScale + t: same mapping as screenToMap, as one canvas transform.
                        val tx = (baseOffX - geometry.minX * baseScale - size.width / 2f) * scale + size.width / 2f + pan.x
                        val ty = (baseOffY - geometry.minY * baseScale - size.height / 2f) * scale + size.height / 2f + pan.y
                        // Width 0 = 1px hairline: far cheaper to draw than a scaled stroke; thicker once zoomed in.
                        val outline = if (scale < 2f) 0f else 1.4f / effScale
                        withTransform({
                            translate(tx, ty)
                            scale(effScale, effScale, pivot = Offset.Zero)
                        }) {
                            // Fills without anti-aliasing (much cheaper on the GPU); the outlines cover the edges.
                            drawIntoCanvas { canvas ->
                                ridingPaths.forEachIndexed { i, paths ->
                                    fillPaint.color = ridingFills[i]
                                    for (path in paths) canvas.drawPath(path, fillPaint)
                                }
                            }
                            ridingPaths.forEach { paths ->
                                for (path in paths) drawPath(path, color = strokeCol, style = Stroke(width = outline))
                            }
                            selectedIndex.takeIf { it >= 0 }?.let { i ->
                                for (path in ridingPaths[i]) drawPath(path, color = highlightCol, style = Stroke(width = 3.2f / effScale))
                            }
                        }
                    }

                    // Zoom & Reset Controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = { scale = (scale * 1.6f).coerceAtMost(14f) },
                            shape = CircleShape,
                            color = colors.cardBackground,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = colors.textPrimary)
                            }
                        }
                        Surface(
                            onClick = {
                                scale = (scale / 1.6f).coerceAtLeast(1f)
                                if (scale <= 1.05f) pan = Offset.Zero
                            },
                            shape = CircleShape,
                            color = colors.cardBackground,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = colors.textPrimary)
                            }
                        }
                        Surface(
                            onClick = { goHome() },
                            shape = CircleShape,
                            color = colors.cardBackground,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.MyLocation, contentDescription = "Your area", tint = colors.brandPurple)
                            }
                        }
                    }

                    // Compact Legend Pill (cleared from right-hand zoom controls)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardBackground.copy(alpha = 0.94f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, end = 72.dp, bottom = 16.dp),
                    ) {
                        Text(
                            text = when (state.mode) {
                                CanadaMapMode.PARTY -> "LPC Red · CPC Blue · BQ Cyan · NDP Orange · GPC Green"
                                CanadaMapMode.PULSE -> "Green (Low) → Amber (Moderate) → Red (Critical)"
                                CanadaMapMode.INCOME -> "Light ($55k) → Deep Indigo ($120k+ median)"
                                CanadaMapMode.PARTICIPATION -> "Light → Deep Purple (Active Citizen Participation)"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }

    // District Scorecard Sheet when a riding is tapped
    state.selectedRiding?.let { riding ->
        val entry = state.districtDataByNormKey[riding.normalizedName]
        val pulseVal = state.pulseByNormKey[riding.normalizedName]
        ModalBottomSheet(onDismissRequest = { viewModel.selectRiding(null) }, containerColor = colors.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(riding.name, fontSize = 21.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry?.party?.let { party ->
                        val pColor = Color(MpPartyPalette.colorHex(party))
                        DDPillBadge(MpPartyPalette.shortCode(party), pColor.copy(alpha = 0.16f), pColor)
                    }
                    riding.medianIncome?.let { inc ->
                        DDPillBadge(
                            text = String.format(Locale.CANADA, "Median $%,d", inc),
                            backgroundColor = colors.brandPurple.copy(alpha = 0.14f),
                            contentColor = colors.brandPurple,
                        )
                    }
                }

                DDCard(cornerRadius = 18.dp, elevation = 0.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        entry?.mp?.let { mpName ->
                            Text("MEMBER OF PARLIAMENT", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                            Text(mpName, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("CITIZEN VOTES", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                Text("${entry?.votes ?: 0}", style = DDTheme.typography.statValue, color = colors.textPrimary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("PARTICIPATION", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                Text("${entry?.participation ?: 0}%", style = DDTheme.typography.statValue, color = colors.brandPurple)
                            }
                            if (pulseVal != null) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ISSUE URGENCY", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                                    Text("$pulseVal/100", style = DDTheme.typography.statValue, color = colors.streakOrange)
                                }
                            }
                        }
                        if (entry != null && entry.topIssues.isNotEmpty()) {
                            Text(
                                text = "Top local issues: ${entry.topIssues.take(3).joinToString(", ")}",
                                style = DDTheme.typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
                entry?.mp?.takeIf { it.isNotBlank() }?.let { mpName ->
                    DDSecondaryButton(
                        text = "View $mpName's MP Profile",
                        onClick = {
                            viewModel.selectRiding(null)
                            onOpenMp(mpName)
                        },
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showRidingSearchSheet) {
        val allRidings = state.geometry?.ridings.orEmpty()
        val q = ridingQuery.trim().lowercase()
        val matches = remember(allRidings, q) {
            if (q.isEmpty()) allRidings.sortedBy { it.name }.take(40)
            else allRidings.filter { it.name.lowercase().contains(q) }.sortedBy { it.name }.take(40)
        }
        ModalBottomSheet(onDismissRequest = { showRidingSearchSheet = false }, containerColor = colors.background) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Jump to a Federal Riding", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                OutlinedTextField(
                    value = ridingQuery,
                    onValueChange = { ridingQuery = it },
                    placeholder = { Text("Search 343 ridings (e.g. Oakville, Toronto)…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.brandPurple) },
                    trailingIcon = if (ridingQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { ridingQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(matches, key = { it.normalizedName }) { r ->
                        val info = state.districtDataByNormKey[r.normalizedName]
                        DDCard(
                            elevation = 0.dp,
                            onClick = {
                                showRidingSearchSheet = false
                                viewModel.selectRiding(r)
                            },
                        ) {
                            Text(r.name, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                            info?.mp?.let { mpName ->
                                Text(
                                    text = listOfNotNull(mpName, info.party).joinToString(" · "),
                                    style = DDTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ridingFillColor(riding: RidingPolygonFeature, state: CanadaMapUiState): Color {
    val entry = state.districtDataByNormKey[riding.normalizedName]
    return when (state.mode) {
        CanadaMapMode.PARTY -> {
            if (entry?.party != null) Color(MpPartyPalette.colorHex(entry.party)).copy(alpha = 0.85f)
            else Color(0xFF94A3B8).copy(alpha = 0.65f)
        }
        CanadaMapMode.PULSE -> {
            val score = state.pulseByNormKey[riding.normalizedName]
            when {
                score == null -> Color(0xFFCBD5E1).copy(alpha = 0.6f)
                score >= 75 -> Color(0xFFEF4444).copy(alpha = 0.85f)
                score >= 50 -> Color(0xFFF59E0B).copy(alpha = 0.82f)
                else -> Color(0xFF22C55E).copy(alpha = 0.80f)
            }
        }
        CanadaMapMode.INCOME -> {
            val inc = riding.medianIncome ?: return Color(0xFFCBD5E1).copy(alpha = 0.55f)
            val t = ((inc - 55_000f) / 65_000f).coerceIn(0f, 1f)
            Color(
                red = 0.78f - 0.52f * t,
                green = 0.82f - 0.55f * t,
                blue = 0.98f - 0.15f * t,
                alpha = 0.9f,
            )
        }
        CanadaMapMode.PARTICIPATION -> {
            val p = (entry?.participation ?: 0).coerceIn(0, 100) / 100f
            Color(0xFF635BFF).copy(alpha = 0.22f + 0.74f * p)
        }
    }
}

private fun screenToMap(
    tap: Offset,
    canvasSize: IntSize,
    geometry: CanadaMapGeometry,
    scale: Float,
    pan: Offset,
): Pair<Float, Float> {
    val w = canvasSize.width.toFloat()
    val h = canvasSize.height.toFloat()
    val mapW = (geometry.maxX - geometry.minX).coerceAtLeast(1f)
    val mapH = (geometry.maxY - geometry.minY).coerceAtLeast(1f)
    val baseScale = minOf((w - 24f) / mapW, (h - 24f) / mapH)
    val baseOffX = (w - mapW * baseScale) / 2f
    val baseOffY = (h - mapH * baseScale) / 2f

    val unzoomedX = (tap.x - pan.x - w / 2f) / scale + w / 2f
    val unzoomedY = (tap.y - pan.y - h / 2f) / scale + h / 2f
    val mapX = (unzoomedX - baseOffX) / baseScale + geometry.minX
    val mapY = (unzoomedY - baseOffY) / baseScale + geometry.minY
    return mapX to mapY
}
