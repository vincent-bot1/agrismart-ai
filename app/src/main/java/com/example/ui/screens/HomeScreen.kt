package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.AcademyCatalog
import com.example.data.catalog.CropRecommenderEngine
import com.example.data.catalog.LearningAcademyCourses
import com.example.data.catalog.PrioritySeverity
import com.example.data.catalog.RecommendationInput
import com.example.data.catalog.WorkflowLinker
import com.example.data.local.AcademyCertificateEntity
import com.example.data.local.AcademyEnrollmentEntity
import com.example.data.local.AcademyLessonStateEntity
import com.example.data.local.AiMessageEntity
import com.example.data.local.AppLanguage
import com.example.data.local.AppNotificationEntity
import com.example.data.local.CropRecommendationRecordEntity
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmLivestockEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.LessonProgressEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.weather.WeatherUiState
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.ui.components.SectionHeader
import com.example.ui.components.SyncQueueStatusCard
import com.example.ui.components.TagPill
import com.example.ui.navigation.Routes

import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WaterDrop

private data class ModuleTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val tag: String
)

@Composable
fun HomeScreen(
    profile: FarmerProfile,
    weatherState: WeatherUiState,
    activeCrops: List<FarmCropEntity>,
    livestock: List<FarmLivestockEntity> = emptyList(),
    activities: List<FarmActivityEntity>,
    lessonProgress: Map<String, LessonProgressEntity>,
    financials: List<FarmFinancialEntity> = emptyList(),
    aiMessages: List<AiMessageEntity> = emptyList(),
    savedRecommendations: List<CropRecommendationRecordEntity> = emptyList(),
    notifications: List<AppNotificationEntity> = emptyList(),
    unreadNotificationCount: Int = 0,
    customCoursesCount: Int = 0,
    cropHealthCount: Int = 0,
    livestockHealthCount: Int = 0,
    careRemindersDue: Int = 0,
    academyEnrollments: List<AcademyEnrollmentEntity> = emptyList(),
    academyLessonStates: List<AcademyLessonStateEntity> = emptyList(),
    academyCertificates: List<AcademyCertificateEntity> = emptyList(),
    pendingSyncOps: List<PendingSyncEntity> = emptyList(),
    isFlushingSyncQueue: Boolean = false,
    onRetrySyncQueue: () -> Unit = {},
    onDiscardSyncOp: (String) -> Unit = {},
    onResolveSyncConflict: (String) -> Unit = {},
    onNavigate: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onMarkNotificationRead: (AppNotificationEntity, Boolean) -> Unit = { _, _ -> },
    onMarkAllNotificationsRead: () -> Unit = {},
    onUpdateNotificationPrefs: (Boolean, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onTogglePinModule: (String) -> Unit = {}
) {
    val s = AppStrings.get(profile.language)
    val ext = AppStringsExtended.get(profile.language)
    val isSw = profile.language == AppLanguage.SWAHILI
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var moduleSearchQuery by remember { mutableStateOf("") }
    val completedLessons = (academyLessonStates.count { it.isCompleted } + lessonProgress.values.count { it.completed })
        .coerceAtLeast(lessonProgress.values.count { it.completed })
    val totalAcademyCourses = LearningAcademyCourses.allCourses.size + customCoursesCount
    val issuedCerts = academyCertificates.count { it.status == "issued" }
    val academyStreak = remember(academyLessonStates) {
        WorkflowLinker.calculateAcademyStreakDays(academyLessonStates)
    }
    val totalLessons = AcademyCatalog.allLessons.size + customCoursesCount
    val pendingTasks = activities.filter { !it.isCompleted }.take(3)
    val overdueCount = activities.count { !it.isCompleted && it.scheduledDateMillis < System.currentTimeMillis() }
    val dailyPriorities = remember(
        activities, careRemindersDue, cropHealthCount,
        academyEnrollments, academyLessonStates, academyCertificates, pendingSyncOps
    ) {
        WorkflowLinker.buildDailyPriorities(
            activities = activities,
            careRemindersDue = careRemindersDue,
            cropHealthReportsCount = cropHealthCount,
            enrollments = academyEnrollments,
            lessonStates = academyLessonStates,
            certificates = academyCertificates,
            pendingSyncOps = pendingSyncOps
        )
    }

    val topRecs = remember(profile) {
        CropRecommenderEngine.recommend(
            RecommendationInput(
                country = profile.country,
                county = profile.region,
                locationNote = profile.townLocation,
                landSizeAcres = profile.farmSizeAcres,
                soilType = profile.soilType,
                waterAvailability = profile.waterAvailability,
                budgetKes = profile.farmingBudgetKes,
                preferredCrops = profile.cropsCultivated.joinToString(", "),
                experienceLevel = profile.experienceLevel
            )
        ).take(2)
    }

    val totalIncomeKes = financials.filter { it.type == "INCOME" }.sumOf { it.amountKes }
    val totalExpenseKes = financials.filter { it.type == "EXPENSE" }.sumOf { it.amountKes }
    val netBalanceKes = totalIncomeKes - totalExpenseKes
    val latestAiAnswer = aiMessages.lastOrNull { it.role == "assistant" }
    val nextLesson = AcademyCatalog.allLessons.firstOrNull { lessonProgress[it.id]?.completed != true }
        ?: AcademyCatalog.allLessons.firstOrNull()

    val weatherAlertText = when (weatherState) {
        is WeatherUiState.Verified -> {
            val r = weatherState.report
            val rainProb = r.weeklyForecast.firstOrNull()?.rainProbabilityPct ?: 0
            val firstHazard = r.hazardIndicators.firstOrNull()
            when {
                firstHazard != null -> "${firstHazard.title}: ${firstHazard.guidance}"
                r.humidityPct >= 78 || rainProb >= 65 -> if (isSw) {
                    "Tahadhari ya Hali ya Hewa (${profile.region}): Unyevu mwingi (${r.humidityPct}%) na uwezekano wa mvua (${rainProb}%). Kagua ukungu wa mapema kwenye nyanya na viazi."
                } else {
                    "Weather Alert (${profile.region}): High humidity (${r.humidityPct}%) & ${rainProb}% rain chance — scout tomatoes/potatoes for fungal blight and avoid late overhead watering."
                }
                r.temperatureC >= 29 -> if (isSw) {
                    "Tahadhari ya Joto (${profile.region}): ${r.temperatureC}°C. Mwagilia mapema asubuhi na ongeza matandazo."
                } else {
                    "Dry-Heat Advisory (${profile.region}): ${r.temperatureC}°C — irrigate early morning and apply dry mulch to conserve soil moisture."
                }
                else -> r.alerts.firstOrNull()
            }
        }
        else -> null
    }

    val modules = listOf(
        ModuleTile(s.navAiAssistant, if (isSw) "Uliza maswali" else "Ask farming AI", Icons.Default.SmartToy, Routes.AI_ASSISTANT, "tile_ai"),
        ModuleTile(s.navHealthCentre, if (isSw) "Mimea & Mifugo" else "Plant & Vet Hub", Icons.Default.HealthAndSafety, Routes.HEALTH_CENTRE, "tile_health_centre"),
        ModuleTile(s.navRecommender, if (isSw) "Ushauri wa mazao" else "9-factor match", Icons.Default.AutoAwesome, Routes.RECOMMENDER, "tile_recommender"),
        ModuleTile(s.navCrops, if (isSw) "Mazao 20+" else "20 crops guide", Icons.Default.Eco, Routes.CROPS, "tile_crops"),
        ModuleTile(s.navLivestock, if (isSw) "Mifugo 11" else "11 species", Icons.Default.Pets, Routes.LIVESTOCK, "tile_livestock"),
        ModuleTile(s.navDiseaseId, if (isSw) "Kagua picha" else "Plant Doctor", Icons.Default.BugReport, Routes.DISEASE_ID, "tile_disease"),
        ModuleTile(
            s.navAcademy,
            "${academyEnrollments.size}/$totalAcademyCourses • ${academyStreak}d • $issuedCerts★",
            Icons.Default.School,
            Routes.ACADEMY,
            "tile_academy"
        ),
        ModuleTile(s.navWeather, profile.region, Icons.Default.Cloud, Routes.WEATHER, "tile_weather"),
        ModuleTile(s.navPlanner, "${activeCrops.size} " + if (isSw) "mazao" else "crops", Icons.Default.CalendarMonth, Routes.PLANNER, "tile_planner"),
        ModuleTile(s.navPlotsIrrigation, if (isSw) "Vitalu, Udongo" else "Plots, Soil & Water", Icons.Default.WaterDrop, Routes.PLOTS_SOIL_IRRIGATION, "tile_plots_soil"),
        ModuleTile(s.navFinanceAssets, if (isSw) "Mauzo, Faida, Mali" else "P&L, Sales & Assets", Icons.Default.Analytics, Routes.FINANCE_ASSETS, "tile_finance_assets"),
        ModuleTile(s.navMarketplace, if (isSw) "Uza & Nunua" else "Buy, sell & inputs", Icons.Default.ShoppingBag, Routes.MARKETPLACE, "tile_marketplace"),
        ModuleTile(s.navMarket, if (isSw) "Bei za ${profile.currency.code}" else "${profile.currency.code} & prices", Icons.Default.Storefront, Routes.MARKET, "tile_market"),
        ModuleTile(s.navCalculator, if (isSw) "Faida & Mavuno" else "P&L & Forecast", Icons.Default.Calculate, Routes.CALCULATOR, "tile_calc"),
        ModuleTile(s.navCommunity, if (isSw) "Jukwaa" else "Farmer forum", Icons.Default.Forum, Routes.COMMUNITY, "tile_community"),
        ModuleTile(s.navMyFarm, profile.farmName, Icons.Default.Landscape, Routes.MY_FARM, "tile_myfarm"),
        ModuleTile(s.navSettings, if (profile.isAdminRole) "Settings & Admin" else if (isSw) "Mandhari" else "Theme & Lang", Icons.Default.Settings, Routes.SETTINGS, "tile_settings")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("home_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(modifier = Modifier.height(190.dp).fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_farm),
                        contentDescription = "AgriSmart AI Farm Landscape",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TagPill(
                                text = "${profile.region}, ${profile.country}",
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = unreadNotificationCount > 0,
                                    onClick = { showNotificationsDialog = true },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Notifications,
                                            contentDescription = "Notifications",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(if (unreadNotificationCount > 0) "$unreadNotificationCount" else "Alerts") },
                                    modifier = Modifier.testTag("home_notifications_button")
                                )
                                FilterChip(
                                    selected = profile.language == AppLanguage.ENGLISH,
                                    onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                                    label = { Text("EN") },
                                    modifier = Modifier.testTag("lang_en_chip")
                                )
                                FilterChip(
                                    selected = profile.language == AppLanguage.SWAHILI,
                                    onClick = { onLanguageChange(AppLanguage.SWAHILI) },
                                    label = { Text("SW") },
                                    modifier = Modifier.testTag("lang_sw_chip")
                                )
                                FilterChip(
                                    selected = profile.language !in setOf(AppLanguage.ENGLISH, AppLanguage.SWAHILI),
                                    onClick = { onNavigate(Routes.SETTINGS) },
                                    label = {
                                        Text(
                                            if (profile.language !in setOf(AppLanguage.ENGLISH, AppLanguage.SWAHILI))
                                                profile.language.code.uppercase()
                                            else "7+"
                                        )
                                    },
                                    modifier = Modifier.testTag("lang_more_chip")
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "${s.welcomeBack}, ${profile.fullName.substringBefore(" ")}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${profile.farmName} • ${profile.farmSizeAcres} acres • ${profile.soilType}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // Offline Sync Queue Banner (only shown when operations are queued/failed/conflicted)
        if (pendingSyncOps.isNotEmpty()) {
            item {
                SyncQueueStatusCard(
                    language = profile.language,
                    pendingOps = pendingSyncOps,
                    isSyncing = isFlushingSyncQueue,
                    onRetryAll = onRetrySyncQueue,
                    onDiscardOp = onDiscardSyncOp,
                    onResolveConflict = onResolveSyncConflict
                )
            }
        }

        // Today's Priority Actions (Cross-Module Hub)
        if (dailyPriorities.isNotEmpty()) {
            item {
                SectionHeader(
                    title = ext.dailyPrioritiesTitle,
                    subtitle = ext.dailyPrioritiesSubtitle
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dailyPriorities.forEach { pri ->
                        val badgeContainer = when (pri.severity) {
                            PrioritySeverity.URGENT -> MaterialTheme.colorScheme.errorContainer
                            PrioritySeverity.SYNC -> MaterialTheme.colorScheme.tertiaryContainer
                            PrioritySeverity.ACTION -> MaterialTheme.colorScheme.secondaryContainer
                            PrioritySeverity.LEARNING -> MaterialTheme.colorScheme.primaryContainer
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(pri.targetRoute) }
                                .testTag("home_priority_${pri.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pri.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(pri.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                TagPill(text = pri.badge, containerColor = badgeContainer)
                            }
                        }
                    }
                }
            }
        }

        // Agricultural Alerts (Weather + Overdue Tasks)
        if (weatherAlertText != null || overdueCount > 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(if (overdueCount > 0) Routes.PLANNER else Routes.WEATHER) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text(
                                if (isSw) "Tahadhari za Kilimo" else "Agricultural Alerts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        weatherAlertText?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                        if (overdueCount > 0) {
                            Text(
                                if (isSw) "Una kazi $overdueCount zilizopita muda wake kwenye Mpango wa Shamba."
                                else "$overdueCount farm calendar task(s) are due now — tap to review.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Weather Summary Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(Routes.WEATHER) }
                    .testTag("home_weather_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.weatherNow + " • ${profile.region}", style = MaterialTheme.typography.titleSmall)
                        when (weatherState) {
                            is WeatherUiState.Loading -> Text(
                                if (isSw) "Inapakia hali ya hewa..." else "Fetching verified weather...",
                                style = MaterialTheme.typography.bodySmall
                            )
                            is WeatherUiState.Verified -> {
                                val r = weatherState.report
                                Text(
                                    "${r.temperatureC}°C • ${r.conditionLabel} • ${r.humidityPct}% RH",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    r.providerName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is WeatherUiState.Unavailable -> Text(
                                if (isSw) "Hali ya hewa haipatikani nje ya mtandao" else "Offline — tap to retry verified forecast",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // My Crops & Growth Progress
        if (activeCrops.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (isSw) "Mazao Yangu na Ukuaji" else "My Crops & Growth Progress",
                    trailing = {
                        Text(
                            if (isSw) "Mpango" else "Manage",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onNavigate(Routes.PLANNER) }.padding(4.dp)
                        )
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeCrops.take(3).forEach { crop ->
                        val elapsedDays = (((System.currentTimeMillis() - crop.plantingDateMillis) / 86_400_000L).toInt()).coerceAtLeast(0)
                        val progress = (elapsedDays.toFloat() / crop.expectedHarvestDays.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(Routes.PLANNER) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${crop.cropName} (${crop.variety})", style = MaterialTheme.typography.titleSmall)
                                    TagPill(text = "Day $elapsedDays/${crop.expectedHarvestDays}")
                                }
                                Text("${crop.plotName} • ${crop.growthStage} • ${crop.irrigationMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Personalized Crop Recommendations
        item {
            SectionHeader(
                title = if (isSw) "Mapendekezo ya Mazao Kwako" else "Personalized Crop Matches",
                subtitle = "${profile.region} • ${profile.soilType} • ${profile.waterAvailability}",
                trailing = {
                    Text(
                        if (isSw) "Linganisha" else "Explore",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onNavigate(Routes.RECOMMENDER) }.padding(4.dp)
                    )
                }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val displayItems = if (savedRecommendations.isNotEmpty()) {
                    savedRecommendations.take(2).map { it.recommendedCrop to it.suitabilityScore }
                } else {
                    topRecs.map { it.crop.name to it.suitabilityScore }
                }
                displayItems.forEach { (cropName, score) ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(Routes.RECOMMENDER) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(cropName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Match: $score%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(if (savedRecommendations.isNotEmpty()) "Saved fit" else "Profile match", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Farm Performance Summary & Canvas Chart
        item {
            val incomeColor = MaterialTheme.colorScheme.primary
            val expenseColor = MaterialTheme.colorScheme.error
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            val fmtNet = String.format(java.util.Locale.US, "%,.0f", netBalanceKes)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(Routes.CALCULATOR) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isSw) "Muhtasari wa Utendaji wa Shamba" else "Farm Performance Summary", style = MaterialTheme.typography.titleSmall)
                        TagPill(text = "Net: KES $fmtNet")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Crops: ${activeCrops.count { it.status == "Active" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Stock: ${livestock.sumOf { it.headCount }}", style = MaterialTheme.typography.bodySmall)
                        Text("Tasks: ${activities.count { !it.isCompleted }}", style = MaterialTheme.typography.bodySmall)
                        Text("Lessons: $completedLessons/$totalLessons", style = MaterialTheme.typography.bodySmall)
                    }
                    val maxVal = maxOf(totalIncomeKes, totalExpenseKes, 1.0).toFloat()
                    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                        val barH = 12.dp.toPx()
                        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        drawRoundRect(trackColor, Offset(0f, 0f), Size(size.width, barH), radius)
                        drawRoundRect(incomeColor, Offset(0f, 0f), Size(size.width * (totalIncomeKes.toFloat() / maxVal).coerceIn(0f, 1f), barH), radius)
                        val y2 = barH + 8.dp.toPx()
                        drawRoundRect(trackColor, Offset(0f, y2), Size(size.width, barH), radius)
                        drawRoundRect(expenseColor, Offset(0f, y2), Size(size.width * (totalExpenseKes.toFloat() / maxVal).coerceIn(0f, 1f), barH), radius)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Income: KES ${totalIncomeKes.toInt()}", style = MaterialTheme.typography.labelSmall, color = incomeColor)
                        Text("Expenses: KES ${totalExpenseKes.toInt()}", style = MaterialTheme.typography.labelSmall, color = expenseColor)
                    }
                }
            }
        }

        // Plant & Livestock Health Centre Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(Routes.HEALTH_CENTRE) }
                    .testTag("home_health_centre_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                if (isSw) "Kituo cha Afya ya Mimea & Mifugo" else "Plant & Livestock Health Centre",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TagPill(text = "$careRemindersDue due")
                    }
                    Text(
                        if (isSw) "Ripoti za mazao: $cropHealthCount • Ripoti za mifugo: $livestockHealthCount • Ratiba za chanjo: $careRemindersDue"
                        else "Crop assessments: $cropHealthCount • Livestock checks: $livestockHealthCount • Preventive care due: $careRemindersDue",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(Routes.DISEASE_ID) },
                            modifier = Modifier.weight(1f).testTag("home_plant_doctor_btn")
                        ) { Text(if (isSw) "Daktari wa Mimea" else "AI Plant Doctor") }
                        Button(
                            onClick = { onNavigate(Routes.HEALTH_CENTRE) },
                            modifier = Modifier.weight(1f).testTag("home_health_hub_btn")
                        ) { Text(if (isSw) "Fungua Kituo" else "Open Hub") }
                    }
                }
            }
        }

        // Recent AI Consultation & Recommended Lesson
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(Routes.AI_ASSISTANT) }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (isSw) "Ushauri wa AI" else "Recent AI Lesson", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = latestAiAnswer?.text?.take(95)?.plus("...")
                                ?: if (isSw) "Uliza Mwalimu wa AI kuhusu nyanya, mahindi, au mifugo."
                                else "Ask the AI Teacher about crops, soil, irrigation, or poultry.",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(Routes.ACADEMY) }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (isSw) "Somo Linalofuata" else "Recommended Lesson", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = nextLesson?.title ?: "AgriSmart Academy",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = nextLesson?.sourceCitation ?: "KALRO / FAO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Searchable & Pinnable Module Grid
        item {
            val pinnedTiles = remember(modules, profile.pinnedModules) {
                modules.filter { it.route in profile.pinnedModules }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = s.quickModules,
                    subtitle = if (isSw) "Chagua sehemu unayotaka kufungua" else "Tap any tool to learn, plan, or inspect",
                    trailing = if (profile.isAdminRole) {
                        {
                            TagPill(text = "Admin", containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        }
                    } else null
                )
                OutlinedTextField(
                    value = moduleSearchQuery,
                    onValueChange = { moduleSearchQuery = it },
                    placeholder = { Text(ext.searchModulesHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (moduleSearchQuery.isNotBlank()) {
                        {
                            IconButton(
                                onClick = { moduleSearchQuery = "" },
                                modifier = Modifier.testTag("home_module_search_clear")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_module_search_input")
                )
                if (moduleSearchQuery.isBlank() && pinnedTiles.isNotEmpty()) {
                    Text(
                        text = ext.pinnedToolsTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("pinned_tools_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pinnedTiles.forEach { tile ->
                            FilterChip(
                                selected = true,
                                onClick = { onNavigate(tile.route) },
                                leadingIcon = {
                                    Icon(tile.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(tile.title, maxLines = 1) },
                                modifier = Modifier.testTag("pinned_chip_${tile.route}")
                            )
                        }
                    }
                }
            }
        }

        val filteredModules = if (moduleSearchQuery.isBlank()) {
            modules
        } else {
            val q = moduleSearchQuery.trim()
            modules.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.subtitle.contains(q, ignoreCase = true) ||
                    it.route.contains(q, ignoreCase = true)
            }
        }

        if (filteredModules.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth().testTag("home_modules_empty")) {
                    Text(
                        text = ext.noMatchingModules,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(filteredModules.chunked(2).size) { rowIndex ->
            val pair = filteredModules.chunked(2)[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { tile ->
                    val isPinned = tile.route in profile.pinnedModules
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(tile.route) }
                            .testTag(tile.tag),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = tile.title,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onTogglePinModule(tile.route) },
                                    modifier = Modifier.testTag("pin_toggle_${tile.route}")
                                ) {
                                    Icon(
                                        imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = if (isPinned) "Unpin ${tile.title}" else "Pin ${tile.title}",
                                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (profile.isAdminRole) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(Routes.ADMIN) }
                        .testTag("tile_admin"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(s.navAdmin, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (isSw) "Dhibiti jamii, bei za soko na takwimu" else "Manage community moderation, market entries & analytics",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // Upcoming Tasks
        item {
            SectionHeader(
                title = s.todayTasks,
                trailing = {
                    Text(
                        text = if (isSw) "Fungua Mpango" else "Open Planner",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { onNavigate(Routes.PLANNER) }
                            .padding(8.dp)
                    )
                }
            )
            if (pendingTasks.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Agriculture, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            if (isSw) "Hakuna kazi zilizopangwa. Gusa Mpango wa Shamba kuongeza ratiba."
                            else "No pending tasks yet. Tap Farm Planner to schedule planting, irrigation, or harvests.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pendingTasks.forEach { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(Routes.PLANNER) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${task.cropName} • ${task.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TagPill(text = task.category)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsDialog) {
        NotificationsDialog(
            profile = profile,
            notifications = notifications,
            onDismiss = { showNotificationsDialog = false },
            onMarkRead = onMarkNotificationRead,
            onMarkAllRead = onMarkAllNotificationsRead,
            onSavePrefs = onUpdateNotificationPrefs
        )
    }
}

@Composable
private fun NotificationsDialog(
    profile: FarmerProfile,
    notifications: List<AppNotificationEntity>,
    onDismiss: () -> Unit,
    onMarkRead: (AppNotificationEntity, Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
    onSavePrefs: (Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    var inApp by remember(profile) { mutableStateOf(profile.notifInApp) }
    var email by remember(profile) { mutableStateOf(profile.notifEmail) }
    var push by remember(profile) { mutableStateOf(profile.notifPush) }
    var weather by remember(profile) { mutableStateOf(profile.notifWeather) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Farm Alerts & Inbox", style = MaterialTheme.typography.titleLarge)
                if (notifications.any { !it.isRead }) {
                    TextButton(onClick = onMarkAllRead) { Text("Mark All Read") }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (notifications.isEmpty()) {
                    item {
                        Text("No notifications yet. Daily agronomy tips and scheduled crop/vaccine reminders appear here.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                items(notifications.size) { idx ->
                    val item = notifications[idx]
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                TagPill(text = item.category)
                            }
                            Text(item.message, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { onMarkRead(item, !item.isRead) }) {
                                Text(if (item.isRead) "Mark Unread" else "Mark Read")
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Notification Channels", style = MaterialTheme.typography.titleSmall)
                    PrefToggleRow("In-App Agronomy Tips", inApp) { inApp = it }
                    PrefToggleRow("Weather Alerts", weather) { weather = it }
                    PrefToggleRow("Device Task Push Alerts", push) { push = it }
                    PrefToggleRow("Email Digests (Opt-in)", email) { email = it }
                    OutlinedButton(
                        onClick = { onSavePrefs(inApp, email, push, weather) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Alert Preferences") }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun PrefToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
