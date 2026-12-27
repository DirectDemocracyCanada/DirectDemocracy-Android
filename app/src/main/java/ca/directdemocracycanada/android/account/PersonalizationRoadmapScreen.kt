package ca.directdemocracycanada.android.account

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.ApiUser
import kotlin.math.sin

data class PersonalizationNode(
    val id: String,
    val title: String,
    val question: String,
    val category: String,
    val options: List<Pair<String, String>>,
    val requiresEmployment: Boolean = false,
)

private val personalizationNodes = listOf(
    PersonalizationNode(
        "ageRange", "Age", "What's your age range?", "The Basics",
        listOf("18-24" to "18–24", "25-34" to "25–34", "35-44" to "35–44", "45-54" to "45–54", "55-64" to "55–64", "65+" to "65+"),
    ),
    PersonalizationNode(
        "gender", "Gender", "How do you identify?", "The Basics",
        listOf("woman" to "Woman", "man" to "Man", "non_binary" to "Non-binary", "other" to "Other"),
    ),
    PersonalizationNode(
        "maritalStatus", "Marital Status", "What's your marital status?", "The Basics",
        listOf("single" to "Single", "married" to "Married / Common-law", "divorced" to "Divorced / Separated", "widowed" to "Widowed"),
    ),
    PersonalizationNode(
        "children", "Dependents", "Do you have dependent children?", "The Basics",
        listOf("none" to "No children", "yes" to "Yes, I have children"),
    ),
    PersonalizationNode(
        "income", "Income", "What's your household income range?", "Core Financials",
        listOf("<40k" to "Under $40,000", "40k-80k" to "$40,000 – $80,000", "80k-120k" to "$80,000 – $120,000", "120k-200k" to "$120,000 – $200,000", "200k+" to "$200,000+"),
    ),
    PersonalizationNode(
        "homeOwnership", "Housing", "What's your housing situation?", "Core Financials",
        listOf("rent" to "Renting", "own" to "Homeowner", "living_with_family" to "Living with family", "other" to "Other"),
    ),
    PersonalizationNode(
        "employment", "Employment", "What's your employment status?", "Employment Profile",
        listOf("employed" to "Employed", "self_employed" to "Self-employed", "student" to "Student", "retired" to "Retired", "unemployed" to "Seeking work"),
    ),
    PersonalizationNode(
        "industry", "Industry", "What's your primary industry?", "Employment Profile",
        listOf("tech" to "Technology", "healthcare" to "Healthcare", "education" to "Education", "finance" to "Finance", "trades" to "Trades & Construction", "public_sector" to "Public Sector", "retail" to "Retail & Hospitality", "energy" to "Energy & Resources", "other" to "Other"),
        requiresEmployment = true,
    ),
    PersonalizationNode(
        "employeeCount", "Company Size", "How big is the organization?", "Employment Profile",
        listOf("1-10" to "1–10 people", "11-50" to "11–50 people", "51-250" to "51–250 people", "250+" to "250+ people"),
        requiresEmployment = true,
    ),
    PersonalizationNode(
        "areaOfOperation", "Work Area", "Where does your work mainly operate?", "Employment Profile",
        listOf("local" to "Local / Municipal", "provincial" to "Provincial", "national" to "National", "international" to "International"),
        requiresEmployment = true,
    ),
)

/**
 * Winding S-curve 10-node personalization roadmap mirroring iOS PersonalizationRoadmapScreen.swift.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalizationRoadmapScreen(
    user: ApiUser?,
    onSaveField: (fieldId: String, value: String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = DDTheme.colors
    var editingNode by remember { mutableStateOf<PersonalizationNode?>(null) }
    val isEmployed = user?.employmentStatus in setOf("employed", "self_employed")
    val activeNodes = remember(isEmployed) {
        personalizationNodes.filter { !it.requiresEmployment || isEmployed }
    }
    val completedCount = activeNodes.count { currentFieldValue(it.id, user) != null }
    val progress = if (activeNodes.isNotEmpty()) completedCount.toFloat() / activeNodes.size.toFloat() else 0f

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text("Personalization Path", style = DDTheme.typography.cardTitle) },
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
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                DDCard(cornerRadius = 20.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TAILORED BILL IMPACT ENGINE", style = DDTheme.typography.statLabel, color = colors.brandPurple)
                            Text("$completedCount / ${activeNodes.size}", style = DDTheme.typography.caption, fontWeight = FontWeight.Bold, color = colors.brandPurple)
                        }
                        Text(
                            "Tap each stepping stone to personalize how bills and federal budgets affect your household.",
                            style = DDTheme.typography.bodySecondary,
                            color = colors.textSecondary,
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = colors.brandPurple,
                            trackColor = colors.secondaryBackground,
                        )
                    }
                }
            }

            itemsIndexed(activeNodes, key = { _, n -> n.id }) { idx, node ->
                val current = currentFieldValue(node.id, user)
                val isDone = current != null
                val xShift = (sin(idx * 1.05) * 44.0).dp

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        onClick = { editingNode = node },
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDone) colors.brandPurple.copy(alpha = 0.12f) else colors.cardBackground,
                        border = BorderStroke(if (isDone) 2.dp else 1.dp, if (isDone) colors.brandPurple else colors.cardEdge),
                        modifier = Modifier
                            .offset(x = xShift)
                            .fillMaxWidth(0.76f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) colors.brandPurple else colors.secondaryBackground),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isDone) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = colors.onInk, modifier = Modifier.size(18.dp))
                                } else {
                                    Text("${idx + 1}", fontWeight = FontWeight.Black, color = colors.textSecondary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(node.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text(
                                    text = current?.let { raw -> node.options.firstOrNull { it.first == raw }?.second ?: raw }
                                        ?: node.category,
                                    fontSize = 12.sp,
                                    color = if (isDone) colors.brandPurple else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    editingNode?.let { node ->
        val current = currentFieldValue(node.id, user)
        ModalBottomSheet(onDismissRequest = { editingNode = null }, containerColor = colors.background) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(node.question, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                node.options.forEach { (value, label) ->
                    val selected = current == value
                    Surface(
                        onClick = {
                            onSaveField(node.id, value)
                            editingNode = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.brandPurple.copy(alpha = 0.14f) else colors.cardBackground,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.brandPurple else colors.cardEdge),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = colors.brandPurple)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private fun currentFieldValue(fieldId: String, user: ApiUser?): String? = when (fieldId) {
    "ageRange" -> user?.ageRange
    "gender" -> user?.gender
    "maritalStatus" -> user?.maritalStatus
    "children" -> user?.hasChildren?.let { if (it) "yes" else "none" }
    "income" -> user?.incomeRange
    "homeOwnership" -> user?.homeOwnershipStatus
    "employment" -> user?.employmentStatus
    "industry" -> user?.industry
    "employeeCount" -> user?.employeeCount
    "areaOfOperation" -> user?.areaOfOperation
    else -> null
}?.takeIf { it.isNotBlank() }
