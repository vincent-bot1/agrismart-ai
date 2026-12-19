package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.catalog.FarmAnalyticsEngine
import com.example.data.catalog.FarmManagementCatalog
import com.example.data.export.FarmRecordExporter
import com.example.data.local.AppLanguage
import com.example.data.local.CropHarvestEntity
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmAssetEntity
import com.example.data.local.FarmPlotEntity
import com.example.i18n.AppStringsExtended
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HarvestsAndAssetsTab(
    farmNames: List<String>,
    plots: List<FarmPlotEntity>,
    harvests: List<CropHarvestEntity>,
    assets: List<FarmAssetEntity>,
    currency: CurrencyOption,
    dateFmt: SimpleDateFormat,
    showHarvestDialog: Boolean,
    showAssetDialog: Boolean,
    onOpenHarvestDialog: () -> Unit,
    onDismissHarvestDialog: () -> Unit,
    onOpenAssetDialog: () -> Unit,
    onDismissAssetDialog: () -> Unit,
    onAddCropHarvest: (CropHarvestEntity) -> Unit,
    onDeleteCropHarvest: (Long) -> Unit,
    onAddFarmAsset: (FarmAssetEntity) -> Unit,
    onLogAssetMaintenance: (FarmAssetEntity, String, Double, String, Int?, String) -> Unit,
    onDeleteFarmAsset: (Long) -> Unit,
    language: AppLanguage = AppLanguage.ENGLISH,
    onListHarvestOnMarketplace: (CropHarvestEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val ext = AppStringsExtended.get(language)
    var forecastCrop by remember { mutableStateOf(harvests.firstOrNull()?.cropName ?: "Maize") }
    var forecastAcres by remember { mutableStateOf("1.0") }
    var serviceTargetAsset by remember { mutableStateOf<FarmAssetEntity?>(null) }

    val forecast = remember(forecastCrop, forecastAcres, harvests) {
        FarmAnalyticsEngine.forecastHarvestRange(
            cropName = forecastCrop,
            areaAcres = forecastAcres.toDoubleOrNull() ?: 1.0,
            historicalHarvests = harvests
        )
    }
    val seasonRows = remember(harvests) {
        harvests.groupBy { it.seasonLabel.ifBlank { "Current Season" } }
            .map { (season, list) ->
                Triple(season, list.sumOf { it.actualYieldKg ?: 0.0 }, list.sumOf { it.postHarvestLossKg })
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Harvest Forecast Card
        item {
            SectionHeader(
                title = "Crop Production & Harvest Tracking",
                subtitle = "Expected vs actual yield, quality grades, post-harvest losses & storage",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val csv = FarmRecordExporter.buildHarvestsCsv(harvests)
                                FarmRecordExporter.writeCsvFile(context, "agrismart_harvests", csv).onSuccess { file ->
                                    FarmRecordExporter.shareFile(context, file, "text/csv", ext.exportCsv)
                                }
                            },
                            modifier = Modifier.testTag("export_harvests_csv_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Export harvests CSV", modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(onClick = onOpenHarvestDialog, modifier = Modifier.testTag("add_harvest_btn")) {
                            Text("+ Harvest")
                        }
                    }
                }
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Harvest Forecast Estimator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = forecastCrop, onValueChange = { forecastCrop = it }, label = { Text("Crop") }, modifier = Modifier.weight(1.3f), singleLine = true)
                        OutlinedTextField(value = forecastAcres, onValueChange = { forecastAcres = it }, label = { Text("Acres") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.7f), singleLine = true)
                    }
                    Text(
                        "Range: ${forecast.baselineLowKg.toInt()} – ${forecast.baselineHighKg.toInt()} kg (Mid: ${forecast.baselineMidKg.toInt()} kg)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(forecast.assumptions, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (seasonRows.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Season-over-Season Production", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        seasonRows.forEach { (season, yieldKg, lossKg) ->
                            Text("• $season: ${yieldKg.toInt()} kg harvested (${lossKg.toInt()} kg post-harvest loss)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        items(harvests, key = { "harv_${it.id}" }) { h ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TagPill(text = h.seasonLabel)
                                TagPill(text = h.qualityGrade)
                            }
                            Text("${h.cropName} (${h.variety}) • ${h.plotName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Actual: ${h.actualYieldKg?.toInt() ?: 0} ${h.yieldUnit} vs Expected: ${h.expectedYieldKg?.toInt() ?: 0} ${h.yieldUnit} • Loss: ${h.postHarvestLossKg.toInt()} kg",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text("Store: ${h.storageLocation} • ${dateFmt.format(Date(h.harvestDateMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteCropHarvest(h.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete harvest", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedButton(
                        onClick = { onListHarvestOnMarketplace(h) },
                        modifier = Modifier.testTag("list_harvest_marketplace_${h.id}")
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(ext.listOnMarketplace)
                    }
                }
            }
        }

        // Equipment & Farm Assets Section
        item {
            SectionHeader(
                title = "Farm Resources & Equipment",
                subtitle = "Tools, machinery, irrigation pumps, storage & service reminders",
                trailing = {
                    OutlinedButton(onClick = onOpenAssetDialog, modifier = Modifier.testTag("add_asset_btn")) {
                        Text("+ Asset")
                    }
                }
            )
        }

        if (assets.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("No farm tools, equipment, or storage facilities registered yet.", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = onOpenAssetDialog) { Text("Register Equipment / Asset") }
                    }
                }
            }
        } else {
            items(assets, key = { "asset_${it.id}" }) { asset ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                TagPill(text = asset.assetCategory)
                                Text(asset.assetName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${asset.assignedFarmName}${if (asset.assignedPlotName.isNotBlank()) " • ${asset.assignedPlotName}" else ""} • Cost: ${currency.code} ${"%,.0f".format(asset.purchaseCostKes * currency.rateFromKes)}", style = MaterialTheme.typography.bodySmall)
                            }
                            TagPill(text = asset.conditionStatus)
                            IconButton(onClick = { onDeleteFarmAsset(asset.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete asset", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                asset.nextMaintenanceMillis?.let { "Next service: ${dateFmt.format(Date(it))}" } ?: "No maintenance scheduled",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = { serviceTargetAsset = asset }, modifier = Modifier.testTag("log_service_btn_${asset.id}")) {
                                Text("Log Service")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHarvestDialog) {
        AddHarvestDialog(
            farmNames = farmNames,
            plots = plots,
            onDismiss = onDismissHarvestDialog,
            onSave = {
                onAddCropHarvest(it)
                onDismissHarvestDialog()
            }
        )
    }

    if (showAssetDialog) {
        AddAssetDialog(
            farmNames = farmNames,
            currency = currency,
            onDismiss = onDismissAssetDialog,
            onSave = {
                onAddFarmAsset(it)
                onDismissAssetDialog()
            }
        )
    }

    serviceTargetAsset?.let { asset ->
        LogMaintenanceDialog(
            asset = asset,
            currency = currency,
            onDismiss = { serviceTargetAsset = null },
            onSave = { serviceType, costKes, by, nextDays, notes ->
                onLogAssetMaintenance(asset, serviceType, costKes, by, nextDays, notes)
                serviceTargetAsset = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddHarvestDialog(
    farmNames: List<String>,
    plots: List<FarmPlotEntity>,
    onDismiss: () -> Unit,
    onSave: (CropHarvestEntity) -> Unit
) {
    var farmName by remember { mutableStateOf(farmNames.firstOrNull().orEmpty().ifBlank { "Main Farm" }) }
    var plotName by remember { mutableStateOf(plots.firstOrNull()?.plotName ?: "Main Plot") }
    var cropName by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("Standard") }
    var season by remember { mutableStateOf("2026 Long Rains") }
    var acresText by remember { mutableStateOf("1.0") }
    var expectedText by remember { mutableStateOf("") }
    var actualText by remember { mutableStateOf("") }
    var lossText by remember { mutableStateOf("0") }
    var grade by remember { mutableStateOf("Grade A") }
    var storage by remember { mutableStateOf("On-farm Dry Store") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Crop Harvest") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    farmNames.forEach { fn -> FilterChip(selected = farmName == fn, onClick = { farmName = fn }, label = { Text(fn) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cropName, onValueChange = { cropName = it }, label = { Text("Crop *") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = variety, onValueChange = { variety = it }, label = { Text("Variety") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = plotName, onValueChange = { plotName = it }, label = { Text("Plot") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = season, onValueChange = { season = it }, label = { Text("Season") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = acresText, onValueChange = { acresText = it }, label = { Text("Acres") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.8f), singleLine = true)
                    OutlinedTextField(value = expectedText, onValueChange = { expectedText = it }, label = { Text("Expected kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = actualText, onValueChange = { actualText = it }, label = { Text("Actual kg *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = lossText, onValueChange = { lossText = it }, label = { Text("Loss kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Grade A", "Grade B", "Processing / Rejects").forEach { g -> FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text(g) }) }
                }
                OutlinedTextField(value = storage, onValueChange = { storage = it }, label = { Text("Storage Location") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val act = actualText.toDoubleOrNull()
                    if (cropName.isNotBlank() && act != null && act >= 0.0) {
                        onSave(
                            CropHarvestEntity(
                                farmName = farmName,
                                plotName = plotName.ifBlank { "Main Plot" },
                                cropName = cropName.trim(),
                                variety = variety.ifBlank { "Standard" },
                                seasonLabel = season.ifBlank { "Current Season" },
                                areaAcres = acresText.toDoubleOrNull() ?: 1.0,
                                expectedYieldKg = expectedText.toDoubleOrNull(),
                                actualYieldKg = act,
                                qualityGrade = grade,
                                postHarvestLossKg = lossText.toDoubleOrNull() ?: 0.0,
                                storageLocation = storage.ifBlank { "On-farm Store" }
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_harvest_btn")
            ) { Text("Save Harvest") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAssetDialog(
    farmNames: List<String>,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (FarmAssetEntity) -> Unit
) {
    var farmName by remember { mutableStateOf(farmNames.firstOrNull().orEmpty().ifBlank { "Main Farm" }) }
    var category by remember { mutableStateOf(FarmManagementCatalog.ASSET_CATEGORIES.first()) }
    var name by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("0") }
    var condition by remember { mutableStateOf("Good") }
    var nextDaysText by remember { mutableStateOf("90") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Farm Asset / Equipment") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    farmNames.forEach { fn -> FilterChip(selected = farmName == fn, onClick = { farmName = fn }, label = { Text(fn) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FarmManagementCatalog.ASSET_CATEGORIES.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Equipment / Facility Name *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("Cost (${currency.code})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = nextDaysText, onValueChange = { nextDaysText = it }, label = { Text("Service in (days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Good", "Needs Service", "Under Repair", "Out of Service").forEach { st -> FilterChip(selected = condition == st, onClick = { condition = st }, label = { Text(st) }) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val costRaw = costText.toDoubleOrNull() ?: 0.0
                        val costKes = costRaw / currency.rateFromKes.coerceAtLeast(0.0001)
                        val days = nextDaysText.toIntOrNull()
                        onSave(
                            FarmAssetEntity(
                                assetName = name.trim(),
                                assetCategory = category,
                                assignedFarmName = farmName,
                                purchaseCostKes = costKes,
                                conditionStatus = condition,
                                nextMaintenanceMillis = days?.takeIf { it > 0 }?.let { System.currentTimeMillis() + it * 86_400_000L }
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_asset_btn")
            ) { Text("Save Asset") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LogMaintenanceDialog(
    asset: FarmAssetEntity,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (String, Double, String, Int?, String) -> Unit
) {
    var serviceType by remember { mutableStateOf("Routine Service") }
    var costText by remember { mutableStateOf("0") }
    var performedBy by remember { mutableStateOf("") }
    var nextDaysText by remember { mutableStateOf("90") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Service: ${asset.assetName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = serviceType, onValueChange = { serviceType = it }, label = { Text("Service Type") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("Service Cost (${currency.code})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = performedBy, onValueChange = { performedBy = it }, label = { Text("Technician / Member") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = nextDaysText, onValueChange = { nextDaysText = it }, label = { Text("Next Service Due (days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val kes = (costText.toDoubleOrNull() ?: 0.0) / currency.rateFromKes.coerceAtLeast(0.0001)
                    onSave(serviceType.ifBlank { "Routine Service" }, kes, performedBy, nextDaysText.toIntOrNull(), notes)
                },
                modifier = Modifier.testTag("save_maintenance_btn")
            ) { Text("Save Service") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
