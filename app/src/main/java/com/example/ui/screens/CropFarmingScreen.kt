package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.CropCatalog
import com.example.data.catalog.CropGuide
import com.example.data.local.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.TagPill

@Composable
fun CropFarmingScreen(
    language: AppLanguage,
    onBack: (() -> Unit)? = null
) {
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedCrop by remember { mutableStateOf<CropGuide?>(null) }

    if (selectedCrop != null) {
        BackHandler { selectedCrop = null }
        CropDetailScreen(
            crop = selectedCrop!!,
            safetyText = s.safetyDisclaimer,
            onBack = { selectedCrop = null }
        )
        return
    }

    val categories = listOf("All", "Cereal", "Legume", "Vegetable", "Root & Tuber", "Fruit", "Cash Crop")
    val filtered = remember(query, selectedCategory) {
        CropCatalog.allCrops.filter { crop ->
            val catMatch = selectedCategory == "All" || crop.category == selectedCategory
            val qMatch = query.isBlank() ||
                crop.name.contains(query, ignoreCase = true) ||
                crop.swahiliName.contains(query, ignoreCase = true) ||
                crop.category.contains(query, ignoreCase = true)
            catMatch && qMatch
        }
    }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = s.navCrops, onBack = onBack)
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
                Image(
                    painter = painterResource(id = R.drawable.img_crop_banner),
                    contentDescription = "Healthy irrigated crops",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(MaterialTheme.shapes.large)
                )
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text(if (isSw) "Tafuta mazao (mfano Mahindi, Nyanya)..." else "Search 20 crops (e.g. Maize, Tomatoes)...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crop_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { crop ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedCrop = crop }
                        .testTag("crop_card_${crop.id}"),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${crop.name} (${crop.swahiliName})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${crop.category} • ${crop.maturityDays}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            TagPill(text = crop.estimatedCostPerAcreKes.substringBefore(" /"))
                        }
                        Text(
                            text = crop.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CropDetailScreen(
    crop: CropGuide,
    safetyText: String,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            AgriSubTopBar(title = "${crop.name} (${crop.swahiliName})", onBack = onBack)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SafetyNoticeCard(text = safetyText, isWarning = true) }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagPill(text = crop.category)
                    TagPill(text = "Maturity: ${crop.maturityDays}")
                }
            }

            item { GuideSectionCard("Overview", crop.description) }
            item { GuideSectionCard("Suitable Climatic Conditions", crop.climateConditions) }
            item { GuideSectionCard("Soil Requirements", crop.soilRequirements) }
            item { GuideSectionCard("Land Preparation", crop.landPreparation) }
            item { GuideSectionCard("Planting Guide", crop.plantingGuide) }
            item {
                GuideSectionCard(
                    "Growth Stages",
                    crop.growthStages.mapIndexed { i, st -> "${i + 1}. $st" }.joinToString("\n")
                )
            }
            item { GuideSectionCard("Water Management", crop.waterManagement) }
            item { GuideSectionCard("Nutrient Management", crop.nutrientManagement) }
            item {
                GuideSectionCard(
                    "Common Pests & Diseases",
                    crop.commonPestsAndDiseases.joinToString("\n• ", prefix = "• ")
                )
            }
            item { GuideSectionCard("Prevention & Management", crop.preventionAndManagement) }
            item { GuideSectionCard("Harvesting Guidance", crop.harvestingGuidance) }
            item { GuideSectionCard("Storage Guidance", crop.storageGuidance) }
            item { GuideSectionCard("Market Opportunities", crop.marketOpportunities) }
            item {
                GuideSectionCard(
                    "Common Farming Mistakes",
                    crop.commonMistakes.joinToString("\n• ", prefix = "• ")
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Estimated Production Cost (Sample Guide)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(crop.estimatedCostPerAcreKes, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Assumptions: ${crop.costAssumptions}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun GuideSectionCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
