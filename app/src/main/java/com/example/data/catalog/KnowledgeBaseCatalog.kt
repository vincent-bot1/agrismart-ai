package com.example.data.catalog

data class KnowledgeArticleItem(
    val slug: String,
    val title: String,
    val category: String,
    val description: String,
    val fullLesson: String,
    val language: String,
    val sourceOrganization: String,
    val sourceUrl: String,
    val verificationStatus: String,
    val lastReviewedDate: String,
    val countryRelevance: String = "Global",
    val cropRelevance: String = "General"
)

data class CropVarietyPreset(
    val cropName: String,
    val varietyName: String,
    val typicalDays: Int,
    val notes: String
)

data class LifecycleStageGuidance(
    val stageName: String,
    val windowLabel: String,
    val startDay: Int,
    val endDay: Int,
    val guidance: String
)

object KnowledgeBaseCatalog {
    val categories = listOf(
        "All",
        "Crop Guides",
        "Livestock Guides",
        "Soil Management",
        "Irrigation",
        "Pest Management",
        "Sustainable Farming",
        "Agribusiness",
        "Farm Financial Management",
        "Agricultural Technologies"
    )

    val varietyPresets = listOf(
        CropVarietyPreset("Maize", "H614D (Highland)", 165, "Highland zones >1,500m; 150–180 days."),
        CropVarietyPreset("Maize", "Katumani Composite B (Dryland)", 95, "Semi-arid areas; early maturity 90–100 days."),
        CropVarietyPreset("Maize", "DH04 (Mid-Altitude)", 120, "Mid-altitude transitional zones; 115–130 days."),
        CropVarietyPreset("Beans", "Rosecoco GLP-2", 90, "Medium-high rainfall; 85–95 days."),
        CropVarietyPreset("Beans", "Kat B1 (Drought Tolerant)", 70, "Fast maturity 65–75 days in low-rainfall zones."),
        CropVarietyPreset("Tomatoes", "Rio Grande (Open Field)", 80, "Determinate; 75–85 days to first pick."),
        CropVarietyPreset("Tomatoes", "Tylka F1 (Greenhouse / Staked)", 90, "Indeterminate hybrid; longer harvest window."),
        CropVarietyPreset("Potatoes", "Shangi", 95, "Short dormancy, fast bulking; 90–105 days."),
        CropVarietyPreset("Onions", "Red Creole", 120, "Strong storage life; 110–130 days."),
        CropVarietyPreset("Cabbages", "Gloria F1", 85, "Dense heads; 80–90 days from transplant."),
        CropVarietyPreset("Kale", "Thousand Headed / Collards", 55, "First leaf harvest 50–60 days; continuous pick."),
        CropVarietyPreset("Spinach", "Fordhook Giant", 45, "First cut ~45 days; multi-cut harvests.")
    )

