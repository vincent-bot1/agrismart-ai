package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.LivestockCatalog
import com.example.data.catalog.LivestockGuide
import com.example.data.local.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.TagPill

@Composable
fun LivestockScreen(
    language: AppLanguage,
    onBack: (() -> Unit)? = null
) {
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI
    var query by remember { mutableStateOf("") }
    var selectedAnimal by remember { mutableStateOf<LivestockGuide?>(null) }

    if (selectedAnimal != null) {
        BackHandler { selectedAnimal = null }
        LivestockDetailScreen(
            guide = selectedAnimal!!,
            vetNotice = s.vetDisclaimer,
            onBack = { selectedAnimal = null }
        )
        return
    }

    val filtered = remember(query) {
        LivestockCatalog.allLivestock.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.swahiliName.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = s.navLivestock, onBack = onBack)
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
                    painter = painterResource(id = R.drawable.img_livestock_banner),
                    contentDescription = "Dairy cattle on pasture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(MaterialTheme.shapes.large)
                )
            }

            item { SafetyNoticeCard(text = s.vetDisclaimer, isWarning = true) }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text(if (isSw) "Tafuta mifugo (mfano Ng'ombe, Kuku, Samaki)..." else "Search 11 livestock species...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("livestock_search_input")
                )
            }

            items(filtered, key = { it.id }) { animal ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedAnimal = animal }
                        .testTag("livestock_card_${animal.id}"),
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
                            Text(
                                text = "${animal.name} (${animal.swahiliName})",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TagPill(text = animal.category)
                        }
                        Text(
                            text = animal.housing,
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
private fun LivestockDetailScreen(
    guide: LivestockGuide,
    vetNotice: String,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            AgriSubTopBar(title = "${guide.name} (${guide.swahiliName})", onBack = onBack)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SafetyNoticeCard(text = vetNotice, isWarning = true) }
            item { GuideSectionCard("Housing", guide.housing) }
            item { GuideSectionCard("Feeding & Nutrition", guide.feedingAndNutrition) }
            item { GuideSectionCard("Hygiene & Biosecurity", guide.hygiene) }
            item { GuideSectionCard("Breeding Education", guide.breedingEducation) }
            item { GuideSectionCard("Growth Management", guide.growthManagement) }
            item {
                GuideSectionCard(
                    "Common Diseases & Warning Signs",
                    guide.commonDiseasesAndSigns.joinToString("\n• ", prefix = "• ")
                )
            }
            item { GuideSectionCard("Preventive Care", guide.preventiveCare) }
            item { GuideSectionCard("Vaccination Education", guide.vaccinationEducation) }
            item { GuideSectionCard("Farm Management", guide.farmManagement) }
            item { GuideSectionCard("Production Records", guide.productionRecords) }
            item { GuideSectionCard("Business Planning", guide.businessPlanning) }
        }
    }
}
