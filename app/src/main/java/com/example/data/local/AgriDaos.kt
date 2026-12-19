package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmCropDao {
    @Query("SELECT * FROM farm_crops ORDER BY plantingDateMillis DESC")
    fun observeAll(): Flow<List<FarmCropEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(crop: FarmCropEntity): Long

    @Update
    suspend fun update(crop: FarmCropEntity)

    @Query("UPDATE farm_crops SET growthStage = :stage, status = :status WHERE id = :id")
    suspend fun updateStageAndStatus(id: Long, stage: String, status: String)

    @Query("UPDATE farm_crops SET growthStage = :stage, status = :status, waterUsageLiters = :waterLiters, actualYieldKg = :actualYieldKg, harvestNotes = :harvestNotes WHERE id = :id")
    suspend fun updateStageAndHarvest(
        id: Long,
        stage: String,
        status: String,
        waterLiters: Double,
        actualYieldKg: Double?,
        harvestNotes: String
    )

    @Query("SELECT * FROM farm_crops WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FarmCropEntity?

    @Query("DELETE FROM farm_crops WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FarmLocationDao {
    @Query("SELECT * FROM farm_locations ORDER BY isPrimary DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<FarmLocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(farm: FarmLocationEntity): Long

    @Query("UPDATE farm_locations SET isPrimary = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setPrimary(id: Long)

    @Query("SELECT * FROM farm_locations WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FarmLocationEntity?

    @Query("DELETE FROM farm_locations WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SavedPlantingPlanDao {
    @Query("SELECT * FROM saved_planting_plans ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<SavedPlantingPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plan: SavedPlantingPlanEntity): Long

    @Query("DELETE FROM saved_planting_plans WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FarmActivityDao {
    @Query("SELECT * FROM farm_activities ORDER BY isCompleted ASC, scheduledDateMillis ASC")
    fun observeAll(): Flow<List<FarmActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(activity: FarmActivityEntity): Long

    @Update
    suspend fun update(activity: FarmActivityEntity)

    @Query("UPDATE farm_activities SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("SELECT * FROM farm_activities WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FarmActivityEntity?

    @Query("DELETE FROM farm_activities WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FarmFinancialDao {
    @Query("SELECT * FROM farm_financials ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<FarmFinancialEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FarmFinancialEntity): Long

    @Query("SELECT * FROM farm_financials WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FarmFinancialEntity?

    @Query("DELETE FROM farm_financials WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress")
    fun observeAll(): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: LessonProgressEntity)
}

@Dao
interface SavedLessonDao {
    @Query("SELECT * FROM saved_lessons ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<SavedLessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lesson: SavedLessonEntity): Long

    @Query("SELECT * FROM saved_lessons WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavedLessonEntity?

    @Query("DELETE FROM saved_lessons WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CropRecommendationDao {
    @Query("SELECT * FROM crop_recommendations ORDER BY createdAtMillis DESC LIMIT 20")
    fun observeAll(): Flow<List<CropRecommendationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<CropRecommendationRecordEntity>)

    @Query("DELETE FROM crop_recommendations")
    suspend fun clearAll()
}

@Dao
interface KnowledgeArticleDao {
    @Query("SELECT * FROM knowledge_articles ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<KnowledgeArticleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(article: KnowledgeArticleEntity): Long

    @Query("UPDATE knowledge_articles SET verificationStatus = :status, lastReviewedDate = :reviewedDate WHERE id = :id")
    suspend fun updateVerification(id: Long, status: String, reviewedDate: String)

    @Query("SELECT * FROM knowledge_articles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): KnowledgeArticleEntity?

    @Query("DELETE FROM knowledge_articles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DiseaseReportDao {
    @Query("SELECT * FROM disease_reports ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<DiseaseReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: DiseaseReportEntity): Long

    @Query("UPDATE disease_reports SET status = :status, followUpNotes = :followUpNotes WHERE id = :id")
    suspend fun updateFollowUp(id: Long, status: String, followUpNotes: String)

    @Query("UPDATE disease_reports SET farmerClarificationAnswer = :answer WHERE id = :id")
    suspend fun updateClarificationAnswer(id: Long, answer: String)

    @Query("UPDATE disease_reports SET assessmentSource = :source, expertReviewNotes = :notes, status = :status WHERE id = :id")
    suspend fun updateExpertReview(id: Long, source: String, notes: String, status: String)

    @Query("SELECT * FROM disease_reports WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DiseaseReportEntity?

    @Query("DELETE FROM disease_reports WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HealthKnowledgeDao {
    @Query("SELECT * FROM health_knowledge ORDER BY CASE WHEN verificationStatus = 'pending_review' THEN 0 ELSE 1 END, title ASC")
    fun observeAll(): Flow<List<HealthKnowledgeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HealthKnowledgeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<HealthKnowledgeEntity>)

    @Query("UPDATE health_knowledge SET verificationStatus = :status, lastReviewedDate = :reviewedDate WHERE id = :id")
    suspend fun updateVerification(id: Long, status: String, reviewedDate: String)

    @Query("SELECT COUNT(*) FROM health_knowledge")
    suspend fun count(): Int

    @Query("DELETE FROM health_knowledge WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LivestockAnimalDao {
    @Query("SELECT * FROM livestock_animals ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<LivestockAnimalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(animal: LivestockAnimalEntity): Long

    @Query("UPDATE livestock_animals SET healthStatus = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM livestock_animals WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LivestockHealthReportDao {
    @Query("SELECT * FROM livestock_health_reports ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<LivestockHealthReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: LivestockHealthReportEntity): Long

    @Query("UPDATE livestock_health_reports SET status = :status, followUpNotes = :followUpNotes WHERE id = :id")
    suspend fun updateFollowUp(id: Long, status: String, followUpNotes: String)

    @Query("UPDATE livestock_health_reports SET assessmentSource = :source, expertReviewNotes = :notes, status = :status WHERE id = :id")
    suspend fun updateExpertReview(id: Long, source: String, notes: String, status: String)

    @Query("DELETE FROM livestock_health_reports WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LivestockCareRecordDao {
    @Query("SELECT * FROM livestock_care_records ORDER BY isCompleted ASC, COALESCE(dueDateMillis, createdAtMillis) ASC")
    fun observeAll(): Flow<List<LivestockCareRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: LivestockCareRecordEntity): Long

    @Query("UPDATE livestock_care_records SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM livestock_care_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HealthAssessmentFeedbackDao {
    @Query("SELECT * FROM health_assessment_feedback ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<HealthAssessmentFeedbackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(feedback: HealthAssessmentFeedbackEntity): Long
}

@Dao
interface AiMessageDao {
    @Query("SELECT * FROM ai_messages ORDER BY timestampMillis ASC")
    fun observeAll(): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AiMessageEntity): Long

    @Query("DELETE FROM ai_messages")
    suspend fun clearAll()
}

@Dao
interface CommunityDao {
    @Query("SELECT * FROM community_posts WHERE isHiddenByMod = 0 ORDER BY createdAtMillis DESC")
    fun observeVisiblePosts(): Flow<List<CommunityPostEntity>>

    @Query("SELECT * FROM community_posts ORDER BY reportedCount DESC, createdAtMillis DESC")
    fun observeAllPostsForAdmin(): Flow<List<CommunityPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: CommunityPostEntity): Long

    @Query("UPDATE community_posts SET likesCount = likesCount + 1 WHERE id = :postId")
    suspend fun likePost(postId: Long)

    @Query("UPDATE community_posts SET reportedCount = reportedCount + 1, reportReason = :reason WHERE id = :postId")
    suspend fun reportPost(postId: Long, reason: String)

    @Query("UPDATE community_posts SET isHiddenByMod = :hidden WHERE id = :postId")
    suspend fun setPostHidden(postId: Long, hidden: Boolean)

    @Query("UPDATE community_posts SET reportedCount = 0, reportReason = '' WHERE id = :postId")
    suspend fun clearPostReports(postId: Long)

    @Query("SELECT * FROM community_comments ORDER BY createdAtMillis ASC")
    fun observeAllComments(): Flow<List<CommunityCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommunityCommentEntity): Long
}

@Dao
interface MarketEntryDao {
    @Query("SELECT * FROM market_entries ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<MarketEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MarketEntryEntity): Long

    @Query("DELETE FROM market_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CustomCourseDao {
    @Query("SELECT * FROM custom_courses ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CustomCourseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(course: CustomCourseEntity): Long

    @Query("DELETE FROM custom_courses WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ExpertReferralDao {
    @Query("SELECT * FROM expert_referrals ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ExpertReferralEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(referral: ExpertReferralEntity): Long
}

@Dao
interface FarmLivestockDao {
    @Query("SELECT * FROM farm_livestock ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<FarmLivestockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(livestock: FarmLivestockEntity): Long

    @Update
    suspend fun update(livestock: FarmLivestockEntity)

    @Query("SELECT * FROM farm_livestock WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FarmLivestockEntity?

    @Query("DELETE FROM farm_livestock WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AppNotificationDao {
    @Query("SELECT * FROM app_notifications ORDER BY createdAtMillis DESC LIMIT 60")
    fun observeAll(): Flow<List<AppNotificationEntity>>

    @Query("SELECT COUNT(*) FROM app_notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT * FROM app_notifications WHERE dedupeKey = :dedupeKey LIMIT 1")
    suspend fun getByDedupeKey(dedupeKey: String): AppNotificationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: AppNotificationEntity): Long

    @Query("UPDATE app_notifications SET isRead = :isRead WHERE id = :id")
    suspend fun setRead(id: Long, isRead: Boolean)

    @Query("UPDATE app_notifications SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query("DELETE FROM app_notifications WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface StoredFileDao {
    @Query("SELECT * FROM stored_files ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<StoredFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(file: StoredFileEntity): Long

    @Query("DELETE FROM stored_files WHERE objectKey = :objectKey")
    suspend fun deleteByObjectKey(objectKey: String)

    @Query("UPDATE stored_files SET processingStatus = :status, processingNotes = :notes WHERE objectKey = :objectKey")
    suspend fun updateValidationStatus(objectKey: String, status: String, notes: String)
}

@Dao
interface FarmPlotDao {
    @Query("SELECT * FROM farm_plots ORDER BY layoutRow ASC, layoutCol ASC, createdAtMillis DESC")
    fun observeAll(): Flow<List<FarmPlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plot: FarmPlotEntity): Long

    @Update
    suspend fun update(plot: FarmPlotEntity)

    @Query("DELETE FROM farm_plots WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface IrrigationLogDao {
    @Query("SELECT * FROM irrigation_logs ORDER BY loggedAtMillis DESC")
    fun observeAll(): Flow<List<IrrigationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: IrrigationLogEntity): Long

    @Query("DELETE FROM irrigation_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SoilTestDao {
    @Query("SELECT * FROM soil_tests ORDER BY testDateMillis DESC")
    fun observeAll(): Flow<List<SoilTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(test: SoilTestEntity): Long

    @Query("DELETE FROM soil_tests WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FarmIncomeSaleDao {
    @Query("SELECT * FROM farm_income_sales ORDER BY saleDateMillis DESC")
    fun observeAll(): Flow<List<FarmIncomeSaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sale: FarmIncomeSaleEntity): Long

    @Query("DELETE FROM farm_income_sales WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CropHarvestDao {
    @Query("SELECT * FROM crop_harvests ORDER BY harvestDateMillis DESC")
    fun observeAll(): Flow<List<CropHarvestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(harvest: CropHarvestEntity): Long

    @Query("DELETE FROM crop_harvests WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FarmAssetDao {
    @Query("SELECT * FROM farm_assets ORDER BY COALESCE(nextMaintenanceMillis, createdAtMillis) ASC")
    fun observeAll(): Flow<List<FarmAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(asset: FarmAssetEntity): Long

    @Update
    suspend fun update(asset: FarmAssetEntity)

    @Query("DELETE FROM farm_assets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AssetMaintenanceDao {
    @Query("SELECT * FROM asset_maintenance_logs ORDER BY serviceDateMillis DESC")
    fun observeAll(): Flow<List<AssetMaintenanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AssetMaintenanceEntity): Long

    @Query("DELETE FROM asset_maintenance_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MarketplaceProfileDao {
    @Query("SELECT * FROM marketplace_profiles LIMIT 1")
    fun observeProfile(): Flow<MarketplaceProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: MarketplaceProfileEntity)
}

@Dao
interface MarketplaceListingDao {
    @Query("SELECT * FROM marketplace_listings ORDER BY isFeatured DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<MarketplaceListingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(listing: MarketplaceListingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(listings: List<MarketplaceListingEntity>)

    @Update
    suspend fun update(listing: MarketplaceListingEntity)

    @Query("DELETE FROM marketplace_listings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM marketplace_listings WHERE isMine = 0 AND remoteId != ''")
    suspend fun clearRemoteFeed()

    @Query("SELECT * FROM marketplace_listings WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getByRemoteId(remoteId: String): MarketplaceListingEntity?
}

@Dao
interface BuyerRequirementDao {
    @Query("SELECT * FROM buyer_requirements ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<BuyerRequirementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(requirement: BuyerRequirementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(requirements: List<BuyerRequirementEntity>)

    @Query("DELETE FROM buyer_requirements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM buyer_requirements WHERE isMine = 0 AND remoteId != ''")
    suspend fun clearRemoteFeed()

    @Query("SELECT * FROM buyer_requirements WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getByRemoteId(remoteId: String): BuyerRequirementEntity?
}

@Dao
interface SupplierProfileDao {
    @Query("SELECT * FROM supplier_profiles ORDER BY CASE WHEN verificationStatus = 'Verified' THEN 0 ELSE 1 END, createdAtMillis DESC")
    fun observeAll(): Flow<List<SupplierProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(supplier: SupplierProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(suppliers: List<SupplierProfileEntity>)

    @Query("DELETE FROM supplier_profiles WHERE isMine = 0 AND remoteId != ''")
    suspend fun clearRemoteFeed()

    @Query("SELECT * FROM supplier_profiles WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getByRemoteId(remoteId: String): SupplierProfileEntity?
}

@Dao
interface MarketplaceInquiryDao {
    @Query("SELECT * FROM marketplace_inquiries ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<MarketplaceInquiryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(inquiry: MarketplaceInquiryEntity): Long

    @Update
    suspend fun update(inquiry: MarketplaceInquiryEntity)

    @Query("SELECT * FROM marketplace_inquiries WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getByRemoteId(remoteId: String): MarketplaceInquiryEntity?
}

@Dao
interface MarketplaceOrderDao {
    @Query("SELECT * FROM marketplace_orders ORDER BY transactionDateMillis DESC")
    fun observeAll(): Flow<List<MarketplaceOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: MarketplaceOrderEntity): Long

    @Update
    suspend fun update(order: MarketplaceOrderEntity)

    @Query("SELECT * FROM marketplace_orders WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getByRemoteId(remoteId: String): MarketplaceOrderEntity?
}

@Dao
interface MarketplaceFavoriteDao {
    @Query("SELECT * FROM marketplace_favorites ORDER BY savedAtMillis DESC")
    fun observeAll(): Flow<List<MarketplaceFavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favorite: MarketplaceFavoriteEntity)

    @Query("DELETE FROM marketplace_favorites WHERE compositeKey = :compositeKey")
    suspend fun deleteByKey(compositeKey: String)

    @Query("SELECT * FROM marketplace_favorites WHERE compositeKey = :compositeKey LIMIT 1")
    suspend fun getByKey(compositeKey: String): MarketplaceFavoriteEntity?
}

@Dao
interface AcademyCourseRecordDao {
    @Query("SELECT * FROM academy_courses ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<AcademyCourseRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(course: AcademyCourseRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(courses: List<AcademyCourseRecordEntity>)

    @Query("UPDATE academy_courses SET publicationStatus = :status WHERE courseId = :courseId")
    suspend fun updateStatus(courseId: String, status: String)

    @Query("DELETE FROM academy_courses WHERE courseId = :courseId")
    suspend fun deleteById(courseId: String)
}

@Dao
interface AcademyEnrollmentDao {
    @Query("SELECT * FROM academy_enrollments ORDER BY lastActivityMillis DESC")
    fun observeAll(): Flow<List<AcademyEnrollmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(enrollment: AcademyEnrollmentEntity)

    @Query("SELECT * FROM academy_enrollments WHERE courseId = :courseId LIMIT 1")
    suspend fun getByCourseId(courseId: String): AcademyEnrollmentEntity?
}

@Dao
interface AcademyLessonStateDao {
    @Query("SELECT * FROM academy_lesson_states ORDER BY lastViewedMillis DESC")
    fun observeAll(): Flow<List<AcademyLessonStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: AcademyLessonStateEntity)

    @Query("SELECT * FROM academy_lesson_states WHERE lessonId = :lessonId LIMIT 1")
    suspend fun getByLessonId(lessonId: String): AcademyLessonStateEntity?
}

@Dao
interface AcademyQuizAttemptDao {
    @Query("SELECT * FROM academy_quiz_attempts ORDER BY attemptedAtMillis DESC")
    fun observeAll(): Flow<List<AcademyQuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attempt: AcademyQuizAttemptEntity): Long
}

@Dao
interface AcademyCertificateDao {
    @Query("SELECT * FROM academy_certificates ORDER BY issuedAtMillis DESC")
    fun observeAll(): Flow<List<AcademyCertificateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cert: AcademyCertificateEntity)

    @Query("SELECT * FROM academy_certificates WHERE certificateRef = :ref LIMIT 1")
    suspend fun getByRef(ref: String): AcademyCertificateEntity?

    @Query("SELECT * FROM academy_certificates WHERE courseId = :courseId LIMIT 1")
    suspend fun getByCourseId(courseId: String): AcademyCertificateEntity?

    @Query("UPDATE academy_certificates SET status = :status WHERE certificateRef = :ref")
    suspend fun updateStatus(ref: String, status: String)
}

@Dao
interface AcademyLearningPathDao {
    @Query("SELECT * FROM academy_learning_paths ORDER BY isCustom DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<AcademyLearningPathEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(path: AcademyLearningPathEntity)

    @Query("DELETE FROM academy_learning_paths WHERE slug = :slug")
    suspend fun deleteBySlug(slug: String)
}

@Dao
interface AcademyDiscussionDao {
    @Query("SELECT * FROM academy_discussions ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<AcademyDiscussionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(discussion: AcademyDiscussionEntity): Long

    @Update
    suspend fun update(discussion: AcademyDiscussionEntity)
}

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync_ops ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync_ops WHERE status IN ('PENDING', 'FAILED') ORDER BY createdAtMillis ASC")
    suspend fun getRetryable(): List<PendingSyncEntity>

    @Query("SELECT * FROM pending_sync_ops WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getByKey(key: String): PendingSyncEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(op: PendingSyncEntity)

    @Query("DELETE FROM pending_sync_ops WHERE idempotencyKey = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM pending_sync_ops")
    suspend fun clearAll()
}
