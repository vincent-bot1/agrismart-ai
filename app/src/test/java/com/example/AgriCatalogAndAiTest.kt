package com.example

import com.example.data.ai.HybridNeonAiRepository
import com.example.data.ai.KnowledgeRetrievalEngine
import com.example.data.neon.NeonConfig
import com.example.data.catalog.AcademyCatalog
import com.example.data.catalog.CropCatalog
import com.example.data.catalog.CropRecommenderEngine
import com.example.data.catalog.KnowledgeBaseCatalog
import com.example.data.catalog.LivestockCatalog
import com.example.data.catalog.RecommendationInput
import com.example.data.local.AppLanguage
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmerProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgriCatalogAndAiTest {
    @Test
    fun catalogsContainAllRequestedEntries() {
        assertEquals(20, CropCatalog.allCrops.size)
        assertEquals(11, LivestockCatalog.allLivestock.size)
        assertEquals(12, AcademyCatalog.allLessons.size)
        assertTrue(AcademyCatalog.allLessons.all { it.quiz.isNotEmpty() })
        assertTrue(AcademyCatalog.allLessons.all { it.swahiliSummary.isNotBlank() && it.sourceCitation.isNotBlank() })
    }

    @Test
    fun knowledgeBaseCoversAll9CategoriesWithHonestCitations() {
        val expectedCategories = listOf(
            "Crop Guides",
            "Livestock Guides",
            "Soil Management",
            "Irrigation",
            "Pest Management",
            "Sustainable Farming",
            "Agribusiness",
            "Farm Financial Management",
            "Agricultural Technologies"
        )
        expectedCategories.forEach { cat ->
            assertTrue("Missing category $cat", cat in KnowledgeBaseCatalog.categories)
            assertTrue(
                "No article in $cat",
                KnowledgeBaseCatalog.articles.any { it.category == cat }
            )
        }
        assertTrue(
            KnowledgeBaseCatalog.articles.all {
                it.sourceOrganization.isNotBlank() &&
                    it.sourceUrl.startsWith("https://") &&
                    it.verificationStatus.isNotBlank() &&
                    it.lastReviewedDate.isNotBlank()
            }
        )
    }

    @Test
    fun cropLifecycleStagesAndVarietyPresetsAreComplete() {
        val stages = KnowledgeBaseCatalog.buildLifecycleStages("Maize", 165)
        assertEquals(9, stages.size)
        assertEquals("1. Land Preparation", stages.first().stageName)
        assertEquals("9. Post-Harvest Storage", stages.last().stageName)
        assertTrue(KnowledgeBaseCatalog.varietyPresets.any { it.cropName == "Maize" && it.typicalDays == 165 })
        assertTrue(KnowledgeBaseCatalog.varietyPresets.any { it.cropName == "Maize" && it.typicalDays == 95 })
    }

    @Test
    fun recommenderRanksDripAndClayOrRainfedWithAll13FieldsAndBreakdown() {
        val dryInput = RecommendationInput(
            country = "Kenya",
            county = "Machakos",
            locationNote = "Kathiani",
            landSizeAcres = 2.0,
            soilType = "Sandy Loam",
            waterAvailability = "Rainfed Only",
            budgetKes = 45_000.0,
            experienceLevel = "Beginner",
            intendedMarket = "Household Food"
        )
        val dryRecs = CropRecommenderEngine.recommend(dryInput)
        assertEquals(6, dryRecs.size)
        assertFalse(dryRecs.any { it.crop.id == "rice" })
        assertTrue(
            dryRecs.all {
                it.confidenceExplanation.isNotBlank() &&
                    it.scoreBreakdown.isNotBlank() &&
                    it.nutrientManagement.isNotBlank() &&
                    it.harvestingGuidance.isNotBlank() &&
                    it.estimatedStartupCostRange.isNotBlank()
            }
        )

        val dripInput = RecommendationInput(
            country = "Kenya",
            county = "Nakuru",
            locationNote = "Njoro",
            landSizeAcres = 0.5,
            soilType = "Red Volcanic Loam",
            waterAvailability = "Drip Irrigation",
            budgetKes = 120_000.0,
            preferredCrops = "Tomatoes",
            experienceLevel = "Intermediate",
            intendedMarket = "Wholesale / Co-op"
        )
        val dripRecs = CropRecommenderEngine.recommend(dripInput)
        assertTrue(dripRecs.any { it.crop.id == "tomatoes" })

        val allTwenty = CropRecommenderEngine.recommend(dripInput, limit = 20)
        assertEquals(20, allTwenty.size)
        assertTrue(
            allTwenty.all {
                it.crop.name.isNotBlank() &&
                    it.whySuitable.isNotBlank() &&
                    it.crop.soilRequirements.isNotBlank() &&
                    it.crop.climateConditions.isNotBlank() &&
                    it.plantingSeasonConsiderations.isNotBlank() &&
                    it.waterRequirements.isNotBlank() &&
                    it.nutrientManagement.isNotBlank() &&
                    it.mainChallenges.isNotBlank() &&
                    it.crop.maturityDays.isNotBlank() &&
                    it.harvestingGuidance.isNotBlank() &&
                    it.estimatedStartupCostRange.isNotBlank() &&
                    it.crop.marketOpportunities.isNotBlank() &&
                    it.crop.commonMistakes.isNotEmpty()
            }
        )
    }

    @Test
    fun knowledgeRetrievalRespectsConsentAndCitesSources() {
        val crop = FarmCropEntity(
            cropName = "Tomatoes",
            variety = "Rio Grande",
            plotName = "Block A",
            areaAcres = 0.5,
            plantingDateMillis = 1_700_000_000_000L,
            expectedHarvestDays = 90,
            growthStage = "Flowering",
            notes = ""
        )
        val consented = KnowledgeRetrievalEngine.retrieveRelevantKnowledge(
            query = "How to prevent tomato blight",
            profile = FarmerProfile(region = "Nakuru", aiFarmContextConsent = true),
            consentedCrops = listOf(crop),
            consentedActivities = emptyList()
        )
        assertTrue(consented.any { it.sourceCitation.contains("KALRO") || it.sourceCitation.contains("FAO") })
        assertTrue(consented.any { it.summary.contains("Tomatoes (Flowering") })

        val unconsented = KnowledgeRetrievalEngine.retrieveRelevantKnowledge(
            query = "How to prevent tomato blight",
            profile = FarmerProfile(region = "Nakuru", aiFarmContextConsent = false),
            consentedCrops = listOf(crop),
            consentedActivities = emptyList()
        )
        assertFalse(unconsented.any { it.sourceCitation == "User-Consented Farm Planner Records" })

        val dairy = KnowledgeRetrievalEngine.retrieveRelevantKnowledge(
            query = "How can I improve milk production?",
            profile = FarmerProfile(region = "Nyeri"),
            consentedCrops = emptyList(),
            consentedActivities = emptyList()
        )
        assertTrue(dairy.isNotEmpty())
    }

    @Test
    fun hybridAiFallbackProvidesStructuredBilingualTeacherAndDiseaseContext() = runTest {
        assertTrue(NeonConfig.isConfigured())
        assertTrue(NeonConfig.isAuthConfigured())
        assertEquals("org-fragrant-fog-32445913", NeonConfig.orgId)
        assertEquals("fancy-recipe-13321783", NeonConfig.projectId)
        assertEquals("main", NeonConfig.branch)
        val repo = HybridNeonAiRepository(enableRemote = false)
        val enRes = repo.askFarmingAssistant(
            "How do I start growing tomatoes?",
            FarmerProfile(region = "Nakuru", townLocation = "Njoro", language = AppLanguage.ENGLISH)
        )
        assertTrue(enRes.isPlaceholder)
        assertTrue(enRes.answer.contains("Nakuru"))
        assertTrue(enRes.sources.isNotEmpty())
        assertTrue(enRes.recommendedFollowUps.isNotEmpty())

        val swRes = repo.askFarmingAssistant(
            "Jinsi ya kuongeza uzalishaji wa maziwa?",
            FarmerProfile(region = "Eldoret", language = AppLanguage.SWAHILI)
        )
        assertTrue(swRes.isPlaceholder)
        assertTrue(swRes.answer.contains("Eldoret"))

        val disease = repo.analyzeCropPhoto(
            cropName = "Tomatoes",
            symptomNotes = "brown blight spots on leaves",
            profile = FarmerProfile(region = "Nyeri"),
            symptomStarted = "4 days ago",
            wateringInfo = "Overhead sprinkler daily",
            recentActivities = "Top-dressed CAN"
        )
        assertTrue(disease.uncertaintyLevel.isNotBlank())
        assertTrue(disease.clarifyingQuestions.isNotEmpty())
        assertTrue(disease.alternativeExplanations.isNotEmpty())
        assertTrue(disease.visibleSymptoms.contains("4 days ago"))
        assertTrue(disease.visibleSymptoms.contains("Overhead sprinkler daily"))
    }

    @Test
    fun multiCurrencyRatesArePositive() {
        assertEquals(1.0, CurrencyOption.KES.rateFromKes, 0.0001)
        assertTrue(CurrencyOption.entries.all { it.rateFromKes > 0.0 })
    }

    @Test
    fun all20RequestedCropsAndBilingualStringsAndProfileFieldsExist() {
        val requiredCrops = listOf(
            "Maize", "Beans", "Tomatoes", "Potatoes", "Onions",
            "Cabbages", "Kale", "Spinach", "Carrots", "Rice",
            "Wheat", "Avocados", "Mangoes", "Bananas", "Coffee",
            "Tea", "Groundnuts", "Watermelons", "Passion", "Capsicum"
        )
        val catalogNames = CropCatalog.allCrops.map { it.name.lowercase() }
        requiredCrops.forEach { expected ->
            assertTrue(
                "Missing crop matching $expected",
                catalogNames.any { expected.lowercase() in it }
            )
        }

        val profile = FarmerProfile()
        assertTrue(profile.country.isNotBlank())
        assertTrue(profile.region.isNotBlank())
        assertTrue(profile.townLocation.isNotBlank())
        assertTrue(profile.farmSizeAcres > 0.0)
        assertTrue(profile.soilType.isNotBlank())
        assertTrue(profile.waterAvailability.isNotBlank())
        assertTrue(profile.experienceLevel.isNotBlank())
        assertTrue(profile.farmingBudgetKes > 0.0)
        assertTrue(profile.cropsCultivated.isNotEmpty())
        assertTrue(profile.livestockKept.isNotEmpty())
        assertTrue(profile.farmingObjectives.isNotEmpty())
        assertEquals(AppLanguage.ENGLISH, profile.language)

        val en = com.example.i18n.AppStrings.get(AppLanguage.ENGLISH)
        val sw = com.example.i18n.AppStrings.get(AppLanguage.SWAHILI)
        assertTrue(en.navAiAssistant.isNotBlank() && sw.navAiAssistant.isNotBlank())
        assertTrue(en.navRecommender != sw.navRecommender)
        assertTrue(en.analyzePhoto != sw.analyzePhoto)
    }

    @Test
    fun all8SpecializedAdvisorsAndProductionEntitiesWork() = runTest {
        assertEquals(8, com.example.data.ai.AiAdvisorSpecialty.entries.size)
        val repo = HybridNeonAiRepository(enableRemote = false)
        val herd = com.example.data.local.FarmLivestockEntity(
            species = "Dairy Cattle",
            herdName = "Friesian Shed A",
            headCount = 6
        )
        com.example.data.ai.AiAdvisorSpecialty.entries.forEach { specialty ->
            assertTrue(specialty.labelEn.isNotBlank() && specialty.labelSw.isNotBlank())
            val res = repo.askFarmingAssistant(
                question = "How should I manage my farm?",
                profile = FarmerProfile(region = "Nakuru", aiFarmContextConsent = true),
                consentedLivestock = listOf(herd),
                specialty = specialty
            )
            assertTrue(res.answer.contains(specialty.labelEn))
            assertTrue(res.answer.contains("Dairy Cattle"))
        }

        val profile = FarmerProfile()
        assertEquals("farmer", profile.userRole)
        assertFalse(profile.expertVerified)
        assertTrue(profile.notifInApp)

        val notif = com.example.data.local.AppNotificationEntity(
            category = "daily_tip",
            title = "Tip",
            message = "Check soil moisture",
            dedupeKey = "daily:tip:2026-12-13"
        )
        assertFalse(notif.isRead)
    }
}