    fun buildLifecycleStages(cropName: String, totalDays: Int): List<LifecycleStageGuidance> {
        val d = totalDays.coerceAtLeast(35)
        val matchedCrop = CropCatalog.allCrops.firstOrNull {
            it.name.equals(cropName, ignoreCase = true) || cropName.lowercase() in it.name.lowercase()
        }
        val germEnd = (d * 0.10).toInt().coerceAtLeast(5)
        val earlyEnd = (d * 0.25).toInt().coerceAtLeast(germEnd + 5)
        val vegEnd = (d * 0.50).toInt().coerceAtLeast(earlyEnd + 7)
        val flowEnd = (d * 0.72).toInt().coerceAtLeast(vegEnd + 7)
        val fruitEnd = (d * 0.92).toInt().coerceAtLeast(flowEnd + 7)

        return listOf(
            LifecycleStageGuidance(
                stageName = "1. Land Preparation",
                windowLabel = "Pre-plant (Day -14 to 0)",
                startDay = -14,
                endDay = 0,
                guidance = matchedCrop?.landPreparation
                    ?: "Clear weeds, incorporate well-decomposed compost/manure 2 weeks before planting, and break hardpans."
            ),
            LifecycleStageGuidance(
                stageName = "2. Planting",
                windowLabel = "Day 0",
                startDay = 0,
                endDay = 1,
                guidance = matchedCrop?.plantingGuide
                    ?: "Use certified seed or disease-free seedlings at recommended row spacing and planting depth."
            ),
            LifecycleStageGuidance(
                stageName = "3. Germination / Establishment",
                windowLabel = "Days 1–$germEnd",
                startDay = 1,
                endDay = germEnd,
                guidance = "Maintain uniform topsoil moisture without waterlogging. Gap-fill missing hills within 7–10 days."
            ),
            LifecycleStageGuidance(
                stageName = "4. Early Growth",
                windowLabel = "Days ${germEnd + 1}–$earlyEnd",
                startDay = germEnd + 1,
                endDay = earlyEnd,
                guidance = "Perform first shallow weeding carefully to avoid root damage and scout for cutworms or aphids."
            ),
            LifecycleStageGuidance(
                stageName = "5. Vegetative Development",
                windowLabel = "Days ${earlyEnd + 1}–$vegEnd",
                startDay = earlyEnd + 1,
                endDay = vegEnd,
                guidance = matchedCrop?.nutrientManagement
                    ?: "Apply side-dress nitrogen or compost tea alongside mulching and second weeding."
            ),
            LifecycleStageGuidance(
                stageName = "6. Flowering / Pollination",
                windowLabel = "Days ${vegEnd + 1}–$flowEnd",
                startDay = vegEnd + 1,
                endDay = flowEnd,
                guidance = "Critical water-sensitive phase. Keep root-zone moisture steady; avoid midday overhead sprays that harm pollinators."
            ),
            LifecycleStageGuidance(
                stageName = "7. Fruit / Grain / Bulb Development",
                windowLabel = "Days ${flowEnd + 1}–$fruitEnd",
                startDay = flowEnd + 1,
                endDay = fruitEnd,
                guidance = "Support heavy fruiting branches if staked, maintain potassium/calcium balance, and watch for late pests."
            ),
            LifecycleStageGuidance(
                stageName = "8. Harvesting",
                windowLabel = "Days ${fruitEnd + 1}–$d",
                startDay = fruitEnd + 1,
                endDay = d,
                guidance = matchedCrop?.harvestingGuidance
                    ?: "Harvest at proper physiological maturity during cool morning hours using clean crates."
            ),
            LifecycleStageGuidance(
                stageName = "9. Post-Harvest Storage",
                windowLabel = "Post Day $d",
                startDay = d,
                endDay = d + 30,
                guidance = matchedCrop?.storageGuidance
                    ?: "Sort, grade, dry grains to safe moisture (≤13%), or cool perishables in shaded ventilated storage."
            )
        )
    }

