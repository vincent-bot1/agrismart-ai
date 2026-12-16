package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.catalog.MarketplaceCatalog
import com.example.data.local.BuyerRequirementEntity
import com.example.data.local.MarketplaceListingEntity
import com.example.data.local.SupplierProfileEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@Composable
fun MarketplaceBuyersSuppliersSection(
    mode: String, // "Find Buyers" | "Buyer Requests" | "Suppliers"
    requirements: List<BuyerRequirementEntity>,
    myListings: List<MarketplaceListingEntity>,
    suppliers: List<SupplierProfileEntity>,
    defaultCountry: String,
    defaultRegion: String,
    defaultCurrency: String,
    onCreateRequirement: (
        buyerCategory: String,
        productNeeded: String,
        category: String,
        qty: Double,
        unit: String,
        minPrice: Double?,
        maxPrice: Double?,
        currency: String,
        country: String,
        region: String,
        deliveryPref: String,
        deliveryDate: String,
        qualityReq: String,
        notes: String
    ) -> Unit,
    onRegisterSupplier: (
        businessName: String,
        description: String,
        country: String,
        region: String,
        contactInfo: String,
        categories: List<String>,
        websiteUrl: String,
        productSummary: String,
        registrationRef: String
    ) -> Unit,
    onContactCounterparty: (
        requirementRemoteId: String,
        recipientId: String,
        recipientName: String,
        subject: String,
        message: String,
        unit: String,
        currency: String
    ) -> Unit,
    onAskAiSummarize: (String) -> Unit
) {
    if (mode == "Suppliers") {
        SuppliersDirectorySection(
            suppliers = suppliers,
            defaultCountry = defaultCountry,
            defaultRegion = defaultRegion,
            onRegisterSupplier = onRegisterSupplier,
            onContactSupplier = { sup, msg ->
                onContactCounterparty("", sup.userId, sup.businessName, "Supplier Inquiry: ${sup.businessName}", msg, "unit", defaultCurrency)
            }
        )
        return
    }

    var search by remember { mutableStateOf("") }
    var selectedBuyerCat by remember { mutableStateOf("All") }
    var matchMyProduce by remember { mutableStateOf(mode == "Find Buyers") }
    var showCreateReq by remember { mutableStateOf(false) }
    var contactTarget by remember { mutableStateOf<BuyerRequirementEntity?>(null) }

    val list = remember(requirements, myListings, search, selectedBuyerCat, matchMyProduce) {
        val base = if (matchMyProduce) MarketplaceCatalog.matchRequirementsForListings(requirements, myListings) else requirements
        base.filter { r ->
            val catOk = selectedBuyerCat == "All" || r.buyerCategory.equals(selectedBuyerCat, ignoreCase = true)
            val qOk = search.isBlank() || r.productNeeded.contains(search, true) || r.buyerDisplayName.contains(search, true) || r.region.contains(search, true)
            catOk && qOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(
                title = mode,
                subtitle = "Connect directly with verified wholesalers, processors, cooperatives & retailers"
            )
            Button(onClick = { showCreateReq = true }, modifier = Modifier.testTag("mkt_post_buyer_req_btn")) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Post Request")
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search needed crop, buyer type, or region...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = matchMyProduce, onClick = { matchMyProduce = !matchMyProduce }, label = { Text("Match My Listings") })
            (listOf("All") + MarketplaceCatalog.BUYER_CATEGORIES_9).forEach { cat ->
                FilterChip(selected = selectedBuyerCat == cat, onClick = { selectedBuyerCat = cat }, label = { Text(cat) })
            }
        }

        if (list.isEmpty()) {
            EmptyStateCard(
                title = "No buyer purchase requests yet",
                subtitle = "Buyers, wholesalers, cooperatives, and exporters can post active requirements here. No synthetic buyer demand is generated."
            )
        } else {
            list.forEach { req ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TagPill(text = req.buyerCategory)
                            TagPill(text = req.status)
                        }
                        Text("${req.productNeeded} • ${req.quantityRequired} ${req.unit}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        val priceText = if (req.preferredPriceMin != null && req.preferredPriceMax != null) {
                            "Target Price: ${req.currency} ${req.preferredPriceMin}–${req.preferredPriceMax} / ${req.unit}"
                        } else "Target Price: Negotiable (${req.currency})"
                        Text(priceText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Buyer: ${req.buyerDisplayName} • ${req.region}, ${req.country}", style = MaterialTheme.typography.bodySmall)
                        if (req.qualityRequirements.isNotBlank()) Text("Quality Needed: ${req.qualityRequirements}", style = MaterialTheme.typography.bodySmall)
                        if (req.requiredDeliveryDate.isNotBlank()) Text("Required by: ${req.requiredDeliveryDate} (${req.deliveryPreference})", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { contactTarget = req }) {
                                Icon(Icons.Default.Send, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Contact Buyer")
                            }
                            OutlinedButton(onClick = {
                                onAskAiSummarize("Buyer: ${req.buyerDisplayName} (${req.buyerCategory})\nProduct: ${req.productNeeded}, ${req.quantityRequired} ${req.unit}\nLocation: ${req.region}, ${req.country}\nQuality: ${req.qualityRequirements}\nNotes: ${req.additionalInfo}")
                            }) { Text("AI Summarize") }
                        }
                    }
                }
            }
        }
    }

    if (showCreateReq) {
        CreateBuyerRequestDialog(
            defaultCountry = defaultCountry,
            defaultRegion = defaultRegion,
            defaultCurrency = defaultCurrency,
            onDismiss = { showCreateReq = false },
            onSave = { bc, prod, cat, qty, unit, pMin, pMax, curr, ctry, reg, delPref, delDate, qual, notes ->
                onCreateRequirement(bc, prod, cat, qty, unit, pMin, pMax, curr, ctry, reg, delPref, delDate, qual, notes)
                showCreateReq = false
            }
        )
    }

    contactTarget?.let { req ->
        var msg by remember { mutableStateOf("Hello ${req.buyerDisplayName}, I can supply ${req.productNeeded} (${req.quantityRequired} ${req.unit}).") }
        AlertDialog(
            onDismissRequest = { contactTarget = null },
            title = { Text("Contact ${req.buyerDisplayName}") },
            text = {
                OutlinedTextField(msg, { msg = it }, label = { Text("Offer / message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    onContactCounterparty(req.remoteId, req.buyerId, req.buyerDisplayName, "Supply for ${req.productNeeded}", msg, req.unit, req.currency)
                    contactTarget = null
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { contactTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SuppliersDirectorySection(
    suppliers: List<SupplierProfileEntity>,
    defaultCountry: String,
    defaultRegion: String,
    onRegisterSupplier: (String, String, String, String, String, List<String>, String, String, String) -> Unit,
    onContactSupplier: (SupplierProfileEntity, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("All") }
    var showRegister by remember { mutableStateOf(false) }
    var contactSupplier by remember { mutableStateOf<SupplierProfileEntity?>(null) }

    val filtered = remember(suppliers, search, selectedCat) {
        suppliers.filter { s ->
            val catOk = selectedCat == "All" || s.categoriesText.contains(selectedCat, ignoreCase = true)
            val qOk = search.isBlank() || s.businessName.contains(search, true) || s.description.contains(search, true) || s.region.contains(search, true)
            catOk && qOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(title = "Agricultural Suppliers Directory", subtitle = "Inputs, machinery, veterinary services & agritech")
            Button(onClick = { showRegister = true }, modifier = Modifier.testTag("mkt_register_supplier_btn")) {
                Icon(Icons.Default.Business, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Register")
            }
        }
        SafetyNoticeCard(
            text = "Supplier verification badges are granted exclusively after administrator verification review. New registrations display 'Pending review'.",
            isWarning = false
        )
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search agrovet, seeds, irrigation, machinery...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf("All") + MarketplaceCatalog.SUPPLIER_CATEGORIES_12).forEach { c ->
                FilterChip(selected = selectedCat == c, onClick = { selectedCat = c }, label = { Text(c) })
            }
        }
        if (filtered.isEmpty()) {
            EmptyStateCard(
                title = "No registered suppliers yet",
                subtitle = "Genuine agricultural input suppliers and agrovets can register above and submit business registration references for verification."
            )
        } else {
            filtered.forEach { sup ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(sup.businessName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (sup.verificationStatus == "Verified") {
                                    Icon(Icons.Default.Verified, contentDescription = "Verified Supplier", tint = MaterialTheme.colorScheme.primary)
                                }
                                TagPill(text = sup.verificationStatus)
                            }
                        }
                        Text("${sup.region}, ${sup.country} • Categories: ${sup.categoriesText.ifBlank { "General Inputs" }}", style = MaterialTheme.typography.bodySmall)
                        if (sup.description.isNotBlank()) Text(sup.description, style = MaterialTheme.typography.bodySmall)
                        if (sup.productSummary.isNotBlank()) Text("Products/Services: ${sup.productSummary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(sup.contactInfo, style = MaterialTheme.typography.labelSmall)
                            OutlinedButton(onClick = { contactSupplier = sup }) { Text("Inquire") }
                        }
                    }
                }
            }
        }
    }

    if (showRegister) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var country by remember { mutableStateOf(defaultCountry) }
        var region by remember { mutableStateOf(defaultRegion) }
        var contact by remember { mutableStateOf("") }
        var products by remember { mutableStateOf("") }
        var regRef by remember { mutableStateOf("") }
        var website by remember { mutableStateOf("") }
        var selectedCats by remember { mutableStateOf(setOf("Seeds and seedlings")) }

        AlertDialog(
            onDismissRequest = { showRegister = false },
            title = { Text("Register Agricultural Supplier") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Business / Agrovet Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Supplier Categories", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MarketplaceCatalog.SUPPLIER_CATEGORIES_12.forEach { cat ->
                            FilterChip(
                                selected = cat in selectedCats,
                                onClick = { selectedCats = if (cat in selectedCats) selectedCats - cat else selectedCats + cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(country, { country = it }, label = { Text("Country") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(region, { region = it }, label = { Text("Region") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(products, { products = it }, label = { Text("Products / Services Offered") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text("Business Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(contact, { contact = it }, label = { Text("Business Contact / Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(regRef, { regRef = it }, label = { Text("Registration / License Ref (for Admin Review)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(website, { website = it }, label = { Text("Website (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onRegisterSupplier(name, desc, country, region, contact, selectedCats.toList(), website, products, regRef)
                        showRegister = false
                    }
                }) { Text("Submit Application") }
            },
            dismissButton = { TextButton(onClick = { showRegister = false }) { Text("Cancel") } }
        )
    }

    contactSupplier?.let { sup ->
        var msg by remember { mutableStateOf("Hello ${sup.businessName}, please share price and availability for your farm inputs.") }
        AlertDialog(
            onDismissRequest = { contactSupplier = null },
            title = { Text("Inquire: ${sup.businessName}") },
            text = { OutlinedTextField(msg, { msg = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { onContactSupplier(sup, msg); contactSupplier = null }) { Text("Send") } },
            dismissButton = { TextButton(onClick = { contactSupplier = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CreateBuyerRequestDialog(
    defaultCountry: String,
    defaultRegion: String,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, String, Double?, Double?, String, String, String, String, String, String, String) -> Unit
) {
    var buyerCat by remember { mutableStateOf("Wholesalers") }
    var productNeeded by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Maize") }
    var qtyText by remember { mutableStateOf("1000") }
    var unit by remember { mutableStateOf("kg") }
    var minPrice by remember { mutableStateOf("") }
    var maxPrice by remember { mutableStateOf("") }
    var country by remember { mutableStateOf(defaultCountry) }
    var region by remember { mutableStateOf(defaultRegion) }
    var deliveryPref by remember { mutableStateOf("Buyer Collection or Delivery") }
    var deliveryDate by remember { mutableStateOf("") }
    var qualityReq by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Buyer Requirement") },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Buyer Type", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarketplaceCatalog.BUYER_CATEGORIES_9.forEach { bc ->
                        FilterChip(selected = buyerCat == bc, onClick = { buyerCat = bc }, label = { Text(bc) })
                    }
                }
                OutlinedTextField(productNeeded, { productNeeded = it }, label = { Text("Product Needed *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarketplaceCatalog.PRODUCE_CATEGORIES_22.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qtyText, { qtyText = it }, label = { Text("Quantity *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(minPrice, { minPrice = it }, label = { Text("Min Price ($defaultCurrency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(maxPrice, { maxPrice = it }, label = { Text("Max Price ($defaultCurrency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(country, { country = it }, label = { Text("Country") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(region, { region = it }, label = { Text("Region") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(deliveryPref, { deliveryPref = it }, label = { Text("Collection / Delivery Preference") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(deliveryDate, { deliveryDate = it }, label = { Text("Required Delivery Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(qualityReq, { qualityReq = it }, label = { Text("Quality Requirements (grade, moisture)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Additional Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val qty = qtyText.toDoubleOrNull() ?: 0.0
                if (productNeeded.isNotBlank() && qty > 0) {
                    onSave(buyerCat, productNeeded, category, qty, unit, minPrice.toDoubleOrNull(), maxPrice.toDoubleOrNull(), defaultCurrency, country, region, deliveryPref, deliveryDate, qualityReq, notes)
                }
            }) { Text("Publish Request") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
