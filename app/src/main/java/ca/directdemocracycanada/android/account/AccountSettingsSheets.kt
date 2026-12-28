package ca.directdemocracycanada.android.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDChunkyStyle
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDSecondaryButton
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.ApiUser
import ca.directdemocracycanada.android.core.model.PostalCodeDistrictLookup

private val interestTopicsCatalog = listOf(
    "Housing", "Healthcare", "Cost of Living", "Economy", "Taxes", "Climate & Energy",
    "Education", "Public Safety", "Immigration", "Infrastructure", "Foreign Policy",
    "Indigenous Affairs", "Agriculture", "Small Business", "Digital Privacy", "Defence",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditAccountSheet(
    user: ApiUser,
    resolvedDistrict: PostalCodeDistrictLookup?,
    isLookingUpDistrict: Boolean,
    isSaving: Boolean,
    errorMessage: String? = null,
    onLookupPostalCode: (String) -> Unit,
    onSave: (displayName: String, username: String, bio: String, districtId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    var displayName by remember { mutableStateOf(user.displayName) }
    var username by remember { mutableStateOf(user.username) }
    var bio by remember { mutableStateOf(user.bio.orEmpty()) }
    var postalCode by remember { mutableStateOf(user.postalCode.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Profile & Riding", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            errorMessage?.let { Text(it, style = DDTheme.typography.bodySecondary, color = colors.red) }
            OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Civic bio (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = postalCode,
                    onValueChange = { postalCode = it },
                    label = { Text("Update riding by postal code") },
                    placeholder = { Text("K1A 0A9") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onLookupPostalCode(postalCode) }, enabled = !isLookingUpDistrict && postalCode.isNotBlank()) {
                    Text(if (isLookingUpDistrict) "…" else "Lookup", color = colors.brandPurple, fontWeight = FontWeight.Bold)
                }
            }
            resolvedDistrict?.let { dist ->
                DDPillBadge("New riding: ${dist.name}", colors.green.copy(alpha = 0.16f), colors.green)
            }
            Text("Note: Riding changes are subject to a 30-day server cooldown to protect local tallies.", style = DDTheme.typography.caption, color = colors.textSecondary)

            DDChunkyButton(
                text = "Save Changes",
                isLoading = isSaving,
                onClick = { onSave(displayName, username, bio, resolvedDistrict?.id) },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhoneVerificationSheet(
    smsCodeSent: Boolean,
    isLoading: Boolean,
    errorMessage: String? = null,
    onSendCode: (String) -> Unit,
    onConfirmCode: (phone: String, code: String) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Verify Canadian Phone",
    message: String = "One-time SMS verification confirms one real Canadian per account and unlocks the Midnight Beaver avatar.",
    skipLabel: String? = null,
) {
    val colors = DDTheme.colors
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            errorMessage?.let { Text(it, style = DDTheme.typography.bodySecondary, color = colors.red) }
            Text(
                message,
                style = DDTheme.typography.bodySecondary,
                color = colors.textSecondary,
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Canadian mobile number") },
                placeholder = { Text("416-555-0199") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (smsCodeSent) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("6-digit SMS code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DDChunkyButton(
                    text = "Verify Phone",
                    isLoading = isLoading,
                    enabled = code.length >= 4,
                    onClick = { onConfirmCode(phone, code) },
                )
            } else {
                DDChunkyButton(
                    text = "Send 6-Digit SMS Code",
                    isLoading = isLoading,
                    enabled = phone.filter { it.isDigit() }.length >= 10,
                    onClick = { onSendCode(phone) },
                )
            }
            skipLabel?.let {
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(it, color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun InterestsPickerSheet(
    initialInterests: List<String>,
    isSaving: Boolean,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    var selected by remember { mutableStateOf(initialInterests.toSet()) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Your Civic Interests", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            Text("Choose the policy areas you care about most to personalize your Daily Brief and bill highlights.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                interestTopicsCatalog.forEach { topic ->
                    val active = topic in selected
                    Surface(
                        onClick = { selected = if (active) selected - topic else selected + topic },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) colors.brandPurple else colors.cardBackground,
                        border = BorderStroke(1.dp, if (active) colors.brandPurple else colors.cardEdge),
                    ) {
                        Text(
                            text = topic,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) colors.onInk else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            DDChunkyButton(
                text = "Save Interests (${selected.size})",
                isLoading = isSaving,
                onClick = { onSave(selected.toList()) },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChangePasswordSheet(
    isLoading: Boolean,
    errorMessage: String? = null,
    onSubmit: (current: String, next: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Change Password", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            errorMessage?.let { Text(it, style = DDTheme.typography.bodySecondary, color = colors.red) }
            OutlinedTextField(
                value = current,
                onValueChange = { current = it },
                label = { Text("Current password") },
                visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPasswords = !showPasswords }) {
                        Icon(
                            imageVector = if (showPasswords) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showPasswords) "Hide passwords" else "Show passwords",
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = next,
                onValueChange = { next = it },
                label = { Text("New password (8+ characters)") },
                visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            DDChunkyButton(
                text = "Update Password",
                isLoading = isLoading,
                enabled = current.isNotBlank() && next.length >= 8,
                onClick = { onSubmit(current, next) },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BetaFeedbackSheet(
    isLoading: Boolean,
    errorMessage: String? = null,
    onSubmit: (type: String, title: String, message: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Transparency & Beta Feedback", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            errorMessage?.let { Text(it, style = DDTheme.typography.bodySecondary, color = colors.red) }
            DDCard(elevation = 0.dp) {
                Text(
                    "DirectDemocracy Canada is independent and non-partisan. Parliamentary bill data is sourced from LEGISinfo, OpenParliament, provincial legislatures, Bank of Canada, and Statistics Canada.",
                    style = DDTheme.typography.bodySecondary,
                    color = colors.textSecondary,
                )
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Feedback subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Bug report, feature idea, or note") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            DDChunkyButton(
                text = "Send Feedback",
                isLoading = isLoading,
                enabled = title.isNotBlank() && message.isNotBlank(),
                onClick = { onSubmit("suggestion", title, message) },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DataManagementSheet(
    isLoading: Boolean,
    onClearAiSummaries: () -> Unit,
    onDeleteAccountConfirmed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Data Management", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            DDCard(elevation = 0.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI Personal Summaries", style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                    Text("Delete all generated personalized bill impact summaries stored on your account.", style = DDTheme.typography.caption, color = colors.textSecondary)
                    DDSecondaryButton(text = "Clear AI Summaries", enabled = !isLoading, onClick = onClearAiSummaries)
                }
            }
            DDCard(elevation = 0.dp, borderColor = colors.red.copy(alpha = 0.4f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Delete Account", style = DDTheme.typography.cardTitle, color = colors.red)
                    Text("Permanently removes your DirectDemocracy Canada account and profile data.", style = DDTheme.typography.caption, color = colors.textSecondary)
                    DDChunkyButton(text = "Delete My Account", style = DDChunkyStyle.OUTLINE, onClick = { confirmDelete = true })
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = colors.cardBackground,
            title = { Text("Delete your account permanently?", fontWeight = FontWeight.Bold, color = colors.red) },
            text = { Text("This cannot be undone. All profile details and settings will be permanently erased.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteAccountConfirmed()
                    },
                ) {
                    Text("Delete Forever", color = colors.red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}
