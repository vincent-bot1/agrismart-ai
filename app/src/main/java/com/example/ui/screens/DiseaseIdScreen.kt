package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ai.DiseaseAnalysisResult
import com.example.data.catalog.WorkflowLinker
import com.example.data.local.AppLanguage
import com.example.data.local.DiseaseReportEntity
import com.example.data.local.ExpertReferralEntity
import com.example.data.neon.NeonConfig
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@Composable
fun DiseaseIdScreen(
    language: AppLanguage,
    region: String,
    isAnalyzing: Boolean,
    latestResult: DiseaseAnalysisResult?,
    savedReports: List<DiseaseReportEntity>,
    expertReferrals: List<ExpertReferralEntity>,
    onAnalyzePhoto: (
        cropName: String,
        notes: String,
        uriString: String?,
        imageBase64: String?,
        symptomStarted: String,
        wateringInfo: String,
        recentActivities: String,
        growthStage: String,
        farmLocation: String,
        growingConditions: String,
        mimeType: String
    ) -> Unit,
    onAnswerClarification: (reportId: Long, answer: String) -> Unit = { _, _ -> },
    onCreateReferral: (cropName: String, summary: String) -> Unit,
    onDeleteReport: (Long) -> Unit,
    onAddFollowUpTask: (cropName: String, title: String, category: String) -> Unit = { _, _, _ -> },
    onOpenAcademyCourse: (courseId: String) -> Unit = {},
    onOpenMarketplaceInputs: (query: String) -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val s = AppStrings.get(language)
    val ext = AppStringsExtended.get(language)
    val isSw = language == AppLanguage.SWAHILI
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var imageValidationError by remember { mutableStateOf<String?>(null) }
    var cropName by remember { mutableStateOf("Tomatoes") }
    var growthStage by remember { mutableStateOf("Vegetative") }
    var farmLocation by remember(region) { mutableStateOf(region) }
    var growingConditions by remember { mutableStateOf("Open field / Rainfed + Drip") }
    var symptomNotes by remember { mutableStateOf("") }
    var symptomStarted by remember { mutableStateOf("3 days ago") }
    var wateringInfo by remember { mutableStateOf("Drip / Morning watering") }
    var recentActivities by remember { mutableStateOf("") }

    val quickCrops = listOf("Tomatoes", "Maize", "Potatoes", "Beans", "Onions", "Cabbages", "Kale", "Avocados", "Coffee")
    val quickStages = listOf("Seedling", "Vegetative", "Flowering", "Fruiting", "Maturity")

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            imageValidationError = null
            if (uri != null) {
                val mime = context.contentResolver.getType(uri)?.lowercase() ?: "image/jpeg"
                if (mime !in setOf("image/jpeg", "image/png", "image/webp")) {
                    imageValidationError = "Unsupported format ($mime). Choose JPEG, PNG, or WebP."
                } else {
                    val sizeOk = runCatching {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes().size <= 8 * 1024 * 1024 } ?: true
                    }.getOrDefault(true)
                    if (!sizeOk) {
                        imageValidationError = "Image exceeds maximum 8 MB upload limit."
                    } else {
                        selectedImageUri = uri
                    }
                }
            }
        }
    )

    fun readBase64Safe(uri: Uri?): Pair<String?, String> {
        if (uri == null) return null to "image/jpeg"
        val mime = context.contentResolver.getType(uri)?.lowercase() ?: "image/jpeg"
        if (!NeonConfig.isConfigured()) return null to mime
        val b64 = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size <= 5_000_000) Base64.encodeToString(bytes, Base64.NO_WRAP) else null
            }
        }.getOrNull()
        return b64 to mime
    }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = "AI Plant Doctor", onBack = onBack)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("disease_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!NeonConfig.isConfigured()) {
                item {
                    SafetyNoticeCard(
                        text = "Sample Plant Doctor Preview: Deploy /neon-backend and set NEON_API_BASE_URL in AI Studio Secrets for live Neon AI Gateway vision analysis.",
                        isWarning = true
                    )
                }
            }
            item { SafetyNoticeCard(text = s.diseaseDisclaimer, isWarning = false) }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (isSw) "Pakia Picha & Maelezo ya Tatizo la Mmea" else "Plant Problem Inspection Form",
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (selectedImageUri != null) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Selected affected plant photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }

                        if (imageValidationError != null) {
                            Text(imageValidationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("pick_plant_photo_button")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.selectPhoto)
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickCrops.forEach { c ->
                                FilterChip(
                                    selected = cropName.equals(c, ignoreCase = true),
                                    onClick = { cropName = c },
                                    label = { Text(c) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = cropName,
                            onValueChange = { cropName = it },
                            label = { Text(if (isSw) "Jina la Zao" else "Selected Crop") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(if (isSw) "Hatua ya Ukuaji" else "Plant Growth Stage", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickStages.forEach { st ->
                                FilterChip(
                                    selected = growthStage.equals(st, ignoreCase = true),
                                    onClick = { growthStage = st },
                                    label = { Text(st) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = farmLocation,
                                onValueChange = { farmLocation = it },
                                label = { Text(if (isSw) "Mahali pa Shamba" else "Farm Location") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = growingConditions,
                                onValueChange = { growingConditions = it },
                                label = { Text(if (isSw) "Hali ya Ukuaji" else "Growing Conditions") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = symptomNotes,
                            onValueChange = { symptomNotes = it },
                            label = { Text(if (isSw) "Dalili zinazoonekana (madoa, njano, kunyauka)" else "Visible symptoms (spots, yellowing, wilting, insects)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("disease_notes_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = symptomStarted,
                                onValueChange = { symptomStarted = it },
                                label = { Text(if (isSw) "Dalili zilianza lini?" else "When symptoms started") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = wateringInfo,
                                onValueChange = { wateringInfo = it },
                                label = { Text(if (isSw) "Hali ya umwagiliaji" else "Watering / rain") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = recentActivities,
                            onValueChange = { recentActivities = it },
                            label = { Text(if (isSw) "Kazi za hivi karibuni (mbolea, palizi, dawa)" else "Recent farm activities (fertilizer, weeding, pruning, sprays)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val (b64, mime) = readBase64Safe(selectedImageUri)
                                onAnalyzePhoto(
                                    cropName,
                                    symptomNotes,
                                    selectedImageUri?.toString(),
                                    b64,
                                    symptomStarted,
                                    wateringInfo,
                                    recentActivities,
                                    growthStage,
                                    farmLocation,
                                    growingConditions,
                                    mime
                                )
                            },
                            enabled = !isAnalyzing && (selectedImageUri != null || symptomNotes.isNotBlank()),
                            modifier = Modifier.fillMaxWidth().testTag("analyze_disease_button")
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.Search, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(s.analyzePhoto)
                        }
                    }
                }
            }

            if (latestResult != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TagPill(text = latestResult.confidenceLabel)
                                TagPill(
                                    text = latestResult.cropIdentification,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(latestResult.possibleIssue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("9. Confidence & Uncertainty: ${latestResult.uncertaintyLevel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                            Text("1–2. Crop ID & Visible Symptoms: ${latestResult.visibleSymptoms}", style = MaterialTheme.typography.bodyMedium)
                            if (latestResult.alternativeExplanations.isNotEmpty()) {
                                Text(
                                    "3. Possible Disease / Pest Causes:\n" + latestResult.alternativeExplanations.joinToString("\n• ", prefix = "• "),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (latestResult.nutrientDeficiencies.isNotEmpty()) {
                                Text(
                                    "4. Nutrient Deficiency Possibilities:\n" + latestResult.nutrientDeficiencies.joinToString("\n• ", prefix = "• "),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (latestResult.environmentalStresses.isNotEmpty()) {
                                Text(
                                    "5. Environmental Stress Possibilities:\n" + latestResult.environmentalStresses.joinToString("\n• ", prefix = "• "),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (latestResult.clarifyingQuestions.isNotEmpty()) {
                                Text(
                                    "6. Clarifying Follow-Up Questions:\n" + latestResult.clarifyingQuestions.joinToString("\n• ", prefix = "• "),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                "7. Safe Non-Prescriptive Next Steps:\n" + latestResult.safeNextSteps.joinToString("\n• ", prefix = "• "),
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (latestResult.preventionRecommendations.isNotEmpty()) {
                                Text(
                                    "8. Preventive Recommendations:\n" + latestResult.preventionRecommendations.joinToString("\n• ", prefix = "• "),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                "10. When Physical / Expert Inspection is Necessary: ${latestResult.whenToContactExpert}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )

                            OutlinedButton(
                                onClick = {
                                    val summary = "${latestResult.cropIdentification}: ${latestResult.possibleIssue} | Symptoms: ${latestResult.visibleSymptoms}"
                                    onCreateReferral(latestResult.cropIdentification, summary)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "AgriSmart Plant Doctor Referral ($region)")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Agricultural Extension Referral ($region)\nCrop: ${latestResult.cropIdentification}\nAssessment: ${latestResult.possibleIssue}\nSymptoms: ${latestResult.visibleSymptoms}\nUncertainty: ${latestResult.uncertaintyLevel}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Send Report to Extension Officer"))
                                },
                                modifier = Modifier.fillMaxWidth().testTag("refer_expert_button")
                            ) {
                                Icon(Icons.Default.LocalHospital, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Refer Report to Extension Officer")
                            }

                            val linked = remember(latestResult.cropIdentification, latestResult.possibleIssue) {
                                WorkflowLinker.linkDiseaseToModules(
                                    latestResult.cropIdentification,
                                    latestResult.possibleIssue
                                )
                            }
                            Text(
                                ext.connectedActionsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Recommended lesson: ${linked.recommendedCourseTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onAddFollowUpTask(
                                            latestResult.cropIdentification,
                                            linked.suggestedTaskTitle,
                                            linked.suggestedTaskCategory
                                        )
                                    },
                                    modifier = Modifier.testTag("disease_add_task_btn")
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(ext.addFollowUpTask)
                                }
                                OutlinedButton(
                                    onClick = { onOpenAcademyCourse(linked.recommendedCourseId) },
                                    modifier = Modifier.testTag("disease_open_academy_btn")
                                ) {
                                    Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(ext.openRelatedCourse)
                                }
                                OutlinedButton(
                                    onClick = { onOpenMarketplaceInputs(linked.marketplaceSearchQuery) },
                                    modifier = Modifier.testTag("disease_find_inputs_btn")
                                ) {
                                    Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${ext.findInputsMarketplace}: ${linked.marketplaceLabel}")
                                }
                            }
                        }
                    }
                }
            }

            if (expertReferrals.isNotEmpty()) {
                item { SectionHeader(title = "Expert Referral Log") }
                items(expertReferrals, key = { it.id }) { ref ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ref.cropName} (${ref.region})", style = MaterialTheme.typography.titleSmall)
                                TagPill(text = ref.status)
                            }
                            Text(ref.summary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (savedReports.isNotEmpty()) {
                item { SectionHeader(title = if (isSw) "Ripoti Zilizohifadhiwa" else "Saved Inspection History") }
                items(savedReports, key = { it.id }) { report ->
                    var answerDraft by remember(report.id) { mutableStateOf(report.farmerClarificationAnswer) }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${report.cropName} (${report.growthStage}) — ${report.possibleIssue}", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TagPill(text = if (report.assessmentSource == "expert_reviewed") "Expert Reviewed" else "AI Preliminary")
                                        TagPill(text = report.status)
                                    }
                                    if (report.symptomStarted.isNotBlank() || report.wateringInfo.isNotBlank()) {
                                        Text(
                                            "Onset: ${report.symptomStarted} • Water: ${report.wateringInfo}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(report.nextSteps, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                                }
                                IconButton(onClick = { onDeleteReport(report.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete report")
                                }
                            }
                            if (report.clarifyingQuestionsText.isNotBlank()) {
                                Text("Follow-up Questions: ${report.clarifyingQuestionsText}", style = MaterialTheme.typography.labelSmall)
                                OutlinedTextField(
                                    value = answerDraft,
                                    onValueChange = { answerDraft = it },
                                    label = { Text("Your Clarification Answer") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = { onAnswerClarification(report.id, answerDraft) },
                                    enabled = answerDraft.isNotBlank()
                                ) { Text("Save Clarification") }
                            }
                            val reportLinks = remember(report.cropName, report.possibleIssue) {
                                WorkflowLinker.linkDiseaseToModules(report.cropName, report.possibleIssue)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onAddFollowUpTask(
                                            report.cropName,
                                            reportLinks.suggestedTaskTitle,
                                            reportLinks.suggestedTaskCategory
                                        )
                                    },
                                    label = { Text(ext.addFollowUpTask) },
                                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { onOpenAcademyCourse(reportLinks.recommendedCourseId) },
                                    label = { Text(ext.openRelatedCourse) },
                                    leadingIcon = { Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { onOpenMarketplaceInputs(reportLinks.marketplaceSearchQuery) },
                                    label = { Text(ext.findInputsMarketplace) },
                                    leadingIcon = { Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
