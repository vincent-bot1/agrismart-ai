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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.data.catalog.CropRecommendation
import com.example.data.catalog.CropRecommenderEngine
import com.example.data.catalog.RecommendationInput
import com.example.data.local.FarmerProfile
import com.example.data.weather.SupportedRegions
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropRecommenderScreen(
    profile: FarmerProfile,
    onSaveRecommendations: (RecommendationInput, List<CropRecommendation>) -> Unit,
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
    var experience by remember(profile.experienceLevel) { mutableStateOf(profile.experienceLevel) }
    var market by remember { mutableStateOf("Wholesale / Co-op") }
    var showAllCrops by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    val isSw = profile.language == com.example.data.local.AppLanguage.SWAHILI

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

    val soilOptions = listOf("Red Volcanic Loam", "Sandy Loam", "Clay", "Black Cotton", "Unknown")
    val waterOptions = listOf("Rainfed Only", "Seasonal Rain + Tank", "Borehole / River", "Drip Irrigation")
    val marketOptions = listOf("Household Food", "Local Market", "Wholesale / Co-op", "Export / Processor")

    Scaffold(
        topBar = { AgriSubTopBar(title = if (isSw) "Mapendekezo ya Mazao" else "Smart Crop Recommender", onBack = onBack) }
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
                        "Msaada wa Maamuzi Pekee: Mapendekezo hulinganisha ufaafu, gharama na hatari kwa mazao yote 20. Mavuno au faida haziwezi kuhakikishiwa."
                    } else {
                        "Decision-Support Only: Recommendations compare suitability, costs, and risks using transparent assumptions across all 20 crops. Yields, profits, and market demand are never guaranteed."
                    },
                    isWarning = true
                )
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (isSw) "Hali ya Shamba Lako" else "Your Farming Conditions",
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
                                    label = { Text(r.name) }
                                )
                            }
                        }

                        OutlinedTextField(
                            locationNote,
                            { locationNote = it },
                            label = { Text(if (isSw) "Mji / Soko la Karibu" else "Town / Nearest Location") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                landAcres, { landAcres = it; formError = null }, label = { Text(if (isSw) "Ukubwa (Ekari)" else "Land (Acres)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                            OutlinedTextField(
                                budgetKes, { budgetKes = it; formError = null }, label = { Text(if (isSw) "Bajeti (KES)" else "Budget (KES)") },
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
                                    val input = RecommendationInput(
                                        country = country.ifBlank { "Kenya" },
                                        county = county.ifBlank { "Nakuru" },
                                        locationNote = locationNote.trim(),
                                        landSizeAcres = parsedAcres,
                                        soilType = soilType,
                                        waterAvailability = waterAvail,
                                        budgetKes = parsedBudget,
                                        preferredCrops = preferredCrops,
                                        experienceLevel = experience,
                                        intendedMarket = market
                                    )
                                    val generated = CropRecommenderEngine.recommend(input, limit = if (showAllCrops) 20 else 6)
                                    results = generated
                                    onSaveRecommendations(input, generated)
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

            item {
                SectionHeader(
                    title = if (isSw) "Ulinganisho wa Mazao (${results.size})" else "Personalized Crop Comparison (${results.size})",
                    subtitle = if (isSw) "Maelezo kamili ya vipengele 13 kwa kila zao" else "Ranked with suitability breakdown and all 13 agronomic details"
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
                RecommendationCard(rec = rec, onOpenAcademy = onOpenAcademy)
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    rec: CropRecommendation,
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

            Text("Suitability Explanation: ${rec.confidenceExplanation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider()
            Text("2. Why Suitable: ${rec.whySuitable}", style = MaterialTheme.typography.bodySmall)
            Text("3. Soil Requirements: ${rec.crop.soilRequirements}", style = MaterialTheme.typography.bodySmall)
            Text("4. Climate Requirements: ${rec.crop.climateConditions}", style = MaterialTheme.typography.bodySmall)
            Text("5. Planting Season: ${rec.plantingSeasonConsiderations}", style = MaterialTheme.typography.bodySmall)
            Text("6. Water Management: ${rec.waterRequirements}", style = MaterialTheme.typography.bodySmall)
            Text("7. Nutrient Management: ${rec.nutrientManagement}", style = MaterialTheme.typography.bodySmall)
            Text("8. Pests & Diseases: ${rec.mainChallenges}", style = MaterialTheme.typography.bodySmall)
            Text("9. Growing Duration: ${rec.crop.maturityDays}", style = MaterialTheme.typography.bodySmall)
            Text("10. Harvesting Guidance: ${rec.harvestingGuidance}", style = MaterialTheme.typography.bodySmall)
            Text("11. Estimated Production Expenses: ${rec.estimatedStartupCostRange}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("12. Market Opportunities: ${rec.crop.marketOpportunities}", style = MaterialTheme.typography.bodySmall)
            Text("13. Important Risks (${rec.riskLevel}): ${rec.crop.commonMistakes.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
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
