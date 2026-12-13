package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AgriDatabase
import com.example.data.local.AiMessageEntity
import com.example.data.local.CropRecommendationRecordEntity
import com.example.data.local.DiseaseReportEntity
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.SavedLessonEntity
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
class ExampleRobolectricTest {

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
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AgriSmart AI", appName)
    }

    @Test
    fun roomCrudForCropsActivitiesFinancialsAndAiWorkflow() = runTest {
        val cropId = db.farmCropDao().insert(
            FarmCropEntity(
                cropName = "Tomatoes",
                variety = "Rio Grande",
                plotName = "Block A",
                areaAcres = 0.5,
                plantingDateMillis = System.currentTimeMillis(),
                expectedHarvestDays = 80,
                growthStage = "Planted",
                notes = "Drip test block"
            )
        )
        assertEquals(1, db.farmCropDao().observeAll().first().size)

        db.farmCropDao().updateStageAndStatus(cropId, "Flowering / Pollination", "Active")
        assertEquals("Flowering / Pollination", db.farmCropDao().getById(cropId)?.growthStage)

        val actId = db.farmActivityDao().insert(
            FarmActivityEntity(
                cropName = "Tomatoes",
                title = "Morning Drip Check",
                category = "Irrigation",
                scheduledDateMillis = System.currentTimeMillis() + 86_400_000L
            )
        )
        db.farmActivityDao().setCompleted(actId, true)
        assertTrue(db.farmActivityDao().getById(actId)?.isCompleted == true)

        db.farmFinancialDao().insert(
            FarmFinancialEntity(
                type = "EXPENSE",
                category = "Seeds",
                title = "Tomato Seeds",
                amountKes = 2500.0,
                dateMillis = System.currentTimeMillis()
            )
        )
        assertEquals(2500.0, db.farmFinancialDao().observeAll().first().first().amountKes, 0.01)

        val lessonId = db.savedLessonDao().insert(
            SavedLessonEntity(
                title = "Tomato Nursery Setup",
                category = "AI Teacher",
                content = "Use raised beds and clean cocopeat/soil.",
                language = "en"
            )
        )
        assertEquals(1, db.savedLessonDao().observeAll().first().size)

        db.aiMessageDao().insert(AiMessageEntity(role = "user", text = "How do I start growing tomatoes?", language = "en"))
        db.aiMessageDao().insert(AiMessageEntity(role = "assistant", text = "Prepare raised nursery beds...", language = "en", isPlaceholderNotice = true))
        assertEquals(2, db.aiMessageDao().observeAll().first().size)

        db.cropRecommendationDao().insertAll(
            listOf(
                CropRecommendationRecordEntity(
                    country = "Kenya",
                    county = "Nakuru",
                    soilType = "Red Volcanic Loam",
                    waterAvailability = "Drip Irrigation",
                    budgetKes = 50000.0,
                    recommendedCrop = "Tomatoes",
                    suitabilityScore = 88,
                    scoreExplanation = "Base 55 | Water +18 | Soil +12"
                )
            )
        )
        assertEquals(1, db.cropRecommendationDao().observeAll().first().size)

        db.diseaseReportDao().insert(
            DiseaseReportEntity(
                cropName = "Tomatoes",
                imageUriString = null,
                possibleIssue = "Early Blight Risk",
                confidenceLabel = "Preliminary Assessment",
                visibleSymptoms = "Brown leaf spots",
                nextSteps = "• Prune lower leaves"
            )
        )
        assertEquals(1, db.diseaseReportDao().observeAll().first().size)

        db.savedLessonDao().deleteById(lessonId)
        db.farmActivityDao().deleteById(actId)
        db.farmCropDao().deleteById(cropId)
        assertFalse(db.farmCropDao().observeAll().first().any { it.id == cropId })
    }
}
