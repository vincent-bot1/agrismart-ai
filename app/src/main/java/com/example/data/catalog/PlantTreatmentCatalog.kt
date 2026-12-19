package com.example.data.catalog

/**
 * A single ordered step in an offline-ready East African crop treatment protocol.
 * Includes optional Kiswahili instruction text for field accessibility.
 */
data class TreatmentStep(
    val stepNumber: Int,
    val phase: String,
    val instruction: String,
    val swahiliInstruction: String
)

/**
 * An interactive checklist item inside a protocol's localized remedy checklist.
 * [remedyType] is one of: "Cultural", "Organic", "Biological", "Chemical".
 */
data class RemedyChecklistItem(
    val id: String,
    val remedyType: String,
    val label: String,
    val swahiliLabel: String,
    val notes: String
)

/**
 * Comprehensive offline-ready Integrated Pest Management (IPM) & crop-protection protocol
 * covering East African fruit trees, tropical crops, and cash crops.
 *
 * Intentionally avoids inventing unverified dosage quantities or brand prescriptions;
 * always verify local registration (e.g., PCPB Kenya / national regulator) and label rates.
 */
data class PlantTreatmentProtocol(
    val slug: String,
    val targetProblem: String,
    val swahiliTitle: String,
    val kind: String, // "disease" or "pest"
    val category: String,
    val affectedCrops: List<String>,
    val regionNotes: String,
    val keySymptoms: String,
    val culturalAndOrganicControl: String,
    val recommendedRegisteredClasses: String,
    val applicationTiming: String,
    val safetyAndPhiNote: String,
    val referenceSources: String,
    val treatmentSteps: List<TreatmentStep>,
    val remedyChecklist: List<RemedyChecklistItem>
) {
    fun checklistStorageKey(itemId: String): String = "$slug::$itemId"
}

object PlantTreatmentCatalog {

    val quickCropFilters: List<String> = listOf(
        "All",
        "Pixie",
        "Coconut",
        "Pawpaw",
        "Passion",
        "Pyrethrum",
        "Coffee",
        "Tea",
        "Cashew",
        "Avocados",
        "Mangoes",
        "Bananas",
        "Tomatoes",
        "Maize",
        "Beans"
    )

    val protocols: List<PlantTreatmentProtocol> by lazy {
        plantTreatmentProtocolsPart1 + plantTreatmentProtocolsPart2
    }

    fun filterProtocols(
        query: String,
        cropFilter: String,
        kindFilter: String = "All"
    ): List<PlantTreatmentProtocol> {
        val q = query.trim().lowercase()
        val crop = cropFilter.trim().lowercase()
        val kind = kindFilter.trim().lowercase()
        return protocols.filter { p ->
            val cropOk = crop.isBlank() || crop == "all" || p.affectedCrops.any { it.lowercase().contains(crop) }
            val kindOk = when (kind) {
                "", "all" -> true
                "diseases", "disease" -> p.kind.equals("disease", ignoreCase = true)
                "pests", "pest" -> p.kind.equals("pest", ignoreCase = true)
                "organic" -> p.remedyChecklist.any {
                    it.remedyType.equals("Organic", ignoreCase = true) ||
                        it.remedyType.equals("Biological", ignoreCase = true)
                }
                else -> true
            }
            val queryOk = q.isBlank() ||
                p.targetProblem.lowercase().contains(q) ||
                p.swahiliTitle.lowercase().contains(q) ||
                p.category.lowercase().contains(q) ||
                p.regionNotes.lowercase().contains(q) ||
                p.keySymptoms.lowercase().contains(q) ||
                p.culturalAndOrganicControl.lowercase().contains(q) ||
                p.recommendedRegisteredClasses.lowercase().contains(q) ||
                p.affectedCrops.any { it.lowercase().contains(q) } ||
                p.remedyChecklist.any {
                    it.label.lowercase().contains(q) || it.swahiliLabel.lowercase().contains(q)
                }
            cropOk && kindOk && queryOk
        }
    }
}
