package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiAdvisorSpecialty
import com.example.data.ai.AiRepository
import com.example.data.ai.DiseaseAnalysisResult
import com.example.data.ai.HybridNeonAiRepository
import com.example.data.ai.LivestockHealthAnalysisResult
import com.example.data.neon.AdminDashboardSnapshot
import com.example.data.neon.NeonAuthResult
import com.example.data.neon.NeonClientService
import com.example.data.neon.NeonConfig
import com.example.data.catalog.CropRecommendation
import com.example.data.catalog.HarvestListingDraft
import com.example.data.catalog.HealthKnowledgeCatalog
import com.example.data.catalog.LearningAcademyCatalog
import com.example.data.catalog.LearningAcademyCourses
import com.example.data.catalog.MarketplaceCatalog
import com.example.data.catalog.PlantingCalendarPlan
import com.example.data.catalog.QuizGradingResult
import com.example.data.catalog.QuizQuestionFeedback
import com.example.data.catalog.RecommendationInput
import com.example.data.catalog.WorkflowLinker
import com.example.data.sync.OfflineSyncManager
import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyCourseRecordEntity
import com.example.data.local.AcademyDiscussionEntity
import com.example.data.local.AcademyEnrollmentEntity
import com.example.data.local.AcademyLearningPathEntity
import com.example.data.local.AcademyLessonStateEntity
import com.example.data.local.AcademyQuizAttemptEntity
import com.example.data.local.AgriDatabase
import com.example.data.local.AiMessageEntity
import com.example.data.local.AppLanguage
import com.example.data.local.AppNotificationEntity
import com.example.data.local.AssetMaintenanceEntity
import com.example.data.local.BuyerRequirementEntity
import com.example.data.local.CommunityCommentEntity
import com.example.data.local.CommunityPostEntity
import com.example.data.local.CropHarvestEntity
import com.example.data.local.CropRecommendationRecordEntity
import com.example.data.local.CurrencyOption
import com.example.data.local.CustomCourseEntity
import com.example.data.local.DiseaseReportEntity
import com.example.data.local.ExpertReferralEntity
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmAssetEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmIncomeSaleEntity
import com.example.data.local.FarmLivestockEntity
import com.example.data.local.FarmLocationEntity
import com.example.data.local.FarmPlotEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.HealthAssessmentFeedbackEntity
import com.example.data.local.HealthKnowledgeEntity
import com.example.data.local.IrrigationLogEntity
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.LivestockAnimalEntity
import com.example.data.local.LivestockCareRecordEntity
import com.example.data.local.LivestockHealthReportEntity
import com.example.data.local.MarketEntryEntity
import com.example.data.local.MarketplaceFavoriteEntity
import com.example.data.local.MarketplaceInquiryEntity
import com.example.data.local.MarketplaceListingEntity
import com.example.data.local.MarketplaceOrderEntity
import com.example.data.local.MarketplaceProfileEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.local.SavedLessonEntity
import com.example.data.local.SavedPlantingPlanEntity
import com.example.data.local.SoilTestEntity
import com.example.data.local.StoredFileEntity
import com.example.data.local.SupplierProfileEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferencesRepository
import com.example.data.weather.AgriRegionCoord
import com.example.data.weather.GeoSearchResult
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

    val healthKnowledge: StateFlow<List<HealthKnowledgeEntity>> = db.healthKnowledgeDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val livestockAnimals: StateFlow<List<LivestockAnimalEntity>> = db.livestockAnimalDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val livestockHealthReports: StateFlow<List<LivestockHealthReportEntity>> = db.livestockHealthReportDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val livestockCareRecords: StateFlow<List<LivestockCareRecordEntity>> = db.livestockCareRecordDao().observeAll().stateIn(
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

    val farmLivestock: StateFlow<List<FarmLivestockEntity>> = db.farmLivestockDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val appNotifications: StateFlow<List<AppNotificationEntity>> = db.appNotificationDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val unreadNotificationCount: StateFlow<Int> = db.appNotificationDao().observeUnreadCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), 0
    )

    val storedFiles: StateFlow<List<StoredFileEntity>> = db.storedFileDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val farmLocations: StateFlow<List<FarmLocationEntity>> = db.farmLocationDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val savedPlantingPlans: StateFlow<List<SavedPlantingPlanEntity>> = db.savedPlantingPlanDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val farmPlots: StateFlow<List<FarmPlotEntity>> = db.farmPlotDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val irrigationLogs: StateFlow<List<IrrigationLogEntity>> = db.irrigationLogDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val soilTests: StateFlow<List<SoilTestEntity>> = db.soilTestDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val farmIncomeSales: StateFlow<List<FarmIncomeSaleEntity>> = db.farmIncomeSaleDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val cropHarvests: StateFlow<List<CropHarvestEntity>> = db.cropHarvestDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val farmAssets: StateFlow<List<FarmAssetEntity>> = db.farmAssetDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val assetMaintenanceLogs: StateFlow<List<AssetMaintenanceEntity>> = db.assetMaintenanceDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val marketplaceProfile: StateFlow<MarketplaceProfileEntity?> = db.marketplaceProfileDao().observeProfile().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), null
    )

    val marketplaceListings: StateFlow<List<MarketplaceListingEntity>> = db.marketplaceListingDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val buyerRequirements: StateFlow<List<BuyerRequirementEntity>> = db.buyerRequirementDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val supplierProfiles: StateFlow<List<SupplierProfileEntity>> = db.supplierProfileDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val marketplaceInquiries: StateFlow<List<MarketplaceInquiryEntity>> = db.marketplaceInquiryDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val marketplaceOrders: StateFlow<List<MarketplaceOrderEntity>> = db.marketplaceOrderDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val marketplaceFavorites: StateFlow<List<MarketplaceFavoriteEntity>> = db.marketplaceFavoriteDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val academyCourses: StateFlow<List<AcademyCourseRecordEntity>> = db.academyCourseRecordDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val pendingSyncOps: StateFlow<List<PendingSyncEntity>> = db.pendingSyncDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    private val _isFlushingSyncQueue = MutableStateFlow(false)
    val isFlushingSyncQueue: StateFlow<Boolean> = _isFlushingSyncQueue.asStateFlow()

    private val _marketplaceBrowseQueryPrefill = MutableStateFlow<String?>(null)
    val marketplaceBrowseQueryPrefill: StateFlow<String?> = _marketplaceBrowseQueryPrefill.asStateFlow()

    private val _harvestListingDraftPrefill = MutableStateFlow<HarvestListingDraft?>(null)
    val harvestListingDraftPrefill: StateFlow<HarvestListingDraft?> = _harvestListingDraftPrefill.asStateFlow()

    private val _academyCourseIdPrefill = MutableStateFlow<String?>(null)
    val academyCourseIdPrefill: StateFlow<String?> = _academyCourseIdPrefill.asStateFlow()

    val academyEnrollments: StateFlow<List<AcademyEnrollmentEntity>> = db.academyEnrollmentDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val academyLessonStates: StateFlow<List<AcademyLessonStateEntity>> = db.academyLessonStateDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val academyQuizAttempts: StateFlow<List<AcademyQuizAttemptEntity>> = db.academyQuizAttemptDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val academyCertificates: StateFlow<List<AcademyCertificateEntity>> = db.academyCertificateDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val academyLearningPaths: StateFlow<List<AcademyLearningPathEntity>> = db.academyLearningPathDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    val academyDiscussions: StateFlow<List<AcademyDiscussionEntity>> = db.academyDiscussionDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    private val _isAcademyBusy = MutableStateFlow(false)
    val isAcademyBusy: StateFlow<Boolean> = _isAcademyBusy.asStateFlow()

    private val _academyTutorAnswer = MutableStateFlow<String?>(null)
    val academyTutorAnswer: StateFlow<String?> = _academyTutorAnswer.asStateFlow()

    private val _latestAcademyQuizResult = MutableStateFlow<QuizGradingResult?>(null)
    val latestAcademyQuizResult: StateFlow<QuizGradingResult?> = _latestAcademyQuizResult.asStateFlow()

    private val _latestCertVerification = MutableStateFlow<String?>(null)
    val latestCertVerification: StateFlow<String?> = _latestCertVerification.asStateFlow()

    private val _academyAiDraftPreview = MutableStateFlow<String?>(null)
    val academyAiDraftPreview: StateFlow<String?> = _academyAiDraftPreview.asStateFlow()

    private val _selectedAdvisor = MutableStateFlow(AiAdvisorSpecialty.LEARNING_TUTOR)
    val selectedAdvisor: StateFlow<AiAdvisorSpecialty> = _selectedAdvisor.asStateFlow()

    private val _adminDashboardStats = MutableStateFlow<AdminDashboardSnapshot?>(null)
    val adminDashboardStats: StateFlow<AdminDashboardSnapshot?> = _adminDashboardStats.asStateFlow()

    private val _isAdminLoading = MutableStateFlow(false)
    val isAdminLoading: StateFlow<Boolean> = _isAdminLoading.asStateFlow()

    private val _customWeatherCoord = MutableStateFlow<AgriRegionCoord?>(null)

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _isRefreshingMarkets = MutableStateFlow(false)
    val isRefreshingMarkets: StateFlow<Boolean> = _isRefreshingMarkets.asStateFlow()

    private val _marketFeedStatus = MutableStateFlow<String?>(null)
    val marketFeedStatus: StateFlow<String?> = _marketFeedStatus.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _isMarketplaceBusy = MutableStateFlow(false)
    val isMarketplaceBusy: StateFlow<Boolean> = _isMarketplaceBusy.asStateFlow()

    private val _marketplaceAiResult = MutableStateFlow<String?>(null)
    val marketplaceAiResult: StateFlow<String?> = _marketplaceAiResult.asStateFlow()

    private val _isAnalyzingDisease = MutableStateFlow(false)
    val isAnalyzingDisease: StateFlow<Boolean> = _isAnalyzingDisease.asStateFlow()

    private val _latestDiseaseResult = MutableStateFlow<DiseaseAnalysisResult?>(null)
    val latestDiseaseResult: StateFlow<DiseaseAnalysisResult?> = _latestDiseaseResult.asStateFlow()

    private val _isAnalyzingLivestock = MutableStateFlow(false)
    val isAnalyzingLivestock: StateFlow<Boolean> = _isAnalyzingLivestock.asStateFlow()

    private val _latestLivestockResult = MutableStateFlow<LivestockHealthAnalysisResult?>(null)
    val latestLivestockResult: StateFlow<LivestockHealthAnalysisResult?> = _latestLivestockResult.asStateFlow()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

    private val _authStatusMessage = MutableStateFlow<String?>(null)
    val authStatusMessage: StateFlow<String?> = _authStatusMessage.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    init {
        viewModelScope.launch {
            profile
                .map { it.region to it.language }
                .distinctUntilChanged()
                .collect { (region, lang) ->
                    refreshWeather(region, lang == AppLanguage.SWAHILI)
                }
        }
        viewModelScope.launch {
            refreshLocalNotifications()
        }
        registerConnectivityAutoSync()
    }

    private fun registerConnectivityAutoSync() {
        val cm = getApplication<Application>()
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = cm.getNetworkCapabilities(network)
                val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                if (!hasInternet) return
                viewModelScope.launch {
                    kotlinx.coroutines.delay(2_500L)
                    if (pendingSyncOps.value.isNotEmpty() && NeonConfig.isConfigured() && profile.value.neonSessionToken.isNotBlank()) {
                        flushPendingSyncQueue(force = false)
                    }
                }
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(callback)
            networkCallback = callback
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkCallback?.let { cb ->
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching { cm?.unregisterNetworkCallback(cb) }
            networkCallback = null
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun refreshWeather(
        region: String = _customWeatherCoord.value?.name ?: profile.value.region,
        isSwahili: Boolean = profile.value.language == AppLanguage.SWAHILI
    ) {
        viewModelScope.launch {
            _weatherState.value = WeatherUiState.Loading
            val custom = _customWeatherCoord.value?.takeIf { it.name.equals(region, ignoreCase = true) }
            _weatherState.value = weatherRepository.fetchVerifiedWeather(region, isSwahili, custom)
        }
    }

    fun selectGlobalWeatherCoord(coord: AgriRegionCoord) {
        _customWeatherCoord.value = coord
        refreshWeather(coord.name, profile.value.language == AppLanguage.SWAHILI)
    }

    suspend fun lookupTownCoordinates(query: String): List<GeoSearchResult> =
        weatherRepository.searchGlobalLocations(query)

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
        _customWeatherCoord.value = null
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

    fun addFarmLocation(farm: FarmLocationEntity) {
        viewModelScope.launch {
            val id = db.farmLocationDao().insert(farm)
            if (farm.isPrimary) {
                db.farmLocationDao().setPrimary(id)
            }
            syncRowIfAuthenticated("farms") {
                put("farm_name", farm.farmName)
                put("country", farm.country)
                put("region", farm.region)
                put("county", farm.county)
                put("town_location", farm.townLocation)
                put("district_locality", farm.districtLocality)
                if (farm.latitude != null) put("latitude", farm.latitude)
                if (farm.longitude != null) put("longitude", farm.longitude)
                if (farm.elevationM != null) put("elevation_m", farm.elevationM)
                put("size_acres", farm.sizeAcres)
                put("land_unit", farm.landUnit)
                put("terrain", farm.terrain)
                put("soil_type", farm.soilType)
                put("water_availability", farm.waterAvailability)
                put("farming_system", farm.farmingSystem)
                put("irrigation_method", farm.irrigationMethod)
                put("main_crops", JSONArray(farm.mainCrops.split(',').map { it.trim() }.filter { it.isNotBlank() }))
                put("livestock_categories", JSONArray(farm.livestockCategories.split(',').map { it.trim() }.filter { it.isNotBlank() }))
                put("description", farm.description)
            }
            _snackbarMessage.value = "Registered ${farm.farmName} (${farm.country})"
        }
    }

    fun selectPrimaryFarmLocation(farm: FarmLocationEntity) {
        viewModelScope.launch {
            db.farmLocationDao().setPrimary(farm.id)
            val updated = profile.value.copy(
                farmName = farm.farmName,
                country = farm.country,
                region = farm.region,
                townLocation = farm.townLocation,
                latitude = farm.latitude,
                longitude = farm.longitude,
                elevationM = farm.elevationM,
                farmSizeAcres = farm.sizeAcres,
                soilType = farm.soilType,
                waterAvailability = farm.waterAvailability,
                farmingSystem = farm.farmingSystem
            )
            prefsRepo.updateProfile(updated)
            val lat = farm.latitude
            val lon = farm.longitude
            if (lat != null && lon != null) {
                val coord = AgriRegionCoord(
                    name = farm.townLocation.ifBlank { farm.region },
                    country = farm.country,
                    latitude = lat,
                    longitude = lon,
                    typicalElevationM = farm.elevationM ?: 0.0
                )
                _customWeatherCoord.value = coord
                refreshWeather(coord.name, updated.language == AppLanguage.SWAHILI)
            } else {
                _customWeatherCoord.value = null
                refreshWeather(farm.region, updated.language == AppLanguage.SWAHILI)
            }
            _snackbarMessage.value = "Active farm switched to ${farm.farmName}"
        }
    }

    fun deleteFarmLocation(id: Long) {
        viewModelScope.launch {
            val existing = db.farmLocationDao().getById(id)
            db.farmLocationDao().deleteById(id)
            if (existing != null) {
                deleteRowIfAuthenticated("farms", key = existing.farmName)
            }
            _snackbarMessage.value = "Farm location removed"
        }
    }

    // Neon Auth & Postgres Sync
    fun signUpNeon(email: String, password: String, fullName: String) {
        if (_isAuthBusy.value) return
        viewModelScope.launch {
            _isAuthBusy.value = true
            when (val res = neonClient.signUp(email.trim(), password, fullName.trim())) {
                is NeonAuthResult.Success -> {
                    prefsRepo.setNeonSession(res.userId, res.email, res.sessionToken, res.role, res.expertVerified)
                    _authStatusMessage.value = "Signed in as ${res.email} (${res.role})"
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
                    prefsRepo.setNeonSession(res.userId, res.email, res.sessionToken, res.role, res.expertVerified)
                    _authStatusMessage.value = "Authenticated with Neon as ${res.email} (${res.role})"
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
        val result = neonClient.upsertProfileDocument(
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
        if (result.isFailure && NeonConfig.isConfigured() && sessionToken.isNotBlank() && userId.isNotBlank()) {
            val profilePayload = JSONObject().apply {
                put("user_id", userId)
                put("full_name", p.fullName)
                put("email", email.ifBlank { p.email })
                put("country", p.country)
                put("county", p.region)
                put("town_location", p.townLocation)
                put("farm_size_acres", p.farmSizeAcres)
                put("soil_type", p.soilType)
                put("water_availability", p.waterAvailability)
                put("farming_budget_kes", p.farmingBudgetKes)
                put("preferred_language", p.language.code)
                put("experience_level", p.experienceLevel)
                put("ai_farm_context_consent", p.aiFarmContextConsent)
            }
            OfflineSyncManager.enqueue(
                dao = db.pendingSyncDao(),
                idempotencyKey = "profile_${userId}",
                endpoint = OfflineSyncManager.ENDPOINT_PROFILE,
                action = "upsert_profile",
                label = "Sync farm profile",
                payload = profilePayload,
                lastError = result.exceptionOrNull()?.message ?: "Network error"
            )
        }
        return result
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
                        language = AppLanguage.fromCode(row.optString("preferred_language").ifBlank { current.language.code }),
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

        neonClient.listDocuments("farm_livestock", sessionToken)
            .getOrNull()?.let { arr ->
                val existingKeys = farmLivestock.value.map { "${it.species}|${it.herdName}" }.toSet()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val species = obj.optString("species")
                    val herd = obj.optString("herd_name", "Main Herd")
                    if (species.isNotBlank() && "$species|$herd" !in existingKeys) {
                        val vacIso = obj.optString("next_vaccination_at", "")
                        db.farmLivestockDao().insert(
                            FarmLivestockEntity(
                                species = species,
                                herdName = herd,
                                headCount = obj.optInt("head_count", 1),
                                purpose = obj.optString("purpose", "Mixed"),
                                housingType = obj.optString("housing_type", "Semi-Intensive"),
                                vaccinationNotes = obj.optString("vaccination_notes", ""),
                                nextVaccinationAtMillis = if (vacIso.isNotBlank()) parseIsoUtc(vacIso) else null,
                                healthStatus = obj.optString("health_status", "Healthy"),
                                photoObjectKey = obj.optString("photo_object_key", "")
                            )
                        )
                        syncedItems++
                    }
                }
            }

        neonClient.fetchNotifications(sessionToken).getOrNull()?.forEach { n ->
            if (db.appNotificationDao().getByDedupeKey(n.dedupeKey) == null) {
                db.appNotificationDao().insert(
                    AppNotificationEntity(
                        remoteId = n.remoteId,
                        category = n.category,
                        title = n.title,
                        message = n.message,
                        isRead = n.isRead,
                        dedupeKey = n.dedupeKey,
                        channel = n.channel,
                        createdAtMillis = parseIsoUtc(n.createdAtIso)
                    )
                )
                syncedItems++
            }
        }

        neonClient.fetchStoredFiles(sessionToken).getOrNull()?.let { remoteFiles ->
            val existingKeys = storedFiles.value.map { it.objectKey }.toSet()
            remoteFiles.forEach { rf ->
                if (rf.objectKey !in existingKeys) {
                    db.storedFileDao().insert(
                        StoredFileEntity(
                            bucket = rf.bucket,
                            objectKey = rf.objectKey,
                            fileCategory = rf.fileCategory,
                            mimeType = rf.mimeType,
                            sizeBytes = rf.sizeBytes,
                            processingStatus = rf.processingStatus,
                            processingNotes = rf.processingNotes
                        )
                    )
                    syncedItems++
                } else {
                    db.storedFileDao().updateValidationStatus(
                        objectKey = rf.objectKey,
                        status = rf.processingStatus,
                        notes = rf.processingNotes
                    )
                }
            }
        }

        val realtimeCount = neonClient.fetchRealtimeEvents(0L, sessionToken).getOrNull()?.length() ?: 0
        return "Retrieved and merged $syncedItems cloud record(s) from Neon ($realtimeCount realtime event(s))."
    }

    // AI Assistant & Saved Learning Library
    fun selectAdvisorSpecialty(specialty: AiAdvisorSpecialty) {
        _selectedAdvisor.value = specialty
    }

    fun sendAiQuestion(question: String, specialty: AiAdvisorSpecialty = _selectedAdvisor.value) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _isAiThinking.value) return
        val currentProfile = profile.value
        val consentedCrops = if (currentProfile.aiFarmContextConsent) farmCrops.value else emptyList()
        val consentedTasks = if (currentProfile.aiFarmContextConsent) farmActivities.value else emptyList()
        val consentedLivestock = if (currentProfile.aiFarmContextConsent) farmLivestock.value else emptyList()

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
                    consentedActivities = consentedTasks,
                    specialty = specialty,
                    consentedLivestock = consentedLivestock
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

    fun savePlantingPlan(plan: PlantingCalendarPlan) {
        viewModelScope.launch {
            db.savedPlantingPlanDao().insert(
                SavedPlantingPlanEntity(
                    country = plan.country,
                    region = plan.region,
                    cropName = plan.cropName,
                    variety = plan.variety,
                    primaryWindow = plan.primaryWindow,
                    alternativeWindow = plan.alternativeWindow,
                    landPrepGuidance = plan.landPrepGuidance,
                    seedPrepGuidance = plan.seedPrepGuidance,
                    waterManagementGuidance = plan.waterManagementGuidance,
                    seasonalNotes = plan.seasonalNotes,
                    risksAndUncertainties = plan.risksAndUncertainties,
                    explanation = plan.explanation
                )
            )
            syncRowIfAuthenticated("planting_calendars") {
                put("country", plan.country)
                put("region", plan.region)
                put("crop_name", plan.cropName)
                put("variety", plan.variety)
                put("primary_window", plan.primaryWindow)
                put("alternative_window", plan.alternativeWindow)
                put("land_prep_guidance", plan.landPrepGuidance)
                put("seed_prep_guidance", plan.seedPrepGuidance)
                put("water_management_guidance", plan.waterManagementGuidance)
                put("seasonal_notes", plan.seasonalNotes)
                put("risks_and_uncertainties", plan.risksAndUncertainties)
                put("explanation", plan.explanation)
            }
            _snackbarMessage.value = "Saved planting calendar for ${plan.cropName}"
        }
    }

    fun deletePlantingPlan(id: Long) {
        viewModelScope.launch {
            db.savedPlantingPlanDao().deleteById(id)
            _snackbarMessage.value = "Planting plan deleted"
        }
    }

    // Disease Identification, Plant Doctor & Livestock Health Intelligence
    fun analyzeDiseasePhoto(
        cropName: String,
        symptomNotes: String,
        imageUriString: String?,
        imageBase64: String? = null,
        symptomStarted: String = "",
        wateringInfo: String = "",
        recentActivities: String = "",
        growthStage: String = "Vegetative",
        farmLocation: String = "",
        growingConditions: String = "",
        mimeType: String = "image/jpeg"
    ) {
        if (_isAnalyzingDisease.value) return
        val currentProfile = profile.value
        viewModelScope.launch {
            _isAnalyzingDisease.value = true
            try {
                val uploadedObjectKey = if (!imageBase64.isNullOrBlank() &&
                    NeonConfig.isConfigured() &&
                    currentProfile.neonSessionToken.isNotBlank()
                ) {
                    runCatching { Base64.decode(imageBase64, Base64.DEFAULT) }
                        .getOrNull()
                        ?.let { bytes ->
                            neonClient.presignAndUploadFile(
                                bucket = "crop-photos",
                                fileName = "${cropName.ifBlank { "crop" }.lowercase()}-inspection.jpg",
                                contentType = mimeType,
                                fileCategory = "crop_health_photo",
                                bytes = bytes,
                                sessionToken = currentProfile.neonSessionToken
                            ).getOrNull()
                        }.orEmpty()
                } else ""

                val result = aiRepository.analyzeCropPhoto(
                    cropName = cropName,
                    symptomNotes = symptomNotes,
                    profile = currentProfile,
                    imageBase64 = imageBase64,
                    symptomStarted = symptomStarted,
                    wateringInfo = wateringInfo,
                    recentActivities = recentActivities,
                    growthStage = growthStage,
                    farmLocation = farmLocation.ifBlank { currentProfile.region },
                    growingConditions = growingConditions,
                    mimeType = mimeType,
                    imageObjectKey = uploadedObjectKey
                )
                _latestDiseaseResult.value = result
                db.diseaseReportDao().insert(
                    DiseaseReportEntity(
                        remoteId = result.remoteReportId,
                        cropName = cropName.ifBlank { "General Crop" },
                        imageUriString = imageUriString,
                        possibleIssue = result.possibleIssue,
                        confidenceLabel = result.confidenceLabel,
                        visibleSymptoms = result.visibleSymptoms,
                        nextSteps = result.safeNextSteps.joinToString("\n• ", prefix = "• "),
                        symptomStarted = symptomStarted,
                        wateringInfo = wateringInfo,
                        recentActivities = recentActivities,
                        growthStage = growthStage,
                        farmLocation = farmLocation.ifBlank { currentProfile.region },
                        growingConditions = growingConditions,
                        nutrientDeficiency = result.nutrientDeficiencies.joinToString("; "),
                        environmentalStress = result.environmentalStresses.joinToString("; "),
                        preventionSteps = result.preventionRecommendations.joinToString("; "),
                        uncertaintyExplanation = result.uncertaintyLevel,
                        assessmentSource = "ai_preliminary",
                        status = "under_observation",
                        imageObjectKey = uploadedObjectKey,
                        clarifyingQuestionsText = result.clarifyingQuestions.joinToString(" | ")
                    )
                )
            } finally {
                _isAnalyzingDisease.value = false
            }
        }
    }

    fun answerCropClarification(reportId: Long, answer: String) {
        viewModelScope.launch {
            db.diseaseReportDao().updateClarificationAnswer(reportId, answer)
            _snackbarMessage.value = "Clarification saved to inspection report"
        }
    }

    fun proposeHealthKnowledge(
        kind: String,
        title: String,
        category: String,
        affectedCrops: String,
        symptoms: String,
        conditions: String,
        confusedWith: String,
        prevention: String,
        safeManagement: String,
        sources: String
    ) {
        val p = profile.value
        viewModelScope.launch {
            val slug = "$kind-${title.lowercase().replace(Regex("[^a-z0-9]+"), "-").take(40)}-${System.currentTimeMillis()}"
            db.healthKnowledgeDao().insert(
                HealthKnowledgeEntity(
                    slug = slug,
                    kind = kind,
                    title = title,
                    category = category,
                    affectedCrops = affectedCrops,
                    visibleSymptoms = symptoms,
                    associatedConditions = conditions,
                    confusedWith = confusedWith,
                    preventionInfo = prevention,
                    safeManagementGuidance = safeManagement,
                    referenceSources = sources.ifBlank { "Farmer Submission — Pending Verification" },
                    verificationStatus = "pending_review"
                )
            )
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postHealthCentre(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("entity", "knowledge_proposal")
                        put("kind", kind)
                        put("name", title)
                        put("category", category)
                        put("affectedCrops", JSONArray(affectedCrops.split(",").map { it.trim() }.filter { it.isNotBlank() }))
                        put("visibleSymptoms", symptoms)
                        put("associatedConditions", conditions)
                        put("confusedWith", confusedWith)
                        put("preventionInfo", prevention)
                        put("safeManagementGuidance", safeManagement)
                        put("referenceSources", sources)
                    }
                )
            }
            _snackbarMessage.value = "Submitted '$title' for expert verification (pending_review)"
        }
    }

    fun registerLivestockAnimal(
        isGroup: Boolean,
        tagOrName: String,
        species: String,
        breed: String,
        ageLabel: String,
        sex: String,
        headCount: Int,
        productionCategory: String,
        feedingObs: String,
        productionObs: String
    ) {
        val p = profile.value
        viewModelScope.launch {
            var remoteId = ""
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                val resp = neonClient.postHealthCentre(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("entity", if (isGroup) "livestock_group" else "livestock_animal")
                        if (isGroup) {
                            put("groupName", tagOrName)
                            put("headCount", headCount)
                        } else {
                            put("animalTagOrName", tagOrName)
                            put("ageLabel", ageLabel)
                            put("sex", sex)
                        }
                        put("species", species)
                        put("breed", breed)
                        put("farmLocation", p.region)
                        put("productionCategory", productionCategory)
                        put("feedingObservations", feedingObs)
                        put("productionObservations", productionObs)
                    }
                )
                remoteId = resp.getOrNull()?.optJSONObject("item")?.optString("id").orEmpty()
            }
            db.livestockAnimalDao().insert(
                LivestockAnimalEntity(
                    remoteId = remoteId,
                    isGroup = isGroup,
                    tagOrName = tagOrName,
                    species = species,
                    breed = breed,
                    ageLabel = ageLabel,
                    sex = sex,
                    headCount = headCount,
                    farmLocation = p.region,
                    productionCategory = productionCategory,
                    feedingObservations = feedingObs,
                    productionObservations = productionObs
                )
            )
            _snackbarMessage.value = "Registered $tagOrName ($species)"
        }
    }

    fun analyzeLivestockHealth(
        species: String,
        animalOrGroupLabel: String,
        appetiteChanges: String,
        activityChanges: String,
        visibleAbnormalities: String,
        productionChanges: String,
        respiratoryOrDigestive: String,
        behaviorChanges: String,
        otherSymptoms: String,
        imageUriString: String?,
        imageBase64: String?,
        mimeType: String
    ) {
        if (_isAnalyzingLivestock.value) return
        val p = profile.value
        viewModelScope.launch {
            _isAnalyzingLivestock.value = true
            try {
                val uploadedKey = if (!imageBase64.isNullOrBlank() &&
                    NeonConfig.isConfigured() &&
                    p.neonSessionToken.isNotBlank()
                ) {
                    runCatching { Base64.decode(imageBase64, Base64.DEFAULT) }
                        .getOrNull()
                        ?.let { bytes ->
                            neonClient.presignAndUploadFile(
                                bucket = "crop-photos",
                                fileName = "${species.lowercase()}-check.jpg",
                                contentType = mimeType,
                                fileCategory = "livestock_health_photo",
                                bytes = bytes,
                                sessionToken = p.neonSessionToken
                            ).getOrNull()
                        }.orEmpty()
                } else ""

                val result = aiRepository.analyzeLivestockHealth(
                    species = species,
                    animalOrGroupLabel = animalOrGroupLabel,
                    appetiteChanges = appetiteChanges,
                    activityChanges = activityChanges,
                    visibleAbnormalities = visibleAbnormalities,
                    productionChanges = productionChanges,
                    respiratoryOrDigestive = respiratoryOrDigestive,
                    behaviorChanges = behaviorChanges,
                    otherSymptoms = otherSymptoms,
                    profile = p,
                    imageBase64 = imageBase64,
                    mimeType = mimeType,
                    imageObjectKey = uploadedKey
                )
                _latestLivestockResult.value = result
                db.livestockHealthReportDao().insert(
                    LivestockHealthReportEntity(
                        remoteId = result.remoteReportId,
                        species = result.species,
                        animalOrGroupLabel = result.animalOrGroupLabel,
                        appetiteChanges = appetiteChanges,
                        activityChanges = activityChanges,
                        visibleAbnormalities = visibleAbnormalities,
                        productionChanges = productionChanges,
                        respiratoryOrDigestive = respiratoryOrDigestive,
                        behaviorChanges = behaviorChanges,
                        otherSymptoms = otherSymptoms,
                        possibleExplanations = result.possibleExplanations.joinToString("\n• ", prefix = "• "),
                        educationalGuidance = result.educationalGuidance,
                        followUpQuestions = result.followUpQuestions.joinToString("\n• ", prefix = "• "),
                        urgencyCategory = result.urgencyCategory,
                        vetDisclaimer = result.vetDisclaimer,
                        assessmentSource = "ai_preliminary",
                        status = "under_observation",
                        imageUriString = imageUriString,
                        imageObjectKey = uploadedKey
                    )
                )
            } finally {
                _isAnalyzingLivestock.value = false
            }
        }
    }

    fun addLivestockCareRecord(
        recordType: String,
        species: String,
        label: String,
        title: String,
        scheduleSource: String,
        providerName: String,
        findings: String,
        recommendations: String,
        dueInDays: Int?
    ) {
        val p = profile.value
        val dueMillis = dueInDays?.let { System.currentTimeMillis() + it.toLong() * 86_400_000L }
        viewModelScope.launch {
            val careId = db.livestockCareRecordDao().insert(
                LivestockCareRecordEntity(
                    recordType = recordType,
                    species = species,
                    animalOrGroupLabel = label,
                    title = title,
                    scheduleSource = scheduleSource,
                    providerOrVetName = providerName,
                    findingsOrNotes = findings,
                    recommendations = recommendations,
                    dueDateMillis = dueMillis
                )
            )
            if (dueMillis != null) {
                FarmReminderNotifier.scheduleReminder(
                    context = getApplication(),
                    activityId = careId + 50_000L,
                    title = "$title ($label)",
                    cropName = species,
                    category = "Livestock Health",
                    scheduledMillis = dueMillis
                )
            }
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                val entityName = when (recordType) {
                    "vet_visit", "routine_check" -> "veterinary_visit"
                    "reminder" -> "care_reminder"
                    else -> "vaccination_record"
                }
                neonClient.postHealthCentre(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("entity", entityName)
                        put("species", species)
                        put("animalOrGroupLabel", label)
                        put("title", title)
                        put("vaccineOrCheckName", title)
                        put("scheduleSource", scheduleSource)
                        put("providerName", providerName)
                        put("veterinarianName", providerName)
                        put("findings", findings.ifBlank { title })
                        put("professionalRecommendations", recommendations)
                        put("notes", findings)
                        if (dueMillis != null) {
                            put("nextDueDate", toIsoUtc(dueMillis))
                            put("nextCheckDate", toIsoUtc(dueMillis))
                            put("dueDate", toIsoUtc(dueMillis))
                        }
                    }
                )
            }
            _snackbarMessage.value = "Preventive care record saved"
        }
    }

    fun toggleLivestockCareCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch { db.livestockCareRecordDao().setCompleted(id, completed) }
    }

    fun deleteLivestockCareRecord(id: Long) {
        viewModelScope.launch { db.livestockCareRecordDao().deleteById(id) }
    }

    fun updateCropReportFollowUp(id: Long, status: String, notes: String) {
        val p = profile.value
        viewModelScope.launch {
            val report = db.diseaseReportDao().getById(id)
            db.diseaseReportDao().updateFollowUp(id, status, notes)
            if (report != null && report.remoteId.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.patchHealthCentre(
                    p.neonSessionToken,
                    JSONObject().put("action", "update_crop_report").put("reportId", report.remoteId).put("status", status).put("followUpNotes", notes)
                )
            }
            _snackbarMessage.value = "Crop report updated ($status)"
        }
    }

    fun updateLivestockReportFollowUp(id: Long, status: String, notes: String) {
        val p = profile.value
        viewModelScope.launch {
            db.livestockHealthReportDao().updateFollowUp(id, status, notes)
            val remote = livestockHealthReports.value.firstOrNull { it.id == id }?.remoteId.orEmpty()
            if (remote.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.patchLivestockHealth(
                    p.neonSessionToken,
                    JSONObject().put("reportId", remote).put("status", status).put("followUpNotes", notes)
                )
            }
            _snackbarMessage.value = "Livestock report updated ($status)"
        }
    }

    fun requestHealthExpertReview(targetType: String, localId: Long, remoteId: String) {
        val p = profile.value
        viewModelScope.launch {
            if (targetType == "crop_health_report") {
                db.diseaseReportDao().updateFollowUp(localId, "pending_review", "Requested agricultural expert review")
            } else {
                db.livestockHealthReportDao().updateFollowUp(localId, "pending_review", "Requested veterinary/expert review")
            }
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postHealthCentre(
                    p.neonSessionToken,
                    JSONObject()
                        .put("entity", "expert_review_request")
                        .put("targetType", targetType)
                        .put("targetId", remoteId.ifBlank { localId.toString() })
                )
            }
            _snackbarMessage.value = "Expert review requested"
        }
    }

    fun submitHealthFeedback(targetType: String, localId: Long, helpful: Boolean, reportedFailure: Boolean, notes: String) {
        val p = profile.value
        viewModelScope.launch {
            db.healthAssessmentFeedbackDao().insert(
                HealthAssessmentFeedbackEntity(
                    targetType = targetType,
                    targetLocalId = localId,
                    rating = if (helpful) 5 else 2,
                    helpful = helpful,
                    reportedFailure = reportedFailure,
                    feedbackNotes = notes
                )
            )
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postHealthCentre(
                    p.neonSessionToken,
                    JSONObject()
                        .put("entity", "feedback")
                        .put("targetType", targetType)
                        .put("targetId", localId.toString())
                        .put("rating", if (helpful) 5 else 2)
                        .put("helpful", helpful)
                        .put("reportedFailure", reportedFailure)
                        .put("feedbackNotes", notes)
                )
            }
            _snackbarMessage.value = if (reportedFailure) "Failure flag recorded for Admin review" else "Thank you for your feedback"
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

    fun updateCropHarvest(
        id: Long,
        stage: String,
        status: String,
        waterUsageLiters: Double,
        actualYieldKg: Double?,
        harvestNotes: String
    ) {
        viewModelScope.launch {
            val existing = db.farmCropDao().getById(id)
            db.farmCropDao().updateStageAndHarvest(
                id = id,
                stage = stage,
                status = status,
                waterLiters = waterUsageLiters,
                actualYieldKg = actualYieldKg,
                harvestNotes = harvestNotes
            )
            if (existing != null) {
                patchRowIfAuthenticated("farm_crops") {
                    put("crop_name", existing.cropName)
                    put("variety", existing.variety)
                    put("farm_location", existing.plotName)
                    put("growth_stage", stage)
                    put("status", status)
                    put("water_usage_liters", waterUsageLiters)
                    if (actualYieldKg != null) put("actual_yield_kg", actualYieldKg)
                    put("harvest_notes", harvestNotes)
                }
            }
            _snackbarMessage.value = "Water & harvest yield metrics saved"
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

    // Smart Farm Management: Extended Tasks, Plots, Irrigation, Soil, Expenses, Sales, Harvests, Assets
    fun addFarmActivityExtended(
        cropName: String,
        title: String,
        category: String,
        scheduledDateMillis: Long,
        plotName: String,
        priority: String,
        assignedMemberName: String,
        seasonLabel: String,
        reminderEnabled: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            val newId = db.farmActivityDao().insert(
                FarmActivityEntity(
                    cropName = cropName,
                    title = title,
                    category = category,
                    scheduledDateMillis = scheduledDateMillis,
                    isCompleted = false,
                    status = "Pending",
                    priority = priority,
                    plotName = plotName.ifBlank { "Main Plot" },
                    assignedMemberName = assignedMemberName.trim(),
                    seasonLabel = seasonLabel.trim(),
                    reminderEnabled = reminderEnabled,
                    notes = notes.trim()
                )
            )
            if (reminderEnabled && scheduledDateMillis >= System.currentTimeMillis()) {
                FarmReminderNotifier.scheduleReminder(
                    context = getApplication(),
                    activityId = newId,
                    title = title,
                    cropName = cropName,
                    category = category,
                    scheduledMillis = scheduledDateMillis
                )
            }
            syncRowIfAuthenticated("farm_activities") { uid ->
                put("user_id", uid)
                put("plot_name", plotName.ifBlank { "Main Plot" })
                put("crop_name", cropName)
                put("title", title)
                put("category", category)
                put("scheduled_at", toIsoUtc(scheduledDateMillis))
                put("status", "Pending")
                put("priority", priority)
                put("assigned_member_name", assignedMemberName.trim())
                put("season_label", seasonLabel.trim())
                put("notes", notes.trim())
            }
            _snackbarMessage.value = "Task '$title' scheduled"
        }
    }

    fun updateActivityStatus(activity: FarmActivityEntity, newStatus: String) {
        val completed = newStatus == "Completed"
        viewModelScope.launch {
            val updated = activity.copy(status = newStatus, isCompleted = completed)
            db.farmActivityDao().update(updated)
            if (completed || newStatus == "Cancelled") {
                FarmReminderNotifier.cancelReminder(getApplication(), activity.id)
            }
            patchRowIfAuthenticated("farm_activities") {
                put("crop_name", activity.cropName)
                put("title", activity.title)
                put("status", newStatus)
                put("is_completed", completed)
            }
            _snackbarMessage.value = "Task status updated: $newStatus"
        }
    }

    fun addFarmPlot(plot: FarmPlotEntity) {
        viewModelScope.launch {
            db.farmPlotDao().insert(plot)
            syncFarmMgmtIfAuthenticated("plots") {
                put("farm_name", plot.farmName)
                put("plot_name", plot.plotName)
                put("plot_code", plot.plotCode)
                put("size_value", plot.sizeValue)
                put("size_unit", plot.sizeUnit)
                put("soil_type", plot.soilType)
                put("current_crop", plot.currentCrop)
                put("previous_crop", plot.previousCrop)
                put("rotation_history", JSONArray(plot.rotationHistory.split(',').map { it.trim() }.filter { it.isNotBlank() }))
                plot.plantingDateMillis?.let { put("planting_date", toIsoUtc(it)) }
                plot.expectedHarvestDateMillis?.let { put("expected_harvest_date", toIsoUtc(it)) }
                put("irrigation_method", plot.irrigationMethod)
                put("field_status", plot.fieldStatus)
                put("layout_row", plot.layoutRow)
                put("layout_col", plot.layoutCol)
                put("notes", plot.notes)
            }
            _snackbarMessage.value = "Plot '${plot.plotName}' saved"
        }
    }

    fun updateFarmPlot(plot: FarmPlotEntity) {
        viewModelScope.launch {
            db.farmPlotDao().update(plot)
            _snackbarMessage.value = "Plot '${plot.plotName}' updated"
        }
    }

    fun deleteFarmPlot(id: Long) {
        viewModelScope.launch { db.farmPlotDao().deleteById(id) }
    }

    fun addIrrigationLog(log: IrrigationLogEntity) {
        viewModelScope.launch {
            db.irrigationLogDao().insert(log)
            syncFarmMgmtIfAuthenticated("irrigation") {
                put("farm_name", log.farmName)
                put("plot_name", log.plotName)
                put("crop_name", log.cropName)
                put("growth_stage", log.growthStage)
                put("soil_type", log.soilType)
                put("plot_size_acres", log.plotSizeAcres)
                put("irrigation_method", log.irrigationMethod)
                put("water_source", log.waterSource)
                put("water_applied_liters", log.waterAppliedLiters)
                put("duration_minutes", log.durationMinutes)
                put("recent_rainfall_mm", log.recentRainfallMm)
                put("soil_moisture_observation", log.soilMoistureObservation)
                put("water_availability_note", log.waterAvailabilityNote)
                put("measurement_source", log.measurementSource)
                put("weather_context", log.weatherContext)
                log.scheduledNextMillis?.let { put("scheduled_next_at", toIsoUtc(it)) }
                put("notes", log.notes)
            }
            _snackbarMessage.value = "Irrigation record saved (${log.plotName})"
        }
    }

    fun deleteIrrigationLog(id: Long) {
        viewModelScope.launch { db.irrigationLogDao().deleteById(id) }
    }

    fun addSoilTest(test: SoilTestEntity) {
        viewModelScope.launch {
            db.soilTestDao().insert(test)
            syncFarmMgmtIfAuthenticated("soil") {
                put("farm_name", test.farmName)
                put("plot_name", test.plotName)
                put("soil_type", test.soilType)
                if (test.phValue != null) put("ph_value", test.phValue)
                if (test.organicMatterPct != null) put("organic_matter_pct", test.organicMatterPct)
                put("nitrogen_level", test.nitrogenLevel)
                put("phosphorus_level", test.phosphorusLevel)
                put("potassium_level", test.potassiumLevel)
                put("lab_tested", test.labTested)
                put("lab_or_source_name", test.labOrSourceName)
                put("observations", test.observations)
                put("conservation_practices", test.conservationPractices)
                put("test_date", toIsoUtc(test.testDateMillis))
            }
            _snackbarMessage.value = "Soil & fertility record saved"
        }
    }

    fun deleteSoilTest(id: Long) {
        viewModelScope.launch { db.soilTestDao().deleteById(id) }
    }

    fun addDetailedExpense(
        farmName: String,
        category: String,
        title: String,
        amountKes: Double,
        originalCurrency: String,
        originalAmount: Double,
        cropOrActivity: String,
        dateMillis: Long,
        receiptBytes: ByteArray? = null,
        receiptMime: String = "image/jpeg",
        receiptUriString: String = "",
        notes: String = ""
    ) {
        val p = profile.value
        viewModelScope.launch {
            var uploadedKey = ""
            if (receiptBytes != null && receiptBytes.size <= 8 * 1024 * 1024 &&
                NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()
            ) {
                uploadedKey = neonClient.presignAndUploadFile(
                    bucket = "crop-photos",
                    fileName = "receipt-${System.currentTimeMillis()}.jpg",
                    contentType = receiptMime,
                    fileCategory = "expense_receipt",
                    bytes = receiptBytes,
                    sessionToken = p.neonSessionToken
                ).getOrDefault("")
            }
            db.farmFinancialDao().insert(
                FarmFinancialEntity(
                    type = "EXPENSE",
                    category = category,
                    title = title,
                    amountKes = amountKes,
                    dateMillis = dateMillis,
                    farmName = farmName.ifBlank { p.farmName },
                    cropOrActivity = cropOrActivity.trim(),
                    originalCurrency = originalCurrency,
                    originalAmount = originalAmount,
                    receiptUriString = receiptUriString,
                    receiptObjectKey = uploadedKey,
                    notes = notes.trim()
                )
            )
            syncFarmMgmtIfAuthenticated("expenses") {
                put("farm_name", farmName.ifBlank { p.farmName })
                put("category", category)
                put("title", title)
                put("amount", originalAmount)
                put("currency", originalCurrency)
                put("crop_or_activity", cropOrActivity.trim())
                put("expense_date", toIsoUtc(dateMillis))
                put("receipt_object_key", uploadedKey)
                put("notes", notes.trim())
            }
            _snackbarMessage.value = if (uploadedKey.isNotBlank()) "Expense & S3 receipt saved" else "Expense saved"
        }
    }

    fun addIncomeSale(sale: FarmIncomeSaleEntity) {
        viewModelScope.launch {
            db.farmIncomeSaleDao().insert(sale)
            syncFarmMgmtIfAuthenticated("income_sales") {
                put("farm_name", sale.farmName)
                put("sale_category", sale.saleCategory)
                put("item_name", sale.itemName)
                put("quantity", sale.quantity)
                put("unit", sale.unit)
                put("unit_price", sale.unitPriceKes)
                put("total_amount", sale.totalAmountKes)
                put("currency", sale.originalCurrency)
                put("buyer_name", sale.buyerName)
                put("sale_date", toIsoUtc(sale.saleDateMillis))
                put("notes", sale.notes)
            }
            _snackbarMessage.value = "Sale recorded (${sale.itemName})"
        }
    }

    fun deleteIncomeSale(id: Long) {
        viewModelScope.launch { db.farmIncomeSaleDao().deleteById(id) }
    }

    fun addCropHarvest(harvest: CropHarvestEntity) {
        viewModelScope.launch {
            db.cropHarvestDao().insert(harvest)
            syncFarmMgmtIfAuthenticated("harvests") {
                put("farm_name", harvest.farmName)
                put("plot_name", harvest.plotName)
                put("crop_name", harvest.cropName)
                put("variety", harvest.variety)
                put("season_label", harvest.seasonLabel)
                put("area_acres", harvest.areaAcres)
                harvest.plantingDateMillis?.let { put("planting_date", toIsoUtc(it)) }
                harvest.expectedYieldKg?.let { put("expected_yield_kg", it) }
                harvest.actualYieldKg?.let { put("actual_yield_kg", it) }
                put("harvest_date", toIsoUtc(harvest.harvestDateMillis))
                put("yield_unit", harvest.yieldUnit)
                put("quality_grade", harvest.qualityGrade)
                put("post_harvest_loss_kg", harvest.postHarvestLossKg)
                put("storage_location", harvest.storageLocation)
                put("notes", harvest.notes)
            }
            _snackbarMessage.value = "Harvest record saved (${harvest.cropName})"
        }
    }

    fun deleteCropHarvest(id: Long) {
        viewModelScope.launch { db.cropHarvestDao().deleteById(id) }
    }

    fun addFarmAsset(asset: FarmAssetEntity) {
        viewModelScope.launch {
            db.farmAssetDao().insert(asset)
            syncFarmMgmtIfAuthenticated("assets") {
                put("asset_name", asset.assetName)
                put("asset_category", asset.assetCategory)
                put("assigned_farm_name", asset.assignedFarmName)
                put("assigned_plot_name", asset.assignedPlotName)
                asset.purchaseDateMillis?.let { put("purchase_date", toIsoUtc(it)) }
                put("purchase_cost", asset.purchaseCostKes)
                put("currency", "KES")
                put("condition_status", asset.conditionStatus)
                asset.lastMaintenanceMillis?.let { put("last_maintenance_date", toIsoUtc(it)) }
                asset.nextMaintenanceMillis?.let { put("next_maintenance_date", toIsoUtc(it)) }
                put("maintenance_notes", asset.maintenanceNotes)
            }
            _snackbarMessage.value = "Asset '${asset.assetName}' saved"
        }
    }

    fun logAssetMaintenance(asset: FarmAssetEntity, serviceType: String, costKes: Double, performedBy: String, nextDueDays: Int?, notes: String) {
        val now = System.currentTimeMillis()
        val nextMillis = nextDueDays?.takeIf { it > 0 }?.let { now + it * 86_400_000L }
        viewModelScope.launch {
            db.assetMaintenanceDao().insert(
                AssetMaintenanceEntity(
                    assetId = asset.id,
                    serviceDateMillis = now,
                    serviceType = serviceType,
                    costKes = costKes,
                    performedBy = performedBy.trim(),
                    notes = notes.trim()
                )
            )
            db.farmAssetDao().update(
                asset.copy(
                    conditionStatus = "Good",
                    lastMaintenanceMillis = now,
                    nextMaintenanceMillis = nextMillis ?: asset.nextMaintenanceMillis,
                    maintenanceNotes = notes.trim().ifBlank { asset.maintenanceNotes }
                )
            )
            _snackbarMessage.value = "Maintenance logged for ${asset.assetName}"
        }
    }

    fun deleteFarmAsset(id: Long) {
        viewModelScope.launch { db.farmAssetDao().deleteById(id) }
    }

    private suspend fun syncFarmMgmtIfAuthenticated(
        entity: String,
        buildPayload: JSONObject.() -> Unit
    ) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonUserId.isBlank() || p.neonSessionToken.isBlank()) return
        val payload = JSONObject().apply(buildPayload)
        val res = neonClient.postFarmManagementEntity(entity, p.neonSessionToken, payload)
        if (res.isFailure) {
            OfflineSyncManager.enqueue(
                dao = db.pendingSyncDao(),
                idempotencyKey = "farm_${entity}_${java.util.UUID.randomUUID()}",
                endpoint = OfflineSyncManager.ENDPOINT_FARM_MANAGEMENT,
                action = entity,
                label = "Farm record: ${entity.replace('_', ' ')}",
                payload = JSONObject(payload.toString()).put("entity", entity),
                lastError = res.exceptionOrNull()?.message ?: "Offline"
            )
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
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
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
                    sourceLabel = "Farmer Submitted",
                    dataProvider = "Farmer Submitted",
                    collectionDate = today,
                    verificationStatus = "user_submitted"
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
                put("data_provider", "Farmer Submitted")
                put("collection_date", today)
            }
            _snackbarMessage.value = "Market price submitted"
        }
    }

    fun refreshMarketFeeds() {
        if (_isRefreshingMarkets.value) return
        val p = profile.value
        viewModelScope.launch {
            _isRefreshingMarkets.value = true
            if (!NeonConfig.isConfigured()) {
                _marketFeedStatus.value = "Offline mode: showing Sample Reference & Farmer Submitted prices. Deploy /neon-backend for live feed checks."
                _isRefreshingMarkets.value = false
                return@launch
            }
            neonClient.fetchLiveMarketFeed(
                country = p.country,
                refresh = true,
                sessionToken = p.neonSessionToken.takeIf { it.isNotBlank() }
            ).onSuccess { result ->
                val existingKeys = marketEntries.value.map { "${it.commodity}|${it.marketLocation}|${it.verificationStatus}" }.toSet()
                var inserted = 0
                for (i in 0 until result.rows.length()) {
                    val o = result.rows.optJSONObject(i) ?: continue
                    val commodity = o.optString("commodity")
                    val marketLoc = o.optString("market_location")
                    val verStatus = o.optString("verification_status", "user_submitted")
                    if (commodity.isNotBlank() && "$commodity|$marketLoc|$verStatus" !in existingKeys) {
                        db.marketEntryDao().insert(
                            MarketEntryEntity(
                                commodity = commodity,
                                category = o.optString("category", "Crop"),
                                marketLocation = marketLoc,
                                wholesalePriceKes = o.optDouble("wholesale_price", 0.0),
                                retailPriceKes = o.optDouble("retail_price", 0.0),
                                unit = o.optString("unit", "per kg"),
                                trend = o.optString("trend", "STABLE").uppercase(),
                                buyerInfo = o.optString("buyer_info", "Local Wholesalers"),
                                sourceLabel = o.optString("source_name", "Synced Record"),
                                dataProvider = o.optString("data_provider", "Neon Market Feed"),
                                collectionDate = o.optString("collection_date", "2026-01-15"),
                                verificationStatus = verStatus
                            )
                        )
                        inserted++
                    }
                }
                _marketFeedStatus.value = "${result.liveFeedNote} ($inserted new row(s) merged)"
                _snackbarMessage.value = "Market feeds synced ($inserted new)"
            }.onFailure { err ->
                _marketFeedStatus.value = "Market sync unavailable (${err.localizedMessage ?: "offline"}); no prices were fabricated."
            }
            _isRefreshingMarkets.value = false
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

    // Livestock Farm Records & Vaccination Reminders
    fun addFarmLivestock(
        species: String,
        herdName: String,
        headCount: Int,
        purpose: String,
        housingType: String,
        vaccinationNotes: String,
        vaccineDaysAhead: Int? = null
    ) {
        val nextVacMillis = vaccineDaysAhead?.takeIf { it >= 0 }?.let {
            System.currentTimeMillis() + it * 86_400_000L
        }
        viewModelScope.launch {
            val id = db.farmLivestockDao().insert(
                FarmLivestockEntity(
                    species = species.trim(),
                    herdName = herdName.trim().ifBlank { "Main Herd" },
                    headCount = headCount.coerceAtLeast(1),
                    purpose = purpose.trim().ifBlank { "Mixed" },
                    housingType = housingType.trim().ifBlank { "Semi-Intensive" },
                    vaccinationNotes = vaccinationNotes.trim(),
                    nextVaccinationAtMillis = nextVacMillis
                )
            )
            if (nextVacMillis != null) {
                FarmReminderNotifier.scheduleReminder(
                    context = getApplication(),
                    activityId = 90_000L + id,
                    title = "Vaccination check for $herdName ($species)",
                    cropName = species,
                    category = "Livestock Vaccine",
                    scheduledMillis = nextVacMillis
                )
            }
            syncRowIfAuthenticated("farm_livestock") { uid ->
                put("user_id", uid)
                put("species", species.trim())
                put("herd_name", herdName.trim().ifBlank { "Main Herd" })
                put("head_count", headCount.coerceAtLeast(1))
                put("purpose", purpose)
                put("housing_type", housingType)
                put("vaccination_notes", vaccinationNotes.trim())
                if (nextVacMillis != null) put("next_vaccination_at", toIsoUtc(nextVacMillis))
                put("health_status", "Healthy")
            }
            _snackbarMessage.value = "$species ($headCount) registered in Farm Planner"
        }
    }

    fun updateLivestockHealth(id: Long, healthStatus: String, headCount: Int) {
        viewModelScope.launch {
            val existing = db.farmLivestockDao().getById(id) ?: return@launch
            db.farmLivestockDao().update(existing.copy(healthStatus = healthStatus, headCount = headCount.coerceAtLeast(0)))
            patchRowIfAuthenticated("farm_livestock") {
                put("species", existing.species)
                put("herd_name", existing.herdName)
                put("head_count", headCount.coerceAtLeast(0))
                put("health_status", healthStatus)
                put("vaccination_notes", existing.vaccinationNotes)
            }
        }
    }

    fun deleteFarmLivestock(id: Long) {
        viewModelScope.launch {
            val existing = db.farmLivestockDao().getById(id)
            db.farmLivestockDao().deleteById(id)
            if (existing != null) {
                deleteRowIfAuthenticated("farm_livestock", key = existing.species, secondary = existing.herdName)
            }
        }
    }

    // In-App Notifications & Preferences
    fun refreshLocalNotifications() {
        viewModelScope.launch {
            val p = profile.value
            if (!p.notifInApp) return@launch
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val dailyKey = "daily:tip:$todayKey"
            if (db.appNotificationDao().getByDedupeKey(dailyKey) == null) {
                val isSw = p.language == AppLanguage.SWAHILI
                db.appNotificationDao().insert(
                    AppNotificationEntity(
                        category = "daily_tip",
                        title = if (isSw) "Dokezo la Kilimo Leo (${p.region})" else "Daily Agronomy Tip (${p.region})",
                        message = if (isSw) {
                            "Kagua unyevu wa udongo (${p.soilType}) asubuhi na uangalie chini ya majani kuwahi wadudu."
                        } else {
                            "Inspect ${p.soilType} moisture 10 cm deep this morning and scout leaf undersides before midday heat."
                        },
                        dedupeKey = dailyKey
                    )
                )
            }
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.fetchNotifications(p.neonSessionToken).getOrNull()?.forEach { n ->
                    if (db.appNotificationDao().getByDedupeKey(n.dedupeKey) == null) {
                        db.appNotificationDao().insert(
                            AppNotificationEntity(
                                remoteId = n.remoteId,
                                category = n.category,
                                title = n.title,
                                message = n.message,
                                isRead = n.isRead,
                                dedupeKey = n.dedupeKey,
                                channel = n.channel,
                                createdAtMillis = parseIsoUtc(n.createdAtIso)
                            )
                        )
                    }
                }
            }
        }
    }

    fun markNotificationRead(notification: AppNotificationEntity, isRead: Boolean) {
        viewModelScope.launch {
            db.appNotificationDao().setRead(notification.id, isRead)
            val p = profile.value
            if (notification.remoteId.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.patchNotificationAction(
                    p.neonSessionToken,
                    JSONObject().put("action", "mark_read").put("id", notification.remoteId).put("isRead", isRead)
                )
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            db.appNotificationDao().markAllRead()
            val p = profile.value
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.patchNotificationAction(
                    p.neonSessionToken,
                    JSONObject().put("action", "mark_all_read")
                )
            }
        }
    }

    fun updateNotificationPrefs(inApp: Boolean, email: Boolean, push: Boolean, weather: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationPrefs(inApp, email, push, weather)
            val p = profile.value
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.patchNotificationAction(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("action", "update_preferences")
                        put("inAppEnabled", inApp)
                        put("emailEnabled", email)
                        put("pushEnabled", push)
                        put("weatherAlertsEnabled", weather)
                    }
                )
            }
            _snackbarMessage.value = "Notification preferences updated"
        }
    }

    // Object Storage Document / Photo Vault
    fun uploadVaultDocument(
        fileName: String,
        contentType: String,
        fileCategory: String,
        bytes: ByteArray,
        localUriString: String = ""
    ) {
        val allowed = setOf("image/jpeg", "image/png", "image/webp", "application/pdf")
        if (contentType !in allowed) {
            _snackbarMessage.value = "Unsupported file type. Use JPEG, PNG, WebP, or PDF."
            return
        }
        if (bytes.size > 8 * 1024 * 1024) {
            _snackbarMessage.value = "File exceeds maximum 8 MB upload limit."
            return
        }
        val p = profile.value
        viewModelScope.launch {
            val remoteKey = if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.presignAndUploadFile(
                    bucket = "crop-photos",
                    fileName = fileName,
                    contentType = contentType,
                    fileCategory = fileCategory,
                    bytes = bytes,
                    sessionToken = p.neonSessionToken
                ).getOrNull()
            } else null

            val storedKey = remoteKey ?: "local/${fileCategory}/${System.currentTimeMillis()}-$fileName"
            db.storedFileDao().insert(
                StoredFileEntity(
                    bucket = "crop-photos",
                    objectKey = storedKey,
                    fileCategory = fileCategory,
                    mimeType = contentType,
                    sizeBytes = bytes.size.toLong(),
                    localUriString = localUriString
                )
            )
            _snackbarMessage.value = if (remoteKey != null) {
                "Uploaded to Neon S3 Object Storage"
            } else {
                "Saved locally (connect Neon to sync S3 object)"
            }
        }
    }

    fun deleteVaultFile(bucket: String, objectKey: String) {
        val p = profile.value
        viewModelScope.launch {
            db.storedFileDao().deleteByObjectKey(objectKey)
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && !objectKey.startsWith("local/")) {
                neonClient.deleteStoredFile(bucket, objectKey, p.neonSessionToken)
            }
            _snackbarMessage.value = "File removed from vault"
        }
    }

    // Admin Moderation & System Monitoring
    fun refreshAdminDashboard() {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            _isAdminLoading.value = true
            neonClient.fetchAdminDashboard(p.neonSessionToken)
                .onSuccess { _adminDashboardStats.value = it }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Admin stats unavailable" }
            _isAdminLoading.value = false
        }
    }

    fun updateAdminUserRole(targetUserId: String, role: String, expertVerified: Boolean, accountStatus: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject().apply {
                    put("action", "update_user_role")
                    put("userId", targetUserId)
                    put("role", role)
                    put("expertVerified", expertVerified)
                    put("accountStatus", accountStatus)
                }
            ).onSuccess {
                _snackbarMessage.value = "Updated user role to $role"
                refreshAdminDashboard()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Role update rejected"
            }
        }
    }

    fun toggleAdminProvider(providerKey: String, enabled: Boolean) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject()
                    .put("action", "toggle_provider")
                    .put("providerKey", providerKey)
                    .put("enabled", enabled)
            ).onSuccess {
                _snackbarMessage.value = "Provider '$providerKey' ${if (enabled) "enabled" else "paused"}"
                refreshAdminDashboard()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Provider toggle failed"
            }
        }
    }

    fun triggerAdminCronJob(job: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject().put("action", "trigger_cron").put("job", job)
            ).onSuccess {
                _snackbarMessage.value = "Cron job '$job' executed"
                refreshAdminDashboard()
                refreshLocalNotifications()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Cron trigger failed"
            }
        }
    }

    fun reviewRemoteHealthReport(targetType: String, remoteId: String, reviewerNotes: String, status: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject()
                    .put("action", "review_health_report")
                    .put("targetType", targetType)
                    .put("id", remoteId)
                    .put("reviewerNotes", reviewerNotes)
                    .put("status", status)
            ).onSuccess {
                _snackbarMessage.value = "Health report marked expert_reviewed"
                refreshAdminDashboard()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Report review failed"
            }
        }
    }

    fun verifyRemoteHealthKnowledge(kind: String, remoteId: String, decision: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject()
                    .put("action", "verify_health_knowledge")
                    .put("kind", kind)
                    .put("id", remoteId)
                    .put("verificationStatus", decision)
            ).onSuccess {
                _snackbarMessage.value = "Health knowledge updated ($decision)"
                refreshAdminDashboard()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Verification update failed"
            }
        }
    }

    fun verifyLocalHealthKnowledge(id: Long, decision: String) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        viewModelScope.launch {
            db.healthKnowledgeDao().updateVerification(id, decision, today)
            _snackbarMessage.value = "Local health entry marked $decision"
        }
    }

    fun resolveRemoteExpertReview(reviewId: String, notes: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject()
                    .put("action", "resolve_expert_review")
                    .put("id", reviewId)
                    .put("status", "completed")
                    .put("reviewerNotes", notes)
            ).onSuccess {
                _snackbarMessage.value = "Expert review completed"
                refreshAdminDashboard()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Expert review update failed"
            }
        }
    }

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
        val res = neonClient.createDocument(collectionId, p.neonSessionToken, payload)
        if (res.isFailure) {
            OfflineSyncManager.enqueue(
                dao = db.pendingSyncDao(),
                idempotencyKey = "create_${collectionId}_${java.util.UUID.randomUUID()}",
                endpoint = OfflineSyncManager.ENDPOINT_DATA_CREATE,
                action = collectionId,
                label = "Save ${collectionId.replace('_', ' ')}",
                payload = OfflineSyncManager.buildTablePayload(collectionId, payload),
                lastError = res.exceptionOrNull()?.message ?: "Offline"
            )
        }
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
        val res = neonClient.patchDocument(collectionId, p.neonSessionToken, payload)
        if (res.isFailure) {
            OfflineSyncManager.enqueue(
                dao = db.pendingSyncDao(),
                idempotencyKey = "patch_${collectionId}_${java.util.UUID.randomUUID()}",
                endpoint = OfflineSyncManager.ENDPOINT_DATA_PATCH,
                action = collectionId,
                label = "Update ${collectionId.replace('_', ' ')}",
                payload = OfflineSyncManager.buildTablePayload(collectionId, payload),
                lastError = res.exceptionOrNull()?.message ?: "Offline"
            )
        }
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

    // =====================================================
    // AgriSmart Agricultural Marketplace Operations
    // =====================================================

    fun syncMarketplace() {
        val p = profile.value
        val token = p.neonSessionToken.takeIf { it.isNotBlank() }
        if (!NeonConfig.isConfigured()) return
        viewModelScope.launch {
            _isMarketplaceBusy.value = true
            neonClient.fetchMarketplace("home", emptyMap(), token).onSuccess { root ->
                val listingsArr = root.optJSONArray("listings") ?: JSONArray()
                val remoteListings = (0 until listingsArr.length()).mapNotNull { i ->
                    val o = listingsArr.optJSONObject(i) ?: return@mapNotNull null
                    val rid = o.optString("id")
                    if (rid.isBlank()) return@mapNotNull null
                    MarketplaceListingEntity(
                        remoteId = rid,
                        sellerId = o.optString("seller_id"),
                        sellerDisplayName = o.optString("seller_display_name", "Farmer"),
                        listingType = o.optString("listing_type", "produce"),
                        title = o.optString("title"),
                        category = o.optString("category"),
                        description = o.optString("description"),
                        availableQuantity = o.optDouble("available_quantity", 1.0),
                        unit = o.optString("unit", "kg"),
                        askingPrice = o.optDouble("asking_price", 0.0),
                        currency = o.optString("currency", "KES"),
                        country = o.optString("country", "Kenya"),
                        region = o.optString("region", "Nakuru"),
                        collectionDeliveryLocation = o.optString("collection_delivery_location"),
                        harvestDate = o.optString("harvest_date"),
                        qualityGrade = o.optString("quality_grade", "Standard Commercial"),
                        availabilityStatus = o.optString("availability_status", "Available"),
                        contactPreference = o.optString("contact_preference", "In-App Inquiry Only"),
                        publicPhone = o.optString("public_phone"),
                        verificationStatus = o.optString("verification_status", "Unverified"),
                        moderationStatus = o.optString("moderation_status", "approved"),
                        isFeatured = o.optBoolean("is_featured", false),
                        imageObjectKey = o.optJSONArray("images")?.optJSONObject(0)?.optString("object_key").orEmpty(),
                        isMine = o.optString("seller_id") == p.neonUserId && p.neonUserId.isNotBlank(),
                        createdAtMillis = parseIsoUtc(o.optString("created_at"))
                    )
                }
                if (remoteListings.isNotEmpty()) {
                    db.marketplaceListingDao().clearRemoteFeed()
                    db.marketplaceListingDao().insertAll(remoteListings)
                }

                val reqArr = root.optJSONArray("featuredBuyers") ?: JSONArray()
                val remoteReqs = (0 until reqArr.length()).mapNotNull { i ->
                    val o = reqArr.optJSONObject(i) ?: return@mapNotNull null
                    val rid = o.optString("id")
                    if (rid.isBlank()) return@mapNotNull null
                    BuyerRequirementEntity(
                        remoteId = rid,
                        buyerId = o.optString("buyer_id"),
                        buyerDisplayName = o.optString("buyer_display_name", "Buyer"),
                        buyerCategory = o.optString("buyer_category", "Wholesalers"),
                        productNeeded = o.optString("product_needed"),
                        category = o.optString("category", "Other agricultural products"),
                        quantityRequired = o.optDouble("quantity_required", 1.0),
                        unit = o.optString("unit", "kg"),
                        preferredPriceMin = o.optDouble("preferred_price_min").takeIf { !it.isNaN() && it > 0 },
                        preferredPriceMax = o.optDouble("preferred_price_max").takeIf { !it.isNaN() && it > 0 },
                        currency = o.optString("currency", "KES"),
                        country = o.optString("country", "Kenya"),
                        region = o.optString("region", "Nairobi"),
                        requiredDeliveryDate = o.optString("required_delivery_date"),
                        isMine = o.optString("buyer_id") == p.neonUserId && p.neonUserId.isNotBlank()
                    )
                }
                if (remoteReqs.isNotEmpty()) {
                    db.buyerRequirementDao().clearRemoteFeed()
                    db.buyerRequirementDao().insertAll(remoteReqs)
                }

                val supArr = root.optJSONArray("verifiedSuppliers") ?: JSONArray()
                val remoteSups = (0 until supArr.length()).mapNotNull { i ->
                    val o = supArr.optJSONObject(i) ?: return@mapNotNull null
                    val rid = o.optString("id")
                    if (rid.isBlank()) return@mapNotNull null
                    val catsArr = o.optJSONArray("categories_json")
                    val catsText = if (catsArr != null) {
                        (0 until catsArr.length()).mapNotNull { j -> catsArr.optString(j).takeIf { it.isNotBlank() } }.joinToString(", ")
                    } else ""
                    SupplierProfileEntity(
                        remoteId = rid,
                        userId = o.optString("user_id"),
                        businessName = o.optString("business_name"),
                        description = o.optString("description"),
                        country = o.optString("country"),
                        region = o.optString("region"),
                        categoriesText = catsText,
                        websiteUrl = o.optString("website_url"),
                        verificationStatus = o.optString("verification_status", "Pending review"),
                        isMine = o.optString("user_id") == p.neonUserId && p.neonUserId.isNotBlank()
                    )
                }
                if (remoteSups.isNotEmpty()) {
                    db.supplierProfileDao().clearRemoteFeed()
                    db.supplierProfileDao().insertAll(remoteSups)
                }
            }

            if (token != null) {
                neonClient.fetchMarketplace("profile", emptyMap(), token).onSuccess { json ->
                    val pr = json.optJSONObject("profile")
                    if (pr != null) {
                        db.marketplaceProfileDao().upsert(
                            MarketplaceProfileEntity(
                                userKey = p.neonUserId.ifBlank { "local_user" },
                                displayName = pr.optString("display_name", p.fullName),
                                accountRole = pr.optString("account_role", "Farmer"),
                                buyerCategory = pr.optString("buyer_category"),
                                organizationName = pr.optString("organization_name"),
                                country = pr.optString("country", p.country),
                                region = pr.optString("region", p.region),
                                preferredCurrency = pr.optString("preferred_currency", p.currency.code),
                                preferredUnit = pr.optString("preferred_unit", "kg"),
                                contactPreference = pr.optString("contact_preference", "In-App Inquiry Only"),
                                publicPhone = pr.optString("public_phone"),
                                publicEmail = pr.optString("public_email"),
                                shareContactPublicly = pr.optBoolean("share_contact_publicly", false),
                                bio = pr.optString("bio"),
                                verificationStatus = pr.optString("verification_status", "Unverified")
                            )
                        )
                    }
                }
                neonClient.fetchMarketplaceCommerce(token).onSuccess { c ->
                    val inqArr = c.optJSONArray("inquiries") ?: JSONArray()
                    for (i in 0 until inqArr.length()) {
                        val o = inqArr.optJSONObject(i) ?: continue
                        val rid = o.optString("id")
                        if (rid.isBlank() || db.marketplaceInquiryDao().getByRemoteId(rid) != null) continue
                        val msgs = o.optJSONArray("messages")?.toString() ?: "[]"
                        db.marketplaceInquiryDao().insert(
                            MarketplaceInquiryEntity(
                                remoteId = rid,
                                listingRemoteId = o.optString("listing_id"),
                                requirementRemoteId = o.optString("requirement_id"),
                                senderId = o.optString("sender_id"),
                                recipientId = o.optString("recipient_id"),
                                senderName = o.optString("sender_name", "Member"),
                                recipientName = o.optString("recipient_name", "Counterparty"),
                                subject = o.optString("subject", "Marketplace Inquiry"),
                                status = o.optString("status", "New"),
                                latestMessage = o.optJSONArray("messages")?.let { arr ->
                                    if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("message_text").orEmpty() else ""
                                }.orEmpty(),
                                messagesJson = msgs,
                                updatedAtMillis = parseIsoUtc(o.optString("updated_at"))
                            )
                        )
                    }
                    val ordArr = c.optJSONArray("orders") ?: JSONArray()
                    for (i in 0 until ordArr.length()) {
                        val o = ordArr.optJSONObject(i) ?: continue
                        val rid = o.optString("id")
                        if (rid.isBlank() || db.marketplaceOrderDao().getByRemoteId(rid) != null) continue
                        db.marketplaceOrderDao().insert(
                            MarketplaceOrderEntity(
                                remoteId = rid,
                                buyerId = o.optString("buyer_id"),
                                sellerId = o.optString("seller_id"),
                                buyerName = o.optString("buyer_name", "Buyer"),
                                sellerName = o.optString("seller_name", "Seller"),
                                productTitle = o.optString("product_title"),
                                quantity = o.optDouble("quantity", 1.0),
                                unit = o.optString("unit", "kg"),
                                agreedUnitPrice = o.optDouble("agreed_unit_price", 0.0),
                                currency = o.optString("currency", "KES"),
                                totalAmount = o.optDouble("total_amount", 0.0),
                                deliveryArrangement = o.optString("delivery_arrangement"),
                                orderStatus = o.optString("order_status", "Agreement reached"),
                                paymentStatus = o.optString("payment_status", "unverified_manual_record"),
                                notes = o.optString("notes"),
                                transactionDateMillis = parseIsoUtc(o.optString("created_at"))
                            )
                        )
                    }
                }
            }
            _isMarketplaceBusy.value = false
        }
    }

    fun saveMarketplaceProfile(
        displayName: String,
        accountRole: String,
        buyerCategory: String,
        organizationName: String,
        country: String,
        region: String,
        preferredCurrency: String,
        preferredUnit: String,
        contactPreference: String,
        publicPhone: String,
        publicEmail: String,
        shareContactPublicly: Boolean,
        bio: String
    ) {
        val p = profile.value
        val existingVer = marketplaceProfile.value?.verificationStatus ?: "Unverified"
        val entity = MarketplaceProfileEntity(
            userKey = p.neonUserId.ifBlank { "local_user" },
            displayName = displayName.trim().ifBlank { p.fullName },
            accountRole = accountRole,
            buyerCategory = buyerCategory,
            organizationName = organizationName.trim(),
            country = country.trim().ifBlank { p.country },
            region = region.trim().ifBlank { p.region },
            preferredCurrency = preferredCurrency.ifBlank { p.currency.code },
            preferredUnit = preferredUnit.ifBlank { "kg" },
            contactPreference = contactPreference,
            publicPhone = if (shareContactPublicly) publicPhone.trim() else "",
            publicEmail = if (shareContactPublicly) publicEmail.trim() else "",
            shareContactPublicly = shareContactPublicly,
            bio = bio.trim(),
            verificationStatus = existingVer,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            db.marketplaceProfileDao().upsert(entity)
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("action", "upsert_profile")
                        put("displayName", entity.displayName)
                        put("accountRole", entity.accountRole)
                        put("buyerCategory", entity.buyerCategory)
                        put("organizationName", entity.organizationName)
                        put("country", entity.country)
                        put("region", entity.region)
                        put("preferredCurrency", entity.preferredCurrency)
                        put("preferredUnit", entity.preferredUnit)
                        put("contactPreference", entity.contactPreference)
                        put("publicPhone", entity.publicPhone)
                        put("publicEmail", entity.publicEmail)
                        put("shareContactPublicly", entity.shareContactPublicly)
                        put("bio", entity.bio)
                    }
                )
            }
            _snackbarMessage.value = "Marketplace profile updated"
        }
    }

    fun createMarketplaceListing(
        listingType: String,
        title: String,
        category: String,
        description: String,
        quantity: Double,
        unit: String,
        askingPrice: Double,
        currency: String,
        country: String,
        region: String,
        collectionLocation: String,
        harvestDate: String,
        qualityGrade: String,
        contactPreference: String,
        photoBytes: ByteArray? = null,
        photoMime: String = "image/jpeg",
        photoUriString: String = ""
    ) {
        val p = profile.value
        val sellerName = marketplaceProfile.value?.displayName ?: p.fullName
        val safeGrade = MarketplaceCatalog.sanitizeQualityGrade(qualityGrade)
        viewModelScope.launch {
            _isMarketplaceBusy.value = true
            var uploadedKey = ""
            if (photoBytes != null && photoBytes.size <= 8 * 1024 * 1024 &&
                NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()
            ) {
                uploadedKey = neonClient.presignAndUploadFile(
                    bucket = "crop-photos",
                    fileName = "listing-${System.currentTimeMillis()}.jpg",
                    contentType = photoMime,
                    fileCategory = "marketplace_listing_photo",
                    bytes = photoBytes,
                    sessionToken = p.neonSessionToken
                ).getOrDefault("")
            }
            var remoteId = ""
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                val listingPayload = JSONObject().apply {
                    put("action", "create_listing")
                    put("sellerDisplayName", sellerName)
                    put("listingType", listingType)
                    put("title", title.trim())
                    put("category", category)
                    put("description", description.trim())
                    put("availableQuantity", quantity)
                    put("unit", unit)
                    put("askingPrice", askingPrice)
                    put("currency", currency)
                    put("country", country.trim())
                    put("region", region.trim())
                    put("collectionDeliveryLocation", collectionLocation.trim())
                    put("harvestDate", harvestDate.trim())
                    put("qualityGrade", safeGrade)
                    put("availabilityStatus", "Available")
                    put("contactPreference", contactPreference)
                    if (uploadedKey.isNotBlank()) put("imageObjectKey", uploadedKey)
                }
                neonClient.postMarketplace(p.neonSessionToken, listingPayload)
                    .onSuccess { res ->
                        remoteId = res.optJSONObject("listing")?.optString("id").orEmpty()
                    }
                    .onFailure { err ->
                        OfflineSyncManager.enqueue(
                            dao = db.pendingSyncDao(),
                            idempotencyKey = "mkt_listing_${java.util.UUID.randomUUID()}",
                            endpoint = OfflineSyncManager.ENDPOINT_MARKETPLACE,
                            action = "create_listing",
                            label = "Marketplace listing: ${title.trim().take(36)}",
                            payload = listingPayload,
                            lastError = err.message ?: "Offline"
                        )
                    }
            }
            db.marketplaceListingDao().insert(
                MarketplaceListingEntity(
                    remoteId = remoteId,
                    sellerId = p.neonUserId.ifBlank { "local_user" },
                    sellerDisplayName = sellerName,
                    listingType = listingType,
                    title = title.trim(),
                    category = category,
                    description = description.trim(),
                    availableQuantity = quantity,
                    unit = unit,
                    askingPrice = askingPrice,
                    currency = currency,
                    country = country.trim(),
                    region = region.trim(),
                    collectionDeliveryLocation = collectionLocation.trim(),
                    harvestDate = harvestDate.trim(),
                    qualityGrade = safeGrade,
                    availabilityStatus = "Available",
                    contactPreference = contactPreference,
                    verificationStatus = "Unverified",
                    moderationStatus = if (remoteId.isNotBlank()) "pending_review" else "approved",
                    imageUriString = photoUriString,
                    imageObjectKey = uploadedKey,
                    isMine = true
                )
            )
            _isMarketplaceBusy.value = false
            _snackbarMessage.value = "Listing published to AgriSmart Marketplace"
        }
    }

    fun toggleListingPaused(listing: MarketplaceListingEntity) {
        val next = if (listing.availabilityStatus == "Paused") "Available" else "Paused"
        val p = profile.value
        viewModelScope.launch {
            db.marketplaceListingDao().update(listing.copy(availabilityStatus = next))
            if (listing.remoteId.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().put("action", "pause_listing").put("id", listing.remoteId).put("paused", next == "Paused")
                )
            }
            _snackbarMessage.value = "Listing marked $next"
        }
    }

    fun renewMarketplaceListing(listing: MarketplaceListingEntity) {
        val p = profile.value
        val nextExp = System.currentTimeMillis() + 30L * 86_400_000L
        viewModelScope.launch {
            db.marketplaceListingDao().update(listing.copy(availabilityStatus = "Available", expiresAtMillis = nextExp))
            if (listing.remoteId.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().put("action", "renew_listing").put("id", listing.remoteId)
                )
            }
            _snackbarMessage.value = "Listing renewed for 30 days"
        }
    }

    fun deleteMarketplaceListing(listing: MarketplaceListingEntity) {
        val p = profile.value
        viewModelScope.launch {
            db.marketplaceListingDao().deleteById(listing.id)
            if (listing.remoteId.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.deleteMarketplace("listing", listing.remoteId, p.neonSessionToken)
            }
            _snackbarMessage.value = "Listing removed"
        }
    }

    fun createBuyerRequirement(
        buyerCategory: String,
        productNeeded: String,
        category: String,
        quantityRequired: Double,
        unit: String,
        minPrice: Double?,
        maxPrice: Double?,
        currency: String,
        country: String,
        region: String,
        deliveryPreference: String,
        requiredDeliveryDate: String,
        qualityRequirements: String,
        additionalInfo: String
    ) {
        val p = profile.value
        val buyerName = marketplaceProfile.value?.displayName ?: p.fullName
        viewModelScope.launch {
            var remoteId = ""
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("action", "create_requirement")
                        put("buyerDisplayName", buyerName)
                        put("buyerCategory", buyerCategory)
                        put("productNeeded", productNeeded.trim())
                        put("category", category)
                        put("quantityRequired", quantityRequired)
                        put("unit", unit)
                        if (minPrice != null) put("preferredPriceMin", minPrice)
                        if (maxPrice != null) put("preferredPriceMax", maxPrice)
                        put("currency", currency)
                        put("country", country.trim())
                        put("region", region.trim())
                        put("deliveryPreference", deliveryPreference.trim())
                        put("requiredDeliveryDate", requiredDeliveryDate.trim())
                        put("qualityRequirements", qualityRequirements.trim())
                        put("additionalInfo", additionalInfo.trim())
                    }
                ).onSuccess { res ->
                    remoteId = res.optJSONObject("requirement")?.optString("id").orEmpty()
                }
            }
            db.buyerRequirementDao().insert(
                BuyerRequirementEntity(
                    remoteId = remoteId,
                    buyerId = p.neonUserId.ifBlank { "local_user" },
                    buyerDisplayName = buyerName,
                    buyerCategory = buyerCategory,
                    productNeeded = productNeeded.trim(),
                    category = category,
                    quantityRequired = quantityRequired,
                    unit = unit,
                    preferredPriceMin = minPrice,
                    preferredPriceMax = maxPrice,
                    currency = currency,
                    country = country.trim(),
                    region = region.trim(),
                    deliveryPreference = deliveryPreference.trim(),
                    requiredDeliveryDate = requiredDeliveryDate.trim(),
                    qualityRequirements = qualityRequirements.trim(),
                    additionalInfo = additionalInfo.trim(),
                    status = "Open",
                    isMine = true
                )
            )
            _snackbarMessage.value = "Buyer purchase request posted"
        }
    }

    fun registerSupplierProfile(
        businessName: String,
        description: String,
        country: String,
        region: String,
        contactInfo: String,
        categories: List<String>,
        websiteUrl: String,
        productSummary: String,
        registrationRef: String
    ) {
        val p = profile.value
        viewModelScope.launch {
            var remoteId = ""
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("action", "upsert_supplier")
                        put("businessName", businessName.trim())
                        put("description", description.trim())
                        put("country", country.trim())
                        put("region", region.trim())
                        put("contactInfo", contactInfo.trim())
                        put("categories", JSONArray(categories))
                        put("websiteUrl", websiteUrl.trim())
                        put("registrationRef", registrationRef.trim())
                        put("supportingNotes", productSummary.trim())
                    }
                ).onSuccess { res ->
                    remoteId = res.optJSONObject("supplier")?.optString("id").orEmpty()
                }
            }
            db.supplierProfileDao().insert(
                SupplierProfileEntity(
                    remoteId = remoteId,
                    userId = p.neonUserId.ifBlank { "local_user" },
                    businessName = businessName.trim(),
                    description = description.trim(),
                    country = country.trim(),
                    region = region.trim(),
                    contactInfo = contactInfo.trim().ifBlank { "In-App Inquiry Only" },
                    categoriesText = categories.joinToString(", "),
                    websiteUrl = websiteUrl.trim(),
                    productSummary = productSummary.trim(),
                    verificationStatus = "Pending review",
                    isMine = true
                )
            )
            _snackbarMessage.value = "Supplier profile & verification application submitted"
        }
    }

    fun toggleMarketplaceFavorite(targetType: String, targetId: String, title: String, subtitle: String) {
        val key = "$targetType:$targetId"
        val p = profile.value
        viewModelScope.launch {
            val existing = db.marketplaceFavoriteDao().getByKey(key)
            if (existing != null) {
                db.marketplaceFavoriteDao().deleteByKey(key)
                _snackbarMessage.value = "Removed from Saved Products"
            } else {
                db.marketplaceFavoriteDao().upsert(
                    MarketplaceFavoriteEntity(
                        compositeKey = key,
                        targetType = targetType,
                        targetId = targetId,
                        titleSnapshot = title,
                        subtitleSnapshot = subtitle
                    )
                )
                _snackbarMessage.value = "Saved to Saved Products"
            }
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().put("action", "toggle_favorite").put("targetType", targetType).put("targetId", targetId)
                )
            }
        }
    }

    fun sendMarketplaceInquiry(
        listingRemoteId: String = "",
        requirementRemoteId: String = "",
        recipientId: String,
        recipientName: String,
        subject: String,
        messageText: String,
        proposedQty: Double? = null,
        proposedUnitPrice: Double? = null,
        unit: String = "kg",
        currency: String = "KES",
        sharedContactInfo: String = ""
    ) {
        val p = profile.value
        val myName = marketplaceProfile.value?.displayName ?: p.fullName
        val myId = p.neonUserId.ifBlank { "local_user" }
        val status = if (proposedUnitPrice != null) "Negotiating" else "New"
        val msgEntry = JSONObject().put("sender_name", myName).put("message_text", messageText.trim())
        viewModelScope.launch {
            var remoteId = ""
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && recipientId.isNotBlank() && recipientId != myId) {
                neonClient.postMarketplaceCommerce(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("action", "create_inquiry")
                        if (listingRemoteId.isNotBlank()) put("listingId", listingRemoteId)
                        if (requirementRemoteId.isNotBlank()) put("requirementId", requirementRemoteId)
                        put("recipientId", recipientId)
                        put("senderName", myName)
                        put("recipientName", recipientName)
                        put("subject", subject.trim())
                        put("messageText", messageText.trim())
                        if (proposedQty != null) put("proposedQuantity", proposedQty)
                        if (proposedUnitPrice != null) put("proposedUnitPrice", proposedUnitPrice)
                        put("unit", unit)
                        put("currency", currency)
                        if (sharedContactInfo.isNotBlank()) put("sharedContactInfo", sharedContactInfo)
                    }
                ).onSuccess { res ->
                    remoteId = res.optJSONObject("inquiry")?.optString("id").orEmpty()
                }
            }
            db.marketplaceInquiryDao().insert(
                MarketplaceInquiryEntity(
                    remoteId = remoteId,
                    listingRemoteId = listingRemoteId,
                    requirementRemoteId = requirementRemoteId,
                    senderId = myId,
                    recipientId = recipientId.ifBlank { "seller" },
                    senderName = myName,
                    recipientName = recipientName,
                    subject = subject.trim(),
                    status = status,
                    latestMessage = messageText.trim(),
                    proposedQuantity = proposedQty,
                    proposedUnitPrice = proposedUnitPrice,
                    currency = currency,
                    unit = unit,
                    messagesJson = JSONArray().put(msgEntry).toString()
                )
            )
            db.appNotificationDao().insert(
                AppNotificationEntity(
                    category = "marketplace_inquiry",
                    title = if (proposedUnitPrice != null) "Offer Sent: $subject" else "Inquiry Sent: $subject",
                    message = "To $recipientName: ${messageText.trim().take(120)}",
                    dedupeKey = "mkt:local:inq:${System.currentTimeMillis()}"
                )
            )
            _snackbarMessage.value = if (proposedUnitPrice != null) "Offer & message sent" else "Inquiry sent"
        }
    }

    fun replyToInquiry(inquiry: MarketplaceInquiryEntity, messageText: String, offerQty: Double?, offerPrice: Double?) {
        val clean = messageText.trim()
        if (clean.isBlank() && offerPrice == null) return
        val p = profile.value
        val myName = marketplaceProfile.value?.displayName ?: p.fullName
        val existingArr = runCatching { JSONArray(inquiry.messagesJson) }.getOrElse { JSONArray() }
        val textToAdd = if (offerPrice != null && offerQty != null) {
            "Counter-offer: $offerQty ${inquiry.unit} @ ${inquiry.currency} $offerPrice. $clean".trim()
        } else clean
        existingArr.put(JSONObject().put("sender_name", myName).put("message_text", textToAdd))
        val nextStatus = if (offerPrice != null) "Negotiating" else if (inquiry.status == "New") "Responded" else inquiry.status
        viewModelScope.launch {
            db.marketplaceInquiryDao().update(
                inquiry.copy(
                    status = nextStatus,
                    latestMessage = textToAdd,
                    proposedQuantity = offerQty ?: inquiry.proposedQuantity,
                    proposedUnitPrice = offerPrice ?: inquiry.proposedUnitPrice,
                    messagesJson = existingArr.toString(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            if (inquiry.remoteId.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                val payload = if (offerPrice != null && offerQty != null) {
                    JSONObject().put("action", "submit_offer").put("inquiryId", inquiry.remoteId)
                        .put("proposedQuantity", offerQty).put("proposedUnitPrice", offerPrice)
                        .put("unit", inquiry.unit).put("currency", inquiry.currency).put("deliveryTerms", clean)
                } else {
                    JSONObject().put("action", "send_message").put("inquiryId", inquiry.remoteId)
                        .put("senderName", myName).put("messageText", textToAdd)
                }
                neonClient.postMarketplaceCommerce(p.neonSessionToken, payload)
            }
            _snackbarMessage.value = if (offerPrice != null) "Offer updated" else "Reply sent"
        }
    }

    fun updateInquiryStatus(inquiry: MarketplaceInquiryEntity, status: String) {
        val p = profile.value
        viewModelScope.launch {
            db.marketplaceInquiryDao().update(inquiry.copy(status = status, updatedAtMillis = System.currentTimeMillis()))
            if (inquiry.remoteId.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplaceCommerce(
                    p.neonSessionToken,
                    JSONObject().put("action", "update_inquiry_status").put("inquiryId", inquiry.remoteId).put("status", status)
                )
            }
            _snackbarMessage.value = "Inquiry status: $status"
        }
    }

    fun recordAgreedMarketplaceOrder(
        sellerId: String,
        sellerName: String,
        buyerName: String,
        productTitle: String,
        quantity: Double,
        unit: String,
        agreedUnitPrice: Double,
        currency: String,
        deliveryArrangement: String,
        notes: String,
        listingRemoteId: String = "",
        inquiryRemoteId: String = ""
    ) {
        val p = profile.value
        val myId = p.neonUserId.ifBlank { "local_user" }
        val total = quantity * agreedUnitPrice
        viewModelScope.launch {
            var remoteId = ""
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplaceCommerce(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("action", "create_order")
                        put("buyerId", myId)
                        put("sellerId", sellerId.ifBlank { "counterparty" })
                        put("buyerName", buyerName.ifBlank { p.fullName })
                        put("sellerName", sellerName)
                        if (listingRemoteId.isNotBlank()) put("listingId", listingRemoteId)
                        if (inquiryRemoteId.isNotBlank()) put("inquiryId", inquiryRemoteId)
                        put("productTitle", productTitle)
                        put("quantity", quantity)
                        put("unit", unit)
                        put("agreedUnitPrice", agreedUnitPrice)
                        put("currency", currency)
                        put("deliveryArrangement", deliveryArrangement)
                        put("orderStatus", "Agreement reached")
                        put("notes", notes)
                    }
                ).onSuccess { res ->
                    remoteId = res.optJSONObject("order")?.optString("id").orEmpty()
                }
            }
            db.marketplaceOrderDao().insert(
                MarketplaceOrderEntity(
                    remoteId = remoteId,
                    buyerId = myId,
                    sellerId = sellerId.ifBlank { "counterparty" },
                    buyerName = buyerName.ifBlank { p.fullName },
                    sellerName = sellerName,
                    productTitle = productTitle,
                    quantity = quantity,
                    unit = unit,
                    agreedUnitPrice = agreedUnitPrice,
                    currency = currency,
                    totalAmount = total,
                    deliveryArrangement = deliveryArrangement,
                    orderStatus = "Agreement reached",
                    paymentStatus = "unverified_manual_record",
                    notes = notes,
                    eventsText = "Agreement reached — Off-platform/unverified payment record"
                )
            )
            _snackbarMessage.value = "Agreed transaction recorded (Payment status: Unverified manual record)"
        }
    }

    fun advanceMarketplaceOrderStatus(order: MarketplaceOrderEntity, nextStatus: String) {
        val p = profile.value
        viewModelScope.launch {
            val updatedEvents = listOf(order.eventsText, nextStatus).filter { it.isNotBlank() }.joinToString(" -> ")
            db.marketplaceOrderDao().update(order.copy(orderStatus = nextStatus, eventsText = updatedEvents))
            if (order.remoteId.isNotBlank() && NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplaceCommerce(
                    p.neonSessionToken,
                    JSONObject().put("action", "update_order_status").put("orderId", order.remoteId).put("orderStatus", nextStatus)
                )
            }
            _snackbarMessage.value = "Order updated to '$nextStatus'"
        }
    }

    fun submitMarketplaceReport(targetType: String, targetId: String, reason: String, details: String) {
        val p = profile.value
        viewModelScope.launch {
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().put("action", "create_report").put("targetType", targetType)
                        .put("targetId", targetId).put("reason", reason).put("details", details)
                )
            }
            _snackbarMessage.value = "Safety report submitted for administrator review"
        }
    }

    fun submitMarketplaceReview(targetUserId: String, listingId: String, rating: Int, comment: String) {
        val p = profile.value
        val reviewerName = marketplaceProfile.value?.displayName ?: p.fullName
        viewModelScope.launch {
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && targetUserId.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("action", "create_review")
                        put("targetUserId", targetUserId)
                        if (listingId.isNotBlank()) put("listingId", listingId)
                        put("reviewerName", reviewerName)
                        put("rating", rating.coerceIn(1, 5))
                        put("comment", comment.trim())
                    }
                )
            }
            _snackbarMessage.value = "Review submitted ($rating/5)"
        }
    }

    fun submitCommunityMarketPriceObservation(
        product: String,
        category: String,
        country: String,
        region: String,
        marketName: String,
        wholesalePrice: Double,
        retailPrice: Double,
        currency: String,
        unit: String,
        trend: String
    ) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val p = profile.value
        val rate = CurrencyOption.entries.firstOrNull { it.code == currency }?.rateFromKes ?: 1.0
        val wKes = if (rate > 0) wholesalePrice / rate else wholesalePrice
        val rKes = if (rate > 0) retailPrice / rate else retailPrice
        viewModelScope.launch {
            db.marketEntryDao().insert(
                MarketEntryEntity(
                    commodity = "$product ($unit)",
                    category = category,
                    marketLocation = "$marketName, $region ($country)",
                    wholesalePriceKes = wKes,
                    retailPriceKes = rKes,
                    unit = unit,
                    trend = trend,
                    buyerInfo = "Community Submitted Observation",
                    sourceLabel = "Community Submitted (Unverified)",
                    dataProvider = "Community Observation — Unverified",
                    collectionDate = today,
                    verificationStatus = "community_submitted_unverified"
                )
            )
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postMarketplace(
                    p.neonSessionToken,
                    JSONObject().apply {
                        put("action", "submit_market_price")
                        put("product", product)
                        put("category", category)
                        put("country", country)
                        put("region", region)
                        put("marketName", marketName)
                        put("wholesalePrice", wholesalePrice)
                        put("retailPrice", retailPrice)
                        put("currency", currency)
                        put("unit", unit)
                        put("trend", trend)
                        put("observedDate", today)
                    }
                )
            }
            _snackbarMessage.value = "Price observation submitted (labeled Unverified until reviewed)"
        }
    }

    fun runMarketplaceAiAssistant(task: String, contextText: String) {
        val p = profile.value
        viewModelScope.launch {
            _isMarketplaceBusy.value = true
            val res = neonClient.requestMarketplaceAiAssist(task, contextText, p.neonSessionToken.takeIf { it.isNotBlank() })
            val text = res.getOrNull()?.optString("suggestion")?.takeIf { it.isNotBlank() }
                ?: MarketplaceCatalog.buildOfflineAiSuggestion(task, contextText)
            _marketplaceAiResult.value = text
            _isMarketplaceBusy.value = false
        }
    }

    fun clearMarketplaceAiResult() {
        _marketplaceAiResult.value = null
    }

    fun adminModerateMarketplaceListing(listingId: String, decision: String, verifyListing: Boolean, reason: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject().put("action", "moderate_marketplace_listing").put("id", listingId)
                    .put("decision", decision).put("verifyListing", verifyListing).put("reason", reason)
            ).onSuccess {
                _snackbarMessage.value = "Listing moderated: $decision"
                refreshAdminDashboard()
                syncMarketplace()
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Listing moderation failed" }
        }
    }

    fun adminReviewSupplierApplication(supplierId: String, decision: String, notes: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject().put("action", "review_supplier_application").put("supplierId", supplierId)
                    .put("decision", decision).put("notes", notes)
            ).onSuccess {
                _snackbarMessage.value = "Supplier verification updated: $decision"
                refreshAdminDashboard()
                syncMarketplace()
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Supplier review failed" }
        }
    }

    fun adminResolveMarketplaceReport(reportId: String, status: String, notes: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject().put("action", "resolve_marketplace_report").put("reportId", reportId)
                    .put("status", status).put("resolutionNotes", notes)
            ).onSuccess {
                _snackbarMessage.value = "Report updated: $status"
                refreshAdminDashboard()
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Report update failed" }
        }
    }

    fun adminModerateMarketPriceRecord(recordId: String, decision: String) {
        val p = profile.value
        if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) return
        viewModelScope.launch {
            neonClient.postAdminAction(
                p.neonSessionToken,
                JSONObject().put("action", "moderate_market_price_record").put("recordId", recordId).put("decision", decision)
            ).onSuccess {
                _snackbarMessage.value = "Price record updated: $decision"
                refreshAdminDashboard()
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Price moderation failed" }
        }
    }

    // =========================================================================
    // AGRISMART LEARNING ACADEMY ACTIONS
    // =========================================================================

    fun syncAcademyData() {
        val p = profile.value
        if (!NeonConfig.isConfigured()) {
            _snackbarMessage.value = "Synced local Learning Academy catalog."
            return
        }
        viewModelScope.launch {
            _isAcademyBusy.value = true
            neonClient.fetchAcademy("home", emptyMap(), p.neonSessionToken.takeIf { it.isNotBlank() })
                .onSuccess { root ->
                    val coursesArr = root.optJSONArray("courses")
                    if (coursesArr != null) {
                        val list = (0 until coursesArr.length()).map { i ->
                            val o = coursesArr.getJSONObject(i)
                            AcademyCourseRecordEntity(
                                courseId = o.optString("id"),
                                slug = o.optString("slug"),
                                title = o.optString("title"),
                                description = o.optString("description"),
                                categorySlug = o.optString("category_slug", "crop-farming"),
                                categoryName = o.optString("category_name", "Crop Farming"),
                                difficultyLevel = o.optString("difficulty_level", "Beginner"),
                                estimatedDurationMinutes = o.optInt("estimated_duration_minutes", 30),
                                instructorName = o.optString("author_name", "AgriSmart Curriculum Team"),
                                passingScorePct = o.optInt("passing_score_pct", 70),
                                publicationStatus = o.optString("publication_status", "Published"),
                                isAiAssistedDraft = o.optBoolean("ai_assisted_draft", false)
                            )
                        }.filter { it.courseId.isNotBlank() }
                        if (list.isNotEmpty()) db.academyCourseRecordDao().upsertAll(list)
                    }
                }
            if (p.neonSessionToken.isNotBlank()) {
                neonClient.fetchAcademy("dashboard", emptyMap(), p.neonSessionToken)
                    .onSuccess { dash ->
                        val certs = dash.optJSONArray("certificates")
                        if (certs != null) {
                            for (i in 0 until certs.length()) {
                                val c = certs.getJSONObject(i)
                                val ref = c.optString("certificate_ref")
                                if (ref.isNotBlank()) {
                                    db.academyCertificateDao().upsert(
                                        AcademyCertificateEntity(
                                            certificateRef = ref,
                                            learnerDisplayName = c.optString("learner_display_name", p.fullName),
                                            courseId = c.optString("course_id"),
                                            courseTitle = c.optString("course_title"),
                                            completionDate = c.optString("completion_date"),
                                            issuingPlatform = c.optString("issuing_platform", "AgriSmart AI Learning Academy"),
                                            status = c.optString("status", "issued"),
                                            verificationUrl = c.optString("verification_url"),
                                            verificationCode = c.optString("verification_code")
                                        )
                                    )
                                }
                            }
                        }
                    }
                neonClient.fetchAcademy("discussions", emptyMap(), p.neonSessionToken)
                    .onSuccess { discRoot ->
                        val arr = discRoot.optJSONArray("discussions")
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val d = arr.getJSONObject(i)
                                val remoteId = d.optString("id")
                                if (remoteId.isNotBlank() && academyDiscussions.value.none { it.remoteId == remoteId }) {
                                    db.academyDiscussionDao().insert(
                                        AcademyDiscussionEntity(
                                            remoteId = remoteId,
                                            courseId = d.optString("course_id"),
                                            lessonId = d.optString("lesson_id"),
                                            authorDisplayName = d.optString("author_display_name", "Farmer"),
                                            groupName = d.optString("group_name", "General Agronomy Learners"),
                                            title = d.optString("title"),
                                            body = d.optString("body"),
                                            isResolved = d.optBoolean("is_resolved", false),
                                            reportCount = d.optInt("report_count", 0)
                                        )
                                    )
                                }
                            }
                        }
                    }
            }
            _isAcademyBusy.value = false
        }
    }

    fun enrollInAcademyCourse(courseId: String, courseTitle: String) {
        viewModelScope.launch {
            val existing = db.academyEnrollmentDao().getByCourseId(courseId)
            val now = System.currentTimeMillis()
            if (existing == null) {
                db.academyEnrollmentDao().upsert(
                    AcademyEnrollmentEntity(
                        courseId = courseId,
                        courseTitle = courseTitle,
                        status = "active",
                        progressPct = 0,
                        enrolledAtMillis = now,
                        lastActivityMillis = now
                    )
                )
            } else {
                db.academyEnrollmentDao().upsert(existing.copy(lastActivityMillis = now))
            }
            val p = profile.value
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && isUuidLike(courseId)) {
                val payload = JSONObject().put("action", "enroll").put("courseId", courseId)
                neonClient.postAcademy(p.neonSessionToken, payload).onFailure { err ->
                    OfflineSyncManager.enqueue(
                        dao = db.pendingSyncDao(),
                        idempotencyKey = "enroll_$courseId",
                        endpoint = "academy",
                        action = "enroll",
                        label = "Enroll: $courseTitle",
                        payload = payload,
                        lastError = err.message ?: "Queued offline"
                    )
                }
            }
            _snackbarMessage.value = "Enrolled in $courseTitle"
        }
    }

    fun completeAcademyLesson(
        courseId: String,
        courseTitle: String,
        lessonId: String,
        totalPublishedLessons: Int,
        addMinutes: Int = 5
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val prev = db.academyLessonStateDao().getByLessonId(lessonId)
            db.academyLessonStateDao().upsert(
                AcademyLessonStateEntity(
                    lessonId = lessonId,
                    courseId = courseId,
                    isCompleted = true,
                    isSaved = prev?.isSaved ?: false,
                    timeSpentSeconds = (prev?.timeSpentSeconds ?: 0) + (addMinutes * 60),
                    lastViewedMillis = now,
                    completedAtMillis = now
                )
            )
            // Keep legacy progress table in sync for Home screen badge
            db.lessonProgressDao().upsert(
                LessonProgressEntity(
                    lessonId = lessonId,
                    completed = true,
                    quizScore = 1,
                    totalQuestions = 1,
                    updatedAtMillis = now
                )
            )

            val allStates = db.academyLessonStateDao().observeAll().firstOrNull().orEmpty()
            val doneInCourse = allStates.count { it.courseId == courseId && it.isCompleted }
            val safeTotal = totalPublishedLessons.coerceAtLeast(1)
            val pct = ((doneInCourse * 100.0) / safeTotal).toInt().coerceIn(0, 100)

            val enr = db.academyEnrollmentDao().getByCourseId(courseId)
            val newStatus = if (pct >= 100 && enr?.status == "completed") "completed" else "active"
            db.academyEnrollmentDao().upsert(
                (enr ?: AcademyEnrollmentEntity(courseId = courseId, courseTitle = courseTitle)).copy(
                    status = newStatus,
                    lastLessonId = lessonId,
                    progressPct = pct,
                    learningMinutesRecorded = (enr?.learningMinutesRecorded ?: 0) + addMinutes,
                    lastActivityMillis = now
                )
            )

            val p = profile.value
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && isUuidLike(courseId) && isUuidLike(lessonId)) {
                val payload = JSONObject()
                    .put("action", "lesson_progress")
                    .put("courseId", courseId)
                    .put("lessonId", lessonId)
                    .put("completed", true)
                    .put("timeSpentSeconds", addMinutes * 60)
                neonClient.postAcademy(p.neonSessionToken, payload).onFailure { err ->
                    OfflineSyncManager.enqueue(
                        dao = db.pendingSyncDao(),
                        idempotencyKey = "lesson_${courseId}_$lessonId",
                        endpoint = "academy",
                        action = "lesson_progress",
                        label = "Lesson Complete: $courseTitle",
                        payload = payload,
                        lastError = err.message ?: "Queued offline"
                    )
                }
            }
            _snackbarMessage.value = "Lesson marked complete ($pct%)"
        }
    }

    fun toggleSaveAcademyLesson(courseId: String, lessonId: String, lessonTitle: String, summary: String) {
        viewModelScope.launch {
            val prev = db.academyLessonStateDao().getByLessonId(lessonId)
            val nextSaved = !(prev?.isSaved ?: false)
            db.academyLessonStateDao().upsert(
                (prev ?: AcademyLessonStateEntity(lessonId = lessonId, courseId = courseId)).copy(
                    isSaved = nextSaved,
                    lastViewedMillis = System.currentTimeMillis()
                )
            )
            if (nextSaved) {
                db.savedLessonDao().insert(
                    SavedLessonEntity(
                        title = lessonTitle,
                        category = "AgriSmart Academy",
                        content = summary,
                        language = profile.value.language.code,
                        sourceCitation = "AgriSmart Learning Academy"
                    )
                )
            }
            _snackbarMessage.value = if (nextSaved) "Saved to personal study library" else "Removed saved mark"
        }
    }

    fun submitAcademyQuiz(
        courseId: String,
        courseTitle: String,
        quiz: com.example.data.catalog.AcademyQuizModel,
        selectedOptions: Map<String, String>,
        matchingSelections: Map<String, Map<String, String>>,
        shortAnswers: Map<String, String>
    ) {
        viewModelScope.launch {
            _isAcademyBusy.value = true
            val p = profile.value
            var result: QuizGradingResult? = null

            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && isUuidLike(quiz.id)) {
                val ansJson = JSONObject()
                selectedOptions.forEach { (k, v) -> ansJson.put(k, v) }
                matchingSelections.forEach { (k, mapVal) ->
                    val mObj = JSONObject()
                    mapVal.forEach { (mk, mv) -> mObj.put(mk, mv) }
                    ansJson.put(k, mObj)
                }
                shortAnswers.forEach { (k, v) -> ansJson.put(k, v) }

                neonClient.postAcademyQuizTutor(
                    JSONObject()
                        .put("action", "submit_quiz")
                        .put("quizId", quiz.id)
                        .put("answers", ansJson),
                    p.neonSessionToken
                ).onSuccess { json ->
                    val itemsArr = json.optJSONArray("feedback")
                    val fb = mutableListOf<QuizQuestionFeedback>()
                    if (itemsArr != null) {
                        for (i in 0 until itemsArr.length()) {
                            val o = itemsArr.getJSONObject(i)
                            fb.add(
                                QuizQuestionFeedback(
                                    questionId = o.optString("questionId"),
                                    prompt = o.optString("prompt"),
                                    isCorrect = o.optBoolean("isCorrect", false),
                                    explanation = o.optString("explanation"),
                                    recommendedLessonId = o.optString("recommendedLessonId")
                                )
                            )
                        }
                    }
                    result = QuizGradingResult(
                        scorePct = json.optInt("scorePct", 0),
                        pointsEarned = json.optInt("pointsEarned", 0),
                        pointsTotal = json.optInt("pointsTotal", 0),
                        passed = json.optBoolean("passed", false),
                        feedbackItems = fb
                    )
                }
            }

            val finalResult = result ?: LearningAcademyCatalog.evaluateQuizOffline(
                quiz = quiz,
                answerKeys = LearningAcademyCourses.answerKeys,
                selectedOptions = selectedOptions,
                matchingSelections = matchingSelections,
                shortAnswers = shortAnswers
            )

            db.academyQuizAttemptDao().insert(
                AcademyQuizAttemptEntity(
                    quizId = quiz.id,
                    courseId = courseId,
                    quizTitle = quiz.title,
                    scorePct = finalResult.scorePct,
                    pointsEarned = finalResult.pointsEarned,
                    pointsTotal = finalResult.pointsTotal,
                    passed = finalResult.passed,
                    feedbackSummary = "${finalResult.pointsEarned}/${finalResult.pointsTotal} (${finalResult.scorePct}%)"
                )
            )
            if (finalResult.passed) {
                val enr = db.academyEnrollmentDao().getByCourseId(courseId)
                if (enr != null) {
                    db.academyEnrollmentDao().upsert(
                        enr.copy(
                            lastActivityMillis = System.currentTimeMillis(),
                            status = if (enr.progressPct >= 100) "completed" else enr.status,
                            completedAtMillis = if (enr.progressPct >= 100) System.currentTimeMillis() else enr.completedAtMillis
                        )
                    )
                }
            }
            _latestAcademyQuizResult.value = finalResult
            _isAcademyBusy.value = false
            _snackbarMessage.value = if (finalResult.passed) {
                "Quiz passed (${finalResult.scorePct}%)"
            } else {
                "Score ${finalResult.scorePct}% — review recommended lessons and retry."
            }
        }
    }

    fun clearLatestAcademyQuizResult() {
        _latestAcademyQuizResult.value = null
    }

    fun issueAcademyCertificate(course: com.example.data.catalog.AcademyCourseModel) {
        viewModelScope.launch {
            val completedIds = academyLessonStates.value.filter { it.isCompleted }.map { it.lessonId }.toSet()
            val passedQuizIds = academyQuizAttempts.value.filter { it.passed }.map { it.quizId }.toSet()

            if (!LearningAcademyCatalog.canIssueCertificate(course, completedIds, passedQuizIds)) {
                _snackbarMessage.value = "Complete every published lesson and pass the course quiz (${course.passingScorePct}%) before claiming a certificate."
                return@launch
            }

            val existing = db.academyCertificateDao().getByCourseId(course.id)
            if (existing != null && existing.status == "issued") {
                _snackbarMessage.value = "Certificate already issued (${existing.certificateRef})."
                return@launch
            }

            val p = profile.value
            val displayName = p.fullName.ifBlank { "AgriSmart Learner" }
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val today = dateFmt.format(Date())
            val year = today.take(4)

            var ref = "AGRI-ACAD-$year-${(100000..999999).random()}"
            var code = Integer.toHexString(ref.hashCode()).uppercase().take(8).padStart(8, 'A')
            var verUrl = "${NeonConfig.apiBaseUrl.ifBlank { "https://agrismart.local" }}/api/academy?scope=verify&ref=$ref"

            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && isUuidLike(course.id)) {
                neonClient.postAcademy(
                    p.neonSessionToken,
                    JSONObject().put("action", "issue_certificate").put("courseId", course.id)
                ).onSuccess { json ->
                    val c = json.optJSONObject("certificate")
                    if (c != null) {
                        ref = c.optString("certificate_ref", ref)
                        code = c.optString("verification_code", code)
                        verUrl = c.optString("verification_url", verUrl)
                    }
                }
            }

            val enr = db.academyEnrollmentDao().getByCourseId(course.id)
            if (enr != null) {
                db.academyEnrollmentDao().upsert(
                    enr.copy(status = "completed", progressPct = 100, completedAtMillis = System.currentTimeMillis())
                )
            }

            db.academyCertificateDao().upsert(
                AcademyCertificateEntity(
                    certificateRef = ref,
                    learnerDisplayName = displayName,
                    courseId = course.id,
                    courseTitle = course.title,
                    completionDate = today,
                    issuingPlatform = "AgriSmart AI Learning Academy",
                    status = "issued",
                    verificationUrl = verUrl,
                    verificationCode = code
                )
            )
            _snackbarMessage.value = "Certificate issued: $ref"
        }
    }

    fun verifyCertificateByRef(certRef: String) {
        val clean = certRef.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _isAcademyBusy.value = true
            val local = db.academyCertificateDao().getByRef(clean)
            if (local != null) {
                val statusLabel = if (local.status == "revoked") "REVOKED" else "VERIFIED (ISSUED)"
                _latestCertVerification.value =
                    "$statusLabel • ${local.certificateRef}\nLearner: ${local.learnerDisplayName}\nCourse: ${local.courseTitle}\nCompleted: ${local.completionDate}\nIssued By: ${local.issuingPlatform}\n${LearningAcademyCatalog.PLATFORM_CERT_DISCLAIMER}"
                _isAcademyBusy.value = false
                return@launch
            }

            if (NeonConfig.isConfigured()) {
                neonClient.verifyAcademyCertificate(clean).onSuccess { json ->
                    val c = json.optJSONObject("certificate")
                    if (c != null) {
                        val status = c.optString("status", "issued").uppercase()
                        _latestCertVerification.value =
                            "$status • ${c.optString("certificate_ref")}\nLearner: ${c.optString("learner_display_name")}\nCourse: ${c.optString("course_title")}\nCompleted: ${c.optString("completion_date")}\n${json.optString("disclaimer")}"
                    } else {
                        _latestCertVerification.value = "No certificate matched reference '$clean'."
                    }
                }.onFailure {
                    _latestCertVerification.value = "No certificate matched reference '$clean'."
                }
            } else {
                _latestCertVerification.value = "No local certificate matched '$clean'. Configure Neon backend to verify remote certificates."
            }
            _isAcademyBusy.value = false
        }
    }

    fun saveCustomLearningPath(title: String, targetLevel: String, interestTag: String, courseIds: List<String>) {
        if (title.isBlank() || courseIds.isEmpty()) return
        viewModelScope.launch {
            val slug = "custom-" + title.lowercase().replace(Regex("[^a-z0-9]+"), "-").take(28) + "-" + (System.currentTimeMillis() % 10000)
            db.academyLearningPathDao().upsert(
                AcademyLearningPathEntity(
                    slug = slug,
                    title = title.trim(),
                    description = "Custom farmer learning sequence (${courseIds.size} courses)",
                    targetLevel = targetLevel,
                    interestTag = interestTag,
                    courseIdsCsv = courseIds.joinToString(","),
                    isCustom = true
                )
            )
            val p = profile.value
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                val payload = JSONObject()
                    .put("action", "save_custom_path")
                    .put("title", title.trim())
                    .put("targetLevel", targetLevel)
                    .put("interestTag", interestTag)
                    .put("courseIds", JSONArray(courseIds))
                neonClient.postAcademy(p.neonSessionToken, payload).onFailure { err ->
                    OfflineSyncManager.enqueue(
                        dao = db.pendingSyncDao(),
                        idempotencyKey = "path_$slug",
                        endpoint = "academy",
                        action = "save_custom_path",
                        label = "Learning Path: ${title.trim()}",
                        payload = payload,
                        lastError = err.message ?: "Queued offline"
                    )
                }
            }
            _snackbarMessage.value = "Saved custom learning path: ${title.trim()}"
        }
    }

    fun askAcademyTutor(question: String, level: String) {
        val clean = question.trim()
        if (clean.isBlank()) return
        val p = profile.value
        viewModelScope.launch {
            _isAcademyBusy.value = true
            var answerText: String? = null
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postAcademyQuizTutor(
                    JSONObject()
                        .put("action", "ai_tutor")
                        .put("question", clean)
                        .put("level", level)
                        .put("language", p.language.code)
                        .put("country", p.country)
                        .put("region", p.region),
                    p.neonSessionToken
                ).onSuccess { json ->
                    answerText = json.optString("answer").takeIf { it.isNotBlank() }
                }
            }
            _academyTutorAnswer.value = answerText ?: LearningAcademyCatalog.buildOfflineTutorGuidance(
                question = clean,
                level = level,
                language = p.language,
                country = p.country,
                region = p.region,
                courses = LearningAcademyCourses.allCourses
            )
            _isAcademyBusy.value = false
        }
    }

    fun createAcademyDiscussion(courseId: String, groupName: String, title: String, body: String) {
        if (title.isBlank() || body.isBlank()) return
        val p = profile.value
        viewModelScope.launch {
            db.academyDiscussionDao().insert(
                AcademyDiscussionEntity(
                    courseId = courseId,
                    authorDisplayName = p.fullName.ifBlank { "Farmer" },
                    groupName = groupName.ifBlank { "General Agronomy Learners" },
                    title = title.trim(),
                    body = body.trim()
                )
            )
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                val payload = JSONObject()
                    .put("action", "create_discussion")
                    .put("courseId", courseId.takeIf { isUuidLike(it) } ?: "")
                    .put("groupName", groupName)
                    .put("title", title.trim())
                    .put("body", body.trim())
                neonClient.postAcademy(p.neonSessionToken, payload).onFailure { err ->
                    OfflineSyncManager.enqueue(
                        dao = db.pendingSyncDao(),
                        idempotencyKey = "disc_${courseId}_${title.trim().hashCode()}",
                        endpoint = "academy",
                        action = "create_discussion",
                        label = "Discussion: ${title.trim()}",
                        payload = payload,
                        lastError = err.message ?: "Queued offline"
                    )
                }
            }
            _snackbarMessage.value = "Discussion posted to community learning."
        }
    }

    fun replyAcademyDiscussion(discussion: AcademyDiscussionEntity, replyText: String) {
        if (replyText.isBlank()) return
        val p = profile.value
        val roleTag = if (p.userRole in listOf("administrator", "agricultural_expert", "content_editor") || p.isAdminRole) {
            " [Instructor/Expert]"
        } else {
            ""
        }
        val line = "${p.fullName.ifBlank { "Farmer" }}$roleTag: ${replyText.trim()}"
        val updatedReplies = if (discussion.repliesText.isBlank()) line else "${discussion.repliesText}\n$line"
        viewModelScope.launch {
            db.academyDiscussionDao().update(discussion.copy(repliesText = updatedReplies))
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && discussion.remoteId.isNotBlank()) {
                val payload = JSONObject()
                    .put("action", "add_comment")
                    .put("discussionId", discussion.remoteId)
                    .put("body", replyText.trim())
                neonClient.postAcademy(p.neonSessionToken, payload).onFailure { err ->
                    OfflineSyncManager.enqueue(
                        dao = db.pendingSyncDao(),
                        idempotencyKey = "reply_${discussion.remoteId}_${replyText.trim().hashCode()}",
                        endpoint = "academy",
                        action = "add_comment",
                        label = "Reply: ${discussion.title}",
                        payload = payload,
                        lastError = err.message ?: "Queued offline"
                    )
                }
            }
        }
    }

    fun markDiscussionHelpful(discussion: AcademyDiscussionEntity) {
        viewModelScope.launch {
            db.academyDiscussionDao().update(discussion.copy(helpfulCount = discussion.helpfulCount + 1))
        }
    }

    fun reportAcademyDiscussion(discussion: AcademyDiscussionEntity, reason: String) {
        viewModelScope.launch {
            db.academyDiscussionDao().update(discussion.copy(reportCount = discussion.reportCount + 1))
            val p = profile.value
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && discussion.remoteId.isNotBlank()) {
                val payload = JSONObject()
                    .put("action", "report_content")
                    .put("targetType", "discussion")
                    .put("targetId", discussion.remoteId)
                    .put("reason", reason.ifBlank { "Needs review" })
                neonClient.postAcademy(p.neonSessionToken, payload).onFailure { err ->
                    OfflineSyncManager.enqueue(
                        dao = db.pendingSyncDao(),
                        idempotencyKey = "report_${discussion.remoteId}",
                        endpoint = "academy",
                        action = "report_content",
                        label = "Report: ${discussion.title}",
                        payload = payload,
                        lastError = err.message ?: "Queued offline"
                    )
                }
            }
            _snackbarMessage.value = "Reported for moderator review."
        }
    }

    fun updateAcademyNotificationPrefs(remindersEnabled: Boolean, newCoursesEnabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAcademyNotificationPrefs(remindersEnabled, newCoursesEnabled)
            val p = profile.value
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                val payload = JSONObject()
                    .put("action", "update_notification_prefs")
                    .put("academyRemindersEnabled", remindersEnabled)
                    .put("academyNewCoursesEnabled", newCoursesEnabled)
                neonClient.postAcademy(p.neonSessionToken, payload).onFailure { err ->
                    OfflineSyncManager.enqueue(
                        dao = db.pendingSyncDao(),
                        idempotencyKey = "academy_notif_prefs",
                        endpoint = "academy",
                        action = "update_notification_prefs",
                        label = "Academy notification prefs",
                        payload = payload,
                        lastError = err.message ?: "Queued offline"
                    )
                }
            }
            _snackbarMessage.value = "Academy notification preferences updated."
        }
    }

    // Instructor & Admin Academy Studio
    fun adminUpsertAcademyCourse(
        title: String,
        description: String,
        categorySlug: String,
        difficultyLevel: String,
        passingScorePct: Int,
        lessonTitle: String,
        lessonContent: String,
        referenceOrg: String,
        referenceUrl: String,
        publishImmediately: Boolean
    ) {
        val p = profile.value
        val canPublish = p.isAdminRole || p.userRole in listOf("administrator", "content_editor", "agricultural_expert")
        if (!canPublish || title.isBlank()) return
        val catName = LearningAcademyCatalog.categories.firstOrNull { it.slug == categorySlug }?.name ?: "Crop Farming"
        val status = if (publishImmediately) "Published" else "Draft"
        val slug = title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(48)
        val cid = "acad-${System.currentTimeMillis()}"
        viewModelScope.launch {
            db.academyCourseRecordDao().upsert(
                AcademyCourseRecordEntity(
                    courseId = cid,
                    slug = slug.ifBlank { cid },
                    title = title.trim(),
                    description = description.trim(),
                    categorySlug = categorySlug,
                    categoryName = catName,
                    difficultyLevel = difficultyLevel,
                    instructorName = p.fullName.ifBlank { "AgriSmart Instructor" },
                    instructorCredentials = p.userRole.uppercase(),
                    passingScorePct = passingScorePct.coerceIn(50, 100),
                    publicationStatus = status,
                    isAiAssistedDraft = false,
                    lessonTitle = lessonTitle.trim(),
                    lessonContent = lessonContent.trim(),
                    referenceOrg = referenceOrg.ifBlank { "KALRO / FAO" },
                    referenceUrl = referenceUrl.ifBlank { "https://www.fao.org" }
                )
            )
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postAcademyAdmin(
                    p.neonSessionToken,
                    JSONObject()
                        .put("action", "upsert_course")
                        .put("title", title.trim())
                        .put("description", description.trim())
                        .put("categorySlug", categorySlug)
                        .put("difficultyLevel", difficultyLevel)
                        .put("passingScorePct", passingScorePct.coerceIn(50, 100))
                        .put("publicationStatus", status)
                )
            }
            _snackbarMessage.value = "Saved academy course ($status)"
        }
    }

    fun adminGenerateAiLessonDraft(topic: String, categorySlug: String, difficultyLevel: String) {
        val p = profile.value
        if (topic.isBlank()) return
        viewModelScope.launch {
            _isAcademyBusy.value = true
            var draftText: String? = null
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postAcademyQuizTutor(
                    JSONObject()
                        .put("action", "ai_draft_lesson")
                        .put("topic", topic.trim())
                        .put("categorySlug", categorySlug)
                        .put("difficultyLevel", difficultyLevel),
                    p.neonSessionToken
                ).onSuccess { json ->
                    draftText = json.optString("draftText").takeIf { it.isNotBlank() }
                }
            }
            val finalDraft = draftText ?: buildString {
                appendLine("[AI-ASSISTED DRAFT — REQUIRES HUMAN EXPERT REVIEW BEFORE PUBLISHING]")
                appendLine("Topic: ${topic.trim()} ($difficultyLevel)")
                appendLine("1. Core Concept: Explain field prerequisites, local rainfall/soil checks, and low-risk steps.")
                appendLine("2. Practical Example (Kenya & Global): Compare smallholder plot trial vs irrigated commercial management.")
                appendLine("3. Verification Reminder: Attach verified FAO / KALRO / CGIAR source URLs before approving.")
            }
            val cid = "ai-draft-${System.currentTimeMillis()}"
            val catName = LearningAcademyCatalog.categories.firstOrNull { it.slug == categorySlug }?.name ?: "Crop Farming"
            // Strictly locked to Draft — never auto-published
            db.academyCourseRecordDao().upsert(
                AcademyCourseRecordEntity(
                    courseId = cid,
                    slug = "draft-${System.currentTimeMillis()}",
                    title = "Draft: ${topic.trim()}",
                    description = "AI-assisted draft requiring human agricultural review.",
                    categorySlug = categorySlug,
                    categoryName = catName,
                    difficultyLevel = difficultyLevel,
                    instructorName = p.fullName.ifBlank { "AI Draft Queue" },
                    publicationStatus = "Draft",
                    isAiAssistedDraft = true,
                    lessonTitle = topic.trim(),
                    lessonContent = finalDraft,
                    referenceOrg = "Pending Human Verification",
                    referenceUrl = ""
                )
            )
            _academyAiDraftPreview.value = finalDraft
            _isAcademyBusy.value = false
            _snackbarMessage.value = "AI lesson draft created in Draft status (awaiting human review)."
        }
    }

    fun adminReviewAcademyCourse(courseId: String, nextStatus: String) {
        val p = profile.value
        val allowed = listOf("Draft", "Pending review", "Approved", "Published", "Archived")
        if (nextStatus !in allowed) return
        viewModelScope.launch {
            db.academyCourseRecordDao().updateStatus(courseId, nextStatus)
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && isUuidLike(courseId)) {
                neonClient.postAcademyAdmin(
                    p.neonSessionToken,
                    JSONObject()
                        .put("action", "review_content")
                        .put("targetType", "course")
                        .put("targetId", courseId)
                        .put("nextStatus", nextStatus)
                )
            }
            _snackbarMessage.value = "Course workflow status updated to $nextStatus"
        }
    }

    fun adminModerateAcademyDiscussion(discussion: AcademyDiscussionEntity, hide: Boolean, resolve: Boolean) {
        viewModelScope.launch {
            db.academyDiscussionDao().update(
                discussion.copy(
                    isHidden = hide,
                    isResolved = resolve,
                    reportCount = if (!hide) 0 else discussion.reportCount
                )
            )
            val p = profile.value
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank() && discussion.remoteId.isNotBlank()) {
                neonClient.postAcademyAdmin(
                    p.neonSessionToken,
                    JSONObject()
                        .put("action", "moderate_discussion")
                        .put("discussionId", discussion.remoteId)
                        .put("hide", hide)
                        .put("resolve", resolve)
                )
            }
            _snackbarMessage.value = if (hide) "Discussion hidden by moderator." else "Discussion updated."
        }
    }

    fun adminRevokeAcademyCertificate(certRef: String, reason: String) {
        val p = profile.value
        viewModelScope.launch {
            db.academyCertificateDao().updateStatus(certRef, "revoked")
            if (NeonConfig.isConfigured() && p.neonSessionToken.isNotBlank()) {
                neonClient.postAcademyAdmin(
                    p.neonSessionToken,
                    JSONObject()
                        .put("action", "revoke_certificate")
                        .put("certificateRef", certRef)
                        .put("reason", reason.ifBlank { "Revoked by administrator" })
                )
            }
            _snackbarMessage.value = "Certificate $certRef revoked."
        }
    }

    fun flushPendingSyncQueue(force: Boolean = true) {
        if (_isFlushingSyncQueue.value) return
        val p = profile.value
        viewModelScope.launch {
            if (!NeonConfig.isConfigured() || p.neonSessionToken.isBlank()) {
                _snackbarMessage.value = "Offline mode active — sign in with Neon backend configured to sync queued changes."
                return@launch
            }
            _isFlushingSyncQueue.value = true
            val res = OfflineSyncManager.flush(
                dao = db.pendingSyncDao(),
                neonClient = neonClient,
                sessionToken = p.neonSessionToken,
                force = force
            )
            _isFlushingSyncQueue.value = false
            _snackbarMessage.value = when {
                res.synced > 0 && res.conflicts == 0 && res.failed == 0 ->
                    "Synced ${res.synced} queued change(s) to cloud."
                res.conflicts > 0 ->
                    "Synced ${res.synced}, ${res.conflicts} conflict(s) need review, ${res.failed} failed."
                res.failed > 0 ->
                    "${res.failed} sync item(s) still failed; will retry later."
                res.skippedBackoff > 0 ->
                    "${res.skippedBackoff} item(s) waiting for retry backoff."
                else -> "Offline sync queue is clear."
            }
        }
    }

    fun discardSyncOp(idempotencyKey: String) {
        viewModelScope.launch {
            db.pendingSyncDao().deleteByKey(idempotencyKey)
            _snackbarMessage.value = "Removed queued sync item."
        }
    }

    fun resolveSyncConflictAcceptServer(idempotencyKey: String) {
        viewModelScope.launch {
            db.pendingSyncDao().deleteByKey(idempotencyKey)
            syncAcademyData()
            _snackbarMessage.value = "Conflict resolved using latest server state."
        }
    }

    fun openMarketplaceWithQuery(query: String) {
        _marketplaceBrowseQueryPrefill.value = query
        _harvestListingDraftPrefill.value = null
    }

    fun prepareListingFromHarvest(harvest: CropHarvestEntity) {
        _harvestListingDraftPrefill.value = WorkflowLinker.buildHarvestListingDraft(harvest)
        _marketplaceBrowseQueryPrefill.value = null
    }

    fun clearMarketplacePrefills() {
        _marketplaceBrowseQueryPrefill.value = null
        _harvestListingDraftPrefill.value = null
    }

    fun addQuickDiseaseFollowUpTask(cropName: String, title: String, category: String) {
        addFarmActivity(
            cropName = cropName.ifBlank { "General Plot" },
            title = title,
            category = category.ifBlank { "Scouting" },
            daysFromNow = 1,
            reminderEnabled = true
        )
        _snackbarMessage.value = "Added follow-up task to Farm Planner: $title"
    }

    fun openAcademyCourse(courseId: String) {
        _academyCourseIdPrefill.value = courseId.takeIf { it.isNotBlank() }
    }

    fun clearAcademyCoursePrefill() {
        _academyCourseIdPrefill.value = null
    }

    fun togglePinnedModule(route: String) {
        val current = profile.value.pinnedModules
        val updated = if (route in current) current - route else current + route
        viewModelScope.launch {
            prefsRepo.setPinnedModules(updated)
        }
    }

    fun toggleRemedyCheck(storageKey: String, checked: Boolean) {
        val current = profile.value.completedRemedyChecks
        val updated = if (checked) current + storageKey else current - storageKey
        viewModelScope.launch {
            prefsRepo.setCompletedRemedyChecks(updated)
        }
    }

    fun resetRemedyChecks(protocolSlug: String) {
        val prefix = "$protocolSlug::"
        val updated = profile.value.completedRemedyChecks.filterNot { it.startsWith(prefix) }.toSet()
        viewModelScope.launch {
            prefsRepo.setCompletedRemedyChecks(updated)
        }
    }

    private fun isUuidLike(value: String): Boolean =
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$").matches(value)
}
