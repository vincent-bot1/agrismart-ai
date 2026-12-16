package com.example.data.catalog

import kotlin.math.roundToInt

enum class LandUnit(val label: String, val shortCode: String) {
    ACRES("Acres", "ac"),
    HECTARES("Hectares", "ha"),
    SQUARE_METRES("Square metres", "m²");

    fun toAcres(value: Double): Double = when (this) {
        ACRES -> value
        HECTARES -> value * 2.47105
        SQUARE_METRES -> value / 4046.8564
    }

    fun fromAcres(acres: Double): Double = when (this) {
        ACRES -> acres
        HECTARES -> acres / 2.47105
        SQUARE_METRES -> acres * 4046.8564
    }

    companion object {
        fun fromLabel(label: String?): LandUnit =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: ACRES
    }
}

object FarmManagementCatalog {
    val EXPENSE_CATEGORIES_16 = listOf(
        "Seeds",
        "Seedlings",
        "Fertilizer",
        "Soil improvement",
        "Irrigation",
        "Water",
        "Labour",
        "Machinery",
        "Equipment maintenance",
        "Animal feed",
        "Veterinary services",
        "Transport",
        "Packaging",
        "Storage",
        "Land preparation",
        "Other expenses"
    )

    val SALE_CATEGORIES = listOf(
        "Crop Sale",
        "Livestock Sale",
        "Milk Sale",
        "Egg Sale",
        "Other Farm Income"
    )

    val ASSET_CATEGORIES = listOf(
        "Tools",
        "Machinery",
        "Irrigation Equipment",
        "Storage Facilities",
        "Vehicles",
        "Livestock Equipment",
        "Other Farm Assets"
    )

    val IRRIGATION_METHODS = listOf(
        "Drip",
        "Sprinkler",
        "Surface",
        "Manual",
        "Rainfed"
    )

    val TERRAIN_OPTIONS = listOf(
        "Flat Valley",
        "Gentle Slope",
        "Steep / Terraced",
        "Highland Plateau",
        "Riverine Margin"
    )

    val TASK_STATUSES = listOf(
        "Pending",
        "In Progress",
        "Completed",
        "Postponed",
        "Cancelled"
    )

    val TASK_PRIORITIES = listOf(
        "Low",
        "Medium",
        "High",
        "Urgent"
    )

    const val CURRENCY_RATE_NOTE = "Reference conversion rates vs KES (snapshot 2026-03-01). Verify local bank/forex rates before commercial contracts."

    data class RotationAdvice(
        val currentFamily: String,
        val recommendedNextCrops: List<String>,
        val rationale: String,
        val regionalCaveat: String
    )

    private fun cropFamilyOf(crop: String): String {
        val c = crop.lowercase()
        return when {
            listOf("maize", "wheat", "rice", "sorghum", "millet", "barley").any { it in c } -> "Cereal / Grass"
            listOf("bean", "pea", "groundnut", "soya", "soy", "lentil", "cowpea", "lucerne").any { it in c } -> "Legume"
            listOf("tomato", "potato", "capsicum", "pepper", "eggplant", "aubergine").any { it in c } -> "Solanaceae"
            listOf("cabbage", "kale", "sukuma", "broccoli", "cauliflower", "spinach").any { it in c } -> "Leafy / Brassica"
            listOf("onion", "carrot", "garlic", "beet").any { it in c } -> "Root / Bulb"
            listOf("coffee", "tea", "avocado", "banana", "mango").any { it in c } -> "Perennial"
            else -> "Mixed Annual"
        }
    }

