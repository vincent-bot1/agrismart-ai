package com.example.data.catalog

object LearningAcademyCourses {

    val allCourses: List<AcademyCourseModel> = listOf(
        // A. CROP FARMING
        AcademyCourseModel(
            id = "course-crop-foundations",
            slug = "crop-farming-foundations",
            title = "Crop Farming Foundations: Seed to Safe Storage",
            description = "Master all 16 stages of crop production: land prep, certified seed selection, germination, nursery management, transplanting, spacing, nutrition, weed/pest/disease awareness, harvesting and post-harvest storage.",
            categorySlug = "crop-farming",
            categoryName = "Crop Farming",
            difficultyLevel = "Beginner",
            objectives = listOf(
                "Plan land preparation, seed selection, nursery care and plant spacing accurately",
                "Manage crop nutrition, water, weeds and early pest/disease scouting",
                "Reduce post-harvest spoilage through proper harvesting, handling and storage"
            ),
            estimatedDurationMinutes = 45,
            instructorName = "Dr. Wanjiku Njoroge",
            instructorCredentials = "Senior Agronomist • KALRO Extension Partner",
            passingScorePct = 70,
            isFeatured = true,
            publicationStatus = "Published",
            references = listOf(
                AcademyReferenceSpec("Smallholder Crop Husbandry & Post-Harvest Manual", "KALRO", "https://www.kalro.org", "2025-11-10", "2026-02-01", "KALRO Crops Directorate", "AgriSmart Curriculum Board", "Approved"),
                AcademyReferenceSpec("Good Agricultural Practices for Horticulture", "FAO", "https://www.fao.org", "2025-08-18", "2026-02-01", "FAO Plant Production Division", "AgriSmart Curriculum Board", "Approved")
            ),
            lessons = listOf(
                AcademyLessonModel(
                    id = "lesson-crop-1",
                    moduleTitle = "Module 1: Establishment & Spacing",
                    title = "Land Preparation, Seed Selection, Germination & Nursery Care",
                    summary = "Covers introduction to crop farming, land preparation, certified seed testing, nursery trays and transplanting spacing.",
                    durationMinutes = 15,
                    writtenContent = "Strong crop stands start before planting. Clearing perennial weeds, preserving topsoil structure, testing seed germination (rag-doll test: ≥85% target), raising healthy seedlings in screened nurseries for 25–30 days, and transplanting into moist beds at recommended spacing prevents uneven stands and early disease.",
                    diagramSteps = listOf("Site & Drainage Check", "Minimum-Disturbance Land Prep", "Certified Seed & Germination Test", "Screened Nursery (25-30d)", "Cool Evening Transplanting"),
                    table = AcademyTableSpec(
                        title = "Field Spacing & Germination Quick Reference",
                        headers = listOf("Crop", "Row x Plant Spacing", "Nursery Days", "Target Germination"),
                        rows = listOf(
                            listOf("Tomatoes (Staked)", "60 cm x 45 cm", "25–30 days", "≥ 85%"),
                            listOf("Cabbages / Kale", "60 cm x 45 cm", "28–35 days", "≥ 85%"),
                            listOf("Maize (Mid-Altitude)", "75 cm x 30 cm", "Direct seed", "≥ 90%"),
                            listOf("Dry Beans", "45 cm x 15 cm", "Direct seed", "≥ 85%")
                        )
                    ),
                    steps = listOf(
                        "Walk the plot after rainfall to spot low waterlogged areas before tilling.",
                        "Run a 100-seed moist paper germination test 7 days before sowing.",
                        "Harden off nursery seedlings for 5 days by gradually reducing shade and watering.",
                        "Transplant after 4:00 PM into pre-moistened planting holes with well-rotted compost."
                    ),
                    practicalExamples = listOf(
                        "Kenya (Kirinyaga/Nakuru): Smallholders using 66-cell trays with sterilized cocopeat + compost cut tomato damping-off losses compared to flat ground beds.",
                        "International (Spain/India): Direct precision seeding with marked planting ropes improves sunlight interception and mechanical weeding access."
                    ),
                    keyPoints = listOf("Never plant un-tested saved seed from diseased plants", "Exact spacing improves airflow and lowers foliar blight"),
                    reviewQuestions = listOf("What germination percentage indicates vigorous certified seed?", "Why is transplanting done in late afternoon?"),
                    furtherReading = listOf("FAO Vegetable Nursery Management Guide", "KALRO Seed Quality Farmer Leaflet"),
                    media = listOf(
                        AcademyMediaSpec("diagram", "Seedbed to Transplant Flow", "builtin:diagram_seedbed", "Original AgriSmart Diagram", "5-stage establishment workflow from drainage check to evening transplant.", "Diagram transcript: Step 1 inspect drainage; Step 2 minimal tillage; Step 3 germination check; Step 4 screened nursery; Step 5 late afternoon transplant."),
                        AcademyMediaSpec("audio", "Kiswahili & English Audio Summary (Scripted)", "", "Original AgriSmart Curriculum", "Audio lesson transcript available offline; upload MP3 to S3 public-assets in Admin Studio to stream audio.", "Transcript: Kupanda miche jioni hupunguza msongo wa joto na kuhakikisha mizizi inashika haraka.")
                    ),
                    translations = mapOf(
                        "sw" to AcademyTranslationSpec("sw", "Maandalizi ya Shamba, Mbegu Bora na Kitalu", "Utangulizi wa kilimo cha mazao, uchaguzi wa mbegu zilizoidhinishwa, uotaji na upandikizaji wa miche.", "Pima uotaji wa mbegu kabla ya kupanda na pandikiza miche jioni.", true),
                        "fr" to AcademyTranslationSpec("fr", "Préparation du sol, semences certifiées et pépinière", "Fondamentaux du travail du sol, germination, pépinière protégée et repiquage.", "Testez la germination avant le semis et repiquez en fin d'après-midi.", true),
                        "es" to AcademyTranslationSpec("es", "Preparación del suelo, semillas y vivero", "Selección de semillas certificadas, prueba de germinación, vivero y trasplante.", "Verifique la germinación y trasplante al atardecer.", true)
                    )
                ),
                AcademyLessonModel(
                    id = "lesson-crop-2",
                    moduleTitle = "Module 2: Field Management & Post-Harvest",
                    title = "Nutrition, Weeds, Pest/Disease Awareness, Harvesting & Storage",
                    summary = "Covers soil preparation, crop nutrition, water management, weed timing, pest ID, disease awareness, harvesting, handling and storage.",
                    durationMinutes = 15,
                    writtenContent = "Crops compete hardest with weeds during the first 3–5 weeks. Split nutrient applications match peak uptake, while weekly 'W'-pattern scouting identifies aphids, whiteflies, leaf spots and nutrient hunger before major yield loss. Harvesting at proper maturity in cool morning hours and drying grains to ≤13% moisture in hermetic bags protects quality and market price.",
                    diagramSteps = listOf("Clean Early Weeding (Weeks 2–5)", "Split Basal & Top-Dress Nutrition", "Weekly W-Pattern Scouting", "Cool Morning Harvest & Sorting", "Dry ≤13% / Shaded Crates"),
                    steps = listOf(
                        "Weed shallowly at 2–3 weeks and 5 weeks to protect surface feeder roots.",
                        "Distinguish pest chewing/sucking damage from uniform yellowing (nitrogen) before taking action.",
                        "Use rigid ventilated crates for tomatoes/fruits and dry grains on raised tarps—never bare soil."
                    ),
                    practicalExamples = listOf(
                        "Kenya (Uasin Gishu & Mwea): Hermetic PICS bags preserve dry maize and beans without chemical storage dust when grain moisture is ≤13%.",
                        "International (Brazil/USA): Shade-shed field precooling within 1 hour of vegetable harvest extends shelf life by 3–5 days."
                    ),
                    keyPoints = listOf("Always honour approved product Pre-Harvest Intervals (PHI)", "Shade and sorting protect Grade 1 farm-gate prices"),
                    reviewQuestions = listOf("Why must grain be ≤13% moisture before sealing hermetic bags?", "Which weeks are most critical for weed control?"),
                    furtherReading = listOf("FAO Post-Harvest Loss Reduction Toolkit"),
                    translations = mapOf(
                        "sw" to AcademyTranslationSpec("sw", "Lishe ya Mimea, Palizi, Mavuno na Uhifadhi", "Usimamizi wa palizi mapema, ukaguzi wa wadudu, uvunaji asubuhi na uhifadhi salama.", "Kausha nafaka hadi unyevu wa ≤13% kabla ya kuhifadhi kwenye mifuko isiyopitisha hewa.", true)
                    )
                )
            ),
            quiz = AcademyQuizModel(
                id = "quiz-crop-foundations",
                courseId = "course-crop-foundations",
                title = "Crop Farming Foundations Assessment",
                passingScorePct = 70,
                questions = listOf(
                    AcademyQuizQuestionModel("q-crop-1", AcademyQuestionType.MULTIPLE_CHOICE, "What is the best time of day to transplant vegetable seedlings to minimize shock?", listOf(AcademyQuizOptionModel("a", "Midday under hot sun"), AcademyQuizOptionModel("b", "Late afternoon / cool evening"), AcademyQuizOptionModel("c", "During heavy flooding")), recommendedLessonId = "lesson-crop-1"),
                    AcademyQuizQuestionModel("q-crop-2", AcademyQuestionType.TRUE_FALSE, "True or False: Sealing damp maize (18% moisture) inside airtight hermetic bags keeps it safe from mould.", listOf(AcademyQuizOptionModel("t", "True"), AcademyQuizOptionModel("f", "False")), recommendedLessonId = "lesson-crop-2"),
                    AcademyQuizQuestionModel("q-crop-3", AcademyQuestionType.MATCHING, "Match each crop stage to its best practice:", listOf(AcademyQuizOptionModel("m1", "Nursery Hardening"), AcademyQuizOptionModel("m2", "Grain Storage"), AcademyQuizOptionModel("m3", "Tomato Harvest")), matchingTargets = listOf("Gradually reduce shade 5 days before planting", "Dry to ≤13% moisture", "Pick early morning in ventilated crates"), recommendedLessonId = "lesson-crop-2"),
                    AcademyQuizQuestionModel("q-crop-4", AcademyQuestionType.SHORT_ANSWER, "Name the minimum moisture percentage threshold (e.g., 13%) safe for sealing dry maize in hermetic bags.", recommendedLessonId = "lesson-crop-2"),
                    AcademyQuizQuestionModel("q-crop-5", AcademyQuestionType.SCENARIO, "Scenario: Your tomato seedlings have yellowing lower leaves and wet soil puddles every morning after overhead watering. Which adjustment addresses both disease risk and drainage?", listOf(AcademyQuizOptionModel("s1", "Switch to morning root-zone watering and raised drainage beds"), AcademyQuizOptionModel("s2", "Double overhead evening watering"), AcademyQuizOptionModel("s3", "Crowd plants 10 cm apart")), recommendedLessonId = "lesson-crop-1")
                )
            )
        ),

        // B. LIVESTOCK FARMING
        AcademyCourseModel(
            id = "course-livestock-fundamentals",
            slug = "livestock-farming-fundamentals",
            title = "Livestock & Aquaculture Management Fundamentals",
            description = "Covers dairy, beef, poultry, goats, sheep, pigs, fish farming, housing comfort, balanced rations, animal welfare, preventive biosecurity, breeding fundamentals, production records and veterinary-care awareness.",
            categorySlug = "livestock-farming",
            categoryName = "Livestock Farming",
            difficultyLevel = "Beginner",
            objectives = listOf(
                "Design clean, ventilated, welfare-focused housing across major livestock species",
                "Balance energy, protein, mineral and clean water rations and keep production logs",
                "Apply preventive biosecurity and recognize red-flag symptoms requiring a licensed veterinarian"
            ),
            estimatedDurationMinutes = 40,
            instructorName = "Dr. Samuel Kipchoge, BVM",
            instructorCredentials = "Livestock Extension & Herd Biosecurity Advisor",
            passingScorePct = 70,
            isFeatured = true,
            publicationStatus = "Published",
            references = listOf(
                AcademyReferenceSpec("Animal Welfare & Preventive Biosecurity Guidelines", "FAO", "https://www.fao.org", "2025-09-01", "2026-02-01", "FAO Animal Production & Health", "AgriSmart Veterinary Panel", "Approved"),
                AcademyReferenceSpec("Dairy, Poultry & Small Ruminant Extension Handbook", "KALRO", "https://www.kalro.org", "2025-10-12", "2026-02-01", "KALRO Livestock Systems", "AgriSmart Curriculum Board", "Approved")
            ),
            lessons = listOf(
                AcademyLessonModel(
                    id = "lesson-live-1",
                    moduleTitle = "Module 1: Species, Housing & Nutrition",
                    title = "Dairy, Beef, Poultry, Goats, Sheep, Pigs & Aquaculture Basics",
                    summary = "Housing, clean water, species feeding balance, breeding fundamentals and production records.",
                    durationMinutes = 20,
                    writtenContent = "Across dairy cattle, beef steers, layers/broilers, dairy/meat goats, sheep, pigs and tilapia/catfish ponds, profitability rests on five pillars: dry draft-free housing, unlimited clean water, balanced energy-protein-mineral feed, breeding selection using recorded performance (never inbreeding), and daily production logs (litres/milk, eggs, weight gain, pond water clarity).",
                    diagramSteps = listOf("Clean Dry Housing & Airflow", "Unlimited Clean Water", "Balanced Feed & Forage", "Planned Breeding & Records", "Daily Production Log"),
                    table = AcademyTableSpec(
                        title = "Key Husbandry & Biosecurity Reference",
                        headers = listOf("Enterprise", "Housing Priority", "Daily Record Metric", "Key Preventive Check"),
                        rows = listOf(
                            listOf("Dairy Cattle", "Dry cubicles + clean milking parlour", "Morning/evening milk (L)", "Pre/post teat dip & mastitis strip cup"),
                            listOf("Poultry (Layers/Broilers)", "Dry litter + roof ridge vent + footbath", "Feed/water intake & egg count", "21-day quarantine & vaccination schedule"),
                            listOf("Goats / Sheep", "Raised slatted floor above damp soil", "Body condition & kidding dates", "Hoof trimming & strategic deworming"),
                            listOf("Pigs", "Sloped concrete + shaded wallow/pen", "Feed conversion & litter size", "Strict farm-gate biosecurity (African Swine Fever risk)"),
                            listOf("Fish (Tilapia)", "Protected pond/tank + dissolved oxygen", "Water colour & feeding response", "Avoid overfeeding to prevent oxygen crash")
                        )
                    ),
                    steps = listOf(
                        "Inspect feed and water troughs first every morning—sudden appetite drop is the earliest alert.",
                        "Tag or record breeding dates, calving/kidding/farrowing dates, milk/egg yields and feed costs.",
                        "Provide shade, clean bedding and stress-free handling in compliance with Five Freedoms animal welfare."
                    ),
                    practicalExamples = listOf(
                        "Kenya (Kiambu/Nyeri): Preserving napier/maize silage during rains avoids dry-season dairy milk drops.",
                        "International (Uganda/India/UK): Raised slatted goat housing cuts foot-rot and internal parasite load dramatically."
                    ),
                    keyPoints = listOf("Clean water drives feed intake and milk/egg output", "Never mix newly bought animals directly into existing herds"),
                    reviewQuestions = listOf("Why should goats/sheep have raised slatted floors in wet climates?", "What daily metric helps detect fish pond stress?"),
                    furtherReading = listOf("FAO Good Dairy Farming Practices", "Kenya Directorate of Veterinary Services Biosecurity Brief")
                ),
                AcademyLessonModel(
                    id = "lesson-live-2",
                    moduleTitle = "Module 2: Preventive Health & Veterinary Awareness",
                    title = "Biosecurity, Quarantine & Knowing When to Call a Veterinarian",
                    summary = "Preventive health management, vaccination records and urgent veterinary red flags.",
                    durationMinutes = 15,
                    writtenContent = "Preventive biosecurity costs a fraction of emergency treatment. Always quarantine new livestock for 14–21 days, restrict visitor entry inside poultry houses and pig sties, maintain disinfectant footbaths, and record every vaccination. If an animal shows high fever, laboured breathing, bloody diarrhoea, neurological signs, sudden milk/egg collapse, or sudden mortality, isolate immediately and call a licensed veterinarian—never guess antibiotic dosages.",
                    diagramSteps = listOf("21-Day New Stock Isolation", "Footbaths & Restricted Pen Entry", "Scheduled Vaccination Log", "Immediate Vet Call for Red Flags"),
                    steps = listOf(
                        "Maintain a dedicated pair of clean boots and disinfectant footbath at poultry/pig entrances.",
                        "Log vaccine batch dates and withdrawal periods in AgriSmart Livestock Care.",
                        "Contact a qualified veterinarian immediately for fever, abortion storms or sudden deaths."
                    ),
                    practicalExamples = listOf(
                        "Kenya (Machakos): Controlled gate access and footbaths prevent Newcastle introduction from live bird markets."
                    ),
                    keyPoints = listOf("AgriSmart AI is educational—never self-prescribe antimicrobials", "21-day quarantine blocks hidden infections"),
                    reviewQuestions = listOf("How long should newly purchased animals be quarantined?", "Which signs require urgent veterinary examination?"),
                    furtherReading = listOf("FAO Livestock Biosecurity Manual")
                )
            ),
            quiz = AcademyQuizModel(
                id = "quiz-livestock-fundamentals",
                courseId = "course-livestock-fundamentals",
                title = "Livestock & Aquaculture Assessment",
                passingScorePct = 70,
                questions = listOf(
                    AcademyQuizQuestionModel("q-liv-1", AcademyQuestionType.MULTIPLE_CHOICE, "What is the recommended minimum quarantine period before introducing newly purchased stock to your main herd or flock?", listOf(AcademyQuizOptionModel("a", "6 hours"), AcademyQuizOptionModel("b", "2 days"), AcademyQuizOptionModel("c", "14–21 days")), recommendedLessonId = "lesson-live-2"),
                    AcademyQuizQuestionModel("q-liv-2", AcademyQuestionType.TRUE_FALSE, "True or False: AI guidance can safely replace a licensed veterinarian when livestock experience sudden deaths or high fever.", listOf(AcademyQuizOptionModel("t", "True"), AcademyQuizOptionModel("f", "False")), recommendedLessonId = "lesson-live-2"),
                    AcademyQuizQuestionModel("q-liv-3", AcademyQuestionType.SCENARIO, "Scenario: Half your dairy herd shows swollen warm quarters and clots in the fore-milk strip cup. What is the safest immediate action?", listOf(AcademyQuizOptionModel("s1", "Milk affected cows last, isolate equipment, and contact a licensed veterinarian"), AcademyQuizOptionModel("s2", "Mix all milk together and ignore clots"), AcademyQuizOptionModel("s3", "Stop giving cows drinking water")), recommendedLessonId = "lesson-live-1")
                )
            )
        ),

        // C. SOIL AND WATER MANAGEMENT
        AcademyCourseModel(
            id = "course-soil-water-core",
            slug = "soil-water-management",
            title = "Soil Health, Composting & Precision Water Management",
            description = "Master all 10 core topics: soil types, soil testing, soil fertility, composting, organic matter, soil conservation, erosion prevention, rainwater harvesting, irrigation methods and water conservation.",
            categorySlug = "soil-water",
            categoryName = "Soil and Water Management",
            difficultyLevel = "Intermediate",
            objectives = listOf(
                "Interpret soil texture, organic matter and soil pH lab results",
                "Build hot aerobic compost and contour/terraced erosion barriers",
                "Harvest rainwater and compare drip, furrow and sprinkler irrigation efficiency"
            ),
            estimatedDurationMinutes = 40,
            instructorName = "Prof. Amina Odhiambo",
            instructorCredentials = "Soil Science & Irrigation Specialist • CGIAR / University Partner",
            passingScorePct = 70,
            isFeatured = true,
            publicationStatus = "Published",
            references = listOf(
                AcademyReferenceSpec("Soil Testing & Integrated Soil Fertility Management", "CGIAR", "https://www.cgiar.org", "2025-07-20", "2026-02-01", "CGIAR Soil Health Initiative", "AgriSmart Curriculum Board", "Approved"),
                AcademyReferenceSpec("Smallholder Rainwater Harvesting & Drip Manual", "FAO", "https://www.fao.org", "2025-06-15", "2026-02-01", "FAO Land & Water Division", "AgriSmart Curriculum Board", "Approved")
            ),
            lessons = listOf(
                AcademyLessonModel(
                    id = "lesson-soil-1",
                    moduleTitle = "Module 1: Soil Testing, Fertility & Composting",
                    title = "Soil Types, Lab Sampling, Organic Matter & Thermophilic Compost",
                    summary = "Covers soil types, 0–20 cm sampling, pH fertility, composting and erosion prevention.",
                    durationMinutes = 20,
                    writtenContent = "Sandy, loam and clay soils hold water and nutrients differently. Collecting 10–15 zig-zag cores (0–20 cm) reveals pH, organic carbon and macronutrients so you never waste fertilizer. Building organic matter with 8–12 week turned aerobic compost (carbon browns + nitrogen greens) plus contour grass strips (Napier/Vetiver) prevents erosion and boosts moisture sponge capacity.",
                    diagramSteps = listOf("Zone Field by Soil Colour/Slope", "Collect 10-15 Cores (0-20 cm)", "Test pH & Nutrients", "Layer C:N Compost + Turn Every 2-3w", "Plant Contour Erosion Strips"),
                    table = AcademyTableSpec(
                        title = "Irrigation & Soil Conservation Comparison",
                        headers = listOf("Method", "Water Efficiency", "Best Crop Fit", "Maintenance Priority"),
                        rows = listOf(
                            listOf("Gravity Drip Irrigation", "85–95%", "Tomatoes, Onions, Kale, Fruit trees", "Clean screen/disc filter & flush end-caps"),
                            listOf("Sprinkler Irrigation", "65–75%", "Pasture, Wheat, Carrots, Germination", "Irrigate early morning to avoid wind drift"),
                            listOf("Furrow / Basin", "45–60%", "Level heavy clay soils, Rice/Maize", "Level furrows gently to prevent gully erosion")
                        )
                    ),
                    steps = listOf(
                        "Sample distinct soil zones separately in a clean plastic bucket.",
                        "Moisten compost layers to 'wrung-sponge' dampness and turn every 14–21 days.",
                        "Install A-frame contour terraces or vetiver strips on slopes >5%."
                    ),
                    practicalExamples = listOf(
                        "Kenya (Makueni/Kitui): Sand dams, zai pits and farm ponds paired with gravity drip lines stretch short-rain crops into dry months.",
                        "International (India/Australia): Soil organic carbon + mulching lowers root-zone heat stress during drought waves."
                    ),
                    keyPoints = listOf("Acidic soil (<pH 5.3) locks phosphorus until limed", "Organic matter acts as both nutrient bank and water sponge"),
                    reviewQuestions = listOf("Why should sandy hilltop and clay valley soils NOT be mixed into one lab sample bag?"),
                    furtherReading = listOf("CGIAR Integrated Soil Fertility Management Guide")
                ),
                AcademyLessonModel(
                    id = "lesson-soil-2",
                    moduleTitle = "Module 2: Rainwater Harvesting & Irrigation",
                    title = "Rainwater Harvesting, Drip vs. Sprinkler & Root-Zone Conservation",
                    summary = "Roof catchment, lined farm ponds, gravity head pressure and moisture conservation.",
                    durationMinutes = 15,
                    writtenContent = "Capturing roof runoff into covered tanks and field runoff into silt-trapped farm ponds turns erratic storms into reliable supplemental water. Elevating a 2,000 L tank 1.5–2 m feeds gravity drip kits with zero fuel cost. Watering early morning under dry straw mulch saves up to half the irrigation volume.",
                    diagramSteps = listOf("Roof / Runoff Catch + Silt Trap", "Covered Tank / Lined Pond", "1.5m+ Head + Screen Filter", "Early Morning Root-Zone Drip + Mulch"),
                    steps = listOf(
                        "Add a silt trap upstream of every farm pond to stop sediment filling capacity.",
                        "Check soil moisture 10 cm deep by hand before every irrigation cycle."
                    ),
                    practicalExamples = listOf("Kenya (Laikipia): 100,000 L dam-liner ponds sustain 0.5 acre high-value vegetables across dry seasons."),
                    keyPoints = listOf("Always filter pond/river water before drip lines", "Mulch cuts soil evaporation dramatically"),
                    reviewQuestions = listOf("Why place a silt trap before a water-harvesting pond?"),
                    furtherReading = listOf("FAO Water Harvesting Technical Manual")
                )
            ),
            quiz = AcademyQuizModel(
                id = "quiz-soil-water-core",
                courseId = "course-soil-water-core",
                title = "Soil & Water Management Assessment",
                passingScorePct = 70,
                questions = listOf(
                    AcademyQuizQuestionModel("q-sw-1", AcademyQuestionType.MULTIPLE_CHOICE, "Which irrigation method delivers the highest water-use efficiency (85–95%) directly to root zones?", listOf(AcademyQuizOptionModel("a", "Flood/Furrow"), AcademyQuizOptionModel("b", "Gravity Drip Irrigation"), AcademyQuizOptionModel("c", "Midday Overhead Hose")), recommendedLessonId = "lesson-soil-2"),
                    AcademyQuizQuestionModel("q-sw-2", AcademyQuestionType.TRUE_FALSE, "True or False: Applying DAP fertilizer on strongly acidic soil (pH 4.6) without addressing pH allows 100% phosphorus uptake.", listOf(AcademyQuizOptionModel("t", "True"), AcademyQuizOptionModel("f", "False")), recommendedLessonId = "lesson-soil-1"),
                    AcademyQuizQuestionModel("q-sw-3", AcademyQuestionType.SHORT_ANSWER, "What depth range in centimetres (e.g., 0-20 cm) is standard when sampling annual crop topsoil?", recommendedLessonId = "lesson-soil-1")
                )
            )
        ),

        // D. MODERN AGRICULTURAL TECHNOLOGY
        AcademyCourseModel(
            id = "course-modern-agtech",
            slug = "modern-agricultural-tech",
            title = "Smart Farming, Farm Sensors, Greenhouses & AI in Agriculture",
            description = "Covers all 9 agtech areas: smart farming, precision agriculture, educational overview of agricultural drones, farm sensors, digital farm records, AI in agriculture, agricultural data analysis, greenhouse technology and climate-smart agriculture.",
            categorySlug = "modern-agtech",
            categoryName = "Modern Agricultural Technology",
            difficultyLevel = "Advanced",
            objectives = listOf(
                "Select practical, cost-effective precision tools (soil moisture probes, digital logs, weather stations)",
                "Understand safe educational uses and regulatory rules for agricultural drones & greenhouse automation",
                "Apply AI and farm data analysis responsibly while validating local conditions"
            ),
            estimatedDurationMinutes = 40,
            instructorName = "Eng. David Mwangi",
            instructorCredentials = "Agricultural Systems & Precision AgTech Engineer",
            passingScorePct = 70,
            publicationStatus = "Published",
            references = listOf(
                AcademyReferenceSpec("Digital Agriculture & Climate-Smart Farming Brief", "FAO", "https://www.fao.org", "2025-12-01", "2026-02-01", "FAO Digital Innovation Team", "AgriSmart Curriculum Board", "Approved"),
                AcademyReferenceSpec("Greenhouse Horticulture & Sensor Adoption", "Recognized Universities (JKUAT)", "https://www.jkuat.ac.ke", "2025-09-20", "2026-02-01", "JKUAT Agricultural Engineering", "AgriSmart Curriculum Board", "Approved")
            ),
            lessons = listOf(
                AcademyLessonModel(
                    id = "lesson-tech-1",
                    moduleTitle = "Module 1: Precision Tools, Drones Overview & Greenhouses",
                    title = "Smart Farming, Farm Sensors, Drones Overview & Greenhouse Climate",
                    summary = "Sensors, precision input placement, regulated drone mapping/spraying overview, and greenhouse airflow.",
                    durationMinutes = 20,
                    writtenContent = "Smart farming means matching inputs (water, seed, fertilizer) to exact field needs using measurement rather than guesswork. Low-cost tensiometers/moisture sensors avoid over-watering; digital farm records expose unprofitable plots; and greenhouse roll-up side curtains + 50-mesh insect nets protect high-value tomatoes/peppers. Agricultural drones (educational overview) assist with NDVI crop-stress mapping and targeted spraying, but require civil aviation licensing, buffer zones and certified operators.",
                    diagramSteps = listOf("Collect Sensor / Weather / Scouting Data", "Analyze Block Yield vs Input Cost", "Apply Precision Water & Nutrients", "Verify Outcomes in Digital Records"),
                    steps = listOf(
                        "Start digital agriculture by logging plot yield, rainfall and input costs per square metre or acre.",
                        "Open greenhouse side vents by 8:00 AM to keep temperatures <32°C for healthy pollen set.",
                        "Verify local aviation rules and certified applicator licensing before any drone operation."
                    ),
                    practicalExamples = listOf(
                        "Kenya (Naivasha & Eldoret): Automated drip fertigation timers and digital scouting logs cut fertilizer waste by 20–30%.",
                        "International (Netherlands/USA): Soil EC and moisture probes prevent root hypoxia in intensive greenhouses."
                    ),
                    keyPoints = listOf("Sensors save money only when linked to actionable thresholds", "AI tools assist decisions—they never replace field verification"),
                    reviewQuestions = listOf("Why must greenhouse ventilation open before midday heat builds?", "What prerequisite governs agricultural drone operations?"),
                    furtherReading = listOf("FAO E-Agriculture Strategy & Climate-Smart Sourcebook")
                )
            ),
            quiz = AcademyQuizModel(
                id = "quiz-modern-agtech",
                courseId = "course-modern-agtech",
                title = "Modern Agricultural Technology Assessment",
                passingScorePct = 70,
                questions = listOf(
                    AcademyQuizQuestionModel("q-tech-1", AcademyQuestionType.MULTIPLE_CHOICE, "What is the primary purpose of agricultural soil moisture sensors?", listOf(AcademyQuizOptionModel("a", "To irrigate based on actual root-zone water status rather than fixed guesswork"), AcademyQuizOptionModel("b", "To replace sunlight"), AcademyQuizOptionModel("c", "To eliminate the need for crop rotation")), recommendedLessonId = "lesson-tech-1"),
                    AcademyQuizQuestionModel("q-tech-2", AcademyQuestionType.TRUE_FALSE, "True or False: AI-generated agronomy recommendations should always be treated as verified lab certainty without human or field checks.", listOf(AcademyQuizOptionModel("t", "True"), AcademyQuizOptionModel("f", "False")), recommendedLessonId = "lesson-tech-1")
                )
            )
        ),

        // E. AGRICULTURAL BUSINESS
        AcademyCourseModel(
            id = "course-agribusiness-profit",
            slug = "agribusiness-profitability",
            title = "Agribusiness Planning, Cooperatives, Value Chains & Export Basics",
            description = "Master all 9 agribusiness topics: farm budgeting, profitability, produce marketing, value chains, business planning, cooperatives, supply-chain management, entrepreneurship and export-market fundamentals.",
            categorySlug = "agri-business",
            categoryName = "Agricultural Business",
            difficultyLevel = "Intermediate",
            objectives = listOf(
                "Build enterprise gross-margin budgets and calculate break-even prices",
                "Leverage cooperatives, grading and value addition along agricultural supply chains",
                "Understand traceability, phytosanitary compliance and export-market readiness"
            ),
            estimatedDurationMinutes = 35,
            instructorName = "CPA Grace Wambui",
            instructorCredentials = "Agribusiness Finance & Cooperative Specialist",
            passingScorePct = 70,
            publicationStatus = "Published",
            references = listOf(
                AcademyReferenceSpec("Farm Business School & Cooperative Marketing Manual", "FAO", "https://www.fao.org", "2025-10-01", "2026-02-01", "FAO Agribusiness Development", "AgriSmart Curriculum Board", "Approved"),
                AcademyReferenceSpec("Export Horticulture & Value Chain Readiness", "Ministry of Agriculture & KEPHIS Reference", "https://kilimo.go.ke", "2025-11-05", "2026-02-01", "Agribusiness Directorate", "AgriSmart Curriculum Board", "Approved")
            ),
            lessons = listOf(
                AcademyLessonModel(
                    id = "lesson-biz-1",
                    moduleTitle = "Module 1: Budgeting, Cooperatives & Export Value Chains",
                    title = "Farm Budgeting, Value Chains, Cooperatives & Export Fundamentals",
                    summary = "Covers enterprise budgeting, profitability, marketing, value chains, cooperatives and export compliance.",
                    durationMinutes = 20,
                    writtenContent = "Farming is a business: revenue minus full cost (including transport, packaging, interest and family labour) equals real profit. Cooperatives pool produce volume to secure bulk inputs and contract buyers. For export crops (Hass avocado, French beans, coffee, tea), traceability logs, GlobalG.A.P./phytosanitary compliance, residue-free Pre-Harvest Intervals and cold-chain logistics are mandatory.",
                    diagramSteps = listOf("Market & Buyer Spec Research", "Enterprise Cost & Break-Even Budget", "Production & Quality Grading", "Co-op Aggregation / Value Addition", "Traceable Delivery & Cash Reinvestment"),
                    steps = listOf(
                        "Separate farm cashbooks from personal household expenses.",
                        "Sort harvest into Grade 1 and Grade 2 on the farm before buyer negotiation.",
                        "Verify export buyer licensing, phytosanitary rules and maximum residue limits (MRLs) before planting export varieties."
                    ),
                    practicalExamples = listOf(
                        "Kenya (Murang'a/Nyeri): Avocado and coffee cooperatives cut freight costs per kg and enforce GlobalG.A.P. spray logs for EU export."
                    ),
                    keyPoints = listOf("Gross revenue is not net profit", "Traceability and grading unlock premium value chains"),
                    reviewQuestions = listOf("How do cooperatives strengthen smallholder market power?", "What records are essential for export-market buyers?"),
                    furtherReading = listOf("FAO Farm Business Management Handbook")
                )
            ),
            quiz = AcademyQuizModel(
                id = "quiz-agribusiness-profit",
                courseId = "course-agribusiness-profit",
                title = "Agribusiness & Export Readiness Assessment",
                passingScorePct = 70,
                questions = listOf(
                    AcademyQuizQuestionModel("q-biz-1", AcademyQuestionType.MULTIPLE_CHOICE, "If 1 acre costs KES 40,000 to grow and yields 2,000 kg, what is the break-even selling price per kg?", listOf(AcademyQuizOptionModel("a", "KES 10/kg"), AcademyQuizOptionModel("b", "KES 20/kg"), AcademyQuizOptionModel("c", "KES 40/kg")), recommendedLessonId = "lesson-biz-1"),
                    AcademyQuizQuestionModel("q-biz-2", AcademyQuestionType.TRUE_FALSE, "True or False: Sorting produce by quality grade on-farm helps protect Grade 1 prices from being discounted to lowest-grade rates.", listOf(AcademyQuizOptionModel("t", "True"), AcademyQuizOptionModel("f", "False")), recommendedLessonId = "lesson-biz-1")
                )
            )
        ),

        // F. SUSTAINABLE AGRICULTURE
        AcademyCourseModel(
            id = "course-sustainable-resilience",
            slug = "sustainable-climate-resilient-farming",
            title = "Sustainable Agriculture, Agroforestry, IPM & Climate Adaptation",
            description = "Covers all 8 sustainability topics: sustainable farming practices, agroforestry, crop rotation, conservation agriculture, Integrated Pest Management (IPM), biodiversity, climate adaptation and responsible resource management.",
            categorySlug = "sustainable-ag",
            categoryName = "Sustainable Agriculture",
            difficultyLevel = "Intermediate",
            objectives = listOf(
                "Integrate nitrogen-fixing trees (agroforestry) and legume cover crops into farm boundaries",
                "Apply minimum-tillage conservation agriculture and 3-family crop rotation",
                "Implement the IPM pyramid while protecting pollinators and farm biodiversity"
            ),
            estimatedDurationMinutes = 35,
            instructorName = "Dr. Grace Mutua",
            instructorCredentials = "Agroecology & Climate Resilience Researcher • CGIAR / ICRAF Alumni",
            passingScorePct = 70,
            publicationStatus = "Published",
            references = listOf(
                AcademyReferenceSpec("Conservation Agriculture & Agroforestry Field Guide", "CGIAR / ICRAF", "https://www.cgiar.org", "2025-10-22", "2026-02-01", "World Agroforestry & CGIAR", "AgriSmart Curriculum Board", "Approved"),
                AcademyReferenceSpec("Farmer Field School IPM & Pollinator Protection", "FAO", "https://www.fao.org", "2025-09-14", "2026-02-01", "FAO Agroecology Team", "AgriSmart Curriculum Board", "Approved")
            ),
            lessons = listOf(
                AcademyLessonModel(
                    id = "lesson-sust-1",
                    moduleTitle = "Module 1: Agroforestry, Conservation Ag & IPM",
                    title = "Conservation Agriculture, Agroforestry, IPM & Climate Adaptation",
                    summary = "Three pillars of conservation agriculture, tree-crop integration, biodiversity and responsible resource stewardship.",
                    durationMinutes = 20,
                    writtenContent = "Conservation agriculture rests on three linked practices: minimum soil disturbance, permanent organic soil cover (mulch/cover crops), and diverse crop rotation across botanical families. Adding agroforestry trees (Grevillea, Calliandra, Gliricidia, fruit trees) provides windbreaks, fodder, shade and soil carbon while Push-Pull/IPM strips shelter ladybirds, parasitic wasps and bees—making farms far more resilient to erratic rains and heat.",
                    diagramSteps = listOf("Minimum Soil Disturbance", "Permanent Mulch / Cover Crops", "3-Family Crop Rotation", "Agroforestry & Pollinator Borders", "Targeted IPM Only When Needed"),
                    steps = listOf(
                        "Never burn crop residues—retain mulch or compost safely.",
                        "Rotate botanical families (e.g., Cereal -> Legume -> Brassica -> Solanaceae).",
                        "Plant flowering strips and keep agrochemical applications off flowering crops during bee foraging hours."
                    ),
                    practicalExamples = listOf(
                        "Kenya (Western & Rift Valley): Maize-Desmodium-Napier Push-Pull systems suppress Striga weed and stemborers while producing dairy fodder.",
                        "International (Brazil/Canada): Zero-till cover cropping drastically reduces wind and water soil loss."
                    ),
                    keyPoints = listOf("Protect beneficial insects before spraying", "Diversity buffers climate and market shocks"),
                    reviewQuestions = listOf("What are the three core pillars of conservation agriculture?", "Why avoid broad-spectrum sprays during crop flowering?"),
                    furtherReading = listOf("FAO Conservation Agriculture Principles", "CGIAR Agroforestry Handbook")
                )
            ),
            quiz = AcademyQuizModel(
                id = "quiz-sustainable-resilience",
                courseId = "course-sustainable-resilience",
                title = "Sustainable Agriculture Assessment",
                passingScorePct = 70,
                questions = listOf(
                    AcademyQuizQuestionModel("q-sust-1", AcademyQuestionType.MULTIPLE_CHOICE, "Which combination represents the 3 core principles of Conservation Agriculture?", listOf(AcademyQuizOptionModel("a", "Minimum soil disturbance, permanent soil cover, and diverse crop rotation"), AcademyQuizOptionModel("b", "Burning stover, deep daily ploughing, and monocropping"), AcademyQuizOptionModel("c", "Leaving soil bare year-round")), recommendedLessonId = "lesson-sust-1"),
                    AcademyQuizQuestionModel("q-sust-2", AcademyQuestionType.TRUE_FALSE, "True or False: Planting flowering border strips like marigolds or coriander helps shelter beneficial predator insects and pollinators.", listOf(AcademyQuizOptionModel("t", "True"), AcademyQuizOptionModel("f", "False")), recommendedLessonId = "lesson-sust-1")
                )
            )
        )
    )

