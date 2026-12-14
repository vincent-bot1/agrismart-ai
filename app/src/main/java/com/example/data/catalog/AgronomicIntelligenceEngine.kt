package com.example.data.catalog

import com.example.data.local.FarmCropEntity
import com.example.data.weather.VerifiedWeatherReport
import kotlin.math.roundToInt

data class PlantingCalendarPlan(
    val cropName: String,
    val variety: String,
    val country: String,
    val region: String,
    val primaryWindow: String,
    val alternativeWindow: String,
    val landPrepGuidance: String,
    val seedPrepGuidance: String,
    val waterManagementGuidance: String,
    val seasonalNotes: String,
    val risksAndUncertainties: String,
    val explanation: String
)

data class RiskAxisScore(
    val axisName: String,
    val score: Int, // 0..100 (higher = higher risk)
    val level: String,
    val reason: String
)

data class AgriculturalRiskReport(
    val cropName: String,
    val overallScore: Int,
    val riskCategory: String,
    val axes: List<RiskAxisScore>,
    val evidence: List<String>,
    val consequences: List<String>,
    val mitigationSteps: List<String>,
    val uncertaintyNote: String
)

data class CropSuitabilityDetail(
    val environmentalFit: String,
    val waterRequirements: String,
    val climateRisks: String,
    val soilLimitations: String,
    val recommendedImprovements: String,
    val alternativeCrops: List<String>,
    val missingDataDisclosure: String,
    val educationalDisclaimer: String
)

data class YieldComparisonSeries(
    val cropName: String,
    val plotName: String,
    val areaAcres: Double,
    val actualRecordedKg: Double?,
    val historicalBenchmarkKg: Double,
    val formulaEstimateLowKg: Double,
    val formulaEstimateHighKg: Double,
    val aiScenarioKg: Double,
    val waterUsageLiters: Double,
    val waterEfficiencyKgPer1000L: Double?,
    val formulaAssumptions: String,
    val dataClassificationNote: String
)

object SmartPlantingCalendarEngine {

    private val northernTemperateCountries = setOf(
        "united states", "canada", "united kingdom", "france", "germany", "spain"
    )
    private val southernTemperateCountries = setOf(
        "brazil", "australia", "south africa"
    )

