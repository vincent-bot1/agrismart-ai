package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.HealthKnowledgeEntity
import com.example.data.neon.AdminDashboardSnapshot
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@Composable
fun AdminHealthQcSection(
    adminSnapshot: AdminDashboardSnapshot?,
    localHealthKnowledge: List<HealthKnowledgeEntity>,
    onReviewRemoteHealthReport: (targetType: String, remoteId: String, reviewerNotes: String, status: String) -> Unit,
    onVerifyRemoteHealthKb: (kind: String, remoteId: String, decision: String) -> Unit,
    onVerifyLocalHealthKb: (id: Long, decision: String) -> Unit,
    onResolveRemoteExpertReview: (reviewId: String, notes: String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider()
        SectionHeader(
            title = "Plant & Livestock Health Quality Control",
            subtitle = "Verify proposed library articles, review AI assessments, and inspect repeated failures"
        )

        if (adminSnapshot != null && adminSnapshot.repeatedAiFailures.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Repeated AI Failures (7d)", style = MaterialTheme.typography.titleSmall)
                    adminSnapshot.repeatedAiFailures.forEach { fail ->
                        Text("• ${fail.action}: ${fail.failCount} failure(s)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Local Room Health Knowledge Approvals (always visible offline/online)
        val pendingLocal = localHealthKnowledge.filter { it.verificationStatus != "approved" }
        if (pendingLocal.isNotEmpty()) {
            Text("Pending Local Health Library Entries (${pendingLocal.size})", style = MaterialTheme.typography.titleSmall)
            pendingLocal.forEach { kb ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(kb.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = kb.verificationStatus)
                        }
                        Text("${kb.category} • ${kb.referenceSources}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onVerifyLocalHealthKb(kb.id, "approved") }) { Text("Approve") }
                            OutlinedButton(onClick = { onVerifyLocalHealthKb(kb.id, "rejected") }) { Text("Reject") }
                        }
                    }
                }
            }
        }

        if (adminSnapshot != null) {
            if (adminSnapshot.pendingHealthKnowledge.isNotEmpty()) {
                Text("Neon Health Knowledge Governance", style = MaterialTheme.typography.titleSmall)
                adminSnapshot.pendingHealthKnowledge.take(10).forEach { kb ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(kb.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                TagPill(text = kb.verificationStatus)
                            }
                            Text("${kb.kind.uppercase()} • ${kb.category} • ${kb.referenceSources}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onVerifyRemoteHealthKb(kb.kind, kb.id, "approved") }) { Text("Approve") }
                                OutlinedButton(onClick = { onVerifyRemoteHealthKb(kb.kind, kb.id, "rejected") }) { Text("Reject") }
                            }
                        }
                    }
                }
            }

            if (adminSnapshot.expertReviews.isNotEmpty()) {
                Text("Agricultural Expert Review Queue (${adminSnapshot.pendingExpertReviewsCount} pending)", style = MaterialTheme.typography.titleSmall)
                adminSnapshot.expertReviews.take(10).forEach { rev ->
                    var reviewNote by remember(rev.id) { mutableStateOf(rev.reviewerNotes) }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${rev.targetType} (${rev.targetId.take(8)})", style = MaterialTheme.typography.titleSmall)
                                TagPill(text = rev.status)
                            }
                            OutlinedTextField(reviewNote, { reviewNote = it }, label = { Text("Expert Review Notes") }, modifier = Modifier.fillMaxWidth())
                            OutlinedButton(onClick = { onResolveRemoteExpertReview(rev.id, reviewNote.ifBlank { "Verified by agricultural specialist" }) }) {
                                Text("Mark Completed")
                            }
                        }
                    }
                }
            }

            val allRemoteReports = adminSnapshot.cropHealthReports + adminSnapshot.livestockHealthReports
            if (allRemoteReports.isNotEmpty()) {
                Text("Recent Crop & Livestock Health Reports", style = MaterialTheme.typography.titleSmall)
                allRemoteReports.take(10).forEach { rep ->
                    var note by remember(rep.id) { mutableStateOf(rep.expertReviewNotes) }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${rep.title} (${rep.subtitle})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                TagPill(text = rep.assessmentSource)
                            }
                            OutlinedTextField(note, { note = it }, label = { Text("Specialist Verification Note") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onReviewRemoteHealthReport(rep.targetType, rep.id, note.ifBlank { "Reviewed by specialist" }, "under_observation") }) {
                                    Text("Mark Expert Reviewed")
                                }
                                OutlinedButton(onClick = { onReviewRemoteHealthReport(rep.targetType, rep.id, note.ifBlank { "Resolved & verified" }, "resolved") }) {
                                    Text("Resolve")
                                }
                            }
                        }
                    }
                }
            }

            if (adminSnapshot.healthFeedback.isNotEmpty()) {
                Text("Farmer Assessment Feedback", style = MaterialTheme.typography.titleSmall)
                adminSnapshot.healthFeedback.take(8).forEach { fb ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("${fb.targetType} • Rating ${fb.rating}/5 • ${if (fb.reportedFailure) "Failure Flagged" else if (fb.helpful) "Helpful" else "Needs Improvement"}", style = MaterialTheme.typography.titleSmall)
                            if (fb.feedbackNotes.isNotBlank()) Text(fb.feedbackNotes, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
