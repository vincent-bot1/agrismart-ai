package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.catalog.MarketplaceCatalog
import com.example.data.catalog.MarketplaceSortOrder
import com.example.data.local.MarketplaceFavoriteEntity
import com.example.data.local.MarketplaceListingEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@Composable
fun MarketplaceBrowseSection(
    mode: String, // "Browse Produce" | "Farm Inputs" | "Saved Products"
    listings: List<MarketplaceListingEntity>,
    favorites: List<MarketplaceFavoriteEntity>,
    userCountry: String,
    userRegion: String,
    initialCategoryFilter: String = "All",
    initialQuery: String = "",
    onToggleFavorite: (targetType: String, targetId: String, title: String, subtitle: String) -> Unit,
    onSendInquiry: (
        listingRemoteId: String,
        recipientId: String,
        recipientName: String,
        subject: String,
        message: String,
        qty: Double?,
        unitPrice: Double?,
        unit: String,
        currency: String
    ) -> Unit,
    onSubmitReview: (targetUserId: String, listingId: String, rating: Int, comment: String) -> Unit,
    onSubmitReport: (targetType: String, targetId: String, reason: String, details: String) -> Unit,
    onAskAiCompare: (String) -> Unit
) {
    var query by remember(initialQuery, mode) { mutableStateOf(initialQuery) }
    var selectedCategory by remember(initialCategoryFilter, mode) { mutableStateOf(initialCategoryFilter) }
    var selectedCountry by remember { mutableStateOf("All") }
    var selectedAvailability by remember { mutableStateOf("All") }
    var minQtyText by remember { mutableStateOf("") }
    var maxPriceText by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(MarketplaceSortOrder.NEWEST) }
    var detailListing by remember { mutableStateOf<MarketplaceListingEntity?>(null) }

    val favoriteIds = remember(favorites) { favorites.filter { it.targetType == "listing" }.map { it.targetId }.toSet() }
    val typeFilter = when (mode) {
        "Farm Inputs" -> "inputs"
        else -> "all"
    }

    val filtered = remember(
        listings, query, selectedCategory, selectedCountry, selectedAvailability,
        minQtyText, maxPriceText, sortOrder, mode, favoriteIds
    ) {
        val base = if (mode == "Saved Products") {
            listings.filter { (it.remoteId.ifBlank { it.id.toString() }) in favoriteIds }
        } else if (mode == "Farm Inputs") {
            listings.filter { it.listingType == "inputs" || it.listingType == "equipment" }
        } else {
            listings
        }
        MarketplaceCatalog.filterAndSortListings(
            items = base,
            query = query,
            category = selectedCategory,
            listingType = if (mode == "Farm Inputs") "all" else typeFilter,
            country = selectedCountry,
            region = "All",
            availability = selectedAvailability,
            minPrice = null,
            maxPrice = maxPriceText.toDoubleOrNull(),
            minQty = minQtyText.toDoubleOrNull(),
            userRegion = userRegion,
            sortOrder = sortOrder,
            includeNonApprovedMine = false
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = mode,
            subtitle = when (mode) {
                "Farm Inputs" -> "Agricultural equipment, seeds, fertilizers, feed & farm tools"
                "Saved Products" -> "Bookmarked produce, equipment & supplier listings (${favorites.size})"
                else -> "Search produce, livestock & agricultural products by region, price & quantity"
            }
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search product, seller, category, or region...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("mkt_search_input")
        )

        // Category filter row
        val categoryChoices = if (mode == "Farm Inputs") {
            listOf("All") + MarketplaceCatalog.SUPPLIER_CATEGORIES_12
        } else {
            listOf("All") + MarketplaceCatalog.PRODUCE_CATEGORIES_22
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categoryChoices.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }

        // Country & Availability & Sort filters
        val countries = remember(listings, userCountry) {
            (listOf("All", userCountry) + listings.map { it.country }.filter { it.isNotBlank() }).distinct()
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            countries.forEach { c ->
                FilterChip(selected = selectedCountry == c, onClick = { selectedCountry = c }, label = { Text(c) })
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = minQtyText,
                onValueChange = { minQtyText = it },
                label = { Text("Min Qty") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = maxPriceText,
                onValueChange = { maxPriceText = it },
                label = { Text("Max Price") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MarketplaceSortOrder.entries.forEach { ord ->
                FilterChip(
                    selected = sortOrder == ord,
                    onClick = { sortOrder = ord },
                    label = { Text(ord.label) },
                    modifier = Modifier.testTag("mkt_sort_${ord.apiValue}")
                )
            }
            listOf("All", "Available", "Low Stock").forEach { av ->
                FilterChip(selected = selectedAvailability == av, onClick = { selectedAvailability = av }, label = { Text("Status: $av") })
            }
        }

        if (filtered.size >= 2) {
            OutlinedButton(
                onClick = {
                    val summary = filtered.take(4).joinToString("\n") {
                        "- ${it.title} (${it.category}): ${it.availableQuantity} ${it.unit} @ ${it.currency} ${it.askingPrice}, ${it.region}, ${it.country}, Grade: ${it.qualityGrade}, Status: ${it.verificationStatus}"
                    }
                    onAskAiCompare(summary)
                },
                modifier = Modifier.testTag("mkt_compare_ai_btn")
            ) {
                Text("Compare Top Listings with AI")
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                title = if (mode == "Saved Products") "No saved products yet" else "No matching marketplace listings",
                subtitle = if (mode == "Saved Products") {
                    "Tap the heart icon on any listing to save it here for quick comparison."
                } else {
                    "No verified or approved listings match your current filters. Adjust filters or publish a listing in My Listings."
                }
            )
        } else {
            filtered.forEach { item ->
                val targetKey = item.remoteId.ifBlank { item.id.toString() }
                val isFav = targetKey in favoriteIds
                MarketplaceListingCard(
                    listing = item,
                    isSaved = isFav,
                    onToggleSave = {
                        onToggleFavorite("listing", targetKey, item.title, "${item.currency} ${item.askingPrice}/${item.unit}")
                    },
                    onOpenDetail = { detailListing = item }
                )
            }
        }
    }

    detailListing?.let { listing ->
        ListingDetailDialog(
            listing = listing,
            onDismiss = { detailListing = null },
            onSendInquiry = { msg, qty, price ->
                val targetId = listing.remoteId.ifBlank { listing.id.toString() }
                onSendInquiry(
                    targetId,
                    listing.sellerId,
                    listing.sellerDisplayName,
                    "Inquiry: ${listing.title}",
                    msg,
                    qty,
                    price,
                    listing.unit,
                    listing.currency
                )
                detailListing = null
            },
            onSubmitReview = { rating, comment ->
                onSubmitReview(listing.sellerId, listing.remoteId, rating, comment)
            },
            onSubmitReport = { reason, details ->
                onSubmitReport("listing", listing.remoteId.ifBlank { listing.id.toString() }, reason, details)
                detailListing = null
            }
        )
    }
}

@Composable
fun MarketplaceListingCard(
    listing: MarketplaceListingEntity,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (listing.imageUriString.isNotBlank()) {
                AsyncImage(
                    model = listing.imageUriString,
                    contentDescription = "Photo of ${listing.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TagPill(text = listing.category)
                    TagPill(
                        text = listing.verificationStatus,
                        containerColor = if (listing.verificationStatus == "Verified") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (listing.isFeatured) TagPill(text = "Featured")
                }
                IconButton(onClick = onToggleSave) {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isSaved) "Remove from saved products" else "Save product",
                        tint = if (isSaved) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(listing.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "${listing.currency} ${"%,.2f".format(listing.askingPrice)} / ${listing.unit} • Available: ${listing.availableQuantity} ${listing.unit}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "${listing.region}, ${listing.country} • Seller: ${listing.sellerDisplayName} • ${listing.availabilityStatus}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (listing.description.isNotBlank()) {
                Text(listing.description.take(140), style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Grade: ${listing.qualityGrade}", style = MaterialTheme.typography.labelSmall)
                Button(onClick = onOpenDetail, modifier = Modifier.testTag("mkt_open_listing_${listing.id}")) {
                    Text("View & Contact")
                }
            }
        }
    }
}

@Composable
private fun ListingDetailDialog(
    listing: MarketplaceListingEntity,
    onDismiss: () -> Unit,
    onSendInquiry: (message: String, qty: Double?, price: Double?) -> Unit,
    onSubmitReview: (rating: Int, comment: String) -> Unit,
    onSubmitReport: (reason: String, details: String) -> Unit
) {
    var msg by remember { mutableStateOf("Hello, I am interested in ${listing.title}. Is it still available for collection?") }
    var offerQty by remember { mutableStateOf(listing.availableQuantity.toString()) }
    var offerPrice by remember { mutableStateOf(listing.askingPrice.toString()) }
    var includeOffer by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf(MarketplaceCatalog.REPORT_REASONS.first()) }
    var reportDetails by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(listing.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (listing.verificationStatus == "Verified") {
                        Icon(Icons.Default.Verified, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    Text("${listing.sellerDisplayName} (${listing.verificationStatus})", style = MaterialTheme.typography.labelMedium)
                }
                Text("${listing.currency} ${listing.askingPrice} / ${listing.unit} • Qty: ${listing.availableQuantity} ${listing.unit}", fontWeight = FontWeight.SemiBold)
                Text("Location: ${listing.collectionDeliveryLocation.ifBlank { listing.region }}, ${listing.country}", style = MaterialTheme.typography.bodySmall)
                if (listing.harvestDate.isNotBlank()) Text("Harvest / Ready Date: ${listing.harvestDate}", style = MaterialTheme.typography.bodySmall)
                Text("Contact Preference: ${listing.contactPreference}", style = MaterialTheme.typography.labelSmall)
                if (listing.publicPhone.isNotBlank() && listing.contactPreference == "Public Business Contact") {
                    Text("Public Business Phone: ${listing.publicPhone}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                } else {
                    SafetyNoticeCard(text = "Private seller phone and email are masked until contact sharing is explicitly enabled.", isWarning = false)
                }

                if (!showReport) {
                    OutlinedTextField(
                        value = msg,
                        onValueChange = { msg = it },
                        label = { Text("Message to seller") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !includeOffer, onClick = { includeOffer = false }, label = { Text("Inquiry Only") })
                        FilterChip(selected = includeOffer, onClick = { includeOffer = true }, label = { Text("Include Price Offer") })
                    }
                    if (includeOffer) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(offerQty, { offerQty = it }, label = { Text("Qty (${listing.unit})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(offerPrice, { offerPrice = it }, label = { Text("Price (${listing.currency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                    Button(
                        onClick = {
                            onSendInquiry(
                                msg,
                                if (includeOffer) offerQty.toDoubleOrNull() else null,
                                if (includeOffer) offerPrice.toDoubleOrNull() else null
                            )
                        },
                        enabled = msg.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (includeOffer) "Send Offer & Inquiry" else "Send Inquiry")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Rate:", style = MaterialTheme.typography.labelSmall)
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Star, contentDescription = "$star stars", tint = if (star <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(reviewComment, { reviewComment = it }, label = { Text("Review seller") }, modifier = Modifier.weight(1f), singleLine = true)
                        TextButton(onClick = { if (reviewComment.isNotBlank()) { onSubmitReview(rating, reviewComment); reviewComment = "" } }) {
                            Text("Post")
                        }
                    }

                    TextButton(onClick = { showReport = true }) {
                        Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Report Listing")
                    }
                } else {
                    Text("Report Suspicious Listing", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MarketplaceCatalog.REPORT_REASONS.forEach { r ->
                            FilterChip(selected = reportReason == r, onClick = { reportReason = r }, label = { Text(r) })
                        }
                    }
                    OutlinedTextField(reportDetails, { reportDetails = it }, label = { Text("Details for moderators") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onSubmitReport(reportReason, reportDetails) }) { Text("Submit Report") }
                        TextButton(onClick = { showReport = false }) { Text("Back") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
