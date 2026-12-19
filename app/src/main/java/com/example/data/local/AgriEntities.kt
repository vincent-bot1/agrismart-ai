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
    val status: String = "Active", // Active, Harvested
    val waterUsageLiters: Double = 0.0,
    val actualYieldKg: Double? = null,
    val harvestNotes: String = ""
)

@Entity(tableName = "farm_locations")
data class FarmLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmName: String,
    val country: String,
    val region: String,
    val county: String,
    val townLocation: String = "",
    val districtLocality: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val elevationM: Double? = null,
    val sizeAcres: Double = 2.0,
    val landUnit: String = "Acres",
    val terrain: String = "Gentle Slope",
    val soilType: String = "Red Volcanic Loam",
    val waterAvailability: String = "Seasonal Rain + Tank",
    val farmingSystem: String = "Mixed Smallholder",
    val irrigationMethod: String = "Rainfed",
    val mainCrops: String = "Maize, Beans",
    val livestockCategories: String = "Poultry",
    val description: String = "",
    val isPrimary: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_planting_plans")
data class SavedPlantingPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val country: String,
    val region: String,
    val cropName: String,
    val variety: String = "Standard",
    val primaryWindow: String,
    val alternativeWindow: String,
    val landPrepGuidance: String,
    val seedPrepGuidance: String,
    val waterManagementGuidance: String,
    val seasonalNotes: String,
    val risksAndUncertainties: String,
    val explanation: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "farm_activities")
data class FarmActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropName: String,
    val title: String,
    val category: String,
    val scheduledDateMillis: Long,
    val isCompleted: Boolean = false,
    val status: String = "Pending", // Pending, In Progress, Completed, Postponed, Cancelled
    val priority: String = "Medium", // Low, Medium, High, Urgent
    val plotName: String = "Main Plot",
    val assignedMemberName: String = "",
    val seasonLabel: String = "",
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
    val farmName: String = "Main Farm",
    val cropOrActivity: String = "",
    val originalCurrency: String = "KES",
    val originalAmount: Double = amountKes,
    val receiptUriString: String = "",
    val receiptObjectKey: String = "",
    val fxRateNote: String = "KES base; reference rates 2026-03-01",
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
    val countryRelevance: String = "Global",
    val cropRelevance: String = "General",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "disease_reports")
data class DiseaseReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val cropName: String,
    val imageUriString: String?,
    val possibleIssue: String,
    val confidenceLabel: String,
    val visibleSymptoms: String,
    val nextSteps: String,
    val symptomStarted: String = "",
    val wateringInfo: String = "",
    val recentActivities: String = "",
    val growthStage: String = "Vegetative",
    val farmLocation: String = "",
    val growingConditions: String = "",
    val nutrientDeficiency: String = "",
    val environmentalStress: String = "",
    val preventionSteps: String = "",
    val uncertaintyExplanation: String = "",
    val assessmentSource: String = "ai_preliminary",
    val status: String = "under_observation",
    val followUpNotes: String = "",
    val expertReviewNotes: String = "",
    val imageObjectKey: String = "",
    val clarifyingQuestionsText: String = "",
    val farmerClarificationAnswer: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "health_knowledge")
data class HealthKnowledgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slug: String,
    val kind: String = "disease", // disease | pest
    val title: String,
    val category: String,
    val affectedCrops: String,
    val visibleSymptoms: String,
    val associatedConditions: String = "",
    val confusedWith: String = "",
    val preventionInfo: String = "",
    val safeManagementGuidance: String,
    val referenceSources: String = "Farmer Submission — Pending Verification",
    val sourceUrl: String = "",
    val verificationStatus: String = "pending_review", // approved | pending_review | rejected
    val lastReviewedDate: String = "2026-02-01",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "livestock_animals")
data class LivestockAnimalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val isGroup: Boolean = false,
    val tagOrName: String,
    val species: String,
    val breed: String = "Mixed",
    val ageLabel: String = "Adult",
    val sex: String = "Mixed",
    val headCount: Int = 1,
    val farmLocation: String = "",
    val productionCategory: String = "Mixed",
    val feedingObservations: String = "",
    val productionObservations: String = "",
    val healthStatus: String = "Routine observation",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "livestock_health_reports")
data class LivestockHealthReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val species: String,
    val animalOrGroupLabel: String,
    val appetiteChanges: String = "",
    val activityChanges: String = "",
    val visibleAbnormalities: String = "",
    val productionChanges: String = "",
    val respiratoryOrDigestive: String = "",
    val behaviorChanges: String = "",
    val otherSymptoms: String = "",
    val possibleExplanations: String,
    val educationalGuidance: String,
    val followUpQuestions: String = "",
    val urgencyCategory: String = "Arrange professional assessment",
    val vetDisclaimer: String = "AI cannot confirm animal diseases or replace a qualified veterinarian.",
    val assessmentSource: String = "ai_preliminary",
    val status: String = "under_observation",
    val followUpNotes: String = "",
    val expertReviewNotes: String = "",
    val imageUriString: String? = null,
    val imageObjectKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "livestock_care_records")
