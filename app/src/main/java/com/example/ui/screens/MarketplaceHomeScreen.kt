package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.MarketplaceCatalog
import com.example.data.local.BuyerRequirementEntity
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmerProfile
import com.example.data.local.MarketEntryEntity
import com.example.data.local.MarketplaceFavoriteEntity
import com.example.data.local.MarketplaceInquiryEntity
import com.example.data.local.MarketplaceListingEntity
import com.example.data.local.MarketplaceOrderEntity
import com.example.data.local.MarketplaceProfileEntity
import com.example.data.local.SupplierProfileEntity
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

private val MARKETPLACE_SECTIONS_12 = listOf(
    "Marketplace Home",
    "Browse Produce",
    "Find Buyers",
    "Buyer Requests",
    "Farm Inputs",
    "Suppliers",
    "Market Prices",
    "My Listings",
    "My Inquiries",
    "My Orders",
    "Saved Products",
    "Marketplace Profile"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgriSmartMarketplaceScreen(
    profile: FarmerProfile,
    mktProfile: MarketplaceProfileEntity?,
    listings: List<MarketplaceListingEntity>,
    requirements: List<BuyerRequirementEntity>,
    suppliers: List<SupplierProfileEntity>,
    inquiries: List<MarketplaceInquiryEntity>,
    orders: List<MarketplaceOrderEntity>,
    favorites: List<MarketplaceFavoriteEntity>,
    marketEntries: List<MarketEntryEntity>,
    isMarketplaceBusy: Boolean,
    isRefreshingMarkets: Boolean,
    marketFeedStatus: String?,
    aiResult: String?,
    onSyncMarketplace: () -> Unit,
    onRefreshMarketFeeds: () -> Unit,
    onCurrencyChange: (CurrencyOption) -> Unit,
    onSubmitMarketPrice: (String, String, String, Double, Double, String, String, String) -> Unit,
    onCreateListing: (String, String, String, String, Double, String, Double, String, String, String, String, String, String, String, ByteArray?, String, String) -> Unit,
    onTogglePauseListing: (MarketplaceListingEntity) -> Unit,
    onRenewListing: (MarketplaceListingEntity) -> Unit,
    onDeleteListing: (MarketplaceListingEntity) -> Unit,
    onCreateRequirement: (String, String, String, Double, String, Double?, Double?, String, String, String, String, String, String, String) -> Unit,
    onRegisterSupplier: (String, String, String, String, String, List<String>, String, String, String) -> Unit,
    onToggleFavorite: (String, String, String, String) -> Unit,
    onSendInquiry: (String, String, String, String, String, String, Double?, Double?, String, String) -> Unit,
    onReplyInquiry: (MarketplaceInquiryEntity, String, Double?, Double?) -> Unit,
    onUpdateInquiryStatus: (MarketplaceInquiryEntity, String) -> Unit,
    onRecordOrder: (String, String, String, String, Double, String, Double, String, String, String, String, String) -> Unit,
    onAdvanceOrderStatus: (MarketplaceOrderEntity, String) -> Unit,
    onSaveMarketplaceProfile: (String, String, String, String, String, String, String, String, String, String, String, Boolean, String) -> Unit,
    onSubmitReview: (String, String, Int, String) -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
    onRunAiAssistant: (String, String) -> Unit,
    onClearAiResult: () -> Unit,
    initialBrowseQuery: String? = null,
    initialListingDraft: com.example.data.catalog.HarvestListingDraft? = null,
    onClearPrefills: () -> Unit = {},
    onBack: () -> Unit
) {
    var activeSection by remember { mutableStateOf("Marketplace Home") }
    var browseCategoryPreset by remember { mutableStateOf("All") }
    var browseQueryPreset by remember { mutableStateOf("") }
    var showAiDialog by remember { mutableStateOf(false) }
    var aiTaskPreset by remember { mutableStateOf("write_description") }
    var aiContextPreset by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { onSyncMarketplace() }
    LaunchedEffect(initialBrowseQuery) {
        if (!initialBrowseQuery.isNullOrBlank()) {
            browseQueryPreset = initialBrowseQuery
            activeSection = "Farm Inputs"
        }
    }
    LaunchedEffect(initialListingDraft) {
        if (initialListingDraft != null) {
            activeSection = "My Listings"
        }
    }

    Scaffold(
        topBar = {
            AgriSubTopBar(
                title = "AgriSmart Marketplace",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showAiDialog = true }, modifier = Modifier.testTag("mkt_open_ai_button")) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Marketplace Assistant")
                    }
                    IconButton(onClick = onSyncMarketplace, enabled = !isMarketplaceBusy, modifier = Modifier.testTag("mkt_sync_button")) {
                        if (isMarketplaceBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync Marketplace")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeSection == "Marketplace Home" || activeSection == "Browse Produce") {
                FloatingActionButton(
                    onClick = { activeSection = "My Listings" },
                    modifier = Modifier.testTag("mkt_home_post_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Post product listing")
                }
            }
        }
    ) { innerPadding ->
        if (activeSection == "Market Prices") {
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                MarketplaceNavStrip(
                    activeSection = activeSection,
                    onSelect = { activeSection = it }
                )
                MarketInfoScreen(
                    language = profile.language,
                    currency = profile.currency,
                    entries = marketEntries,
                    isRefreshingMarkets = isRefreshingMarkets,
                    marketFeedStatus = marketFeedStatus,
                    onRefreshFeeds = onRefreshMarketFeeds,
                    onCurrencyChange = onCurrencyChange,
                    onSubmitEntry = onSubmitMarketPrice,
                    onBack = null,
                    showTopBar = false
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    MarketplaceNavStrip(
                        activeSection = activeSection,
                        onSelect = {
                            if (it != "Browse Produce") browseCategoryPreset = "All"
                            activeSection = it
                        }
                    )
                }

                item {
                    when (activeSection) {
                        "Marketplace Home" -> MarketplaceHomeOverview(
                            profile = profile,
                            listings = listings,
                            requirements = requirements,
                            suppliers = suppliers,
                            favorites = favorites,
                            onNavigateSection = { sec, cat ->
                                browseCategoryPreset = cat
                                activeSection = sec
                            },
                            onToggleFavorite = onToggleFavorite,
                            onOpenAiAssistant = { task, ctx ->
                                aiTaskPreset = task
                                aiContextPreset = ctx
                                showAiDialog = true
                            }
                        )
                        "Browse Produce", "Farm Inputs", "Saved Products" -> MarketplaceBrowseSection(
                            mode = activeSection,
                            listings = listings,
                            favorites = favorites,
                            userCountry = profile.country,
                            userRegion = profile.region,
                            initialCategoryFilter = browseCategoryPreset,
                            initialQuery = browseQueryPreset,
                            onToggleFavorite = onToggleFavorite,
                            onSendInquiry = { listingId, recId, recName, subj, msg, qty, price, unit, curr ->
                                onSendInquiry(listingId, "", recId, recName, subj, msg, qty, price, unit, curr)
                            },
                            onSubmitReview = onSubmitReview,
                            onSubmitReport = onSubmitReport,
                            onAskAiCompare = { ctx ->
                                aiTaskPreset = "compare_listings"
                                aiContextPreset = ctx
                                showAiDialog = true
                            }
                        )
                        "Find Buyers", "Buyer Requests", "Suppliers" -> MarketplaceBuyersSuppliersSection(
                            mode = activeSection,
                            requirements = requirements,
                            myListings = listings.filter { it.isMine },
                            suppliers = suppliers,
                            defaultCountry = profile.country,
                            defaultRegion = profile.region,
                            defaultCurrency = profile.currency.code,
                            onCreateRequirement = onCreateRequirement,
                            onRegisterSupplier = onRegisterSupplier,
                            onContactCounterparty = { reqId, recId, recName, subj, msg, unit, curr ->
                                onSendInquiry("", reqId, recId, recName, subj, msg, null, null, unit, curr)
                            },
                            onAskAiSummarize = { ctx ->
                                aiTaskPreset = "summarize_request"
                                aiContextPreset = ctx
                                showAiDialog = true
                            }
                        )
                        else -> MarketplaceWorkspaceSection(
                            mode = activeSection,
                            profile = profile,
                            mktProfile = mktProfile,
                            myListings = listings.filter { it.isMine },
                            inquiries = inquiries,
                            orders = orders,
                            onCreateListing = onCreateListing,
                            onTogglePauseListing = onTogglePauseListing,
                            onRenewListing = onRenewListing,
                            onDeleteListing = onDeleteListing,
                            onReplyInquiry = onReplyInquiry,
                            onUpdateInquiryStatus = onUpdateInquiryStatus,
                            onRecordOrder = onRecordOrder,
                            onAdvanceOrderStatus = onAdvanceOrderStatus,
                            onSaveMarketplaceProfile = onSaveMarketplaceProfile,
                            onAskAiListing = { ctx ->
                                aiTaskPreset = "write_description"
                                aiContextPreset = ctx
                                showAiDialog = true
                            },
                            initialListingDraft = initialListingDraft,
                            onClearListingDraft = onClearPrefills
                        )
                    }
                }
            }
        }
    }

    if (showAiDialog) {
        MarketplaceAssistantDialog(
            initialTask = aiTaskPreset,
            initialContext = aiContextPreset,
            aiResult = aiResult,
            isBusy = isMarketplaceBusy,
            onRunAssistant = onRunAiAssistant,
            onDismiss = {
                onClearAiResult()
                showAiDialog = false
            }
        )
    }
}

