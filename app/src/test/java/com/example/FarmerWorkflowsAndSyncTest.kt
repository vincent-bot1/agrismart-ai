package com.example

import com.example.data.catalog.LearningAcademyCourses
import com.example.data.catalog.PrioritySeverity
import com.example.data.catalog.WorkflowLinker
import com.example.data.export.QrCodeEncoder
import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyEnrollmentEntity
import com.example.data.local.AcademyLessonStateEntity
import com.example.data.local.AppLanguage
import com.example.data.local.CropHarvestEntity
import com.example.data.local.FarmActivityEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.sync.OfflineSyncManager
import com.example.i18n.AppStringsExtended
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FarmerWorkflowsAndSyncTest {

    @Test
    fun qrCodeEncoder_generatesValidSquareMatrixWithFinderPatterns() {
        val url = "https://agrismart-ai-three.vercel.app/verify/AGRI-ACAD-2026-0042"
        val matrix = QrCodeEncoder.encode(url)
        val size = matrix.size

        assertTrue("QR version must be between 21 and 41 modules", size in 21..41)
        assertTrue("QR matrix must be square", matrix.all { it.size == size })
        assertEquals("QR version size must match 4*V+17", 0, (size - 17) % 4)

        // Verify top-left 7x7 finder outer border and 3x3 center are dark
        for (i in 0 until 7) {
            assertTrue(matrix[0][i])
            assertTrue(matrix[6][i])
            assertTrue(matrix[i][0])
            assertTrue(matrix[i][6])
        }
        assertTrue(matrix[3][3])
        assertFalse(matrix[1][1])

        // Deterministic output
        val matrix2 = QrCodeEncoder.encode(url)
        assertTrue(matrix.indices.all { r -> matrix[r].contentEquals(matrix2[r]) })
    }

    @Test
    fun qrCodeEncoder_handlesLongPayloadsWithoutCrashing() {
        val veryLong = "https://example.com/" + "X".repeat(250)
        val matrix = QrCodeEncoder.encode(veryLong)
        assertEquals(41, matrix.size)
    }

    @Test
    fun workflowLinker_mapsDiseaseFindingsToValidCatalogCourses() {
        val validCourseIds = LearningAcademyCourses.allCourses.map { it.id }.toSet()

        val blight = WorkflowLinker.linkDiseaseToModules("Tomatoes", "Possible Early Blight")
        assertTrue(blight.recommendedCourseId in validCourseIds)
        assertEquals("Scouting", blight.suggestedTaskCategory)
        assertTrue(blight.marketplaceSearchQuery.contains("fungicide", ignoreCase = true))

        val pest = WorkflowLinker.linkDiseaseToModules("Maize", "Fall Armyworm pest damage")
        assertTrue(pest.recommendedCourseId in validCourseIds)
        assertTrue(pest.marketplaceSearchQuery.contains("trap", ignoreCase = true))

        val nutrient = WorkflowLinker.linkDiseaseToModules("Beans", "Nitrogen deficiency chlorosis")
        assertTrue(nutrient.recommendedCourseId in validCourseIds)
        assertEquals("Fertilizer", nutrient.suggestedTaskCategory)
    }

    @Test
    fun workflowLinker_buildsHarvestListingDraftCorrectly() {
        val harvest = CropHarvestEntity(
            farmName = "Green Valley",
            plotName = "Block B",
            cropName = "Tomatoes",
            variety = "Money Maker",
            expectedYieldKg = 300.0,
            actualYieldKg = 285.0,
            yieldUnit = "kg",
            qualityGrade = "Grade A",
            storageLocation = "Cool Crate Shed",
            seasonLabel = "2026 Season A"
        )
        val draft = WorkflowLinker.buildHarvestListingDraft(harvest)
        assertTrue(draft.title.contains("Tomatoes"))
        assertTrue(draft.title.contains("Grade A"))
        assertEquals(285.0, draft.quantity, 0.01)
        assertEquals("kg", draft.unit)
        assertTrue(draft.description.contains("Block B"))
    }

    @Test
    fun workflowLinker_computesAcademyStreakAndDailyPriorities() {
        val dayMs = 86_400_000L
        val now = 1_760_000_000_000L
        val states = listOf(
            AcademyLessonStateEntity(lessonId = "l1", courseId = "c1", isCompleted = true, lastViewedMillis = now),
            AcademyLessonStateEntity(lessonId = "l2", courseId = "c1", isCompleted = true, lastViewedMillis = now - dayMs),
            AcademyLessonStateEntity(lessonId = "l3", courseId = "c1", isCompleted = true, lastViewedMillis = now - 2 * dayMs)
        )
        assertEquals(3, WorkflowLinker.calculateAcademyStreakDays(states, now))

        val priorities = WorkflowLinker.buildDailyPriorities(
            activities = listOf(
                FarmActivityEntity(
                    cropName = "Maize",
                    title = "Top dress",
                    category = "Fertilizer",
                    scheduledDateMillis = now - dayMs,
                    isCompleted = false
                )
            ),
            careRemindersDue = 2,
            cropHealthReportsCount = 1,
            enrollments = listOf(
                AcademyEnrollmentEntity(courseId = "c1", courseTitle = "Soil Health", status = "active", progressPct = 50)
            ),
            lessonStates = states,
            certificates = listOf(
                AcademyCertificateEntity(
                    certificateRef = "AGRI-1",
                    courseId = "c0",
                    courseTitle = "Intro",
                    learnerDisplayName = "Amina",
                    completionDate = "2026-01-10",
                    verificationCode = "ABCD",
                    verificationUrl = "https://agrismart-ai-three.vercel.app/verify/AGRI-1",
                    status = "issued"
                )
            ),
            pendingSyncOps = listOf(
                PendingSyncEntity(
                    idempotencyKey = "k1",
                    endpoint = "academy",
                    action = "enroll",
                    label = "Enroll",
                    payloadJson = "{}",
                    status = OfflineSyncManager.STATUS_FAILED,
                    retryCount = 1,
                    updatedAtMillis = now
                )
            ),
            nowMillis = now
        )
        assertEquals(4, priorities.size)
        assertEquals(PrioritySeverity.SYNC, priorities.first().severity)
        assertTrue(priorities.any { it.id == "overdue_tasks" && it.severity == PrioritySeverity.URGENT })
    }

    @Test
    fun offlineSyncManager_backoffAndConflictClassificationWork() {
        val now = 10_000_000L
        assertEquals(OfflineSyncManager.STATUS_CONFLICT, OfflineSyncManager.classifyFailureStatus("HTTP 409 Conflict: duplicate record"))
        assertEquals(OfflineSyncManager.STATUS_FAILED, OfflineSyncManager.classifyFailureStatus("SocketTimeoutException"))

        assertEquals(0L, OfflineSyncManager.backoffDelayMs(0))
        assertTrue(OfflineSyncManager.backoffDelayMs(2) > OfflineSyncManager.backoffDelayMs(1))
        assertEquals(OfflineSyncManager.MAX_BACKOFF_MS, OfflineSyncManager.backoffDelayMs(50))

        val failedOp = PendingSyncEntity(
            idempotencyKey = "k_fail",
            endpoint = "academy",
            action = "enroll",
            label = "Enroll",
            payloadJson = "{}",
            status = OfflineSyncManager.STATUS_FAILED,
            retryCount = 1,
            updatedAtMillis = now - 5_000L
        )
        assertFalse(OfflineSyncManager.isEligibleForRetry(failedOp, now, force = false))
        assertTrue(OfflineSyncManager.isEligibleForRetry(failedOp, now, force = true))

        val conflictOp = failedOp.copy(status = OfflineSyncManager.STATUS_CONFLICT)
        assertFalse(OfflineSyncManager.isEligibleForRetry(conflictOp, now, force = true))

        val summary = OfflineSyncManager.summarize(listOf(failedOp, conflictOp))
        assertEquals(2, summary.totalCount)
        assertEquals(1, summary.failedCount)
        assertEquals(1, summary.conflictCount)
        assertTrue(summary.hasIssues)
    }

    @Test
    fun extendedStrings_allSevenLanguagesAreComplete() {
        for (lang in AppLanguage.entries) {
            val s = AppStringsExtended.get(lang)
            assertTrue("dailyPrioritiesTitle blank for $lang", s.dailyPrioritiesTitle.isNotBlank())
            assertTrue("exportPdfCert blank for $lang", s.exportPdfCert.isNotBlank())
            assertTrue("listOnMarketplace blank for $lang", s.listOnMarketplace.isNotBlank())
            assertTrue("syncRetryAction blank for $lang", s.syncRetryAction.isNotBlank())
            assertTrue("addFollowUpTask blank for $lang", s.addFollowUpTask.isNotBlank())
            assertTrue("enrollAction blank for $lang", s.enrollAction.isNotBlank())
            assertTrue("courseQuizLabel blank for $lang", s.courseQuizLabel.isNotBlank())
        }
    }
}
