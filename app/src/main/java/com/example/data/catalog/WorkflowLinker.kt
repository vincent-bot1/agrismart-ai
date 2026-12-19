package com.example.data.catalog

import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyEnrollmentEntity
import com.example.data.local.AcademyLessonStateEntity
import com.example.data.local.CropHarvestEntity
import com.example.data.local.FarmActivityEntity
import com.example.data.local.PendingSyncEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiseaseLinkedActions(
    val recommendedCourseId: String,
    val recommendedCourseTitle: String,
    val suggestedTaskTitle: String,
    val suggestedTaskCategory: String,
    val marketplaceSearchQuery: String,
    val marketplaceLabel: String
)

data class HarvestListingDraft(
    val title: String,
    val category: String,
    val quantity: Double,
    val unit: String,
    val qualityGrade: String,
    val harvestDateLabel: String,
    val description: String
)

enum class PrioritySeverity { URGENT, ACTION, LEARNING, SYNC }

data class DailyActionPriority(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetRoute: String,
    val severity: PrioritySeverity,
    val badge: String
)

/**
 * Pure cross-module connector linking Disease ID, Farm Planner, Learning Academy,
 * Marketplace, and Home daily priorities. Kept UI-free so it is fast to unit-test.
 */
object WorkflowLinker {

    fun linkDiseaseToModules(cropName: String, possibleIssue: String): DiseaseLinkedActions {
        val text = "$cropName $possibleIssue".lowercase()
        val cropClean = cropName.trim().ifBlank { "Crop" }
        val issueClean = possibleIssue.trim().ifBlank { "crop health issue" }

        return when {
            text.contains("deficien") || text.contains("chlorosis") || text.contains("yellow") && text.contains("nitrogen") || text.contains("ph") ->
                DiseaseLinkedActions(
                    recommendedCourseId = "course-soil-water-core",
                    recommendedCourseTitle = "Soil Health, Composting & Precision Water Management",
                    suggestedTaskTitle = "Soil test & compost top-dress for $cropClean",
                    suggestedTaskCategory = "Fertilizer",
                    marketplaceSearchQuery = "compost lime",
                    marketplaceLabel = "Soil & Nutrition Inputs"
                )
            text.contains("blight") || text.contains("fung") || text.contains("mildew") || text.contains("rust") || text.contains("rot") || text.contains("spot") ->
                DiseaseLinkedActions(
                    recommendedCourseId = "course-sustainable-resilience",
                    recommendedCourseTitle = "Sustainable Agriculture, Agroforestry, IPM & Climate Adaptation",
                    suggestedTaskTitle = "Scout $cropClean for $issueClean & remove infected leaves",
                    suggestedTaskCategory = "Scouting",
                    marketplaceSearchQuery = "copper fungicide",
                    marketplaceLabel = "Crop Protection Inputs"
                )
            text.contains("pest") || text.contains("borer") || text.contains("aphid") || text.contains("armyworm") || text.contains("whitefly") || text.contains("mite") ->
                DiseaseLinkedActions(
                    recommendedCourseId = "course-sustainable-resilience",
                    recommendedCourseTitle = "Sustainable Agriculture, Agroforestry, IPM & Climate Adaptation",
                    suggestedTaskTitle = "Inspect $cropClean traps & IPM barriers for $issueClean",
                    suggestedTaskCategory = "Scouting",
                    marketplaceSearchQuery = "sticky traps neem",
                    marketplaceLabel = "IPM & Pest Control"
                )
            text.contains("wilt") || text.contains("drought") || text.contains("water") || text.contains("scorch") ->
                DiseaseLinkedActions(
                    recommendedCourseId = "course-soil-water-core",
                    recommendedCourseTitle = "Soil Health, Composting & Precision Water Management",
                    suggestedTaskTitle = "Check root-zone moisture & mulch $cropClean plot",
                    suggestedTaskCategory = "Irrigation",
                    marketplaceSearchQuery = "drip irrigation",
                    marketplaceLabel = "Irrigation Supplies"
                )
            else ->
                DiseaseLinkedActions(
                    recommendedCourseId = "course-crop-foundations",
                    recommendedCourseTitle = "Crop Farming Foundations: Seed to Safe Storage",
                    suggestedTaskTitle = "Follow up inspection on $cropClean ($issueClean)",
                    suggestedTaskCategory = "Scouting",
                    marketplaceSearchQuery = cropClean,
                    marketplaceLabel = "Seeds & Crop Supplies"
                )
        }
    }

