package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        FarmCropEntity::class,
        FarmLocationEntity::class,
        SavedPlantingPlanEntity::class,
        FarmActivityEntity::class,
        FarmFinancialEntity::class,
        LessonProgressEntity::class,
        SavedLessonEntity::class,
        CropRecommendationRecordEntity::class,
        KnowledgeArticleEntity::class,
        DiseaseReportEntity::class,
        HealthKnowledgeEntity::class,
        LivestockAnimalEntity::class,
        LivestockHealthReportEntity::class,
        LivestockCareRecordEntity::class,
        HealthAssessmentFeedbackEntity::class,
        AiMessageEntity::class,
        CommunityPostEntity::class,
        CommunityCommentEntity::class,
        MarketEntryEntity::class,
        CustomCourseEntity::class,
        ExpertReferralEntity::class,
        FarmLivestockEntity::class,
        AppNotificationEntity::class,
        StoredFileEntity::class,
        FarmPlotEntity::class,
        IrrigationLogEntity::class,
        SoilTestEntity::class,
        FarmIncomeSaleEntity::class,
        CropHarvestEntity::class,
        FarmAssetEntity::class,
        AssetMaintenanceEntity::class,
        MarketplaceProfileEntity::class,
        MarketplaceListingEntity::class,
        BuyerRequirementEntity::class,
        SupplierProfileEntity::class,
        MarketplaceInquiryEntity::class,
        MarketplaceOrderEntity::class,
        MarketplaceFavoriteEntity::class,
        AcademyCourseRecordEntity::class,
        AcademyEnrollmentEntity::class,
        AcademyLessonStateEntity::class,
        AcademyQuizAttemptEntity::class,
        AcademyCertificateEntity::class,
        AcademyLearningPathEntity::class,
        AcademyDiscussionEntity::class,
        PendingSyncEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AgriDatabase : RoomDatabase() {
    abstract fun farmCropDao(): FarmCropDao
    abstract fun farmLocationDao(): FarmLocationDao
    abstract fun savedPlantingPlanDao(): SavedPlantingPlanDao
    abstract fun farmActivityDao(): FarmActivityDao
    abstract fun farmFinancialDao(): FarmFinancialDao
    abstract fun lessonProgressDao(): LessonProgressDao
    abstract fun savedLessonDao(): SavedLessonDao
    abstract fun cropRecommendationDao(): CropRecommendationDao
    abstract fun knowledgeArticleDao(): KnowledgeArticleDao
    abstract fun diseaseReportDao(): DiseaseReportDao
    abstract fun healthKnowledgeDao(): HealthKnowledgeDao
    abstract fun livestockAnimalDao(): LivestockAnimalDao
    abstract fun livestockHealthReportDao(): LivestockHealthReportDao
    abstract fun livestockCareRecordDao(): LivestockCareRecordDao
    abstract fun healthAssessmentFeedbackDao(): HealthAssessmentFeedbackDao
    abstract fun aiMessageDao(): AiMessageDao
    abstract fun communityDao(): CommunityDao
    abstract fun marketEntryDao(): MarketEntryDao
    abstract fun customCourseDao(): CustomCourseDao
    abstract fun expertReferralDao(): ExpertReferralDao
    abstract fun farmLivestockDao(): FarmLivestockDao
    abstract fun appNotificationDao(): AppNotificationDao
    abstract fun storedFileDao(): StoredFileDao
    abstract fun farmPlotDao(): FarmPlotDao
    abstract fun irrigationLogDao(): IrrigationLogDao
    abstract fun soilTestDao(): SoilTestDao
    abstract fun farmIncomeSaleDao(): FarmIncomeSaleDao
    abstract fun cropHarvestDao(): CropHarvestDao
    abstract fun farmAssetDao(): FarmAssetDao
    abstract fun assetMaintenanceDao(): AssetMaintenanceDao
    abstract fun marketplaceProfileDao(): MarketplaceProfileDao
    abstract fun marketplaceListingDao(): MarketplaceListingDao
    abstract fun buyerRequirementDao(): BuyerRequirementDao
    abstract fun supplierProfileDao(): SupplierProfileDao
    abstract fun marketplaceInquiryDao(): MarketplaceInquiryDao
    abstract fun marketplaceOrderDao(): MarketplaceOrderDao
    abstract fun marketplaceFavoriteDao(): MarketplaceFavoriteDao
    abstract fun academyCourseRecordDao(): AcademyCourseRecordDao
    abstract fun academyEnrollmentDao(): AcademyEnrollmentDao
    abstract fun academyLessonStateDao(): AcademyLessonStateDao
    abstract fun academyQuizAttemptDao(): AcademyQuizAttemptDao
    abstract fun academyCertificateDao(): AcademyCertificateDao
    abstract fun academyLearningPathDao(): AcademyLearningPathDao
    abstract fun academyDiscussionDao(): AcademyDiscussionDao
    abstract fun pendingSyncDao(): PendingSyncDao

    companion object {
        @Volatile
        private var INSTANCE: AgriDatabase? = null

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_sync_ops` (
                        `idempotencyKey` TEXT NOT NULL,
                        `endpoint` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastError` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`idempotencyKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `stored_files` ADD COLUMN `processingStatus` TEXT NOT NULL DEFAULT 'pending'")
                db.execSQL("ALTER TABLE `stored_files` ADD COLUMN `processingNotes` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AgriDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AgriDatabase::class.java,
                    "agrismart_local.db"
                )
                    .addMigrations(MIGRATION_9_10, MIGRATION_10_11)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(SeedCallback(context.applicationContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class SeedCallback(private val appContext: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                val database = getInstance(appContext)
                seedInitialFarmLocations(database.farmLocationDao())
                seedInitialMarketPrices(database.marketEntryDao())
                seedInitialCommunityPosts(database.communityDao())
                seedInitialHealthKnowledge(database.healthKnowledgeDao())
            }
        }

        private suspend fun seedInitialHealthKnowledge(dao: HealthKnowledgeDao) {
            if (dao.count() > 0) return
            val entries = com.example.data.catalog.HealthKnowledgeCatalog.cropProblems.map { entry ->
                HealthKnowledgeEntity(
                    slug = entry.slug,
                    kind = entry.kind,
                    title = entry.title,
                    category = entry.category,
                    affectedCrops = entry.affectedCrops.joinToString(", "),
                    visibleSymptoms = entry.visibleSymptoms,
                    associatedConditions = entry.associatedConditions,
                    confusedWith = entry.confusedWith,
                    preventionInfo = entry.preventionInfo,
                    safeManagementGuidance = entry.safeManagementGuidance,
                    referenceSources = entry.referenceSources,
                    sourceUrl = entry.sourceUrl,
                    verificationStatus = entry.verificationStatus,
                    lastReviewedDate = "2026-02-01"
                )
            }
            dao.insertAll(entries)
        }

        private suspend fun seedInitialFarmLocations(dao: FarmLocationDao) {
            dao.insert(
                FarmLocationEntity(
                    farmName = "Green Valley Shamba",
                    country = "Kenya",
                    region = "Nakuru",
                    county = "Nakuru",
                    townLocation = "Njoro",
                    latitude = -0.3031,
                    longitude = 36.0800,
                    elevationM = 1850.0,
                    sizeAcres = 2.5,
                    soilType = "Red Volcanic Loam",
                    waterAvailability = "Seasonal Rain + Tank",
                    farmingSystem = "Mixed Smallholder",
                    isPrimary = true
                )
            )
        }

        private suspend fun seedInitialMarketPrices(dao: MarketEntryDao) {
            val now = System.currentTimeMillis()
            val samples = listOf(
                MarketEntryEntity(
                    commodity = "Dry Maize (90 kg bag)",
                    category = "Crop",
                    marketLocation = "Wakulima Market, Nairobi (Kenya)",
                    wholesalePriceKes = 4200.0,
                    retailPriceKes = 4800.0,
                    unit = "90 kg bag",
                    trend = "UP",
                    buyerInfo = "Millers & Regional Grain Traders",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (East Africa Grain)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now
                ),
                MarketEntryEntity(
                    commodity = "Rosecoco Beans (90 kg bag)",
                    category = "Crop",
                    marketLocation = "Eldoret Municipal Market (Kenya)",
                    wholesalePriceKes = 8900.0,
                    retailPriceKes = 9800.0,
                    unit = "90 kg bag",
                    trend = "STABLE",
                    buyerInfo = "Schools, Supermarkets & Aggregators",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Regional Pulses)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 3600_000
                ),
                MarketEntryEntity(
                    commodity = "Milling Wheat (kg)",
                    category = "Crop",
                    marketLocation = "Kansas / Nakuru Export Benchmark",
                    wholesalePriceKes = 52.0,
                    retailPriceKes = 68.0,
                    unit = "per kg",
                    trend = "STABLE",
                    buyerInfo = "Flour Millers & Grain Silos",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Global Cereals)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 5400_000
                ),
                MarketEntryEntity(
                    commodity = "Paddy / Long-Grain Rice (kg)",
                    category = "Crop",
                    marketLocation = "Mwea / Ludhiana Hub Benchmark",
                    wholesalePriceKes = 128.0,
                    retailPriceKes = 165.0,
                    unit = "per kg",
                    trend = "UP",
                    buyerInfo = "Rice Cooperatives & Wholesale Distributors",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Rice Trade)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 6400_000
                ),
                MarketEntryEntity(
                    commodity = "Tomatoes (64 kg crate)",
                    category = "Crop",
                    marketLocation = "Kongowea Market, Mombasa (Kenya)",
                    wholesalePriceKes = 3800.0,
                    retailPriceKes = 4600.0,
                    unit = "64 kg crate",
                    trend = "UP",
                    buyerInfo = "Hotels, Groceries & Fresh Produce",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Horticulture)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 7200_000
                ),
                MarketEntryEntity(
                    commodity = "Red Creole Onions (kg)",
                    category = "Crop",
                    marketLocation = "Kibuye Market, Kisumu (Kenya)",
                    wholesalePriceKes = 95.0,
                    retailPriceKes = 125.0,
                    unit = "per kg",
                    trend = "DOWN",
                    buyerInfo = "Wholesale Produce Brokers",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Horticulture)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 10800_000
                ),
                MarketEntryEntity(
                    commodity = "Irish Potatoes (50 kg bag)",
                    category = "Crop",
                    marketLocation = "Nakuru Wakulima (Kenya)",
                    wholesalePriceKes = 2400.0,
                    retailPriceKes = 2950.0,
                    unit = "50 kg bag",
                    trend = "STABLE",
                    buyerInfo = "Chip Processors & Urban Markets",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Roots & Tubers)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 14400_000
                ),
                MarketEntryEntity(
                    commodity = "Arabica Coffee Cherry / Parchment (kg)",
                    category = "Crop",
                    marketLocation = "Nyeri / Londrina Co-op Benchmark",
                    wholesalePriceKes = 135.0,
                    retailPriceKes = 185.0,
                    unit = "per kg",
                    trend = "UP",
                    buyerInfo = "Coffee Cooperatives & Licensed Roasters",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Specialty Beverage Crops)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 16000_000
                ),
                MarketEntryEntity(
                    commodity = "Green Tea Leaf (kg)",
                    category = "Crop",
                    marketLocation = "Kericho / Arusha Tea Factories",
                    wholesalePriceKes = 58.0,
                    retailPriceKes = 75.0,
                    unit = "per kg",
                    trend = "STABLE",
                    buyerInfo = "Regional Tea Processing Factories",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Highland Tea)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 17000_000
                ),
                MarketEntryEntity(
                    commodity = "Hass Avocados (kg export grade)",
                    category = "Crop",
                    marketLocation = "Murang'a Packhouse (Kenya)",
                    wholesalePriceKes = 75.0,
                    retailPriceKes = 110.0,
                    unit = "per kg",
                    trend = "UP",
                    buyerInfo = "Licensed Export Packhouses",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Export Horticulture)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 18000_000
                ),
                MarketEntryEntity(
                    commodity = "Raw Cow Milk (litre)",
                    category = "Livestock",
                    marketLocation = "Nyeri Dairy Co-op (Kenya)",
                    wholesalePriceKes = 52.0,
                    retailPriceKes = 65.0,
                    unit = "per litre",
                    trend = "STABLE",
                    buyerInfo = "Dairy Cooperatives & Processors",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Dairy)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 21600_000
                ),
                MarketEntryEntity(
                    commodity = "Improved Kienyeji Chicken",
                    category = "Livestock",
                    marketLocation = "Machakos Town Market (Kenya)",
                    wholesalePriceKes = 750.0,
                    retailPriceKes = 950.0,
                    unit = "per mature bird",
                    trend = "UP",
                    buyerInfo = "Restaurants & Direct Household Buyers",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Poultry)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 25200_000
                ),
                MarketEntryEntity(
                    commodity = "Farmed Tilapia (kg)",
                    category = "Livestock",
                    marketLocation = "Kisumu Jubilee Market (Kenya)",
                    wholesalePriceKes = 380.0,
                    retailPriceKes = 460.0,
                    unit = "per kg",
                    trend = "STABLE",
                    buyerInfo = "Fishmongers & Cold-Chain Buyers",
                    sourceLabel = "Sample Reference",
                    dataProvider = "Sample Reference (Aquaculture)",
                    collectionDate = "2026-01-15",
                    verificationStatus = "sample_reference",
                    updatedAtMillis = now - 28800_000
                )
            )
            samples.forEach { dao.insert(it) }
        }

        private suspend fun seedInitialCommunityPosts(dao: CommunityDao) {
            val now = System.currentTimeMillis()
            val post1Id = dao.insertPost(
                CommunityPostEntity(
                    authorName = "Wanjiku Kamau",
                    authorLocation = "Nyeri, Kenya",
                    category = "Soil & Compost",
                    title = "Mulching saved moisture on my 1-acre Sukuma Wiki & Spinach plot",
                    body = "After switching to dry maize stover mulch between drip lines, I cut irrigation frequency in half and noticed healthier dark green leaves within 2 weeks.",
                    likesCount = 14,
                    createdAtMillis = now - 86400_000L
                )
            )
            dao.insertComment(
                CommunityCommentEntity(
                    postId = post1Id,
                    authorName = "Otieno Ochieng",
                    text = "Great tip! Make sure the stover is dry and pest-free before spreading around seedlings.",
                    createdAtMillis = now - 43200_000L
                )
            )
            dao.insertPost(
                CommunityPostEntity(
                    authorName = "Kiprop Bett",
                    authorLocation = "Uasin Gishu, Kenya",
                    category = "Crop Rotation",
                    title = "Rotating Maize with Rosecoco Beans boosted my soil nitrogen",
                    body = "Sharing our experience: alternating strips of maize and beans helped break pest cycles and improved bean harvest uniformity.",
                    likesCount = 9,
                    createdAtMillis = now - 172800_000L
                )
            )
        }
    }
}
