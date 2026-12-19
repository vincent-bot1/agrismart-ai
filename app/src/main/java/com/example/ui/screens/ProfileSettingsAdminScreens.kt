package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.catalog.FarmManagementCatalog
import com.example.data.catalog.LandUnit
import com.example.data.local.AppLanguage
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmLocationEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.PendingSyncEntity
import com.example.data.local.StoredFileEntity
import com.example.data.local.ThemeMode
import com.example.data.neon.NeonConfig
import com.example.data.weather.GeoSearchResult
import com.example.data.weather.GlobalFarmRegions
import com.example.data.weather.SupportedRegions
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.FarmLocationMap
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SyncQueueStatusCard
import com.example.ui.components.TagPill
import kotlinx.coroutines.launch
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.runtime.rememberCoroutineScope
import kotlin.math.roundToInt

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
    farmLocations: List<FarmLocationEntity> = emptyList(),
    storedFiles: List<StoredFileEntity> = emptyList(),
    isAuthBusy: Boolean,
    authStatusMessage: String?,
    onSaveProfile: (FarmerProfile) -> Unit,
    onAddFarmLocation: (FarmLocationEntity) -> Unit = {},
    onSelectPrimaryFarm: (FarmLocationEntity) -> Unit = {},
    onDeleteFarmLocation: (Long) -> Unit = {},
    onLookupTownCoordinates: suspend (String) -> List<GeoSearchResult> = { emptyList() },
    onSignUpNeon: (email: String, password: String, fullName: String) -> Unit,
    onSignInNeon: (email: String, password: String) -> Unit,
    onSendPasswordReset: (email: String) -> Unit,
    onSyncProfile: () -> Unit,
    onPullCloudData: () -> Unit,
    onSignOutNeon: () -> Unit,
    onUploadVaultDocument: (
        fileName: String,
        contentType: String,
        fileCategory: String,
        bytes: ByteArray,
        localUriString: String
    ) -> Unit = { _, _, _, _, _ -> },
    onDeleteVaultFile: (bucket: String, objectKey: String) -> Unit = { _, _ -> },
    onOpenPlotsSoilIrrigation: () -> Unit = {},
    onOpenFinanceAssets: () -> Unit = {},
    pendingSyncOps: List<PendingSyncEntity> = emptyList(),
    isFlushingSyncQueue: Boolean = false,
    onRetrySyncQueue: () -> Unit = {},
    onDiscardSyncOp: (String) -> Unit = {},
    onResolveSyncConflict: (String) -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = AppStrings.get(profile.language)
    val isSw = profile.language == AppLanguage.SWAHILI

    var editingFarmId by remember { mutableStateOf<Long?>(null) }
    var fullName by remember(profile) { mutableStateOf(profile.fullName) }
    var farmName by remember(profile) { mutableStateOf(profile.farmName) }
    var country by remember(profile) { mutableStateOf(profile.country) }
    var region by remember(profile) { mutableStateOf(profile.region) }
    var townLocation by remember(profile) { mutableStateOf(profile.townLocation) }
    var districtLocality by remember { mutableStateOf("") }
    var farmingSystem by remember(profile) { mutableStateOf(profile.farmingSystem) }
    var terrain by remember { mutableStateOf("Gentle Slope") }
    var irrigationMethod by remember { mutableStateOf("Rainfed") }
    var landUnit by remember { mutableStateOf(LandUnit.ACRES) }
    var farmDescription by remember { mutableStateOf("") }
    var selectedLat by remember(profile) { mutableStateOf(profile.latitude) }
    var selectedLon by remember(profile) { mutableStateOf(profile.longitude) }
    var selectedElev by remember(profile) { mutableStateOf(profile.elevationM) }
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
    var geoLookupResults by remember { mutableStateOf<List<GeoSearchResult>>(emptyList()) }

    var authEmail by remember(profile.email) { mutableStateOf(if (profile.email == "farmer@agrismart.local") "" else profile.email) }
    var authPassword by remember { mutableStateOf("") }

    val neonConfigured = NeonConfig.isAuthConfigured()
    val isSignedIn = profile.neonUserId.isNotBlank() && profile.neonSessionToken.isNotBlank()

    // Zero-permission Android Photo Picker & Document Picker for Object Storage Vault
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) {
                onUploadVaultDocument(
                    "farm-photo-${System.currentTimeMillis()}.jpg",
                    mime,
                    "farm_photo",
                    bytes,
                    uri.toString()
                )
            }
        }
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "application/pdf"
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) {
                val ext = if (mime == "application/pdf") "pdf" else "jpg"
                onUploadVaultDocument(
                    "soil-report-${System.currentTimeMillis()}.$ext",
                    mime,
                    "soil_report",
                    bytes,
                    uri.toString()
                )
            }
        }
    }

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
                        "Wasifu huu huhifadhiwa kwenye kifaa chako na kusawazishwa na Neon Auth + Postgres (${NeonConfig.projectId}/${NeonConfig.branch}) ukishachapisha /neon-backend."
                    } else {
                        "Your farm profile persists locally and syncs with Neon Auth & Postgres (${NeonConfig.projectId}/${NeonConfig.branch}) when NEON_API_BASE_URL is configured."
                    }
                )
            }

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

            // Multi-Farm Overview Dashboard
            item {
                val totalAcres = farmLocations.sumOf { it.sizeAcres }.takeIf { it > 0.0 } ?: profile.farmSizeAcres
                val convertedTotal = landUnit.fromAcres(totalAcres)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Multi-Farm Overview Dashboard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            TagPill(text = "${farmLocations.size.coerceAtLeast(1)} Farm(s)")
                        }
                        Text(
                            "Total Managed Area: ${"%.2f".format(convertedTotal)} ${landUnit.label} (${"%.2f".format(totalAcres)} ac) • Active: ${profile.farmName}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Main Crops: ${profile.cropsCultivated.joinToString().ifBlank { "None set" }} • Livestock: ${profile.livestockKept.joinToString().ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenPlotsSoilIrrigation,
                                modifier = Modifier.weight(1f).testTag("open_plots_soil_btn")
                            ) {
                                Text("Plots, Soil & Water", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenFinanceAssets,
                                modifier = Modifier.weight(1f).testTag("open_finance_assets_btn")
                            ) {
                                Text("Finance & Assets", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Neon Cloud Account & RBAC Role Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (isSignedIn) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (isSignedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("Neon Cloud Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            TagPill(
                                text = if (profile.expertVerified) "${profile.userRole} ✓" else profile.userRole
                            )
                        }

                        if (!neonConfigured) {
                            Text(
                                "Deploy /neon-backend to Vercel and set NEON_API_BASE_URL in AI Studio Secrets for cloud sign-in, Postgres sync, and S3 storage.",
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

            // Farm Document & Photo Vault (S3 Presigned Storage)
            item {
                val totalKb = storedFiles.sumOf { it.sizeBytes } / 1024L
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Farm Document & Photo Vault", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TagPill(text = "${storedFiles.size} files • ${totalKb}KB")
                        }
                        Text(
                            "Upload soil test PDFs or field photos (JPEG, PNG, WebP, PDF up to 8 MB).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Photo", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    docPickerLauncher.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add PDF / Doc", maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (storedFiles.isNotEmpty()) {
                items(storedFiles.take(6), key = { "file_${it.id}_${it.objectKey}" }) { file ->
                    val ext = AppStringsExtended.get(profile.language)
                    val statusLabel = when (file.processingStatus.lowercase()) {
                        "validated" -> ext.photoValidated
                        "flagged" -> ext.photoFlagged
                        else -> ext.photoPending
                    }
                    val badgeContainer = when (file.processingStatus.lowercase()) {
                        "validated" -> MaterialTheme.colorScheme.primaryContainer
                        "flagged" -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    }
                    val badgeContent = when (file.processingStatus.lowercase()) {
                        "validated" -> MaterialTheme.colorScheme.onPrimaryContainer
                        "flagged" -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        file.objectKey.substringAfterLast('/'),
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    TagPill(
                                        text = statusLabel,
                                        containerColor = badgeContainer,
                                        contentColor = badgeContent,
                                        modifier = Modifier.testTag("vault_status_${file.processingStatus.lowercase()}")
                                    )
                                }
                                Text("${file.fileCategory} • ${file.mimeType} • ${file.sizeBytes / 1024L} KB", style = MaterialTheme.typography.bodySmall)
                                if (file.processingNotes.isNotBlank() && file.processingNotes != "ok") {
                                    Text(
                                        file.processingNotes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (file.processingStatus.equals("flagged", ignoreCase = true)) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteVaultFile(file.bucket, file.objectKey) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete file")
                            }
                        }
                    }
                }
            }

            // Interactive Global Farm Location Map & Multi-Farm Manager
            item {
                FarmLocationMap(
                    farms = farmLocations,
                    onSelectFarm = onSelectPrimaryFarm
                )
            }

            if (farmLocations.isNotEmpty()) {
                items(farmLocations, key = { "farm_loc_${it.id}" }) { farm ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(farm.farmName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (farm.isPrimary) TagPill(text = "Active")
                                }
                                Text(
                                    "${farm.townLocation.ifBlank { farm.region }}, ${farm.districtLocality.ifBlank { farm.county }}, ${farm.country} • ${"%.2f".format(LandUnit.fromLabel(farm.landUnit).fromAcres(farm.sizeAcres))} ${farm.landUnit} • ${farm.terrain}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Soil: ${farm.soilType} • Irrigation: ${farm.irrigationMethod} • Water: ${farm.waterAvailability}" +
                                        (farm.elevationM?.let { " • Elev ${it.roundToInt()}m" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (farm.description.isNotBlank()) {
                                    Text(farm.description, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingFarmId = farm.id
                                    farmName = farm.farmName
                                    country = farm.country
                                    region = farm.region
                                    townLocation = farm.townLocation
                                    districtLocality = farm.districtLocality
                                    landUnit = LandUnit.fromLabel(farm.landUnit)
                                    acresText = "%.2f".format(landUnit.fromAcres(farm.sizeAcres))
                                    terrain = farm.terrain
                                    soilType = farm.soilType
                                    waterAvail = farm.waterAvailability
                                    farmingSystem = farm.farmingSystem
                                    irrigationMethod = farm.irrigationMethod
                                    farmDescription = farm.description
                                    selectedLat = farm.latitude
                                    selectedLon = farm.longitude
                                    selectedElev = farm.elevationM
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit farm")
                                }
                                if (!farm.isPrimary) {
                                    OutlinedButton(onClick = { onSelectPrimaryFarm(farm) }) {
                                        Text("Use")
                                    }
                                }
                                if (farmLocations.size > 1) {
                                    IconButton(onClick = { onDeleteFarmLocation(farm.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete farm location")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Farmer Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(farmName, { farmName = it }, label = { Text("Farm / Shamba Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Text("Country (Global Support)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlobalFarmRegions.supportedCountries.forEach { c ->
                        FilterChip(
                            selected = country.equals(c, ignoreCase = true),
                            onClick = { country = c },
                            label = { Text(c) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        country, { country = it }, label = { Text("Country") }, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        townLocation, { townLocation = it }, label = { Text("Town / District") }, modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val q = townLocation.ifBlank { region }.trim()
                            if (q.length >= 2) {
                                scope.launch {
                                    geoLookupResults = onLookupTownCoordinates(q)
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.LocationSearching, contentDescription = "Lookup coordinates & elevation")
                    }
                }
                    OutlinedTextField(
                        districtLocality, { districtLocality = it }, label = { Text("District / Locality") }, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                if (geoLookupResults.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        geoLookupResults.forEach { g ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    country = g.country
                                    region = g.region
                                    townLocation = g.name
                                    selectedLat = g.latitude
                                    selectedLon = g.longitude
                                    selectedElev = g.elevationM
                                    geoLookupResults = emptyList()
                                },
                                label = {
                                    val elevTxt = g.elevationM?.roundToInt()?.let { " (${it}m)" }.orEmpty()
                                    Text("${g.name}, ${g.country}$elevTxt")
                                }
                            )
                        }
                    }
                }
                if (selectedLat != null && selectedLon != null) {
                    Text(
                        "Optional Coordinates (Consented): ${"%.3f".format(selectedLat)}, ${"%.3f".format(selectedLon)}" +
                            (selectedElev?.let { " • Elevation ${it.roundToInt()} m" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Farm Size Unit", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LandUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = landUnit == unit,
                            onClick = {
                                val currentAcres = landUnit.toAcres(acresText.toDoubleOrNull() ?: profile.farmSizeAcres)
                                landUnit = unit
                                acresText = "%.2f".format(unit.fromAcres(currentAcres))
                            },
                            label = { Text(unit.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        acresText, { acresText = it; formError = null }, label = { Text("Farm Size (${landUnit.label})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        budgetText, { budgetText = it; formError = null }, label = { Text("Budget (KES eqv)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    farmDescription, { farmDescription = it }, label = { Text("Farm Description & Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text("County / Region Hub", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportedRegions.list.forEach { coord ->
                        FilterChip(
                            selected = region.equals(coord.name, ignoreCase = true),
                            onClick = {
                                region = coord.name
                                country = coord.country
                                selectedLat = coord.latitude
                                selectedLon = coord.longitude
                                selectedElev = coord.typicalElevationM
                            },
                            label = { Text("${coord.name}, ${coord.country}") }
                        )
                    }
                }
            }

            item {
                Text("Farming System", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlobalFarmRegions.farmingSystems.forEach { sys ->
                        FilterChip(selected = farmingSystem == sys, onClick = { farmingSystem = sys }, label = { Text(sys) })
                    }
                }
            }

            item {
                Text("Terrain / Topography", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FarmManagementCatalog.TERRAIN_OPTIONS.forEach { t ->
                        FilterChip(selected = terrain == t, onClick = { terrain = t }, label = { Text(t) })
                    }
                }
            }

            item {
                Text("Primary Irrigation Method", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FarmManagementCatalog.IRRIGATION_METHODS.forEach { im ->
                        FilterChip(selected = irrigationMethod == im, onClick = { irrigationMethod = im }, label = { Text(im) })
                    }
                }
            }

            item {
                Text("Soil Type", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SOIL_OPTIONS.forEach { soil ->
                        FilterChip(selected = soilType == soil, onClick = { soilType = soil }, label = { Text(soil) })
                    }
                }
            }

            item {
                Text("Water Availability", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WATER_OPTIONS.forEach { water ->
                        FilterChip(selected = waterAvail == water, onClick = { waterAvail = water }, label = { Text(water) })
                    }
                }
            }

            item {
                Text("Farming Experience", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Beginner", "Intermediate", "Commercial").forEach { lvl ->
                        FilterChip(selected = experience == lvl, onClick = { experience = lvl }, label = { Text(lvl) })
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
                            onClick = { cropsCultivated = if (selected) cropsCultivated - crop else cropsCultivated + crop },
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
                            onClick = { livestockKept = if (selected) livestockKept - animal else livestockKept + animal },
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
                        val parsedRawSize = acresText.toDoubleOrNull()
                        val parsedAcres = parsedRawSize?.let { landUnit.toAcres(it) }
                        val parsedBudget = budgetText.toDoubleOrNull()
                        if (fullName.isBlank()) {
                            formError = "Please enter your name."
                        } else if (parsedAcres == null || parsedAcres <= 0.0) {
                            formError = "Enter a valid farm size greater than 0."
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
                                    latitude = selectedLat,
                                    longitude = selectedLon,
                                    elevationM = selectedElev,
                                    farmingSystem = farmingSystem,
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
                    modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                ) {
                    Text(if (isSw) "Hifadhi Wasifu wa Shamba" else "Save Farm Profile")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val parsedAcres = landUnit.toAcres((acresText.toDoubleOrNull() ?: 2.0).coerceAtLeast(0.05))
                        onAddFarmLocation(
                            FarmLocationEntity(
                                id = editingFarmId ?: 0L,
                                farmName = farmName.trim().ifBlank { "Farm Plot ${farmLocations.size + 1}" },
                                country = country.trim().ifBlank { "Kenya" },
                                region = region.trim().ifBlank { "Nakuru" },
                                county = region.trim().ifBlank { "Nakuru" },
                                townLocation = townLocation.trim(),
                                districtLocality = districtLocality.trim(),
                                latitude = selectedLat,
                                longitude = selectedLon,
                                elevationM = selectedElev,
                                sizeAcres = parsedAcres,
                                landUnit = landUnit.label,
                                terrain = terrain,
                                soilType = soilType,
                                waterAvailability = waterAvail,
                                farmingSystem = farmingSystem,
                                irrigationMethod = irrigationMethod,
                                mainCrops = cropsCultivated.joinToString(", "),
                                livestockCategories = livestockKept.joinToString(", "),
                                description = farmDescription.trim(),
                                isPrimary = farmLocations.isEmpty() || farmLocations.any { it.id == editingFarmId && it.isPrimary }
                            )
                        )
                        editingFarmId = null
                    },
                    modifier = Modifier.fillMaxWidth().testTag("add_farm_location_button")
                ) {
                    Icon(Icons.Default.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (editingFarmId != null) "Update Registered Farm" else "Register Farm in Multi-Farm List")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: FarmerProfile,
    onLanguageChange: (AppLanguage) -> Unit,
    onCurrencyChange: (CurrencyOption) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onAdminRoleChange: (Boolean) -> Unit,
    onUpdateNotificationPrefs: (Boolean, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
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
                        Text(if (isSw) "Lugha / Language (7)" else "Preferred Language (Global)", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = profile.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    label = { Text(lang.displayName) },
                                    modifier = Modifier.testTag("lang_chip_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isSw) "Sarafu / Currency" else "Display Currency", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Alert & Notification Channels", style = MaterialTheme.typography.titleSmall)
                        SettingSwitchRow("In-App Notifications", profile.notifInApp) {
                            onUpdateNotificationPrefs(it, profile.notifEmail, profile.notifPush, profile.notifWeather)
                        }
                        SettingSwitchRow("Weather Alerts", profile.notifWeather) {
                            onUpdateNotificationPrefs(profile.notifInApp, profile.notifEmail, profile.notifPush, it)
                        }
                        SettingSwitchRow("Task Push Reminders", profile.notifPush) {
                            onUpdateNotificationPrefs(profile.notifInApp, profile.notifEmail, it, profile.notifWeather)
                        }
                        SettingSwitchRow("Email Digests (Opt-in)", profile.notifEmail) {
                            onUpdateNotificationPrefs(profile.notifInApp, it, profile.notifPush, profile.notifWeather)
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
                                Text("Administrator & Monitoring Access", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Server role: ${profile.userRole}. Enable local CMS preview & live Neon admin monitoring.",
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

                        if (profile.isAdminRole || profile.userRole in setOf("administrator", "content_editor", "agricultural_expert")) {
                            Button(
                                onClick = onOpenAdminDashboard,
                                modifier = Modifier.fillMaxWidth().testTag("open_admin_dashboard_button")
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
                        "Backend Status: Connected to Neon project ${NeonConfig.projectId} (branch: ${NeonConfig.branch}) via ${NeonConfig.apiBaseUrl}. Postgres, Drizzle ORM, Better Auth, Gemini AI, S3 Object Storage & Cron stay synced."
                    } else {
                        "Backend Status: Local Room & DataStore active. Deploy /neon-backend to Vercel and set NEON_API_BASE_URL in AI Studio Secrets for live Neon cloud sync & cron alerts."
                    },
                    isWarning = false
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