    fun suggestCropRotation(
        currentCrop: String,
        previousCrop: String,
        soilType: String,
        climateOrWater: String,
        regionCountry: String
    ): RotationAdvice {
        val currentFam = cropFamilyOf(currentCrop)
        val prevFam = if (previousCrop.isNotBlank()) cropFamilyOf(previousCrop) else ""
        val droughtProne = "rainfed" in climateOrWater.lowercase() || "dry" in climateOrWater.lowercase()

        val nextList = when (currentFam) {
            "Cereal / Grass" -> if (droughtProne) {
                listOf("Cowpeas / Green Grams (Legume)", "Dry Beans (Legume)", "Onions (Bulb, shallow root)")
            } else {
                listOf("Dry Beans (Nitrogen-fixing Legume)", "Irish Potatoes / Carrots (Root)", "Cabbages / Kale (Brassica)")
            }
            "Legume" -> listOf("Maize or Sorghum (Heavy-feeding Cereal)", "Cabbages / Kale (Leafy)", "Tomatoes / Capsicum (with 3-yr Solanaceae check)")
            "Solanaceae" -> listOf("Maize or Wheat (breaks Bacterial Wilt & Blight)", "Dry Beans (Legume)", "Onions / Carrots (non-host root/bulb)")
            "Leafy / Brassica" -> listOf("Beans / Garden Peas (Legume)", "Onions / Carrots (Root)", "Maize (Cereal)")
            "Root / Bulb" -> listOf("Beans / Legumes (Restores topsoil structure)", "Kale / Spinach (Leafy)", "Maize / Wheat (Cereal)")
            "Perennial" -> listOf("Intercrop: Desmodium / Clover Cover Crop", "Short-cycle Bush Beans in alley rows")
            else -> listOf("Legume Cover Crop / Dry Beans", "Cereal Grain", "Root or Bulb Crop")
        }.filterNot { prevFam.isNotBlank() && prevFam == cropFamilyOf(it) && it.contains(previousCrop, ignoreCase = true) }

        val rationale = buildString {
            append("$currentCrop belongs to $currentFam. ")
            if (prevFam == currentFam && prevFam.isNotBlank()) {
                append("Consecutive $currentFam plantings increase soil-borne pest and nutrient depletion risk—switch crop family next cycle. ")
            }
            append("On $soilType ($climateOrWater), rotating into a different root depth and plant family breaks pest cycles and balances nutrient demand.")
        }

        return RotationAdvice(
            currentFamily = currentFam,
            recommendedNextCrops = nextList.ifEmpty { listOf("Dry Beans / Legume", "Cereal Cover Crop") },
            rationale = rationale,
            regionalCaveat = "Tailored for $regionCountry conditions. Local rainfall onset, altitude, nematodes, and market demand should confirm final crop choice—no single rotation sequence fits all farms."
        )
    }

    data class IrrigationWaterEstimate(
        val estimatedLitersPerApplication: Double,
        val estimatedIntervalDays: Int,
        val grossDailyLitersPerAcre: Double,
        val assumptionsSummary: String,
        val waterSavingTips: List<String>,
        val classificationLabel: String = "Formula Estimate Only — Not a Live Soil Sensor Reading"
    )

    fun estimateIrrigationNeed(
        cropName: String,
        growthStage: String,
        soilType: String,
        plotSizeAcres: Double,
        irrigationMethod: String,
        recentRainfallMm: Double,
        forecastRain7dMm: Double?,
        farmerMoistureObservation: String
    ): IrrigationWaterEstimate {
        val safeAcres = plotSizeAcres.coerceAtLeast(0.05)
        val stageFactor = when {
            "flower" in growthStage.lowercase() || "fruit" in growthStage.lowercase() || "pod" in growthStage.lowercase() -> 1.25
            "seedling" in growthStage.lowercase() || "germin" in growthStage.lowercase() -> 0.70
            "mature" in growthStage.lowercase() || "harvest" in growthStage.lowercase() -> 0.55
            else -> 1.0
        }
        val cropBaseMmPerDay = when {
            listOf("rice").any { it in cropName.lowercase() } -> 7.5
            listOf("tomato", "cabbage", "banana", "avocado", "spinach", "kale").any { it in cropName.lowercase() } -> 5.0
            listOf("maize", "potato", "onion", "coffee").any { it in cropName.lowercase() } -> 4.2
            else -> 3.6
        }
        val soilRetentionDays = when {
            "sandy" in soilType.lowercase() -> 2
            "clay" in soilType.lowercase() || "black cotton" in soilType.lowercase() -> 5
            else -> 3
        }
        val efficiency = when {
            "drip" in irrigationMethod.lowercase() -> 0.90
            "sprinkler" in irrigationMethod.lowercase() -> 0.75
            "manual" in irrigationMethod.lowercase() -> 0.80
            "surface" in irrigationMethod.lowercase() -> 0.60
            else -> 0.75
        }
        val dailyNeedMm = cropBaseMmPerDay * stageFactor
        val netIntervalMm = (dailyNeedMm * soilRetentionDays - recentRainfallMm * 0.65).coerceAtLeast(0.0)
        // 1 mm over 1 acre (4,046.86 m2) = 4,046.86 liters
        val litersTotal = ((netIntervalMm / efficiency) * 4046.86 * safeAcres).roundToInt().toDouble()
        val moistureSkip = "waterlogged" in farmerMoistureObservation.lowercase() || "wet" in farmerMoistureObservation.lowercase()
        val finalLiters = if (moistureSkip) 0.0 else litersTotal
        val intervalDays = if (recentRainfallMm >= 20.0 || (forecastRain7dMm ?: 0.0) >= 35.0) soilRetentionDays + 2 else soilRetentionDays

        val tips = buildList {
            if ("drip" !in irrigationMethod.lowercase()) {
                add("Drip lines (~90% efficiency) reduce evaporation vs surface channels (~60%).")
            }
            add("Apply 5–8 cm organic mulch along root zones to reduce topsoil evaporation.")
            add("Irrigate before 09:00 or late afternoon to avoid midday wind/heat loss and overnight leaf wetness.")
            if (moistureSkip) {
                add("Observation notes wet/waterlogged topsoil: pause irrigation and inspect drainage before next cycle.")
            }
        }

        val assumptions = "Assumes ${"%.1f".format(dailyNeedMm)} mm/day crop ET at '$growthStage', ${soilRetentionDays}-day $soilType retention, " +
            "${(efficiency * 100).toInt()}% $irrigationMethod efficiency, and 65% effective rainfall credit on ${"%.1f".format(recentRainfallMm)} mm recent rain" +
            (forecastRain7dMm?.let { " (7-day forecast: ${"%.1f".format(it)} mm)." } ?: ".")

        return IrrigationWaterEstimate(
            estimatedLitersPerApplication = finalLiters,
            estimatedIntervalDays = intervalDays,
            grossDailyLitersPerAcre = (dailyNeedMm / efficiency) * 4046.86,
            assumptionsSummary = assumptions,
            waterSavingTips = tips
        )
    }

