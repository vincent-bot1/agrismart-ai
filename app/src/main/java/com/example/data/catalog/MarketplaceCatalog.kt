package com.example.data.catalog

import com.example.data.local.BuyerRequirementEntity
import com.example.data.local.MarketplaceListingEntity

enum class MarketplaceSortOrder(val apiValue: String, val label: String) {
    NEWEST("newest", "Newest"),
    PRICE_ASC("price_asc", "Lowest Price"),
    PRICE_DESC("price_desc", "Highest Price"),
    QTY_DESC("qty_desc", "Largest Quantity"),
    MY_REGION("region", "Regional Match")
}

object MarketplaceCatalog {

    val PRODUCE_CATEGORIES_22 = listOf(
        "Maize",
        "Rice",
        "Wheat",
        "Beans",
        "Peas",
        "Potatoes",
        "Sweet potatoes",
        "Tomatoes",
        "Onions",
        "Cabbages",
        "Fruits",
        "Vegetables",
        "Coffee",
        "Tea",
        "Cereals",
        "Dairy products",
        "Eggs",
        "Poultry",
        "Livestock",
        "Fish",
        "Honey",
        "Other agricultural products"
    )

    val BUYER_CATEGORIES_9 = listOf(
        "Wholesalers",
        "Retailers",
        "Food processors",
        "Hotels and restaurants",
        "Exporters",
        "Distributors",
        "Cooperatives",
        "Institutional buyers",
        "Individual customers"
    )

    val SUPPLIER_CATEGORIES_12 = listOf(
        "Seeds and seedlings",
        "Fertilizer and soil inputs",
        "Irrigation equipment",
        "Farm tools",
        "Machinery",
        "Animal feed",
        "Veterinary services",
        "Packaging",
        "Storage",
        "Transport",
        "Farm advisory services",
        "Agricultural technology"
    )

    val ACCOUNT_ROLES_8 = listOf(
        "Farmer",
        "Buyer",
        "Agricultural Supplier",
        "Cooperative",
        "Distributor",
        "Retailer",
        "Food Processor",
        "Service Provider"
    )

    val MEASUREMENT_UNITS = listOf(
        "kg",
        "tonnes",
        "90 kg bag",
        "50 kg bag",
        "64 kg crate",
        "crate",
        "litre",
        "tray",
        "head",
        "unit"
    )

    val AVAILABILITY_STATUSES = listOf(
        "Available",
        "Low Stock",
        "Paused",
        "Sold Out",
        "Expired"
    )

    val CONTACT_PREFERENCES = listOf(
        "In-App Inquiry Only",
        "Share Phone Upon Agreement",
        "Public Business Contact"
    )

    val INQUIRY_STATUSES = listOf(
        "New",
        "Responded",
        "Negotiating",
        "Accepted",
        "Completed",
        "Cancelled"
    )

    val ORDER_STATUSES = listOf(
        "Inquiry",
        "Offer submitted",
        "Agreement reached",
        "Processing",
        "Ready for collection",
        "In transit",
        "Completed",
        "Cancelled"
    )

    val VERIFICATION_STATUSES = listOf(
        "Unverified",
        "Pending review",
        "Verified",
        "Rejected",
        "Suspended"
    )

    val QUALITY_GRADES = listOf(
        "Grade A",
        "Grade B",
        "Standard Commercial",
        "Fresh Farm Harvest",
        "Export Grade"
    )

    val REPORT_REASONS = listOf(
        "Misleading price or quantity",
        "Suspected spam or duplicate",
        "Unverified organic or certification claim",
        "Inappropriate or unsafe content",
        "Suspicious payment or advance-fee request"
    )

    val MARKETPLACE_SAFETY_GUIDANCE = listOf(
        "Keep inquiries, offers, and delivery terms recorded inside AgriSmart Marketplace before meeting or dispatching produce.",
        "Inspect produce weight, moisture, and quality grade on collection or delivery before completing payment.",
        "Do not send advance payments or deposits to unverified accounts; AgriSmart does not automatically guarantee off-platform payments.",
        "Verified badges apply only after administrator review; listings labeled Unverified represent self-reported seller details.",
        "Use the Report button on any suspicious listing, buyer request, or user account for moderation review."
    )

