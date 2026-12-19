package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.LivestockHealthAnalysisResult
import com.example.data.catalog.CropHealthCategory
import com.example.data.catalog.PlantTreatmentCatalog
import com.example.data.local.AppLanguage
import com.example.data.local.DiseaseReportEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.HealthKnowledgeEntity
import com.example.data.local.LivestockAnimalEntity
import com.example.data.local.LivestockCareRecordEntity
import com.example.data.local.LivestockHealthReportEntity
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import com.example.ui.components.TreatmentProtocolCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthCentreScreen(
    profile: FarmerProfile,
    healthKnowledge: List<HealthKnowledgeEntity>,
    cropReports: List<DiseaseReportEntity>,
    livestockAnimals: List<LivestockAnimalEntity>,
    livestockReports: List<LivestockHealthReportEntity>,
    livestockCareRecords: List<LivestockCareRecordEntity>,
    isAnalyzingLivestock: Boolean,
    latestLivestockResult: LivestockHealthAnalysisResult?,
    onOpenPlantDoctor: () -> Unit,
    onProposeKnowledgeEntry: (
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
    ) -> Unit,
    onRegisterLivestockAnimal: (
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
    ) -> Unit,
    onAnalyzeLivestockHealth: (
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
    ) -> Unit,
    onAddCareRecord: (
        recordType: String,
        species: String,
        label: String,
        title: String,
        scheduleSource: String,
        providerName: String,
        findings: String,
        recommendations: String,
        dueInDays: Int?
    ) -> Unit,
    onToggleCareCompleted: (Long, Boolean) -> Unit,
    onDeleteCareRecord: (Long) -> Unit,
    onUpdateCropReportFollowUp: (Long, String, String) -> Unit,
    onUpdateLivestockReportFollowUp: (Long, String, String) -> Unit,
    onRequestExpertReview: (targetType: String, localId: Long, remoteId: String) -> Unit,
    onSubmitHealthFeedback: (targetType: String, localId: Long, helpful: Boolean, reportedFailure: Boolean, notes: String) -> Unit,
    onToggleRemedyCheck: (storageKey: String, checked: Boolean) -> Unit = { _, _ -> },
    onResetRemedyChecks: (protocolSlug: String) -> Unit = {},
    onBack: () -> Unit
) {
    val isSw = profile.language == AppLanguage.SWAHILI
    val ext = AppStringsExtended.get(profile.language)
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedCropFilter by remember { mutableStateOf("All") }
    var selectedKindFilter by remember { mutableStateOf("All") }
    var showProposeForm by remember { mutableStateOf(false) }

    var propKind by remember { mutableStateOf("disease") }
    var propTitle by remember { mutableStateOf("") }
    var propCategory by remember { mutableStateOf(CropHealthCategory.FUNGAL.label) }
    var propCrops by remember { mutableStateOf("") }
    var propSymptoms by remember { mutableStateOf("") }
    var propConditions by remember { mutableStateOf("") }
    var propConfused by remember { mutableStateOf("") }
    var propPrevention by remember { mutableStateOf("") }
    var propManagement by remember { mutableStateOf("") }
    var propSources by remember { mutableStateOf("Farmer Field Observation — Pending Review") }

    val tabs = listOf(
        "Overview",
        "Disease & Pest Library",
        "Livestock Health",
        "Preventive Care",
        "History"
    )

    Scaffold(
        topBar = {
            AgriSubTopBar(
                title = if (isSw) "Kituo cha Afya ya Mimea na Mifugo" else "Plant & Livestock Health Centre",
                onBack = onBack
            )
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            label = { Text(label) },
                            modifier = Modifier.testTag("health_tab_$idx")
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    item {
                        SafetyNoticeCard(
                            text = "Educational Decision Support Only: AI crop & livestock assessments highlight observable symptoms and possible causes—never confirmed diagnoses or drug/pesticide prescriptions.",
                            isWarning = false
                        )
                    }
                    item {
                        val openReminders = livestockCareRecords.count { !it.isCompleted }
                        val pendingReviews = cropReports.count { it.status == "pending_review" } +
                            livestockReports.count { it.status == "pending_review" }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HealthStatCard("Crop Reports", "${cropReports.size}", Modifier.weight(1f))
                            HealthStatCard("Livestock", "${livestockReports.size}", Modifier.weight(1f))
                            HealthStatCard("Care Due", "$openReminders", Modifier.weight(1f))
                            HealthStatCard("Reviews", "$pendingReviews", Modifier.weight(1f))
                        }
                    }
                    item {
                        SectionHeader(
                            title = "Quick Health Actions",
                            subtitle = "Inspect plants, evaluate livestock signs, or review vaccination schedules"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenPlantDoctor,
                                modifier = Modifier.fillMaxWidth().testTag("hc_open_plant_doctor")
                            ) {
                                Icon(Icons.Default.BugReport, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open AI Plant Doctor (Photo & 10-Point Check)")
                            }
                            OutlinedButton(
                                onClick = { activeTab = 2 },
                                modifier = Modifier.fillMaxWidth().testTag("hc_open_livestock")
                            ) {
                                Icon(Icons.Default.Pets, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Livestock Health Assessment")
                            }
                            OutlinedButton(
                                onClick = { activeTab = 3 },
                                modifier = Modifier.fillMaxWidth().testTag("hc_open_care")
                            ) {
                                Icon(Icons.Default.Vaccines, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Log Vaccination / Vet Visit / Reminder")
                            }
                            OutlinedButton(
                                onClick = { activeTab = 1 },
                                modifier = Modifier.fillMaxWidth().testTag("hc_open_library")
                            ) {
                                Icon(Icons.Default.LibraryBooks, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Browse 9-Category Disease & Pest Library")
                            }
                            OutlinedButton(
                                onClick = { activeTab = 4 },
                                modifier = Modifier.fillMaxWidth().testTag("hc_open_history")
                            ) {
                                Icon(Icons.Default.History, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Assessment History, Feedback & Expert Reviews")
                            }
                        }
                    }
                    if (livestockReports.isNotEmpty() || cropReports.isNotEmpty()) {
                        item { SectionHeader(title = "Recent Health Activity") }
                        items(cropReports.take(2), key = { "ov_crop_${it.id}" }) { r ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${r.cropName} (${r.growthStage})", style = MaterialTheme.typography.titleSmall)
                                        TagPill(text = if (r.assessmentSource == "expert_reviewed") "Expert Reviewed" else "AI Preliminary")
                                    }
                                    Text(r.possibleIssue, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        items(livestockReports.take(2), key = { "ov_liv_${it.id}" }) { r ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${r.species}: ${r.animalOrGroupLabel}", style = MaterialTheme.typography.titleSmall)
                                        TagPill(
                                            text = r.urgencyCategory,
                                            containerColor = if (r.urgencyCategory.contains("Urgent", true))
                                                MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                                        )
                                    }
                                    Text(r.educationalGuidance, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        SectionHeader(
                            title = "Crop Disease, Pest & Stress Library",
                            subtitle = "Verified references across all 9 agricultural problem categories",
                            trailing = {
                                OutlinedButton(onClick = { showProposeForm = !showProposeForm }) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (showProposeForm) "Close" else "Propose Entry")
                                }
                            }
                        )
                    }
                    if (showProposeForm) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Propose New Library Entry (Enters Pending Review)", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("disease" to "Disease/Disorder", "pest" to "Pest").forEach { (k, lbl) ->
                                            FilterChip(selected = propKind == k, onClick = { propKind = k }, label = { Text(lbl) })
                                        }
                                    }
                                    OutlinedTextField(propTitle, { propTitle = it }, label = { Text("Problem or Pest Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CropHealthCategory.allLabels.forEach { cat ->
                                            FilterChip(selected = propCategory == cat, onClick = { propCategory = cat }, label = { Text(cat) })
                                        }
                                    }
                                    OutlinedTextField(propCrops, { propCrops = it }, label = { Text("Affected Crops (e.g., Tomatoes, Maize)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    OutlinedTextField(propSymptoms, { propSymptoms = it }, label = { Text("Visible Symptoms") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                                    OutlinedTextField(propConditions, { propConditions = it }, label = { Text("Associated Weather / Soil Conditions") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(propConfused, { propConfused = it }, label = { Text("Often Confused With") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(propPrevention, { propPrevention = it }, label = { Text("Prevention Steps") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(propManagement, { propManagement = it }, label = { Text("Safe Non-Prescriptive Management Guidance") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                                    OutlinedTextField(propSources, { propSources = it }, label = { Text("Reference Source / Organization") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                    Button(
                                        onClick = {
                                            onProposeKnowledgeEntry(
                                                propKind, propTitle, propCategory, propCrops.ifBlank { "General Crops" },
                                                propSymptoms, propConditions, propConfused, propPrevention, propManagement, propSources
                                            )
                                            propTitle = ""
                                            propSymptoms = ""
                                            propManagement = ""
                                            showProposeForm = false
                                        },
                                        enabled = propTitle.isNotBlank() && propSymptoms.isNotBlank() && propManagement.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().testTag("submit_health_kb_proposal")
                                    ) {
                                        Text("Submit for Expert Review")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text(ext.searchHealthHint) },
                            modifier = Modifier.fillMaxWidth().testTag("health_library_search"),
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlantTreatmentCatalog.quickCropFilters.forEach { crop ->
                                FilterChip(
                                    selected = selectedCropFilter == crop,
                                    onClick = { selectedCropFilter = crop },
                                    label = { Text(crop) },
                                    modifier = Modifier.testTag("health_crop_filter_${crop.lowercase()}")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "All" to "All Types",
                                "Diseases" to ext.diseaseFilterLabel,
                                "Pests" to ext.pestFilterLabel,
                                "Organic" to ext.organicControlLabel
                            ).forEach { (key, lbl) ->
                                FilterChip(
                                    selected = selectedKindFilter == key,
                                    onClick = { selectedKindFilter = key },
                                    label = { Text(lbl) },
                                    modifier = Modifier.testTag("health_kind_filter_${key.lowercase()}")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(selected = selectedCategory == "All", onClick = { selectedCategory = "All" }, label = { Text("All (9)") })
                            CropHealthCategory.allLabels.forEach { cat ->
                                FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                            }
                        }
                    }
                    val treatmentProtocols = PlantTreatmentCatalog.filterProtocols(
                        query = searchQuery,
                        cropFilter = selectedCropFilter,
                        kindFilter = selectedKindFilter
                    ).filter { p ->
                        selectedCategory == "All" || p.category.equals(selectedCategory, ignoreCase = true)
                    }
                    if (treatmentProtocols.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = ext.treatmentProtocolTitle,
                                subtitle = "${treatmentProtocols.size} East African guides • Pixie, Coconut, Pawpaw, Passion, Pyrethrum, Coffee, Tea, Cashew & staples",
                                trailing = {
                                    TagPill(
                                        text = ext.offlineReadyBadge,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.testTag("health_offline_ready_badge")
                                    )
                                }
                            )
                            SafetyNoticeCard(text = ext.safetyPpeNote, isWarning = true)
                        }
                        items(treatmentProtocols, key = { "treat_${it.slug}" }) { protocol ->
                            TreatmentProtocolCard(
                                protocol = protocol,
                                language = profile.language,
                                ext = ext,
                                completedKeys = profile.completedRemedyChecks,
                                onToggleCheck = onToggleRemedyCheck,
                                onResetChecklist = onResetRemedyChecks
                            )
                        }
                    }
                    val filtered = healthKnowledge.filter { item ->
                        val catOk = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
                        val cropOk = selectedCropFilter == "All" || item.affectedCrops.contains(selectedCropFilter, ignoreCase = true)
                        val q = searchQuery.trim().lowercase()
                        val qOk = q.isBlank() || item.title.lowercase().contains(q) ||
                            item.affectedCrops.lowercase().contains(q) || item.visibleSymptoms.lowercase().contains(q)
                        catOk && cropOk && qOk
                    }
                    items(filtered, key = { "kb_${it.id}_${it.slug}" }) { entry ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    TagPill(
                                        text = when (entry.verificationStatus) {
                                            "approved" -> "Approved"
                                            "rejected" -> "Rejected"
                                            else -> "Pending Review"
                                        }
                                    )
                                }
                                Text("${entry.category} • Crops: ${entry.affectedCrops}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Visible Symptoms: ${entry.visibleSymptoms}", style = MaterialTheme.typography.bodySmall)
                                if (entry.associatedConditions.isNotBlank()) {
                                    Text("Associated Conditions: ${entry.associatedConditions}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (entry.confusedWith.isNotBlank()) {
                                    Text("Often Confused With: ${entry.confusedWith}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                                if (entry.preventionInfo.isNotBlank()) {
                                    Text("Prevention: ${entry.preventionInfo}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Safe Management: ${entry.safeManagementGuidance}", style = MaterialTheme.typography.bodySmall)
                                Text("Sources: ${entry.referenceSources} • Reviewed ${entry.lastReviewedDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                2 -> item {
                    LivestockHealthTabContent(
                        profile = profile,
                        livestockAnimals = livestockAnimals,
                        isAnalyzing = isAnalyzingLivestock,
                        latestResult = latestLivestockResult,
                        onRegisterAnimal = onRegisterLivestockAnimal,
                        onAnalyzeLivestock = onAnalyzeLivestockHealth
                    )
                }

                3 -> item {
                    PreventiveCareTabContent(
                        careRecords = livestockCareRecords,
                        onAddCareRecord = onAddCareRecord,
                        onToggleCompleted = onToggleCareCompleted,
                        onDeleteRecord = onDeleteCareRecord
                    )
                }

                4 -> item {
                    HealthHistoryTabContent(
                        region = profile.region,
                        cropReports = cropReports,
                        livestockReports = livestockReports,
                        onUpdateCropReport = onUpdateCropReportFollowUp,
                        onUpdateLivestockReport = onUpdateLivestockReportFollowUp,
                        onRequestExpertReview = onRequestExpertReview,
                        onSubmitFeedback = onSubmitHealthFeedback
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