    data class SoilEducationalInterpretation(
        val phBandLabel: String,
        val summary: String,
        val missingDataNote: String?,
        val conservationPractices: List<String>,
        val labTestRecommendation: String,
        val safetyDisclaimer: String
    )

    fun interpretSoilRecord(
        soilType: String,
        phValue: Double?,
        organicMatterPct: Double?,
        labTested: Boolean,
        nitrogenLevel: String,
        phosphorusLevel: String,
        potassiumLevel: String
    ): SoilEducationalInterpretation {
        val phBand = when {
            phValue == null -> "pH Not Measured"
            phValue < 5.3 -> "Strongly Acidic (${"%.1f".format(phValue)})"
            phValue < 6.0 -> "Moderately Acidic (${"%.1f".format(phValue)})"
            phValue <= 7.2 -> "Near Neutral / Optimal Range (${"%.1f".format(phValue)})"
            phValue <= 7.8 -> "Slightly Alkaline (${"%.1f".format(phValue)})"
            else -> "Strongly Alkaline (${"%.1f".format(phValue)})"
        }

        val missingFields = buildList {
            if (phValue == null) add("soil pH")
            if (organicMatterPct == null) add("organic matter %")
            if (nitrogenLevel.equals("Not tested", ignoreCase = true)) add("Nitrogen (N)")
            if (phosphorusLevel.equals("Not tested", ignoreCase = true)) add("Phosphorus (P)")
            if (potassiumLevel.equals("Not tested", ignoreCase = true)) add("Potassium (K)")
        }

        val summary = buildString {
            append("Soil type: $soilType. ")
            when {
                phValue == null -> append("No pH value is recorded yet. Visual soil colour and plant leaf symptoms cannot determine pH or nutrient levels reliably. ")
                phValue < 5.5 -> append("Acidic pH can lock up phosphorus and reduce legume nodulation. ")
                phValue in 5.5..7.2 -> append("Recorded pH falls within the general comfort zone for most food and horticultural crops. ")
                else -> append("Elevated pH can reduce iron, zinc, and phosphorus solubility in roots. ")
            }
            if (organicMatterPct != null) {
                append(
                    if (organicMatterPct < 2.0) "Organic matter (${"%.1f".format(organicMatterPct)}%) is low—priority focus on compost, residue retention, and cover crops. "
                    else "Organic matter (${"%.1f".format(organicMatterPct)}%) supports soil aggregation and moisture holding. "
                )
            }
        }

        val practices = listOf(
            "Incorporate well-decomposed compost or cured farmyard manure to build soil organic matter and microbial life.",
            "Maintain surface mulch and leguminous cover crops to cut topsoil erosion and nutrient leaching.",
            "Use contour bunds or grass strips on sloped plots and avoid tilling overly wet soil to prevent compaction."
        )

        val missingNote = if (missingFields.isNotEmpty() || !labTested) {
            val missingTxt = if (missingFields.isEmpty()) "certified lab verification" else missingFields.joinToString(", ")
            "Missing or unverified data ($missingTxt): AI estimates or field observations are NOT equivalent to laboratory soil testing."
        } else null

        return SoilEducationalInterpretation(
            phBandLabel = phBand,
            summary = summary,
            missingDataNote = missingNote,
            conservationPractices = practices,
            labTestRecommendation = "Collect a composite 0–20 cm topsoil sample across 10–15 points per plot and submit to an accredited soil lab before purchasing soil amendments.",
            safetyDisclaimer = "Educational soil health summary only. Never fabricated lab results; AgriSmart AI does not prescribe chemical or fertilizer dosage rates—consult a local agronomist with your lab report."
        )
    }
}
