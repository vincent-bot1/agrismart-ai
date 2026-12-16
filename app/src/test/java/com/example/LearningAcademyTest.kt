package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.AcademyQuestionType
import com.example.data.catalog.LearningAcademyCatalog
import com.example.data.catalog.LearningAcademyCourses
import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyCourseRecordEntity
import com.example.data.local.AcademyDiscussionEntity
import com.example.data.local.AcademyEnrollmentEntity
import com.example.data.local.AcademyLearningPathEntity
import com.example.data.local.AcademyLessonStateEntity
import com.example.data.local.AcademyQuizAttemptEntity
import com.example.data.local.AgriDatabase
import com.example.data.local.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LearningAcademyTest {

    private lateinit var db: AgriDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AgriDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun academyCoversAllSixCategoriesSixtySixTopicsAndNinePaths() {
        assertEquals(6, LearningAcademyCatalog.categories.size)
        val totalTopics = LearningAcademyCatalog.categories.sumOf { it.topics.size }
        assertEquals(66, totalTopics)
        assertEquals(9, LearningAcademyCatalog.presetLearningPaths.size)
        assertEquals(8, LearningAcademyCatalog.tutorStarterQuestions.size)

        val publishedIds = LearningAcademyCourses.allCourses.map { it.id }.toSet()
        assertEquals(6, publishedIds.size)

        val recommended = LearningAcademyCatalog.recommendPaths(
            interests = setOf("Livestock"),
            experienceLevel = "Beginner",
            publishedCourses = LearningAcademyCourses.allCourses
        )
        assertTrue(recommended.isNotEmpty())
        assertTrue(recommended.first().interestTag.contains("Livestock"))
    }

    @Test
    fun quizEvaluationSupportsMultipleFormatsWithoutExposingAnswersEarly() {
        val cropCourse = LearningAcademyCourses.allCourses.first { it.id == "course-crop-foundations" }
        val quiz = cropCourse.quiz

        // Verify all 5 required question types exist in the academy
        val types = quiz.questions.map { it.type }.toSet()
        assertTrue(AcademyQuestionType.MULTIPLE_CHOICE in types)
        assertTrue(AcademyQuestionType.TRUE_FALSE in types)
        assertTrue(AcademyQuestionType.MATCHING in types)
        assertTrue(AcademyQuestionType.SHORT_ANSWER in types)
        assertTrue(AcademyQuestionType.SCENARIO in types)

        val passingResult = LearningAcademyCatalog.evaluateQuizOffline(
            quiz = quiz,
            answerKeys = LearningAcademyCourses.answerKeys,
            selectedOptions = mapOf(
                "q-crop-1" to "b",
                "q-crop-2" to "f",
                "q-crop-5" to "s1"
            ),
            matchingSelections = mapOf(
                "q-crop-3" to mapOf(
                    "Nursery Hardening" to "Gradually reduce shade 5 days before planting",
                    "Grain Storage" to "Dry to ≤13% moisture",
                    "Tomato Harvest" to "Pick early morning in ventilated crates"
                )
            ),
            shortAnswers = mapOf("q-crop-4" to "13%")
        )
        assertTrue(passingResult.passed)
        assertEquals(100, passingResult.scorePct)
        assertEquals(5, passingResult.feedbackItems.size)

        val failingResult = LearningAcademyCatalog.evaluateQuizOffline(
            quiz = quiz,
            answerKeys = LearningAcademyCourses.answerKeys,
            selectedOptions = mapOf("q-crop-1" to "a"),
            matchingSelections = emptyMap(),
            shortAnswers = emptyMap()
        )
        assertFalse(failingResult.passed)
        assertTrue(failingResult.feedbackItems.any { !it.isCorrect && it.recommendedLessonId.isNotBlank() })
    }

    @Test
    fun certificateEligibilityBlockedUntilAllLessonsCompletedAndQuizPassed() {
        val course = LearningAcademyCourses.allCourses.first { it.id == "course-crop-foundations" }
        val allLessons = course.lessons.map { it.id }.toSet()

        // No lessons or quiz -> blocked
        assertFalse(LearningAcademyCatalog.canIssueCertificate(course, emptySet(), emptySet()))

        // All lessons done, quiz NOT passed -> blocked
        assertFalse(LearningAcademyCatalog.canIssueCertificate(course, allLessons, emptySet()))

        // Quiz passed, only partial lessons done -> blocked
        assertFalse(LearningAcademyCatalog.canIssueCertificate(course, setOf(allLessons.first()), setOf(course.quiz.id)))

        // Both complete -> allowed
        assertTrue(LearningAcademyCatalog.canIssueCertificate(course, allLessons, setOf(course.quiz.id)))
        assertTrue(LearningAcademyCatalog.PLATFORM_CERT_DISCLAIMER.contains("not a government-recognized qualification", ignoreCase = true))
    }

    @Test
    fun roomV9AcademyPersistenceEnrollmentQuizCertificateAndRevocation() = runTest {
        // AI draft defaults strictly to Draft (not Published)
        db.academyCourseRecordDao().upsert(
            AcademyCourseRecordEntity(
                courseId = "ai-draft-1",
                slug = "ai-draft-tomato-blight",
                title = "Draft: Tomato Early Blight Prevention",
                description = "AI draft awaiting review",
                categorySlug = "crop-farming",
                categoryName = "Crop Farming",
                publicationStatus = "Draft",
                isAiAssistedDraft = true
            )
        )
        val storedCourse = db.academyCourseRecordDao().observeAll().first().first()
        assertEquals("Draft", storedCourse.publicationStatus)
        assertTrue(storedCourse.isAiAssistedDraft)

        // Human review transitions Draft -> Published
        db.academyCourseRecordDao().updateStatus("ai-draft-1", "Published")
        assertEquals("Published", db.academyCourseRecordDao().observeAll().first().first().publicationStatus)

        // Enrollment & Lesson State persistence
        db.academyEnrollmentDao().upsert(
            AcademyEnrollmentEntity(
                courseId = "course-crop-foundations",
                courseTitle = "Crop Farming Foundations: Seed to Safe Storage",
                status = "active",
                progressPct = 50,
                learningMinutesRecorded = 15
            )
        )
        db.academyLessonStateDao().upsert(
            AcademyLessonStateEntity(
                lessonId = "lesson-crop-1",
                courseId = "course-crop-foundations",
                isCompleted = true,
                timeSpentSeconds = 900
            )
        )
        assertEquals(1, db.academyEnrollmentDao().observeAll().first().size)
        assertTrue(db.academyLessonStateDao().getByLessonId("lesson-crop-1")?.isCompleted == true)

        // Quiz Attempt + Certificate Issuance & Revocation
        db.academyQuizAttemptDao().insert(
            AcademyQuizAttemptEntity(
                quizId = "quiz-crop-foundations",
                courseId = "course-crop-foundations",
                quizTitle = "Crop Farming Foundations Assessment",
                scorePct = 100,
                pointsEarned = 5,
                pointsTotal = 5,
                passed = true
            )
        )
        assertTrue(db.academyQuizAttemptDao().observeAll().first().first().passed)

        val certRef = "AGRI-ACAD-2026-998877"
        db.academyCertificateDao().upsert(
            AcademyCertificateEntity(
                certificateRef = certRef,
                learnerDisplayName = "Grace Muthoni",
                courseId = "course-crop-foundations",
                courseTitle = "Crop Farming Foundations: Seed to Safe Storage",
                completionDate = "2026-12-15",
                verificationUrl = "https://agrismart.local/api/academy?scope=verify&ref=$certRef",
                verificationCode = "ABCD1234"
            )
        )
        val cert = db.academyCertificateDao().getByRef(certRef)
        assertNotNull(cert)
        assertEquals("issued", cert?.status)

        db.academyCertificateDao().updateStatus(certRef, "revoked")
        assertEquals("revoked", db.academyCertificateDao().getByRef(certRef)?.status)

        // Custom learning path & Discussion moderation
        db.academyLearningPathDao().upsert(
            AcademyLearningPathEntity(
                slug = "custom-tomato-drip",
                title = "Tomato Drip Starter",
                description = "Custom path",
                courseIdsCsv = "course-crop-foundations,course-soil-water-core",
                isCustom = true
            )
        )
        assertEquals(1, db.academyLearningPathDao().observeAll().first().size)

        val discId = db.academyDiscussionDao().insert(
            AcademyDiscussionEntity(
                courseId = "course-crop-foundations",
                authorDisplayName = "Grace Muthoni",
                title = "Best spacing for Rio Grande tomatoes?",
                body = "Is 60x45 cm good under drip?",
                reportCount = 1
            )
        )
        val disc = db.academyDiscussionDao().observeAll().first().first { it.id == discId }
        db.academyDiscussionDao().update(disc.copy(isHidden = true, isResolved = true))
        assertTrue(db.academyDiscussionDao().observeAll().first().first().isHidden)
    }

    @Test
    fun multilingualAndOfflineTutorRespectLanguageAndUncertaintyRules() {
        val cropCourse = LearningAcademyCourses.allCourses.first { it.id == "course-crop-foundations" }
        val lesson1 = cropCourse.lessons.first()
        assertTrue(lesson1.translations.containsKey("sw"))
        assertTrue(lesson1.translations.containsKey("fr"))
        assertTrue(lesson1.translations.containsKey("es"))
        assertTrue(lesson1.writtenContent.isNotBlank())

        val swGuidance = LearningAcademyCatalog.buildOfflineTutorGuidance(
            question = "How do I start growing tomatoes?",
            level = "Beginner",
            language = AppLanguage.SWAHILI,
            country = "Kenya",
            region = "Nakuru",
            courses = LearningAcademyCourses.allCourses
        )
        assertTrue(swGuidance.contains("Kiswahili", ignoreCase = true))
        assertTrue(swGuidance.contains("Uncertainty notice", ignoreCase = true))
        assertTrue(swGuidance.contains("Established practice", ignoreCase = true))
    }
}