data class LivestockCareRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordType: String = "vaccination", // vaccination | vet_visit | routine_check | reminder
    val species: String,
    val animalOrGroupLabel: String,
    val title: String,
    val scheduleSource: String = "Configurable Local Veterinary Guidance",
    val providerOrVetName: String = "",
    val findingsOrNotes: String = "",
    val recommendations: String = "",
    val dueDateMillis: Long? = null,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "health_assessment_feedback")
data class HealthAssessmentFeedbackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetType: String, // crop_health | livestock_health
    val targetLocalId: Long,
    val rating: Int = 5,
    val helpful: Boolean = true,
    val reportedFailure: Boolean = false,
    val feedbackNotes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user or assistant
    val text: String,
    val language: String, // en, sw, fr, es, pt, ar, hi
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
    val sourceLabel: String, // Sample Reference, Farmer Submitted, Verified Provider
    val dataProvider: String = "AgriSmart Reference Catalog",
    val collectionDate: String = "2026-01-15",
    val verificationStatus: String = "sample_reference",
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

@Entity(tableName = "farm_livestock")
data class FarmLivestockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val species: String,
    val herdName: String,
    val headCount: Int = 1,
    val purpose: String = "Mixed",
    val housingType: String = "Semi-Intensive",
    val vaccinationNotes: String = "",
    val nextVaccinationAtMillis: Long? = null,
    val healthStatus: String = "Healthy",
    val photoObjectKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val category: String,
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val dedupeKey: String,
    val channel: String = "in_app",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "stored_files")
data class StoredFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bucket: String = "crop-photos",
    val objectKey: String,
    val fileCategory: String = "crop_photo",
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val localUriString: String = "",
    val processingStatus: String = "pending",
    val processingNotes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "farm_plots")
data class FarmPlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmName: String = "Green Valley Shamba",
    val plotName: String,
    val plotCode: String = "PLOT-A",
    val sizeValue: Double = 1.0,
    val sizeUnit: String = "Acres",
    val sizeAcres: Double = 1.0,
    val soilType: String = "Red Volcanic Loam",
    val currentCrop: String = "",
    val previousCrop: String = "",
    val rotationHistory: String = "",
    val plantingDateMillis: Long? = null,
    val expectedHarvestDateMillis: Long? = null,
    val irrigationMethod: String = "Rainfed",
    val fieldStatus: String = "Active", // Active, Fallow, Preparation, Harvested
    val layoutRow: Int = 0,
    val layoutCol: Int = 0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "irrigation_logs")
data class IrrigationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmName: String = "Green Valley Shamba",
    val plotName: String = "Main Plot",
    val cropName: String,
    val growthStage: String = "Vegetative",
    val soilType: String = "Red Volcanic Loam",
    val plotSizeAcres: Double = 1.0,
    val irrigationMethod: String = "Drip",
    val waterSource: String = "Rainwater Tank",
    val waterAppliedLiters: Double = 0.0,
    val durationMinutes: Int = 0,
    val recentRainfallMm: Double = 0.0,
    val soilMoistureObservation: String = "Moist",
    val waterAvailabilityNote: String = "Adequate",
    val measurementSource: String = "farmer_observation", // farmer_observation | estimated
    val weatherContext: String = "",
    val scheduledNextMillis: Long? = null,
    val loggedAtMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "soil_tests")
data class SoilTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmName: String = "Green Valley Shamba",
    val plotName: String = "Main Plot",
    val soilType: String = "Red Volcanic Loam",
    val phValue: Double? = null,
    val organicMatterPct: Double? = null,
    val nitrogenLevel: String = "Not tested",
    val phosphorusLevel: String = "Not tested",
    val potassiumLevel: String = "Not tested",
    val labTested: Boolean = false,
    val labOrSourceName: String = "Farmer Field Observation",
    val observations: String = "",
    val conservationPractices: String = "",
    val testDateMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "farm_income_sales")
data class FarmIncomeSaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmName: String = "Green Valley Shamba",
    val saleCategory: String = "Crop Sale", // Crop Sale, Livestock Sale, Milk Sale, Egg Sale, Other Farm Income
    val itemName: String,
    val quantity: Double = 1.0,
    val unit: String = "kg",
    val unitPriceKes: Double = 0.0,
    val totalAmountKes: Double = 0.0,
    val originalCurrency: String = "KES",
    val buyerName: String = "",
    val saleDateMillis: Long = System.currentTimeMillis(),
    val fxRateNote: String = "KES base; reference rates 2026-03-01",
    val notes: String = ""
)