    fun buildHarvestListingDraft(harvest: CropHarvestEntity): HarvestListingDraft {
        val qty = (harvest.actualYieldKg ?: harvest.expectedYieldKg ?: 100.0).coerceAtLeast(1.0)
        val unit = harvest.yieldUnit.ifBlank { "kg" }
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(harvest.harvestDateMillis))
        val matchedCategory = MarketplaceCatalog.PRODUCE_CATEGORIES_22.firstOrNull { cat ->
            harvest.cropName.contains(cat, ignoreCase = true) || cat.contains(harvest.cropName, ignoreCase = true)
        } ?: "Fresh Vegetables"
        val varietySuffix = if (harvest.variety.isNotBlank()) " (${harvest.variety})" else ""
        return HarvestListingDraft(
            title = "${harvest.cropName}$varietySuffix — ${harvest.qualityGrade}",
            category = matchedCategory,
            quantity = qty,
            unit = unit,
            qualityGrade = harvest.qualityGrade.ifBlank { "Grade A" },
            harvestDateLabel = dateStr,
            description = buildString {
                append("Fresh harvest from ${harvest.plotName.ifBlank { harvest.farmName }}.")
                if (harvest.storageLocation.isNotBlank()) append(" Stored at ${harvest.storageLocation}.")
                if (harvest.seasonLabel.isNotBlank()) append(" Season: ${harvest.seasonLabel}.")
            }
        )
    }

    fun calculateAcademyStreakDays(
        lessonStates: List<AcademyLessonStateEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (lessonStates.isEmpty()) return 0
        val activeDays = lessonStates.map { it.lastViewedMillis / 86_400_000L }.toSet()
        var cursor = nowMillis / 86_400_000L
        if (cursor !in activeDays) cursor -= 1
        var streak = 0
        while (cursor in activeDays) {
            streak++
            cursor--
        }
        return streak
    }

    fun buildDailyPriorities(
        activities: List<FarmActivityEntity>,
        careRemindersDue: Int,
        cropHealthReportsCount: Int,
        enrollments: List<AcademyEnrollmentEntity>,
        lessonStates: List<AcademyLessonStateEntity>,
        certificates: List<AcademyCertificateEntity>,
        pendingSyncOps: List<PendingSyncEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DailyActionPriority> {
        val list = mutableListOf<DailyActionPriority>()

        // 1. Offline sync issues take visibility so no farmer loses data
        val failedOrConflict = pendingSyncOps.count { it.status == "FAILED" || it.status == "CONFLICT" }
        val pendingCount = pendingSyncOps.count { it.status == "PENDING" }
        if (failedOrConflict > 0 || pendingCount > 0) {
            list.add(
                DailyActionPriority(
                    id = "sync_queue",
                    title = if (failedOrConflict > 0) "$failedOrConflict sync issue(s) need attention" else "$pendingCount change(s) queued offline",
                    subtitle = "Tap to retry or review offline cloud sync status",
                    targetRoute = "my_farm",
                    severity = PrioritySeverity.SYNC,
                    badge = if (failedOrConflict > 0) "SYNC" else "OFFLINE"
                )
            )
        }

        // 2. Overdue farm planner tasks
        val overdueTasks = activities.filter { !it.isCompleted && it.scheduledDateMillis < nowMillis }
        if (overdueTasks.isNotEmpty()) {
            val first = overdueTasks.first()
            list.add(
                DailyActionPriority(
                    id = "overdue_tasks",
                    title = "${overdueTasks.size} farm task(s) overdue",
                    subtitle = "Next: ${first.title} (${first.cropName})",
                    targetRoute = "planner",
                    severity = PrioritySeverity.URGENT,
                    badge = "DUE"
                )
            )
        }

        // 3. Livestock preventive care due
        if (careRemindersDue > 0) {
            list.add(
                DailyActionPriority(
                    id = "vet_care",
                    title = "$careRemindersDue livestock care reminder(s) due",
                    subtitle = "Review vaccinations and health checks in Health Centre",
                    targetRoute = "health_centre",
                    severity = PrioritySeverity.URGENT,
                    badge = "VET"
                )
            )
        }

        // 4. Recent plant health checks -> offer linked learning/monitoring
        if (cropHealthReportsCount > 0) {
            list.add(
                DailyActionPriority(
                    id = "plant_followup",
                    title = "Monitor $cropHealthReportsCount saved plant inspection(s)",
                    subtitle = "Re-check leaves and add follow-up notes or Marketplace inputs",
                    targetRoute = "disease_id",
                    severity = PrioritySeverity.ACTION,
                    badge = "HEALTH"
                )
            )
        }

        // 5. Academy continuation or new enrollment
        val activeCourse = enrollments.firstOrNull { it.status == "active" && it.progressPct < 100 }
        val streak = calculateAcademyStreakDays(lessonStates, nowMillis)
        val issuedCerts = certificates.count { it.status == "issued" }
        if (activeCourse != null) {
            list.add(
                DailyActionPriority(
                    id = "continue_course",
                    title = "Continue: ${activeCourse.courseTitle}",
                    subtitle = "${activeCourse.progressPct}% complete • ${streak}d streak • $issuedCerts cert(s)",
                    targetRoute = "academy",
                    severity = PrioritySeverity.LEARNING,
                    badge = "LEARN"
                )
            )
        } else {
            list.add(
                DailyActionPriority(
                    id = "start_course",
                    title = "Grow skills in Learning Academy",
                    subtitle = "${LearningAcademyCourses.allCourses.size} structured courses • $issuedCerts certificate(s) earned",
                    targetRoute = "academy",
                    severity = PrioritySeverity.LEARNING,
                    badge = "ACADEMY"
                )
            )
        }

        return list.take(4)
    }
}
