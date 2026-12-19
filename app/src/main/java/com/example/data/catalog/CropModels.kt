package com.example.data.catalog

data class CropGuide(
    val id: String,
    val name: String,
    val swahiliName: String,
    val category: String, // Cereal, Legume, Vegetable, Root & Tuber, Fruit, Cash Crop
    val maturityDays: String,
    val description: String,
    val climateConditions: String,
    val soilRequirements: String,
    val landPreparation: String,
    val plantingGuide: String,
    val growthStages: List<String>,
    val waterManagement: String,
    val nutrientManagement: String,
    val commonPestsAndDiseases: List<String>,
    val preventionAndManagement: String,
    val harvestingGuidance: String,
    val storageGuidance: String,
    val marketOpportunities: String,
    val commonMistakes: List<String>,
    val estimatedCostPerAcreKes: String,
    val costAssumptions: String
)

object CropCatalog {
    val allCrops: List<CropGuide> by lazy {
        cropCatalogPart1 + cropCatalogPart2 + cropCatalogPart3
    }

    fun findById(id: String): CropGuide? = allCrops.firstOrNull { it.id == id }
}