@Entity(tableName = "crop_harvests")
data class CropHarvestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmName: String = "Green Valley Shamba",
    val plotName: String = "Main Plot",
    val cropName: String,
    val variety: String = "Standard",
    val seasonLabel: String = "2026 Season A",
    val areaAcres: Double = 1.0,
    val plantingDateMillis: Long? = null,
    val expectedYieldKg: Double? = null,
    val actualYieldKg: Double? = null,
    val harvestDateMillis: Long = System.currentTimeMillis(),
    val yieldUnit: String = "kg",
    val qualityGrade: String = "Grade A",
    val postHarvestLossKg: Double = 0.0,
    val storageLocation: String = "On-farm Dry Store",
    val notes: String = ""
)

@Entity(tableName = "farm_assets")
data class FarmAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetName: String,
    val assetCategory: String = "Tools",
    val assignedFarmName: String = "Green Valley Shamba",
    val assignedPlotName: String = "",
    val purchaseDateMillis: Long? = null,
    val purchaseCostKes: Double = 0.0,
    val conditionStatus: String = "Good", // Good, Needs Service, Under Repair, Out of Service
    val lastMaintenanceMillis: Long? = null,
    val nextMaintenanceMillis: Long? = null,
    val maintenanceNotes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "asset_maintenance_logs")
data class AssetMaintenanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long,
    val serviceDateMillis: Long = System.currentTimeMillis(),
    val serviceType: String = "Routine Service",
    val costKes: Double = 0.0,
    val performedBy: String = "",
    val notes: String = ""
)

@Entity(tableName = "marketplace_profiles")
data class MarketplaceProfileEntity(
    @PrimaryKey val userKey: String = "local_user",
    val displayName: String = "AgriSmart Member",
    val accountRole: String = "Farmer",
    val buyerCategory: String = "",
    val organizationName: String = "",
    val country: String = "Kenya",
    val region: String = "Nakuru",
    val preferredCurrency: String = "KES",
    val preferredUnit: String = "kg",
    val contactPreference: String = "In-App Inquiry Only",
    val publicPhone: String = "",
    val publicEmail: String = "",
    val shareContactPublicly: Boolean = false,
    val bio: String = "",
    val verificationStatus: String = "Unverified",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "marketplace_listings")
data class MarketplaceListingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val sellerId: String = "",
    val sellerDisplayName: String = "Farmer",
    val listingType: String = "produce", // produce | livestock | equipment | inputs
    val title: String,
    val category: String,
    val description: String = "",
    val availableQuantity: Double = 1.0,
    val unit: String = "kg",
    val askingPrice: Double = 0.0,
    val currency: String = "KES",
    val country: String = "Kenya",
    val region: String = "Nakuru",
    val collectionDeliveryLocation: String = "",
    val harvestDate: String = "",
    val qualityGrade: String = "Standard Commercial",
    val availabilityStatus: String = "Available",
    val contactPreference: String = "In-App Inquiry Only",
    val publicPhone: String = "",
    val verificationStatus: String = "Unverified",
    val moderationStatus: String = "pending_review",
    val isFeatured: Boolean = false,
    val imageUriString: String = "",
    val imageObjectKey: String = "",
    val isMine: Boolean = true,
    val expiresAtMillis: Long = System.currentTimeMillis() + 30L * 86_400_000L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "buyer_requirements")
data class BuyerRequirementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val buyerId: String = "",
    val buyerDisplayName: String = "Buyer",
    val buyerCategory: String = "Wholesalers",
    val productNeeded: String,
    val category: String = "Other agricultural products",
    val quantityRequired: Double = 1.0,
    val unit: String = "kg",
    val preferredPriceMin: Double? = null,
    val preferredPriceMax: Double? = null,
    val currency: String = "KES",
    val country: String = "Kenya",
    val region: String = "Nairobi",
    val deliveryPreference: String = "Buyer Collection or Delivery",
    val requiredDeliveryDate: String = "",
    val qualityRequirements: String = "",
    val additionalInfo: String = "",
    val status: String = "Open",
    val isMine: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "supplier_profiles")
data class SupplierProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val userId: String = "",
    val businessName: String,
    val description: String = "",
    val country: String = "Kenya",
    val region: String = "Nakuru",
    val contactInfo: String = "In-App Inquiry Only",
    val categoriesText: String = "",
    val websiteUrl: String = "",
    val productSummary: String = "",
    val verificationStatus: String = "Pending review",
    val photoObjectKey: String = "",
    val isMine: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "marketplace_inquiries")
