package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.catalog.LandUnit
import com.example.data.local.AppLanguage
import com.example.data.local.FarmLocationEntity
import com.example.data.local.FarmPlotEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.IrrigationLogEntity
import com.example.data.local.SoilTestEntity
import com.example.data.weather.WeatherUiState
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SOIL_TYPE_LIST = listOf("Red Volcanic Loam", "Sandy Loam", "Clay", "Black Cotton", "Alluvial Silt")
private val FIELD_STATUS_LIST = listOf("Active", "Fallow", "Preparation", "Harvested")
private val NPK_LEVELS = listOf("Not tested", "Low", "Medium", "Adequate", "High")

internal fun cropFamilyFor(name: String): String {
    val n = name.trim().lowercase()
    return when {
        n.isBlank() -> ""
        listOf("tomato", "potato", "capsicum", "pepper", "eggplant", "nyanya", "viazi").any { it in n } -> "Solanaceae"
        listOf("maize", "wheat", "rice", "sorghum", "millet", "mahindi", "ngano").any { it in n } -> "Poaceae"
        listOf("bean", "groundnut", "pea", "soy", "cowpea", "maharagwe", "njugu").any { it in n } -> "Fabaceae"
        listOf("cabbage", "kale", "sukuma", "broccoli", "cauliflower").any { it in n } -> "Brassicaceae"
        listOf("watermelon", "pumpkin", "cucumber", "squash", "melon", "tikiti").any { it in n } -> "Cucurbitaceae"
        listOf("onion", "garlic", "leek", "vitunguu").any { it in n } -> "Alliaceae"
        listOf("carrot", "celery", "coriander").any { it in n } -> "Apiaceae"
        listOf("pixie", "orange", "lemon", "citrus", "lime", "chenza").any { it in n } -> "Rutaceae"
        else -> ""
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FarmPlotsSoilScreen(
    profile: FarmerProfile,
    farmLocations: List<FarmLocationEntity>,
    plots: List<FarmPlotEntity>,
    irrigationLogs: List<IrrigationLogEntity>,
    soilTests: List<SoilTestEntity>,
    weatherState: WeatherUiState,
    onAddPlot: (FarmPlotEntity) -> Unit,
    onUpdatePlot: (FarmPlotEntity) -> Unit,
    onDeletePlot: (Long) -> Unit,
    onAddIrrigationLog: (IrrigationLogEntity) -> Unit,
    onDeleteIrrigationLog: (Long) -> Unit,
    onAddSoilTest: (SoilTestEntity) -> Unit,
    onDeleteSoilTest: (Long) -> Unit,
    onBack: () -> Unit
) {
    val s = AppStrings.get(profile.language)
    val isSw = profile.language == AppLanguage.SWAHILI
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPlotDialog by remember { mutableStateOf(false) }
    var editingPlot by remember { mutableStateOf<FarmPlotEntity?>(null) }
    var showSoilDialog by remember { mutableStateOf(false) }
    var showIrrigationDialog by remember { mutableStateOf(false) }
    var displayUnit by remember { mutableStateOf(LandUnit.ACRES) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val farmNames = remember(farmLocations, profile) {
        (farmLocations.map { it.farmName } + profile.farmName).filter { it.isNotBlank() }.distinct()
    }

    Scaffold(
        topBar = { AgriSubTopBar(title = s.navPlotsIrrigation, onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> { editingPlot = null; showPlotDialog = true }
                        1 -> showIrrigationDialog = true
                        else -> showSoilDialog = true
                    }
                },
                modifier = Modifier.testTag("plots_soil_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add field, irrigation, or soil record")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (isSw) "Vitalu (${plots.size})" else "Plots (${plots.size})", maxLines = 1) },
                    modifier = Modifier.testTag("tab_plots_rotation")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (isSw) "Umwagiliaji (${irrigationLogs.size})" else "Irrigation (${irrigationLogs.size})", maxLines = 1) },
                    modifier = Modifier.testTag("tab_irrigation")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(if (isSw) "Udongo (${soilTests.size})" else "Soil (${soilTests.size})", maxLines = 1) },
                    modifier = Modifier.testTag("tab_soil_fertility")
                )
            }

            when (selectedTab) {
                0 -> PlotsAndRotationTab(
                    profile = profile,
                    plots = plots,
                    displayUnit = displayUnit,
                    onUnitChange = { displayUnit = it },
                    onEditPlot = { editingPlot = it; showPlotDialog = true },
                    onDeletePlot = onDeletePlot,
                    onOpenAddPlot = { editingPlot = null; showPlotDialog = true }
                )
                1 -> IrrigationSection(
                    profile = profile,
                    farmNames = farmNames,
                    plots = plots,
                    irrigationLogs = irrigationLogs,
                    weatherState = weatherState,
                    showAddDialog = showIrrigationDialog,
                    onDismissAddDialog = { showIrrigationDialog = false },
                    onOpenAddDialog = { showIrrigationDialog = true },
                    onAddIrrigationLog = onAddIrrigationLog,
                    onDeleteIrrigationLog = onDeleteIrrigationLog
                )
                2 -> SoilFertilityTab(
                    soilTests = soilTests,
                    dateFmt = dateFmt,
                    onOpenAddSoil = { showSoilDialog = true },
                    onDeleteSoil = onDeleteSoilTest
                )
            }
        }
    }

    if (showPlotDialog) {
        PlotEditorDialog(
            farmNames = farmNames,
            existing = editingPlot,
            defaultSoil = profile.soilType,
            onDismiss = { showPlotDialog = false },
            onSave = { plot ->
                if (editingPlot == null) onAddPlot(plot) else onUpdatePlot(plot)
                showPlotDialog = false
            }
        )
    }

    if (showSoilDialog) {
        SoilTestDialog(
            farmNames = farmNames,
            plots = plots,
            defaultSoil = profile.soilType,
            onDismiss = { showSoilDialog = false },
            onSave = {
                onAddSoilTest(it)
                showSoilDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlotsAndRotationTab(
    profile: FarmerProfile,
    plots: List<FarmPlotEntity>,
    displayUnit: LandUnit,
    onUnitChange: (LandUnit) -> Unit,
    onEditPlot: (FarmPlotEntity) -> Unit,
    onDeletePlot: (Long) -> Unit,
    onOpenAddPlot: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Field & Plot Layout",
                subtitle = "Subdivide farms, track crop sequences, and plan family rotations"
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LandUnit.entries.forEach { u ->
                    FilterChip(
                        selected = displayUnit == u,
                        onClick = { onUnitChange(u) },
                        label = { Text(u.label) }
                    )
                }
            }
        }

        if (plots.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("No plots registered yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Create field blocks (e.g., Block A, Terrace North) to track area, soil, irrigation method, and multi-season rotation history.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(onClick = onOpenAddPlot, modifier = Modifier.testTag("empty_add_plot_btn")) {
                            Text("Register First Plot")
                        }
                    }
                }
            }
        } else {
            item {
                Text("Visual Plot Grid", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(plots.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { plot ->
                        val convertedArea = displayUnit.fromAcres(plot.sizeAcres)
                        val borderCol = when (plot.fieldStatus) {
                            "Active" -> MaterialTheme.colorScheme.primary
                            "Fallow" -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.outline
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.5.dp, borderCol.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    TagPill(text = plot.plotCode)
                                    TagPill(text = plot.fieldStatus)
                                }
                                Text(plot.plotName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${"%.2f".format(convertedArea)} ${displayUnit.shortCode} • ${plot.soilType}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Crop: ${plot.currentCrop.ifBlank { "Fallow / Open" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (plot.previousCrop.isNotBlank()) {
                                    Text("Previous: ${plot.previousCrop}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val ext = AppStringsExtended.get(profile.language)
                                    val curFam = cropFamilyFor(plot.currentCrop)
                                    val prevFam = cropFamilyFor(plot.previousCrop)
                                    if (curFam.isNotBlank() && prevFam.isNotBlank()) {
                                        if (curFam == prevFam) {
                                            TagPill(
                                                text = "${ext.rotationWarningTitle}: $curFam",
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.testTag("plot_rotation_warning_${plot.id}")
                                            )
                                        } else {
                                            TagPill(
                                                text = "${ext.rotationGoodLabel}: $prevFam → $curFam",
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    IconButton(onClick = { onEditPlot(plot) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit plot ${plot.plotName}")
                                    }
                                    IconButton(onClick = { onDeletePlot(plot.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete plot ${plot.plotName}", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            item {
                SectionHeader(
                    title = "Crop Rotation History & Educational Guidance",
                    subtitle = "Family-based rotation principles tailored to ${profile.region}, ${profile.country}"
                )
            }
            items(plots, key = { "rot_${it.id}" }) { plot ->
                val advice = remember(plot) {
                    FarmManagementCatalog.suggestCropRotation(
                        currentCrop = plot.currentCrop.ifBlank { "Maize" },
                        previousCrop = plot.previousCrop,
                        soilType = plot.soilType,
                        climateOrWater = plot.irrigationMethod,
                        regionCountry = "${profile.region}, ${profile.country}"
                    )
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${plot.plotName} (${plot.farmName})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TagPill(text = advice.currentFamily)
                        }
                        if (plot.rotationHistory.isNotBlank()) {
                            Text("Recorded sequence: ${plot.rotationHistory}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Next season options: ${advice.recommendedNextCrops.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Text(advice.rationale, style = MaterialTheme.typography.bodySmall)
                        Text(advice.regionalCaveat, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SoilFertilityTab(
    soilTests: List<SoilTestEntity>,
    dateFmt: SimpleDateFormat,
    onOpenAddSoil: () -> Unit,
    onDeleteSoil: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Soil & Fertility Management",
                subtitle = "Log lab reports & field observations over time"
            )
            SafetyNoticeCard(
                text = "AgriSmart AI never fabricates soil lab readings, never equates AI observations to certified lab testing, and never outputs fertilizer or chemical dosage rates.",
                isWarning = true
            )
        }

        if (soilTests.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("No soil records logged yet", style = MaterialTheme.typography.titleMedium)
                        Text("Record soil type, pH, organic matter %, N-P-K test status, and organic conservation practices.", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = onOpenAddSoil, modifier = Modifier.testTag("empty_add_soil_btn")) {
                            Text("Record Soil Observation / Test")
                        }
                    }
                }
            }
        } else {
            val measuredPh = soilTests.mapNotNull { it.phValue }
            val measuredOm = soilTests.mapNotNull { it.organicMatterPct }
            if (measuredPh.isNotEmpty() || measuredOm.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Soil History Trend Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (measuredPh.isNotEmpty()) {
                                Text("Latest pH: ${"%.1f".format(measuredPh.first())} (Across ${measuredPh.size} record(s), avg ${"%.1f".format(measuredPh.average())})", style = MaterialTheme.typography.bodySmall)
                            }
                            if (measuredOm.isNotEmpty()) {
                                Text("Latest Organic Matter: ${"%.1f".format(measuredOm.first())}% (Avg ${"%.1f".format(measuredOm.average())}%)", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            items(soilTests, key = { it.id }) { test ->
                val interp = remember(test) {
                    FarmManagementCatalog.interpretSoilRecord(
                        soilType = test.soilType,
                        phValue = test.phValue,
                        organicMatterPct = test.organicMatterPct,
                        labTested = test.labTested,
                        nitrogenLevel = test.nitrogenLevel,
                        phosphorusLevel = test.phosphorusLevel,
                        potassiumLevel = test.potassiumLevel
                    )
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${test.plotName} • ${test.farmName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${dateFmt.format(Date(test.testDateMillis))} • ${test.labOrSourceName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TagPill(text = if (test.labTested) "Lab Report" else "Field Observation")
                            IconButton(onClick = { onDeleteSoil(test.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete soil record", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Text("${interp.phBandLabel} • OM: ${test.organicMatterPct?.let { "${"%.1f".format(it)}%" } ?: "Not measured"}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("N: ${test.nitrogenLevel} | P: ${test.phosphorusLevel} | K: ${test.potassiumLevel}", style = MaterialTheme.typography.bodySmall)
                        Text(interp.summary, style = MaterialTheme.typography.bodySmall)
                        interp.missingDataNote?.let { note ->
                            SafetyNoticeCard(text = note, isWarning = true)
                        }
                        if (test.observations.isNotBlank()) {
                            Text("Farmer notes: ${test.observations}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (test.conservationPractices.isNotBlank()) {
                            Text("Practices: ${test.conservationPractices}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(interp.labTestRecommendation, style = MaterialTheme.typography.labelSmall)
                        Text(interp.safetyDisclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlotEditorDialog(
    farmNames: List<String>,
    existing: FarmPlotEntity?,
    defaultSoil: String,
    onDismiss: () -> Unit,
    onSave: (FarmPlotEntity) -> Unit
) {
    var selectedFarm by remember { mutableStateOf(existing?.farmName ?: farmNames.firstOrNull().orEmpty().ifBlank { "Main Farm" }) }
    var plotName by remember { mutableStateOf(existing?.plotName ?: "") }
    var plotCode by remember { mutableStateOf(existing?.plotCode ?: "PLOT-A") }
    var sizeUnit by remember { mutableStateOf(LandUnit.fromLabel(existing?.sizeUnit)) }
    var sizeText by remember { mutableStateOf((existing?.sizeValue ?: 1.0).toString()) }
    var soilType by remember { mutableStateOf(existing?.soilType ?: defaultSoil) }
    var currentCrop by remember { mutableStateOf(existing?.currentCrop ?: "") }
    var previousCrop by remember { mutableStateOf(existing?.previousCrop ?: "") }
    var rotationHistory by remember { mutableStateOf(existing?.rotationHistory ?: "") }
    var irrigationMethod by remember { mutableStateOf(existing?.irrigationMethod ?: "Rainfed") }
    var fieldStatus by remember { mutableStateOf(existing?.fieldStatus ?: "Active") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Register Field / Plot" else "Edit Plot") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Farm", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    farmNames.forEach { fn ->
                        FilterChip(selected = selectedFarm == fn, onClick = { selectedFarm = fn }, label = { Text(fn) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = plotName, onValueChange = { plotName = it }, label = { Text("Plot Name *") }, modifier = Modifier.weight(1.4f), singleLine = true)
                    OutlinedTextField(value = plotCode, onValueChange = { plotCode = it }, label = { Text("Code") }, modifier = Modifier.weight(0.8f), singleLine = true)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LandUnit.entries.forEach { u ->
                        FilterChip(selected = sizeUnit == u, onClick = { sizeUnit = u }, label = { Text(u.shortCode) })
                    }
                }
                OutlinedTextField(
                    value = sizeText,
                    onValueChange = { sizeText = it },
                    label = { Text("Plot Size (${sizeUnit.label})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(value = currentCrop, onValueChange = { currentCrop = it }, label = { Text("Current Crop (or leave blank)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = previousCrop, onValueChange = { previousCrop = it }, label = { Text("Previous Season Crop") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = rotationHistory, onValueChange = { rotationHistory = it }, label = { Text("Rotation History (comma-separated)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("Soil & Irrigation", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SOIL_TYPE_LIST.forEach { st -> FilterChip(selected = soilType == st, onClick = { soilType = st }, label = { Text(st) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FarmManagementCatalog.IRRIGATION_METHODS.forEach { im -> FilterChip(selected = irrigationMethod == im, onClick = { irrigationMethod = im }, label = { Text(im) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FIELD_STATUS_LIST.forEach { fs -> FilterChip(selected = fieldStatus == fs, onClick = { fieldStatus = fs }, label = { Text(fs) }) }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Plot Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = sizeText.toDoubleOrNull()
                    if (plotName.isBlank() || v == null || v <= 0.0) {
                        err = "Enter a plot name and positive size."
                    } else {
                        val acres = sizeUnit.toAcres(v)
                        onSave(
                            (existing ?: FarmPlotEntity(plotName = plotName.trim())).copy(
                                farmName = selectedFarm,
                                plotName = plotName.trim(),
                                plotCode = plotCode.trim().ifBlank { "PLOT" },
                                sizeValue = v,
                                sizeUnit = sizeUnit.label,
                                sizeAcres = acres,
                                soilType = soilType,
                                currentCrop = currentCrop.trim(),
                                previousCrop = previousCrop.trim(),
                                rotationHistory = rotationHistory.trim(),
                                irrigationMethod = irrigationMethod,
                                fieldStatus = fieldStatus,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_plot_btn")
            ) { Text("Save Plot") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoilTestDialog(
    farmNames: List<String>,
    plots: List<FarmPlotEntity>,
    defaultSoil: String,
    onDismiss: () -> Unit,
    onSave: (SoilTestEntity) -> Unit
) {
    var farmName by remember { mutableStateOf(farmNames.firstOrNull().orEmpty().ifBlank { "Main Farm" }) }
    var plotName by remember { mutableStateOf(plots.firstOrNull()?.plotName ?: "Main Plot") }
    var soilType by remember { mutableStateOf(defaultSoil) }
    var phText by remember { mutableStateOf("") }
    var omText by remember { mutableStateOf("") }
    var nLevel by remember { mutableStateOf("Not tested") }
    var pLevel by remember { mutableStateOf("Not tested") }
    var kLevel by remember { mutableStateOf("Not tested") }
    var labTested by remember { mutableStateOf(false) }
    var labSource by remember { mutableStateOf("Farmer Field Observation") }
    var observations by remember { mutableStateOf("") }
    var practices by remember { mutableStateOf("Compost / Organic mulch") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Soil & Fertility Record") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    farmNames.forEach { fn -> FilterChip(selected = farmName == fn, onClick = { farmName = fn }, label = { Text(fn) }) }
                }
                OutlinedTextField(value = plotName, onValueChange = { plotName = it }, label = { Text("Plot Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SOIL_TYPE_LIST.forEach { st -> FilterChip(selected = soilType == st, onClick = { soilType = st }, label = { Text(st) }) }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Certified Lab Tested?", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = labTested, onCheckedChange = {
                        labTested = it
                        labSource = if (it) "Accredited Soil Lab" else "Farmer Field Observation"
                    })
                }
                OutlinedTextField(value = labSource, onValueChange = { labSource = it }, label = { Text("Lab or Observation Source") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phText, onValueChange = { phText = it }, label = { Text("pH (optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = omText, onValueChange = { omText = it }, label = { Text("OM % (optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                Text("Nitrogen (N)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NPK_LEVELS.forEach { lvl -> FilterChip(selected = nLevel == lvl, onClick = { nLevel = lvl }, label = { Text(lvl) }) }
                }
                Text("Phosphorus (P)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NPK_LEVELS.forEach { lvl -> FilterChip(selected = pLevel == lvl, onClick = { pLevel = lvl }, label = { Text(lvl) }) }
                }
                Text("Potassium (K)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NPK_LEVELS.forEach { lvl -> FilterChip(selected = kLevel == lvl, onClick = { kLevel = lvl }, label = { Text(lvl) }) }
                }
                OutlinedTextField(value = observations, onValueChange = { observations = it }, label = { Text("Field Observations (drainage, texture, crusting)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = practices, onValueChange = { practices = it }, label = { Text("Conservation / Organic Practices") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        SoilTestEntity(
                            farmName = farmName,
                            plotName = plotName.ifBlank { "Main Plot" },
                            soilType = soilType,
                            phValue = phText.toDoubleOrNull()?.takeIf { it in 2.5..10.5 },
                            organicMatterPct = omText.toDoubleOrNull()?.takeIf { it in 0.0..40.0 },
                            nitrogenLevel = nLevel,
                            phosphorusLevel = pLevel,
                            potassiumLevel = kLevel,
                            labTested = labTested,
                            labOrSourceName = labSource.ifBlank { "Farmer Field Observation" },
                            observations = observations.trim(),
                            conservationPractices = practices.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_soil_btn")
            ) { Text("Save Soil Record") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
