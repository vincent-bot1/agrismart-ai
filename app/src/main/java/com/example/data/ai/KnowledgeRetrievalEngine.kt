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
    val whyItMatters: String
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
        val hits = mutableListOf<RetrievedKnowledgeChunk>()

        CropCatalog.allCrops.forEach { crop ->
            val match = crop.name.lowercase() in qLower ||
                crop.swahiliName.lowercase() in qLower ||
                tokens.any { it in crop.description.lowercase() || it in crop.commonPestsAndDiseases.joinToString(" ").lowercase() }
            if (match) {
                hits += RetrievedKnowledgeChunk(
                    title = "${crop.name} (${crop.swahiliName}) Production Guide",
                    sourceCitation = "KALRO / Ministry of Agriculture Crop Extension Guide",
                    summary = "Land Prep: ${crop.landPreparation} Planting: ${crop.plantingGuide} Water: ${crop.waterManagement}",
                    whyItMatters = "Climate fit (${crop.climateConditions}) and prevention (${crop.preventionAndManagement}) protect yield without unsafe input overuse."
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
                hits += RetrievedKnowledgeChunk(
                    title = "${animal.name} (${animal.swahiliName}) Husbandry",
                    sourceCitation = "FAO & Kenya Directorate of Veterinary Services",
                    summary = "Housing: ${animal.housing} Feeding: ${animal.feedingAndNutrition}",
                    whyItMatters = "Preventive hygiene, clean water, and vet-guided vaccination reduce costly mortality and raise milk/egg consistency."
                )
            }
        }

        KnowledgeBaseCatalog.articles.forEach { article ->
            if (tokens.any { it in article.title.lowercase() || it in article.category.lowercase() || it in article.description.lowercase() }) {
                hits += RetrievedKnowledgeChunk(
                    title = article.title,
                    sourceCitation = "${article.sourceOrganization} (${article.verificationStatus})",
                    summary = article.fullLesson,
                    whyItMatters = article.description
                )
            }
        }

        AcademyCatalog.allLessons.forEach { lesson ->
            if (tokens.any { it in lesson.title.lowercase() || it in lesson.trackName.lowercase() }) {
                hits += RetrievedKnowledgeChunk(
                    title = "Academy Lesson: ${lesson.title}",
                    sourceCitation = lesson.sourceCitation,
                    summary = lesson.explanation,
                    whyItMatters = lesson.keyTakeaways.joinToString("; ")
                )
            }
        }

        if (hits.isEmpty()) {
            KnowledgeBaseCatalog.articles.take(2).forEach { article ->
                hits += RetrievedKnowledgeChunk(
                    title = article.title,
                    sourceCitation = "${article.sourceOrganization} (${article.verificationStatus})",
                    summary = article.fullLesson,
                    whyItMatters = article.description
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
                whyItMatters = "Recommendations adapt to ${profile.townLocation}, ${profile.region}, ${profile.country} (${profile.soilType}, ${profile.waterAvailability}, budget ~KES ${"%,.0f".format(profile.farmingBudgetKes)})."
            )
        } else null

        val distinctHits = hits.distinctBy { it.title }
        return if (contextHit != null) {
            listOf(contextHit) + distinctHits.take(3)
        } else {
            distinctHits.take(4)
        }
    }
}