    fun generate(
        cropName: String,
        variety: String = "Standard",
        country: String = "Kenya",
        region: String = "Nakuru",
        elevationM: Double? = null,
        soilType: String = "Red Volcanic Loam",
        waterAvailability: String = "Seasonal Rain + Tank",
        weatherReport: VerifiedWeatherReport? = null
    ): PlantingCalendarPlan {
        val cLower = country.lowercase()
        val hasIrrigation = waterAvailability.contains("Drip", ignoreCase = true) ||
            waterAvailability.contains("Borehole", ignoreCase = true)
        val matchedCrop = CropCatalog.allCrops.firstOrNull {
            it.name.equals(cropName, ignoreCase = true) || cropName.lowercase() in it.name.lowercase()
        }

        val minForecastTemp = weatherReport?.weeklyForecast?.minOfOrNull { it.minTempC }
        val maxForecastTemp = weatherReport?.weeklyForecast?.maxOfOrNull { it.maxTempC }
        val rain7d = weatherReport?.weeklyForecast?.sumOf { it.rainfallMm }

        val (basePrimary, baseAlt) = when {
            cLower in northernTemperateCountries ->
                "Spring Warm-Up (March – May after last killing frost)" to
                    "Late-Summer / Autumn Cycle (August – September for cool-season greens & brassicas)"
            "india" in cLower ->
                "Kharif Monsoon Onset (June – July as rains stabilize)" to
                    "Rabi Cool Irrigated Season (October – November)"
            cLower in southernTemperateCountries ->
                "Southern Spring Planting (September – November)" to
                    "Safrinha / Late-Summer Window (February – March with moisture conservation)"
            else ->
                "Main / Long Rains Onset (March – May once 20+ mm topsoil moisture holds)" to
                    "Short Rains / Off-Season Window (October – December for early-maturing varieties)"
        }

        val primaryWindow = when {
            minForecastTemp != null && minForecastTemp <= 4.0 ->
                "$basePrimary — HOLD outdoors until night lows stay above 6°C (current forecast min ${"%.1f".format(minForecastTemp)}°C)."
            rain7d != null && rain7d >= 80.0 && soilType in setOf("Clay", "Black Cotton") ->
                "$basePrimary — Delay direct sowing by 5–7 days until standing water drains on $soilType ridges."
            else -> basePrimary
        }

        val alternativeWindow = if (hasIrrigation) {
            "Staggered Irrigated Blocks ($waterAvailability allows planting 2–3 weeks ahead of peak market windows)."
        } else {
            baseAlt
        }

        val elevNote = elevationM?.let {
            if (it >= 1700.0) {
                "At ~${it.roundToInt()} m elevation, cooler nights lengthen crop maturity by 10–25 days; prioritize highland-adapted seed."
            } else {
                "At ~${it.roundToInt()} m elevation, warm conditions speed early growth; mulch early to curb evaporation."
            }
        } ?: "Elevation not measured; select seed varieties proven in ${region}, ${country} county extension trials."

        val seasonalNotes = buildString {
            append("$region, $country ($elevNote)")
            if (weatherReport != null) {
                append(" Recent 7-day observed rain: ${"%.1f".format(weatherReport.historicalDays.sumOf { it.rainfallMm })} mm; ")
                append("next 7-day forecast rain: ${"%.1f".format(rain7d ?: 0.0)} mm (${maxForecastTemp?.roundToInt() ?: "--"}°C high).")
            } else {
                append(" Live weather feed is offline; confirm 10 cm topsoil moisture before sowing.")
            }
        }

        return PlantingCalendarPlan(
            cropName = cropName,
            variety = variety.ifBlank { "Standard" },
            country = country,
            region = region,
            primaryWindow = primaryWindow,
            alternativeWindow = alternativeWindow,
            landPrepGuidance = matchedCrop?.landPreparation
                ?: "Clear weeds 2–3 weeks pre-plant, test soil pH (5.8–6.8), and work in well-rotted compost or manure.",
            seedPrepGuidance = "Use certified ${variety.ifBlank { "adapted" }} $cropName seed. " +
                (matchedCrop?.plantingGuide ?: "Check germination rate (85%+) with a 20-seed damp paper test before sowing."),
            waterManagementGuidance = if (hasIrrigation) {
                "With $waterAvailability, apply morning root-zone irrigation paired with 5 cm organic mulch to reduce blight and evaporation."
            } else {
                "Under $waterAvailability, build contour ties or sunken planting basins and sow only after effective rain wets topsoil 12–15 cm."
            },
            seasonalNotes = seasonalNotes,
            risksAndUncertainties = "A 7–14 day forecast cannot guarantee rainfall across an entire 90–160 day crop cycle. " +
                "Stagger planting across two smaller blocks 14 days apart to spread weather and price risk.",
            explanation = "Calendar combines $country/$region seasonal rainfall climatology, ${soilType.lowercase()} drainage, " +
                "$waterAvailability capacity, and ${cropName.lowercase()} crop physiology."
        )
    }
}

object AgronomicRiskEngine {

