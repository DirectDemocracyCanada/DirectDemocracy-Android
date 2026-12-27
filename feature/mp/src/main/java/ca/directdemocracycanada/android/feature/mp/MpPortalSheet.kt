package ca.directdemocracycanada.android.feature.mp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCapsuleSwitch
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDTheme
import ca.directdemocracycanada.android.core.model.MpInboxThread

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MpPortalSheet(
    threads: List<MpInboxThread>,
    isLoading: Boolean,
    statusMessage: String?,
    onPublishNotice: (kind: String, title: String, body: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DDTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf("inbox") }
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("MP Portal", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                    Text("Verified Parliamentary Member workspace", style = DDTheme.typography.caption, color = colors.textSecondary)
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", color = colors.brandPurple, fontWeight = FontWeight.Bold)
                }
            }

            DDLedgerCapsuleSwitch(
                options = listOf("inbox" to "Constituent Inbox", "notice" to "Post Notice"),
                selected = tab,
                onSelect = { tab = it },
                onDarkBand = false,
            )

            statusMessage?.let {
                Text(it, style = DDTheme.typography.bodySecondary, color = colors.brandPurple)
            }

            if (tab == "inbox") {
                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.brandPurple)
                        }
                    }
                    threads.isEmpty() -> {
                        DDCard(elevation = 0.dp) {
                            Text("No constituent direct messages yet.", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                        }
                    }
                    else -> {
                        threads.forEach { t ->
                            DDCard(elevation = 0.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.senderName ?: "Constituent", style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                                        Text(t.lastMessage ?: "New message", style = DDTheme.typography.bodySecondary, color = colors.textSecondary)
                                    }
                                    if (t.unreadCount > 0) {
                                        DDPillBadge("${t.unreadCount}", colors.brandPurple, colors.onInk)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                DDCard(elevation = 0.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Publish an Official Riding Notice", style = DDTheme.typography.cardTitle, color = colors.textPrimary)
                        OutlinedTextField(
                            value = noticeTitle,
                            onValueChange = { noticeTitle = it },
                            label = { Text("Headline (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = noticeBody,
                            onValueChange = { noticeBody = it },
                            label = { Text("Message to constituents") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DDChunkyButton(
                            text = "Publish Notice",
                            isLoading = isLoading,
                            enabled = noticeBody.isNotBlank(),
                            onClick = {
                                onPublishNotice("ANNOUNCEMENT", noticeTitle, noticeBody)
                                noticeTitle = ""
                                noticeBody = ""
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