data class MarketplaceInquiryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val listingRemoteId: String = "",
    val requirementRemoteId: String = "",
    val senderId: String = "",
    val recipientId: String = "",
    val senderName: String = "Member",
    val recipientName: String = "Counterparty",
    val subject: String,
    val status: String = "New",
    val latestMessage: String = "",
    val proposedQuantity: Double? = null,
    val proposedUnitPrice: Double? = null,
    val currency: String = "KES",
    val unit: String = "kg",
    val messagesJson: String = "[]",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "marketplace_orders")
data class MarketplaceOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val buyerId: String = "",
    val sellerId: String = "",
    val buyerName: String = "Buyer",
    val sellerName: String = "Seller",
    val productTitle: String,
    val quantity: Double = 1.0,
    val unit: String = "kg",
    val agreedUnitPrice: Double = 0.0,
    val currency: String = "KES",
    val totalAmount: Double = 0.0,
    val deliveryArrangement: String = "Agreed directly between parties",
    val orderStatus: String = "Agreement reached",
    val paymentStatus: String = "unverified_manual_record",
    val notes: String = "",
    val eventsText: String = "",
    val transactionDateMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "marketplace_favorites")
data class MarketplaceFavoriteEntity(
    @PrimaryKey val compositeKey: String, // e.g., listing:<id>
    val targetType: String = "listing",
    val targetId: String,
    val titleSnapshot: String,
    val subtitleSnapshot: String = "",
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_courses")
data class AcademyCourseRecordEntity(
    @PrimaryKey val courseId: String,
    val slug: String,
    val title: String,
    val description: String,
    val categorySlug: String,
    val categoryName: String,
    val difficultyLevel: String = "Beginner",
    val estimatedDurationMinutes: Int = 30,
    val instructorName: String = "AgriSmart Curriculum Team",
    val instructorCredentials: String = "",
    val passingScorePct: Int = 70,
    val publicationStatus: String = "Published",
    val isAiAssistedDraft: Boolean = false,
    val objectivesText: String = "",
    val lessonTitle: String = "",
    val lessonContent: String = "",
    val referenceOrg: String = "KALRO / FAO",
    val referenceUrl: String = "https://www.fao.org",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_enrollments")
data class AcademyEnrollmentEntity(
    @PrimaryKey val courseId: String,
    val courseTitle: String,
    val status: String = "active", // active | completed | paused
    val lastLessonId: String = "",
    val progressPct: Int = 0,
    val learningMinutesRecorded: Int = 0,
    val enrolledAtMillis: Long = System.currentTimeMillis(),
    val lastActivityMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
)

@Entity(tableName = "academy_lesson_states")
data class AcademyLessonStateEntity(
    @PrimaryKey val lessonId: String,
    val courseId: String,
    val isCompleted: Boolean = false,
    val isSaved: Boolean = false,
    val timeSpentSeconds: Int = 0,
    val lastViewedMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
)

@Entity(tableName = "academy_quiz_attempts")
data class AcademyQuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val quizId: String,
    val courseId: String,
    val quizTitle: String,
    val scorePct: Int,
    val pointsEarned: Int,
    val pointsTotal: Int,
    val passed: Boolean,
    val feedbackSummary: String = "",
    val attemptedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_certificates")
data class AcademyCertificateEntity(
    @PrimaryKey val certificateRef: String,
    val learnerDisplayName: String,
    val courseId: String,
    val courseTitle: String,
    val completionDate: String,
    val issuingPlatform: String = "AgriSmart AI Learning Academy",
    val templateKey: String = "standard_platform_completion",
    val status: String = "issued", // issued | revoked
    val verificationUrl: String = "",
    val verificationCode: String = "",
    val issuedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_learning_paths")
data class AcademyLearningPathEntity(
    @PrimaryKey val slug: String,
    val title: String,
    val description: String,
    val targetLevel: String = "Beginner",
    val interestTag: String = "Crop Farming",
    val courseIdsCsv: String = "",
    val isCustom: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_discussions")
data class AcademyDiscussionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String = "",
    val courseId: String = "",
    val lessonId: String = "",
    val authorDisplayName: String,
    val groupName: String = "General Agronomy Learners",
    val title: String,
    val body: String,
    val repliesText: String = "",
    val helpfulCount: Int = 0,
    val reportCount: Int = 0,
    val isHidden: Boolean = false,
    val isResolved: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "pending_sync_ops")
data class PendingSyncEntity(
    @PrimaryKey val idempotencyKey: String,
    val endpoint: String, // "academy" | "marketplace" | "profile" | "planner"
    val action: String,
    val label: String,
    val payloadJson: String,
    val status: String = "PENDING", // "PENDING" | "SYNCING" | "CONFLICT" | "FAILED"
    val retryCount: Int = 0,
    val lastError: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
