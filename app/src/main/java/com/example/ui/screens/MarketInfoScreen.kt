package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.CurrencyOption
import com.example.data.local.MarketEntryEntity
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.TagPill

private data class MarketLocationDirectoryItem(
    val marketName: String,
    val countyCountry: String,
    val marketDays: String,
    val keyCommodities: String,
    val logisticsTip: String
)

private data class BuyerDirectoryItem(
    val buyerType: String,
    val regionsServed: String,
    val commodities: String,
    val qualityRequirements: String,
    val verificationNote: String
)

private fun formatMarketAmount(kesAmount: Double, currency: CurrencyOption): String {
    val converted = kesAmount * currency.rateFromKes
    return if (currency == CurrencyOption.USD) {
        "${currency.code} ${"%,.2f".format(converted)}"
    } else {
        "${currency.code} ${"%,.0f".format(converted)}"
    }
}

@Composable
fun MarketInfoScreen(
    language: AppLanguage,
    currency: CurrencyOption,
    entries: List<MarketEntryEntity>,
    isRefreshingMarkets: Boolean = false,
    marketFeedStatus: String? = null,
    onRefreshFeeds: () -> Unit = {},
    onCurrencyChange: (CurrencyOption) -> Unit,
    onSubmitEntry: (
        commodity: String,
        category: String,
        marketLocation: String,
        wholesaleKes: Double,
        retailKes: Double,
        unit: String,
        trend: String,
        buyerInfo: String
    ) -> Unit,
    onBack: (() -> Unit)? = null,
    showTopBar: Boolean = true
) {
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI
    var activeTab by remember { mutableStateOf("Prices") }
    var query by remember { mutableStateOf("") }
    var filterCat by remember { mutableStateOf("All") }
    var filterUnit by remember { mutableStateOf("All") }
    var verificationFilter by remember { mutableStateOf("All") }
    var showSubmitDialog by remember { mutableStateOf(false) }

    val availableUnits = remember(entries) {
        (listOf("All") + entries.map { it.unit }.filter { it.isNotBlank() }).distinct()
    }

    val filtered = remember(entries, query, filterCat, filterUnit, verificationFilter) {
        entries.filter { e ->
            val catOk = filterCat == "All" || e.category == filterCat
            val unitOk = filterUnit == "All" || e.unit.equals(filterUnit, ignoreCase = true)
            val verOk = when (verificationFilter) {
                "Verified Provider" -> e.verificationStatus == "verified_provider"
                "Community / Unverified" -> e.verificationStatus == "user_submitted" || e.verificationStatus == "community_submitted_unverified" || e.sourceLabel.contains("Submitted", true)
                "Sample Reference" -> e.verificationStatus == "sample_reference" || e.sourceLabel == "Sample Reference"
                else -> true
            }
            val qOk = query.isBlank() ||
                e.commodity.contains(query, ignoreCase = true) ||
                e.marketLocation.contains(query, ignoreCase = true) ||
                e.collectionDate.contains(query, ignoreCase = true)
            catOk && unitOk && verOk && qOk
        }
    }

    val marketLocations = remember {
        listOf(
            MarketLocationDirectoryItem("Wakulima Market", "Nairobi, Kenya", "Daily (Peak 4am–10am)", "Potatoes, Tomatoes, Onions, Cabbage, Fruits", "Sort into Grade 1 & Grade 2 before arrival; negotiate per standard crate/bag."),
            MarketLocationDirectoryItem("Kongowea Market", "Mombasa, Kenya", "Daily wholesale & retail", "Tomatoes, Bananas, Mangoes, Coconut, Dry Maize", "Coastal heat speeds spoilage — dispatch early morning or use ventilated crates."),
            MarketLocationDirectoryItem("Wakulima Wholesale", "Nakuru, Kenya", "Daily (Tue & Fri major)", "Potatoes, Maize, Beans, Carrots, Kale", "Central Rift hub connecting growers to Nairobi and Western transport corridors."),
            MarketLocationDirectoryItem("Kibuye Market", "Kisumu, Kenya", "Daily (Sunday peak)", "Maize, Sorghum, Beans, Tilapia, Vegetables", "High demand for aflatoxin-safe dry grains and fresh leafy greens."),
            MarketLocationDirectoryItem("Karatina Open-Air Market", "Nyeri, Kenya", "Tue, Thu, Sat", "Potatoes, Bananas, Tomatoes, French Beans, Dairy feed", "Strong aggregation point for Mt. Kenya horticultural smallholders."),
            MarketLocationDirectoryItem("Eldoret Municipal Market", "Uasin Gishu, Kenya", "Daily", "Maize, Wheat, Irish Potatoes, Passion Fruit, Milk", "Major grain pricing hub; confirm moisture meter readings before bulk grain sale."),
            MarketLocationDirectoryItem("Owino / St. Balikuddembe", "Kampala, Uganda", "Daily", "Matooke, Beans, Maize, Groundnuts, Fish", "Regional cross-border grain and pulse demand hub."),
            MarketLocationDirectoryItem("Kariakoo Market", "Dar es Salaam, Tanzania", "Daily", "Onions, Rice, Tomatoes, Mangoes, Cashews", "Check EAC cross-border phytosanitary & certificate-of-origin rules.")
        )
    }

    val buyers = remember {
        listOf(
            BuyerDirectoryItem("County Grain Aggregation Co-ops & NCPB Depots", "Rift Valley, Western, Eastern Kenya", "Dry Maize, Beans, Sorghum, Wheat", "Moisture <= 13.5%, clean winnowed grain, zero mould", "Reference Directory — Confirm current intake window & moisture test terms directly at depot."),
            BuyerDirectoryItem("Horticultural Export Packhouses", "Kirinyaga, Murang'a, Meru, Naivasha", "French Beans, Snow Peas, Hass Avocado, Herbs", "GLOBALG.A.P. / KEPHIS traceability, strict PHI spray logs", "Reference Directory — Sign written outgrower contract before planting."),
            BuyerDirectoryItem("Dairy Farmers Cooperative Societies", "Kiambu, Nyeri, Nakuru, Uasin Gishu, Nandi", "Chilled Raw Milk", "Morning delivery < 2 hrs post-milking, clean aluminum/stainless cans, zero antibiotics", "Reference Directory — Verify monthly payout schedule & butterfat bonus."),
            BuyerDirectoryItem("Supermarket Fresh Produce Aggregators", "Nairobi, Mombasa, Kisumu, Kampala", "Tomatoes, Capsicums, Spinach, Onions, Potatoes", "Uniform grading, plastic crates, consistent weekly volumes", "Reference Directory — Request written purchase order & payment cycle terms."),
            BuyerDirectoryItem("Poultry & Meat Processors / Butcheries", "Major Urban Centers", "Broilers, Improved Kienyeji, Goats, Pigs", "Target live weight, clean vaccination history, transport permit", "Reference Directory — Always verify buyer ID and payment on weighing.")
        )
    }

    Scaffold(
        topBar = {
            if (showTopBar && onBack != null) {
                AgriSubTopBar(title = s.navMarket, onBack = onBack)
            }
        },
        floatingActionButton = {
            if (activeTab == "Prices") {
                FloatingActionButton(
                    onClick = { showSubmitDialog = true },
                    modifier = Modifier.testTag("submit_market_price_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Submit market price")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SafetyNoticeCard(
                    text = if (isSw) {
                        "Uwazi wa Data: 'Sample Reference' ni mifano ya kielimu, 'Farmer Submitted' ni bei zilizowasilishwa na wakulima, na 'Verified Provider' ni vyanzo vilivyothibitishwa. Thibitisha na mnunuzi kabla ya kusafirisha."
                    } else {
                        "Data Source Transparency: 'Sample Reference' are illustrative benchmarks, 'Farmer Submitted' are community-entered observations, and 'Verified Provider' indicates live linked feeds. Confirm live buyer quotes before dispatch."
                    },
                    isWarning = false
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Prices" to (if (isSw) "Bei za Soko" else "Market Prices"),
                        "Locations" to (if (isSw) "Masoko Makubwa" else "Market Locations"),
                        "Buyers" to (if (isSw) "Wanunuzi" else "Buyer Directory")
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = activeTab == key,
                            onClick = { activeTab = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("market_tab_$key")
                        )
                    }
                }
            }

            if (activeTab == "Prices") {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = currency == opt,
                                    onClick = { onCurrencyChange(opt) },
                                    label = { Text(opt.code) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onRefreshFeeds,
                            enabled = !isRefreshingMarkets,
                            modifier = Modifier.testTag("refresh_market_feeds_button")
                        ) {
                            if (isRefreshingMarkets) {
                                CircularProgressIndicator(modifier = Modifier.height(16.dp).width(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh market feeds")
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync")
                        }
                    }
                    if (!marketFeedStatus.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(marketFeedStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text(AppStringsExtended.get(language).searchMarketHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All", "Crop", "Livestock").forEach { cat ->
                            FilterChip(selected = filterCat == cat, onClick = { filterCat = cat }, label = { Text(cat) })
                        }
                        availableUnits.take(6).forEach { u ->
                            FilterChip(selected = filterUnit == u, onClick = { filterUnit = u }, label = { Text("Unit: $u") })
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("All", "Verified Provider", "Community / Unverified", "Sample Reference").forEach { vf ->
                            FilterChip(selected = verificationFilter == vf, onClick = { verificationFilter = vf }, label = { Text(vf) })
                        }
                    }
                }

                items(filtered, key = { it.id }) { item ->
                    MarketEntryCard(item, currency)
                }
            } else if (activeTab == "Locations") {
                items(marketLocations, key = { it.marketName }) { loc ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(loc.marketName, style = MaterialTheme.typography.titleMedium)
                                    Text(loc.countyCountry, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                TagPill(text = "Reference Directory")
                            }
                            Text("Peak Trading: ${loc.marketDays}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("Commodities: ${loc.keyCommodities}", style = MaterialTheme.typography.bodySmall)
                            Text("Logistics Tip: ${loc.logisticsTip}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(buyers, key = { it.buyerType }) { b ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(b.buyerType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            }
                            TagPill(text = b.verificationNote)
                            Text("Regions: ${b.regionsServed}", style = MaterialTheme.typography.bodySmall)
                            Text("Commodities: ${b.commodities}", style = MaterialTheme.typography.bodySmall)
                            Text("Quality & Grading: ${b.qualityRequirements}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        SubmitMarketDialog(
            onDismiss = { showSubmitDialog = false },
            onSave = { com, cat, loc, ws, rt, unit, tr, buyer ->
                onSubmitEntry(com, cat, loc, ws, rt, unit, tr, buyer)
                showSubmitDialog = false
            }
        )
    }
}

@Composable
private fun MarketEntryCard(entry: MarketEntryEntity, currency: CurrencyOption) {
    val wholesaleColor = MaterialTheme.colorScheme.primary
    val retailColor = MaterialTheme.colorScheme.secondary
    val maxPrice = entry.retailPriceKes.coerceAtLeast(entry.wholesalePriceKes).coerceAtLeast(1.0)

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagPill(text = entry.category)
                    TagPill(
                        text = when (entry.verificationStatus) {
                            "verified_provider" -> "Verified Provider"
                            "user_submitted", "community_submitted_unverified" -> "Community Submitted (Unverified)"
                            else -> entry.sourceLabel
                        },
                        containerColor = when (entry.verificationStatus) {
                            "verified_provider" -> MaterialTheme.colorScheme.primaryContainer
                            "user_submitted", "community_submitted_unverified" -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (entry.trend) {
                            "UP" -> Icons.Default.TrendingUp
                            "DOWN" -> Icons.Default.TrendingDown
                            else -> Icons.Default.TrendingFlat
                        },
                        contentDescription = entry.trend,
                        tint = when (entry.trend) {
                            "UP" -> MaterialTheme.colorScheme.primary
                            "DOWN" -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(entry.trend, style = MaterialTheme.typography.labelSmall)
                }
            }

            Text(entry.commodity, style = MaterialTheme.typography.titleMedium)
            Text(
                "${entry.marketLocation} • Unit: ${entry.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Source: ${entry.dataProvider} • Collected: ${entry.collectionDate}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Wholesale: ${formatMarketAmount(entry.wholesalePriceKes, currency)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Retail: ${formatMarketAmount(entry.retailPriceKes, currency)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                    val wsRatio = (entry.wholesalePriceKes / maxPrice).toFloat().coerceIn(0f, 1f)
                    val rtRatio = (entry.retailPriceKes / maxPrice).toFloat().coerceIn(0f, 1f)
                    drawRoundRect(
                        color = retailColor.copy(alpha = 0.35f),
                        size = Size(size.width * rtRatio, size.height),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = wholesaleColor,
                        size = Size(size.width * wsRatio, size.height),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }

            Text("Buyers: ${entry.buyerInfo}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SubmitMarketDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, Double, String, String, String) -> Unit
) {
    var commodity by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Crop") }
    var location by remember { mutableStateOf("Nakuru Wakulima") }
    var wholesale by remember { mutableStateOf("") }
    var retail by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("per kg") }
    var trend by remember { mutableStateOf("STABLE") }
    var buyer by remember { mutableStateOf("Local Wholesalers") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Local Market Price (KES)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = category == "Crop", onClick = { category = "Crop" }, label = { Text("Crop") })
                    FilterChip(selected = category == "Livestock", onClick = { category = "Livestock" }, label = { Text("Livestock") })
                }
                OutlinedTextField(commodity, { commodity = it }, label = { Text("Commodity") }, singleLine = true)
                OutlinedTextField(location, { location = it }, label = { Text("Market Location") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        wholesale, { wholesale = it }, label = { Text("Wholesale KES") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        retail, { retail = it }, label = { Text("Retail KES") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                OutlinedTextField(unit, { unit = it }, label = { Text("Unit (e.g. 90 kg bag, per kg)") }, singleLine = true)
                OutlinedTextField(buyer, { buyer = it }, label = { Text("Buyer Info") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("UP", "STABLE", "DOWN").forEach { t ->
                        FilterChip(selected = trend == t, onClick = { trend = t }, label = { Text(t) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ws = wholesale.toDoubleOrNull() ?: 0.0
                    val rt = retail.toDoubleOrNull() ?: ws
                    if (commodity.isNotBlank() && ws > 0) {
                        onSave(commodity.trim(), category, location.trim(), ws, rt, unit.trim(), trend, buyer.trim())
                    }
                }
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