    fun evaluate(
        cropName: String,
        country: String,
        region: String,
        soilType: String,
        waterAvailability: String,
        farmingSystem: String = "Mixed Smallholder",
        budgetKes: Double = 50_000.0,
        landSizeAcres: Double = 1.0,
        experienceLevel: String = "Intermediate",
        weatherReport: VerifiedWeatherReport? = null
    ): AgriculturalRiskReport {
        val cLower = cropName.lowercase()
        val rain7d = weatherReport?.weeklyForecast?.sumOf { it.rainfallMm }
        val maxTemp = weatherReport?.weeklyForecast?.maxOfOrNull { it.maxTempC }
        val minTemp = weatherReport?.weeklyForecast?.minOfOrNull { it.minTempC }
        val humidity = weatherReport?.humidityPct

        val weatherScore = when {
            weatherReport == null -> 52 // higher uncertainty when live telemetry is unavailable
            (rain7d != null && rain7d < 5.0 && waterAvailability == "Rainfed Only") -> 82
            (rain7d != null && rain7d >= 80.0) || (maxTemp != null && maxTemp >= 35.0) || (minTemp != null && minTemp <= 3.0) -> 76
            weatherReport.hazardIndicators.isNotEmpty() -> 62
            else -> 30
        }

        val unknownSoil = soilType.equals("Unknown", ignoreCase = true)
        val rainfedOnly = waterAvailability.equals("Rainfed Only", ignoreCase = true)
        val soilWaterScore = (
            (if (unknownSoil) 35 else if (soilType in setOf("Clay", "Black Cotton")) 24 else 12) +
                (if (rainfedOnly) 42 else if (waterAvailability.contains("Drip")) 12 else 24)
            ).coerceIn(15, 92)

        val fungalSensitive = cLower in setOf("tomatoes", "potatoes", "onions", "capsicum", "cabbages")
        val pestScore = when {
            fungalSensitive && (humidity ?: 60) >= 78 -> 78
            fungalSensitive -> 60
            else -> 38
        }

        val perishable = cLower in setOf("tomatoes", "spinach", "kale", "cabbages", "watermelons", "capsicum")
        val marketScore = if (perishable) 66 else 40

        val budgetPerAcre = if (landSizeAcres > 0) budgetKes / landSizeAcres else budgetKes
        val managementScore = (
            (if (experienceLevel == "Beginner") 28 else 14) +
                (if (budgetPerAcre < 30_000.0) 34 else 16) +
                (if (farmingSystem.contains("Greenhouse")) 12 else 0)
            ).coerceIn(15, 90)

        val axes = listOf(
            RiskAxisScore(
                axisName = "Weather & Climate",
                score = weatherScore,
                level = riskLevelLabel(weatherScore),
                reason = if (weatherReport != null) {
                    "7d rain ${"%.1f".format(rain7d ?: 0.0)} mm, range ${minTemp?.roundToInt() ?: "--"}–${maxTemp?.roundToInt() ?: "--"}°C"
                } else {
                    "Live weather offline in $region, $country; forecast uncertainty applied."
                }
            ),
            RiskAxisScore(
                axisName = "Soil & Water",
                score = soilWaterScore,
                level = riskLevelLabel(soilWaterScore),
                reason = "$soilType under $waterAvailability"
            ),
            RiskAxisScore(
                axisName = "Pest & Disease",
                score = pestScore,
                level = riskLevelLabel(pestScore),
                reason = if (fungalSensitive) "High canopy/blight sensitivity in $cropName (${humidity ?: "--"}% RH)" else "Standard field scouting needed"
            ),
            RiskAxisScore(
                axisName = "Market Uncertainty",
                score = marketScore,
                level = riskLevelLabel(marketScore),
                reason = if (perishable) "Fast perishability creates harvest-glut price sensitivity" else "Storable produce lowers forced-sale risk"
            ),
            RiskAxisScore(
                axisName = "Management & Capital",
                score = managementScore,
                level = riskLevelLabel(managementScore),
                reason = "$experienceLevel • ~${"%,.0f".format(budgetPerAcre)} KES eqv/acre ($farmingSystem)"
            )
        )

        val overall = (axes.sumOf { it.score } / axes.size.toDouble()).roundToInt()
        val category = when {
            overall >= 70 -> "High Risk"
            overall >= 54 -> "Elevated Risk"
            overall >= 36 -> "Moderate Risk"
            else -> "Lower Risk"
        }

        val evidence = buildList {
            add("Location: $region, $country ($farmingSystem) • Soil: $soilType • Water: $waterAvailability.")
            if (weatherReport != null) {
                add("Observed humidity ${weatherReport.humidityPct}% & 7-day forecast ${"%.1f".format(rain7d ?: 0.0)} mm rain.")
            } else {
                add("No live weather feed available during offline evaluation.")
            }
            add("Budget capacity ~${"%,.0f".format(budgetPerAcre)} KES eqv/acre for $cropName.")
        }

        val consequences = buildList {
            if (soilWaterScore >= 60) add("Dry-spell moisture shock or unbuffered soil acidity may cut stand establishment.")
            if (pestScore >= 60) add("Humid foliage raises fungal blight or insect vector spread if scouting slips.")
            if (marketScore >= 60) add("Uncontracted perishable harvests face spot-market price drops during peak supply.")
            if (isEmpty()) add("Manageable operational variance when routine weeding, water, and record checks stay on schedule.")
        }

        val mitigations = buildList {
            if (unknownSoil) add("Take a 0–20 cm composite soil pH & NPK lab test before buying fertilizer.")
            else add("Apply organic compost and mulch to stabilize $soilType moisture and biology.")
            if (rainfedOnly) add("Start on a 0.25–0.5 acre plot with water-harvesting ridges and keep a backup rainwater tank.")
            else add("Irrigate at soil root level before 9:00 AM to keep foliage dry and cut evaporation.")
            add("Inspect 15 representative plants twice weekly and secure buyer commitments 3 weeks pre-harvest.")
        }

        return AgriculturalRiskReport(
            cropName = cropName,
            overallScore = overall,
            riskCategory = category,
            axes = axes,
            evidence = evidence,
            consequences = consequences,
            mitigationSteps = mitigations,
            uncertaintyNote = "Risk scores depend on local microclimate, unmeasured soil pH/nutrients, " +
                "and volatile post-harvest market prices. Never treat scores as guaranteed loss or yield predictions."
        )
    }

