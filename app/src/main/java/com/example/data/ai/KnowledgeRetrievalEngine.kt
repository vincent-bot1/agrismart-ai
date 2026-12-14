package com.example.data.ai

import com.example.data.catalog.AcademyCatalog
import com.example.data.catalog.CropCatalog
import com.example.data.catalog.KnowledgeBaseCatalog
import com.example.data.catalog.LivestockCatalog
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmerProfile

data class RetrievedKnowledgeChunk(
    val title: String,
    val sourceCitation: String,
    val summary: String,
    val whyItMatters: String,
    val countryRelevance: String = "Global",
    val cropRelevance: String = "General"
)

object KnowledgeRetrievalEngine {

    fun retrieveRelevantKnowledge(
        query: String,
        profile: FarmerProfile,
        consentedCrops: List<FarmCropEntity>,
        consentedActivities: List<FarmActivityEntity>
    ): List<RetrievedKnowledgeChunk> {
        val qLower = query.lowercase()
        val tokens = qLower.split(Regex("\\W+")).filter { it.length >= 3 }.toSet()
        val countryLower = profile.country.lowercase()
        val scoredHits = mutableListOf<Pair<Int, RetrievedKnowledgeChunk>>()

        CropCatalog.allCrops.forEach { crop ->
            val inQuery = crop.name.lowercase() in qLower ||
                crop.swahiliName.lowercase() in qLower ||
                tokens.any { it in crop.description.lowercase() || it in crop.commonPestsAndDiseases.joinToString(" ").lowercase() }
            val inProfile = profile.cropsCultivated.any { it.equals(crop.name, ignoreCase = true) }
            if (inQuery || (inProfile && tokens.any { it in crop.waterManagement.lowercase() || it in crop.soilRequirements.lowercase() })) {
                val boost = (if (inQuery) 6 else 0) + (if (inProfile) 2 else 0)
                scoredHits += boost to RetrievedKnowledgeChunk(
                    title = "${crop.name} (${crop.swahiliName}) Production Guide",
                    sourceCitation = "KALRO / FAO Crop Extension Guide",
                    summary = "Land Prep: ${crop.landPreparation} Planting: ${crop.plantingGuide} Water: ${crop.waterManagement}",
                    whyItMatters = "Climate fit (${crop.climateConditions}) and prevention (${crop.preventionAndManagement}) protect yield without unsafe input overuse.",
                    countryRelevance = "Global / East Africa",
                    cropRelevance = crop.name
                )
            }
        }

        LivestockCatalog.allLivestock.forEach { animal ->
            val match = animal.name.lowercase() in qLower ||
                animal.swahiliName.lowercase() in qLower ||
                tokens.any { it in animal.category.lowercase() || it in animal.feedingAndNutrition.lowercase() } ||
                ("milk" in qLower && animal.id == "dairy_cattle") ||
                ("poultry" in qLower && "chicken" in animal.id)
            if (match) {
                scoredHits += 5 to RetrievedKnowledgeChunk(
                    title = "${animal.name} (${animal.swahiliName}) Husbandry",
                    sourceCitation = "FAO & Veterinary Extension Services",
                    summary = "Housing: ${animal.housing} Feeding: ${animal.feedingAndNutrition}",
                    whyItMatters = "Preventive hygiene, clean water, and vet-guided vaccination reduce costly mortality and raise milk/egg consistency.",
                    countryRelevance = "Global",
                    cropRelevance = animal.name
                )
            }
        }

        KnowledgeBaseCatalog.articles.forEach { article ->
            val tokenHits = tokens.count {
                it in article.title.lowercase() ||
                    it in article.category.lowercase() ||
                    it in article.description.lowercase() ||
                    it in article.cropRelevance.lowercase()
            }
            val countryMatch = article.countryRelevance.equals("Global", ignoreCase = true) ||
                countryLower in article.countryRelevance.lowercase()
            val cropOverlap = consentedCrops.any { it.cropName.lowercase() in article.cropRelevance.lowercase() } ||
                profile.cropsCultivated.any { it.lowercase() in article.cropRelevance.lowercase() }
            if (tokenHits > 0 || (countryMatch && cropOverlap)) {
                val score = tokenHits * 3 + (if (countryMatch) 2 else 0) + (if (cropOverlap) 2 else 0)
                scoredHits += score to RetrievedKnowledgeChunk(
                    title = article.title,
                    sourceCitation = "${article.sourceOrganization} (${article.verificationStatus})",
                    summary = article.fullLesson,
                    whyItMatters = article.description,
                    countryRelevance = article.countryRelevance,
                    cropRelevance = article.cropRelevance
                )
            }
        }

        AcademyCatalog.allLessons.forEach { lesson ->
            if (tokens.any { it in lesson.title.lowercase() || it in lesson.trackName.lowercase() }) {
                scoredHits += 4 to RetrievedKnowledgeChunk(
                    title = "Academy Lesson: ${lesson.title}",
                    sourceCitation = lesson.sourceCitation,
                    summary = lesson.explanation,
                    whyItMatters = lesson.keyTakeaways.joinToString("; ")
                )
            }
        }

        if (scoredHits.isEmpty()) {
            KnowledgeBaseCatalog.articles
                .sortedByDescending { countryLower in it.countryRelevance.lowercase() || it.countryRelevance == "Global" }
                .take(2)
                .forEach { article ->
                    scoredHits += 1 to RetrievedKnowledgeChunk(
                        title = article.title,
                        sourceCitation = "${article.sourceOrganization} (${article.verificationStatus})",
                        summary = article.fullLesson,
                        whyItMatters = article.description,
                        countryRelevance = article.countryRelevance,
                        cropRelevance = article.cropRelevance
                    )
                }
        }

        val contextHit = if (profile.aiFarmContextConsent && consentedCrops.isNotEmpty()) {
            val cropNames = consentedCrops.joinToString(", ") { "${it.cropName} (${it.growthStage}, ${it.areaAcres} ac)" }
            val taskCount = consentedActivities.count { !it.isCompleted }
            RetrievedKnowledgeChunk(
                title = "Your Consented Farm Context (${profile.farmName})",
                sourceCitation = "User-Consented Farm Planner Records",
                summary = "Registered crops: $cropNames. Pending tasks: $taskCount.",
                whyItMatters = "Recommendations adapt to ${profile.townLocation}, ${profile.region}, ${profile.country} (${profile.soilType}, ${profile.waterAvailability}, ${profile.farmingSystem}, budget ~${"%,.0f".format(profile.farmingBudgetKes)} KES eqv).",
                countryRelevance = profile.country,
                cropRelevance = consentedCrops.joinToString(", ") { it.cropName }
            )
        } else null

        val distinctHits = scoredHits
            .sortedByDescending { it.first }
            .map { it.second }
            .distinctBy { it.title }
        return if (contextHit != null) {
            listOf(contextHit) + distinctHits.take(3)
        } else {
            distinctHits.take(4)
        }
    }
}
