package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AcademyCatalog
import com.example.data.catalog.CropCatalog
import com.example.data.catalog.KnowledgeBaseCatalog
import com.example.data.catalog.LivestockCatalog
import com.example.data.local.AppLanguage
import com.example.data.local.CommunityPostEntity
import com.example.data.local.CurrencyOption
import com.example.data.local.CustomCourseEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.MarketEntryEntity
import com.example.data.local.ThemeMode
import com.example.data.neon.NeonConfig
import com.example.data.weather.SupportedRegions
import com.example.i18n.AppStrings
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

private val ALL_INTERESTS = listOf(
    "Crop farming",
    "Vegetable farming",
    "Fruit farming",
    "Poultry",
    "Dairy",
    "Livestock",
    "Fish farming",
    "Greenhouse farming",
    "Agribusiness"
)

private val SOIL_OPTIONS = listOf(
    "Red Volcanic Loam",
    "Sandy Loam",
    "Clay",
    "Black Cotton",
    "Unknown"
)

private val WATER_OPTIONS = listOf(
    "Rainfed Only",
    "Seasonal Rain + Tank",
    "Borehole / River",
    "Drip Irrigation"
)

private val PROFILE_CROPS = listOf(
    "Maize", "Beans", "Tomatoes", "Potatoes", "Onions", "Cabbages",
    "Kale", "Spinach", "Avocados", "Bananas", "Coffee", "Tea"
)

private val PROFILE_LIVESTOCK = listOf(
    "Dairy Cattle", "Poultry", "Goats", "Sheep", "Pigs", "Rabbits", "Fish", "Beekeeping"
)

