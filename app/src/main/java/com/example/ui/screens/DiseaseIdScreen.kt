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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Search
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
import com.example.data.local.AppLanguage
import com.example.data.local.DiseaseReportEntity
import com.example.data.local.ExpertReferralEntity
import com.example.data.supabase.SupabaseConfig
import com.example.i18n.AppStrings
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
        recentActivities: String
    ) -> Unit,
    onCreateReferral: (cropName: String, summary: String) -> Unit,
    onDeleteReport: (Long) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var cropName by remember { mutableStateOf("Tomatoes") }
    var symptomNotes by remember { mutableStateOf("") }
    var symptomStarted by remember { mutableStateOf("3 days ago") }
    var wateringInfo by remember { mutableStateOf("Drip / Morning watering") }
    var recentActivities by remember { mutableStateOf("") }

    val quickCrops = listOf("Tomatoes", "Maize", "Potatoes", "Beans", "Onions", "Cabbages", "Kale", "Avocados", "Coffee")

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) selectedImageUri = uri }
    )

    fun readBase64Safe(uri: Uri?): String? {
        if (uri == null || !SupabaseConfig.isConfigured()) return null
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size <= 3_500_000) Base64.encodeToString(bytes, Base64.NO_WRAP) else null
            }
        }.getOrNull()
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
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!SupabaseConfig.isConfigured()) {
                item {
                    SafetyNoticeCard(
                        text = "Sample Plant Doctor Preview: Configure SUPABASE_URL & SUPABASE_ANON_KEY (with Gemini Edge Function) for live Gemini Vision analysis.",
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
                                val b64 = readBase64Safe(selectedImageUri)
                                onAnalyzePhoto(
                                    cropName,
                                    symptomNotes,
                                    selectedImageUri?.toString(),
                                    b64,
                                    symptomStarted,
                                    wateringInfo,
                                    recentActivities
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
                            Text("Uncertainty: ${latestResult.uncertaintyLevel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                            Text("Visible Symptoms: ${latestResult.visibleSymptoms}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Possible Causes & Alternatives:\n" + latestResult.alternativeExplanations.joinToString("\n• ", prefix = "• "),
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (latestResult.clarifyingQuestions.isNotEmpty()) {
                                Text(
                                    "Additional Information Needed:\n" + latestResult.clarifyingQuestions.joinToString("\n• ", prefix = "• "),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                "Recommended Preventive & Safe Management:\n" + latestResult.safeNextSteps.joinToString("\n• ", prefix = "• "),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "When to Seek Expert Assistance: ${latestResult.whenToContactExpert}",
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
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${report.cropName} — ${report.possibleIssue}", style = MaterialTheme.typography.titleSmall)
                                TagPill(text = report.confidenceLabel)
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
                    }
                }
            }
        }
    }
}
