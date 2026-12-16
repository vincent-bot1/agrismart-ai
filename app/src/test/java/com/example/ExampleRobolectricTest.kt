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
import com.example.data.local.FarmLocationEntity
import com.example.data.local.SavedLessonEntity
import com.example.data.local.SavedPlantingPlanEntity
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

        db.farmCropDao().updateStageAndHarvest(
            id = cropId,
            stage = "Harvested",
            status = "Harvested",
            waterLiters = 15000.0,
            actualYieldKg = 3200.0,
            harvestNotes = "Sorted Grade A crates"
        )
        val updatedCrop = db.farmCropDao().getById(cropId)
        assertEquals(15000.0, updatedCrop?.waterUsageLiters ?: 0.0, 0.01)
        assertEquals(3200.0, updatedCrop?.actualYieldKg ?: 0.0, 0.01)

        val farm1Id = db.farmLocationDao().insert(
            FarmLocationEntity(
                farmName = "Nakuru North",
                country = "Kenya",
                region = "Nakuru",
                county = "Nakuru",
                latitude = -0.3031,
                longitude = 36.0800,
                isPrimary = true
            )
        )
        val farm2Id = db.farmLocationDao().insert(
            FarmLocationEntity(
                farmName = "Pune Plot",
                country = "India",
                region = "Maharashtra",
                county = "Pune",
                latitude = 18.5204,
                longitude = 73.8567,
                isPrimary = false
            )
        )
        db.farmLocationDao().setPrimary(farm2Id)
        assertTrue(db.farmLocationDao().getById(farm2Id)?.isPrimary == true)
        assertFalse(db.farmLocationDao().getById(farm1Id)?.isPrimary == true)

        val planId = db.savedPlantingPlanDao().insert(
            SavedPlantingPlanEntity(
                country = "India",
                region = "Pune",
                cropName = "Onions",
                variety = "Red Creole",
                primaryWindow = "Kharif",
                alternativeWindow = "Rabi",
                landPrepGuidance = "Raised beds",
                seedPrepGuidance = "Nursery 6 weeks",
                waterManagementGuidance = "Drip schedule",
                seasonalNotes = "Deccan season",
                risksAndUncertainties = "Forecast uncertainty",
                explanation = "Seasonal climatology"
            )
        )
        assertEquals(1, db.savedPlantingPlanDao().observeAll().first().size)
        db.savedPlantingPlanDao().deleteById(planId)
        assertEquals(0, db.savedPlantingPlanDao().observeAll().first().size)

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

        val diseaseId = db.diseaseReportDao().insert(
            DiseaseReportEntity(
                cropName = "Tomatoes",
                imageUriString = null,
                possibleIssue = "Early Blight Risk",
                confidenceLabel = "Preliminary Assessment",
                visibleSymptoms = "Brown leaf spots",
                nextSteps = "• Prune lower leaves",
                growthStage = "Flowering"
            )
        )
        assertEquals(1, db.diseaseReportDao().observeAll().first().size)
        db.diseaseReportDao().updateFollowUp(diseaseId, "resolved", "Lower leaves pruned")
        assertEquals("resolved", db.diseaseReportDao().getById(diseaseId)?.status)

        val kbId = db.healthKnowledgeDao().insert(
            com.example.data.local.HealthKnowledgeEntity(
                slug = "test-blight",
                title = "Test Blight Entry",
                category = "Fungal diseases",
                affectedCrops = "Tomatoes",
                visibleSymptoms = "Dark spots",
                safeManagementGuidance = "Prune lower leaves",
                verificationStatus = "pending_review"
            )
        )
        db.healthKnowledgeDao().updateVerification(kbId, "approved", "2026-02-01")
        assertEquals("approved", db.healthKnowledgeDao().observeAll().first().first().verificationStatus)

        db.livestockAnimalDao().insert(
            com.example.data.local.LivestockAnimalEntity(
                tagOrName = "Friesian #7",
                species = "Dairy Cows",
                breed = "Friesian"
            )
        )
        assertEquals(1, db.livestockAnimalDao().observeAll().first().size)

        db.livestockHealthReportDao().insert(
            com.example.data.local.LivestockHealthReportEntity(
                species = "Dairy Cows",
                animalOrGroupLabel = "Friesian #7",
                possibleExplanations = "Requires physical vet check",
                educationalGuidance = "Monitor hydration",
                urgencyCategory = "Arrange professional assessment"
            )
        )
        assertEquals(1, db.livestockHealthReportDao().observeAll().first().size)

        val careId = db.livestockCareRecordDao().insert(
            com.example.data.local.LivestockCareRecordEntity(
                recordType = "vaccination",
                species = "Dairy Cows",
                animalOrGroupLabel = "Main Herd",
                title = "FMD Booster"
            )
        )
        db.livestockCareRecordDao().setCompleted(careId, true)
        assertTrue(db.livestockCareRecordDao().observeAll().first().first().isCompleted)

        db.savedLessonDao().deleteById(lessonId)
        db.farmActivityDao().deleteById(actId)
        db.farmCropDao().deleteById(cropId)
        assertFalse(db.farmCropDao().observeAll().first().any { it.id == cropId })
    }
}