@Composable
private fun MarketplaceNavStrip(
    activeSection: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MARKETPLACE_SECTIONS_12.forEach { sec ->
            FilterChip(
                selected = activeSection == sec,
                onClick = { onSelect(sec) },
                label = { Text(sec) },
                modifier = Modifier.testTag("mkt_nav_${sec.lowercase().replace(" ", "_")}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketplaceHomeOverview(
    profile: FarmerProfile,
    listings: List<MarketplaceListingEntity>,
    requirements: List<BuyerRequirementEntity>,
    suppliers: List<SupplierProfileEntity>,
    favorites: List<MarketplaceFavoriteEntity>,
    onNavigateSection: (section: String, categoryPreset: String) -> Unit,
    onToggleFavorite: (String, String, String, String) -> Unit,
    onOpenAiAssistant: (task: String, context: String) -> Unit
) {
    val approvedListings = remember(listings) { listings.filter { it.moderationStatus == "approved" || it.isMine } }
    val featured = remember(approvedListings) { approvedListings.filter { it.isFeatured }.ifEmpty { approvedListings.take(3) } }
    val regional = remember(approvedListings, profile.region) {
        approvedListings.filter { it.region.contains(profile.region, true) || it.country.equals(profile.country, true) }.take(4)
    }
    val verifiedSuppliers = remember(suppliers) { suppliers.filter { it.verificationStatus == "Verified" } }
    val favIds = remember(favorites) { favorites.map { it.targetId }.toSet() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("AgriSmart Marketplace — ${profile.region}, ${profile.country} (${profile.currency.code})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Connect directly with produce buyers, farmers, cooperatives, exporters, and verified agricultural input suppliers.", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { onNavigateSection("My Listings", "All") }) { Text("Sell Produce") }
                    OutlinedButton(onClick = { onNavigateSection("Buyer Requests", "All") }) { Text("Post Buyer Request") }
                    OutlinedButton(onClick = { onOpenAiAssistant("write_description", "") }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI Assistant")
                    }
                }
            }
        }

        // Quick Sector Cards: Livestock, Equipment, Farm Inputs, Market Prices
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SectorQuickCard("Livestock & Dairy", Icons.Default.Pets, Modifier.weight(1f)) { onNavigateSection("Browse Produce", "Livestock") }
            SectorQuickCard("Equipment", Icons.Default.Build, Modifier.weight(1f)) { onNavigateSection("Farm Inputs", "Machinery") }
            SectorQuickCard("Farm Inputs", Icons.Default.Inventory2, Modifier.weight(1f)) { onNavigateSection("Farm Inputs", "All") }
            SectorQuickCard("Suppliers", Icons.Default.Storefront, Modifier.weight(1f)) { onNavigateSection("Suppliers", "All") }
        }

        SectionHeader(title = "Popular Crop & Produce Categories", subtitle = "22 agricultural categories")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MarketplaceCatalog.PRODUCE_CATEGORIES_22.forEach { cat ->
                FilterChip(
                    selected = false,
                    onClick = { onNavigateSection("Browse Produce", cat) },
                    label = { Text(cat) }
                )
            }
        }

        SectionHeader(title = "Featured & Recently Listed Produce", subtitle = "Regional & global farm listings")
        if (featured.isEmpty()) {
            EmptyStateCard(
                title = "No live listings published yet",
                subtitle = "Publish your first produce or livestock listing in My Listings. AgriSmart never displays fabricated marketplace listings."
            )
        } else {
            featured.forEach { l ->
                val targetId = l.remoteId.ifBlank { l.id.toString() }
                MarketplaceListingCard(
                    listing = l,
                    isSaved = targetId in favIds,
                    onToggleSave = { onToggleFavorite("listing", targetId, l.title, "${l.currency} ${l.askingPrice}/${l.unit}") },
                    onOpenDetail = { onNavigateSection("Browse Produce", l.category) }
                )
            }
        }

        if (regional.isNotEmpty()) {
            SectionHeader(title = "Regional Listings (${profile.region}, ${profile.country})")
            regional.forEach { l ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onNavigateSection("Browse Produce", l.category) }) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(l.title, style = MaterialTheme.typography.titleSmall)
                            Text("${l.availableQuantity} ${l.unit} • ${l.region}, ${l.country}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${l.currency} ${l.askingPrice}/${l.unit}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        SectionHeader(title = "Featured Buyers & Active Requests", subtitle = "Open demand from verified buyer categories")
        if (requirements.isEmpty()) {
            EmptyStateCard(title = "No buyer requirements posted yet", subtitle = "Wholesalers, processors, and cooperatives can publish purchase requests in Buyer Requests.")
        } else {
            requirements.take(3).forEach { r ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onNavigateSection("Find Buyers", "All") }) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${r.productNeeded} (${r.quantityRequired} ${r.unit})", style = MaterialTheme.typography.titleSmall)
                            TagPill(text = r.buyerCategory)
                        }
                        Text("${r.buyerDisplayName} • ${r.region}, ${r.country}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        SectionHeader(title = "Verified Suppliers Spotlight", subtitle = "Administrator-verified agricultural input providers")
        if (verifiedSuppliers.isEmpty()) {
            EmptyStateCard(title = "No verified suppliers yet", subtitle = "Suppliers can register in Suppliers Directory; Verified badges appear only after admin review.")
        } else {
            verifiedSuppliers.take(3).forEach { s ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onNavigateSection("Suppliers", "All") }) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Verified, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.businessName, style = MaterialTheme.typography.titleSmall)
                            Text("${s.region}, ${s.country} • ${s.categoriesText}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Marketplace Safety Guidance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                MarketplaceCatalog.MARKETPLACE_SAFETY_GUIDANCE.forEach { tip ->
                    Text("• $tip", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SectorQuickCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(modifier = modifier.clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