    val AI_ASSISTANT_TASKS = listOf(
        "write_description" to "Write Product Description",
        "organize_listing" to "Organize Listing Details",
        "explain_grading" to "Explain Quality & Grading Terms",
        "compare_listings" to "Compare Selected Listings",
        "summarize_request" to "Summarize Buyer Request",
        "buyer_questions" to "Prepare Questions for Seller/Buyer",
        "explain_market_prices" to "Explain Market Price Notes",
        "check_completeness" to "Check Missing Listing Info"
    )

    data class CompletenessReport(
        val isReady: Boolean,
        val missingRequired: List<String>,
        val recommendedFields: List<String>,
        val complianceNotes: List<String>
    )

    fun checkListingCompleteness(
        title: String,
        category: String,
        quantity: Double,
        price: Double,
        country: String,
        region: String,
        description: String,
        harvestDate: String,
        collectionLocation: String,
        qualityGrade: String,
        hasPhoto: Boolean
    ): CompletenessReport {
        val missing = mutableListOf<String>()
        if (title.trim().length < 3) missing += "Product title (at least 3 characters)"
        if (category.isBlank()) missing += "Category"
        if (quantity <= 0.0) missing += "Positive available quantity"
        if (price <= 0.0) missing += "Asking price"
        if (country.isBlank()) missing += "Country"
        if (region.isBlank()) missing += "Region / County / State"

        val recommended = mutableListOf<String>()
        if (description.trim().length < 15) recommended += "Detailed product description (packaging, moisture, variety)"
        if (harvestDate.isBlank()) recommended += "Harvest or availability date"
        if (collectionLocation.isBlank()) recommended += "Collection or delivery locality (general town/market, not private coordinates)"
        if (!hasPhoto) recommended += "Clear product photo"

        val compliance = mutableListOf<String>()
        if (Regex("certif|organic|keb|globalgap", RegexOption.IGNORE_CASE).containsMatchIn("$title $qualityGrade $description")) {
            compliance += "Certification or organic mentions require administrator verification; listing will remain labeled 'Unverified' until reviewed."
        }

        return CompletenessReport(
            isReady = missing.isEmpty(),
            missingRequired = missing,
            recommendedFields = recommended,
            complianceNotes = compliance
        )
    }

    fun sanitizeQualityGrade(rawGrade: String): String {
        val trimmed = rawGrade.trim()
        if (trimmed.isBlank()) return "Standard Commercial"
        return if (Regex("certif|organic", RegexOption.IGNORE_CASE).containsMatchIn(trimmed) &&
            !trimmed.contains("Unverified", ignoreCase = true)
        ) {
            "$trimmed (Unverified Claim)"
        } else {
            trimmed
        }
    }

    fun filterAndSortListings(
        items: List<MarketplaceListingEntity>,
        query: String,
        category: String,
        listingType: String,
        country: String,
        region: String,
        availability: String,
        minPrice: Double?,
        maxPrice: Double?,
        minQty: Double?,
        userRegion: String,
        sortOrder: MarketplaceSortOrder,
        includeNonApprovedMine: Boolean = false
    ): List<MarketplaceListingEntity> {
        val q = query.trim().lowercase()
        val filtered = items.filter { item ->
            if (!includeNonApprovedMine && item.moderationStatus != "approved" && !item.isMine) return@filter false
            if (item.availabilityStatus == "Expired") return@filter false
            val matchesQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.sellerDisplayName.lowercase().contains(q) ||
                item.region.lowercase().contains(q)
            val matchesCat = category.isBlank() || category == "All" || item.category.equals(category, ignoreCase = true)
            val matchesType = listingType.isBlank() || listingType == "all" || item.listingType.equals(listingType, ignoreCase = true)
            val matchesCountry = country.isBlank() || country == "All" || item.country.contains(country, ignoreCase = true)
            val matchesRegion = region.isBlank() || region == "All" || item.region.contains(region, ignoreCase = true)
            val matchesAvail = availability.isBlank() || availability == "All" || item.availabilityStatus.equals(availability, ignoreCase = true)
            val matchesMinPrice = minPrice == null || item.askingPrice >= minPrice
            val matchesMaxPrice = maxPrice == null || item.askingPrice <= maxPrice
            val matchesMinQty = minQty == null || item.availableQuantity >= minQty
            matchesQuery && matchesCat && matchesType && matchesCountry && matchesRegion &&
                matchesAvail && matchesMinPrice && matchesMaxPrice && matchesMinQty
        }
        return when (sortOrder) {
            MarketplaceSortOrder.NEWEST -> filtered.sortedWith(compareByDescending<MarketplaceListingEntity> { it.isFeatured }.thenByDescending { it.createdAtMillis })
            MarketplaceSortOrder.PRICE_ASC -> filtered.sortedBy { it.askingPrice }
            MarketplaceSortOrder.PRICE_DESC -> filtered.sortedByDescending { it.askingPrice }
            MarketplaceSortOrder.QTY_DESC -> filtered.sortedByDescending { it.availableQuantity }
            MarketplaceSortOrder.MY_REGION -> filtered.sortedWith(
                compareByDescending<MarketplaceListingEntity> {
                    userRegion.isNotBlank() && it.region.contains(userRegion, ignoreCase = true)
                }.thenByDescending { it.createdAtMillis }
            )
        }
    }