    val answerKeys: Map<String, AcademyQuizAnswerKey> = mapOf(
        "q-crop-1" to AcademyQuizAnswerKey(correctOptionId = "b", explanation = "Transplanting in cool late afternoon lowers transpiration water loss while roots settle overnight."),
        "q-crop-2" to AcademyQuizAnswerKey(correctOptionId = "f", explanation = "False: Grains above 13% moisture develop mould and mycotoxins inside sealed airtight bags."),
        "q-crop-3" to AcademyQuizAnswerKey(matchingMap = mapOf("Nursery Hardening" to "Gradually reduce shade 5 days before planting", "Grain Storage" to "Dry to ≤13% moisture", "Tomato Harvest" to "Pick early morning in ventilated crates"), explanation = "Each stage reduces transplant shock, grain spoilage and bruising."),
        "q-crop-4" to AcademyQuizAnswerKey(acceptedKeywords = listOf("13", "12", "≤13", "13%"), explanation = "Grain should be dried to 13% moisture or lower before sealing in hermetic storage."),
        "q-crop-5" to AcademyQuizAnswerKey(correctOptionId = "s1", explanation = "Morning root-zone watering and raised drainage beds stop root waterlogging and wet-leaf blight spread."),
        "q-liv-1" to AcademyQuizAnswerKey(correctOptionId = "c", explanation = "A 14–21 day isolation period gives latent infections time to surface before entering the main herd."),
        "q-liv-2" to AcademyQuizAnswerKey(correctOptionId = "f", explanation = "False: Always contact a licensed veterinarian for animal illness, fever or sudden mortality."),
        "q-liv-3" to AcademyQuizAnswerKey(correctOptionId = "s1", explanation = "Suspected mastitis requires milking affected cows last, hygiene separation and prompt veterinary guidance."),
        "q-sw-1" to AcademyQuizAnswerKey(correctOptionId = "b", explanation = "Drip irrigation cuts evaporation and leaf wetting, achieving 85–95% root-zone efficiency."),
        "q-sw-2" to AcademyQuizAnswerKey(correctOptionId = "f", explanation = "False: Low soil pH (<5.3) chemically locks phosphorus until soil acidity is corrected."),
        "q-sw-3" to AcademyQuizAnswerKey(acceptedKeywords = listOf("0-20", "0–20", "20"), explanation = "0–20 cm represents the primary active root zone for most annual crops."),
        "q-tech-1" to AcademyQuizAnswerKey(correctOptionId = "a", explanation = "Soil moisture probes guide irrigation by real root-zone tension rather than rigid guesswork."),
        "q-tech-2" to AcademyQuizAnswerKey(correctOptionId = "f", explanation = "False: AI output must be checked against local field conditions and extension expertise."),
        "q-biz-1" to AcademyQuizAnswerKey(correctOptionId = "b", explanation = "Break-even price = Total Cost (40,000) ÷ Total Yield (2,000 kg) = KES 20/kg."),
        "q-biz-2" to AcademyQuizAnswerKey(correctOptionId = "t", explanation = "True: On-farm grading separates premium Grade 1 lots from lower-priced seconds."),
        "q-sust-1" to AcademyQuizAnswerKey(correctOptionId = "a", explanation = "Conservation agriculture combines minimal tillage, permanent organic soil cover and diverse rotation."),
        "q-sust-2" to AcademyQuizAnswerKey(correctOptionId = "t", explanation = "True: Beneficial insects and pollinators thrive with diverse flowering habitat.")
    )
}
