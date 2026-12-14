package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.weather.WeatherUiState
import com.example.i18n.AppStrings
import com.example.ui.AgriViewModel
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.CropFarmingScreen
import com.example.ui.screens.CropRecommenderScreen
import com.example.ui.screens.DiseaseIdScreen
import com.example.ui.screens.FarmPlannerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LivestockScreen
import com.example.ui.screens.MarketInfoScreen
import com.example.ui.screens.MyFarmScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherScreen
import kotlinx.coroutines.launch

private data class NavDest(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgriAppShell(viewModel: AgriViewModel) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val farmCrops by viewModel.farmCrops.collectAsStateWithLifecycle()
    val farmActivities by viewModel.farmActivities.collectAsStateWithLifecycle()
    val farmFinancials by viewModel.farmFinancials.collectAsStateWithLifecycle()
    val lessonProgress by viewModel.lessonProgressMap.collectAsStateWithLifecycle()
    val customCourses by viewModel.customCourses.collectAsStateWithLifecycle()
    val savedLessons by viewModel.savedLessons.collectAsStateWithLifecycle()
    val savedRecommendations by viewModel.savedRecommendations.collectAsStateWithLifecycle()
    val knowledgeArticles by viewModel.knowledgeArticles.collectAsStateWithLifecycle()
    val diseaseReports by viewModel.diseaseReports.collectAsStateWithLifecycle()
    val expertReferrals by viewModel.expertReferrals.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val isAiThinking by viewModel.isAiThinking.collectAsStateWithLifecycle()
    val isAnalyzingDisease by viewModel.isAnalyzingDisease.collectAsStateWithLifecycle()
    val latestDiseaseResult by viewModel.latestDiseaseResult.collectAsStateWithLifecycle()
    val visiblePosts by viewModel.visibleCommunityPosts.collectAsStateWithLifecycle()
    val adminPosts by viewModel.adminAllPosts.collectAsStateWithLifecycle()
    val commentsByPost by viewModel.commentsByPostId.collectAsStateWithLifecycle()
    val marketEntries by viewModel.marketEntries.collectAsStateWithLifecycle()
    val farmLivestock by viewModel.farmLivestock.collectAsStateWithLifecycle()
    val appNotifications by viewModel.appNotifications.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val storedFiles by viewModel.storedFiles.collectAsStateWithLifecycle()
    val farmLocations by viewModel.farmLocations.collectAsStateWithLifecycle()
    val savedPlantingPlans by viewModel.savedPlantingPlans.collectAsStateWithLifecycle()
    val isRefreshingMarkets by viewModel.isRefreshingMarkets.collectAsStateWithLifecycle()
    val marketFeedStatus by viewModel.marketFeedStatus.collectAsStateWithLifecycle()
    val selectedAdvisor by viewModel.selectedAdvisor.collectAsStateWithLifecycle()
    val adminDashboardStats by viewModel.adminDashboardStats.collectAsStateWithLifecycle()
    val isAdminLoading by viewModel.isAdminLoading.collectAsStateWithLifecycle()
    val isAuthBusy by viewModel.isAuthBusy.collectAsStateWithLifecycle()
    val authStatusMessage by viewModel.authStatusMessage.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val s = AppStrings.get(profile.language)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

    val primaryTabs = listOf(
        NavDest(Routes.HOME, s.navHome, Icons.Default.Home),
        NavDest(Routes.AI_ASSISTANT, s.navAiAssistant, Icons.Default.SmartToy),
        NavDest(Routes.CROPS, s.navCrops, Icons.Default.Eco),
        NavDest(Routes.PLANNER, s.navPlanner, Icons.Default.CalendarMonth),
        NavDest(Routes.COMMUNITY, s.navCommunity, Icons.Default.Forum)
    )

    val allDrawerItems = buildList {
        add(NavDest(Routes.HOME, s.navHome, Icons.Default.Home))
        add(NavDest(Routes.AI_ASSISTANT, s.navAiAssistant, Icons.Default.SmartToy))
        add(NavDest(Routes.RECOMMENDER, s.navRecommender, Icons.Default.AutoAwesome))
        add(NavDest(Routes.CROPS, s.navCrops, Icons.Default.Eco))
        add(NavDest(Routes.LIVESTOCK, s.navLivestock, Icons.Default.Pets))
        add(NavDest(Routes.ACADEMY, s.navAcademy, Icons.Default.School))
        add(NavDest(Routes.DISEASE_ID, s.navDiseaseId, Icons.Default.BugReport))
        add(NavDest(Routes.WEATHER, s.navWeather, Icons.Default.Cloud))
        add(NavDest(Routes.PLANNER, s.navPlanner, Icons.Default.CalendarMonth))
        add(NavDest(Routes.MARKET, s.navMarket, Icons.Default.Storefront))
        add(NavDest(Routes.CALCULATOR, s.navCalculator, Icons.Default.Calculate))
        add(NavDest(Routes.COMMUNITY, s.navCommunity, Icons.Default.Forum))
        add(NavDest(Routes.MY_FARM, s.navMyFarm, Icons.Default.Landscape))
        add(NavDest(Routes.SETTINGS, s.navSettings, Icons.Default.Settings))
        if (profile.isAdminRole) {
            add(NavDest(Routes.ADMIN, s.navAdmin, Icons.Default.AdminPanelSettings))
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isTopLevelTab = primaryTabs.any { it.route == currentRoute }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 300.dp)) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = s.appTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                    allDrawerItems.forEach { dest ->
                        NavigationDrawerItem(
                            label = { Text(dest.label) },
                            selected = currentRoute == dest.route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTo(dest.route)
                            },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                        }
                        primaryTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateTo(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (isTopLevelTab) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = primaryTabs.firstOrNull { it.route == currentRoute }?.label ?: s.appTitle,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                },
                                navigationIcon = {
                                    if (!useRail) {
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.testTag("open_drawer_button")
                                        ) {
                                            Icon(Icons.Default.Menu, contentDescription = "Open menu")
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail && isTopLevelTab) {
                            NavigationBar {
                                primaryTabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentRoute == tab.route,
                                        onClick = { navigateTo(tab.route) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("bottom_nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                profile = profile,
                                weatherState = weatherState,
                                activeCrops = farmCrops,
                                livestock = farmLivestock,
                                activities = farmActivities,
                                lessonProgress = lessonProgress,
                                financials = farmFinancials,
                                aiMessages = aiMessages,
                                savedRecommendations = savedRecommendations,
                                notifications = appNotifications,
                                unreadNotificationCount = unreadNotificationCount,
                                customCoursesCount = customCourses.size,
                                onNavigate = { navigateTo(it) },
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onMarkNotificationRead = viewModel::markNotificationRead,
                                onMarkAllNotificationsRead = viewModel::markAllNotificationsRead,
                                onUpdateNotificationPrefs = viewModel::updateNotificationPrefs
                            )
                        }
                        composable(Routes.AI_ASSISTANT) {
                            AiAssistantScreen(
                                profile = profile,
                                messages = aiMessages,
                                isThinking = isAiThinking,
                                selectedAdvisor = selectedAdvisor,
                                onSelectAdvisor = viewModel::selectAdvisorSpecialty,
                                onSendQuestion = { viewModel.sendAiQuestion(it) },
                                onSaveLesson = { title, content -> viewModel.saveAiLesson(title, content) },
                                onToggleAiConsent = { viewModel.setAiConsent(it) },
                                onClearHistory = { viewModel.clearAiHistory() },
                                onBack = null
                            )
                        }
                        composable(Routes.RECOMMENDER) {
                            CropRecommenderScreen(
                                profile = profile,
                                weatherReport = (weatherState as? WeatherUiState.Verified)?.report,
                                savedPlantingPlans = savedPlantingPlans,
                                onSaveRecommendations = { input, recs ->
                                    viewModel.saveCropRecommendations(input, recs)
                                },
                                onSavePlantingPlan = viewModel::savePlantingPlan,
                                onDeletePlantingPlan = viewModel::deletePlantingPlan,
                                onOpenAcademy = { navigateTo(Routes.ACADEMY) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.CROPS) {
                            CropFarmingScreen(language = profile.language, onBack = null)
                        }
                        composable(Routes.LIVESTOCK) {
                            LivestockScreen(
                                language = profile.language,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ACADEMY) {
                            AcademyScreen(
                                language = profile.language,
                                farmerName = profile.fullName,
                                progressMap = lessonProgress,
                                customCourses = customCourses,
                                savedLessons = savedLessons,
                                knowledgeArticles = knowledgeArticles,
                                onCompleteLesson = { id, score, total ->
                                    viewModel.recordLessonCompletion(id, score, total)
                                },
                                onDeleteSavedLesson = { viewModel.deleteSavedLesson(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.DISEASE_ID) {
                            DiseaseIdScreen(
                                language = profile.language,
                                region = profile.region,
                                isAnalyzing = isAnalyzingDisease,
                                latestResult = latestDiseaseResult,
                                savedReports = diseaseReports,
                                expertReferrals = expertReferrals,
                                onAnalyzePhoto = { crop, notes, uri, b64, started, water, recent ->
                                    viewModel.analyzeDiseasePhoto(crop, notes, uri, b64, started, water, recent)
                                },
                                onCreateReferral = { crop, summary ->
                                    viewModel.createExpertReferral(crop, summary)
                                },
                                onDeleteReport = { viewModel.deleteDiseaseReport(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.WEATHER) {
                            WeatherScreen(
                                language = profile.language,
                                selectedRegion = (weatherState as? WeatherUiState.Verified)?.report?.regionName ?: profile.region,
                                weatherState = weatherState,
                                savedFarms = farmLocations,
                                onSearchLocations = viewModel::lookupTownCoordinates,
                                onSelectGlobalCoord = viewModel::selectGlobalWeatherCoord,
                                onSelectRegion = { viewModel.setRegion(it) },
                                onRefresh = { viewModel.refreshWeather() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.PLANNER) {
                            FarmPlannerScreen(
                                language = profile.language,
                                crops = farmCrops,
                                livestock = farmLivestock,
                                activities = farmActivities,
                                financials = farmFinancials,
                                onAddCrop = viewModel::addFarmCrop,
                                onAdvanceCropStage = viewModel::advanceCropStage,
                                onUpdateCropHarvest = viewModel::updateCropHarvest,
                                onDeleteCrop = viewModel::deleteFarmCrop,
                                onAddLivestock = viewModel::addFarmLivestock,
                                onUpdateLivestockHealth = viewModel::updateLivestockHealth,
                                onDeleteLivestock = viewModel::deleteFarmLivestock,
                                onAddActivity = viewModel::addFarmActivity,
                                onUpdateActivity = viewModel::updateFarmActivity,
                                onToggleActivity = viewModel::toggleActivityCompleted,
                                onDeleteActivity = viewModel::deleteActivity,
                                onAddFinancial = viewModel::addFinancialEntry,
                                onDeleteFinancial = viewModel::deleteFinancialEntry,
                                onBack = null
                            )
                        }
                        composable(Routes.MARKET) {
                            MarketInfoScreen(
                                language = profile.language,
                                currency = profile.currency,
                                entries = marketEntries,
                                isRefreshingMarkets = isRefreshingMarkets,
                                marketFeedStatus = marketFeedStatus,
                                onRefreshFeeds = viewModel::refreshMarketFeeds,
                                onCurrencyChange = viewModel::setCurrency,
                                onSubmitEntry = viewModel::submitMarketEntry,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.CALCULATOR) {
                            CalculatorScreen(
                                language = profile.language,
                                currency = profile.currency,
                                farmCrops = farmCrops,
                                financials = farmFinancials,
                                onCurrencyChange = viewModel::setCurrency,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.COMMUNITY) {
                            CommunityScreen(
                                language = profile.language,
                                posts = visiblePosts,
                                commentsByPost = commentsByPost,
                                onCreatePost = viewModel::createCommunityPost,
                                onLikePost = viewModel::likePost,
                                onReportPost = viewModel::reportPost,
                                onAddComment = viewModel::addComment,
                                onBack = null
                            )
                        }
                        composable(Routes.MY_FARM) {
                            MyFarmScreen(
                                profile = profile,
                                farmLocations = farmLocations,
                                storedFiles = storedFiles,
                                isAuthBusy = isAuthBusy,
                                authStatusMessage = authStatusMessage,
                                onSaveProfile = viewModel::updateProfile,
                                onAddFarmLocation = viewModel::addFarmLocation,
                                onSelectPrimaryFarm = viewModel::selectPrimaryFarmLocation,
                                onDeleteFarmLocation = viewModel::deleteFarmLocation,
                                onLookupTownCoordinates = viewModel::lookupTownCoordinates,
                                onSignUpNeon = viewModel::signUpNeon,
                                onSignInNeon = viewModel::signInNeon,
                                onSendPasswordReset = viewModel::sendPasswordReset,
                                onSyncProfile = viewModel::syncProfileToNeon,
                                onPullCloudData = viewModel::pullCloudDataFromNeon,
                                onSignOutNeon = viewModel::signOutNeon,
                                onUploadVaultDocument = viewModel::uploadVaultDocument,
                                onDeleteVaultFile = viewModel::deleteVaultFile,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                profile = profile,
                                onLanguageChange = viewModel::setLanguage,
                                onCurrencyChange = viewModel::setCurrency,
                                onThemeChange = viewModel::setThemeMode,
                                onAdminRoleChange = viewModel::setAdminRole,
                                onUpdateNotificationPrefs = viewModel::updateNotificationPrefs,
                                onOpenAdminDashboard = { navigateTo(Routes.ADMIN) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ADMIN) {
                            AdminDashboardScreen(
                                isAdmin = profile.isAdminRole,
                                userRole = profile.userRole,
                                adminSnapshot = adminDashboardStats,
                                isAdminLoading = isAdminLoading,
                                allPosts = adminPosts,
                                marketEntries = marketEntries,
                                customCourses = customCourses,
                                knowledgeArticles = knowledgeArticles,
                                onRefreshMonitoring = viewModel::refreshAdminDashboard,
                                onUpdateUserRole = viewModel::updateAdminUserRole,
                                onToggleProvider = viewModel::toggleAdminProvider,
                                onTriggerCron = viewModel::triggerAdminCronJob,
                                onToggleHidePost = viewModel::setPostHidden,
                                onClearReports = viewModel::clearPostReports,
                                onDeleteMarketEntry = viewModel::deleteMarketEntry,
                                onAddCustomCourse = viewModel::addCustomCourse,
                                onDeleteCustomCourse = viewModel::deleteCustomCourse,
                                onAddKnowledgeArticle = viewModel::addKnowledgeArticle,
                                onVerifyKnowledgeArticle = viewModel::verifyKnowledgeArticle,
                                onDeleteKnowledgeArticle = viewModel::deleteKnowledgeArticle,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