    val articles = listOf(
        KnowledgeArticleItem(
            slug = "kalro-soil-sampling-ph",
            title = "Soil Sampling, pH Testing & Liming Fundamentals",
            category = "Soil Management",
            description = "How to take representative 0–20 cm soil samples and correct acidic soils before planting.",
            fullLesson = "Walk your plot in a zig-zag pattern taking 10–15 cores at 0–20 cm depth, mix thoroughly in a clean bucket, and submit a 500 g composite sample to a certified soil lab. Why this matters: when soil pH drops below 5.3, phosphorus binds with aluminium/iron and becomes unavailable to roots even if DAP is applied. Applying agricultural lime 3–4 weeks before planting restores nutrient uptake.",
            language = "en",
            sourceOrganization = "KALRO Soil Fertility & Crop Nutrition Program",
            sourceUrl = "https://www.kalro.org",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Global, Kenya, Uganda, Tanzania, Ethiopia, Brazil",
            cropRelevance = "Maize, Beans, Potatoes, Coffee, Tea, Wheat"
        ),
        KnowledgeArticleItem(
            slug = "fao-drip-water-efficiency",
            title = "Gravity-Fed Drip Irrigation & Mulching Efficiency",
            category = "Irrigation",
            description = "Using low-head drip kits with organic mulch to cut water loss by up to 50%.",
            fullLesson = "Elevate a 500–2,000 L tank 1.5–2 m above the bed, install a 120-mesh screen filter, and flush drip lines weekly to avoid emitter clogging. Why this matters: applying water directly to the root zone early in the morning keeps leaves dry (reducing fungal blight spread) and minimizes evaporation compared to overhead watering.",
            language = "en",
            sourceOrganization = "FAO Water & Smallholder Irrigation Guidelines",
            sourceUrl = "https://www.fao.org",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Global, Kenya, India, United States, Spain, South Africa",
            cropRelevance = "Tomatoes, Onions, Capsicum, Kale, Spinach, Watermelons"
        ),
        KnowledgeArticleItem(
            slug = "fao-ipm-scouting",
            title = "Integrated Pest Management (IPM) & Safe Threshold Scouting",
            category = "Pest Management",
            description = "Combining resistant varieties, crop rotation, traps, and selective controls.",
            fullLesson = "Inspect 10–20 plants diagonally across each block twice weekly, checking leaf undersides for whiteflies, aphids, mites, and early blight spots. Use yellow sticky traps, pheromone lures (e.g., for Tuta absoluta), and 3-year non-host rotations. Never spray calendar cocktails; follow approved product labels and pre-harvest intervals (PHI) if intervention is required.",
            language = "en",
            sourceOrganization = "FAO Farmer Field School IPM Manual",
            sourceUrl = "https://www.fao.org",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Global",
            cropRelevance = "Tomatoes, Potatoes, Cabbages, Maize, Beans, Capsicum"
        ),
        KnowledgeArticleItem(
            slug = "egerton-conservation-ag",
            title = "Conservation Agriculture, Cover Crops & Composting",
            category = "Sustainable Farming",
            description = "Building organic matter with Lablab/Mucuna cover crops and zero-burn residue management.",
            fullLesson = "Avoid burning maize stover. Instead, retain crop residues as mulch or compost with farmyard manure for 8–10 weeks until thermophilic heating destroys weed seeds. Rotating cereals with nitrogen-fixing legumes (beans, desmodium, lablab) builds soil carbon, improves water infiltration, and suppresses Striga weed.",
            language = "en",
            sourceOrganization = "Egerton University & Kenya Ministry of Agriculture",
            sourceUrl = "https://www.egerton.ac.ke",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Kenya, Uganda, Tanzania, Rwanda, Nigeria, Ghana, Brazil",
            cropRelevance = "Maize, Beans, Groundnuts, Wheat"
        ),
        KnowledgeArticleItem(
            slug = "kalro-maize-hermetic-storage",
            title = "Aflatoxin Prevention & Hermetic Grain Storage",
            category = "Crop Guides",
            description = "Harvesting at physiological maturity and drying grain to ≤13% moisture.",
            fullLesson = "Never pile freshly harvested maize on bare wet soil. Dry cobs/grain on clean raised tarpaulins or cribs until kernels crack cleanly at ≤13% moisture, then store in triple-layer hermetic bags off the floor on wooden pallets. Oxygen depletion inside sealed bags suffocates grain weevils without synthetic storage dust.",
            language = "en",
            sourceOrganization = "KALRO Post-Harvest Extension Brief",
            sourceUrl = "https://www.kalro.org",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Global, Kenya, Uganda, Nigeria, India, United States",
            cropRelevance = "Maize, Beans, Groundnuts, Rice, Wheat"
        ),
        KnowledgeArticleItem(
            slug = "dvs-livestock-biosecurity",
            title = "Dairy & Poultry Biosecurity, Housing & Clean Milking",
            category = "Livestock Guides",
            description = "Preventing Newcastle, Coccidiosis, and Mastitis through hygiene and quarantine.",
            fullLesson = "Quarantine new birds or cattle for 14–21 days before mixing. Keep poultry litter dry and provide clean footbaths at coop entrances. For dairy cows, wash and dry teats with individual clean towels before milking, dip teats after milking, and maintain year-round silage/hay reserves.",
            language = "en",
            sourceOrganization = "Kenya Directorate of Veterinary Services / FAO",
            sourceUrl = "https://kilimo.go.ke",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Global, Kenya, Uganda, United Kingdom, Australia",
            cropRelevance = "Livestock"
        ),
        KnowledgeArticleItem(
            slug = "agribusiness-value-addition",
            title = "Market-Led Planting, Grading & Cooperative Aggregation",
            category = "Agribusiness",
            description = "Planning planting dates for market windows and sorting produce by grade.",
            fullLesson = "Identify buyers before planting rather than searching at harvest peak. Sorting tomatoes, onions, or potatoes into Grade 1 and Grade 2 on the farm prevents buyers from discounting an entire lot to the lowest grade price. Pooling transport with neighbor farmers lowers per-kg freight cost.",
            language = "en",
            sourceOrganization = "JKUAT Agribusiness & Extension Services",
            sourceUrl = "https://www.jkuat.ac.ke",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Global",
            cropRelevance = "Tomatoes, Onions, Potatoes, Avocados, Coffee, Tea"
        ),
        KnowledgeArticleItem(
            slug = "farm-gross-margin-records",
            title = "Gross Margin Budgeting & Break-Even Cash Flow Tracking",
            category = "Farm Financial Management",
            description = "Separating household cash from farm enterprise records to track real profit.",
            fullLesson = "Record every seed, fertilizer, casual labour, and transport receipt by enterprise (e.g., Tomatoes Block A vs. Maize Block B). Calculate break-even price = Total Cost / Total Harvested Units. Keep a 15% contingency buffer for replanting or dry-spell pumping fuel.",
            language = "en",
            sourceOrganization = "Ministry of Agriculture Extension Handbook",
            sourceUrl = "https://kilimo.go.ke",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Global",
            cropRelevance = "General"
        ),
        KnowledgeArticleItem(
            slug = "agtech-solar-sensors",
            title = "Solar Water Pumping, Hermetic Bags & Soil Moisture Kits",
            category = "Agricultural Technologies",
            description = "Practical farm technologies delivering high payback for smallholders.",
            fullLesson = "DC solar submersible/surface pumps paired with an elevated gravity tank remove recurring diesel fuel costs for 0.5–2 acre irrigated horticulture. Simple tensiometers or the hand-feel ball test help avoid over-irrigating sandy or clay soils.",
            language = "en",
            sourceOrganization = "FAO Digital & Climate-Smart Agriculture",
            sourceUrl = "https://www.fao.org",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Global, Kenya, India, Australia, United States, Spain",
            cropRelevance = "Tomatoes, Onions, Capsicum, Bananas, Avocados"
        ),
        KnowledgeArticleItem(
            slug = "kalro-swahili-udongo-maji",
            title = "Utunzaji wa Udongo, Mbolea na Umwagiliaji wa Matone (Kiswahili)",
            category = "Soil Management",
            description = "Mwongozo wa Kiswahili wa kupima udongo, kutumia mboji na kuhifadhi unyevu shambani.",
            fullLesson = "Chukua sampuli za udongo kutoka sehemu 10–15 shambani kwa kina cha sm 20 na upime pH kabla ya kununua mbolea. Tumia mbolea ya samadi iliyoiva pamoja na matandazo (mulching) na umwagiliaji wa matone asubuhi ili kupunguza magonjwa ya majani na kuhifadhi maji.",
            language = "sw",
            sourceOrganization = "KALRO & Huduma za Ugani",
            sourceUrl = "https://www.kalro.org",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "Kenya, Tanzania, Uganda, Rwanda",
            cropRelevance = "Maize, Tomatoes, Beans, Kale, Spinach"
        ),
        KnowledgeArticleItem(
            slug = "global-temperate-frost-cover",
            title = "Spring Soil Warming, Frost Protection & Cover Cropping",
            category = "Sustainable Farming",
            description = "Managing frost dates, legume cover crops, and reduced tillage across temperate regions.",
            fullLesson = "Track 7-day minimum temperatures before transplanting warm-season crops outdoors. Winter cereal rye or crimson clover cover crops protect bare topsoil from winter wind erosion and build organic matter before spring termination.",
            language = "en",
            sourceOrganization = "FAO & International Agronomy Extension Synthesis",
            sourceUrl = "https://www.fao.org",
            verificationStatus = "Reference Cited — Pending Local Review",
            lastReviewedDate = "2026-01-15",
            countryRelevance = "United States, Canada, United Kingdom, France, Germany, Spain",
            cropRelevance = "Wheat, Potatoes, Cabbages, Onions, Carrots"
        )
    )
}
