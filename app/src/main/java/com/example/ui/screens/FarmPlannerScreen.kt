package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.catalog.FarmManagementCatalog
import com.example.data.catalog.KnowledgeBaseCatalog
import com.example.data.export.FarmRecordExporter
import com.example.data.local.AppLanguage
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmLivestockEntity
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.notifications.FarmReminderNotifier
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.TagPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ACTIVITY_CATEGORIES = listOf(
    "Planting",
    "Irrigation",
    "Fertilizer",
    "Weeding",
    "Scouting",
    "Harvest",
    "Livestock"
)

@Composable
fun FarmPlannerScreen(
    language: AppLanguage,
    crops: List<FarmCropEntity>,
    livestock: List<FarmLivestockEntity> = emptyList(),
    activities: List<FarmActivityEntity>,
    financials: List<FarmFinancialEntity>,
    onAddCrop: (
        crop: String,
        variety: String,
        plot: String,
        acres: Double,
        days: Int,
        notes: String,
        plantingDaysAgo: Int,
        plantingMethod: String,
        irrigationMethod: String,
        autoGenerateTasks: Boolean
    ) -> Unit,
    onAdvanceCropStage: (Long, String, String) -> Unit,
    onUpdateCropHarvest: (
        id: Long,
        stage: String,
        status: String,
        waterUsageLiters: Double,
        actualYieldKg: Double?,
        harvestNotes: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteCrop: (Long) -> Unit,
    onAddLivestock: (
        species: String,
        herdName: String,
        headCount: Int,
        purpose: String,
        housingType: String,
        vaccinationNotes: String,
        vaccineDaysAhead: Int?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onUpdateLivestockHealth: (Long, String, Int) -> Unit = { _, _, _ -> },
    onDeleteLivestock: (Long) -> Unit = {},
    onAddActivity: (crop: String, title: String, category: String, daysFromNow: Int, reminder: Boolean) -> Unit,
    onAddActivityExtended: (crop: String, title: String, category: String, scheduledDateMillis: Long, plotName: String, priority: String, assignedMember: String, seasonLabel: String, reminder: Boolean, notes: String) -> Unit = { c, t, cat, sched, _, _, _, _, rem, _ ->
        val days = ((sched - System.currentTimeMillis()) / 86_400_000L).toInt().coerceAtLeast(0)
        onAddActivity(c, t, cat, days, rem)
    },
    onUpdateActivity: (FarmActivityEntity) -> Unit,
    onUpdateActivityStatus: (FarmActivityEntity, String) -> Unit = { act, st -> onUpdateActivity(act.copy(status = st, isCompleted = st == "Completed")) },
    onToggleActivity: (Long, Boolean) -> Unit,
    onDeleteActivity: (Long) -> Unit,
    onAddFinancial: (type: String, category: String, title: String, amountKes: Double) -> Unit,
    onDeleteFinancial: (Long) -> Unit,
    onOpenPlotsSoilIrrigation: () -> Unit = {},
    onOpenFinanceAssets: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val s = AppStrings.get(language)
    val ext = AppStringsExtended.get(language)
    val isSw = language == AppLanguage.SWAHILI
    var selectedTab by remember { mutableIntStateOf(0) }
    var calendarWindow by remember { mutableStateOf("Seasonal") } // Daily | Weekly | Monthly | Seasonal
    var showAddDialog by remember { mutableStateOf(false) }
    var editingActivity by remember { mutableStateOf<FarmActivityEntity?>(null) }
    var notifGranted by remember { mutableStateOf(FarmReminderNotifier.hasNotificationPermission(context)) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> notifGranted = granted }
    )

    val totalIncome = financials.filter { it.type == "INCOME" }.sumOf { it.amountKes }
    val totalExpense = financials.filter { it.type == "EXPENSE" }.sumOf { it.amountKes }
    val netBalance = totalIncome - totalExpense
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = s.navPlanner, onBack = onBack)
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("planner_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add planner entry")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (isSw) "Mazao (${crops.size})" else "Crops (${crops.size})", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (isSw) "Mifugo (${livestock.size})" else "Stock (${livestock.size})", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(if (isSw) "Kazi (${activities.size})" else "Tasks (${activities.size})", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(if (isSw) "Fedha" else "Ledger", maxLines = 1) }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenPlotsSoilIrrigation,
                    modifier = Modifier.testTag("planner_open_plots_soil")
                ) {
                    Text("Plots, Soil & Water", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenFinanceAssets,
                    modifier = Modifier.testTag("planner_open_finance_assets")
                ) {
                    Text("Finance & Assets", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val csv = FarmRecordExporter.buildCareAndTasksCsv(activities)
                        FarmRecordExporter.writeCsvFile(context, "agrismart_tasks_log", csv).onSuccess { file ->
                            FarmRecordExporter.shareFile(context, file, "text/csv", ext.exportCsv)
                        }
                    },
                    modifier = Modifier.testTag("export_planner_csv_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(ext.exportCsv, maxLines = 1)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (crops.isEmpty()) {
                            item {
                                EmptyPlannerCard(
                                    if (isSw) "Bofya + kusajili zao jipya na kufuatilia hatua zote 9 za ukuaji hadi mavuno."
                                    else "Tap + to register a planted crop, variety duration, planting & irrigation method, and auto-generate calendar tasks."
                                )
                            }
                        }
                        items(crops, key = { it.id }) { crop ->
                            CropLifecycleCard(
                                crop = crop,
                                dateFmt = dateFmt,
                                onAdvanceCropStage = onAdvanceCropStage,
                                onUpdateCropHarvest = onUpdateCropHarvest,
                                onDeleteCrop = onDeleteCrop
                            )
                        }
                    }

                    1 -> {
                        if (livestock.isEmpty()) {
                            item {
                                EmptyPlannerCard(
                                    if (isSw) "Bofya + kusajili mifugo yako (ng'ombe, kuku, mbuzi) na ratiba ya chanjo."
                                    else "Tap + to register poultry flocks, dairy herds, goats, or bees with vaccination reminder dates."
                                )
                            }
                        }
                        items(livestock, key = { "herd_${it.id}" }) { herd ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${herd.species} — ${herd.herdName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        TagPill(text = "${herd.headCount} head")
                                    }
                                    Text("${herd.purpose} • ${herd.housingType} • Status: ${herd.healthStatus}", style = MaterialTheme.typography.bodySmall)
                                    if (herd.vaccinationNotes.isNotBlank()) {
                                        Text("Vaccines: ${herd.vaccinationNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    herd.nextVaccinationAtMillis?.let { nextVac ->
                                        Text(
                                            "Next Vaccine Check: ${dateFmt.format(Date(nextVac))}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(onClick = {
                                            val nextHealth = if (herd.healthStatus == "Healthy") "Needs Vet Check" else "Healthy"
                                            onUpdateLivestockHealth(herd.id, nextHealth, herd.headCount)
                                        }) {
                                            Text(if (herd.healthStatus == "Healthy") "Flag Vet Check" else "Mark Healthy")
                                        }
                                        IconButton(onClick = { onDeleteLivestock(herd.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete livestock")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Smart Planting Calendar & Task Views", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Daily", "Weekly", "Monthly", "Seasonal").forEach { win ->
                                        FilterChip(
                                            selected = calendarWindow == win,
                                            onClick = { calendarWindow = win },
                                            label = { Text(win) },
                                            modifier = Modifier.testTag("calendar_view_${win.lowercase()}")
                                        )
                                    }
                                }
                                SafetyNoticeCard(
                                    text = "Calendar windows adjust with your planting dates and local weather. General timelines are marked as estimates when region-specific sowing data is unavailable.",
                                    isWarning = false
                                )
                            }
                        }

                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Enable notifications to receive scheduled farm calendar alerts.",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                            Text("Allow")
                                        }
                                    }
                                }
                            }
                        }

                        val nowMs = System.currentTimeMillis()
                        val filteredActivities = activities.filter { act ->
                            val diffDays = ((act.scheduledDateMillis - nowMs) / 86_400_000L)
                            when (calendarWindow) {
                                "Daily" -> diffDays in -1L..1L
                                "Weekly" -> diffDays in -2L..7L
                                "Monthly" -> diffDays in -7L..31L
                                else -> true
                            }
                        }

                        if (filteredActivities.isEmpty()) {
                            item {
                                EmptyPlannerCard(
                                    if (isSw) "Hakuna kazi katika kipindi hiki ($calendarWindow). Bofya + kupanga kazi."
                                    else "No tasks scheduled in $calendarWindow view. Tap + to schedule planting, irrigation, labour assignment, or harvest tasks."
                                )
                            }
                        }

                        items(filteredActivities, key = { it.id }) { task ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = task.isCompleted || task.status == "Completed",
                                            onCheckedChange = { onToggleActivity(task.id, it) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${task.cropName} (${task.plotName}) • ${task.category} • ${dateFmt.format(Date(task.scheduledDateMillis))}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (task.assignedMemberName.isNotBlank()) {
                                                Text(
                                                    "Assigned to: ${task.assignedMemberName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        TagPill(text = task.priority)
                                        IconButton(onClick = { editingActivity = task }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit task")
                                        }
                                        IconButton(onClick = { onDeleteActivity(task.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete task")
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FarmManagementCatalog.TASK_STATUSES.forEach { st ->
                                            FilterChip(
                                                selected = task.status == st || (st == "Completed" && task.isCompleted),
                                                onClick = { onUpdateActivityStatus(task, st) },
                                                label = { Text(st) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        if (isSw) "Muhtasari wa Fedha za Shamba" else "Farm Cash Ledger Summary",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Income: KES ${"%,.0f".format(totalIncome)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                        Text("Expenses: KES ${"%,.0f".format(totalExpense)}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(
                                        "Net Balance: KES ${"%,.0f".format(netBalance)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (financials.isEmpty()) {
                            item {
                                EmptyPlannerCard(
                                    if (isSw) "Bofya + kurekodi gharama au mapato ya mavuno."
                                    else "Tap + to log seed/input expenses or harvest sales."
                                )
                            }
                        }
                        items(financials, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TagPill(
                                                text = item.type,
                                                containerColor = if (item.type == "INCOME") MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.secondaryContainer
                                            )
                                            Text(item.category, style = MaterialTheme.typography.labelMedium)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                                        Text(dateFmt.format(Date(item.dateMillis)), style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(
                                        "KES ${"%,.0f".format(item.amountKes)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (item.type == "INCOME") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                    IconButton(onClick = { onDeleteFinancial(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete record")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        when (selectedTab) {
            0 -> AddCropDialog(
                onDismiss = { showAddDialog = false },
                onSave = { crop, variety, plot, acres, days, notes, daysAgo, plantMeth, irrigMeth, autoTasks ->
                    onAddCrop(crop, variety, plot, acres, days, notes, daysAgo, plantMeth, irrigMeth, autoTasks)
                    showAddDialog = false
                }
            )
            1 -> AddLivestockDialog(
                onDismiss = { showAddDialog = false },
                onSave = { species, herdName, count, purpose, housing, notes, vacDays ->
                    if (vacDays != null && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    onAddLivestock(species, herdName, count, purpose, housing, notes, vacDays)
                    showAddDialog = false
                }
            )
            2 -> AddExtendedActivityDialog(
                onDismiss = { showAddDialog = false },
                onSave = { crop, title, cat, days, plot, priority, member, season, rem, notes ->
                    if (rem && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    val sched = System.currentTimeMillis() + days * 86_400_000L
                    onAddActivityExtended(crop, title, cat, sched, plot, priority, member, season, rem, notes)
                    showAddDialog = false
                }
            )
            else -> AddFinancialDialog(
                onDismiss = { showAddDialog = false },
                onSave = { type, cat, title, amt ->
                    onAddFinancial(type, cat, title, amt)
                    showAddDialog = false
                }
            )
        }
    }

    if (editingActivity != null) {
        EditActivityDialog(
            activity = editingActivity!!,
            onDismiss = { editingActivity = null },
            onSave = { updated ->
                onUpdateActivity(updated)
                editingActivity = null
            }
        )
    }
}

@Composable
private fun CropLifecycleCard(
    crop: FarmCropEntity,
    dateFmt: SimpleDateFormat,
    onAdvanceCropStage: (Long, String, String) -> Unit,
    onUpdateCropHarvest: (Long, String, String, Double, Double?, String) -> Unit,
    onDeleteCrop: (Long) -> Unit
) {
    var expandedStages by remember(crop.id) { mutableStateOf(false) }
    var showHarvestDialog by remember(crop.id) { mutableStateOf(false) }
    val elapsedDays = (((System.currentTimeMillis() - crop.plantingDateMillis) / 86_400_000L).toInt()).coerceAtLeast(0)
    val totalDays = crop.expectedHarvestDays.coerceAtLeast(1)
    val progress = (elapsedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
    val stagesList = remember(crop.cropName, crop.expectedHarvestDays) {
        KnowledgeBaseCatalog.buildLifecycleStages(crop.cropName, crop.expectedHarvestDays)
    }
    val currentStageRef = stagesList.firstOrNull { elapsedDays in it.startDay..it.endDay } ?: stagesList.last()
    val manualStages = listOf("Planted", "Germination", "Vegetative", "Flowering", "Fruiting/Filling", "Harvested")
    val nextIdx = (manualStages.indexOf(crop.growthStage) + 1).coerceAtMost(manualStages.lastIndex)
    val nextStage = manualStages[nextIdx]
    val nextStatus = if (nextStage == "Harvested") "Harvested" else "Active"

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${crop.cropName} (${crop.variety})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TagPill(text = crop.growthStage)
            }
            Text(
                "Plot: ${crop.plotName} • ${crop.areaAcres} ac • Planted ${dateFmt.format(Date(crop.plantingDateMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Method: ${crop.plantingMethod} • Water: ${crop.irrigationMethod}",
                style = MaterialTheme.typography.bodySmall
            )
            if (crop.waterUsageLiters > 0.0 || crop.actualYieldKg != null) {
                Text(
                    "Performance Logged: Water ${"%,.0f".format(crop.waterUsageLiters)} L" +
                        (crop.actualYieldKg?.let { " • Actual Harvest ${"%,.0f".format(it)} kg" } ?: ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Elapsed: Day $elapsedDays of $totalDays",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.small)
            )

            SafetyNoticeCard(
                text = "Current Reference Stage (${currentStageRef.stageName}): ${currentStageRef.guidance}",
                isWarning = false
            )

            OutlinedButton(
                onClick = { expandedStages = !expandedStages },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (expandedStages) "Hide All 9 Lifecycle Guides" else "View All 9 Lifecycle Stage Guides")
                Icon(
                    imageVector = if (expandedStages) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }

            if (expandedStages) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    stagesList.forEach { st ->
                        val isCurrent = st.stageName == currentStageRef.stageName
                        HorizontalDivider()
                        Text(
                            "${st.stageName} (${st.windowLabel})" + if (isCurrent) " — CURRENT" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(st.guidance, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (crop.notes.isNotBlank()) {
                Text("Notes: ${crop.notes}", style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (crop.growthStage != "Harvested") {
                        OutlinedButton(onClick = { onAdvanceCropStage(crop.id, nextStage, nextStatus) }) {
                            Text("Next: $nextStage")
                        }
                    } else {
                        TagPill(text = "Harvested")
                    }
                    OutlinedButton(onClick = { showHarvestDialog = true }) {
                        Text("Log kg / Water")
                    }
                }
                IconButton(onClick = { onDeleteCrop(crop.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete crop")
                }
            }
        }
    }

    if (showHarvestDialog) {
        var waterText by remember(crop.id) { mutableStateOf(if (crop.waterUsageLiters > 0) crop.waterUsageLiters.toInt().toString() else "0") }
        var yieldText by remember(crop.id) { mutableStateOf(crop.actualYieldKg?.toInt()?.toString() ?: "") }
        var hNotes by remember(crop.id) { mutableStateOf(crop.harvestNotes) }
        var markHarvested by remember(crop.id) { mutableStateOf(crop.growthStage == "Harvested") }

        AlertDialog(
            onDismissRequest = { showHarvestDialog = false },
            title = { Text("Log Water & Harvest (${crop.cropName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        waterText, { waterText = it },
                        label = { Text("Cumulative Irrigation Water (Liters)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        yieldText, { yieldText = it },
                        label = { Text("Actual Harvested Yield (kg, optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(hNotes, { hNotes = it }, label = { Text("Harvest Quality / Notes") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Mark crop as Harvested", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(checked = markHarvested, onCheckedChange = { markHarvested = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val water = (waterText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val yieldKg = yieldText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    val newStage = if (markHarvested) "Harvested" else crop.growthStage
                    val newStatus = if (markHarvested) "Harvested" else crop.status
                    onUpdateCropHarvest(crop.id, newStage, newStatus, water, yieldKg, hNotes.trim())
                    showHarvestDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showHarvestDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun EmptyPlannerCard(text: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCropDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, Int, String, Int, String, String, Boolean) -> Unit
) {
    var cropName by remember { mutableStateOf("Maize") }
    var variety by remember { mutableStateOf("H614D (Highland)") }
    var plot by remember { mutableStateOf("Block A") }
    var acresText by remember { mutableStateOf("1.0") }
    var daysText by remember { mutableStateOf("165") }
    var plantedDaysAgoText by remember { mutableStateOf("0") }
    var plantingMethod by remember { mutableStateOf("Direct Seeding") }
    var irrigationMethod by remember { mutableStateOf("Rainfed") }
    var autoTasks by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Planted Crop") },
        text = {
            LazyColumn(
                modifier = Modifier.height(420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("Variety Presets (Distinct Durations)", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KnowledgeBaseCatalog.varietyPresets.forEach { preset ->
                            FilterChip(
                                selected = variety == preset.varietyName,
                                onClick = {
                                    cropName = preset.cropName
                                    variety = preset.varietyName
                                    daysText = preset.typicalDays.toString()
                                },
                                label = { Text("${preset.cropName}: ${preset.typicalDays}d") }
                            )
                        }
                    }
                }
                item { OutlinedTextField(cropName, { cropName = it }, label = { Text("Crop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(variety, { variety = it }, label = { Text("Variety") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(plot, { plot = it }, label = { Text("Farm Location / Plot") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            acresText, { acresText = it }, label = { Text("Acres") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            daysText, { daysText = it }, label = { Text("Maturity Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        plantedDaysAgoText,
                        { plantedDaysAgoText = it },
                        label = { Text("Days Elapsed Since Planting (0 = Today)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Planting Method", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Direct Seeding", "Nursery Transplant", "Ridges / Furrows", "Raised Beds").forEach { m ->
                            FilterChip(selected = plantingMethod == m, onClick = { plantingMethod = m }, label = { Text(m) })
                        }
                    }
                }
                item {
                    Text("Irrigation Method", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Rainfed", "Drip Irrigation", "Furrow / Basin", "Overhead Sprinkler").forEach { im ->
                            FilterChip(selected = irrigationMethod == im, onClick = { irrigationMethod = im }, label = { Text(im) })
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-generate calendar reminders", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(checked = autoTasks, onCheckedChange = { autoTasks = it })
                    }
                }
                item { OutlinedTextField(notes, { notes = it }, label = { Text("Notes (Optional)") }, modifier = Modifier.fillMaxWidth()) }
                if (validationError != null) {
                    item { Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val acres = acresText.toDoubleOrNull() ?: 0.0
                    val days = daysText.toIntOrNull() ?: 0
                    val ago = (plantedDaysAgoText.toIntOrNull() ?: 0).coerceAtLeast(0)
                    when {
                        cropName.isBlank() -> validationError = "Enter a crop name."
                        acres <= 0 -> validationError = "Enter farm size greater than 0 acres."
                        days < 20 -> validationError = "Enter variety maturity duration (20+ days)."
                        else -> onSave(
                            cropName.trim(),
                            variety.trim().ifBlank { "Standard" },
                            plot.trim().ifBlank { "Main Plot" },
                            acres,
                            days,
                            notes.trim(),
                            ago,
                            plantingMethod,
                            irrigationMethod,
                            autoTasks
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExtendedActivityDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, String, String, String, String, Boolean, String) -> Unit
) {
    var crop by remember { mutableStateOf("Tomatoes") }
    var title by remember { mutableStateOf("Drip irrigation & leaf scouting") }
    var category by remember { mutableStateOf("Irrigation") }
    var plotName by remember { mutableStateOf("Block A") }
    var priority by remember { mutableStateOf("Medium") }
    var member by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("2026 Season A") }
    var daysText by remember { mutableStateOf("2") }
    var notes by remember { mutableStateOf("") }
    var reminder by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Calendar & Labour Task") },
        text = {
            LazyColumn(modifier = Modifier.height(410.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(title, { title = it }, label = { Text("Task Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(crop, { crop = it }, label = { Text("Crop / Enterprise") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(plotName, { plotName = it }, label = { Text("Plot / Field") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ACTIVITY_CATEGORIES.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                }
                item {
                    Text("Priority", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FarmManagementCatalog.TASK_PRIORITIES.forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        member, { member = it },
                        label = { Text("Assign to Farm Member (Optional)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            daysText, { daysText = it }, label = { Text("Due in days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            season, { season = it }, label = { Text("Season") },
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }
                }
                item { OutlinedTextField(notes, { notes = it }, label = { Text("Notes (Optional)") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Device notification reminder", modifier = Modifier.weight(1f))
                        Switch(checked = reminder, onCheckedChange = { reminder = it })
                    }
                }
                if (errorText != null) {
                    item { Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val d = daysText.toIntOrNull()
                    when {
                        title.isBlank() -> errorText = "Task title is required."
                        d == null || d < 0 -> errorText = "Enter valid days (0 or more)."
                        else -> onSave(
                            crop.trim().ifBlank { "General Farm" },
                            title.trim(),
                            category,
                            d,
                            plotName.trim().ifBlank { "Main Plot" },
                            priority,
                            member.trim(),
                            season.trim(),
                            reminder,
                            notes.trim()
                        )
                    }
                }
            ) { Text("Schedule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditActivityDialog(
    activity: FarmActivityEntity,
    onDismiss: () -> Unit,
    onSave: (FarmActivityEntity) -> Unit
) {
    var title by remember { mutableStateOf(activity.title) }
    var crop by remember { mutableStateOf(activity.cropName) }
    var category by remember { mutableStateOf(activity.category) }
    var daysShift by remember { mutableStateOf("0") }
    var reminder by remember { mutableStateOf(activity.reminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Calendar Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Task Title") }, singleLine = true)
                OutlinedTextField(crop, { crop = it }, label = { Text("Crop / Enterprise") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ACTIVITY_CATEGORIES.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(
                    daysShift, { daysShift = it },
                    label = { Text("Shift Schedule (+/- days from current)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Notification reminder", modifier = Modifier.weight(1f))
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val delta = daysShift.toIntOrNull() ?: 0
                        onSave(
                            activity.copy(
                                title = title.trim(),
                                cropName = crop.trim().ifBlank { activity.cropName },
                                category = category,
                                scheduledDateMillis = activity.scheduledDateMillis + delta * 86_400_000L,
                                reminderEnabled = reminder
                            )
                        )
                    }
                }
            ) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddFinancialDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double) -> Unit
) {
    var type by remember { mutableStateOf("EXPENSE") }
    var category by remember { mutableStateOf("Seeds & Inputs") }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Expense / Income") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE"; category = "Seeds & Inputs" }, label = { Text("Expense") })
                    FilterChip(selected = type == "INCOME", onClick = { type = "INCOME"; category = "Harvest Sale" }, label = { Text("Income") })
                }
                OutlinedTextField(title, { title = it }, label = { Text("Description (e.g. Sold 5 crates tomatoes)") }, singleLine = true)
                OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(
                    amountText, { amountText = it }, label = { Text("Amount (KES)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        title.isBlank() -> errorMsg = "Enter a description."
                        amt <= 0 -> errorMsg = "Enter an amount greater than 0."
                        else -> onSave(type, category.trim().ifBlank { "General" }, title.trim(), amt)
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddLivestockDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, String, String, Int?) -> Unit
) {
    var species by remember { mutableStateOf("Dairy Cattle") }
    var herdName by remember { mutableStateOf("Main Herd") }
    var countText by remember { mutableStateOf("4") }
    var purpose by remember { mutableStateOf("Milk & Breeding") }
    var housing by remember { mutableStateOf("Zero-Grazing") }
    var vacNotes by remember { mutableStateOf("FMD & Deworming schedule") }
    var vacDaysText by remember { mutableStateOf("14") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Livestock Herd / Flock") },
        text = {
            LazyColumn(modifier = Modifier.height(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Dairy Cattle", "Poultry (Layers)", "Poultry (Kienyeji)", "Goats", "Sheep", "Tilapia Pond", "Beekeeping").forEach { sp ->
                            FilterChip(selected = species == sp, onClick = { species = sp }, label = { Text(sp) })
                        }
                    }
                }
                item { OutlinedTextField(herdName, { herdName = it }, label = { Text("Herd / Flock Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            countText, { countText = it }, label = { Text("Head Count") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            vacDaysText, { vacDaysText = it }, label = { Text("Next Vaccine (days)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                }
                item { OutlinedTextField(purpose, { purpose = it }, label = { Text("Purpose (Milk, Eggs, Meat)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(housing, { housing = it }, label = { Text("Housing System") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(vacNotes, { vacNotes = it }, label = { Text("Vaccination & Health Notes") }, modifier = Modifier.fillMaxWidth()) }
                if (err != null) {
                    item { Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val count = countText.toIntOrNull() ?: 0
                if (count <= 0) {
                    err = "Enter head count greater than 0."
                } else {
                    onSave(species, herdName.ifBlank { "Main Herd" }, count, purpose, housing, vacNotes, vacDaysText.toIntOrNull())
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
