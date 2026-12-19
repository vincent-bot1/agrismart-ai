package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.catalog.HarvestListingDraft
import com.example.data.catalog.MarketplaceCatalog
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmerProfile
import com.example.data.local.MarketplaceInquiryEntity
import com.example.data.local.MarketplaceListingEntity
import com.example.data.local.MarketplaceOrderEntity
import com.example.data.local.MarketplaceProfileEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import org.json.JSONArray

@Composable
fun MarketplaceWorkspaceSection(
    mode: String, // "My Listings" | "My Inquiries" | "My Orders" | "Marketplace Profile"
    profile: FarmerProfile,
    mktProfile: MarketplaceProfileEntity?,
    myListings: List<MarketplaceListingEntity>,
    inquiries: List<MarketplaceInquiryEntity>,
    orders: List<MarketplaceOrderEntity>,
    onCreateListing: (
        listingType: String, title: String, category: String, description: String,
        qty: Double, unit: String, price: Double, currency: String, country: String,
        region: String, collectionLoc: String, harvestDate: String, grade: String,
        contactPref: String, photoBytes: ByteArray?, photoMime: String, photoUri: String
    ) -> Unit,
    onTogglePauseListing: (MarketplaceListingEntity) -> Unit,
    onRenewListing: (MarketplaceListingEntity) -> Unit,
    onDeleteListing: (MarketplaceListingEntity) -> Unit,
    onReplyInquiry: (MarketplaceInquiryEntity, String, Double?, Double?) -> Unit,
    onUpdateInquiryStatus: (MarketplaceInquiryEntity, String) -> Unit,
    onRecordOrder: (
        sellerId: String, sellerName: String, buyerName: String, productTitle: String,
        qty: Double, unit: String, unitPrice: Double, currency: String,
        deliveryArrangement: String, notes: String, listingId: String, inquiryId: String
    ) -> Unit,
    onAdvanceOrderStatus: (MarketplaceOrderEntity, String) -> Unit,
    onSaveMarketplaceProfile: (
        displayName: String, accountRole: String, buyerCategory: String, orgName: String,
        country: String, region: String, currency: String, unit: String,
        contactPref: String, phone: String, email: String, sharePublic: Boolean, bio: String
    ) -> Unit,
    onAskAiListing: (String) -> Unit,
    initialListingDraft: HarvestListingDraft? = null,
    onClearListingDraft: () -> Unit = {}
) {
    when (mode) {
        "My Listings" -> MyListingsView(
            profile = profile,
            myListings = myListings,
            onCreateListing = onCreateListing,
            onTogglePause = onTogglePauseListing,
            onRenew = onRenewListing,
            onDelete = onDeleteListing,
            onAskAiListing = onAskAiListing,
            initialDraft = initialListingDraft,
            onClearDraft = onClearListingDraft
        )
        "My Inquiries" -> MyInquiriesView(
            profile = profile,
            inquiries = inquiries,
            onReply = onReplyInquiry,
            onUpdateStatus = onUpdateInquiryStatus,
            onRecordOrderFromInquiry = { inq, qty, price, delivery ->
                onRecordOrder(
                    inq.recipientId, inq.recipientName, inq.senderName, inq.subject.removePrefix("Inquiry: "),
                    qty, inq.unit, price, inq.currency, delivery, "Recorded from Marketplace Inquiry",
                    inq.listingRemoteId, inq.remoteId
                )
            }
        )
        "My Orders" -> MyOrdersView(
            orders = orders,
            onAdvanceStatus = onAdvanceOrderStatus,
            onManualRecord = { title, sellerName, qty, unit, price, curr, delivery, notes ->
                onRecordOrder("counterparty", sellerName, profile.fullName, title, qty, unit, price, curr, delivery, notes, "", "")
            }
        )
        else -> MarketplaceProfileView(
            profile = profile,
            mktProfile = mktProfile,
            onSave = onSaveMarketplaceProfile
        )
    }
}

