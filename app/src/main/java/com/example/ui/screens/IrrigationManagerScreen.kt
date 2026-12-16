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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.catalog.FarmManagementCatalog
import com.example.data.local.FarmPlotEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.IrrigationLogEntity
import com.example.data.weather.WeatherUiState
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WATER_SOURCES = listOf("Rainwater Tank", "Borehole", "River / Stream", "Community Canal", "Dam / Pond")
private val GROWTH_STAGES = listOf("Seedling", "Vegetative", "Flowering / Podding", "Fruiting / Bulking", "Maturity")
private val MOISTURE_OBS = listOf("Dry / Dusty", "Slightly Moist", "Moist (Hand-ball holds)", "Wet / Waterlogged")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IrrigationSection(
    profile: FarmerProfile,
    farmNames: List<String>,
    plots: List<FarmPlotEntity>,
    irrigationLogs: List<IrrigationLogEntity>,
    weatherState: WeatherUiState,
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    onOpenAddDialog: () -> Unit,
    onAddIrrigationLog: (IrrigationLogEntity) -> Unit,
    onDeleteIrrigationLog: (Long) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val verifiedWeather = (weatherState as? WeatherUiState.Verified)?.report
    val forecast7dMm = verifiedWeather?.weeklyForecast?.sumOf { it.rainfallMm }

    var calcCrop by remember { mutableStateOf(plots.firstOrNull()?.currentCrop?.ifBlank { "Tomatoes" } ?: "Tomatoes") }
    var calcStage by remember { mutableStateOf("Flowering / Podding") }
    var calcSoil by remember { mutableStateOf(plots.firstOrNull()?.soilType ?: profile.soilType) }
    var calcAcres by remember { mutableStateOf((plots.firstOrNull()?.sizeAcres ?: 1.0).toString()) }
    var calcMethod by remember { mutableStateOf("Drip") }
    var calcRainMm by remember { mutableStateOf("5") }
    var calcMoisture by remember { mutableStateOf("Slightly Moist") }

    val estimate = remember(calcCrop, calcStage, calcSoil, calcAcres, calcMethod, calcRainMm, forecast7dMm, calcMoisture) {
        FarmManagementCatalog.estimateIrrigationNeed(
            cropName = calcCrop,
            growthStage = calcStage,
            soilType = calcSoil,
            plotSizeAcres = calcAcres.toDoubleOrNull() ?: 1.0,
            irrigationMethod = calcMethod,
            recentRainfallMm = calcRainMm.toDoubleOrNull() ?: 0.0,
            forecastRain7dMm = forecast7dMm,
            farmerMoistureObservation = calcMoisture
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Smart Irrigation Planning",
                subtitle = "Weather-aware water calculator & irrigation cycle records"
            )
            SafetyNoticeCard(
                text = "Water volume figures below are formula-based planning estimates using your entered observations and verified weather forecasts—they are NOT connected live soil moisture sensor readings.",
                isWarning = false
            )
        }

        // Interactive Weather-Aware Water Calculator
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Water-Use & Schedule Calculator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TagPill(text = "Formula Estimate")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = calcCrop,
                            onValueChange = { calcCrop = it },
                            label = { Text("Crop") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = calcAcres,
                            onValueChange = { calcAcres = it },
                            label = { Text("Acres") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.6f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = calcRainMm,
                            onValueChange = { calcRainMm = it },
                            label = { Text("Rain mm") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.7f),
                            singleLine = true
                        )
                    }
                    Text("Growth Stage", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GROWTH_STAGES.forEach { st -> FilterChip(selected = calcStage == st, onClick = { calcStage = st }, label = { Text(st) }) }
                    }
                    Text("Irrigation Method & Farmer Soil Feel Check", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Drip", "Sprinkler", "Surface", "Manual").forEach { m -> FilterChip(selected = calcMethod == m, onClick = { calcMethod = m }, label = { Text(m) }) }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MOISTURE_OBS.forEach { mo -> FilterChip(selected = calcMoisture == mo, onClick = { calcMoisture = mo }, label = { Text(mo) }) }
                    }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TagPill(
                                text = estimate.classificationLabel,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (estimate.estimatedLitersPerApplication <= 0.0) {
                                    "Recommended Action: Pause Irrigation (0 L needed now)"
                                } else {
                                    "Estimated Cycle Volume: ${estimate.estimatedLitersPerApplication.toInt()} Liters every ${estimate.estimatedIntervalDays} day(s)"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(estimate.assumptionsSummary, style = MaterialTheme.typography.bodySmall)
                            estimate.waterSavingTips.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.labelSmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                Button(onClick = onOpenAddDialog, modifier = Modifier.testTag("log_irrigation_btn")) {
                                    Text("Log Actual Irrigation")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Irrigation Logs & Upcoming Cycles",
                subtitle = "${irrigationLogs.size} logged record(s)"
            )
        }

        if (irrigationLogs.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("No irrigation applications logged yet. Record actual water volume, duration, and soil moisture observations.", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = onOpenAddDialog) { Text("Log First Irrigation") }
                    }
                }
            }
        } else {
            items(irrigationLogs, key = { it.id }) { log ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${log.cropName} • ${log.plotName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${log.farmName} • ${dateFmt.format(Date(log.loggedAtMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TagPill(text = if (log.measurementSource == "estimated") "Formula Estimate" else "Farmer Observation")
                            IconButton(onClick = { onDeleteIrrigationLog(log.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete irrigation log", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Text("${log.irrigationMethod} (${log.waterSource}) • ${log.waterAppliedLiters.toInt()} L over ${log.durationMinutes} min", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Topsoil check: ${log.soilMoistureObservation} • Recent rain: ${log.recentRainfallMm} mm • Water supply: ${log.waterAvailabilityNote}", style = MaterialTheme.typography.bodySmall)
                        log.scheduledNextMillis?.let { next ->
                            Text("Next scheduled cycle: ${dateFmt.format(Date(next))}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddIrrigationDialog(
            farmNames = farmNames,
            plots = plots,
            defaultRain = calcRainMm.toDoubleOrNull() ?: 0.0,
            defaultLiters = estimate.estimatedLitersPerApplication,
            weatherSummary = verifiedWeather?.let { "${it.temperatureC}°C, ${it.conditionLabel}" } ?: "Offline / Farmer Input",
            onDismiss = onDismissAddDialog,
            onSave = {
                onAddIrrigationLog(it)
                onDismissAddDialog()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddIrrigationDialog(
    farmNames: List<String>,
    plots: List<FarmPlotEntity>,
    defaultRain: Double,
    defaultLiters: Double,
    weatherSummary: String,
    onDismiss: () -> Unit,
    onSave: (IrrigationLogEntity) -> Unit
) {
    var farmName by remember { mutableStateOf(farmNames.firstOrNull().orEmpty().ifBlank { "Main Farm" }) }
    var plotName by remember { mutableStateOf(plots.firstOrNull()?.plotName ?: "Main Plot") }
    var cropName by remember { mutableStateOf(plots.firstOrNull()?.currentCrop?.ifBlank { "Tomatoes" } ?: "Tomatoes") }
    var stage by remember { mutableStateOf("Vegetative") }
    var method by remember { mutableStateOf("Drip") }
    var waterSource by remember { mutableStateOf("Rainwater Tank") }
    var litersText by remember { mutableStateOf(defaultLiters.toInt().coerceAtLeast(100).toString()) }
    var durationText by remember { mutableStateOf("45") }
    var rainText by remember { mutableStateOf(defaultRain.toString()) }
    var moistureObs by remember { mutableStateOf("Slightly Moist") }
    var waterNote by remember { mutableStateOf("Adequate") }
    var nextDaysText by remember { mutableStateOf("3") }
    var isEstimated by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Irrigation Cycle") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    farmNames.forEach { fn -> FilterChip(selected = farmName == fn, onClick = { farmName = fn }, label = { Text(fn) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = plotName, onValueChange = { plotName = it }, label = { Text("Plot") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = cropName, onValueChange = { cropName = it }, label = { Text("Crop") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Drip", "Sprinkler", "Surface", "Manual").forEach { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WATER_SOURCES.forEach { ws -> FilterChip(selected = waterSource == ws, onClick = { waterSource = ws }, label = { Text(ws) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = litersText, onValueChange = { litersText = it }, label = { Text("Volume (L)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = durationText, onValueChange = { durationText = it }, label = { Text("Minutes") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rainText, onValueChange = { rainText = it }, label = { Text("Recent Rain (mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = nextDaysText, onValueChange = { nextDaysText = it }, label = { Text("Next Cycle (days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MOISTURE_OBS.forEach { mo -> FilterChip(selected = moistureObs == mo, onClick = { moistureObs = mo }, label = { Text(mo) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = !isEstimated, onClick = { isEstimated = false }, label = { Text("Farmer Observation") })
                    FilterChip(selected = isEstimated, onClick = { isEstimated = true }, label = { Text("Estimated Volume") })
                }
                OutlinedTextField(value = waterNote, onValueChange = { waterNote = it }, label = { Text("Water Supply Status (Adequate / Low / Rationed)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = nextDaysText.toIntOrNull()
                    onSave(
                        IrrigationLogEntity(
                            farmName = farmName,
                            plotName = plotName.ifBlank { "Main Plot" },
                            cropName = cropName.ifBlank { "Mixed Crop" },
                            growthStage = stage,
                            irrigationMethod = method,
                            waterSource = waterSource,
                            waterAppliedLiters = litersText.toDoubleOrNull() ?: 0.0,
                            durationMinutes = durationText.toIntOrNull() ?: 0,
                            recentRainfallMm = rainText.toDoubleOrNull() ?: 0.0,
                            soilMoistureObservation = moistureObs,
                            waterAvailabilityNote = waterNote.ifBlank { "Adequate" },
                            measurementSource = if (isEstimated) "estimated" else "farmer_observation",
                            weatherContext = weatherSummary,
                            scheduledNextMillis = days?.takeIf { it > 0 }?.let { System.currentTimeMillis() + it * 86_400_000L }
                        )
                    )
                },
                modifier = Modifier.testTag("save_irrigation_btn")
            ) { Text("Save Log") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