private val PROFILE_OBJECTIVES = listOf(
    "Household Food", "Commercial Profit", "Value Addition", "Soil Regeneration", "Export Market"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyFarmScreen(
    profile: FarmerProfile,
    isAuthBusy: Boolean,
    authStatusMessage: String?,
    onSaveProfile: (FarmerProfile) -> Unit,
    onSignUpNeon: (email: String, password: String, fullName: String) -> Unit,
    onSignInNeon: (email: String, password: String) -> Unit,
    onSendPasswordReset: (email: String) -> Unit,
    onSyncProfile: () -> Unit,
    onPullCloudData: () -> Unit,
    onSignOutNeon: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val s = AppStrings.get(profile.language)
    val isSw = profile.language == AppLanguage.SWAHILI

    var fullName by remember(profile) { mutableStateOf(profile.fullName) }
    var farmName by remember(profile) { mutableStateOf(profile.farmName) }
    var country by remember(profile) { mutableStateOf(profile.country) }
    var region by remember(profile) { mutableStateOf(profile.region) }
    var townLocation by remember(profile) { mutableStateOf(profile.townLocation) }
    var soilType by remember(profile) { mutableStateOf(profile.soilType) }
    var waterAvail by remember(profile) { mutableStateOf(profile.waterAvailability) }
    var acresText by remember(profile) { mutableStateOf(profile.farmSizeAcres.toString()) }
    var budgetText by remember(profile) { mutableStateOf(profile.farmingBudgetKes.toInt().toString()) }
    var experience by remember(profile) { mutableStateOf(profile.experienceLevel) }
    var cropsCultivated by remember(profile) { mutableStateOf(profile.cropsCultivated) }
    var livestockKept by remember(profile) { mutableStateOf(profile.livestockKept) }
    var farmingObjectives by remember(profile) { mutableStateOf(profile.farmingObjectives) }
    var interests by remember(profile) { mutableStateOf(profile.interests) }
    var formError by remember { mutableStateOf<String?>(null) }

    var authEmail by remember(profile.email) { mutableStateOf(if (profile.email == "farmer@agrismart.local") "" else profile.email) }
    var authPassword by remember { mutableStateOf("") }

    val neonConfigured = NeonConfig.isAuthConfigured()
    val isSignedIn = profile.neonUserId.isNotBlank() && profile.neonSessionToken.isNotBlank()

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = s.navMyFarm, onBack = onBack)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SafetyNoticeCard(
                    text = if (isSw) {
                        "Wasifu huu huhifadhiwa kwenye kifaa chako na unaweza kusawazishwa na Neon Auth + Postgres (${NeonConfig.projectId}/${NeonConfig.branch}) ukishachapisha API ya /neon-backend."
                    } else {
                        "Your farm profile is saved locally and syncs to Neon Auth & Postgres (${NeonConfig.projectId}/${NeonConfig.branch}) once NEON_API_BASE_URL is configured."
                    }
                )
            }

            // Neon Cloud Account Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (isSignedIn) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = if (isSignedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("Neon Cloud Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        if (!neonConfigured) {
                            Text(
                                "Neon API Base URL is not configured yet. Deploy /neon-backend (`neon deploy` + Vercel) and set NEON_API_BASE_URL in AI Studio Secrets for cloud sign-in and Postgres sync.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (isSignedIn) {
                            Text("Signed in as: ${profile.email}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onSyncProfile, enabled = !isAuthBusy, modifier = Modifier.weight(1f)) {
                                    Text("Push Profile")
                                }
                                OutlinedButton(onClick = onPullCloudData, enabled = !isAuthBusy, modifier = Modifier.weight(1f)) {
                                    Text("Pull Cloud")
                                }
                            }
                            OutlinedButton(onClick = onSignOutNeon, enabled = !isAuthBusy, modifier = Modifier.fillMaxWidth()) {
                                Text("Sign Out")
                            }
                        } else {
                            OutlinedTextField(
                                value = authEmail,
                                onValueChange = { authEmail = it },
                                label = { Text("Email Address") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = authPassword,
                                onValueChange = { authPassword = it },
                                label = { Text("Password (min 8 chars)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onSignInNeon(authEmail, authPassword) },
                                    enabled = !isAuthBusy && authEmail.isNotBlank() && authPassword.length >= 8,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isAuthBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Sign In")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onSignUpNeon(authEmail, authPassword, fullName) },
                                    enabled = !isAuthBusy && authEmail.isNotBlank() && authPassword.length >= 8,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Register")
                                }
                            }
                            OutlinedButton(
                                onClick = { onSendPasswordReset(authEmail) },
                                enabled = !isAuthBusy && authEmail.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Send Password Recovery Email")
                            }
                        }

                        if (!authStatusMessage.isNullOrBlank()) {
                            Text(
                                authStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Farmer Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(farmName, { farmName = it }, label = { Text("Farm / Shamba Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(country, { country = it }, label = { Text("Country") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(townLocation, { townLocation = it }, label = { Text("Town / Nearest Market") }, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        acresText, { acresText = it; formError = null }, label = { Text("Farm Size (Acres)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        budgetText, { budgetText = it; formError = null }, label = { Text("Budget (KES)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text("County / Region", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportedRegions.list.forEach { coord ->
                        FilterChip(
                            selected = region.equals(coord.name, ignoreCase = true),
                            onClick = {
                                region = coord.name
                                country = coord.country
                            },
                            label = { Text(coord.name) }
                        )
                    }
                }
            }

            item {
                Text("Soil Type", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SOIL_OPTIONS.forEach { soil ->
                        FilterChip(
                            selected = soilType == soil,
                            onClick = { soilType = soil },
                            label = { Text(soil) }
                        )
                    }
                }
            }

            item {
                Text("Water Availability", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WATER_OPTIONS.forEach { water ->
                        FilterChip(
                            selected = waterAvail == water,
                            onClick = { waterAvail = water },
                            label = { Text(water) }
                        )
                    }
                }
            }

            item {
                Text("Farming Experience", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Beginner", "Intermediate", "Commercial").forEach { lvl ->
                        FilterChip(
                            selected = experience == lvl,
                            onClick = { experience = lvl },
                            label = { Text(lvl) }
                        )
                    }
                }
            }

            item {
                Text("Crops Cultivated", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PROFILE_CROPS.forEach { crop ->
                        val selected = crop in cropsCultivated
                        FilterChip(
                            selected = selected,
                            onClick = {
                                cropsCultivated = if (selected) cropsCultivated - crop else cropsCultivated + crop
                            },
                            label = { Text(crop) }
                        )
                    }
                }
            }

            item {
                Text("Livestock Kept", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PROFILE_LIVESTOCK.forEach { animal ->
                        val selected = animal in livestockKept
                        FilterChip(
                            selected = selected,
                            onClick = {
                                livestockKept = if (selected) livestockKept - animal else livestockKept + animal
                            },
                            label = { Text(animal) }
                        )
                    }
                }
            }

            item {
                Text("Farming Objectives", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PROFILE_OBJECTIVES.forEach { obj ->
                        val selected = obj in farmingObjectives
                        FilterChip(
                            selected = selected,
                            onClick = {
                                farmingObjectives = if (selected && farmingObjectives.size > 1) farmingObjectives - obj else farmingObjectives + obj
                            },
                            label = { Text(obj) }
                        )
                    }
                }
            }

            item {
                Text("Farming Interests", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ALL_INTERESTS.forEach { item ->
                        val selected = item in interests
                        FilterChip(
                            selected = selected,
                            onClick = {
                                interests = if (selected && interests.size > 1) interests - item else interests + item
                            },
                            label = { Text(item) }
                        )
                    }
                }
            }

            item {
                formError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Button(
                    onClick = {
                        val parsedAcres = acresText.toDoubleOrNull()
                        val parsedBudget = budgetText.toDoubleOrNull()
                        if (fullName.isBlank()) {
                            formError = "Please enter your name."
                        } else if (parsedAcres == null || parsedAcres <= 0.0) {
                            formError = "Enter a valid farm size greater than 0 acres."
                        } else if (parsedBudget == null || parsedBudget < 0.0) {
                            formError = "Enter a valid non-negative farming budget."
                        } else {
                            formError = null
                            onSaveProfile(
                                profile.copy(
                                    fullName = fullName.trim(),
                                    farmName = farmName.trim().ifBlank { "My Farm" },
                                    country = country.trim().ifBlank { "Kenya" },
                                    region = region,
                                    townLocation = townLocation.trim(),
                                    soilType = soilType,
                                    waterAvailability = waterAvail,
                                    farmSizeAcres = parsedAcres,
                                    farmingBudgetKes = parsedBudget,
                                    experienceLevel = experience,
                                    cropsCultivated = cropsCultivated,
                                    livestockKept = livestockKept,
                                    farmingObjectives = farmingObjectives,
                                    interests = interests
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_profile_button")
                ) {
                    Text(if (isSw) "Hifadhi Wasifu wa Shamba" else "Save Farm Profile")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    profile: FarmerProfile,
    onLanguageChange: (AppLanguage) -> Unit,
    onCurrencyChange: (CurrencyOption) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onAdminRoleChange: (Boolean) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val s = AppStrings.get(profile.language)
    val isSw = profile.language == AppLanguage.SWAHILI
    val neonConfigured = NeonConfig.isConfigured()

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = s.navSettings, onBack = onBack)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isSw) "Lugha / Language" else "Preferred Language", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = profile.language == AppLanguage.ENGLISH,
                                onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                                label = { Text(s.english) }
                            )
                            FilterChip(
                                selected = profile.language == AppLanguage.SWAHILI,
                                onClick = { onLanguageChange(AppLanguage.SWAHILI) },
                                label = { Text(s.kiswahili) }
                            )
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isSw) "Sarafu / Currency" else "Display Currency", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CurrencyOption.entries.forEach { curr ->
                                FilterChip(
                                    selected = profile.currency == curr,
                                    onClick = { onCurrencyChange(curr) },
                                    label = { Text(curr.code) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isSw) "Mandhari (Light / Dark Mode)" else "Appearance Theme", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = profile.themeMode == mode,
                                    onClick = { onThemeChange(mode) },
                                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Administrator Role Access", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Enable moderation, Academy Course CMS publishing & market management.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = profile.isAdminRole,
                                onCheckedChange = onAdminRoleChange,
                                modifier = Modifier.testTag("admin_role_switch")
                            )
                        }

                        if (profile.isAdminRole) {
                            Button(
                                onClick = onOpenAdminDashboard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_admin_dashboard_button")
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.navAdmin)
                            }
                        }
                    }
                }
            }

            item {
                SafetyNoticeCard(
                    text = if (neonConfigured) {
                        "Backend Status: Connected to Neon project ${NeonConfig.projectId} (branch: ${NeonConfig.branch}) via ${NeonConfig.apiBaseUrl}. Postgres, Auth, AI Gateway, Object Storage & Realtime stay synced with local Room."
                    } else {
                        "Backend & AI Status: Persisting farm data locally via Room & DataStore and serving grounded KALRO/FAO sample AI guides. Deploy /neon-backend (`neon deploy` on ${NeonConfig.projectId}/${NeonConfig.branch}) and set NEON_API_BASE_URL in AI Studio Secrets for live Neon cloud sync & AI Gateway."
                    },
                    isWarning = false
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    allPosts: List<CommunityPostEntity>,
    marketEntries: List<MarketEntryEntity>,
    customCourses: List<CustomCourseEntity>,
    knowledgeArticles: List<KnowledgeArticleEntity>,
    onToggleHidePost: (Long, Boolean) -> Unit,
    onClearReports: (Long) -> Unit,
    onDeleteMarketEntry: (Long) -> Unit,
    onAddCustomCourse: (
        title: String,
        trackName: String,
        level: String,
        sourceCitation: String,
        explanation: String,
        practicalExample: String,
        swahiliSummary: String
    ) -> Unit,
    onDeleteCustomCourse: (Long) -> Unit,
    onAddKnowledgeArticle: (
        title: String,
        category: String,
        description: String,
        fullLesson: String,
        languageCode: String,
        sourceOrg: String,
        sourceUrl: String,
        verificationStatus: String
    ) -> Unit,
    onVerifyKnowledgeArticle: (Long, String) -> Unit,
    onDeleteKnowledgeArticle: (Long) -> Unit,
    onBack: () -> Unit
) {
    var courseTitle by remember { mutableStateOf("") }
    var courseTrack by remember { mutableStateOf("Climate-Smart Farming") }
    var courseLevel by remember { mutableStateOf("Beginner") }
    var courseCitation by remember { mutableStateOf("KALRO / FAO") }
    var courseExplanation by remember { mutableStateOf("") }
    var courseExample by remember { mutableStateOf("") }
    var courseSwahili by remember { mutableStateOf("") }

    var kbTitle by remember { mutableStateOf("") }
    var kbCategory by remember { mutableStateOf("Soil Management") }
    var kbDesc by remember { mutableStateOf("") }
    var kbLesson by remember { mutableStateOf("") }
    var kbLang by remember { mutableStateOf("en") }
    var kbOrg by remember { mutableStateOf("KALRO") }
    var kbUrl by remember { mutableStateOf("https://www.kalro.org") }
    var kbStatus by remember { mutableStateOf("Reference Cited — Pending Local Review") }

    Scaffold(
        topBar = { AgriSubTopBar(title = "Admin & Academy CMS", onBack = onBack) }
    ) { innerPadding ->
        if (!isAdmin) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
                SafetyNoticeCard(
                    text = "Access Denied: Enable Administrator Role in Settings to access platform moderation, analytics, and the Course CMS.",
                    isWarning = true
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(title = "Platform Content Analytics")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Crops", "${CropCatalog.allCrops.size}", Modifier.weight(1f))
                    StatTile("Livestock", "${LivestockCatalog.allLivestock.size}", Modifier.weight(1f))
                    StatTile("Lessons", "${AcademyCatalog.allLessons.size + customCourses.size}", Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Posts", "${allPosts.size}", Modifier.weight(1f))
                    StatTile("Flagged", "${allPosts.count { it.reportedCount > 0 }}", Modifier.weight(1f))
                    StatTile("Market", "${marketEntries.size}", Modifier.weight(1f))
                }
            }

            // Academy Course CMS
            item {
                SectionHeader(
                    title = "Academy Course CMS",
                    subtitle = "Publish new agricultural courses directly without editing code"
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(courseTitle, { courseTitle = it }, label = { Text("Lesson / Course Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(courseTrack, { courseTrack = it }, label = { Text("Course Track (e.g. Irrigation, Maize Farming)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                                FilterChip(selected = courseLevel == lvl, onClick = { courseLevel = lvl }, label = { Text(lvl) })
                            }
                        }
                        OutlinedTextField(courseCitation, { courseCitation = it }, label = { Text("Verified Source Citation") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(courseExplanation, { courseExplanation = it }, label = { Text("Lesson Explanation") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        OutlinedTextField(courseExample, { courseExample = it }, label = { Text("Practical Field Example") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        OutlinedTextField(courseSwahili, { courseSwahili = it }, label = { Text("Kiswahili Summary (Optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Button(
                            onClick = {
                                if (courseTitle.isNotBlank() && courseExplanation.isNotBlank()) {
                                    onAddCustomCourse(
                                        courseTitle,
                                        courseTrack,
                                        courseLevel,
                                        courseCitation,
                                        courseExplanation,
                                        courseExample.ifBlank { "Apply on a 0.25-acre demonstration plot first." },
                                        courseSwahili
                                    )
                                    courseTitle = ""
                                    courseExplanation = ""
                                    courseExample = ""
                                    courseSwahili = ""
                                }
                            },
                            enabled = courseTitle.isNotBlank() && courseExplanation.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_cms_course_button")
                        ) {
                            Icon(Icons.Default.Publish, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Course to Academy")
                        }
                    }
                }
            }

            if (customCourses.isNotEmpty()) {
                items(customCourses, key = { "cms_${it.id}" }) { course ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(course.title, style = MaterialTheme.typography.titleSmall)
                                Text("${course.trackName} • ${course.level} • ${course.sourceCitation}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onDeleteCustomCourse(course.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete custom course")
                            }
                        }
                    }
                }
            }

            // Knowledge Base Source & Verification Manager
            item {
                HorizontalDivider()
                SectionHeader(
                    title = "Knowledge Base Source & Verification",
                    subtitle = "Add cited guides and track institutional review status honestly"
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(kbTitle, { kbTitle = it }, label = { Text("Article Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KnowledgeBaseCatalog.categories.filter { it != "All" }.forEach { cat ->
                                FilterChip(selected = kbCategory == cat, onClick = { kbCategory = cat }, label = { Text(cat) })
                            }
                        }
                        OutlinedTextField(kbDesc, { kbDesc = it }, label = { Text("Short Summary") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(kbLesson, { kbLesson = it }, label = { Text("Full Practical Lesson & Reasoning") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(kbOrg, { kbOrg = it }, label = { Text("Source Organization") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(kbUrl, { kbUrl = it }, label = { Text("Source URL") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("en" to "English", "sw" to "Kiswahili").forEach { (code, label) ->
                                FilterChip(selected = kbLang == code, onClick = { kbLang = code }, label = { Text(label) })
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "Reference Cited — Pending Local Review",
                                "Verified Institutional Source",
                                "Draft — Unreviewed"
                            ).forEach { st ->
                                FilterChip(selected = kbStatus == st, onClick = { kbStatus = st }, label = { Text(st) })
                            }
                        }
                        Button(
                            onClick = {
                                if (kbTitle.isNotBlank() && kbLesson.isNotBlank()) {
                                    onAddKnowledgeArticle(kbTitle, kbCategory, kbDesc, kbLesson, kbLang, kbOrg, kbUrl, kbStatus)
                                    kbTitle = ""
                                    kbDesc = ""
                                    kbLesson = ""
                                }
                            },
                            enabled = kbTitle.isNotBlank() && kbLesson.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Publish, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Knowledge Article")
                        }
                    }
                }
            }

            items(knowledgeArticles, key = { "kb_${it.id}" }) { art ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(art.title, style = MaterialTheme.typography.titleSmall)
                        Text("${art.category} • ${art.sourceOrganization}", style = MaterialTheme.typography.bodySmall)
                        Text("Status: ${art.verificationStatus} • Reviewed: ${art.lastReviewedDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onVerifyKnowledgeArticle(art.id, "Verified Institutional Source") }) {
                                Text("Mark Reviewed")
                            }
                            IconButton(onClick = { onDeleteKnowledgeArticle(art.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete knowledge article")
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider()
                SectionHeader(
                    title = "Community Moderation Queue",
                    subtitle = "Review reported posts, hide misinformation, or restore cleared posts"
                )
            }

            items(allPosts, key = { it.id }) { post ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (post.reportedCount > 0) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(post.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = if (post.isHiddenByMod) "Hidden" else "Visible")
                        }
                        Text("By ${post.authorName} • Reports: ${post.reportedCount}", style = MaterialTheme.typography.bodySmall)
                        if (post.reportReason.isNotBlank()) {
                            Text("Reason: ${post.reportReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onToggleHidePost(post.id, !post.isHiddenByMod) }) {
                                Icon(
                                    if (post.isHiddenByMod) Icons.Default.Restore else Icons.Default.VisibilityOff,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (post.isHiddenByMod) "Restore" else "Hide")
                            }
                            if (post.reportedCount > 0) {
                                OutlinedButton(onClick = { onClearReports(post.id) }) {
                                    Text("Clear Flags")
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Manage Market Price Entries")
            }

            items(marketEntries, key = { it.id }) { entry ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.commodity, style = MaterialTheme.typography.titleSmall)
                            Text("${entry.marketLocation} • ${entry.sourceLabel}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDeleteMarketEntry(entry.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete market entry")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