    fun evaluateSuitability(
        rec: CropRecommendation,
        input: RecommendationInput,
        elevationM: Double? = null,
        weatherReport: VerifiedWeatherReport? = null
    ): CropSuitabilityDetail {
        val soilLimitations = when (input.soilType) {
            "Unknown" -> "Soil pH, texture, and organic carbon have not been tested; nutrient lock-up (e.g., low pH < 5.3) could restrict ${rec.crop.name}."
            "Clay", "Black Cotton" -> "Slow drainage during intense storms increases root-rot or tuber-deformity risk unless planted on raised beds/ridges."
            "Sandy Loam" -> "Fast drainage and low water-holding capacity leach nitrogen quickly; split applications and mulch are essential."
            else -> "${input.soilType} offers good physical structure, though localized pH and phosphorus testing still improves ROI."
        }

        val improvements = buildList {
            if (input.soilType == "Unknown") add("Submit a 500 g composite soil sample (0–20 cm depth) for pH & nutrient testing.")
            if (input.soilType in setOf("Clay", "Black Cotton")) add("Form 20–30 cm raised beds or cambered ridges and add coarse organic matter.")
            if (input.waterAvailability == "Rainfed Only") add("Install roof-catchment tank storage or sunken mulched basins before relying on high-value vegetables.")
            add("Rotate ${rec.crop.name} with nitrogen-fixing legumes (beans, lablab, groundnuts) to suppress soil-borne disease.")
        }.joinToString(" ")

        val climateRisks = buildString {
            if (weatherReport != null && weatherReport.hazardIndicators.isNotEmpty()) {
                append(weatherReport.hazardIndicators.joinToString("; ") { it.title })
            } else {
                append("Mid-season dry spells, erratic rainfall onset, or unexpected frost/heat waves can alter ${rec.crop.name} establishment.")
            }
            elevationM?.let { append(" Elevation (~${it.roundToInt()} m) affects night temperatures and maturity days.") }
        }

        val alternatives = CropCatalog.allCrops
            .filter { it.id != rec.crop.id && (it.id in setOf("beans", "kale", "onions", "maize", "groundnuts", "carrots")) }
            .take(3)
            .map { "${it.name} (${it.maturityDays})" }

        val missingItems = buildList {
            if (input.soilType == "Unknown") add("Lab soil test (pH & NPK)")
            if (elevationM == null) add("Exact plot elevation")
            if (weatherReport == null) add("Live meteorological telemetry")
        }
        val missingDisclosure = if (missingItems.isEmpty()) {
            "All primary profile inputs and live weather context were available; field-level soil pH lab results remain recommended."
        } else {
            "Missing or unmeasured data: ${missingItems.joinToString(", ")}. Confidence drops until confirmed locally."
        }

        return CropSuitabilityDetail(
            environmentalFit = "Score ${rec.suitabilityScore}/100 for ${input.county}, ${input.country} (${input.soilType}, ${input.waterAvailability}). ${rec.confidenceExplanation}",
            waterRequirements = "${rec.waterRequirements} (Water Intensity: ${rec.waterIntensity}).",
            climateRisks = climateRisks,
            soilLimitations = soilLimitations,
            recommendedImprovements = improvements,
            alternativeCrops = alternatives,
            missingDataDisclosure = missingDisclosure,
            educationalDisclaimer = "Educational decision-support only: suitability scores reflect transparent agronomic heuristics and do not guarantee germination, yield, or market profit."
        )
    }

