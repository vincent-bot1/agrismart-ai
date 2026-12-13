package com.example.data.ai

import com.example.data.local.AppLanguage
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmerProfile
import com.example.data.supabase.SupabaseClientService
import com.example.data.supabase.SupabaseConfig
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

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
    val clarifyingQuestions: List<String>,
    val safeNextSteps: List<String>,
    val whenToContactExpert: String,
    val isPlaceholder: Boolean = true
)

interface AiRepository {
    suspend fun askFarmingAssistant(
        question: String,
        profile: FarmerProfile,
        consentedCrops: List<FarmCropEntity> = emptyList(),
        consentedActivities: List<FarmActivityEntity> = emptyList()
    ): AiAssistantResponse

    suspend fun analyzeCropPhoto(
        cropName: String,
        symptomNotes: String,
        profile: FarmerProfile,
        imageBase64: String? = null,
        symptomStarted: String = "",
        wateringInfo: String = "",
        recentActivities: String = ""
    ): DiseaseAnalysisResult
}

class HybridSupabaseAiRepository(
    private val supabase: SupabaseClientService = SupabaseClientService()
) : AiRepository {

    override suspend fun askFarmingAssistant(
        question: String,
        profile: FarmerProfile,
        consentedCrops: List<FarmCropEntity>,
        consentedActivities: List<FarmActivityEntity>
    ): AiAssistantResponse {
        val retrieved = KnowledgeRetrievalEngine.retrieveRelevantKnowledge(
            query = question,
            profile = profile,
            consentedCrops = consentedCrops,
            consentedActivities = consentedActivities
        )
        val citations = retrieved.map { it.sourceCitation }.distinct()

        if (SupabaseConfig.isConfigured()) {
            val body = JSONObject().apply {
                put("question", question)
                put("language", profile.language.code)
                put("profileContext", JSONObject().apply {
                    put("country", profile.country)
                    put("county", profile.region)
                    put("townLocation", profile.townLocation)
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
                        put("crops", JSONArray(consentedCrops.map { "${it.cropName} (${it.variety}, ${it.growthStage})" }))
                        put("pendingTasks", consentedActivities.count { !it.isCompleted })
                    })
                }
                put("retrievedSources", JSONArray(retrieved.map {
                    JSONObject().put("title", it.title).put("source", it.sourceCitation).put("summary", it.summary)
                }))
            }
            val remote = supabase.invokeEdgeFunction(
                functionName = "agricultural-assistant",
                body = body,
                accessToken = profile.supabaseAccessToken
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

        delay(300)
        val isSw = profile.language == AppLanguage.SWAHILI
        val q = question.lowercase()
        val hasSoilInfo = profile.soilType != "Unknown"

        val groundedDetails = retrieved.joinToString("\n\n") { chunk ->
            if (isSw) {
                "• ${chunk.title} [${chunk.sourceCitation}]:\n  Hatua/Maelezo: ${chunk.summary}\n  Kwa Nini Ni Muhimu: ${chunk.whyItMatters}"
            } else {
                "• ${chunk.title} [${chunk.sourceCitation}]:\n  Guidance: ${chunk.summary}\n  Why It Works: ${chunk.whyItMatters}"
            }
        }

        val practicalExample = if (isSw) {
            "\n\nMfano Halisi (${profile.townLocation}, ${profile.region}):\nKwenye shamba la ekari ${profile.farmSizeAcres} lenye bajeti ya KES ${"%,.0f".format(profile.farmingBudgetKes)}, anza kwa kitalu kidogo au robo ekari, rekodi gharama zote, na tumia matandazo kuhifadhi unyevu wa udongo (${profile.soilType})."
        } else {
            "\n\nPractical Example (${profile.townLocation}, ${profile.region}):\nOn a ${profile.farmSizeAcres}-acre farm with a KES ${"%,.0f".format(profile.farmingBudgetKes)} budget, test practices on a 0.25-acre block first, mulch rows to protect ${profile.soilType} moisture, and log every input receipt."
        }

        val precautionsAndMistakes = if (isSw) {
            "\n\nMakosa ya Kuepuka & Tahadhari:\n• Usipande bila kupima udongo au kuthibitisha msimu wa mvua.\n• Usichanganye dawa za kemikali bila ushauri wa afisa ugani au kusoma lebo rasmi."
        } else {
            "\n\nPrecautions & Common Mistakes:\n• Avoid planting without verifying drainage, spacing, and rainfall onset.\n• Never guess chemical/veterinary dosages; follow approved labels and consult an extension officer."
        }

        val nextLessonsAndFollowUp = if (!hasSoilInfo || "which crop" in q || "grow" in q || "pendekeza" in q || "maize" in q || "tomato" in q) {
            if (isSw) {
                "\n\nSomo Linalofuata: Tazama Chuo cha Kilimo — 'Utunzaji wa Udongo' na 'Kuzuia Wadudu (IPM)'.\nMaswali ya Ufafanuzi:\n1. Je, unatumia umwagiliaji wa matone au unategemea mvua pekee?\n2. Lengo lako kuu ni chakula cha nyumbani au soko la jumla?"
            } else {
                "\n\nRecommended Next Lessons: Open Farm Learning — 'Soil Health & pH Testing' and 'Integrated Pest Management'.\nFollow-Up Questions:\n1. Are you planting under rainfed conditions or drip/tank irrigation?\n2. Is your target buyer a local market, processor, or household food supply?"
            }
        } else ""

        val header = if (isSw) {
            "[Mwalimu wa Kilimo — Hali ya Mfano Iliyothibitishwa na Vyanzo | ${profile.region}, ${profile.country}]"
        } else {
            "[Interactive Farming Teacher — Source-Grounded Preview | ${profile.region}, ${profile.country}]"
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
        recentActivities: String
    ): DiseaseAnalysisResult {
        if (SupabaseConfig.isConfigured()) {
            val body = JSONObject().apply {
                put("cropName", cropName)
                put("symptomNotes", symptomNotes)
                put("symptomStarted", symptomStarted)
                put("wateringInfo", wateringInfo)
                put("recentActivities", recentActivities)
                put("language", profile.language.code)
                if (!imageBase64.isNullOrBlank()) {
                    put("imageBase64", imageBase64)
                    put("mimeType", "image/jpeg")
                }
            }
            val remote = supabase.invokeEdgeFunction(
                functionName = "crop-image-analysis",
                body = body,
                accessToken = profile.supabaseAccessToken
            )
            if (remote.isSuccess) {
                val json = remote.getOrThrow()
                return DiseaseAnalysisResult(
                    cropIdentification = json.optString("cropIdentification", cropName.ifBlank { "Crop sample" }),
                    possibleIssue = json.optString("possibleIssue", "Visual Plant Inspection"),
                    confidenceLabel = json.optString("confidenceLabel", "Gemini Vision via Supabase (Uncertain — Not a Lab Diagnosis)"),
                    uncertaintyLevel = json.optString("uncertaintyLevel", "Moderate Uncertainty — Confirm Locally"),
                    visibleSymptoms = json.optString("visibleSymptoms", symptomNotes),
                    alternativeExplanations = json.optJSONArray("alternativeExplanations")?.toStringList().orEmpty(),
                    clarifyingQuestions = json.optJSONArray("clarifyingQuestions")?.toStringList().orEmpty(),
                    safeNextSteps = json.optJSONArray("safeNextSteps")?.toStringList().orEmpty(),
                    whenToContactExpert = json.optString("whenToContactExpert", "Consult a local extension officer."),
                    isPlaceholder = false
                )
            }
        }

        delay(350)
        val notes = symptomNotes.lowercase()
        val isSw = profile.language == AppLanguage.SWAHILI
        val cropLabel = cropName.ifBlank { if (isSw) "Mmea wako" else "Unspecified Crop" }
        val contextSummary = listOfNotNull(
            symptomStarted.takeIf { it.isNotBlank() }?.let { "Started: $it" },
            wateringInfo.takeIf { it.isNotBlank() }?.let { "Watering: $it" },
            recentActivities.takeIf { it.isNotBlank() }?.let { "Recent work: $it" }
        ).joinToString(" • ")

        return when {
            "yellow" in notes || "njano" in notes -> DiseaseAnalysisResult(
                cropIdentification = cropLabel,
                possibleIssue = if (isSw) "Uwezekano wa Upungufu wa Virutubisho au Msongo wa Maji" else "Possible Nutrient Deficiency or Root Moisture Stress",
                confidenceLabel = if (isSw) "Mfano wa Ukaguzi wa Awali (Si Uthibitisho wa Maabara)" else "Sample Preliminary Assessment (Not a Lab Diagnosis)",
                uncertaintyLevel = if (isSw) "Kutokuwa na Uhakika wa Juu — Picha pekee haitoshi" else "High Uncertainty — Visual clues require root & soil check",
                visibleSymptoms = (if (isSw) "Majani kubadilika kuwa njano (chlorosis)." else "Leaf yellowing (chlorosis).") +
                    if (contextSummary.isNotBlank()) " Context: $contextSummary" else "",
                alternativeExplanations = listOf(
                    "Nitrogen or magnesium deficiency in leached topsoil",
                    "Excess soil water / root rot reducing oxygen uptake",
                    "Sap-sucking pests (aphids/whiteflies) transmitting viral stress"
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
                whenToContactExpert = "Refer to an agricultural extension officer in ${profile.region} before buying fertilizers or sprays.",
                isPlaceholder = true
            )

            "spot" in notes || "blight" in notes || "doa" in notes || "ukungu" in notes -> DiseaseAnalysisResult(
                cropIdentification = cropLabel,
                possibleIssue = if (isSw) "Uwezekano wa Madoa ya Majani / Ukungu (Blight)" else "Possible Fungal or Bacterial Leaf Spot / Blight",
                confidenceLabel = if (isSw) "Mfano wa Ukaguzi wa Awali (Si Uthibitisho wa Maabara)" else "Sample Preliminary Assessment (Not a Lab Diagnosis)",
                uncertaintyLevel = if (isSw) "Kutokuwa na Uhakika wa Wastani — Uthibitisho wa Maabara Unahitajika" else "Moderate Uncertainty — Fungal vs. bacterial causes look similar",
                visibleSymptoms = (if (isSw) "Madoa ya kahawia au meusi kwenye majani." else "Necrotic brown/dark lesions on foliage.") +
                    if (contextSummary.isNotBlank()) " Context: $contextSummary" else "",
                alternativeExplanations = listOf(
                    "Early or Late Blight triggered by prolonged leaf wetness",
                    "Bacterial speck/spot spread by rain splash or contaminated tools",
                    "Foliar burn from midday spraying or fertilizer contact"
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
                whenToContactExpert = "If lesions expand rapidly across plants within 48 hours, submit a referral to a certified agronomist.",
                isPlaceholder = true
            )

            else -> DiseaseAnalysisResult(
                cropIdentification = cropLabel,
                possibleIssue = if (isSw) "Ukaguzi wa Awali wa Picha — $cropLabel" else "Preliminary Visual Assessment — $cropLabel",
                confidenceLabel = if (isSw) "Hali ya Mfano (Si Uthibitisho wa Maabara)" else "Sample Preview (Configure Supabase for Live Gemini Vision)",
                uncertaintyLevel = "High Uncertainty — Photo requires field context",
                visibleSymptoms = (symptomNotes.ifBlank { "Photo attached without detailed symptom notes." }) +
                    if (contextSummary.isNotBlank()) " | $contextSummary" else "",
                alternativeExplanations = listOf(
                    "Abiotic environmental stress (heat, frost, wind, moisture swing)",
                    "Early pest feeding on leaf undersides or stem collars",
                    "Soil nutrient imbalance or root-zone pathogen"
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
                whenToContactExpert = "Contact your county agricultural extension officer in ${profile.region} for lab or field verification.",
                isPlaceholder = true
            )
        }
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
