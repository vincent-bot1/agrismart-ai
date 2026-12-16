package com.example.data.catalog

enum class CropHealthCategory(val label: String) {
    FUNGAL("Fungal diseases"),
    BACTERIAL("Bacterial diseases"),
    VIRAL("Viral diseases"),
    INSECT_PESTS("Insect pests"),
    MITES_OTHER_PESTS("Mites and other pests"),
    NUTRIENT_DEFICIENCIES("Nutrient deficiencies"),
    SOIL_RELATED("Soil-related plant disorders"),
    WATER_STRESS("Water stress conditions"),
    HEAT_COLD_STRESS("Heat and cold stress conditions");

    companion object {
        val allLabels: List<String> = entries.map { it.label }
    }
}

data class HealthLibraryEntry(
    val slug: String,
    val title: String,
    val kind: String, // "disease" or "pest"
    val category: String,
    val affectedCrops: List<String>,
    val visibleSymptoms: String,
    val associatedConditions: String,
    val confusedWith: String,
    val preventionInfo: String,
    val safeManagementGuidance: String,
    val referenceSources: String,
    val sourceUrl: String,
    val verificationStatus: String = "approved"
)

data class LivestockSpeciesGuide(
    val species: String,
    val categoryLabel: String,
    val preventiveChecklist: List<String>,
    val routineCareFocus: String,
    val commonUrgentSigns: String
)

object HealthKnowledgeCatalog {

