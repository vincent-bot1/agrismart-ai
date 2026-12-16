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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.neon.AdminDashboardSnapshot
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@Composable
fun AdminMarketplaceSection(
    adminSnapshot: AdminDashboardSnapshot?,
    onModerateListing: (listingId: String, decision: String, verifyListing: Boolean, reason: String) -> Unit,
    onReviewSupplier: (supplierId: String, decision: String, notes: String) -> Unit,
    onResolveReport: (reportId: String, status: String, notes: String) -> Unit,
    onModerateMarketPrice: (recordId: String, decision: String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider()
        SectionHeader(
            title = "Marketplace Control Centre",
            subtitle = "Moderate listings, verify suppliers, resolve reports & review market price records"
        )

        val stats = adminSnapshot?.marketplaceStats
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MktStatPill("Live", "${stats?.approvedListings ?: 0}", Modifier.weight(1f))
            MktStatPill("Pending", "${stats?.pendingListings ?: 0}", Modifier.weight(1f))
            MktStatPill("Buyers", "${stats?.openBuyerRequests ?: 0}", Modifier.weight(1f))
            MktStatPill("Verified Sup", "${stats?.verifiedSuppliers ?: 0}", Modifier.weight(1f))
            MktStatPill("Orders", "${stats?.totalOrders ?: 0}", Modifier.weight(1f))
        }

        if (adminSnapshot != null && adminSnapshot.marketplaceListingsQueue.isNotEmpty()) {
            Text("Product Listings Moderation (${adminSnapshot.marketplaceListingsQueue.size})", style = MaterialTheme.typography.titleSmall)
            adminSnapshot.marketplaceListingsQueue.take(10).forEach { l ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${l.title} (${l.category})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = l.moderationStatus)
                        }
                        Text("${l.sellerDisplayName} • ${l.currency} ${l.askingPrice} • ${l.region}, ${l.country}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onModerateListing(l.id, "approved", false, "Approved") },
                                modifier = Modifier.testTag("admin_mkt_approve_${l.id}")
                            ) { Text("Approve") }
                            OutlinedButton(onClick = { onModerateListing(l.id, "approved", true, "Verified by Admin") }) { Text("Verify") }
                            OutlinedButton(onClick = { onModerateListing(l.id, "rejected", false, "Policy check") }) { Text("Reject") }
                            OutlinedButton(onClick = { onModerateListing(l.id, "suspended", false, "Suspended") }) { Text("Suspend") }
                        }
                    }
                }
            }
        }

        if (adminSnapshot != null && adminSnapshot.supplierApplications.isNotEmpty()) {
            Text("Supplier Verification Applications (${adminSnapshot.supplierApplications.size})", style = MaterialTheme.typography.titleSmall)
            adminSnapshot.supplierApplications.take(10).forEach { app ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.businessName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = app.status)
                        }
                        Text("${app.region}, ${app.country} • Ref: ${app.registrationRef.ifBlank { "None provided" }}", style = MaterialTheme.typography.bodySmall)
                        if (app.supportingNotes.isNotBlank()) Text(app.supportingNotes, style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onReviewSupplier(app.supplierId, "Verified", "Verified by Administrator") }) { Text("Verify Supplier") }
                            OutlinedButton(onClick = { onReviewSupplier(app.supplierId, "Rejected", "Insufficient registration info") }) { Text("Reject") }
                        }
                    }
                }
            }
        }

        if (adminSnapshot != null && adminSnapshot.marketplaceReports.isNotEmpty()) {
            Text("Marketplace Safety Reports (${adminSnapshot.marketplaceReports.size})", style = MaterialTheme.typography.titleSmall)
            adminSnapshot.marketplaceReports.take(10).forEach { rep ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${rep.targetType}: ${rep.reason}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = rep.status)
                        }
                        if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onResolveReport(rep.id, "Resolved", "Action taken by moderation") }) { Text("Resolve") }
                            OutlinedButton(onClick = { onResolveReport(rep.id, "Dismissed", "Reviewed — no violation") }) { Text("Dismiss") }
                        }
                    }
                }
            }
        }

        if (adminSnapshot != null && adminSnapshot.marketplacePendingPrices.isNotEmpty()) {
            Text("Community Market Price Submissions", style = MaterialTheme.typography.titleSmall)
            adminSnapshot.marketplacePendingPrices.take(8).forEach { pr ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${pr.product} (${pr.marketName})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = pr.verificationStatus)
                        }
                        Text("${pr.currency} ${pr.wholesalePrice}/${pr.unit} • ${pr.region}, ${pr.country} • ${pr.observedDate}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onModerateMarketPrice(pr.id, "verified_provider") }) { Text("Approve Verified") }
                            OutlinedButton(onClick = { onModerateMarketPrice(pr.id, "rejected") }) { Text("Reject") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MktStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
