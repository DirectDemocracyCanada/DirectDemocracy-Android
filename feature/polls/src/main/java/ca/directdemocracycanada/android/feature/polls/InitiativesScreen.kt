package ca.directdemocracycanada.android.feature.polls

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import ca.directdemocracycanada.android.core.data.AuthRepository
import ca.directdemocracycanada.android.core.data.PollsRepository
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDEmptyState
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.ApiInitiative
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InitiativesUiState(
    val initiatives: List<ApiInitiative> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class InitiativesViewModel @Inject constructor(
    private val pollsRepository: PollsRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(InitiativesUiState())
    val uiState: StateFlow<InitiativesUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load(isPullRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isPullRefresh && it.initiatives.isEmpty(),
                    isRefreshing = isPullRefresh,
                    errorMessage = null,
                )
            }
            pollsRepository.fetchInitiatives()
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, isRefreshing = false, initiatives = list) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = e.message) } }
        }
    }

    fun vote(id: String, choice: String, onRequireSignIn: () -> Unit) {
        if (!authRepository.isAuthenticated) {
            onRequireSignIn()
            return
        }
        viewModelScope.launch {
            pollsRepository.voteInitiative(id, choice)
                .onSuccess { load() }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    fun create(title: String, description: String, category: String, onDone: () -> Unit) {
        if (title.isBlank() || description.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            pollsRepository.createInitiative(title, description, category)
                .onSuccess {
                    _uiState.update { it.copy(isSubmitting = false) }
                    onDone()
                    load()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = e.message) }
                }
        }
    }

    val isAuthenticated: Boolean get() = authRepository.isAuthenticated
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InitiativesScreen(
    onBack: () -> Unit,
    onRequireSignIn: () -> Unit,
    viewModel: InitiativesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    var showCreateSheet by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("National") }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text("Citizen Initiatives", style = DDTheme.typography.cardTitle) },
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (!viewModel.isAuthenticated) onRequireSignIn() else showCreateSheet = true
                },
                containerColor = colors.brandPurple,
                contentColor = colors.onInk,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Propose initiative")
            }
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.brandPurple)
                }
            }

            state.initiatives.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    DDEmptyState(
                        icon = Icons.Default.Campaign,
                        title = "No citizen initiatives yet",
                        message = "Propose a policy idea or petition for fellow Canadians to support.",
                        primaryTitle = "Propose Initiative",
                        onPrimary = {
                            if (!viewModel.isAuthenticated) onRequireSignIn() else showCreateSheet = true
                        },
                    )
                }
            }

            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.load(isPullRefresh = true) },
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = spacing.screenInset, end = spacing.screenInset, top = 12.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                    state.errorMessage?.let { err ->
                        item { Text(err, style = DDTheme.typography.bodySecondary, color = colors.red) }
                    }
                    items(state.initiatives, key = { it.id }) { item ->
                        DDCard(cornerRadius = 18.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    DDPillBadge(
                                        text = (item.category ?: item.scope ?: "COMMUNITY").uppercase(),
                                        backgroundColor = colors.brandPurple.copy(alpha = 0.14f),
                                        contentColor = colors.brandPurple,
                                    )
                                    Text("${item.voteCount} votes", style = DDTheme.typography.caption, color = colors.textSecondary)
                                }
                                Text(item.title, style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                Text(item.description, style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DDSecondaryButton(
                                        text = if (item.userVote.equals("SUPPORT", true)) "Supported ✓" else "Support",
                                        onClick = { viewModel.vote(item.id, "SUPPORT", onRequireSignIn) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    DDSecondaryButton(
                                        text = if (item.userVote.equals("OPPOSE", true)) "Opposed ✓" else "Oppose",
                                        onClick = { viewModel.vote(item.id, "OPPOSE", onRequireSignIn) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(onDismissRequest = { showCreateSheet = false }, containerColor = colors.background) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Propose a Citizen Initiative", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                state.errorMessage?.let { err ->
                    Text(err, style = DDTheme.typography.bodySecondary, color = colors.red)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Initiative title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g. Housing, Healthcare, Economy)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Describe the change you want Parliament to consider") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                DDChunkyButton(
                    text = "Publish Initiative",
                    isLoading = state.isSubmitting,
                    enabled = title.isNotBlank() && description.isNotBlank(),
                    onClick = {
                        viewModel.create(title, description, category) {
                            title = ""
                            description = ""
                            showCreateSheet = false
                        }
                    },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
