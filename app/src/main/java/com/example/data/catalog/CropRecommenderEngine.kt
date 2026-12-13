package com.example.data.catalog

data class RecommendationInput(
    val country: String = "Kenya",
    val county: String = "Nakuru",
    val locationNote: String = "",
    val landSizeAcres: Double = 1.0,
    val soilType: String = "Red Volcanic Loam",
    val waterAvailability: String = "Seasonal Rain + Tank",
    val budgetKes: Double = 50_000.0,
    val preferredCrops: String = "",
    val experienceLevel: String = "Intermediate",
    val intendedMarket: String = "Wholesale / Co-op"
)

data class CropRecommendation(
    val crop: CropGuide,
    val suitabilityScore: Int, // 0..100
    val scoreBreakdown: String,
    val confidenceExplanation: String,
    val whySuitable: String,
    val plantingSeasonConsiderations: String,
    val waterRequirements: String,
    val nutrientManagement: String,
    val harvestingGuidance: String,
    val mainChallenges: String,
    val estimatedStartupCostRange: String,
    val waterIntensity: String, // Low, Moderate, High
    val capitalIntensity: String, // Low, Moderate, High
    val riskLevel: String, // Lower, Moderate, Higher
    val relatedLessonTitle: String
)

object CropRecommenderEngine {

