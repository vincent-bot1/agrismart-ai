package com.example.ui

import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.DiseaseAnalysisResult
import com.example.data.ai.HybridNeonAiRepository
import com.example.data.neon.NeonAuthResult
import com.example.data.neon.NeonClientService
import com.example.data.neon.NeonConfig
import com.example.data.catalog.CropRecommendation
import com.example.data.catalog.RecommendationInput
import com.example.data.local.AgriDatabase
import com.example.data.local.AiMessageEntity
import com.example.data.local.AppLanguage
import com.example.data.local.CommunityCommentEntity
import com.example.data.local.CommunityPostEntity
import com.example.data.local.CropRecommendationRecordEntity
import com.example.data.local.CurrencyOption
import com.example.data.local.CustomCourseEntity
import com.example.data.local.DiseaseReportEntity
import com.example.data.local.ExpertReferralEntity
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.MarketEntryEntity
import com.example.data.local.SavedLessonEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferencesRepository
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherUiState
import com.example.notifications.FarmReminderNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class AgriViewModel @JvmOverloads constructor(
    application: Application,
    private val aiRepository: AiRepository = HybridNeonAiRepository(),
    private val weatherRepository: WeatherRepository = WeatherRepository(),
    private val neonClient: NeonClientService = NeonClientService()
) : AndroidViewModel(application) {

    private val db = AgriDatabase.getInstance(application)
    private val prefsRepo = UserPreferencesRepository(application)

    val profile: StateFlow<FarmerProfile> = prefsRepo.profileFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        FarmerProfile()
    )

    val farmCrops: StateFlow<List<FarmCropEntity>> = db.farmCropDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val farmActivities: StateFlow<List<FarmActivityEntity>> = db.farmActivityDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val farmFinancials: StateFlow<List<FarmFinancialEntity>> = db.farmFinancialDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val lessonProgressMap: StateFlow<Map<String, LessonProgressEntity>> =
        db.lessonProgressDao().observeAll()
            .map { list -> list.associateBy { it.lessonId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val customCourses: StateFlow<List<CustomCourseEntity>> = db.customCourseDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val savedLessons: StateFlow<List<SavedLessonEntity>> = db.savedLessonDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val savedRecommendations: StateFlow<List<CropRecommendationRecordEntity>> =
        db.cropRecommendationDao().observeAll().stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
        )

    val knowledgeArticles: StateFlow<List<KnowledgeArticleEntity>> =
        db.knowledgeArticleDao().observeAll().stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
        )

    val diseaseReports: StateFlow<List<DiseaseReportEntity>> = db.diseaseReportDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val expertReferrals: StateFlow<List<ExpertReferralEntity>> = db.expertReferralDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val aiMessages: StateFlow<List<AiMessageEntity>> = db.aiMessageDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val visibleCommunityPosts: StateFlow<List<CommunityPostEntity>> = db.communityDao().observeVisiblePosts().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val adminAllPosts: StateFlow<List<CommunityPostEntity>> = db.communityDao().observeAllPostsForAdmin().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val commentsByPostId: StateFlow<Map<Long, List<CommunityCommentEntity>>> =
        db.communityDao().observeAllComments()
            .map { it.groupBy { c -> c.postId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val marketEntries: StateFlow<List<MarketEntryEntity>> = db.marketEntryDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _isAnalyzingDisease = MutableStateFlow(false)
    val isAnalyzingDisease: StateFlow<Boolean> = _isAnalyzingDisease.asStateFlow()

    private val _latestDiseaseResult = MutableStateFlow<DiseaseAnalysisResult?>(null)
    val latestDiseaseResult: StateFlow<DiseaseAnalysisResult?> = _latestDiseaseResult.asStateFlow()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

    private val _authStatusMessage = MutableStateFlow<String?>(null)
    val authStatusMessage: StateFlow<String?> = _authStatusMessage.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            profile
                .map { it.region to it.language }
                .distinctUntilChanged()
                .collect { (region, lang) ->
                    refreshWeather(region, lang == AppLanguage.SWAHILI)
                }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun refreshWeather(
        region: String = profile.value.region,
        isSwahili: Boolean = profile.value.language == AppLanguage.SWAHILI
    ) {
        viewModelScope.launch {
            _weatherState.value = WeatherUiState.Loading
            _weatherState.value = weatherRepository.fetchVerifiedWeather(region, isSwahili)
        }
    }

    // Profile & Preferences
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun setCurrency(currency: CurrencyOption) {
        viewModelScope.launch { prefsRepo.setCurrency(currency) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setRegion(region: String) {
        viewModelScope.launch { prefsRepo.setRegion(region) }
    }

    fun setAdminRole(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAdminRole(enabled) }
    }

    fun setAiConsent(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAiConsent(enabled) }
    }

    fun updateProfile(updated: FarmerProfile) {
        viewModelScope.launch {
            prefsRepo.updateProfile(updated)
            if (NeonConfig.isConfigured() && updated.neonUserId.isNotBlank() && updated.neonSessionToken.isNotBlank()) {
                neonClient.upsertProfileDocument(
                    userId = updated.neonUserId,
                    sessionToken = updated.neonSessionToken,
                    fullName = updated.fullName,
                    email = updated.email,
                    country = updated.country,
                    county = updated.region,
                    townLocation = updated.townLocation,
                    farmSizeAcres = updated.farmSizeAcres,
                    soilType = updated.soilType,
                    waterAvailability = updated.waterAvailability,
                    farmingBudgetKes = updated.farmingBudgetKes,
                    cropsCultivated = updated.cropsCultivated,
                    livestockKept = updated.livestockKept,
                    farmingObjectives = updated.farmingObjectives,
                    languageCode = updated.language.code,
                    experience = updated.experienceLevel,
                    interests = updated.interests,
                    aiConsent = updated.aiFarmContextConsent
                )
            }
            _snackbarMessage.value = "Farm profile updated"
        }
    }

    // Neon Auth & Postgres Sync
    fun signUpNeon(email: String, password: String, fullName: String) {
        if (_isAuthBusy.value) return
        viewModelScope.launch {
            _isAuthBusy.value = true
            when (val res = neonClient.signUp(email.trim(), password, fullName.trim())) {
                is NeonAuthResult.Success -> {
                    prefsRepo.setNeonSession(res.userId, res.email, res.sessionToken)
                    _authStatusMessage.value = "Signed in as ${res.email}"
                    _snackbarMessage.value = "Neon account created & connected"
                    syncProfileInternal(res.userId, res.sessionToken, res.email)
                }
                is NeonAuthResult.Message -> _authStatusMessage.value = res.info
                is NeonAuthResult.Error -> _authStatusMessage.value = res.reason
            }
            _isAuthBusy.value = false
        }
    }

    fun signInNeon(email: String, password: String) {
        if (_isAuthBusy.value) return
        viewModelScope.launch {
            _isAuthBusy.value = true
            when (val res = neonClient.signIn(email.trim(), password)) {
                is NeonAuthResult.Success -> {
                    prefsRepo.setNeonSession(res.userId, res.email, res.sessionToken)
                    _authStatusMessage.value = "Authenticated with Neon as ${res.email}"
                    _snackbarMessage.value = "Signed in to Neon"
                    pullCloudDataInternal(res.userId, res.sessionToken)
                }
                is NeonAuthResult.Message -> _authStatusMessage.value = res.info
                is NeonAuthResult.Error -> _authStatusMessage.value = res.reason
            }
            _isAuthBusy.value = false
        }
    }

    fun sendPasswordReset(email: String) {
        if (_isAuthBusy.value) return
        viewModelScope.launch {
            _isAuthBusy.value = true
            when (val res = neonClient.sendPasswordRecovery(email.trim())) {
                is NeonAuthResult.Message -> _authStatusMessage.value = res.info
                is NeonAuthResult.Error -> _authStatusMessage.value = res.reason
                is NeonAuthResult.Success -> Unit
            }
            _isAuthBusy.value = false
        }
    }

    fun signOutNeon() {
        val token = profile.value.neonSessionToken
        viewModelScope.launch {
            neonClient.signOut(token)
            prefsRepo.clearNeonSession()
            _authStatusMessage.value = "Signed out of Neon cloud session (local profile preserved)."
            _snackbarMessage.value = "Signed out"
        }
    }

    fun syncProfileToNeon() {
        val p = profile.value
        if (_isAuthBusy.value) return
        viewModelScope.launch {
            _isAuthBusy.value = true
            val res = syncProfileInternal(p.neonUserId, p.neonSessionToken, p.email)
            _authStatusMessage.value = if (res.isSuccess) {
                "Farm profile synced to Neon Postgres."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Sync failed"
            }
            _isAuthBusy.value = false
        }
    }

    fun pullCloudDataFromNeon() {
        val p = profile.value
        if (_isAuthBusy.value) return
        if (!NeonConfig.isConfigured() || p.neonUserId.isBlank() || p.neonSessionToken.isBlank()) {
            _authStatusMessage.value = "Sign in to a configured Neon backend to pull cloud records."
            return
        }
        viewModelScope.launch {
            _isAuthBusy.value = true
            val summary = pullCloudDataInternal(p.neonUserId, p.neonSessionToken)
            _authStatusMessage.value = summary
            _snackbarMessage.value = "Cloud data synced from Neon"
            _isAuthBusy.value = false
        }
    }

    private suspend fun syncProfileInternal(userId: String, sessionToken: String, email: String): Result<Unit> {
        val p = profile.value
        return neonClient.upsertProfileDocument(
            userId = userId,
            sessionToken = sessionToken,
            fullName = p.fullName,
            email = email.ifBlank { p.email },
            country = p.country,
            county = p.region,
            townLocation = p.townLocation,
            farmSizeAcres = p.farmSizeAcres,
            soilType = p.soilType,
            waterAvailability = p.waterAvailability,
            farmingBudgetKes = p.farmingBudgetKes,
            cropsCultivated = p.cropsCultivated,
            livestockKept = p.livestockKept,
            farmingObjectives = p.farmingObjectives,
            languageCode = p.language.code,
            experience = p.experienceLevel,
            interests = p.interests,
            aiConsent = p.aiFarmContextConsent
        )
    }

    private suspend fun pullCloudDataInternal(userId: String, sessionToken: String): String {
        var syncedItems = 0
        val current = prefsRepo.profileFlow.firstOrNull() ?: profile.value

        neonClient.listDocuments("profiles", sessionToken)
            .getOrNull()?.let { docs ->
                var matched: JSONObject? = null
                for (i in 0 until docs.length()) {
                    val obj = docs.optJSONObject(i)
                    if (obj != null && (obj.optString("user_id") == userId || matched == null)) {
                        matched = obj
                    }
                }
                matched?.let { row ->
                    val updated = current.copy(
                        fullName = row.optString("full_name").ifBlank { current.fullName },
                        country = row.optString("country").ifBlank { current.country },
                        region = row.optString("county").ifBlank { current.region },
                        townLocation = row.optString("town_location").ifBlank { current.townLocation },
                        farmSizeAcres = row.optDouble("farm_size_acres", current.farmSizeAcres),
                        soilType = row.optString("soil_type").ifBlank { current.soilType },
                        waterAvailability = row.optString("water_availability").ifBlank { current.waterAvailability },
                        farmingBudgetKes = row.optDouble("farming_budget_kes", current.farmingBudgetKes),
                        cropsCultivated = jsonArrayToSet(row.optJSONArray("crops_cultivated"), current.cropsCultivated),
                        livestockKept = jsonArrayToSet(row.optJSONArray("livestock_kept"), current.livestockKept),
                        farmingObjectives = jsonArrayToSet(row.optJSONArray("farming_objectives"), current.farmingObjectives),
                        interests = jsonArrayToSet(row.optJSONArray("farming_interests"), current.interests),
                        experienceLevel = row.optString("experience_level").ifBlank { current.experienceLevel },
                        language = if (row.optString("preferred_language") == "sw") AppLanguage.SWAHILI else AppLanguage.ENGLISH,
                        aiFarmContextConsent = row.optBoolean("ai_farm_context_consent", current.aiFarmContextConsent)
                    )
                    prefsRepo.updateProfile(updated)
                    syncedItems++
                }
            }

        neonClient.listDocuments("farm_crops", sessionToken)
            .getOrNull()?.let { arr ->
                val existingKeys = farmCrops.value.map { "${it.cropName}|${it.variety}|${it.plotName}" }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val crop = obj.optString("crop_name")
                    val variety = obj.optString("variety", "Standard")
                    val plot = obj.optString("farm_location", "Main Plot")
                    if (crop.isNotBlank() && "$crop|$variety|$plot" !in existingKeys) {
                        db.farmCropDao().insert(
                            FarmCropEntity(
                                cropName = crop,
                                variety = variety,
                                plotName = plot,
                                areaAcres = obj.optDouble("area_acres", 1.0),
                                plantingDateMillis = parseIsoUtc(obj.optString("planting_date")),
                                expectedHarvestDays = obj.optInt("expected_harvest_days", 90),
                                growthStage = obj.optString("growth_stage", "Planted"),
                                plantingMethod = obj.optString("planting_method", "Direct Seeding"),
                                irrigationMethod = obj.optString("irrigation_method", "Rainfed"),
                                status = obj.optString("status", "Active"),
                                notes = obj.optString("notes", "")
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.listDocuments("farm_activities", sessionToken)
            .getOrNull()?.let { arr ->
                val existingTitles = farmActivities.value.map { "${it.cropName}|${it.title}" }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val crop = obj.optString("crop_name")
                    val title = obj.optString("title")
                    if (title.isNotBlank() && "$crop|$title" !in existingTitles) {
                        db.farmActivityDao().insert(
                            FarmActivityEntity(
                                cropName = crop,
                                title = title,
                                category = obj.optString("category", "Planting"),
                                scheduledDateMillis = parseIsoUtc(obj.optString("scheduled_at")),
                                isCompleted = obj.optBoolean("is_completed", false),
                                reminderEnabled = true,
                                notes = obj.optString("notes", "")
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.listDocuments("saved_lessons", sessionToken)
            .getOrNull()?.let { arr ->
                val existingTitles = savedLessons.value.map { it.title }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val title = obj.optString("title")
                    if (title.isNotBlank() && title !in existingTitles) {
                        db.savedLessonDao().insert(
                            SavedLessonEntity(
                                title = title,
                                category = obj.optString("category", "AI Teacher"),
                                content = obj.optString("content"),
                                language = obj.optString("language", "en"),
                                sourceCitation = obj.optString("source_citation", "AgriSmart AI Teacher")
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.listDocuments("knowledge_articles", sessionToken)
            .getOrNull()?.let { arr ->
                val existingSlugs = knowledgeArticles.value.map { it.slug }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val slug = obj.optString("slug")
                    if (slug.isNotBlank() && slug !in existingSlugs) {
                        db.knowledgeArticleDao().insert(
                            KnowledgeArticleEntity(
                                slug = slug,
                                title = obj.optString("title"),
                                category = obj.optString("category"),
                                description = obj.optString("description"),
                                fullLesson = obj.optString("full_lesson"),
                                language = obj.optString("language", "en"),
                                sourceOrganization = obj.optString("source_organization"),
                                sourceUrl = obj.optString("source_url"),
                                verificationStatus = fromDbVerificationStatus(obj.optString("verification_status")),
                                lastReviewedDate = obj.optString("last_reviewed_date", "2026-01-15")
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.listDocuments("ai_conversations", sessionToken)
            .getOrNull()?.let { arr ->
                val existingTexts = aiMessages.value.map { "${it.role}|${it.text}" }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val role = obj.optString("role", "assistant")
                    val text = obj.optString("message_text")
                    if (text.isNotBlank() && "$role|$text" !in existingTexts) {
                        db.aiMessageDao().insert(
                            AiMessageEntity(
                                role = role,
                                text = text,
                                language = obj.optString("language", "en"),
                                isPlaceholderNotice = obj.optBoolean("is_placeholder", false),
                                timestampMillis = parseIsoUtc(obj.optString("created_at"))
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.listDocuments("crop_recommendations", sessionToken)
            .getOrNull()?.let { arr ->
                val existingKeys = savedRecommendations.value.map { "${it.recommendedCrop}|${it.county}|${it.suitabilityScore}" }.toSet()
                val newRecs = mutableListOf<CropRecommendationRecordEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val crop = obj.optString("recommended_crop")
                    val county = obj.optString("county")
                    val score = obj.optInt("suitability_score", 0)
                    if (crop.isNotBlank() && "$crop|$county|$score" !in existingKeys) {
                        newRecs += CropRecommendationRecordEntity(
                            country = obj.optString("country", "Kenya"),
                            county = county,
                            soilType = obj.optString("soil_type", "Red Volcanic Loam"),
                            waterAvailability = obj.optString("water_availability", "Seasonal Rain + Tank"),
                            budgetKes = obj.optDouble("budget_kes", 0.0),
                            recommendedCrop = crop,
                            suitabilityScore = score,
                            scoreExplanation = obj.optString("score_explanation", ""),
                            createdAtMillis = parseIsoUtc(obj.optString("created_at"))
                        )
                        syncedItems++
                    }
                }
                if (newRecs.isNotEmpty()) db.cropRecommendationDao().insertAll(newRecs)
            }

        neonClient.listDocuments("crop_disease_reports", sessionToken)
            .getOrNull()?.let { arr ->
                val existingKeys = diseaseReports.value.map { "${it.cropName}|${it.possibleIssue}" }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val crop = obj.optString("crop_name")
                    val analysis = runCatching { JSONObject(obj.optString("analysis_json", "{}")) }.getOrNull()
                    val possibleIssue = analysis?.optString("possibleIssue").orEmpty().ifBlank { "Crop Inspection Report" }
                    if (crop.isNotBlank() && "$crop|$possibleIssue" !in existingKeys) {
                        val stepsArr = analysis?.optJSONArray("safeNextSteps")
                        val stepsList = buildList {
                            if (stepsArr != null) {
                                for (j in 0 until stepsArr.length()) {
                                    stepsArr.optString(j).takeIf { it.isNotBlank() }?.let { add(it) }
                                }
                            }
                        }
                        db.diseaseReportDao().insert(
                            DiseaseReportEntity(
                                cropName = crop,
                                imageUriString = obj.optString("image_object_key").takeIf { it.isNotBlank() },
                                possibleIssue = possibleIssue,
                                confidenceLabel = analysis?.optString("confidenceLabel").orEmpty().ifBlank { "Synced from Neon" },
                                visibleSymptoms = analysis?.optString("visibleSymptoms").orEmpty().ifBlank { obj.optString("symptoms_notes") },
                                nextSteps = stepsList.joinToString("\n• ", prefix = "• "),
                                symptomStarted = obj.optString("symptom_started", ""),
                                wateringInfo = obj.optString("watering_info", ""),
                                recentActivities = obj.optString("recent_activities", ""),
                                createdAtMillis = parseIsoUtc(obj.optString("created_at"))
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.listDocuments("farm_expenses", sessionToken)
            .getOrNull()?.let { arr ->
                val existingKeys = farmFinancials.value.filter { it.type == "EXPENSE" }.map { "${it.title}|${it.amountKes.toInt()}" }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val title = obj.optString("title")
                    val amount = obj.optDouble("amount", 0.0)
                    if (title.isNotBlank() && "$title|${amount.toInt()}" !in existingKeys) {
                        db.farmFinancialDao().insert(
                            FarmFinancialEntity(
                                type = "EXPENSE",
                                category = obj.optString("category", "General"),
                                title = title,
                                amountKes = amount,
                                dateMillis = parseIsoUtc(obj.optString("created_at"))
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.listDocuments("farm_income", sessionToken)
            .getOrNull()?.let { arr ->
                val existingKeys = farmFinancials.value.filter { it.type == "INCOME" }.map { "${it.title}|${it.amountKes.toInt()}" }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val title = obj.optString("title")
                    val amount = obj.optDouble("amount", 0.0)
                    if (title.isNotBlank() && "$title|${amount.toInt()}" !in existingKeys) {
                        db.farmFinancialDao().insert(
                            FarmFinancialEntity(
                                type = "INCOME",
                                category = obj.optString("category", "Harvest Sales"),
                                title = title,
                                amountKes = amount,
                                dateMillis = parseIsoUtc(obj.optString("created_at"))
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.listDocuments("expert_consultations", sessionToken)
            .getOrNull()?.let { arr ->
                val existingSummaries = expertReferrals.value.map { it.summary }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val question = obj.optString("question")
                    if (question.isNotBlank() && existingSummaries.none { it in question || question in it }) {
                        db.expertReferralDao().insert(
                            ExpertReferralEntity(
                                cropName = "Farm Consultation",
                                region = current.region,
                                summary = question,
                                status = obj.optString("status", "open"),
                                createdAtMillis = parseIsoUtc(obj.optString("created_at"))
                            )
                        )
                        syncedItems++
                    }
                }
            }

        val realtimeCount = neonClient.fetchRealtimeEvents(0L, sessionToken).getOrNull()?.length() ?: 0
        return "Retrieved and merged $syncedItems cloud record(s) from Neon ($realtimeCount realtime event(s))."
    }

    // AI Assistant & Saved Learning Library
    fun sendAiQuestion(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _isAiThinking.value) return
        val currentProfile = profile.value
        val consentedCrops = if (currentProfile.aiFarmContextConsent) farmCrops.value else emptyList()
        val consentedTasks = if (currentProfile.aiFarmContextConsent) farmActivities.value else emptyList()

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                db.aiMessageDao().insert(
                    AiMessageEntity(
                        role = "user",
                        text = trimmed,
                        language = currentProfile.language.code
                    )
                )
                val response = aiRepository.askFarmingAssistant(
                    question = trimmed,
                    profile = currentProfile,
                    consentedCrops = consentedCrops,
                    consentedActivities = consentedTasks
                )
                db.aiMessageDao().insert(
                    AiMessageEntity(
                        role = "assistant",
                        text = response.answer,
                        language = currentProfile.language.code,
                        isPlaceholderNotice = response.isPlaceholder
                    )
                )
                syncRowIfAuthenticated("ai_conversations") { uid ->
                    put("user_id", uid)
                    put("role", "user")
                    put("message_text", trimmed)
                    put("language", currentProfile.language.code)
                    put("is_placeholder", false)
                }
                syncRowIfAuthenticated("ai_conversations") { uid ->
                    put("user_id", uid)
                    put("role", "assistant")
                    put("message_text", response.answer)
                    put("language", currentProfile.language.code)
                    put("is_placeholder", response.isPlaceholder)
                }
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    fun saveAiLesson(title: String, content: String) {
        val lang = profile.value.language.code
        val cleanTitle = title.trim().ifBlank { "Saved Farming Lesson" }.take(80)
        viewModelScope.launch {
            db.savedLessonDao().insert(
                SavedLessonEntity(
                    title = cleanTitle,
                    category = "AI Teacher",
                    content = content,
                    language = lang,
                    sourceCitation = "AgriSmart AI Teacher (KALRO/FAO Grounded)"
                )
            )
            syncRowIfAuthenticated("saved_lessons") { uid ->
                put("user_id", uid)
                put("title", cleanTitle)
                put("category", "AI Teacher")
                put("content", content)
                put("language", lang)
                put("source_citation", "AgriSmart AI Teacher (KALRO/FAO Grounded)")
            }
            _snackbarMessage.value = "Saved to Personal Learning Library"
        }
    }

    fun deleteSavedLesson(id: Long) {
        viewModelScope.launch {
            val lesson = db.savedLessonDao().getById(id)
            db.savedLessonDao().deleteById(id)
            if (lesson != null) {
                deleteRowIfAuthenticated("saved_lessons", key = lesson.title)
            }
            _snackbarMessage.value = "Removed from Saved Lessons"
        }
    }

    fun clearAiHistory() {
        viewModelScope.launch {
            db.aiMessageDao().clearAll()
            deleteRowIfAuthenticated("ai_conversations")
        }
    }

    // Smart Crop Recommendations Persistence
    fun saveCropRecommendations(input: RecommendationInput, recs: List<CropRecommendation>) {
        if (recs.isEmpty()) return
        viewModelScope.launch {
            val entities = recs.map { rec ->
                CropRecommendationRecordEntity(
                    country = input.country,
                    county = input.county,
                    soilType = input.soilType,
                    waterAvailability = input.waterAvailability,
                    budgetKes = input.budgetKes,
                    recommendedCrop = rec.crop.name,
                    suitabilityScore = rec.suitabilityScore,
                    scoreExplanation = rec.scoreBreakdown
                )
            }
            db.cropRecommendationDao().insertAll(entities)
            recs.take(3).forEach { rec ->
                syncRowIfAuthenticated("crop_recommendations") { uid ->
                    put("user_id", uid)
                    put("country", input.country)
                    put("county", input.county)
                    put("town_location", input.locationNote)
                    put("soil_type", input.soilType)
                    put("water_availability", input.waterAvailability)
                    put("land_size_acres", input.landSizeAcres)
                    put("budget_kes", input.budgetKes)
                    put("recommended_crop", rec.crop.name)
                    put("suitability_score", rec.suitabilityScore)
                    put("score_explanation", rec.scoreBreakdown)
                    put("recommendation_json", JSONObject().apply {
                        put("whySuitable", rec.whySuitable)
                        put("plantingSeason", rec.plantingSeasonConsiderations)
                        put("waterManagement", rec.waterRequirements)
                        put("nutrientManagement", rec.nutrientManagement)
                        put("estimatedCost", rec.estimatedStartupCostRange)
                        put("marketOpportunities", rec.crop.marketOpportunities)
                    }.toString())
                }
            }
            _snackbarMessage.value = "Top ${recs.size} crop recommendations saved"
        }
    }

    // Disease Identification & Expert Referral
    fun analyzeDiseasePhoto(
        cropName: String,
        symptomNotes: String,
        imageUriString: String?,
        imageBase64: String? = null,
        symptomStarted: String = "",
        wateringInfo: String = "",
        recentActivities: String = ""
    ) {
        if (_isAnalyzingDisease.value) return
        val currentProfile = profile.value
        viewModelScope.launch {
            _isAnalyzingDisease.value = true
            try {
                val result = aiRepository.analyzeCropPhoto(
                    cropName = cropName,
                    symptomNotes = symptomNotes,
                    profile = currentProfile,
                    imageBase64 = imageBase64,
                    symptomStarted = symptomStarted,
                    wateringInfo = wateringInfo,
                    recentActivities = recentActivities
                )
                _latestDiseaseResult.value = result
                db.diseaseReportDao().insert(
                    DiseaseReportEntity(
                        cropName = cropName.ifBlank { "General Crop" },
                        imageUriString = imageUriString,
                        possibleIssue = result.possibleIssue,
                        confidenceLabel = result.confidenceLabel,
                        visibleSymptoms = result.visibleSymptoms,
                        nextSteps = result.safeNextSteps.joinToString("\n• ", prefix = "• "),
                        symptomStarted = symptomStarted,
                        wateringInfo = wateringInfo,
                        recentActivities = recentActivities
                    )
                )
                val uploadedObjectKey = if (!imageBase64.isNullOrBlank() &&
                    NeonConfig.isConfigured() &&
                    currentProfile.neonSessionToken.isNotBlank()
                ) {
                    runCatching { Base64.decode(imageBase64, Base64.DEFAULT) }
                        .getOrNull()
                        ?.let { bytes ->
                            neonClient.uploadPhotoToObjectStorage(
                                bucket = "crop-photos",
                                fileName = "${cropName.ifBlank { "crop" }.lowercase()}-inspection.jpg",
                                bytes = bytes,
                                sessionToken = currentProfile.neonSessionToken
                            ).getOrNull()
                        }.orEmpty()
                } else ""

                syncRowIfAuthenticated("crop_disease_reports") { uid ->
                    put("user_id", uid)
                    put("crop_name", cropName.ifBlank { "General Crop" })
                    put("symptoms_notes", symptomNotes)
                    put("symptom_started", symptomStarted)
                    put("watering_info", wateringInfo)
                    put("recent_activities", recentActivities)
                    put("uncertainty_level", result.uncertaintyLevel)
                    put("image_object_key", uploadedObjectKey)
                    put("analysis_json", JSONObject().apply {
                        put("possibleIssue", result.possibleIssue)
                        put("confidenceLabel", result.confidenceLabel)
                        put("visibleSymptoms", result.visibleSymptoms)
                        put("safeNextSteps", JSONArray(result.safeNextSteps))
                    }.toString())
                }
            } finally {
                _isAnalyzingDisease.value = false
            }
        }
    }

    fun createExpertReferral(cropName: String, summary: String) {
        val region = profile.value.region
        viewModelScope.launch {
            db.expertReferralDao().insert(
                ExpertReferralEntity(
                    cropName = cropName,
                    region = region,
                    summary = summary
                )
            )
            syncRowIfAuthenticated("expert_consultations") { uid ->
                put("farmer_id", uid)
                put("question", "[$region] $cropName: $summary")
                put("status", "open")
            }
            _snackbarMessage.value = "Referral saved for Extension Officer ($region)"
        }
    }

    fun deleteDiseaseReport(id: Long) {
        viewModelScope.launch {
            val report = db.diseaseReportDao().getById(id)
            db.diseaseReportDao().deleteById(id)
            if (report != null) {
                deleteRowIfAuthenticated("crop_disease_reports", key = report.cropName)
            }
        }
    }

    // Academy Progress, Knowledge Base & Admin CMS
    fun recordLessonCompletion(lessonId: String, score: Int, total: Int) {
        viewModelScope.launch {
            db.lessonProgressDao().upsert(
                LessonProgressEntity(
                    lessonId = lessonId,
                    completed = true,
                    quizScore = score,
                    totalQuestions = total
                )
            )
            _snackbarMessage.value = "Lesson completed ($score/$total)"
        }
    }

    fun addCustomCourse(
        title: String,
        trackName: String,
        level: String,
        sourceCitation: String,
        explanation: String,
        practicalExample: String,
        swahiliSummary: String
    ) {
        viewModelScope.launch {
            db.customCourseDao().insert(
                CustomCourseEntity(
                    title = title.trim(),
                    trackName = trackName.trim(),
                    level = level,
                    sourceCitation = sourceCitation.trim().ifBlank { "KALRO / Extension" },
                    explanation = explanation.trim(),
                    practicalExample = practicalExample.trim(),
                    swahiliSummary = swahiliSummary.trim().ifBlank { explanation.trim() }
                )
            )
            _snackbarMessage.value = "Course published to Academy CMS"
        }
    }

    fun deleteCustomCourse(id: Long) {
        viewModelScope.launch { db.customCourseDao().deleteById(id) }
    }

    fun addKnowledgeArticle(
        title: String,
        category: String,
        description: String,
        fullLesson: String,
        languageCode: String,
        sourceOrganization: String,
        sourceUrl: String,
        verificationStatus: String
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || fullLesson.isBlank()) return
        val slug = cleanTitle.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-') + "-" + (System.currentTimeMillis() % 10_000)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        viewModelScope.launch {
            db.knowledgeArticleDao().insert(
                KnowledgeArticleEntity(
                    slug = slug,
                    title = cleanTitle,
                    category = category,
                    description = description.trim().ifBlank { fullLesson.take(120) },
                    fullLesson = fullLesson.trim(),
                    language = languageCode,
                    sourceOrganization = sourceOrganization.trim().ifBlank { "KALRO / Ministry of Agriculture" },
                    sourceUrl = sourceUrl.trim().ifBlank { "https://www.kalro.org" },
                    verificationStatus = verificationStatus,
                    lastReviewedDate = today
                )
            )
            syncRowIfAuthenticated("knowledge_articles") {
                put("slug", slug)
                put("title", cleanTitle)
                put("category", category)
                put("description", description.trim().ifBlank { fullLesson.take(120) })
                put("full_lesson", fullLesson.trim())
                put("language", languageCode)
                put("source_organization", sourceOrganization.trim().ifBlank { "KALRO / Ministry of Agriculture" })
                put("source_url", sourceUrl.trim().ifBlank { "https://www.kalro.org" })
                put("verification_status", toDbVerificationStatus(verificationStatus))
                put("last_reviewed_date", today)
            }
            _snackbarMessage.value = "Knowledge article added with source metadata"
        }
    }

    fun verifyKnowledgeArticle(id: Long, status: String) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        viewModelScope.launch {
            val article = db.knowledgeArticleDao().getById(id)
            db.knowledgeArticleDao().updateVerification(id, status, today)
            if (article != null) {
                patchRowIfAuthenticated("knowledge_articles") {
                    put("slug", article.slug)
                    put("verification_status", toDbVerificationStatus(status))
                    put("last_reviewed_date", today)
                }
            }
            _snackbarMessage.value = "Verification status updated ($today)"
        }
    }

    fun deleteKnowledgeArticle(id: Long) {
        viewModelScope.launch { db.knowledgeArticleDao().deleteById(id) }
    }

    // Farm Planner & Reminder Notifications
    fun addFarmCrop(
        cropName: String,
        variety: String,
        plotName: String,
        areaAcres: Double,
        expectedHarvestDays: Int,
        notes: String,
        plantingDaysAgo: Int = 0,
        plantingMethod: String = "Direct Seeding",
        irrigationMethod: String = "Rainfed",
        autoGenerateTasks: Boolean = true
    ) {
        val dayMs = 86_400_000L
        val plantingMillis = System.currentTimeMillis() - plantingDaysAgo.coerceAtLeast(0) * dayMs
        val initialStage = when {
            plantingDaysAgo >= expectedHarvestDays -> "Harvesting"
            plantingDaysAgo >= (expectedHarvestDays * 0.5).toInt() -> "Vegetative Development"
            plantingDaysAgo >= 10 -> "Early Growth"
            else -> "Planted"
        }
        viewModelScope.launch {
            db.farmCropDao().insert(
                FarmCropEntity(
                    cropName = cropName,
                    variety = variety,
                    plotName = plotName,
                    areaAcres = areaAcres,
                    plantingDateMillis = plantingMillis,
                    expectedHarvestDays = expectedHarvestDays,
                    growthStage = initialStage,
                    plantingMethod = plantingMethod,
                    irrigationMethod = irrigationMethod,
                    notes = notes
                )
            )
            syncRowIfAuthenticated("farm_crops") { uid ->
                put("user_id", uid)
                put("crop_name", cropName)
                put("variety", variety)
                put("farm_location", plotName)
                put("area_acres", areaAcres)
                put("planting_method", plantingMethod)
                put("irrigation_method", irrigationMethod)
                put("planting_date", toIsoUtc(plantingMillis))
                put("expected_harvest_days", expectedHarvestDays)
                put("growth_stage", initialStage)
                put("status", "Active")
                put("notes", notes)
            }

            if (autoGenerateTasks) {
                val milestones = listOf(
                    Triple("Weeding & Early Pest Scouting ($variety)", "Weeding", (14 - plantingDaysAgo).coerceAtLeast(1)),
                    Triple("Top-Dress Nutrient & Moisture Check", "Fertilizer", ((expectedHarvestDays * 0.35).toInt() - plantingDaysAgo).coerceAtLeast(2)),
                    Triple("Flowering Irrigation & Blight Watch", "Irrigation", ((expectedHarvestDays * 0.6).toInt() - plantingDaysAgo).coerceAtLeast(3)),
                    Triple("Pre-Harvest Maturity Inspection", "Harvest", (expectedHarvestDays - 3 - plantingDaysAgo).coerceAtLeast(5))
                )
                milestones.forEach { (taskTitle, category, daysAhead) ->
                    val scheduled = System.currentTimeMillis() + daysAhead * dayMs
                    val actId = db.farmActivityDao().insert(
                        FarmActivityEntity(
                            cropName = cropName,
                            title = taskTitle,
                            category = category,
                            scheduledDateMillis = scheduled,
                            reminderEnabled = true,
                            notes = "Auto-generated for $plotName ($plantingMethod, $irrigationMethod)"
                        )
                    )
                    FarmReminderNotifier.scheduleReminder(
                        context = getApplication(),
                        activityId = actId,
                        title = taskTitle,
                        cropName = cropName,
                        category = category,
                        scheduledMillis = scheduled
                    )
                    syncRowIfAuthenticated("farm_activities") { uid ->
                        put("user_id", uid)
                        put("crop_name", cropName)
                        put("title", taskTitle)
                        put("category", category)
                        put("scheduled_at", toIsoUtc(scheduled))
                    }
                }
            }
            _snackbarMessage.value = if (autoGenerateTasks) {
                "$cropName added with automated stage reminders"
            } else {
                "$cropName added to Farm Planner"
            }
        }
    }

    fun advanceCropStage(id: Long, nextStage: String, status: String) {
        viewModelScope.launch {
            val existing = db.farmCropDao().getById(id)
            db.farmCropDao().updateStageAndStatus(id, nextStage, status)
            if (existing != null) {
                patchRowIfAuthenticated("farm_crops") {
                    put("crop_name", existing.cropName)
                    put("variety", existing.variety)
                    put("farm_location", existing.plotName)
                    put("growth_stage", nextStage)
                    put("status", status)
                }
            }
        }
    }

    fun deleteFarmCrop(id: Long) {
        viewModelScope.launch {
            val existing = db.farmCropDao().getById(id)
            db.farmCropDao().deleteById(id)
            if (existing != null) {
                deleteRowIfAuthenticated(
                    "farm_crops",
                    key = existing.cropName,
                    secondary = existing.variety,
                    tertiary = existing.plotName
                )
            }
        }
    }

    fun addFarmActivity(
        cropName: String,
        title: String,
        category: String,
        daysFromNow: Int,
        reminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            val scheduled = System.currentTimeMillis() + daysFromNow * 86_400_000L
            val newId = db.farmActivityDao().insert(
                FarmActivityEntity(
                    cropName = cropName,
                    title = title,
                    category = category,
                    scheduledDateMillis = scheduled,
                    reminderEnabled = reminderEnabled
                )
            )
            if (reminderEnabled && daysFromNow >= 0) {
                FarmReminderNotifier.scheduleReminder(
                    context = getApplication(),
                    activityId = newId,
                    title = title,
                    cropName = cropName,
                    category = category,
                    scheduledMillis = scheduled
                )
            }
            syncRowIfAuthenticated("farm_activities") { uid ->
                put("user_id", uid)
                put("crop_name", cropName)
                put("title", title)
                put("category", category)
                put("scheduled_at", toIsoUtc(scheduled))
            }
            _snackbarMessage.value = "Activity scheduled"
        }
    }

    fun updateFarmActivity(activity: FarmActivityEntity) {
        viewModelScope.launch {
            db.farmActivityDao().update(activity)
            if (activity.reminderEnabled && !activity.isCompleted) {
                FarmReminderNotifier.scheduleReminder(
                    context = getApplication(),
                    activityId = activity.id,
                    title = activity.title,
                    cropName = activity.cropName,
                    category = activity.category,
                    scheduledMillis = activity.scheduledDateMillis
                )
            } else {
                FarmReminderNotifier.cancelReminder(getApplication(), activity.id)
            }
            patchRowIfAuthenticated("farm_activities") {
                put("crop_name", activity.cropName)
                put("title", activity.title)
                put("category", activity.category)
                put("scheduled_at", toIsoUtc(activity.scheduledDateMillis))
                put("is_completed", activity.isCompleted)
                put("notes", activity.notes)
            }
            _snackbarMessage.value = "Activity updated"
        }
    }

    fun toggleActivityCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch {
            val existing = db.farmActivityDao().getById(id)
            db.farmActivityDao().setCompleted(id, completed)
            if (completed) {
                FarmReminderNotifier.cancelReminder(getApplication(), id)
            }
            if (existing != null) {
                patchRowIfAuthenticated("farm_activities") {
                    put("crop_name", existing.cropName)
                    put("title", existing.title)
                    put("is_completed", completed)
                }
            }
        }
    }

    fun deleteActivity(id: Long) {
        viewModelScope.launch {
            val existing = db.farmActivityDao().getById(id)
            FarmReminderNotifier.cancelReminder(getApplication(), id)
            db.farmActivityDao().deleteById(id)
            if (existing != null) {
                deleteRowIfAuthenticated("farm_activities", key = existing.cropName, secondary = existing.title)
            }
        }
    }

    fun addFinancialEntry(type: String, category: String, title: String, amountKes: Double) {
        viewModelScope.launch {
            db.farmFinancialDao().insert(
                FarmFinancialEntity(
                    type = type,
                    category = category,
                    title = title,
                    amountKes = amountKes,
                    dateMillis = System.currentTimeMillis()
                )
            )
            val table = if (type == "INCOME") "farm_income" else "farm_expenses"
            syncRowIfAuthenticated(table) { uid ->
                put("user_id", uid)
                put("category", category)
                put("title", title)
                put("amount", amountKes)
                put("currency", "KES")
            }
            _snackbarMessage.value = "Financial entry saved"
        }
    }

    fun deleteFinancialEntry(id: Long) {
        viewModelScope.launch {
            val existing = db.farmFinancialDao().getById(id)
            db.farmFinancialDao().deleteById(id)
            if (existing != null) {
                val table = if (existing.type == "INCOME") "farm_income" else "farm_expenses"
                deleteRowIfAuthenticated(table, key = existing.title)
            }
        }
    }

    // Market Prices
    fun submitMarketEntry(
        commodity: String,
        category: String,
        marketLocation: String,
        wholesaleKes: Double,
        retailKes: Double,
        unit: String,
        trend: String,
        buyerInfo: String
    ) {
        viewModelScope.launch {
            db.marketEntryDao().insert(
                MarketEntryEntity(
                    commodity = commodity,
                    category = category,
                    marketLocation = marketLocation,
                    wholesalePriceKes = wholesaleKes,
                    retailPriceKes = retailKes,
                    unit = unit,
                    trend = trend,
                    buyerInfo = buyerInfo,
                    sourceLabel = "Farmer Submitted"
                )
            )
            syncRowIfAuthenticated("market_prices") { uid ->
                put("submitted_by", uid)
                put("commodity", commodity)
                put("category", category)
                put("market_location", marketLocation)
                put("wholesale_price", wholesaleKes)
                put("retail_price", retailKes)
                put("currency", "KES")
                put("unit", unit)
                put("trend", trend)
                put("buyer_info", buyerInfo)
                put("source_name", "Farmer Submitted")
                put("verification_status", "user_submitted")
            }
            _snackbarMessage.value = "Market price submitted"
        }
    }

    fun deleteMarketEntry(id: Long) {
        viewModelScope.launch { db.marketEntryDao().deleteById(id) }
    }

    // Community
    fun createCommunityPost(category: String, title: String, body: String, imageUriString: String?) {
        val p = profile.value
        viewModelScope.launch {
            db.communityDao().insertPost(
                CommunityPostEntity(
                    authorName = p.fullName,
                    authorLocation = "${p.region}, ${p.country}",
                    category = category,
                    title = title,
                    body = body,
                    imageUriString = imageUriString
                )
            )
            syncRowIfAuthenticated("community_posts") { uid ->
                put("author_id", uid)
                put("author_name", p.fullName)
                put("author_location", "${p.region}, ${p.country}")
                put("category", category)
                put("title", title)
                put("body", body)
            }
            _snackbarMessage.value = "Post shared with community"
        }
    }

    fun likePost(postId: Long) {
        viewModelScope.launch { db.communityDao().likePost(postId) }
    }

    fun reportPost(postId: Long, reason: String) {
        viewModelScope.launch {
            db.communityDao().reportPost(postId, reason)
            _snackbarMessage.value = "Report submitted for moderation review"
        }
    }

    fun addComment(postId: Long, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val author = profile.value.fullName
        viewModelScope.launch {
            db.communityDao().insertComment(
                CommunityCommentEntity(postId = postId, authorName = author, text = trimmed)
            )
        }
    }

    // Admin Moderation
    fun setPostHidden(postId: Long, hidden: Boolean) {
        viewModelScope.launch { db.communityDao().setPostHidden(postId, hidden) }
    }

    fun clearPostReports(postId: Long) {
        viewModelScope.launch { db.communityDao().clearPostReports(postId) }
    }

    private suspend fun syncRowIfAuthenticated(
        collectionId: String,
        buildPayload: JSONObject.(String) -> Unit
    ) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonUserId.isBlank() || p.neonSessionToken.isBlank()) {
            return
        }
        val payload = JSONObject().apply { buildPayload(p.neonUserId) }
        neonClient.createDocument(collectionId, p.neonSessionToken, payload)
    }

    private suspend fun patchRowIfAuthenticated(
        collectionId: String,
        buildPayload: JSONObject.() -> Unit
    ) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonUserId.isBlank() || p.neonSessionToken.isBlank()) {
            return
        }
        val payload = JSONObject().apply(buildPayload)
        neonClient.patchDocument(collectionId, p.neonSessionToken, payload)
    }

    private suspend fun deleteRowIfAuthenticated(
        collectionId: String,
        key: String = "",
        secondary: String = "",
        tertiary: String = ""
    ) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonUserId.isBlank() || p.neonSessionToken.isBlank()) {
            return
        }
        neonClient.deleteDocument(collectionId, p.neonSessionToken, key, secondary, tertiary)
    }

    private fun toIsoUtc(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(millis))
    }

    private fun parseIsoUtc(iso: String): Long {
        if (iso.isBlank()) return System.currentTimeMillis()
        val cleaned = iso.substringBefore('.').substringBefore('+')
            .let { if (it.endsWith("Z")) it else "${it}Z" }
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            fmt.parse(cleaned)?.time ?: System.currentTimeMillis()
        }.getOrDefault(System.currentTimeMillis())
    }

    private fun jsonArrayToSet(arr: JSONArray?, fallback: Set<String>): Set<String> {
        if (arr == null || arr.length() == 0) return fallback
        val set = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.optString(i).trim()
            if (item.isNotBlank()) set.add(item)
        }
        return if (set.isEmpty()) fallback else set
    }

    private fun toDbVerificationStatus(uiStatus: String): String = when {
        uiStatus.contains("Verified", ignoreCase = true) -> "verified_institution"
        uiStatus.contains("Draft", ignoreCase = true) -> "draft"
        else -> "cited_pending_local_review"
    }

    private fun fromDbVerificationStatus(dbStatus: String): String = when (dbStatus) {
        "verified_institution" -> "Verified Institutional Source"
        "draft" -> "Draft — Unreviewed"
        else -> "Reference Cited — Pending Local Review"
    }
}
