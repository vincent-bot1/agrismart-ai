package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AgronomicRiskEngine
import com.example.data.catalog.CropRecommendation
import com.example.data.catalog.CropRecommenderEngine
import com.example.data.catalog.PlantingCalendarPlan
import com.example.data.catalog.RecommendationInput
import com.example.data.catalog.SmartPlantingCalendarEngine
import com.example.data.local.FarmerProfile
import com.example.data.local.SavedPlantingPlanEntity
import com.example.data.weather.SupportedRegions
import com.example.data.weather.VerifiedWeatherReport
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropRecommenderScreen(
    profile: FarmerProfile,
    weatherReport: VerifiedWeatherReport? = null,
    savedPlantingPlans: List<SavedPlantingPlanEntity> = emptyList(),
    onSaveRecommendations: (RecommendationInput, List<CropRecommendation>) -> Unit,
    onSavePlantingPlan: (PlantingCalendarPlan) -> Unit = {},
    onDeletePlantingPlan: (Long) -> Unit = {},
    onOpenAcademy: () -> Unit,
    onBack: () -> Unit
) {
    var country by remember(profile.country) { mutableStateOf(profile.country) }
    var county by remember(profile.region) { mutableStateOf(profile.region) }
    var locationNote by remember(profile.townLocation) { mutableStateOf(profile.townLocation) }
    var landAcres by remember(profile.farmSizeAcres) { mutableStateOf(profile.farmSizeAcres.toString()) }
    var soilType by remember(profile.soilType) { mutableStateOf(profile.soilType) }
    var waterAvail by remember(profile.waterAvailability) { mutableStateOf(profile.waterAvailability) }
    var budgetKes by remember(profile.farmingBudgetKes) { mutableStateOf(profile.farmingBudgetKes.toInt().toString()) }
    var preferredCrops by remember(profile.cropsCultivated) { mutableStateOf(profile.cropsCultivated.joinToString(", ")) }
    var selectedVariety by remember { mutableStateOf("Standard / Regional Adapted") }
    var experience by remember(profile.experienceLevel) { mutableStateOf(profile.experienceLevel) }
    var market by remember { mutableStateOf("Wholesale / Co-op") }
    var showAllCrops by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    val isSw = profile.language == com.example.data.local.AppLanguage.SWAHILI

    val activeInput = remember(country, county, locationNote, landAcres, soilType, waterAvail, budgetKes, preferredCrops, experience, market) {
        RecommendationInput(
            country = country.ifBlank { profile.country },
            county = county.ifBlank { profile.region },
            locationNote = locationNote.trim(),
            landSizeAcres = landAcres.toDoubleOrNull()?.takeIf { it > 0.0 } ?: profile.farmSizeAcres,
            soilType = soilType,
            waterAvailability = waterAvail,
            budgetKes = budgetKes.toDoubleOrNull()?.takeIf { it > 0.0 } ?: profile.farmingBudgetKes,
            preferredCrops = preferredCrops,
            experienceLevel = experience,
            intendedMarket = market
        )
    }

    var results by remember(profile, showAllCrops) {
        mutableStateOf(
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
                    experienceLevel = profile.experienceLevel,
                    intendedMarket = market
                ),
                limit = if (showAllCrops) 20 else 6
            )
        )
    }

    val focusCropName = results.firstOrNull()?.crop?.name ?: "Maize"
    val plantingPlan = remember(focusCropName, selectedVariety, activeInput, profile.elevationM, weatherReport) {
        SmartPlantingCalendarEngine.generate(
            cropName = focusCropName,
            variety = selectedVariety,
            country = activeInput.country,
            region = activeInput.county,
            elevationM = profile.elevationM,
            soilType = activeInput.soilType,
            waterAvailability = activeInput.waterAvailability,
            weatherReport = weatherReport
        )
    }
    val riskReport = remember(focusCropName, activeInput, profile.farmingSystem, weatherReport) {
        AgronomicRiskEngine.evaluate(
            cropName = focusCropName,
            country = activeInput.country,
            region = activeInput.county,
            soilType = activeInput.soilType,
            waterAvailability = activeInput.waterAvailability,
            farmingSystem = profile.farmingSystem,
            budgetKes = activeInput.budgetKes,
            landSizeAcres = activeInput.landSizeAcres,
            experienceLevel = activeInput.experienceLevel,
            weatherReport = weatherReport
        )
    }

    val soilOptions = listOf("Red Volcanic Loam", "Sandy Loam", "Clay", "Black Cotton", "Unknown")
    val waterOptions = listOf("Rainfed Only", "Seasonal Rain + Tank", "Borehole / River", "Drip Irrigation")
    val marketOptions = listOf("Household Food", "Local Market", "Wholesale / Co-op", "Export / Processor")

    Scaffold(
        topBar = { AgriSubTopBar(title = if (isSw) "Mapendekezo ya Mazao" else "Crop Intelligence & Planting", onBack = onBack) }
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
                        "Msaada wa Maamuzi Pekee: Mapendekezo hulinganisha ufaafu, kalenda ya upanzi na hatari za kilimo. Mavuno au faida haziwezi kuhakikishiwa."
                    } else {
                        "Educational Decision-Support Only: Suitability scores, planting calendars, and 5-axis risk reports combine agronomic heuristics with available weather. Yields, profits, and market prices are never guaranteed."
                    },
                    isWarning = true
                )
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (isSw) "Hali ya Shamba Lako" else "Your Global Farming Conditions",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(country, { country = it }, label = { Text(if (isSw) "Nchi" else "Country") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(county, { county = it }, label = { Text(if (isSw) "Kaunti / Eneo" else "County / Region") }, modifier = Modifier.weight(1f), singleLine = true)
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SupportedRegions.list.forEach { r ->
                                FilterChip(
                                    selected = county.equals(r.name, ignoreCase = true),
                                    onClick = { county = r.name; country = r.country },
                                    label = { Text("${r.name}, ${r.country}") }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                locationNote,
                                { locationNote = it },
                                label = { Text(if (isSw) "Mji / Soko" else "Town / Nearest Hub") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                selectedVariety,
                                { selectedVariety = it },
                                label = { Text("Target Variety") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                landAcres, { landAcres = it; formError = null }, label = { Text(if (isSw) "Ukubwa (Ekari)" else "Land (Acres)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                            OutlinedTextField(
                                budgetKes, { budgetKes = it; formError = null }, label = { Text(if (isSw) "Bajeti (KES)" else "Budget (KES eqv)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                        }

                        Text(if (isSw) "Aina ya Udongo" else "Soil Type", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            soilOptions.forEach { s ->
                                FilterChip(selected = soilType == s, onClick = { soilType = s }, label = { Text(s) })
                            }
                        }

                        Text(if (isSw) "Upatikanaji wa Maji" else "Water Availability", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            waterOptions.forEach { w ->
                                FilterChip(selected = waterAvail == w, onClick = { waterAvail = w }, label = { Text(w) })
                            }
                        }

                        Text(if (isSw) "Uzoefu & Ufikiaji wa Soko" else "Experience & Market Access", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Beginner", "Intermediate", "Commercial").forEach { exp ->
                                FilterChip(selected = experience == exp, onClick = { experience = exp }, label = { Text(exp) })
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            marketOptions.forEach { m ->
                                FilterChip(selected = market == m, onClick = { market = m }, label = { Text(m) })
                            }
                        }

                        OutlinedTextField(
                            preferredCrops,
                            { preferredCrops = it },
                            label = { Text(if (isSw) "Mazao Unayopendelea" else "Preferred Crops (e.g. Beans, Onions, Tomatoes)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        if (formError != null) {
                            Text(formError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = {
                                val parsedAcres = landAcres.toDoubleOrNull()
                                val parsedBudget = budgetKes.toDoubleOrNull()
                                if (parsedAcres == null || parsedAcres <= 0) {
                                    formError = if (isSw) "Weka ukubwa halali wa shamba (> 0 ekari)." else "Enter a valid farm size greater than 0 acres."
                                } else if (parsedBudget == null || parsedBudget <= 0) {
                                    formError = if (isSw) "Weka bajeti halali (> 0)." else "Enter a valid capital budget greater than 0."
                                } else {
                                    formError = null
                                    val generated = CropRecommenderEngine.recommend(activeInput, limit = if (showAllCrops) 20 else 6)
                                    results = generated
                                    onSaveRecommendations(activeInput, generated)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_recommender_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSw) "Chambua & Hifadhi Mapendekezo" else "Analyze & Save Recommendations")
                        }
                    }
                }
            }

            // Smart Planting Calendar Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Smart Planting Calendar: ${plantingPlan.cropName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            TagPill(text = "${plantingPlan.country}")
                        }
                        Text("Primary Window: ${plantingPlan.primaryWindow}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Alternative Window: ${plantingPlan.alternativeWindow}", style = MaterialTheme.typography.bodySmall)
                        Text("Land Prep: ${plantingPlan.landPrepGuidance}", style = MaterialTheme.typography.bodySmall)
                        Text("Seed Prep: ${plantingPlan.seedPrepGuidance}", style = MaterialTheme.typography.bodySmall)
                        Text("Water Management: ${plantingPlan.waterManagementGuidance}", style = MaterialTheme.typography.bodySmall)
                        Text("Seasonal Notes: ${plantingPlan.seasonalNotes}", style = MaterialTheme.typography.bodySmall)
                        Text("Risks & Uncertainty: ${plantingPlan.risksAndUncertainties}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        Text("Explanation: ${plantingPlan.explanation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = { onSavePlantingPlan(plantingPlan) },
                            modifier = Modifier.fillMaxWidth().testTag("save_planting_plan_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Planting Calendar Plan")
                        }
                    }
                }
            }

            if (savedPlantingPlans.isNotEmpty()) {
                item {
                    SectionHeader(title = "Saved Planting Plans (${savedPlantingPlans.size})")
                }
                items(savedPlantingPlans.take(4), key = { "plan_${it.id}" }) { saved ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${saved.cropName} (${saved.variety}) — ${saved.region}, ${saved.country}", style = MaterialTheme.typography.titleSmall)
                                Text(saved.primaryWindow, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onDeletePlantingPlan(saved.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete planting plan")
                            }
                        }
                    }
                }
            }

            // 5-Axis Agricultural Risk Analysis Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI 5-Axis Risk Analysis (${riskReport.cropName})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            TagPill(text = "${riskReport.riskCategory} (${riskReport.overallScore}/100)")
                        }
                        riskReport.axes.forEach { axis ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${axis.axisName} (${axis.level})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${axis.score}/100", style = MaterialTheme.typography.labelMedium)
                                }
                                LinearProgressIndicator(
                                    progress = { axis.score / 100f },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(MaterialTheme.shapes.small)
                                )
                                Text(axis.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()
                        Text("Evidence: ${riskReport.evidence.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall)
                        Text("Consequences: ${riskReport.consequences.joinToString(" ")}", style = MaterialTheme.typography.bodySmall)
                        Text("Mitigation Steps:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        riskReport.mitigationSteps.forEach { step ->
                            Text("• $step", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Uncertainty Disclosure: ${riskReport.uncertaintyNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                SectionHeader(
                    title = if (isSw) "Ulinganisho wa Mazao (${results.size})" else "Crop Suitability & Climate Comparison (${results.size})",
                    subtitle = if (isSw) "Maelezo kamili ya vipengele 13 na vikwazo vya udongo" else "Ranked with suitability breakdown, soil improvements, alternatives & missing-data disclosure"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showAllCrops,
                        onClick = { showAllCrops = false },
                        label = { Text(if (isSw) "Bora 6" else "Top 6 Matches") }
                    )
                    FilterChip(
                        selected = showAllCrops,
                        onClick = { showAllCrops = true },
                        label = { Text(if (isSw) "Mazao Yote 20" else "All 20 Crops") }
                    )
                }
            }

            items(results, key = { it.crop.id }) { rec ->
                val detail = remember(rec, activeInput, profile.elevationM, weatherReport) {
                    AgronomicRiskEngine.evaluateSuitability(rec, activeInput, profile.elevationM, weatherReport)
                }
                RecommendationCard(
                    rec = rec,
                    detail = detail,
                    onOpenAcademy = onOpenAcademy
                )
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    rec: CropRecommendation,
    detail: com.example.data.catalog.CropSuitabilityDetail,
    onOpenAcademy: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "1. ${rec.crop.name} (${rec.crop.swahiliName})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TagPill(text = "Fit ${rec.suitabilityScore}%")
            }
            LinearProgressIndicator(
                progress = { rec.suitabilityScore / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Text("Score Breakdown: ${rec.scoreBreakdown}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TagPill(text = "Water: ${rec.waterIntensity}", containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                TagPill(text = "Capital: ${rec.capitalIntensity}", containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                TagPill(text = rec.crop.maturityDays, containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
            }

            Text("Environmental Fit: ${detail.environmentalFit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider()
            Text("2. Why Suitable: ${rec.whySuitable}", style = MaterialTheme.typography.bodySmall)
            Text("3. Soil Requirements & Limitations: ${rec.crop.soilRequirements} — ${detail.soilLimitations}", style = MaterialTheme.typography.bodySmall)
            Text("4. Climate Requirements & Risks: ${rec.crop.climateConditions} — ${detail.climateRisks}", style = MaterialTheme.typography.bodySmall)
            Text("5. Planting Season: ${rec.plantingSeasonConsiderations}", style = MaterialTheme.typography.bodySmall)
            Text("6. Water Management: ${detail.waterRequirements}", style = MaterialTheme.typography.bodySmall)
            Text("7. Recommended Improvements: ${detail.recommendedImprovements}", style = MaterialTheme.typography.bodySmall)
            Text("8. Pests & Diseases: ${rec.mainChallenges}", style = MaterialTheme.typography.bodySmall)
            Text("9. Growing Duration: ${rec.crop.maturityDays}", style = MaterialTheme.typography.bodySmall)
            Text("10. Harvesting Guidance: ${rec.harvestingGuidance}", style = MaterialTheme.typography.bodySmall)
            Text("11. Estimated Production Expenses: ${rec.estimatedStartupCostRange}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("12. Market Opportunities: ${rec.crop.marketOpportunities}", style = MaterialTheme.typography.bodySmall)
            Text("13. Alternative Crops: ${detail.alternativeCrops.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
            Text("Missing-Data Disclosure: ${detail.missingDataDisclosure}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            Text(detail.educationalDisclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Related Academy Lesson: ${rec.relatedLessonTitle} (Tap to open)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { onOpenAcademy() }
                    .padding(top = 4.dp)
            )
        }
    }
}
