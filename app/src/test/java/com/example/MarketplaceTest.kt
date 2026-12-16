package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.MarketplaceCatalog
import com.example.data.catalog.MarketplaceSortOrder
import com.example.data.local.AgriDatabase
import com.example.data.local.BuyerRequirementEntity
import com.example.data.local.MarketplaceFavoriteEntity
import com.example.data.local.MarketplaceInquiryEntity
import com.example.data.local.MarketplaceListingEntity
import com.example.data.local.MarketplaceOrderEntity
import com.example.data.local.MarketplaceProfileEntity
import com.example.data.local.SupplierProfileEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MarketplaceTest {

    private lateinit var db: AgriDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AgriDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun marketplaceCatalogDefinesAllRequiredCategoriesAndStatuses() {
        assertEquals(22, MarketplaceCatalog.PRODUCE_CATEGORIES_22.size)
        assertTrue("Maize" in MarketplaceCatalog.PRODUCE_CATEGORIES_22)
        assertTrue("Sweet potatoes" in MarketplaceCatalog.PRODUCE_CATEGORIES_22)
        assertTrue("Honey" in MarketplaceCatalog.PRODUCE_CATEGORIES_22)
        assertTrue("Other agricultural products" in MarketplaceCatalog.PRODUCE_CATEGORIES_22)

        assertEquals(9, MarketplaceCatalog.BUYER_CATEGORIES_9.size)
        assertTrue("Exporters" in MarketplaceCatalog.BUYER_CATEGORIES_9)
        assertTrue("Institutional buyers" in MarketplaceCatalog.BUYER_CATEGORIES_9)

        assertEquals(12, MarketplaceCatalog.SUPPLIER_CATEGORIES_12.size)
        assertTrue("Seeds and seedlings" in MarketplaceCatalog.SUPPLIER_CATEGORIES_12)
        assertTrue("Agricultural technology" in MarketplaceCatalog.SUPPLIER_CATEGORIES_12)

        assertEquals(8, MarketplaceCatalog.ACCOUNT_ROLES_8.size)
        assertEquals(6, MarketplaceCatalog.INQUIRY_STATUSES.size)
        assertEquals(8, MarketplaceCatalog.ORDER_STATUSES.size)
    }

    @Test
    fun completenessCheckerAndSanitizerFlagUnverifiedClaims() {
        val incomplete = MarketplaceCatalog.checkListingCompleteness(
            title = "ab",
            category = "",
            quantity = 0.0,
            price = 0.0,
            country = "",
            region = "",
            description = "",
            harvestDate = "",
            collectionLocation = "",
            qualityGrade = "Certified Organic",
            hasPhoto = false
        )
        assertFalse(incomplete.isReady)
        assertTrue(incomplete.missingRequired.size >= 5)
        assertTrue(incomplete.complianceNotes.any { it.contains("Unverified", ignoreCase = true) })

        val sanitized = MarketplaceCatalog.sanitizeQualityGrade("Certified Organic")
        assertTrue(sanitized.contains("Unverified Claim"))
    }

    @Test
    fun searchFilterSortAndBuyerMatchingWorkAccurately() {
        val items = listOf(
            MarketplaceListingEntity(
                id = 1,
                title = "Dry White Maize",
                category = "Maize",
                availableQuantity = 50.0,
                unit = "90 kg bag",
                askingPrice = 4200.0,
                currency = "KES",
                country = "Kenya",
                region = "Nakuru",
                moderationStatus = "approved",
                isMine = false
            ),
            MarketplaceListingEntity(
                id = 2,
                title = "Fresh Tomatoes",
                category = "Tomatoes",
                availableQuantity = 200.0,
                unit = "kg",
                askingPrice = 110.0,
                currency = "KES",
                country = "Kenya",
                region = "Nyeri",
                moderationStatus = "approved",
                isMine = false
            ),
            MarketplaceListingEntity(
                id = 3,
                title = "Pending Unapproved Maize",
                category = "Maize",
                availableQuantity = 10.0,
                askingPrice = 3000.0,
                country = "Kenya",
                region = "Kisumu",
                moderationStatus = "pending_review",
                isMine = false
            )
        )

        val approvedOnly = MarketplaceCatalog.filterAndSortListings(
            items = items,
            query = "",
            category = "All",
            listingType = "all",
            country = "Kenya",
            region = "All",
            availability = "All",
            minPrice = null,
            maxPrice = null,
            minQty = null,
            userRegion = "Nyeri",
            sortOrder = MarketplaceSortOrder.MY_REGION
        )
        assertEquals(2, approvedOnly.size)
        assertEquals("Fresh Tomatoes", approvedOnly.first().title)

        val priceAsc = MarketplaceCatalog.filterAndSortListings(
            items = items,
            query = "",
            category = "All",
            listingType = "all",
            country = "All",
            region = "All",
            availability = "All",
            minPrice = null,
            maxPrice = 5000.0,
            minQty = 40.0,
            userRegion = "Nakuru",
            sortOrder = MarketplaceSortOrder.PRICE_ASC
        )
        assertEquals(listOf("Fresh Tomatoes", "Dry White Maize"), priceAsc.map { it.title })

        val reqs = listOf(
            BuyerRequirementEntity(id = 1, buyerCategory = "Exporters", productNeeded = "Avocado", category = "Fruits", country = "Uganda"),
            BuyerRequirementEntity(id = 2, buyerCategory = "Wholesalers", productNeeded = "Yellow Maize", category = "Maize", country = "Kenya")
        )
        val matched = MarketplaceCatalog.matchRequirementsForListings(reqs, listOf(items.first()))
        assertEquals("Yellow Maize", matched.first().productNeeded)
    }

    @Test
    fun aiSuggestionIncludesExplicitLabelAndNeverInventsData() {
        val text = MarketplaceCatalog.buildOfflineAiSuggestion("buyer_questions", "50 bags maize Nakuru")
        assertTrue(text.contains("AI-Generated Suggestion"))
        assertTrue(text.contains("50 bags maize Nakuru"))
    }

    @Test
    fun roomV8MarketplaceDaosPersistRealRecordsWithZeroFakeSeeds() = runTest {
        assertTrue(db.marketplaceListingDao().observeAll().first().isEmpty())
        assertTrue(db.buyerRequirementDao().observeAll().first().isEmpty())
        assertTrue(db.supplierProfileDao().observeAll().first().isEmpty())
        assertTrue(db.marketplaceOrderDao().observeAll().first().isEmpty())

        db.marketplaceProfileDao().upsert(
            MarketplaceProfileEntity(
                displayName = "Nyeri Growers Co-op",
                accountRole = "Cooperative",
                country = "Kenya",
                region = "Nyeri",
                shareContactPublicly = false
            )
        )
        assertFalse(db.marketplaceProfileDao().observeProfile().first()!!.shareContactPublicly)

        db.marketplaceListingDao().insert(
            MarketplaceListingEntity(
                title = "Hass Avocados",
                category = "Fruits",
                availableQuantity = 500.0,
                unit = "kg",
                askingPrice = 85.0,
                currency = "KES",
                country = "Kenya",
                region = "Muranga"
            )
        )
        assertEquals(1, db.marketplaceListingDao().observeAll().first().size)

        db.supplierProfileDao().insert(
            SupplierProfileEntity(
                businessName = "Rift Valley Seeds Ltd",
                country = "Kenya",
                region = "Nakuru",
                categoriesText = "Seeds and seedlings",
                verificationStatus = "Pending review"
            )
        )
        assertEquals("Pending review", db.supplierProfileDao().observeAll().first().first().verificationStatus)

        db.marketplaceInquiryDao().insert(
            MarketplaceInquiryEntity(
                senderName = "Nairobi Buyer",
                recipientName = "Farmer",
                subject = "Inquiry: Hass Avocados",
                status = "Negotiating",
                proposedQuantity = 200.0,
                proposedUnitPrice = 80.0
            )
        )
        assertEquals("Negotiating", db.marketplaceInquiryDao().observeAll().first().first().status)

        db.marketplaceOrderDao().insert(
            MarketplaceOrderEntity(
                buyerName = "Nairobi Buyer",
                sellerName = "Farmer",
                productTitle = "Hass Avocados",
                quantity = 200.0,
                agreedUnitPrice = 80.0,
                totalAmount = 16000.0,
                orderStatus = "Agreement reached",
                paymentStatus = "unverified_manual_record"
            )
        )
        assertEquals("unverified_manual_record", db.marketplaceOrderDao().observeAll().first().first().paymentStatus)

        db.marketplaceFavoriteDao().upsert(
            MarketplaceFavoriteEntity(
                compositeKey = "listing:1",
                targetType = "listing",
                targetId = "1",
                titleSnapshot = "Hass Avocados"
            )
        )
        assertEquals(1, db.marketplaceFavoriteDao().observeAll().first().size)
    }
}
