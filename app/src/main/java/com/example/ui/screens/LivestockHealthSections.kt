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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.ai.LivestockHealthAnalysisResult
import com.example.data.catalog.HealthKnowledgeCatalog
import com.example.data.local.DiseaseReportEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.LivestockAnimalEntity
import com.example.data.local.LivestockCareRecordEntity
import com.example.data.local.LivestockHealthReportEntity
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LivestockHealthTabContent(
    profile: FarmerProfile,
    livestockAnimals: List<LivestockAnimalEntity>,
    isAnalyzing: Boolean,
    latestResult: LivestockHealthAnalysisResult?,
    onRegisterAnimal: (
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
    onAnalyzeLivestock: (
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
    ) -> Unit
) {
    val context = LocalContext.current
    var showRegisterForm by remember { mutableStateOf(false) }
    var isGroup by remember { mutableStateOf(false) }
    var tagOrName by remember { mutableStateOf("") }
    var regSpecies by remember { mutableStateOf("Cattle") }
    var regBreed by remember { mutableStateOf("Mixed") }
    var regAge by remember { mutableStateOf("Adult") }
    var regSex by remember { mutableStateOf("Female") }
    var regHeadCount by remember { mutableStateOf("1") }
    var regProdCategory by remember { mutableStateOf("Dairy") }
    var regFeedObs by remember { mutableStateOf("") }
    var regProdObs by remember { mutableStateOf("") }

    var selectedSpecies by remember { mutableStateOf("Cattle") }
    var customSpecies by remember { mutableStateOf("") }
    var animalLabel by remember { mutableStateOf("Dairy Herd / Tag #1") }
    var appetite by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf("") }
    var abnormalities by remember { mutableStateOf("") }
    var production by remember { mutableStateOf("") }
    var respiratory by remember { mutableStateOf("") }
    var behavior by remember { mutableStateOf("") }
    var otherSymptoms by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            photoError = null
            if (uri != null) {
                val mime = context.contentResolver.getType(uri)?.lowercase() ?: "image/jpeg"
                if (mime !in setOf("image/jpeg", "image/png", "image/webp")) {
                    photoError = "Unsupported image type ($mime). Use JPEG, PNG, or WebP."
                } else {
                    photoUri = uri
                }
            }
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SafetyNoticeCard(
            text = "Veterinary Safety Rule: AI cannot confirm animal diseases or replace a qualified veterinarian. No medication names or drug dosages are ever prescribed.",
            isWarning = true
        )

        SectionHeader(
            title = "Registered Animals & Herds (${livestockAnimals.size})",
            trailing = {
                OutlinedButton(onClick = { showRegisterForm = !showRegisterForm }) {
                    Text(if (showRegisterForm) "Close" else "+ Register")
                }
            }
        )

        if (showRegisterForm) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isGroup, onClick = { isGroup = false }, label = { Text("Individual Animal") })
                        FilterChip(selected = isGroup, onClick = { isGroup = true }, label = { Text("Flock / Herd Group") })
                    }
                    OutlinedTextField(tagOrName, { tagOrName = it }, label = { Text(if (isGroup) "Herd / Flock Name" else "Animal Tag or Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HealthKnowledgeCatalog.speciesOptions.forEach { sp ->
                            FilterChip(selected = regSpecies == sp, onClick = { regSpecies = sp }, label = { Text(sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(regBreed, { regBreed = it }, label = { Text("Breed") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(regProdCategory, { regProdCategory = it }, label = { Text("Production (Dairy/Layers/Meat)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isGroup) {
                            OutlinedTextField(regHeadCount, { regHeadCount = it }, label = { Text("Head Count") }, modifier = Modifier.weight(1f), singleLine = true)
                        } else {
                            OutlinedTextField(regAge, { regAge = it }, label = { Text("Age") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(regSex, { regSex = it }, label = { Text("Sex") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                    OutlinedTextField(regFeedObs, { regFeedObs = it }, label = { Text("Baseline Feeding Notes") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(regProdObs, { regProdObs = it }, label = { Text("Production Observations") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            onRegisterAnimal(
                                isGroup, tagOrName, regSpecies, regBreed, regAge, regSex,
                                regHeadCount.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                regProdCategory, regFeedObs, regProdObs
                            )
                            tagOrName = ""
                            showRegisterForm = false
                        },
                        enabled = tagOrName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("register_livestock_button")
                    ) { Text("Save Animal / Group") }
                }
            }
        }

        if (livestockAnimals.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                livestockAnimals.forEach { a ->
                    FilterChip(
                        selected = animalLabel == a.tagOrName,
                        onClick = {
                            selectedSpecies = a.species
                            animalLabel = a.tagOrName
                        },
                        label = { Text("${a.tagOrName} (${a.species})") }
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Livestock Health Assessment", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HealthKnowledgeCatalog.speciesOptions.forEach { sp ->
                        FilterChip(selected = selectedSpecies == sp, onClick = { selectedSpecies = sp }, label = { Text(sp) })
                    }
                }
                if (selectedSpecies == "Other Configurable Livestock") {
                    OutlinedTextField(customSpecies, { customSpecies = it }, label = { Text("Specify Species (e.g., Rabbits, Camels, Ducks)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                OutlinedTextField(animalLabel, { animalLabel = it }, label = { Text("Animal ID / Herd Group") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(appetite, { appetite = it }, label = { Text("Appetite & Water Intake Changes") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(activity, { activity = it }, label = { Text("Activity / Mobility Changes (limping, lethargy)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(abnormalities, { abnormalities = it }, label = { Text("Visible Physical Abnormalities (swelling, lesions, discharge)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(production, { production = it }, label = { Text("Milk / Egg / Weight Production Changes") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(respiratory, { respiratory = it }, label = { Text("Respiratory or Digestive Signs (cough, bloat, diarrhea)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(behavior, { behavior = it }, label = { Text("Behavior Changes (isolation, restlessness)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(otherSymptoms, { otherSymptoms = it }, label = { Text("Other Symptoms or Timeline") }, modifier = Modifier.fillMaxWidth())

                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Livestock observation photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.medium)
                    )
                }
                if (photoError != null) {
                    Text(photoError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Attach Optional Observation Photo (Max 8 MB)")
                }

                val hasInput = listOf(appetite, activity, abnormalities, production, respiratory, behavior, otherSymptoms).any { it.isNotBlank() } || photoUri != null
                Button(
                    onClick = {
                        val effectiveSpecies = if (selectedSpecies == "Other Configurable Livestock" && customSpecies.isNotBlank()) customSpecies else selectedSpecies
                        val mime = photoUri?.let { context.contentResolver.getType(it) } ?: "image/jpeg"
                        val b64 = photoUri?.let { uri ->
                            runCatching {
                                context.contentResolver.openInputStream(uri)?.use { s ->
                                    val bytes = s.readBytes()
                                    if (bytes.size <= 5_000_000) Base64.encodeToString(bytes, Base64.NO_WRAP) else null
                                }
                            }.getOrNull()
                        }
                        onAnalyzeLivestock(
                            effectiveSpecies, animalLabel, appetite, activity, abnormalities,
                            production, respiratory, behavior, otherSymptoms, photoUri?.toString(), b64, mime
                        )
                    },
                    enabled = !isAnalyzing && hasInput,
                    modifier = Modifier.fillMaxWidth().testTag("analyze_livestock_button")
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Evaluate Livestock Health Signs")
                }
            }
        }

        if (latestResult != null) {
            val isUrgent = latestResult.urgencyCategory.contains("Urgent", ignoreCase = true)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${latestResult.species} — ${latestResult.animalOrGroupLabel}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TagPill(
                            text = latestResult.urgencyCategory,
                            containerColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            contentColor = if (isUrgent) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(latestResult.vetDisclaimer, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    Text("Possible Educational Explanations:\n" + latestResult.possibleExplanations.joinToString("\n• ", prefix = "• "), style = MaterialTheme.typography.bodySmall)
                    Text("Safe Care & Biosecurity Steps:\n${latestResult.educationalGuidance}", style = MaterialTheme.typography.bodySmall)
                    if (latestResult.followUpQuestions.isNotEmpty()) {
                        Text("Follow-Up Questions:\n" + latestResult.followUpQuestions.joinToString("\n• ", prefix = "• "), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "AgriSmart Livestock Observation (${profile.region})")
                                putExtra(Intent.EXTRA_TEXT, "Species: ${latestResult.species}\nLabel: ${latestResult.animalOrGroupLabel}\nUrgency: ${latestResult.urgencyCategory}\nGuidance: ${latestResult.educationalGuidance}\nDisclaimer: ${latestResult.vetDisclaimer}")
                            }
                            context.startActivity(Intent.createChooser(share, "Share with Veterinarian"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LocalHospital, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Observation Summary with Veterinarian")
                    }
                }
            }
        }
    }
}

@Composable
fun PreventiveCareTabContent(
    careRecords: List<LivestockCareRecordEntity>,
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
    onToggleCompleted: (Long, Boolean) -> Unit,
    onDeleteRecord: (Long) -> Unit
) {
    var recType by remember { mutableStateOf("vaccination") }
    var species by remember { mutableStateOf("Cattle") }
    var animalLabel by remember { mutableStateOf("Main Herd") }
    var title by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("Configurable Local Veterinary Schedule") }
    var vetName by remember { mutableStateOf("") }
    var findings by remember { mutableStateOf("") }
    var recs by remember { mutableStateOf("") }
    var dueDays by remember { mutableStateOf("14") }

    val guide = HealthKnowledgeCatalog.livestockSpeciesGuides.firstOrNull { it.species == species }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Log Vaccination, Veterinary Visit, or Care Reminder", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("vaccination" to "Vaccination", "vet_visit" to "Vet Visit", "routine_check" to "Routine Check", "reminder" to "Reminder").forEach { (k, lbl) ->
                        FilterChip(selected = recType == k, onClick = { recType = k }, label = { Text(lbl) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HealthKnowledgeCatalog.speciesOptions.forEach { sp ->
                        FilterChip(selected = species == sp, onClick = { species = sp }, label = { Text(sp) })
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Vaccine / Check / Visit Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(animalLabel, { animalLabel = it }, label = { Text("Animal or Group") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(source, { source = it }, label = { Text("Schedule Source (Vet / County / Co-op)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(vetName, { vetName = it }, label = { Text("Veterinarian / Provider Name (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(findings, { findings = it }, label = { Text("Findings / Notes") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(recs, { recs = it }, label = { Text("Professional Recommendations") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(dueDays, { dueDays = it }, label = { Text("Next Due / Reminder in Days (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        onAddCareRecord(recType, species, animalLabel, title, source, vetName, findings, recs, dueDays.toIntOrNull())
                        title = ""
                        findings = ""
                        recs = ""
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("save_care_record_button")
                ) { Text("Save Preventive Care Record") }
            }
        }

        if (guide != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${guide.species} — Educational Preventive Checklist (Configurable)", style = MaterialTheme.typography.titleSmall)
                    Text(guide.preventiveChecklist.joinToString("\n• ", prefix = "• "), style = MaterialTheme.typography.bodySmall)
                    Text("Urgent Watch Signs: ${guide.commonUrgentSigns}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        SectionHeader(title = "Scheduled Care & Visit History (${careRecords.size})")
        careRecords.forEach { rec ->
            val dueText = rec.dueDateMillis?.let {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it))
            } ?: "Logged"
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rec.isCompleted, onCheckedChange = { onToggleCompleted(rec.id, it) })
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${rec.title} (${rec.species})", style = MaterialTheme.typography.titleSmall)
                        Text("${rec.recordType.uppercase()} • ${rec.animalOrGroupLabel} • Due: $dueText", style = MaterialTheme.typography.labelSmall)
                        if (rec.findingsOrNotes.isNotBlank()) Text(rec.findingsOrNotes, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteRecord(rec.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete care record")
                    }
                }
            }
        }
    }
}

@Composable
fun HealthHistoryTabContent(
    region: String,
    cropReports: List<DiseaseReportEntity>,
    livestockReports: List<LivestockHealthReportEntity>,
    onUpdateCropReport: (Long, String, String) -> Unit,
    onUpdateLivestockReport: (Long, String, String) -> Unit,
    onRequestExpertReview: (targetType: String, localId: Long, remoteId: String) -> Unit,
    onSubmitFeedback: (targetType: String, localId: Long, helpful: Boolean, reportedFailure: Boolean, notes: String) -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("All") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Crops", "Livestock").forEach { f ->
                FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
            }
        }

        if (filter == "All" || filter == "Crops") {
            cropReports.forEach { r ->
                var noteDraft by remember(r.id) { mutableStateOf(r.followUpNotes) }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${r.cropName} — ${r.possibleIssue}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = if (r.assessmentSource == "expert_reviewed") "Expert Reviewed" else "AI Preliminary")
                        }
                        Text("Status: ${r.status} • Stage: ${r.growthStage}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        if (r.expertReviewNotes.isNotBlank()) {
                            Text("Expert Review Notes: ${r.expertReviewNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        OutlinedTextField(noteDraft, { noteDraft = it }, label = { Text("Follow-up notes") }, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onUpdateCropReport(r.id, if (r.status == "resolved") "under_observation" else "resolved", noteDraft) }) {
                                Text(if (r.status == "resolved") "Reopen" else "Mark Resolved")
                            }
                            OutlinedButton(onClick = { onRequestExpertReview("crop_health_report", r.id, r.remoteId) }) {
                                Text("Request Expert Review")
                            }
                            OutlinedButton(onClick = { onSubmitFeedback("crop_health", r.id, true, false, "Helpful crop assessment") }) {
                                Text("Helpful")
                            }
                            OutlinedButton(onClick = { onSubmitFeedback("crop_health", r.id, false, true, "Assessment inaccurate / unhelpful") }) {
                                Text("Flag Issue")
                            }
                            OutlinedButton(onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Crop Health Report ($region)\nCrop: ${r.cropName}\nIssue: ${r.possibleIssue}\nSymptoms: ${r.visibleSymptoms}\nSteps: ${r.nextSteps}\nStatus: ${r.status}")
                                }
                                context.startActivity(Intent.createChooser(share, "Export Crop Health Report"))
                            }) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export")
                            }
                        }
                    }
                }
            }
        }

        if (filter == "All" || filter == "Livestock") {
            livestockReports.forEach { r ->
                var noteDraft by remember(r.id) { mutableStateOf(r.followUpNotes) }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${r.species}: ${r.animalOrGroupLabel}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TagPill(text = r.urgencyCategory)
                        }
                        Text("Source: ${if (r.assessmentSource == "expert_reviewed") "Expert Reviewed" else "AI Preliminary"} • Status: ${r.status}", style = MaterialTheme.typography.labelSmall)
                        Text(r.educationalGuidance, style = MaterialTheme.typography.bodySmall)
                        if (r.expertReviewNotes.isNotBlank()) {
                            Text("Vet/Expert Notes: ${r.expertReviewNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        OutlinedTextField(noteDraft, { noteDraft = it }, label = { Text("Follow-up notes") }, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onUpdateLivestockReport(r.id, if (r.status == "resolved") "under_observation" else "resolved", noteDraft) }) {
                                Text(if (r.status == "resolved") "Reopen" else "Mark Resolved")
                            }
                            OutlinedButton(onClick = { onRequestExpertReview("livestock_health_report", r.id, r.remoteId) }) {
                                Text("Request Expert Review")
                            }
                            OutlinedButton(onClick = { onSubmitFeedback("livestock_health", r.id, true, false, "Helpful livestock guidance") }) {
                                Text("Helpful")
                            }
                            OutlinedButton(onClick = { onSubmitFeedback("livestock_health", r.id, false, true, "Livestock assessment unhelpful") }) {
                                Text("Flag Issue")
                            }
                        }
                    }
                }
            }
        }

        if (cropReports.isEmpty() && livestockReports.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text("No saved crop or livestock health assessments yet.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
            }
        }
    }
}
