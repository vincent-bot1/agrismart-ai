package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "farm_crops")
data class FarmCropEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropName: String,
    val variety: String,
    val plotName: String,
    val areaAcres: Double,
    val plantingDateMillis: Long,
    val expectedHarvestDays: Int,
    val growthStage: String,
    val notes: String,
    val plantingMethod: String = "Direct Seeding",
    val irrigationMethod: String = "Rainfed",
    val status: String = "Active" // Active, Harvested
)

@Entity(tableName = "farm_activities")
data class FarmActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropName: String,
    val title: String,
    val category: String,
    val scheduledDateMillis: Long,
    val isCompleted: Boolean = false,
    val reminderEnabled: Boolean = true,
    val notes: String = ""
)

@Entity(tableName = "farm_financials")
data class FarmFinancialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // EXPENSE or INCOME
    val category: String,
    val title: String,
    val amountKes: Double,
    val dateMillis: Long,
    val notes: String = ""
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean,
    val quizScore: Int,
    val totalQuestions: Int,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_lessons")
data class SavedLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val content: String,
    val language: String,
    val sourceCitation: String = "AgriSmart AI Teacher",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "crop_recommendations")
data class CropRecommendationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val country: String,
    val county: String,
    val soilType: String,
    val waterAvailability: String,
    val budgetKes: Double,
    val recommendedCrop: String,
    val suitabilityScore: Int,
    val scoreExplanation: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "knowledge_articles")
data class KnowledgeArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slug: String,
    val title: String,
    val category: String,
    val description: String,
    val fullLesson: String,
    val language: String = "en",
    val sourceOrganization: String,
    val sourceUrl: String,
    val verificationStatus: String = "Reference Cited — Pending Local Review",
    val lastReviewedDate: String = "2026-01-15",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "disease_reports")
data class DiseaseReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropName: String,
    val imageUriString: String?,
    val possibleIssue: String,
    val confidenceLabel: String,
    val visibleSymptoms: String,
    val nextSteps: String,
    val symptomStarted: String = "",
    val wateringInfo: String = "",
    val recentActivities: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user or assistant
    val text: String,
    val language: String, // en or sw
    val isPlaceholderNotice: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val authorName: String,
    val authorLocation: String,
    val category: String,
    val title: String,
    val body: String,
    val imageUriString: String? = null,
    val likesCount: Int = 0,
    val reportedCount: Int = 0,
    val reportReason: String = "",
    val isHiddenByMod: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_comments")
data class CommunityCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: Long,
    val authorName: String,
    val text: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "market_entries")
data class MarketEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val commodity: String,
    val category: String, // Crop or Livestock
    val marketLocation: String,
    val wholesalePriceKes: Double,
    val retailPriceKes: Double,
    val unit: String,
    val trend: String, // UP, DOWN, STABLE
    val buyerInfo: String,
    val sourceLabel: String, // Sample Reference or Farmer Submitted
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_courses")
data class CustomCourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val trackName: String,
    val level: String, // Beginner, Intermediate, Advanced
    val sourceCitation: String,
    val explanation: String,
    val practicalExample: String,
    val swahiliSummary: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "expert_referrals")
data class ExpertReferralEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropName: String,
    val region: String,
    val summary: String,
    val status: String = "Prepared for Extension Officer",
    val createdAtMillis: Long = System.currentTimeMillis()
)