    fun matchRequirementsForListings(
        requirements: List<BuyerRequirementEntity>,
        myListings: List<MarketplaceListingEntity>
    ): List<BuyerRequirementEntity> {
        if (myListings.isEmpty()) return requirements
        val myCategories = myListings.map { it.category.lowercase() }.toSet()
        val myCountries = myListings.map { it.country.lowercase() }.toSet()
        return requirements.sortedWith(
            compareByDescending<BuyerRequirementEntity> {
                it.category.lowercase() in myCategories
            }.thenByDescending {
                it.country.lowercase() in myCountries
            }.thenByDescending { it.createdAtMillis }
        )
    }

    fun buildOfflineAiSuggestion(task: String, contextText: String): String {
        val clean = contextText.trim()
        return buildString {
            appendLine("AI-Generated Suggestion (Verify Independently)")
            appendLine()
            when (task) {
                "write_description" -> {
                    appendLine("Suggested Listing Structure:")
                    appendLine("• Product & Variety: State crop/item name and observable variety from your notes.")
                    appendLine("• Quantity & Packaging: Specify exact bag/crate weight, total volume, and unit price.")
                    appendLine("• Harvest & Storage: Include harvest date, dryness/freshness, and general pickup town.")
                    appendLine("• Quality Note: Describe physical sorting only; avoid unverified organic/certification claims.")
                }
                "explain_grading" -> {
                    appendLine("Common Agricultural Grading Terms:")
                    appendLine("• Grade A: Uniform size, clean, dry/intact, free from visible rot, mold, or pest holes.")
                    appendLine("• Grade B / Standard: Mixed size or minor cosmetic blemishes suitable for immediate processing.")
                    appendLine("• Moisture & Cleanliness: Dry grains generally store safely near 12–13.5% moisture.")
                }
                "buyer_questions" -> {
                    appendLine("Practical Questions Before Agreeing on an Order:")
                    appendLine("1. What exact unit weight (e.g., 90 kg bag vs 50 kg bag) and grade apply to this quote?")
                    appendLine("2. Who covers loading, packaging sacks/crates, and transport to the handover point?")
                    appendLine("3. Can quality and weight be inspected together at collection before final payment?")
                    appendLine("4. What is the realistic delivery or collection window?")
                }
                "check_completeness" -> {
                    appendLine("Completeness Review of Provided Notes:")
                    if (clean.length < 40) appendLine("• Add more detail on packaging, harvest timing, and pickup locality.")
                    if (!clean.contains("kg", ignoreCase = true) && !clean.contains("bag", ignoreCase = true) && !clean.contains("unit", ignoreCase = true)) {
                        appendLine("• Specify clear unit measurements (e.g., kg, 90 kg bag, crate, litre).")
                    }
                    appendLine("• Verify price currency and ensure only general locality (not private GPS) is shown.")
                }
                else -> {
                    appendLine("Summary & Marketplace Guidance based strictly on provided input:")
                    appendLine("• Focus on transparent quantity, unit, regional collection point, and verified status.")
                    appendLine("• AgriSmart does not invent market prices or buyer demand—compare live/verified price entries in Market Prices.")
                }
            }
            if (clean.isNotBlank()) {
                appendLine()
                appendLine("Input reviewed: ${clean.take(220)}${if (clean.length > 220) "..." else ""}")
            }
        }
    }
}