    private fun riskLevelLabel(score: Int): String = when {
        score >= 70 -> "High"
        score >= 45 -> "Moderate"
        else -> "Low"
    }
}

object YieldComparisonEngine {

    fun buildForCrop(crop: FarmCropEntity): YieldComparisonSeries {
        val c = crop.cropName.lowercase()
        val (baseLowPerAc, baseHighPerAc) = when {
            "tomato" in c || "nyanya" in c -> 6000.0 to 12000.0
            "potato" in c || "viazi" in c -> 4500.0 to 9000.0
            "onion" in c || "kitunguu" in c -> 5000.0 to 10000.0
            "cabbage" in c -> 7000.0 to 14000.0
            "wheat" in c -> 1000.0 to 2100.0
            "rice" in c -> 1400.0 to 2800.0
            "bean" in c || "maharagwe" in c -> 450.0 to 850.0
            "maize" in c || "mahindi" in c -> 1100.0 to 2200.0
            else -> 900.0 to 2200.0
        }
        val acres = crop.areaAcres.coerceAtLeast(0.05)
        val historicalMid = ((baseLowPerAc + baseHighPerAc) / 2.0) * acres

        val irrFactor = when {
            crop.irrigationMethod.contains("Drip", ignoreCase = true) -> 1.15
            crop.irrigationMethod.contains("Overhead", ignoreCase = true) -> 1.02
            crop.irrigationMethod.contains("Furrow", ignoreCase = true) -> 0.95
            else -> 0.85
        }
        val formulaLow = (baseLowPerAc * acres * irrFactor).roundToInt().toDouble()
        val formulaHigh = (baseHighPerAc * acres * irrFactor).roundToInt().toDouble()
        val aiScenario = (historicalMid * irrFactor * 1.08).roundToInt().toDouble()

        val actual = crop.actualYieldKg?.takeIf { it > 0.0 }
        val waterEff = if (actual != null && crop.waterUsageLiters > 0.0) {
            actual / (crop.waterUsageLiters / 1000.0)
        } else null

        return YieldComparisonSeries(
            cropName = crop.cropName,
            plotName = crop.plotName,
            areaAcres = acres,
            actualRecordedKg = actual,
            historicalBenchmarkKg = historicalMid.roundToInt().toDouble(),
            formulaEstimateLowKg = formulaLow,
            formulaEstimateHighKg = formulaHigh,
            aiScenarioKg = aiScenario,
            waterUsageLiters = crop.waterUsageLiters,
            waterEfficiencyKgPer1000L = waterEff,
            formulaAssumptions = "Historical avg (${"%,.0f".format((baseLowPerAc + baseHighPerAc) / 2.0)} kg/ac baseline) × $acres ac × ${irrFactor}x (${crop.irrigationMethod}).",
            dataClassificationNote = "Actual Recorded = farmer-entered harvest; Historical Benchmark = extension baseline; Formula Range = transparent math adjustment; AI Scenario = modeled optimal-care illustration (not a forecast guarantee)."
        )
    }
}
