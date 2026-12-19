package com.example

import com.example.data.ai.HybridNeonAiRepository
import com.example.data.catalog.CropHealthCategory
import com.example.data.catalog.HealthKnowledgeCatalog
import com.example.data.local.AppLanguage
import com.example.data.local.FarmerProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantAndLivestockHealthTest {

    @Test
    fun healthKnowledgeCatalogCoversAll9CategoriesWithoutDosages() {
        assertEquals(9, CropHealthCategory.entries.size)
        CropHealthCategory.entries.forEach { cat ->
            val match = HealthKnowledgeCatalog.cropProblems.any { it.category == cat.label }
            assertTrue("Missing category in HealthKnowledgeCatalog: ${cat.label}", match)
        }
        val dosageRegex = Regex("\\b\\d+\\s*(ml|g|l|oz)\\s*/\\s*(l|ha|acre)\\b", RegexOption.IGNORE_CASE)
        HealthKnowledgeCatalog.cropProblems.forEach { entry ->
            assertTrue(entry.visibleSymptoms.isNotBlank())
            assertTrue(entry.associatedConditions.isNotBlank())
            assertTrue(entry.confusedWith.isNotBlank())
            assertTrue(entry.preventionInfo.isNotBlank())
            assertTrue(entry.safeManagementGuidance.isNotBlank())
            assertTrue(entry.referenceSources.isNotBlank())
            assertFalse("Chemical dosage found in ${entry.slug}", dosageRegex.containsMatchIn(entry.safeManagementGuidance))
        }
    }

    @Test
    fun livestockGuidesCoverRequiredConfigurableSpecies() {
        val required = listOf("Cattle", "Dairy Cows", "Goats", "Sheep", "Poultry", "Pigs", "Other Configurable Livestock")
        required.forEach { sp ->
            assertTrue("Missing species $sp", sp in HealthKnowledgeCatalog.speciesOptions)
            val guide = HealthKnowledgeCatalog.livestockSpeciesGuides.firstOrNull { it.species == sp }
            assertTrue("Missing guide for $sp", guide != null && guide.preventiveChecklist.isNotEmpty())
        }
    }

    @Test
    fun livestockUrgencyClassificationEscalatesSafely() {
        assertEquals(
            "Urgent veterinary attention",
            HealthKnowledgeCatalog.evaluateLivestockUrgency("Cow has severe rumen bloat and unable to stand")
        )
        assertEquals(
            "Urgent veterinary attention",
            HealthKnowledgeCatalog.evaluateLivestockUrgency("Poultry sudden death and labored breathing")
        )
        assertEquals(
            "Arrange professional assessment",
            HealthKnowledgeCatalog.evaluateLivestockUrgency("Dairy cow showing mild cough and milk drop")
        )
        assertEquals(
            "Routine observation",
            HealthKnowledgeCatalog.evaluateLivestockUrgency("Slightly dusty coat after pasture move")
        )
    }

    @Test
    fun plantDoctorFallbackIncludesAll10AssessmentElements() = runTest {
        val repo = HybridNeonAiRepository(enableRemote = false)
        val result = repo.analyzeCropPhoto(
            cropName = "Tomatoes",
            symptomNotes = "Yellowing lower leaves with brown spots",
            profile = FarmerProfile(region = "Nakuru", country = "Kenya", language = AppLanguage.ENGLISH),
            symptomStarted = "5 days ago",
            wateringInfo = "Drip every 2 days",
            recentActivities = "Applied compost",
            growthStage = "Flowering",
            farmLocation = "Njoro, Nakuru",
            growingConditions = "Loam soil, humid mornings"
        )
        assertTrue(result.isPlaceholder)
        assertTrue(result.cropIdentification.isNotBlank())
        assertTrue(result.visibleSymptoms.contains("Flowering"))
        assertTrue(result.alternativeExplanations.isNotEmpty())
        assertTrue(result.nutrientDeficiencies.isNotEmpty())
        assertTrue(result.environmentalStresses.isNotEmpty())
        assertTrue(result.clarifyingQuestions.isNotEmpty())
        assertTrue(result.safeNextSteps.isNotEmpty())
        assertTrue(result.preventionRecommendations.isNotEmpty())
        assertTrue(result.uncertaintyLevel.isNotBlank())
        assertTrue(result.whenToContactExpert.isNotBlank())
    }

    @Test
    fun livestockHealthFallbackEnforcesDisclaimerAndNonPrescription() = runTest {
        val repo = HybridNeonAiRepository(enableRemote = false)
        val urgent = repo.analyzeLivestockHealth(
            species = "Dairy Cows",
            animalOrGroupLabel = "Cow #14",
            appetiteChanges = "Stopped eating",
            activityChanges = "Unable to stand",
            visibleAbnormalities = "Distended left flank bloat",
            productionChanges = "Sharp milk drop",
            respiratoryOrDigestive = "Labored breathing",
            behaviorChanges = "Groaning",
            otherSymptoms = "",
            profile = FarmerProfile(region = "Nyeri", language = AppLanguage.ENGLISH)
        )
        assertTrue(urgent.isPlaceholder)
        assertEquals("Urgent veterinary attention", urgent.urgencyCategory)
        assertTrue(urgent.vetDisclaimer.contains("cannot confirm", ignoreCase = true))
        assertTrue(urgent.vetDisclaimer.contains("veterinarian", ignoreCase = true))
        assertTrue(urgent.possibleExplanations.isNotEmpty())
        assertTrue(urgent.followUpQuestions.isNotEmpty())
        assertFalse(urgent.educationalGuidance.contains("mg/kg", ignoreCase = true))
    }
}
