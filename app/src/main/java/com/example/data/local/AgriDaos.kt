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

    @Query("SELECT * FROM disease_reports WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DiseaseReportEntity?

    @Query("DELETE FROM disease_reports WHERE id = :id")
    suspend fun deleteById(id: Long)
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
}