    fun recommend(input: RecommendationInput, limit: Int = 6): List<CropRecommendation> {
        val crops = CropCatalog.allCrops
        val preferredTokens = input.preferredCrops.lowercase().split(",", " ").map { it.trim() }.filter { it.length >= 3 }
        val budgetPerAcre = if (input.landSizeAcres > 0) input.budgetKes / input.landSizeAcres else input.budgetKes

        return crops.map { crop ->
            var score = 55
            val reasons = mutableListOf<String>()
            val caveats = mutableListOf<String>()
            val breakdownParts = mutableListOf("Base 55")

            // Water & rainfall fit
            val needsDripOrSteadyWater = crop.id in setOf("tomatoes", "onions", "cabbages", "kale", "spinach", "capsicum", "rice", "bananas", "passion_fruits")
            val rainfedResilient = crop.id in setOf("maize", "beans", "groundnuts", "mangoes", "wheat")
            when (input.waterAvailability) {
                "Rainfed Only" -> {
                    if (rainfedResilient) {
                        score += 15
                        breakdownParts += "Water +15"
                        reasons += "tolerates well-timed rainfed conditions"
                    } else if (crop.id == "rice") {
                        score -= 30
                        breakdownParts += "Water -30"
                        caveats += "paddy rice requires steady standing water"
                    } else {
                        score -= 12
                        breakdownParts += "Water -12"
                        caveats += "rainfed-only plots face moisture risk without tank/drip backup"
                    }
                }
                "Drip Irrigation", "Borehole / River" -> {
                    if (needsDripOrSteadyWater) {
                        score += 18
                        breakdownParts += "Water +18"
                        reasons += "reliable ${input.waterAvailability.lowercase()} supports steady moisture and off-season harvest"
                    } else {
                        score += 8
                        breakdownParts += "Water +8"
                    }
                }
                else -> {
                    score += 6
                    breakdownParts += "Water +6"
                }
            }

            // Soil fit
            when (input.soilType) {
                "Red Volcanic Loam" -> {
                    if (crop.id in setOf("potatoes", "coffee", "tea", "avocados", "tomatoes", "cabbages", "maize", "beans")) {
                        score += 12
                        breakdownParts += "Soil +12"
                        reasons += "thrives in deep well-drained volcanic loam"
                    }
                }
                "Sandy Loam" -> {
                    if (crop.id in setOf("groundnuts", "watermelons", "onions", "carrots", "mangoes")) {
                        score += 14
                        breakdownParts += "Soil +14"
                        reasons += "friable sandy loam allows clean root/pod and bulb expansion"
                    }
                }
                "Clay" -> {
                    if (crop.id == "rice") {
                        score += 20
                        breakdownParts += "Soil +20"
                        reasons += "clay retains standing paddy water effectively"
                    } else if (crop.id in setOf("avocados", "carrots", "potatoes")) {
                        score -= 18
                        breakdownParts += "Soil -18"
                        caveats += "heavy clay increases root rot or forked-root risk"
                    }
                }
                "Black Cotton" -> {
                    if (crop.id in setOf("maize", "beans", "wheat", "rice")) {
                        score += 8
                        breakdownParts += "Soil +8"
                        reasons += "manageable on cambered beds/ridges in black cotton soil"
                    } else if (crop.id in setOf("potatoes", "carrots", "onions")) {
                        score -= 14
                        breakdownParts += "Soil -14"
                        caveats += "poor drainage in black cotton soil risks tuber/bulb rot"
                    }
                }
                "Unknown" -> caveats += "soil type is unknown — a lab soil test is strongly advised before planting"
            }

            // Budget & land size fit
            val approxMinCostPerAcre = when (crop.id) {
                "beans", "groundnuts" -> 20_000.0
                "maize", "wheat", "spinach", "kale" -> 30_000.0
                "carrots", "watermelons", "cabbages", "mangoes", "rice" -> 50_000.0
                else -> 80_000.0
            }
            if (budgetPerAcre >= approxMinCostPerAcre) {
                score += 10
                breakdownParts += "Budget +10"
                reasons += "budget (~KES ${"%,.0f".format(budgetPerAcre)}/acre) covers core startup inputs"
            } else {
                score -= 12
                breakdownParts += "Budget -12"
                caveats += "full-acre cost exceeds current budget; start on a smaller 0.25–0.5 acre block"
            }

            // Experience & Market fit
            if (input.experienceLevel == "Beginner" && crop.id in setOf("beans", "kale", "spinach", "maize")) {
                score += 8
                breakdownParts += "Experience +8"
                reasons += "forgiving management curve for beginners"
            } else if (input.experienceLevel == "Beginner" && crop.id in setOf("tomatoes", "capsicum", "passion_fruits")) {
                score -= 6
                breakdownParts += "Experience -6"
                caveats += "requires disciplined pest scouting and trellising"
            }

            if (input.intendedMarket == "Export / Processor" && crop.id in setOf("avocados", "coffee", "tea", "passion_fruits", "potatoes", "capsicum")) {
                score += 10
                breakdownParts += "Market +10"
                reasons += "strong fit for structured export or processor off-takers"
            } else if (input.intendedMarket == "Household Food" && crop.id in setOf("maize", "beans", "kale", "spinach", "bananas")) {
                score += 10
                breakdownParts += "Market +10"
                reasons += "directly supports household nutrition"
            }

            // Preferred crop boost
            if (preferredTokens.any { it in crop.name.lowercase() || it in crop.swahiliName.lowercase() }) {
                score += 10
                breakdownParts += "Interest +10"
                reasons += "matches your preferred crop interest"
            }

            // Region / county altitude fit
            val highlandCounties = setOf("nakuru", "eldoret", "nyeri", "meru", "kigali")
            val warmCounties = setOf("mombasa", "kisumu", "machakos", "kampala", "arusha")
            val countyLower = input.county.lowercase()
            if (countyLower in highlandCounties && crop.id in setOf("potatoes", "wheat", "tea", "coffee", "cabbages", "avocados", "spinach")) {
                score += 8
                breakdownParts += "Climate +8"
                reasons += "well suited to ${input.county}'s cool highland climate"
            } else if (countyLower in warmCounties && crop.id in setOf("mangoes", "watermelons", "groundnuts", "rice", "bananas")) {
                score += 8
                breakdownParts += "Climate +8"
                reasons += "well suited to ${input.county}'s warmer temperatures"
            }

            val finalScore = score.coerceIn(25, 97)
            val confidenceNote = buildString {
                append(if (input.soilType == "Unknown") "Moderate Confidence: " else "Good Decision Support: ")
                if (reasons.isNotEmpty()) append(reasons.joinToString("; ") + ". ")
                if (caveats.isNotEmpty()) append("Watchouts: " + caveats.joinToString("; ") + ".")
            }

            val relatedLesson = AcademyCatalog.allLessons.firstOrNull {
                crop.category.lowercase() in it.trackName.lowercase() || crop.name.lowercase() in it.title.lowercase()
            }?.title ?: "Beginner Farming & Crop Rotation"

            CropRecommendation(
                crop = crop,
                suitabilityScore = finalScore,
                scoreBreakdown = breakdownParts.joinToString(" | ") + " = $finalScore/100",
                confidenceExplanation = confidenceNote,
                whySuitable = "Selected for ${input.county}, ${input.country}" +
                    (if (input.locationNote.isNotBlank()) " (${input.locationNote})" else "") +
                    " • ${input.landSizeAcres} ac, ${input.waterAvailability}. ${crop.climateConditions}",
                plantingSeasonConsiderations = "In ${input.country}, align rainfed sowing with onset of reliable rains (e.g., Long Rains Mar–May or Short Rains Oct–Dec in bimodal zones), or stagger irrigated blocks for peak off-season prices.",
                waterRequirements = crop.waterManagement,
                nutrientManagement = crop.nutrientManagement,
                harvestingGuidance = crop.harvestingGuidance,
                mainChallenges = crop.commonPestsAndDiseases.joinToString(", ") + ". " + (crop.commonMistakes.firstOrNull() ?: ""),
                estimatedStartupCostRange = "${crop.estimatedCostPerAcreKes} (Assumes: ${crop.costAssumptions})",
                waterIntensity = if (needsDripOrSteadyWater) "High" else if (rainfedResilient) "Low–Mod" else "Moderate",
                capitalIntensity = if (approxMinCostPerAcre >= 75_000) "High" else if (approxMinCostPerAcre >= 45_000) "Moderate" else "Low",
                riskLevel = if (crop.id in setOf("tomatoes", "potatoes", "capsicum", "watermelons")) "Higher (Perishable / Pest-sensitive)" else "Moderate",
                relatedLessonTitle = relatedLesson
            )
        }.sortedByDescending { it.suitabilityScore }.take(limit.coerceIn(1, crops.size))
    }
}