    val cropProblems: List<HealthLibraryEntry> = listOf(
        HealthLibraryEntry(
            slug = "tomato-potato-late-blight",
            title = "Late Blight (Phytophthora infestans)",
            kind = "disease",
            category = CropHealthCategory.FUNGAL.label,
            affectedCrops = listOf("Tomatoes", "Potatoes"),
            visibleSymptoms = "Water-soaked dark green to brown leaf lesions with pale green halos and white fuzzy sporulation under cool, humid mornings; dark stem streaks and firm brown fruit/tuber rot.",
            associatedConditions = "Cool nights (10–18°C), prolonged fog, dew, or continuous rainfall keeping foliage wet for over 8 hours.",
            confusedWith = "Early blight, bacterial speck, or frost necrosis on outer leaf margins.",
            preventionInfo = "Use certified clean seed tubers or resistant varieties, widen spacing for airflow, avoid late-evening overhead watering, and rotate out of Solanaceae crops for 2–3 seasons.",
            safeManagementGuidance = "Scout daily during wet weather, prune and bury or safely remove heavily blighted lower leaves away from plots, and consult an agricultural extension officer before selecting registered crop protectants.",
            referenceSources = "CIP / FAO / KALRO",
            sourceUrl = "https://cipotato.org"
        ),
        HealthLibraryEntry(
            slug = "bacterial-wilt-solanaceae",
            title = "Bacterial Wilt (Ralstonia solanacearum)",
            kind = "disease",
            category = CropHealthCategory.BACTERIAL.label,
            affectedCrops = listOf("Tomatoes", "Potatoes", "Capsicum", "Eggplant"),
            visibleSymptoms = "Sudden drooping and wilting of green leaves while foliage initially stays green; cutting the lower stem and suspending it in clear water often produces milky bacterial ooze threads.",
            associatedConditions = "Warm wet soils (25–35°C), contaminated irrigation runoff, nematode root wounding, or infected transplant seedlings.",
            confusedWith = "Fusarium wilt, extreme drought wilt, or root collar rot.",
            preventionInfo = "Source certified disease-free seedlings, sanitize hoes and stakes, practice 3–4 season rotations with cereals/grasses, and control root-knot nematodes.",
            safeManagementGuidance = "Uproot and destroy confirmed wilted plants carefully without shaking soil across clean beds, disinfect tools, and consult county plant health clinics for soil rotation planning.",
            referenceSources = "KALRO / CABI PlantwisePlus",
            sourceUrl = "https://www.cabi.org"
        ),
        HealthLibraryEntry(
            slug = "maize-lethal-necrosis-mln",
            title = "Maize Lethal Necrosis (MLN)",
            kind = "disease",
            category = CropHealthCategory.VIRAL.label,
            affectedCrops = listOf("Maize"),
            visibleSymptoms = "Bright yellow streaking from leaf margins inward toward the midrib, stunted growth, premature drying of ear husks, and dead heart or poorly filled cobs.",
            associatedConditions = "Co-infection by Maize chlorotic mottle virus and Sugarcane mosaic virus, spread by maize thrips, aphids, infected seed, and continuous maize cropping.",
            confusedWith = "Severe nitrogen/zinc deficiency, drought scorching, or Maize Streak Virus.",
            preventionInfo = "Plant certified clean tolerant hybrids, enforce a maize-free break season with legumes, remove volunteer maize plants, and weed grassy border hosts.",
            safeManagementGuidance = "Rogue out symptomatic young plants early to reduce vector spread and consult extension officers to test suspect seed or leaf samples before replanting.",
            referenceSources = "CIMMYT / KALRO / FAO",
            sourceUrl = "https://www.cimmyt.org"
        ),
        HealthLibraryEntry(
            slug = "fall-armyworm-spodoptera",
            title = "Fall Armyworm (Spodoptera frugiperda)",
            kind = "pest",
            category = CropHealthCategory.INSECT_PESTS.label,
            affectedCrops = listOf("Maize", "Sorghum", "Rice"),
            visibleSymptoms = "Translucent windowpane leaf feeding by young larvae, ragged shot-holes in emerging whorls, sawdust-like moist frass inside the funnel, and a characteristic inverted-Y mark on the caterpillar head.",
            associatedConditions = "Warm dry-to-moderate weather, staggered maize planting dates, and monocropped cereal blocks.",
            confusedWith = "African maize stalk borer or cutworm foliar chewing.",
            preventionInfo = "Plant early with rainfall onset across neighboring plots, use Push-Pull intercropping (Desmodium + Napier/Brachiaria), and protect natural parasitoid wasps and ants.",
            safeManagementGuidance = "Scout 20–30 plants twice weekly at vegetative stages, hand-crush egg masses or young larvae when small, and follow extension-verified IPM thresholds before any intervention.",
            referenceSources = "FAO / ICIPE / CABI",
            sourceUrl = "https://www.fao.org"
        ),
        HealthLibraryEntry(
            slug = "red-spider-mites-tetranychus",
            title = "Two-Spotted & Red Spider Mites (Tetranychidae)",
            kind = "pest",
            category = CropHealthCategory.MITES_OTHER_PESTS.label,
            affectedCrops = listOf("Tomatoes", "Beans", "Capsicum", "Watermelons"),
            visibleSymptoms = "Fine yellow stippling/speckling on upper leaf surfaces, bronzed curled foliage, and delicate silk webbing under leaves with tiny moving specks visible under a hand lens.",
            associatedConditions = "Hot, dry, dusty weather or dusty roadside plots, and overuse of broad-spectrum sprays that kill predatory mites.",
            confusedWith = "Magnesium deficiency, thrips silvering, or early heat scorch.",
            preventionInfo = "Keep soil moisture consistent, wash dust from border rows with morning irrigation, avoid unnecessary pyrethroid sprays, and remove heavily infested weeds.",
            safeManagementGuidance = "Inspect leaf undersides with a 10x lens, remove heavily webbed leaves into sealed bags, and request extension guidance on biological predatory mites or selective miticides.",
            referenceSources = "ICIPE / CABI Plantwise",
            sourceUrl = "https://www.icipe.org"
        ),
        HealthLibraryEntry(
            slug = "nitrogen-magnesium-chlorosis",
            title = "Nitrogen & Magnesium Chlorosis (Nutrient Deficiencies)",
            kind = "disease",
            category = CropHealthCategory.NUTRIENT_DEFICIENCIES.label,
            affectedCrops = listOf("Maize", "Kale", "Spinach", "Tomatoes", "Coffee"),
            visibleSymptoms = "Nitrogen deficiency causes uniform pale yellowing starting on older lower leaves; magnesium deficiency shows yellow interveinal patterns while leaf veins stay green on older foliage.",
            associatedConditions = "Sandy or heavily leached soils after intense rain, low organic matter, acidic soil pH (<5.3) locking up nutrients, or root damage.",
            confusedWith = "Waterlogged root suffocation, viral yellows, or nematode root galls.",
            preventionInfo = "Test soil pH every 2–3 seasons, incorporate well-decomposed compost/manure before planting, and split fertilizer top-dressing rather than applying all at once.",
            safeManagementGuidance = "Verify whether yellowing begins on older vs. new leaves, check root health for rot or galls, and obtain a soil test before purchasing corrective amendments.",
            referenceSources = "FAO / IFDC / KALRO",
            sourceUrl = "https://www.fao.org"
        ),
        HealthLibraryEntry(
            slug = "soil-acidity-salinity-compaction",
            title = "Soil Acidity, Compaction & Salinity Disorders",
            kind = "disease",
            category = CropHealthCategory.SOIL_RELATED.label,
            affectedCrops = listOf("Beans", "Maize", "Avocados", "Coffee", "Onions"),
            visibleSymptoms = "Stunted shallow horizontal roots (hardpan), purplish-red phosphorus lock-up leaves (acidic soil pH), or white salt crusts on ridges with scorched leaf tips (saline irrigation).",
            associatedConditions = "Repeated shallow plowing creating a plow pan, excessive ammonium fertilizers without lime, or poor drainage under arid irrigation.",
            confusedWith = "Drought stress, seedling damping-off, or nematode stunting.",
            preventionInfo = "Use deep-ripping or double-dug beds to break hardpans, add organic compost, test irrigation water salinity, and lime acidic soils per lab recommendation.",
            safeManagementGuidance = "Dig a 30 cm test pit to inspect root penetration and drainage, and send a composite soil sample to an accredited soil lab before applying agricultural lime.",
            referenceSources = "FAO Global Soil Partnership / KALRO",
            sourceUrl = "https://www.fao.org"
        ),
        HealthLibraryEntry(
            slug = "waterlogging-and-drought-stress",
            title = "Water Stress (Drought Wilting vs. Waterlogging Root Rot)",
            kind = "disease",
            category = CropHealthCategory.WATER_STRESS.label,
            affectedCrops = listOf("Avocados", "Beans", "Tomatoes", "Maize", "Bananas"),
            visibleSymptoms = "Drought stress causes afternoon leaf rolling, dull grey-green color, and blossom drop; waterlogging shows wilting despite wet soil, blackened foul-smelling roots, and yellow lower leaves.",
            associatedConditions = "Irregular rainfall, un-mulched crusted soils, or heavy clay basins without raised beds or drainage furrows.",
            confusedWith = "Bacterial wilt, Fusarium vascular wilt, or Phytophthora root rot.",
            preventionInfo = "Mulch soil with 5–8 cm dry grass/stover, use raised beds on clay soils, check moisture 10 cm deep before watering, and harvest rainwater in farm ponds.",
            safeManagementGuidance = "Feel soil at 10 cm depth before irrigating, cut drainage channels around flooded plots immediately, and avoid applying fertilizer to severely drought-wilted roots.",
            referenceSources = "FAO / CGIAR Water Land & Ecosystems",
            sourceUrl = "https://www.cgiar.org"
        ),
        HealthLibraryEntry(
            slug = "heat-scorch-and-frost-injury",
            title = "Heat Scorch, Sunscald & Cold/Frost Injury",
            kind = "disease",
            category = CropHealthCategory.HEAT_COLD_STRESS.label,
            affectedCrops = listOf("Tomatoes", "Capsicum", "Potatoes", "Tea", "Coffee"),
            visibleSymptoms = "Heat/sunscald causes bleached papery white patches on exposed fruit shoulders and brittle curled leaf margins; frost produces sudden water-soaked blackened young shoots after clear cold nights.",
            associatedConditions = "Midday heat >33°C during flowering/fruit set, over-pruned canopies exposing fruit, or high-altitude clear nights dropping below 4°C.",
            confusedWith = "Blossom end rot (calcium/water issue), late blight, or herbicide drift.",
            preventionInfo = "Maintain healthy foliage shade over tomato/pepper fruits, plant windbreaks/agroforestry shade trees, mulch to buffer soil temperature, and irrigate before predicted radiation frost.",
            safeManagementGuidance = "Monitor 7-day weather minimums/maximums in AgriSmart Weather, use temporary shade nets during heatwaves, and avoid harsh pruning during peak dry heat.",
            referenceSources = "WMO / FAO / KALRO",
            sourceUrl = "https://www.fao.org"
        )
    )

