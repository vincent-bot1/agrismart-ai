package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.PendingSyncEntity
import com.example.data.sync.OfflineSyncManager
import com.example.i18n.AppStringsExtended

@Composable
fun SyncQueueStatusCard(
    language: AppLanguage,
    pendingOps: List<PendingSyncEntity>,
    isSyncing: Boolean,
    onRetryAll: () -> Unit,
    onDiscardOp: (String) -> Unit,
    onResolveConflict: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (pendingOps.isEmpty()) return
    val ext = AppStringsExtended.get(language)
    val summary = remember(pendingOps) { OfflineSyncManager.summarize(pendingOps) }
    var showDetails by remember { mutableStateOf(false) }

    val containerColor = if (summary.hasIssues) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
    }

    Card(
        modifier = modifier.fillMaxWidth().testTag("sync_queue_status_card"),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (summary.hasIssues) Icons.Default.Warning else Icons.Default.CloudOff,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (summary.hasIssues) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (summary.conflictCount > 0) {
                                "${ext.syncConflictsLabel}: ${summary.conflictCount} • ${ext.syncPendingLabel}: ${summary.pendingCount + summary.failedCount}"
                            } else {
                                "${ext.syncPendingLabel}: ${summary.totalCount}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isSyncing) "Syncing with cloud..." else "Changes are safely stored locally on this device.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                TextButton(onClick = { showDetails = true }, modifier = Modifier.testTag("sync_queue_details_btn")) {
                    Text("View")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRetryAll,
                    enabled = !isSyncing,
                    modifier = Modifier.testTag("sync_queue_retry_btn")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(ext.syncRetryAction)
                }
            }
        }
    }

    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text("Offline Sync Queue (${pendingOps.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pendingOps.take(12).forEach { op ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(op.label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    TagPill(text = op.status)
                                }
                                Text("${op.endpoint} / ${op.action} • retries: ${op.retryCount}", style = MaterialTheme.typography.labelSmall)
                                if (op.lastError.isNotBlank()) {
                                    Text(op.lastError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (op.status == OfflineSyncManager.STATUS_CONFLICT) {
                                        OutlinedButton(onClick = { onResolveConflict(op.idempotencyKey) }) {
                                            Text("Accept Server")
                                        }
                                    }
                                    TextButton(onClick = { onDiscardOp(op.idempotencyKey) }) {
                                        Text(ext.discardAction)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRetryAll()
                    showDetails = false
                }) { Text(ext.syncRetryAction) }
            },
            dismissButton = {
                TextButton(onClick = { showDetails = false }) { Text("Close") }
            }
        )
    }
}
