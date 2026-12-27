package ca.directdemocracycanada.android.feature.polls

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.data.PollsRepository
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.designsystem.DDBillNumberTile
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.GlobalSearchResults
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

@Serializable
data class RecentlyViewedItem(
    val type: String, // "bill" | "mp" | "district"
    val id: String,
    val title: String,
    val subtitle: String = "",
)

data class GlobalSearchUiState(
    val query: String = "",
    val results: GlobalSearchResults = GlobalSearchResults(),
    val recent: List<RecentlyViewedItem> = emptyList(),
    val isLoading: Boolean = false,
)

@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    private val pollsRepository: PollsRepository,
    private val metadataStore: SessionMetadataStore,
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }
    private val _uiState = MutableStateFlow(GlobalSearchUiState())
    val uiState: StateFlow<GlobalSearchUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            metadataStore.getRecentlyViewedJson()?.let { raw ->
                runCatching { json.decodeFromString<List<RecentlyViewedItem>>(raw) }.getOrNull()?.let { list ->
                    _uiState.update { it.copy(recent = list) }
                }
            }
        }
    }

    fun onQueryChanged(raw: String) {
        _uiState.update { it.copy(query = raw) }
        searchJob?.cancel()
        val trimmed = raw.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(results = GlobalSearchResults(), isLoading = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(220)
            _uiState.update { it.copy(isLoading = true) }
            val normalizedQuery = canonicalizeBillQuery(trimmed)
            pollsRepository.globalSearch(normalizedQuery)
                .onSuccess { res -> _uiState.update { it.copy(isLoading = false, results = res) } }
                .onFailure { _uiState.update { it.copy(isLoading = false) } }
        }
    }

    fun recordRecent(item: RecentlyViewedItem) {
        val next = (listOf(item) + _uiState.value.recent.filterNot { it.type == item.type && it.id == item.id }).take(8)
        _uiState.update { it.copy(recent = next) }
        viewModelScope.launch {
            runCatching { metadataStore.saveRecentlyViewedJson(json.encodeToString(next)) }
        }
    }

    private fun canonicalizeBillQuery(q: String): String {
        val m = Regex("^([cs])\\s*-?\\s*(\\d+)$", RegexOption.IGNORE_CASE).matchEntire(q)
        return if (m != null) "${m.groupValues[1].uppercase()}-${m.groupValues[2]}" else q
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    onOpenBill: (String) -> Unit,
    onOpenMp: (String) -> Unit,
    onOpenMap: (String?) -> Unit,
    onOpenPolls: () -> Unit,
    onDismiss: () -> Unit,
    viewModel: GlobalSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Search Canada", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChanged,
                placeholder = { Text("Bills (C-5), MPs, ridings, or polls…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.brandPurple) },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.onQueryChanged("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.cardBackground,
                    unfocusedContainerColor = colors.cardBackground,
                    focusedBorderColor = colors.brandPurple,
                    unfocusedBorderColor = colors.cardEdge,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            LazyColumn(
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.isLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brandPurple)
                        }
                    }
                } else if (state.query.trim().length < 2) {
                    if (state.recent.isNotEmpty()) {
                        item {
                            Text("RECENTLY VIEWED", style = DDTheme.typography.statLabel, color = colors.textSecondary)
                        }
                        items(state.recent, key = { "${it.type}:${it.id}" }) { rec ->
                            DDCard(
                                elevation = 0.dp,
                                onClick = {
                                    onDismiss()
                                    when (rec.type) {
                                        "bill" -> onOpenBill(rec.id)
                                        "district" -> onOpenMap(rec.title)
                                        else -> onOpenMp(rec.title)
                                    }
                                },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.title, style = DDTheme.typography.bodySecondary, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (rec.subtitle.isNotBlank()) {
                                            Text(rec.subtitle, style = DDTheme.typography.caption, color = colors.textSecondary)
                                        }
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.slate400, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "Type at least 2 characters to search across bills, 343 MPs, ridings, and daily pulse polls.",
                                style = DDTheme.typography.bodySecondary,
                                color = colors.textSecondary,
                            )
                        }
                    }
                } else if (state.results.isEmpty) {
                    item {
                        DDCard(elevation = 0.dp) {
                            Text("No matches found for \"${state.query}\".", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                        }
                    }
                } else {
                    if (state.results.bills.isNotEmpty()) {
                        item { Text("BILLS", style = DDTheme.typography.statLabel, color = colors.brandPurple) }
                        items(state.results.bills, key = { "b-${it.id}" }) { bill ->
                            DDCard(
                                elevation = 0.dp,
                                onClick = {
                                    viewModel.recordRecent(RecentlyViewedItem("bill", bill.externalBillId, bill.title, bill.externalBillId))
                                    onDismiss()
                                    onOpenBill(bill.externalBillId)
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    DDBillNumberTile(billNumber = bill.externalBillId)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bill.title, style = DDTheme.typography.bodySecondary, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(bill.status, style = DDTheme.typography.caption, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (state.results.mps.isNotEmpty()) {
                        item { Text("MEMBERS OF PARLIAMENT", style = DDTheme.typography.statLabel, color = colors.brandPurple) }
                        items(state.results.mps, key = { "m-${it.id}" }) { mp ->
                            DDCard(
                                elevation = 0.dp,
                                onClick = {
                                    viewModel.recordRecent(RecentlyViewedItem("mp", mp.id, mp.name, listOfNotNull(mp.party, mp.district).joinToString(" · ")))
                                    onDismiss()
                                    onOpenMp(mp.name)
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = colors.brandPurple)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mp.name, style = DDTheme.typography.bodySecondary, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                        Text(listOfNotNull(mp.party, mp.district).joinToString(" · "), style = DDTheme.typography.caption, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (state.results.districts.isNotEmpty()) {
                        item { Text("FEDERAL RIDINGS", style = DDTheme.typography.statLabel, color = colors.brandPurple) }
                        items(state.results.districts, key = { "d-${it.id}" }) { dist ->
                            DDCard(
                                elevation = 0.dp,
                                onClick = {
                                    viewModel.recordRecent(RecentlyViewedItem("district", dist.id, dist.name, dist.province.orEmpty()))
                                    onDismiss()
                                    onOpenMap(dist.name)
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.Map, contentDescription = null, tint = colors.brandPurple)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dist.name, style = DDTheme.typography.bodySecondary, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                        dist.province?.let { Text(it, style = DDTheme.typography.caption, color = colors.textSecondary) }
                                    }
                                }
                            }
                        }
                    }

                    if (state.results.polls.isNotEmpty()) {
                        item { Text("POLLS", style = DDTheme.typography.statLabel, color = colors.brandPurple) }
                        items(state.results.polls, key = { "p-${it.id}" }) { poll ->
                            DDCard(
                                elevation = 0.dp,
                                onClick = {
                                    onDismiss()
                                    onOpenPolls()
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.BarChart, contentDescription = null, tint = colors.brandPurple)
                                    Text(poll.question, style = DDTheme.typography.bodySecondary, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
