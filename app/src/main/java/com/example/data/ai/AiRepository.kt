package com.example.data.ai

import com.example.data.catalog.HealthKnowledgeCatalog
import com.example.data.local.AppLanguage
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmLivestockEntity
import com.example.data.local.FarmerProfile
import com.example.data.neon.NeonClientService
import com.example.data.neon.NeonConfig
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

enum class AiAdvisorSpecialty(
    val apiKey: String,
    val labelEn: String,
    val labelSw: String
) {
    LEARNING_TUTOR("LEARNING_TUTOR", "Agri Tutor", "Mwalimu"),
    CROP_FARMING("CROP_FARMING", "Crop Advisor", "Mazao"),
    LIVESTOCK_FARMING("LIVESTOCK_FARMING", "Livestock", "Mifugo"),
    SOIL_MANAGEMENT("SOIL_MANAGEMENT", "Soil Health", "Udongo"),
    IRRIGATION("IRRIGATION", "Irrigation", "Umwagiliaji"),
    AGRIBUSINESS("AGRIBUSINESS", "Agribusiness", "Biashara"),
    FARM_PLANNING("FARM_PLANNING", "Farm Planning", "Mipango"),
    CROP_PROBLEM("CROP_PROBLEM", "Pest & Disease", "Wadudu")
}

data class AiAssistantResponse(
    val answer: String,
    val isPlaceholder: Boolean = true,
    val sources: List<String> = emptyList(),
    val recommendedFollowUps: List<String> = emptyList()
)

data class DiseaseAnalysisResult(
    val cropIdentification: String,
    val possibleIssue: String,
    val confidenceLabel: String,
    val uncertaintyLevel: String,
    val visibleSymptoms: String,
    val alternativeExplanations: List<String>,
    val nutrientDeficiencies: List<String> = emptyList(),
    val environmentalStresses: List<String> = emptyList(),
    val clarifyingQuestions: List<String>,
    val safeNextSteps: List<String>,
    val preventionRecommendations: List<String> = emptyList(),
    val whenToContactExpert: String,
    val remoteReportId: String = "",
    val isPlaceholder: Boolean = true
)

data class LivestockHealthAnalysisResult(
    val species: String,
    val animalOrGroupLabel: String,
    val urgencyCategory: String, // Routine observation | Arrange professional assessment | Urgent veterinary attention
    val possibleExplanations: List<String>,
    val educationalGuidance: String,
    val followUpQuestions: List<String>,
    val vetDisclaimer: String,
    val remoteReportId: String = "",
    val isPlaceholder: Boolean = true
)

interface AiRepository {
    suspend fun askFarmingAssistant(
        question: String,
        profile: FarmerProfile,
        consentedCrops: List<FarmCropEntity> = emptyList(),
        consentedActivities: List<FarmActivityEntity> = emptyList(),
        specialty: AiAdvisorSpecialty = AiAdvisorSpecialty.LEARNING_TUTOR,
        consentedLivestock: List<FarmLivestockEntity> = emptyList()
    ): AiAssistantResponse

    suspend fun analyzeCropPhoto(
        cropName: String,
        symptomNotes: String,
        profile: FarmerProfile,
        imageBase64: String? = null,
        symptomStarted: String = "",
        wateringInfo: String = "",
        recentActivities: String = "",
        growthStage: String = "Vegetative",
        farmLocation: String = "",
        growingConditions: String = "",
        mimeType: String = "image/jpeg",
        imageObjectKey: String = ""
    ): DiseaseAnalysisResult

    suspend fun analyzeLivestockHealth(
        species: String,
        animalOrGroupLabel: String,
        appetiteChanges: String,
        activityChanges: String,
        visibleAbnormalities: String,
        productionChanges: String,
        respiratoryOrDigestive: String,
        behaviorChanges: String,
        otherSymptoms: String,
        profile: FarmerProfile,
        imageBase64: String? = null,
        mimeType: String = "image/jpeg",
        imageObjectKey: String = ""
    ): LivestockHealthAnalysisResult
}

