package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        FarmCropEntity::class,
        FarmActivityEntity::class,
        FarmFinancialEntity::class,
        LessonProgressEntity::class,
        SavedLessonEntity::class,
        CropRecommendationRecordEntity::class,
        KnowledgeArticleEntity::class,
        DiseaseReportEntity::class,
        AiMessageEntity::class,
        CommunityPostEntity::class,
        CommunityCommentEntity::class,
        MarketEntryEntity::class,
        CustomCourseEntity::class,
        ExpertReferralEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AgriDatabase : RoomDatabase() {
    abstract fun farmCropDao(): FarmCropDao
    abstract fun farmActivityDao(): FarmActivityDao
    abstract fun farmFinancialDao(): FarmFinancialDao
    abstract fun lessonProgressDao(): LessonProgressDao
    abstract fun savedLessonDao(): SavedLessonDao
    abstract fun cropRecommendationDao(): CropRecommendationDao
    abstract fun knowledgeArticleDao(): KnowledgeArticleDao
    abstract fun diseaseReportDao(): DiseaseReportDao
    abstract fun aiMessageDao(): AiMessageDao
    abstract fun communityDao(): CommunityDao
    abstract fun marketEntryDao(): MarketEntryDao
    abstract fun customCourseDao(): CustomCourseDao
    abstract fun expertReferralDao(): ExpertReferralDao

    companion object {
        @Volatile
        private var INSTANCE: AgriDatabase? = null

        fun getInstance(context: Context): AgriDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AgriDatabase::class.java,
                    "agrismart_local.db"
                )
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
                seedInitialMarketPrices(database.marketEntryDao())
                seedInitialCommunityPosts(database.communityDao())
            }
        }

        private suspend fun seedInitialMarketPrices(dao: MarketEntryDao) {
            val now = System.currentTimeMillis()
            val samples = listOf(
                MarketEntryEntity(
                    commodity = "Dry Maize (90 kg bag)",
                    category = "Crop",
                    marketLocation = "Wakulima Market, Nairobi",
                    wholesalePriceKes = 4200.0,
                    retailPriceKes = 4800.0,
                    unit = "90 kg bag",
                    trend = "UP",
                    buyerInfo = "Millers & Regional Grain Traders",
                    sourceLabel = "Sample Reference",
                    updatedAtMillis = now
                ),
                MarketEntryEntity(
                    commodity = "Rosecoco Beans (90 kg bag)",
                    category = "Crop",
                    marketLocation = "Eldoret Municipal Market",
                    wholesalePriceKes = 8900.0,
                    retailPriceKes = 9800.0,
                    unit = "90 kg bag",
                    trend = "STABLE",
                    buyerInfo = "Schools, Supermarkets & Aggregators",
                    sourceLabel = "Sample Reference",
                    updatedAtMillis = now - 3600_000
                ),
                MarketEntryEntity(
                    commodity = "Tomatoes (64 kg crate)",
                    category = "Crop",
                    marketLocation = "Kongowea Market, Mombasa",
                    wholesalePriceKes = 3800.0,
                    retailPriceKes = 4600.0,
                    unit = "64 kg crate",
                    trend = "UP",
                    buyerInfo = "Hotels, Groceries & Mama Mboga",
                    sourceLabel = "Sample Reference",
                    updatedAtMillis = now - 7200_000
                ),
                MarketEntryEntity(
                    commodity = "Red Creole Onions (kg)",
                    category = "Crop",
                    marketLocation = "Kibuye Market, Kisumu",
                    wholesalePriceKes = 95.0,
                    retailPriceKes = 125.0,
                    unit = "per kg",
                    trend = "DOWN",
                    buyerInfo = "Wholesale Produce Brokers",
                    sourceLabel = "Sample Reference",
                    updatedAtMillis = now - 10800_000
                ),
                MarketEntryEntity(
                    commodity = "Irish Potatoes (50 kg bag)",
                    category = "Crop",
                    marketLocation = "Nakuru Wakulima",
                    wholesalePriceKes = 2400.0,
                    retailPriceKes = 2950.0,
                    unit = "50 kg bag",
                    trend = "STABLE",
                    buyerInfo = "Chip Processors & Urban Markets",
                    sourceLabel = "Sample Reference",
                    updatedAtMillis = now - 14400_000
                ),
                MarketEntryEntity(
                    commodity = "Hass Avocados (kg export grade)",
                    category = "Crop",
                    marketLocation = "Murang'a Packhouse",
                    wholesalePriceKes = 75.0,
                    retailPriceKes = 110.0,
                    unit = "per kg",
                    trend = "UP",
                    buyerInfo = "Licensed Export Packhouses",
                    sourceLabel = "Sample Reference",
                    updatedAtMillis = now - 18000_000
                ),
                MarketEntryEntity(
                    commodity = "Raw Cow Milk (litre)",
                    category = "Livestock",
                    marketLocation = "Nyeri Dairy Co-op",
                    wholesalePriceKes = 52.0,
                    retailPriceKes = 65.0,
                    unit = "per litre",
                    trend = "STABLE",
                    buyerInfo = "Dairy Cooperatives & Processors",
                    sourceLabel = "Sample Reference",
                    updatedAtMillis = now - 21600_000
                ),
                MarketEntryEntity(
                    commodity = "Improved Kienyeji Chicken",
                    category = "Livestock",
                    marketLocation = "Machakos Town Market",
                    wholesalePriceKes = 750.0,
                    retailPriceKes = 950.0,
                    unit = "per mature bird",
                    trend = "UP",
                    buyerInfo = "Restaurants & Direct Household Buyers",
                    sourceLabel = "Sample Reference",
                    updatedAtMillis = now - 25200_000
                ),
                MarketEntryEntity(
                    commodity = "Farmed Tilapia (kg)",
                    category = "Livestock",
                    marketLocation = "Kisumu Jubilee Market",
                    wholesalePriceKes = 380.0,
                    retailPriceKes = 460.0,
                    unit = "per kg",
                    trend = "STABLE",
                    buyerInfo = "Fishmongers & Cold-Chain Buyers",
                    sourceLabel = "Sample Reference",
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