    val livestockSpeciesGuides: List<LivestockSpeciesGuide> = listOf(
        LivestockSpeciesGuide(
            species = "Cattle",
            categoryLabel = "Beef & Dual-Purpose Cattle",
            preventiveChecklist = listOf(
                "Anthrax & Blackquarter annual schedule (per local veterinary authority)",
                "Foot-and-Mouth Disease (FMD) regional campaign booster",
                "Routine tick control & fecal worm monitoring every 3–4 months",
                "Clean water troughs & quarantine new herd arrivals 14–21 days"
            ),
            routineCareFocus = "Body condition scoring, hoof checks before rains, mineral licks, and dry shaded resting areas.",
            commonUrgentSigns = "Rumen bloat (distended left flank), inability to stand, bloody discharge, severe panting, or sudden drop across multiple animals."
        ),
        LivestockSpeciesGuide(
            species = "Dairy Cows",
            categoryLabel = "Dairy Cattle",
            preventiveChecklist = listOf(
                "Daily teat/udder California Mastitis & strip-cup check",
                "East Coast Fever / FMD / Lumpy Skin Disease local vet schedule",
                "Dry-cow nutritional & mineral transition check",
                "Clean milking parlor hygiene & separate dry bedding"
            ),
            routineCareFocus = "Track daily milk litres per cow; sudden >20% drop with hot udder or fever requires prompt veterinary review.",
            commonUrgentSigns = "Milk fever (cold ears, cow down after calving), acute watery/bloody scours, severe mastitis with fever, or labored breathing."
        ),
        LivestockSpeciesGuide(
            species = "Goats",
            categoryLabel = "Dairy & Meat Goats",
            preventiveChecklist = listOf(
                "CCPP (Contagious Caprine Pleuropneumonia) & PPR regional schedules",
                "FAMACHA eyelid anemia check every 3–4 weeks during rains",
                "Hoof trimming before wet seasons to prevent foot rot",
                "Raised slatted housing to avoid damp bedding"
            ),
            routineCareFocus = "Monitor eyelids for pale anemia (barber pole worm indicator) and inspect respiratory sounds.",
            commonUrgentSigns = "Sudden bloat, pale white inner eyelids with weakness, persistent coughing with nasal discharge, or neurological circling."
        ),
        LivestockSpeciesGuide(
            species = "Sheep",
            categoryLabel = "Wool & Hair Sheep",
            preventiveChecklist = listOf(
                "Enterotoxemia (Pulpy Kidney) & PPR regional vet schedules",
                "Rotational grazing to break internal parasite cycles",
                "Hoof inspection and clean footbath management",
                "Pre-lambing nutrition and clean lambing pen checks"
            ),
            routineCareFocus = "Check fleece separation, gait, and tail-head cleanliness for diarrhea or flystrike.",
            commonUrgentSigns = "Collapsed ewe, acute froth bloat, severe bloody diarrhea, or sudden deaths after lush pasture flush."
        ),
        LivestockSpeciesGuide(
            species = "Poultry",
            categoryLabel = "Layers, Broilers & Improved Kienyeji",
            preventiveChecklist = listOf(
                "Newcastle Disease, Gumboro (IBD) & Fowl Pox schedule per local hatchery/vet",
                "Footbath biosecurity at coop entry; restrict wild bird contact",
                "Dry wood-shaving litter management to curb coccidiosis",
                "Clean sanitized drinkers refilled twice daily"
            ),
            routineCareFocus = "Record daily feed/water intake, egg production %, and droppings consistency.",
            commonUrgentSigns = "Sudden flock deaths, twisted necks, gasping/rattling breathing, greenish/bloody droppings, or swollen wattles."
        ),
        LivestockSpeciesGuide(
            species = "Pigs",
            categoryLabel = "Swine / Piglets & Growers",
            preventiveChecklist = listOf(
                "Strict African Swine Fever (ASF) biosecurity: no uncooked kitchen swill, locked perimeter",
                "Iron supplementation & warmth checks for newborn piglets",
                "Deworming & mange inspection per local veterinary plan",
                "Clean dry concrete or slatted pens with shade/wallow cooling"
            ),
            routineCareFocus = "Monitor skin redness, ear/tail biting, coughing, and feed trough eagerness.",
            commonUrgentSigns = "High fever huddling, bluish/purple skin ears, bloody diarrhea, sudden grower deaths, or severe respiratory distress."
        ),
        LivestockSpeciesGuide(
            species = "Other Configurable Livestock",
            categoryLabel = "Rabbits, Camels, Donkeys, Ducks & Aquaculture",
            preventiveChecklist = listOf(
                "Record species-specific local veterinary schedules",
                "Quarantine newly introduced stock for at least 14 days",
                "Inspect feed, clean water quality, and ventilation daily",
                "Keep veterinary contact details posted at the farm shed"
            ),
            routineCareFocus = "Maintain daily observation log of appetite, droppings, posture, and production changes.",
            commonUrgentSigns = "Acute breathing difficulty, sudden lethargy, bleeding, severe swelling, or multiple deaths."
        )
    )

    val speciesOptions: List<String> = livestockSpeciesGuides.map { it.species }

    fun evaluateLivestockUrgency(combinedObservations: String): String {
        val lower = combinedObservations.lowercase()
        val urgentKeywords = listOf(
            "collapse", "unable to stand", "bleed", "blood", "seizure", "convulsion",
            "bloat", "gasping", "labored breathing", "struggling to breathe",
            "sudden death", "high fever", "poison", "unconscious", "choking"
        )
        val professionalKeywords = listOf(
            "fever", "diarrhea", "scours", "cough", "discharge", "swelling", "limp",
            "mastitis", "milk drop", "egg drop", "not eating", "lethargy", "lesion", "wound"
        )
        return when {
            urgentKeywords.any { it in lower } -> "Urgent veterinary attention"
            professionalKeywords.any { it in lower } -> "Arrange professional assessment"
            else -> "Routine observation"
        }
    }
}
