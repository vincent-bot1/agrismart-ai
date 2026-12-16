package com.example.data.catalog

import com.example.data.local.AppLanguage

enum class AcademyDifficulty(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

enum class AcademyQuestionType(val apiKey: String, val label: String) {
    MULTIPLE_CHOICE("multiple_choice", "Multiple Choice"),
    TRUE_FALSE("true_false", "True or False"),
    MATCHING("matching", "Matching"),
    SHORT_ANSWER("short_answer", "Short Answer"),
    SCENARIO("scenario", "Scenario")
}

enum class AcademyContentStatus(val label: String) {
    DRAFT("Draft"),
    PENDING_REVIEW("Pending review"),
    APPROVED("Approved"),
    PUBLISHED("Published"),
    ARCHIVED("Archived")
}

data class AcademyCategorySpec(
    val slug: String,
    val name: String,
    val description: String,
    val topics: List<String>
)

data class AcademyReferenceSpec(
    val referenceTitle: String,
    val sourceOrganization: String,
    val sourceUrl: String,
    val publicationDate: String,
    val reviewDate: String,
    val author: String,
    val reviewer: String,
    val verificationStatus: String = "Approved"
)

data class AcademyMediaSpec(
    val mediaType: String, // image | diagram | video | audio | document
    val title: String,
    val urlOrKey: String,
    val licenseAttribution: String,
    val captionText: String,
    val transcriptText: String,
    val durationLabel: String = ""
)

data class AcademyTableSpec(
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

data class AcademyTranslationSpec(
    val languageCode: String,
    val title: String,
    val summary: String,
    val keyPointsNote: String,
    val technicalTermsVerified: Boolean = true
)

data class AcademyLessonModel(
    val id: String,
    val moduleTitle: String,
    val title: String,
    val summary: String,
    val durationMinutes: Int,
    val writtenContent: String,
    val diagramSteps: List<String>,
    val table: AcademyTableSpec? = null,
    val steps: List<String>,
    val practicalExamples: List<String>,
    val keyPoints: List<String>,
    val reviewQuestions: List<String>,
    val furtherReading: List<String>,
    val media: List<AcademyMediaSpec> = emptyList(),
    val references: List<AcademyReferenceSpec> = emptyList(),
    val translations: Map<String, AcademyTranslationSpec> = emptyMap(),
    val publicationStatus: String = "Published",
    val isAiDraft: Boolean = false
)

data class AcademyQuizOptionModel(
    val id: String,
    val label: String,
    val matchPairKey: String = ""
)

data class AcademyQuizQuestionModel(
    val id: String,
    val type: AcademyQuestionType,
    val prompt: String,
    val options: List<AcademyQuizOptionModel> = emptyList(),
    val matchingTargets: List<String> = emptyList(),
    val recommendedLessonId: String = "",
    val points: Int = 1
)

data class AcademyQuizAnswerKey(
    val correctOptionId: String = "",
    val matchingMap: Map<String, String> = emptyMap(),
    val acceptedKeywords: List<String> = emptyList(),
    val explanation: String = ""
)

data class AcademyQuizModel(
    val id: String,
    val courseId: String,
    val title: String,
    val passingScorePct: Int = 70,
    val maxAttempts: Int = 5,
    val randomizeQuestions: Boolean = true,
    val questions: List<AcademyQuizQuestionModel>
)

data class AcademyCourseModel(
    val id: String,
    val slug: String,
    val title: String,
    val description: String,
    val categorySlug: String,
    val categoryName: String,
    val difficultyLevel: String,
    val objectives: List<String>,
    val estimatedDurationMinutes: Int,
    val instructorName: String,
    val instructorCredentials: String,
    val passingScorePct: Int = 70,
    val isFeatured: Boolean = false,
    val publicationStatus: String = "Published",
    val isAiAssistedDraft: Boolean = false,
    val lessons: List<AcademyLessonModel>,
    val quiz: AcademyQuizModel,
    val references: List<AcademyReferenceSpec>
)

data class AcademyLearningPathSpec(
    val slug: String,
    val title: String,
    val description: String,
    val targetLevel: String,
    val interestTag: String,
    val courseIds: List<String>,
    val isCustom: Boolean = false
)

data class QuizGradingResult(
    val scorePct: Int,
    val pointsEarned: Int,
    val pointsTotal: Int,
    val passed: Boolean,
    val feedbackItems: List<QuizQuestionFeedback>
)

data class QuizQuestionFeedback(
    val questionId: String,
    val prompt: String,
    val isCorrect: Boolean,
    val explanation: String,
    val recommendedLessonId: String
)

object LearningAcademyCatalog {

    const val PLATFORM_CERT_DISCLAIMER =
        "Platform Certificate Notice: This is an AgriSmart AI Learning Academy certificate of course completion. It is not a government-recognized qualification or formal university accreditation."

    val categories: List<AcademyCategorySpec> = listOf(
        AcademyCategorySpec(
            slug = "crop-farming",
            name = "Crop Farming",
            description = "End-to-end field & horticultural production from land preparation to safe storage.",
            topics = listOf(
                "Introduction to crop farming", "Land preparation", "Seed selection",
                "Seed germination", "Nursery management", "Transplanting", "Plant spacing",
                "Soil preparation", "Crop nutrition", "Water management", "Weed management",
                "Pest identification", "Crop disease awareness", "Harvesting",
                "Post-harvest handling", "Crop storage"
            )
        ),
        AcademyCategorySpec(
            slug = "livestock-farming",
            name = "Livestock Farming",
            description = "Humane husbandry, housing, feeding, biosecurity and veterinary care awareness.",
            topics = listOf(
                "Dairy farming", "Beef production", "Poultry farming", "Goat farming",
                "Sheep farming", "Pig farming", "Fish farming", "Animal housing",
                "Feeding and nutrition", "Animal welfare", "Preventive health management",
                "Breeding fundamentals", "Production record management", "Veterinary-care awareness"
            )
        ),
        AcademyCategorySpec(
            slug = "soil-water",
            name = "Soil and Water Management",
            description = "Soil testing, fertility, composting, conservation, rainwater harvesting and irrigation.",
            topics = listOf(
                "Soil types", "Soil testing", "Soil fertility", "Composting",
                "Organic matter", "Soil conservation", "Erosion prevention",
                "Rainwater harvesting", "Irrigation methods", "Water conservation"
            )
        ),
        AcademyCategorySpec(
            slug = "modern-agtech",
            name = "Modern Agricultural Technology",
            description = "Smart farming, precision tools, educational drone overview, sensors, AI and greenhouses.",
            topics = listOf(
                "Smart farming", "Precision agriculture", "Agricultural drones: educational overview",
                "Farm sensors", "Digital farm records", "AI in agriculture",
                "Agricultural data analysis", "Greenhouse technology", "Climate-smart agriculture"
            )
        ),
        AcademyCategorySpec(
            slug = "agri-business",
            name = "Agricultural Business",
            description = "Farm budgeting, profitability, marketing, cooperatives, value chains and exports.",
            topics = listOf(
                "Farm budgeting", "Farm profitability", "Produce marketing",
                "Agricultural value chains", "Farm business planning", "Agricultural cooperatives",
                "Supply-chain management", "Agricultural entrepreneurship", "Export-market fundamentals"
            )
        ),
        AcademyCategorySpec(
            slug = "sustainable-ag",
            name = "Sustainable Agriculture",
            description = "Agroforestry, crop rotation, conservation agriculture, IPM, biodiversity and resilience.",
            topics = listOf(
                "Sustainable farming practices", "Agroforestry", "Crop rotation",
                "Conservation agriculture", "Integrated pest management", "Biodiversity",
                "Climate adaptation", "Responsible resource management"
            )
        )
    )

    val tutorStarterQuestions: List<String> = listOf(
        "How do I start growing tomatoes?",
        "What is crop rotation?",
        "How do I understand soil pH?",
        "What is the difference between drip and sprinkler irrigation?",
        "How do farmers manage common crop pests?",
        "How do I start a poultry farm?",
        "How can I organize farm expenses?",
        "How does climate change affect farming?"
    )

    val presetLearningPaths: List<AcademyLearningPathSpec> = listOf(
        AcademyLearningPathSpec("path-beginner-crop", "Beginner Crop Farmer", "Build core confidence from land prep, seed selection, spacing and basic post-harvest care.", "Beginner", "Crop Farming", listOf("course-crop-foundations", "course-soil-water-core")),
        AcademyLearningPathSpec("path-commercial-veg", "Commercial Vegetable Farmer", "High-value horticulture, nursery care, drip irrigation and market-led harvesting.", "Intermediate", "Crop Farming", listOf("course-crop-foundations", "course-soil-water-core", "course-modern-agtech")),
        AcademyLearningPathSpec("path-dairy", "Dairy Farming Fundamentals", "Clean housing, balanced rations, silage planning, mastitis prevention and herd records.", "Beginner", "Livestock Farming", listOf("course-livestock-fundamentals", "course-agribusiness-profit")),
        AcademyLearningPathSpec("path-poultry", "Poultry Farming Fundamentals", "Brooding hygiene, biosecurity footbaths, vaccination awareness and egg/meat margins.", "Beginner", "Livestock Farming", listOf("course-livestock-fundamentals", "course-agribusiness-profit")),
        AcademyLearningPathSpec("path-soil", "Soil Management Specialist", "Sampling 0–20 cm cores, pH correction, thermophilic composting and erosion control.", "Intermediate", "Soil and Water Management", listOf("course-soil-water-core", "course-sustainable-resilience")),
        AcademyLearningPathSpec("path-irrigation", "Irrigation and Water Management", "Rainwater harvesting, gravity drip hydraulics, mulching and evapotranspiration scheduling.", "Intermediate", "Soil and Water Management", listOf("course-soil-water-core", "course-modern-agtech")),
        AcademyLearningPathSpec("path-agribusiness", "Agricultural Business Development", "Gross margins, break-even pricing, cooperative aggregation and export standards.", "Intermediate", "Agricultural Business", listOf("course-agribusiness-profit", "course-crop-foundations")),
        AcademyLearningPathSpec("path-smart-ai", "Smart Farming and AI", "Digital records, soil sensors, greenhouse climate control, data-driven decisions and AI ethics.", "Advanced", "Modern Agricultural Technology", listOf("course-modern-agtech", "course-agribusiness-profit")),
        AcademyLearningPathSpec("path-sustainable", "Sustainable Agriculture", "Agroforestry, conservation tillage, Integrated Pest Management and biodiversity protection.", "Intermediate", "Sustainable Agriculture", listOf("course-sustainable-resilience", "course-soil-water-core"))
    )

    val reputableSources: List<String> = listOf(
        "FAO (Food and Agriculture Organization)",
        "KALRO (Kenya Agricultural & Livestock Research Organization)",
        "CGIAR (Global Agricultural Research Partnership)",
        "Recognized Universities (Egerton / JKUAT / Wageningen)",
        "Ministry / Government Agricultural Departments",
        "Independent Agricultural Research Organizations"
    )

    fun recommendPaths(
        interests: Set<String>,
        experienceLevel: String,
        publishedCourses: List<AcademyCourseModel>
    ): List<AcademyLearningPathSpec> {
        val publishedIds = publishedCourses.filter { it.publicationStatus == "Published" }.map { it.id }.toSet()
        return presetLearningPaths
            .map { path -> path.copy(courseIds = path.courseIds.filter { it in publishedIds }) }
            .filter { it.courseIds.isNotEmpty() }
            .sortedByDescending { path ->
                var score = 0
                if (interests.any { path.title.contains(it, ignoreCase = true) || path.interestTag.contains(it, ignoreCase = true) }) score += 3
                if (path.targetLevel.equals(experienceLevel, ignoreCase = true)) score += 2
                score
            }
    }

    fun evaluateQuizOffline(
        quiz: AcademyQuizModel,
        answerKeys: Map<String, AcademyQuizAnswerKey>,
        selectedOptions: Map<String, String>,
        matchingSelections: Map<String, Map<String, String>>,
        shortAnswers: Map<String, String>
    ): QuizGradingResult {
        var earned = 0
        var total = 0
        val items = mutableListOf<QuizQuestionFeedback>()
        for (q in quiz.questions) {
            total += q.points
            val key = answerKeys[q.id]
            val correct = when (q.type) {
                AcademyQuestionType.SHORT_ANSWER -> {
                    val ans = shortAnswers[q.id].orEmpty().trim().lowercase()
                    ans.isNotBlank() && (key?.acceptedKeywords?.any { kw -> ans.contains(kw.lowercase()) } == true)
                }
                AcademyQuestionType.MATCHING -> {
                    val pairs = matchingSelections[q.id].orEmpty()
                    val expected = key?.matchingMap.orEmpty()
                    expected.isNotEmpty() && expected.all { (k, v) -> pairs[k].equals(v, ignoreCase = true) }
                }
                else -> selectedOptions[q.id] == key?.correctOptionId
            }
            if (correct) earned += q.points
            items.add(
                QuizQuestionFeedback(
                    questionId = q.id,
                    prompt = q.prompt,
                    isCorrect = correct,
                    explanation = key?.explanation ?: "Review the linked lesson section for complete steps.",
                    recommendedLessonId = q.recommendedLessonId
                )
            )
        }
        val pct = if (total > 0) ((earned * 100.0) / total).toInt() else 0
        return QuizGradingResult(
            scorePct = pct,
            pointsEarned = earned,
            pointsTotal = total,
            passed = pct >= quiz.passingScorePct,
            feedbackItems = items
        )
    }

    fun canIssueCertificate(
        course: AcademyCourseModel,
        completedLessonIds: Set<String>,
        passedQuizIds: Set<String>
    ): Boolean {
        val publishedLessonIds = course.lessons.filter { it.publicationStatus == "Published" }.map { it.id }
        if (publishedLessonIds.isEmpty()) return false
        val allLessonsDone = publishedLessonIds.all { it in completedLessonIds }
        val quizPassed = course.quiz.questions.isEmpty() || course.quiz.id in passedQuizIds
        return allLessonsDone && quizPassed
    }

    fun buildOfflineTutorGuidance(
        question: String,
        level: String,
        language: AppLanguage,
        country: String,
        region: String,
        courses: List<AcademyCourseModel>
    ): String {
        val q = question.lowercase()
        val matchedCourse = courses.firstOrNull {
            it.publicationStatus == "Published" &&
                (q.contains("tomato") && it.categorySlug == "crop-farming" ||
                    q.contains("soil") && it.categorySlug == "soil-water" ||
                    q.contains("drip") && it.categorySlug == "soil-water" ||
                    q.contains("poultry") && it.categorySlug == "livestock-farming" ||
                    q.contains("expense") && it.categorySlug == "agri-business" ||
                    q.contains("climate") && it.categorySlug == "sustainable-ag" ||
                    q.contains("pest") && it.categorySlug == "sustainable-ag")
        } ?: courses.firstOrNull { it.publicationStatus == "Published" }

        val langNote = if (language == AppLanguage.SWAHILI) {
            "Lugha: Kiswahili / English — Maelezo haya yamerekebishwa kwa kiwango cha $level."
        } else {
            "Level: $level • Context: $region, $country • Language: ${language.displayName}"
        }

        val coreBody = when {
            "tomato" in q -> """
                1. Nursery & Seedbed: Start certified tomato seed in raised trays/nurseries for 25–30 days with insect netting.
                2. Transplanting & Spacing: Transplant late afternoon into well-drained soil with 60 cm x 45 cm spacing and stake/trellis early.
                3. Water & Nutrition: Irrigate at the root zone (drip preferred) to keep foliage dry against Early/Late Blight.
                Practical Example ($region): Test 0.125 acre first with a gravity drip line and mulch before scaling up.
            """.trimIndent()
            "soil" in q || "ph" in q -> """
                1. What Soil pH Measures: Soil acidity/alkalinity on a 0–14 scale. Most food crops prefer pH 5.5–7.0.
                2. Why It Matters: Below pH 5.3, phosphorus binds with aluminium/iron and becomes unavailable even after applying fertilizer.
                3. Sampling Method: Collect 10–15 topsoil cores (0–20 cm) in a clean bucket for accredited lab analysis before liming.
            """.trimIndent()
            "drip" in q || "sprinkler" in q || "irrigat" in q -> """
                1. Drip Irrigation: Delivers slow drops directly to roots (40–60% water savings, drier leaves, lower fungal disease risk, needs screen/disc filtration).
                2. Sprinkler Irrigation: Simulates rainfall over broad fields (good for pasture, cereals or germination, higher evaporation in midday wind, wets foliage).
                3. Practical Rule: Use early morning irrigation (6–9 AM) and mulch beds to cut evaporation.
            """.trimIndent()
            "poultry" in q -> """
                1. Biosecurity First: Build a well-ventilated draft-free coop, add a disinfectant footbath at the door, and isolate new birds for 21 days.
                2. Brooding & Feed: Keep chicks warm, dry and clean with balanced starter ration and fresh water before scaling flock size.
                3. Veterinary Care: Follow local Ministry / veterinary vaccination schedules (e.g., Newcastle & Gumboro).
            """.trimIndent()
            "expense" in q || "budget" in q || "profit" in q -> """
                1. Separate Cashbooks: Keep farm working capital separate from household expenses.
                2. Track Variable vs Fixed Costs: Log seed, fertilizer, casual labour, transport and packaging per crop block.
                3. Break-Even Formula: Total Cost ÷ Expected Marketable Harvest = Minimum Price Needed to Avoid Loss.
            """.trimIndent()
            else -> """
                1. Core Concept ($level): Break every farm decision into site observation (soil, water, climate), timely input planning, and weekly field scouting.
                2. Rotation & Prevention: Rotate plant families across seasons, conserve soil organic matter, and inspect crops/animals early each morning.
                3. Record Keeping: Log dates, costs and outcomes so each season improves on verified local results.
            """.trimIndent()
        }

        return buildString {
            appendLine("AI-Generated Educational Guidance (Offline Fallback)")
            appendLine(langNote)
            appendLine()
            appendLine(coreBody)
            appendLine()
            appendLine("Established vs. General Suggestions:")
            appendLine("• Established practice: Soil pH testing, crop family rotation, root-zone watering and 21-day livestock quarantine reduce avoidable losses.")
            appendLine("• Uncertainty notice: Specific fertilizer rates, variety maturity days and veterinary prescriptions vary by local altitude, season and lab results—confirm with your local extension officer or veterinarian.")
            appendLine()
            appendLine("Quick Comprehension Check:")
            appendLine("• Which single observation on your farm would you check first before applying this lesson?")
            if (matchedCourse != null) {
                appendLine("• Recommended Academy Course: ${matchedCourse.title} (${matchedCourse.difficultyLevel})")
            }
        }
    }
}