@Composable
private fun MyListingsView(
    profile: FarmerProfile,
    myListings: List<MarketplaceListingEntity>,
    onCreateListing: (String, String, String, String, Double, String, Double, String, String, String, String, String, String, String, ByteArray?, String, String) -> Unit,
    onTogglePause: (MarketplaceListingEntity) -> Unit,
    onRenew: (MarketplaceListingEntity) -> Unit,
    onDelete: (MarketplaceListingEntity) -> Unit,
    onAskAiListing: (String) -> Unit,
    initialDraft: HarvestListingDraft? = null,
    onClearDraft: () -> Unit = {}
) {
    var showCreate by remember(initialDraft) { mutableStateOf(initialDraft != null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(title = "My Product Listings", subtitle = "Manage, pause, renew, or remove your marketplace offers")
            Button(onClick = { showCreate = true }, modifier = Modifier.testTag("mkt_create_listing_btn")) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Listing")
            }
        }
        if (myListings.isEmpty()) {
            EmptyStateCard(
                title = "No personal listings yet",
                subtitle = "Create a produce, livestock, or equipment listing to connect with local and international buyers."
            )
        } else {
            myListings.forEach { l ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(l.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            TagPill(text = l.availabilityStatus)
                        }
                        Text("${l.category} • ${l.availableQuantity} ${l.unit} @ ${l.currency} ${l.askingPrice}/${l.unit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Text("Moderation: ${l.moderationStatus} • Verification: ${l.verificationStatus}", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { onTogglePause(l) }) {
                                Icon(if (l.availabilityStatus == "Paused") Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (l.availabilityStatus == "Paused") "Resume" else "Pause")
                            }
                            OutlinedButton(onClick = { onRenew(l) }) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Renew")
                            }
                            IconButton(onClick = { onDelete(l) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete listing")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateListingDialog(
            profile = profile,
            initialDraft = initialDraft,
            onDismiss = {
                showCreate = false
                onClearDraft()
            },
            onAskAi = onAskAiListing,
            onCreate = { type, title, cat, desc, qty, unit, price, curr, ctry, reg, loc, date, grade, contactPref, bytes, mime, uri ->
                onCreateListing(type, title, cat, desc, qty, unit, price, curr, ctry, reg, loc, date, grade, contactPref, bytes, mime, uri)
                showCreate = false
                onClearDraft()
            }
        )
    }
}

@Composable
private fun CreateListingDialog(
    profile: FarmerProfile,
    initialDraft: HarvestListingDraft? = null,
    onDismiss: () -> Unit,
    onAskAi: (String) -> Unit,
    onCreate: (String, String, String, String, Double, String, Double, String, String, String, String, String, String, String, ByteArray?, String, String) -> Unit
) {
    val context = LocalContext.current
    var listingType by remember { mutableStateOf("produce") }
    var title by remember(initialDraft) { mutableStateOf(initialDraft?.title ?: "") }
    var category by remember(initialDraft) { mutableStateOf(initialDraft?.category ?: "Maize") }
    var description by remember(initialDraft) { mutableStateOf(initialDraft?.description ?: "") }
    var qtyText by remember(initialDraft) { mutableStateOf(initialDraft?.quantity?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "100") }
    var unit by remember(initialDraft) { mutableStateOf(initialDraft?.unit ?: "kg") }
    var priceText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(profile.currency.code) }
    var country by remember { mutableStateOf(profile.country) }
    var region by remember { mutableStateOf(profile.region) }
    var collectionLoc by remember { mutableStateOf(profile.townLocation) }
    var harvestDate by remember(initialDraft) { mutableStateOf(initialDraft?.harvestDateLabel ?: "") }
    var qualityGrade by remember(initialDraft) { mutableStateOf(initialDraft?.qualityGrade ?: "Grade A") }
    var contactPref by remember { mutableStateOf("In-App Inquiry Only") }
    var photoUri by remember { mutableStateOf("") }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var photoMime by remember { mutableStateOf("image/jpeg") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
            photoMime = context.contentResolver.getType(uri) ?: "image/jpeg"
            photoBytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        }
    }

    val completeness = MarketplaceCatalog.checkListingCompleteness(
        title, category, qtyText.toDoubleOrNull() ?: 0.0, priceText.toDoubleOrNull() ?: 0.0,
        country, region, description, harvestDate, collectionLoc, qualityGrade, photoUri.isNotBlank()
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Marketplace Listing") },
        text = {
            Column(modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("produce" to "Produce", "livestock" to "Livestock", "equipment" to "Equipment", "inputs" to "Farm Inputs").forEach { (k, lbl) ->
                        FilterChip(selected = listingType == k, onClick = { listingType = k }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Product Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Category (22 Produce / Input Categories)", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (MarketplaceCatalog.PRODUCE_CATEGORIES_22 + MarketplaceCatalog.SUPPLIER_CATEGORIES_12).distinct().forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qtyText, { qtyText = it }, label = { Text("Available Qty *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(priceText, { priceText = it }, label = { Text("Asking Price *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(currency, { currency = it.uppercase() }, label = { Text("Currency") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(country, { country = it }, label = { Text("Country *") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(region, { region = it }, label = { Text("Region *") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(collectionLoc, { collectionLoc = it }, label = { Text("General Collection / Delivery Town") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(harvestDate, { harvestDate = it }, label = { Text("Harvest Date") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(qualityGrade, { qualityGrade = it }, label = { Text("Quality Grade") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(description, { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (photoUri.isBlank()) "Add Photo" else "Photo Ready")
                    }
                    OutlinedButton(onClick = {
                        onAskAi("Title: $title\nCategory: $category\nQty: $qtyText $unit @ $currency $priceText\nRegion: $region, $country\nGrade: $qualityGrade\nNotes: $description")
                    }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI Help")
                    }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarketplaceCatalog.CONTACT_PREFERENCES.forEach { cp ->
                        FilterChip(selected = contactPref == cp, onClick = { contactPref = cp }, label = { Text(cp) })
                    }
                }

                if (!completeness.isReady || completeness.complianceNotes.isNotEmpty()) {
                    SafetyNoticeCard(
                        text = buildString {
                            if (completeness.missingRequired.isNotEmpty()) append("Required: ${completeness.missingRequired.joinToString(", ")}. ")
                            if (completeness.complianceNotes.isNotEmpty()) append(completeness.complianceNotes.joinToString(" "))
                        },
                        isWarning = completeness.complianceNotes.isNotEmpty()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = completeness.isReady,
                onClick = {
                    onCreate(
                        listingType, title, category, description, qtyText.toDouble(), unit, priceText.toDouble(),
                        currency, country, region, collectionLoc, harvestDate, qualityGrade, contactPref,
                        photoBytes, photoMime, photoUri
                    )
                }
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun MyInquiriesView(
    profile: FarmerProfile,
    inquiries: List<MarketplaceInquiryEntity>,
    onReply: (MarketplaceInquiryEntity, String, Double?, Double?) -> Unit,
    onUpdateStatus: (MarketplaceInquiryEntity, String) -> Unit,
    onRecordOrderFromInquiry: (MarketplaceInquiryEntity, Double, Double, String) -> Unit
) {
    var activeReplyTarget by remember { mutableStateOf<MarketplaceInquiryEntity?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "My Inquiries & Negotiations", subtitle = "Offers, counter-offers & status tracking")
        if (inquiries.isEmpty()) {
            EmptyStateCard(title = "No marketplace inquiries yet", subtitle = "Inquiries and price negotiations from Browse Produce or Buyer Requests appear here.")
        } else {
            inquiries.forEach { inq ->
                val msgs = remember(inq.messagesJson) {
                    runCatching {
                        val arr = JSONArray(inq.messagesJson)
                        (0 until arr.length()).map { i ->
                            val o = arr.getJSONObject(i)
                            "${o.optString("sender_name")}: ${o.optString("message_text")}"
                        }
                    }.getOrDefault(emptyList())
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(inq.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            TagPill(text = inq.status)
                        }
                        Text("${inq.senderName} <-> ${inq.recipientName}", style = MaterialTheme.typography.labelSmall)
                        if (inq.proposedUnitPrice != null && inq.proposedQuantity != null) {
                            Text("Latest Offer: ${inq.proposedQuantity} ${inq.unit} @ ${inq.currency} ${inq.proposedUnitPrice}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        msgs.takeLast(3).forEach { line ->
                            Text("• $line", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { activeReplyTarget = inq }) { Text("Reply / Offer") }
                            if (inq.status != "Accepted" && inq.status != "Completed") {
                                OutlinedButton(onClick = { onUpdateStatus(inq, "Accepted") }) { Text("Accept") }
                            }
                            if (inq.status == "Accepted" || inq.status == "Negotiating") {
                                OutlinedButton(onClick = {
                                    onRecordOrderFromInquiry(inq, inq.proposedQuantity ?: 1.0, inq.proposedUnitPrice ?: 0.0, "Agreed via Marketplace Inquiry")
                                }) { Text("Record Order") }
                            }
                        }
                    }
                }
            }
        }
    }

    activeReplyTarget?.let { inq ->
        var msg by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf((inq.proposedQuantity ?: 1.0).toString()) }
        var price by remember { mutableStateOf((inq.proposedUnitPrice ?: 0.0).toString()) }
        var attachOffer by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { activeReplyTarget = null },
            title = { Text("Reply: ${inq.subject}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(msg, { msg = it }, label = { Text("Message *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    FilterChip(selected = attachOffer, onClick = { attachOffer = !attachOffer }, label = { Text("Attach Counter-Offer") })
                    if (attachOffer) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(qty, { qty = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(price, { price = it }, label = { Text("Unit Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReply(inq, msg, if (attachOffer) qty.toDoubleOrNull() else null, if (attachOffer) price.toDoubleOrNull() else null)
                    activeReplyTarget = null
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { activeReplyTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MyOrdersView(
    orders: List<MarketplaceOrderEntity>,
    onAdvanceStatus: (MarketplaceOrderEntity, String) -> Unit,
    onManualRecord: (String, String, Double, String, Double, String, String, String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(title = "My Orders & Agreed Transactions", subtitle = "Track collection, transit & completion milestones")
            Button(onClick = { showCreate = true }, modifier = Modifier.testTag("mkt_record_order_btn")) {
                Text("Record Order")
            }
        }
        SafetyNoticeCard(
            text = "Payment Transparency: AgriSmart logs agreed order terms cleanly as 'Unverified Manual Record'. Never assume payment is settled without verifying funds through your actual payment channel.",
            isWarning = true
        )
        if (orders.isEmpty()) {
            EmptyStateCard(title = "No recorded marketplace orders", subtitle = "Record agreed buyer/seller orders from Inquiries or via 'Record Order'.")
        } else {
            orders.forEach { ord ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ord.productTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            TagPill(text = ord.orderStatus)
                        }
                        Text("${ord.quantity} ${ord.unit} @ ${ord.currency} ${ord.agreedUnitPrice} • Total: ${ord.currency} ${"%,.2f".format(ord.totalAmount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Text("Parties: ${ord.buyerName} <-> ${ord.sellerName}", style = MaterialTheme.typography.bodySmall)
                        Text("Payment Status: ${ord.paymentStatus} (Off-platform)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MarketplaceCatalog.ORDER_STATUSES.forEach { st ->
                                FilterChip(selected = ord.orderStatus == st, onClick = { onAdvanceStatus(ord, st) }, label = { Text(st) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var counterparty by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("100") }
        var unit by remember { mutableStateOf("kg") }
        var unitPrice by remember { mutableStateOf("") }
        var currency by remember { mutableStateOf("KES") }
        var delivery by remember { mutableStateOf("Collection at local market") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Record Agreed Transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Product Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(counterparty, { counterparty = it }, label = { Text("Counterparty Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(qty, { qty = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(unitPrice, { unitPrice = it }, label = { Text("Agreed Price *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(currency, { currency = it.uppercase() }, label = { Text("Currency") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(delivery, { delivery = it }, label = { Text("Delivery Arrangement") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val q = qty.toDoubleOrNull() ?: 0.0
                    val p = unitPrice.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && counterparty.isNotBlank() && q > 0 && p >= 0) {
                        onManualRecord(title, counterparty, q, unit, p, currency, delivery, notes)
                        showCreate = false
                    }
                }) { Text("Save Record") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MarketplaceProfileView(
    profile: FarmerProfile,
    mktProfile: MarketplaceProfileEntity?,
    onSave: (String, String, String, String, String, String, String, String, String, String, String, Boolean, String) -> Unit
) {
    var displayName by remember(mktProfile) { mutableStateOf(mktProfile?.displayName ?: profile.fullName) }
    var accountRole by remember(mktProfile) { mutableStateOf(mktProfile?.accountRole ?: "Farmer") }
    var buyerCat by remember(mktProfile) { mutableStateOf(mktProfile?.buyerCategory ?: "Wholesalers") }
    var orgName by remember(mktProfile) { mutableStateOf(mktProfile?.organizationName ?: profile.farmName) }
    var country by remember(mktProfile) { mutableStateOf(mktProfile?.country ?: profile.country) }
    var region by remember(mktProfile) { mutableStateOf(mktProfile?.region ?: profile.region) }
    var currency by remember(mktProfile) { mutableStateOf(mktProfile?.preferredCurrency ?: profile.currency.code) }
    var unit by remember(mktProfile) { mutableStateOf(mktProfile?.preferredUnit ?: "kg") }
    var contactPref by remember(mktProfile) { mutableStateOf(mktProfile?.contactPreference ?: "In-App Inquiry Only") }
    var sharePublic by remember(mktProfile) { mutableStateOf(mktProfile?.shareContactPublicly ?: false) }
    var publicPhone by remember(mktProfile) { mutableStateOf(mktProfile?.publicPhone ?: "") }
    var publicEmail by remember(mktProfile) { mutableStateOf(mktProfile?.publicEmail ?: "") }
    var bio by remember(mktProfile) { mutableStateOf(mktProfile?.bio ?: "") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Marketplace Profile & Privacy",
            subtitle = "Verification Status: ${mktProfile?.verificationStatus ?: "Unverified"} (Admin controlled)"
        )
        OutlinedTextField(displayName, { displayName = it }, label = { Text("Public Display Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Text("Account Role", style = MaterialTheme.typography.labelMedium)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MarketplaceCatalog.ACCOUNT_ROLES_8.forEach { role ->
                FilterChip(selected = accountRole == role, onClick = { accountRole = role }, label = { Text(role) })
            }
        }
        if (accountRole == "Buyer" || accountRole == "Cooperative" || accountRole == "Food Processor" || accountRole == "Retailer" || accountRole == "Distributor") {
            Text("Buyer Category", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MarketplaceCatalog.BUYER_CATEGORIES_9.forEach { bc ->
                    FilterChip(selected = buyerCat == bc, onClick = { buyerCat = bc }, label = { Text(bc) })
                }
            }
        }
        OutlinedTextField(orgName, { orgName = it }, label = { Text("Farm / Business / Co-op Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(country, { country = it }, label = { Text("Country") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(region, { region = it }, label = { Text("Region / State") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CurrencyOption.entries.forEach { c ->
                FilterChip(selected = currency == c.code, onClick = { currency = c.code }, label = { Text(c.code) })
            }
        }
        OutlinedTextField(unit, { unit = it }, label = { Text("Preferred Measurement Unit") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Explicitly share business phone/email publicly", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = sharePublic, onCheckedChange = { sharePublic = it })
        }
        if (sharePublic) {
            OutlinedTextField(publicPhone, { publicPhone = it }, label = { Text("Public Business Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(publicEmail, { publicEmail = it }, label = { Text("Public Business Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        OutlinedTextField(bio, { bio = it }, label = { Text("Trading Bio & Produce Focus") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                onSave(displayName, accountRole, buyerCat, orgName, country, region, currency, unit, contactPref, publicPhone, publicEmail, sharePublic, bio)
            },
            modifier = Modifier.fillMaxWidth().testTag("mkt_save_profile_btn")
        ) {
            Text("Save Marketplace Profile")
        }
    }
}