class HybridNeonAiRepository(
    private val neon: NeonClientService = NeonClientService(),
    private val enableRemote: Boolean = true
) : AiRepository {

    override suspend fun askFarmingAssistant(
        question: String,
        profile: FarmerProfile,
        consentedCrops: List<FarmCropEntity>,
        consentedActivities: List<FarmActivityEntity>,
        specialty: AiAdvisorSpecialty,
        consentedLivestock: List<FarmLivestockEntity>
    ): AiAssistantResponse {
        val retrieved = KnowledgeRetrievalEngine.retrieveRelevantKnowledge(
            query = "${specialty.labelEn} $question",
            profile = profile,
            consentedCrops = consentedCrops,
            consentedActivities = consentedActivities
        )
        val citations = retrieved.map { it.sourceCitation }.distinct()

        if (enableRemote && NeonConfig.isConfigured()) {
            val body = JSONObject().apply {
                put("question", question)
                put("language", profile.language.code)
                put("specialty", specialty.apiKey)
                put("profileContext", JSONObject().apply {
                    put("country", profile.country)
                    put("county", profile.region)
                    put("townLocation", profile.townLocation)
                    put("elevationM", profile.elevationM)
                    put("farmingSystem", profile.farmingSystem)
                    put("soilType", profile.soilType)
                    put("waterAvailability", profile.waterAvailability)
                    put("experience", profile.experienceLevel)
                    put("farmSizeAcres", profile.farmSizeAcres)
                    put("farmingBudgetKes", profile.farmingBudgetKes)
                    put("cropsCultivated", JSONArray(profile.cropsCultivated.toList()))
                    put("livestockKept", JSONArray(profile.livestockKept.toList()))
                    put("farmingObjectives", JSONArray(profile.farmingObjectives.toList()))
                    put("interests", JSONArray(profile.interests.toList()))
                })
                if (profile.aiFarmContextConsent) {
                    put("farmContext", JSONObject().apply {
                        put("crops", JSONArray(consentedCrops.map {
                            "${it.cropName} (${it.variety}, ${it.growthStage}, water=${it.waterUsageLiters}L, yield=${it.actualYieldKg ?: "unrecorded"}kg)"
                        }))
                        put("livestock", JSONArray(consentedLivestock.map { "${it.species} (${it.herdName}, ${it.headCount})" }))
                        put("pendingTasks", consentedActivities.count { !it.isCompleted })
                    })
                }
                put("retrievedSources", JSONArray(retrieved.map {
                    JSONObject().put("title", it.title).put("source", it.sourceCitation).put("summary", it.summary)
                }))
            }
            val remote = neon.invokeAiFunction(
                path = "api/ai-assistant",
                body = body,
                sessionToken = profile.neonSessionToken
            )
            if (remote.isSuccess) {
                val answer = remote.getOrThrow().optString("answer")
                if (answer.isNotBlank()) {
                    return AiAssistantResponse(
                        answer = answer,
                        isPlaceholder = false,
                        sources = citations,
                        recommendedFollowUps = buildFollowUps(profile.language)
                    )
                }
            }
        }

        delay(250)
        val lang = profile.language
        val isSw = lang == AppLanguage.SWAHILI
        val q = question.lowercase()
        val hasSoilInfo = profile.soilType != "Unknown"

        val groundedDetails = retrieved.joinToString("\n\n") { chunk ->
            when (lang) {
                AppLanguage.SWAHILI -> "• ${chunk.title} [${chunk.sourceCitation}]:\n  Hatua/Maelezo: ${chunk.summary}\n  Kwa Nini Ni Muhimu: ${chunk.whyItMatters}"
                AppLanguage.FRENCH -> "• ${chunk.title} [${chunk.sourceCitation}]:\n  Guide : ${chunk.summary}\n  Importance : ${chunk.whyItMatters}"
                AppLanguage.SPANISH -> "• ${chunk.title} [${chunk.sourceCitation}]:\n  Guía: ${chunk.summary}\n  Importancia: ${chunk.whyItMatters}"
                AppLanguage.PORTUGUESE -> "• ${chunk.title} [${chunk.sourceCitation}]:\n  Orientação: ${chunk.summary}\n  Importância: ${chunk.whyItMatters}"
                else -> "• ${chunk.title} [${chunk.sourceCitation}]:\n  Guidance: ${chunk.summary}\n  Why It Works: ${chunk.whyItMatters}"
            }
        }

        val livestockSummary = if (profile.aiFarmContextConsent && consentedLivestock.isNotEmpty()) {
            val herds = consentedLivestock.joinToString(", ") { "${it.species}: ${it.headCount}" }
            if (isSw) "\nMifugo iliyosajiliwa: $herds." else "\nRegistered livestock context: $herds."
        } else ""

        val practicalExample = when (lang) {
            AppLanguage.SWAHILI -> "\n\nMfano Halisi (${profile.townLocation}, ${profile.region}, ${profile.country}):\nKwenye shamba la ${profile.farmSizeAcres} acres (${profile.farmingSystem}), anza kwa robo ekari, rekodi matumizi ya maji (L) na mavuno (kg), na tumia matandazo kuhifadhi unyevu wa ${profile.soilType}.$livestockSummary"
            AppLanguage.FRENCH -> "\n\nExemple Pratique (${profile.townLocation}, ${profile.region}, ${profile.country}) :\nSur ${profile.farmSizeAcres} acres (${profile.farmingSystem}), testez sur 0.25 acre, mesurez l'eau (L) et le rendement (kg), et paillez pour protéger le sol (${profile.soilType}).$livestockSummary"
            AppLanguage.SPANISH -> "\n\nEjemplo Práctico (${profile.townLocation}, ${profile.region}, ${profile.country}):\nEn ${profile.farmSizeAcres} acres (${profile.farmingSystem}), pruebe en 0.25 acres, registre litros de agua (L) y kg cosechados, y use acolchado para proteger el suelo (${profile.soilType}).$livestockSummary"
            AppLanguage.PORTUGUESE -> "\n\nExemplo Prático (${profile.townLocation}, ${profile.region}, ${profile.country}):\nEm ${profile.farmSizeAcres} acres (${profile.farmingSystem}), teste em 0.25 acre, registe água (L) e colheita (kg), e aplique cobertura morta no solo (${profile.soilType}).$livestockSummary"
            AppLanguage.ARABIC -> "\n\nمثال عملي (${profile.townLocation}, ${profile.region}, ${profile.country}):\nفي مزرعة مساحتها ${profile.farmSizeAcres} acres (${profile.farmingSystem})، جرّب على 0.25 acre، وسجّل استهلاك المياه (L) والإنتاج (kg) مع التغطية لحماية رطوبة التربة (${profile.soilType}).$livestockSummary"
            AppLanguage.HINDI -> "\n\nव्यावहारिक उदाहरण (${profile.townLocation}, ${profile.region}, ${profile.country}):\n${profile.farmSizeAcres} acres (${profile.farmingSystem}) पर पहले 0.25 acre में परीक्षण करें, पानी (L) और उपज (kg) दर्ज करें, और मल्चिंग से मिट्टी (${profile.soilType}) की नमी बचाएं।$livestockSummary"
            AppLanguage.ENGLISH -> "\n\nPractical Example (${profile.townLocation}, ${profile.region}, ${profile.country}):\nOn a ${profile.farmSizeAcres}-acre (${profile.farmingSystem}) farm, test practices on a 0.25-acre block first, mulch rows to protect ${profile.soilType} moisture, and log irrigation (L) and harvest (kg).$livestockSummary"
        }

        val precautionsAndMistakes = when (lang) {
            AppLanguage.SWAHILI -> "\n\nMakosa ya Kuepuka & Tahadhari:\n• Usipande bila kupima udongo au kuthibitisha msimu wa mvua.\n• Usichanganye dawa za kemikali bila ushauri wa afisa ugani au kusoma lebo rasmi."
            AppLanguage.FRENCH -> "\n\nPrécautions & Limites :\n• Vérifiez l'humidité du sol à 10 cm et le pH avant d'investir.\n• Respectez les doses homologuées et consultez un agronome local en cas de doute."
            AppLanguage.SPANISH -> "\n\nPrecauciones y Límites:\n• Verifique la humedad del suelo a 10 cm y el pH antes de invertir.\n• Siga las etiquetas oficiales y consulte a un extensionista local."
            AppLanguage.PORTUGUESE -> "\n\nPrecauções e Limites:\n• Verifique a humidade do solo a 10 cm e o pH antes de plantar.\n• Siga rótulos aprovados e consulte um técnico agrícola local."
            else -> "\n\nPrecautions & Decision-Support Limitations:\n• Offline fallback mode cannot access live Gemini synthesis; verify soil pH, drainage, and rainfall onset locally.\n• Never guess chemical/veterinary dosages; follow approved labels and consult an extension officer."
        }

        val nextLessonsAndFollowUp = if (!hasSoilInfo || "which crop" in q || "grow" in q || "pendekeza" in q || "maize" in q || "tomato" in q) {
            if (isSw) {
                "\n\nSomo Linalofuata: Tazama Chuo cha Kilimo — 'Utunzaji wa Udongo' na 'Kuzuia Wadudu (IPM)'.\nMaswali ya Ufafanuzi:\n1. Je, unatumia umwagiliaji wa matone au unategemea mvua pekee?\n2. Lengo lako kuu ni chakula cha nyumbani au soko la jumla?"
            } else {
                "\n\nRecommended Next Lessons: Open Farm Learning — 'Soil Health & pH Testing' and 'Integrated Pest Management'.\nFollow-Up Questions:\n1. Are you planting under rainfed conditions or drip/tank irrigation?\n2. Is your target buyer a local market, processor, or household food supply?"
            }
        } else ""

        val advisorLabel = if (isSw) specialty.labelSw else specialty.labelEn
        val header = when (lang) {
            AppLanguage.SWAHILI -> "[$advisorLabel — Hali ya Mfano Iliyothibitishwa na Vyanzo | ${profile.region}, ${profile.country}]"
            AppLanguage.FRENCH -> "[$advisorLabel (${specialty.labelEn}) — Aperçu Hors-Ligne Fondé sur Sources | ${profile.region}, ${profile.country}]"
            AppLanguage.SPANISH -> "[$advisorLabel (${specialty.labelEn}) — Vista Previa Basada en Fuentes | ${profile.region}, ${profile.country}]"
            AppLanguage.PORTUGUESE -> "[$advisorLabel (${specialty.labelEn}) — Prévia Baseada em Fontes | ${profile.region}, ${profile.country}]"
            AppLanguage.ARABIC -> "[$advisorLabel (${specialty.labelEn}) — معاينة موثقة محلياً | ${profile.region}, ${profile.country}]"
            AppLanguage.HINDI -> "[$advisorLabel (${specialty.labelEn}) — स्रोत-आधारित ऑफ़लाइन पूर्वावलोकन | ${profile.region}, ${profile.country}]"
            AppLanguage.ENGLISH -> "[$advisorLabel — Source-Grounded Preview | ${profile.region}, ${profile.country}]"
        }

        return AiAssistantResponse(
            answer = "$header\n\n$groundedDetails$practicalExample$precautionsAndMistakes$nextLessonsAndFollowUp",
            isPlaceholder = true,
            sources = citations,
            recommendedFollowUps = buildFollowUps(profile.language)
        )
    }

    override suspend fun analyzeCropPhoto(
        cropName: String,
        symptomNotes: String,
        profile: FarmerProfile,
        imageBase64: String?,
        symptomStarted: String,
        wateringInfo: String,
        recentActivities: String,
        growthStage: String,
        farmLocation: String,
        growingConditions: String,
        mimeType: String,
        imageObjectKey: String
    ): DiseaseAnalysisResult {
        val locationLabel = farmLocation.ifBlank { "${profile.region}, ${profile.country}" }
        val conditionsLabel = growingConditions.ifBlank {
            "Soil: ${profile.soilType} • Water: ${profile.waterAvailability} • System: ${profile.farmingSystem}"
        }
        if (enableRemote && NeonConfig.isConfigured()) {
            val body = JSONObject().apply {
                put("cropName", cropName)
                put("growthStage", growthStage)
                put("farmLocation", locationLabel)
                put("growingConditions", conditionsLabel)
                put("symptomNotes", symptomNotes)
                put("symptomStarted", symptomStarted)
                put("wateringInfo", wateringInfo)
                put("recentActivities", recentActivities)
                put("language", profile.language.code)
                if (imageObjectKey.isNotBlank()) put("imageObjectKey", imageObjectKey)
                if (!imageBase64.isNullOrBlank()) {
                    put("imageBase64", imageBase64)
                    put("mimeType", mimeType)
                }
            }
            val remote = neon.invokeAiFunction(
                path = "api/crop-image-analysis",
                body = body,
                sessionToken = profile.neonSessionToken
            )
            if (remote.isSuccess) {
                val json = remote.getOrThrow()
                return DiseaseAnalysisResult(
                    cropIdentification = json.optString("cropIdentification", cropName.ifBlank { "Crop sample" }),
                    possibleIssue = json.optString("possibleIssue", "Visual Plant Inspection"),
                    confidenceLabel = json.optString("confidenceLabel", "AI Preliminary Assessment (Not a Confirmed Diagnosis)"),
                    uncertaintyLevel = json.optString("uncertaintyLevel", "Moderate Uncertainty — Confirm Locally"),
                    visibleSymptoms = json.optString("visibleSymptoms", symptomNotes),
                    alternativeExplanations = json.optJSONArray("alternativeExplanations")?.toStringList().orEmpty(),
                    nutrientDeficiencies = json.optJSONArray("nutrientDeficiencies")?.toStringList().orEmpty(),
                    environmentalStresses = json.optJSONArray("environmentalStresses")?.toStringList().orEmpty(),
                    clarifyingQuestions = json.optJSONArray("clarifyingQuestions")?.toStringList().orEmpty(),
                    safeNextSteps = json.optJSONArray("safeNextSteps")?.toStringList().orEmpty(),
                    preventionRecommendations = json.optJSONArray("preventionRecommendations")?.toStringList().orEmpty(),
                    whenToContactExpert = json.optString("whenToContactExpert", "Consult a local extension officer."),
                    remoteReportId = json.optString("reportId", ""),
                    isPlaceholder = false
                )
            }
        }

        delay(250)
        val notes = symptomNotes.lowercase()
        val isSw = profile.language == AppLanguage.SWAHILI
        val cropLabel = cropName.ifBlank { if (isSw) "Mmea wako" else "Unspecified Crop" }
        val contextSummary = listOfNotNull(
            growthStage.takeIf { it.isNotBlank() }?.let { "Stage: $it" },
            locationLabel.takeIf { it.isNotBlank() }?.let { "Location: $it" },
            symptomStarted.takeIf { it.isNotBlank() }?.let { "Started: $it" },
            wateringInfo.takeIf { it.isNotBlank() }?.let { "Watering: $it" },
            recentActivities.takeIf { it.isNotBlank() }?.let { "Recent work: $it" }
        ).joinToString(" • ")

        return when {
            "yellow" in notes || "njano" in notes -> DiseaseAnalysisResult(
                cropIdentification = cropLabel,
                possibleIssue = if (isSw) "Uwezekano wa Upungufu wa Virutubisho au Msongo wa Maji" else "Possible Nutrient Deficiency or Root Moisture Stress",
                confidenceLabel = if (isSw) "Mfano wa Ukaguzi wa Awali (Si Uthibitisho wa Maabara)" else "Sample Preliminary Assessment (Not a Confirmed Diagnosis)",
                uncertaintyLevel = if (isSw) "Kutokuwa na Uhakika wa Juu — Picha pekee haitoshi" else "High Uncertainty — Visual clues require root & soil check",
                visibleSymptoms = (if (isSw) "Majani kubadilika kuwa njano (chlorosis)." else "Leaf yellowing (chlorosis).") +
                    if (contextSummary.isNotBlank()) " Context: $contextSummary" else "",
                alternativeExplanations = listOf(
                    "Sap-sucking pests (aphids/whiteflies) transmitting viral stress",
                    "Root-zone vascular infection or nematode root galling"
                ),
                nutrientDeficiencies = listOf(
                    "Nitrogen deficiency (uniform yellowing starting on older lower leaves)",
                    "Magnesium or iron chlorosis (interveinal yellowing)"
                ),
                environmentalStresses = listOf(
                    "Excess soil moisture / waterlogging suffocating fine roots",
                    "Cold soil temperature or soil acidity locking up nutrient uptake"
                ),
                clarifyingQuestions = listOf(
                    "Did yellowing start on older bottom leaves or new top shoots?",
                    "Has the field experienced heavy rain or dry spells over the past 10 days?",
                    "Do you see tiny insects on the underside of the leaves?"
                ),
                safeNextSteps = listOf(
                    "Inspect root zone moisture 10 cm deep and ensure excess water drains.",
                    "Check leaf undersides for aphids or whiteflies.",
                    "Collect a soil sample if yellowing spreads uniformly across blocks."
                ),
                preventionRecommendations = listOf(
                    "Incorporate well-decomposed compost to improve nutrient holding capacity.",
                    "Test soil pH every 2–3 seasons and rotate cereals with legumes."
                ),
                whenToContactExpert = "Refer to an agricultural extension officer in ${profile.region} before buying fertilizers or sprays.",
                isPlaceholder = true
            )

            "spot" in notes || "blight" in notes || "doa" in notes || "ukungu" in notes -> DiseaseAnalysisResult(
                cropIdentification = cropLabel,
                possibleIssue = if (isSw) "Uwezekano wa Madoa ya Majani / Ukungu (Blight)" else "Possible Fungal or Bacterial Leaf Spot / Blight",
                confidenceLabel = if (isSw) "Mfano wa Ukaguzi wa Awali (Si Uthibitisho wa Maabara)" else "Sample Preliminary Assessment (Not a Confirmed Diagnosis)",
                uncertaintyLevel = if (isSw) "Kutokuwa na Uhakika wa Wastani — Uthibitisho wa Maabara Unahitajika" else "Moderate Uncertainty — Fungal vs. bacterial causes look similar",
                visibleSymptoms = (if (isSw) "Madoa ya kahawia au meusi kwenye majani." else "Necrotic brown/dark lesions on foliage.") +
                    if (contextSummary.isNotBlank()) " Context: $contextSummary" else "",
                alternativeExplanations = listOf(
                    "Early or Late Blight triggered by prolonged leaf wetness",
                    "Bacterial speck/spot spread by rain splash or contaminated tools"
                ),
                nutrientDeficiencies = listOf(
                    "Severe potassium deficiency (can mimic brown marginal leaf scorch)"
                ),
                environmentalStresses = listOf(
                    "Extended overnight leaf wetness, fog, or late-evening overhead watering",
                    "Foliar burn from midday sun/spray contact"
                ),
                clarifyingQuestions = listOf(
                    "Are the spots dry with concentric rings or water-soaked?",
                    "Do lesions appear on stems and fruits as well as lower leaves?",
                    "Have you been irrigating overhead late in the day?"
                ),
                safeNextSteps = listOf(
                    "Switch to morning base/drip watering so leaves stay dry.",
                    "Prune and safely dispose of severely damaged lower leaves.",
                    "Sanitize pruning tools and avoid working in wet foliage."
                ),
                preventionRecommendations = listOf(
                    "Widen plant spacing for canopy airflow and rotate crop families for 2–3 seasons.",
                    "Mulch beds to prevent soil splash onto lower leaves."
                ),
                whenToContactExpert = "If lesions expand rapidly across plants within 48 hours, submit a referral to a certified agronomist.",
                isPlaceholder = true
            )

            else -> DiseaseAnalysisResult(
                cropIdentification = cropLabel,
                possibleIssue = if (isSw) "Ukaguzi wa Awali wa Picha — $cropLabel" else "Preliminary Visual Assessment — $cropLabel",
                confidenceLabel = if (isSw) "Hali ya Mfano (Si Uthibitisho wa Maabara)" else "Sample Preview (Configure Neon Backend for Live Vision)",
                uncertaintyLevel = "High Uncertainty — Photo requires field context",
                visibleSymptoms = (symptomNotes.ifBlank { "Photo attached without detailed symptom notes." }) +
                    if (contextSummary.isNotBlank()) " | $contextSummary" else "",
                alternativeExplanations = listOf(
                    "Early pest feeding on leaf undersides or stem collars",
                    "Soil-borne root pathogen or damping-off"
                ),
                nutrientDeficiencies = listOf(
                    "Early macronutrient or micronutrient imbalance pending soil test"
                ),
                environmentalStresses = listOf(
                    "Heat, cold/frost, wind, or sudden soil moisture swings"
                ),
                clarifyingQuestions = listOf(
                    "How many plants in the plot show this symptom (isolated vs. widespread)?",
                    "How old is the crop since planting or transplanting?",
                    "Are leaf undersides showing webbing, larvae, or powdery growth?"
                ),
                safeNextSteps = listOf(
                    "Scout 10–20 plants across the plot to see if the issue is spreading.",
                    "Avoid unverified chemical mixtures.",
                    "Use the Expert Referral button below to prepare a field report."
                ),
                preventionRecommendations = listOf(
                    "Start each season with certified disease-free seed or seedlings.",
                    "Maintain clean field borders and sanitize farm tools between plots."
                ),
                whenToContactExpert = "Contact your county agricultural extension officer in ${profile.region} for lab or field verification.",
                isPlaceholder = true
            )
        }
    }

    override suspend fun analyzeLivestockHealth(
        species: String,
        animalOrGroupLabel: String,
        appetiteChanges: String,
        activityChanges: String,
        visibleAbnormalities: String,
        productionChanges: String,
        respiratoryOrDigestive: String,
        behaviorChanges: String,
        otherSymptoms: String,
        profile: FarmerProfile,
        imageBase64: String?,
        mimeType: String,
        imageObjectKey: String
    ): LivestockHealthAnalysisResult {
        val combinedObservations = listOf(
            appetiteChanges,
            activityChanges,
            visibleAbnormalities,
            productionChanges,
            respiratoryOrDigestive,
            behaviorChanges,
            otherSymptoms
        ).filter { it.isNotBlank() }.joinToString(" | ")

        if (enableRemote && NeonConfig.isConfigured()) {
            val body = JSONObject().apply {
                put("species", species)
                put("animalOrGroupLabel", animalOrGroupLabel)
                put("appetiteChanges", appetiteChanges)
                put("activityChanges", activityChanges)
                put("visibleAbnormalities", visibleAbnormalities)
                put("productionChanges", productionChanges)
                put("respiratoryOrDigestive", respiratoryOrDigestive)
                put("behaviorChanges", behaviorChanges)
                put("otherSymptoms", otherSymptoms)
                put("farmLocation", "${profile.region}, ${profile.country}")
                put("language", profile.language.code)
                if (imageObjectKey.isNotBlank()) put("imageObjectKey", imageObjectKey)
                if (!imageBase64.isNullOrBlank()) {
                    put("imageBase64", imageBase64)
                    put("mimeType", mimeType)
                }
            }
            val remote = neon.invokeAiFunction(
                path = "api/livestock-health",
                body = body,
                sessionToken = profile.neonSessionToken
            )
            if (remote.isSuccess) {
                val json = remote.getOrThrow()
                return LivestockHealthAnalysisResult(
                    species = json.optString("species", species),
                    animalOrGroupLabel = json.optString("animalOrGroupLabel", animalOrGroupLabel),
                    urgencyCategory = json.optString(
                        "urgencyCategory",
                        HealthKnowledgeCatalog.evaluateLivestockUrgency(combinedObservations)
                    ),
                    possibleExplanations = json.optJSONArray("possibleExplanations")?.toStringList().orEmpty(),
                    educationalGuidance = json.optString("educationalGuidance", ""),
                    followUpQuestions = json.optJSONArray("followUpQuestions")?.toStringList().orEmpty(),
                    vetDisclaimer = json.optString(
                        "vetDisclaimer",
                        "AI cannot confirm animal diseases or replace a qualified veterinarian."
                    ),
                    remoteReportId = json.optString("reportId", ""),
                    isPlaceholder = false
                )
            }
        }

        delay(250)
        val urgency = HealthKnowledgeCatalog.evaluateLivestockUrgency(combinedObservations)
        val isSw = profile.language == AppLanguage.SWAHILI
        val safeDisclaimer = if (isSw) {
            "Onyo la Mifugo: AI haiwezi kuthibitisha ugonjwa wa mnyama au kuchukua nafasi ya daktari wa mifugo. Hakuna dawa au kipimo kinachoandikwa."
        } else {
            "Veterinary Advisory: AI cannot confirm animal diseases or replace a qualified veterinarian. No medication names or drug dosages are prescribed."
        }

        val guidance = when (urgency) {
            "Urgent veterinary attention" -> if (isSw) {
                "Tenga mnyama aliyeathirika mbali na kundi mara moja ikiwa ni salama, mpe kivuli na maji safi, usimpe dawa za kubahatisha, na piga simu kwa daktari wa mifugo mara moja."
            } else {
                "Isolate affected stock safely from healthy animals, provide shade and clean water, do NOT force-feed or guess drug dosages, and contact a qualified veterinarian immediately."
            }
            "Arrange professional assessment" -> if (isSw) {
                "Weka mnyama chini ya uangalizi wa karibu, rekodi ulaji wa chakula na maji kwa saa 12–24, kagua usafi wa banda, na panga daktari wa mifugo amkague."
            } else {
                "Place the animal or pen under close observation, log feed/water intake and droppings over 12–24 hours, keep bedding clean and dry, and arrange a veterinary assessment."
            }
            else -> if (isSw) {
                "Endelea kufuatilia hamu ya kula, uzalishaji, na ratiba ya chanjo na usafi wa banda."
            } else {
                "Continue daily appetite, hydration, and production monitoring; maintain clean housing and keep vaccination records up to date."
            }
        }

        return LivestockHealthAnalysisResult(
            species = species,
            animalOrGroupLabel = animalOrGroupLabel.ifBlank { species },
            urgencyCategory = urgency,
            possibleExplanations = listOf(
                "Physical examination by a veterinarian is required to distinguish infectious, parasitic, metabolic, or feed-related causes.",
                "Environmental heat, damp bedding, sudden feed changes, or dehydration can trigger overlapping signs."
            ),
            educationalGuidance = guidance,
            followUpQuestions = listOf(
                "How long have these signs been observed and are they worsening?",
                "Are other animals in the same pen or neighboring farms showing similar signs?",
                "Has there been any recent change in feed, water source, or weather?"
            ),
            vetDisclaimer = safeDisclaimer,
            isPlaceholder = true
        )
    }

    private fun buildFollowUps(language: AppLanguage): List<String> =
        if (language == AppLanguage.SWAHILI) {
            listOf(
                "Jinsi ya kuanza kulima nyanya",
                "Jinsi ya kuandaa shamba la mahindi",
                "Jinsi ya kuboresha rutuba ya udongo",
                "Jinsi ya kusimamia gharama za shamba"
            )
        } else {
            listOf(
                "How do I start growing tomatoes?",
                "How do I prepare land for maize?",
                "How can I improve soil fertility?",
                "How do I manage farm expenses?"
            )
        }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
}
