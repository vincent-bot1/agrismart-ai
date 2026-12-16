package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.catalog.MarketplaceCatalog
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.TagPill

@Composable
fun MarketplaceAssistantDialog(
    initialTask: String = "write_description",
    initialContext: String = "",
    aiResult: String?,
    isBusy: Boolean,
    onRunAssistant: (task: String, contextText: String) -> Unit,
    onApplyResult: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var selectedTask by remember(initialTask) { mutableStateOf(initialTask) }
    var contextInput by remember(initialContext) { mutableStateOf(initialContext) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("AI Marketplace Assistant")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SafetyNoticeCard(
                    text = "AI-Generated Suggestion: Helps draft descriptions, check missing fields, summarize buyer requests, and explain grading/market notes. It never invents live prices, demand, or certification.",
                    isWarning = false
                )

                Text("Select Task", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarketplaceCatalog.AI_ASSISTANT_TASKS.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedTask == key,
                            onClick = { selectedTask = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("mkt_ai_task_$key")
                        )
                    }
                }

                OutlinedTextField(
                    value = contextInput,
                    onValueChange = { contextInput = it },
                    label = { Text("Listing details, buyer request, or price notes") },
                    placeholder = { Text("e.g., 40 bags Dry Maize (90kg), Grade A, Nakuru, harvest Feb 2026...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("mkt_ai_context_input")
                )

                Button(
                    onClick = {
                        if (contextInput.isNotBlank()) onRunAssistant(selectedTask, contextInput)
                    },
                    enabled = !isBusy && contextInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("mkt_ai_run_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run AI Assistant")
                    }
                }

                if (!aiResult.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagPill(text = "AI-Generated Suggestion")
                            Text(aiResult, style = MaterialTheme.typography.bodySmall)
                            if (onApplyResult != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedButton(onClick = { onApplyResult(aiResult) }) {
                                    Text("Use in Form")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
