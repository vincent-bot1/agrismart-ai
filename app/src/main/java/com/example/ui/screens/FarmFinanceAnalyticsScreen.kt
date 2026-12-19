package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Receipt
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmIncomeSaleEntity
import com.example.data.local.FarmLocationEntity
import com.example.data.local.FarmPlotEntity
import com.example.data.local.FarmerProfile
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FarmFinanceAnalyticsScreen(
    profile: FarmerProfile,
    farmLocations: List<FarmLocationEntity>,
    plots: List<FarmPlotEntity>,
    crops: List<FarmCropEntity>,
    financials: List<FarmFinancialEntity>,
    incomeSales: List<FarmIncomeSaleEntity>,
    harvests: List<CropHarvestEntity>,
    assets: List<FarmAssetEntity>,
    onAddDetailedExpense: (
        farmName: String,
        category: String,
        title: String,
        amountKes: Double,
        originalCurrency: String,
        originalAmount: Double,
        cropOrActivity: String,
        dateMillis: Long,
        receiptBytes: ByteArray?,
        receiptMime: String,
        receiptUriString: String,
        notes: String
    ) -> Unit,
    onDeleteFinancial: (Long) -> Unit,
    onAddIncomeSale: (FarmIncomeSaleEntity) -> Unit,
    onDeleteIncomeSale: (Long) -> Unit,
    onAddCropHarvest: (CropHarvestEntity) -> Unit,
    onDeleteCropHarvest: (Long) -> Unit,
    onAddFarmAsset: (FarmAssetEntity) -> Unit,
    onLogAssetMaintenance: (FarmAssetEntity, String, Double, String, Int?, String) -> Unit,
    onDeleteFarmAsset: (Long) -> Unit,
    onListHarvestOnMarketplace: (CropHarvestEntity) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val s = AppStrings.get(profile.language)
    val ext = AppStringsExtended.get(profile.language)
    val isSw = profile.language == AppLanguage.SWAHILI
    var selectedTab by remember { mutableIntStateOf(0) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showSaleDialog by remember { mutableStateOf(false) }
    var showHarvestDialog by remember { mutableStateOf(false) }
    var showAssetDialog by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val farmNames = remember(farmLocations, profile) {
        (farmLocations.map { it.farmName } + profile.farmName).filter { it.isNotBlank() }.distinct()
    }
    val summary = remember(financials, incomeSales, harvests, crops) {
        FarmAnalyticsEngine.computeProfitabilityAnalytics(financials, incomeSales, harvests, crops)
    }

    Scaffold(
        topBar = { AgriSubTopBar(title = s.navFinanceAssets, onBack = onBack) },
        floatingActionButton = {
            if (selectedTab != 2) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> showExpenseDialog = true
                            1 -> showSaleDialog = true
                            else -> showHarvestDialog = true
                        }
                    },
                    modifier = Modifier.testTag("finance_assets_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add financial, harvest, or asset entry")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(if (isSw) "Gharama" else "Expenses", maxLines = 1) }, modifier = Modifier.testTag("tab_expenses"))
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(if (isSw) "Mauzo" else "Sales", maxLines = 1) }, modifier = Modifier.testTag("tab_sales"))
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(if (isSw) "Faida" else "Analytics", maxLines = 1) }, modifier = Modifier.testTag("tab_analytics"))
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(if (isSw) "Mavuno & Mali" else "Harvest & Assets", maxLines = 1) }, modifier = Modifier.testTag("tab_harvest_assets"))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val csv = FarmRecordExporter.buildFinancialsCsv(
                            farmName = profile.farmName,
                            currency = profile.currency,
                            financials = financials,
                            incomeSales = incomeSales
                        )
                        FarmRecordExporter.writeCsvFile(context, "agrismart_pnl", csv).onSuccess { file ->
                            FarmRecordExporter.shareFile(context, file, "text/csv", ext.exportCsv)
                        }
                    },
                    modifier = Modifier.testTag("export_finance_csv_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(ext.exportCsv, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        FarmRecordExporter.exportFarmSummaryPdf(
                            context = context,
                            farmName = profile.farmName,
                            region = profile.region,
                            currency = profile.currency,
                            financials = financials,
                            incomeSales = incomeSales,
                            harvests = harvests
                        ).onSuccess { file ->
                            FarmRecordExporter.shareFile(context, file, "application/pdf", ext.exportPdfReport)
                        }
                    },
                    modifier = Modifier.testTag("export_finance_pdf_btn")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(ext.exportPdfReport, maxLines = 1)
                }
            }

            val totalExpensesKes = remember(financials) {
                financials.filter { it.type.equals("EXPENSE", ignoreCase = true) }.sumOf { it.amountKes }
            }
            val budgetKes = profile.farmingBudgetKes.coerceAtLeast(0.0)
            if (budgetKes > 0.0 && totalExpensesKes > 0.0) {
                val ratio = (totalExpensesKes / budgetKes).toFloat()
                val pct = (ratio * 100f).toInt()
                val isOver = ratio >= 1.0f
                val isCaution = ratio >= 0.75f && !isOver
                val cardBg = when {
                    isOver -> MaterialTheme.colorScheme.errorContainer
                    isCaution -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val titleText = when {
                    isOver -> ext.budgetOverTitle
                    isCaution -> ext.budgetCautionTitle
                    else -> ext.budgetHealthyTitle
                }
                val displaySpent = totalExpensesKes * profile.currency.rateFromKes
                val displayBudget = budgetKes * profile.currency.rateFromKes
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("finance_budget_alert_card"),
                    colors = CardDefaults.cardColors(containerColor = cardBg)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(titleText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TagPill(text = "$pct%")
                        }
                        Text(
                            "${profile.currency.code} ${"%,.0f".format(displaySpent)} / ${"%,.0f".format(displayBudget)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { ratio.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> ExpensesTrackerTab(
                    currency = profile.currency,
                    farmNames = farmNames,
                    financials = financials,
                    dateFmt = dateFmt,
                    onDeleteExpense = onDeleteFinancial
                )
                1 -> SalesIncomeTab(
                    currency = profile.currency,
                    incomeSales = incomeSales,
                    summary = summary,
                    dateFmt = dateFmt,
                    onDeleteSale = onDeleteIncomeSale
                )
                2 -> ProfitabilityAnalyticsTab(
                    currency = profile.currency,
                    summary = summary
                )
                3 -> HarvestsAndAssetsTab(
                    farmNames = farmNames,
                    plots = plots,
                    harvests = harvests,
                    assets = assets,
                    currency = profile.currency,
                    dateFmt = dateFmt,
                    showHarvestDialog = showHarvestDialog,
                    showAssetDialog = showAssetDialog,
                    onOpenHarvestDialog = { showHarvestDialog = true },
                    onDismissHarvestDialog = { showHarvestDialog = false },
                    onOpenAssetDialog = { showAssetDialog = true },
                    onDismissAssetDialog = { showAssetDialog = false },
                    onAddCropHarvest = onAddCropHarvest,
                    onDeleteCropHarvest = onDeleteCropHarvest,
                    onAddFarmAsset = onAddFarmAsset,
                    onLogAssetMaintenance = onLogAssetMaintenance,
                    onDeleteFarmAsset = onDeleteFarmAsset,
                    language = profile.language,
                    onListHarvestOnMarketplace = onListHarvestOnMarketplace
                )
            }
        }
    }

    if (showExpenseDialog) {
        AddExpenseDialog(
            farmNames = farmNames,
            defaultCurrency = profile.currency,
            onDismiss = { showExpenseDialog = false },
            onSave = { farm, cat, title, kes, origCurr, origAmt, cropAct, bytes, mime, uri, notes ->
                onAddDetailedExpense(farm, cat, title, kes, origCurr, origAmt, cropAct, System.currentTimeMillis(), bytes, mime, uri, notes)
                showExpenseDialog = false
            }
        )
    }

    if (showSaleDialog) {
        AddIncomeSaleDialog(
            farmNames = farmNames,
            defaultCurrency = profile.currency,
            onDismiss = { showSaleDialog = false },
            onSave = {
                onAddIncomeSale(it)
                showSaleDialog = false
            }
        )
    }
}

@Composable
private fun ExpensesTrackerTab(
    currency: CurrencyOption,
    farmNames: List<String>,
    financials: List<FarmFinancialEntity>,
    dateFmt: SimpleDateFormat,
    onDeleteExpense: (Long) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedFarm by remember { mutableStateOf("All") }
    var cropQuery by remember { mutableStateOf("") }

    val expenses = remember(financials, selectedCategory, selectedFarm, cropQuery) {
        financials.filter { it.type == "EXPENSE" }
            .filter { selectedCategory == "All" || it.category.equals(selectedCategory, ignoreCase = true) }
            .filter { selectedFarm == "All" || it.farmName.equals(selectedFarm, ignoreCase = true) }
            .filter {
                cropQuery.isBlank() || it.cropOrActivity.contains(cropQuery, ignoreCase = true) ||
                    it.title.contains(cropQuery, ignoreCase = true)
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Farm Expense Tracker",
                subtitle = "16 standard farm cost categories • ${currency.code} view"
            )
            OutlinedTextField(
                value = cropQuery,
                onValueChange = { cropQuery = it },
                label = { Text("Filter by crop or item") },
                modifier = Modifier.fillMaxWidth().testTag("expense_filter_query"),
                singleLine = true
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedFarm == "All", onClick = { selectedFarm = "All" }, label = { Text("All Farms") })
                farmNames.forEach { fn -> FilterChip(selected = selectedFarm == fn, onClick = { selectedFarm = fn }, label = { Text(fn) }) }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedCategory == "All", onClick = { selectedCategory = "All" }, label = { Text("All 16 Categories") })
                FarmManagementCatalog.EXPENSE_CATEGORIES_16.forEach { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }
            val totalDisplayed = expenses.sumOf { it.amountKes } * currency.rateFromKes
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${expenses.size} Expense(s)", style = MaterialTheme.typography.titleSmall)
                    Text("Total: ${currency.code} ${"%,.0f".format(totalDisplayed)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(expenses, key = { it.id }) { exp ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TagPill(text = exp.category)
                            if (exp.receiptObjectKey.isNotBlank() || exp.receiptUriString.isNotBlank()) {
                                Icon(Icons.Default.Receipt, contentDescription = "Receipt attached", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${exp.farmName} • ${exp.cropOrActivity.ifBlank { "General Farm" }} • ${dateFmt.format(Date(exp.dateMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${currency.code} ${"%,.0f".format(exp.amountKes * currency.rateFromKes)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesIncomeTab(
    currency: CurrencyOption,
    incomeSales: List<FarmIncomeSaleEntity>,
    summary: com.example.data.catalog.FarmProfitabilitySummary,
    dateFmt: SimpleDateFormat,
    onDeleteSale: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Farm Income & Sales Tracker",
                subtitle = "Log actual crop, livestock, milk, and egg sales—no prices invented"
            )
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Total Recorded Sales: ${currency.code} ${"%,.0f".format(summary.totalIncomeKes * currency.rateFromKes)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    summary.incomeByCategory.forEach { (cat, amt) ->
                        Text("• $cat: ${currency.code} ${"%,.0f".format(amt * currency.rateFromKes)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        items(incomeSales, key = { it.id }) { sale ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        TagPill(text = sale.saleCategory)
                        Text("${sale.itemName} (${sale.quantity} ${sale.unit})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${sale.farmName} • Buyer: ${sale.buyerName.ifBlank { "Direct / Local" }} • ${dateFmt.format(Date(sale.saleDateMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${currency.code} ${"%,.0f".format(sale.totalAmountKes * currency.rateFromKes)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { onDeleteSale(sale.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete sale", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfitabilityAnalyticsTab(
    currency: CurrencyOption,
    summary: com.example.data.catalog.FarmProfitabilitySummary
) {
    val incomeColor = MaterialTheme.colorScheme.primary
    val expenseColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Farm Profitability Analytics",
                subtitle = if (summary.isConfirmedProfit) "Confirmed P&L across expenses, sales & yield" else "Preliminary Summary — Incomplete Records"
            )
            if (!summary.isConfirmedProfit) {
                SafetyNoticeCard(
                    text = "Not a confirmed profit figure: ${summary.incompleteDataWarnings.joinToString(" ")}",
                    isWarning = true
                )
            }
        }

        item {
            val rate = currency.rateFromKes
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (summary.isConfirmedProfit) "Confirmed Net Result" else "Recorded Net Balance (Partial)", style = MaterialTheme.typography.titleSmall)
                        TagPill(text = summary.grossMarginPct?.let { "Margin ${"%.1f".format(it)}%" } ?: "Margin N/A")
                    }
                    Text(
                        "${currency.code} ${"%,.0f".format(summary.netOperatingResultKes * rate)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.netOperatingResultKes >= 0) incomeColor else expenseColor
                    )
                    val maxVal = maxOf(summary.totalIncomeKes, summary.totalExpensesKes, 1.0).toFloat()
                    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                        val barH = 12.dp.toPx()
                        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        drawRoundRect(trackColor, Offset(0f, 0f), Size(size.width, barH), radius)
                        drawRoundRect(incomeColor, Offset(0f, 0f), Size(size.width * (summary.totalIncomeKes.toFloat() / maxVal).coerceIn(0f, 1f), barH), radius)
                        val y2 = barH + 8.dp.toPx()
                        drawRoundRect(trackColor, Offset(0f, y2), Size(size.width, barH), radius)
                        drawRoundRect(expenseColor, Offset(0f, y2), Size(size.width * (summary.totalExpensesKes.toFloat() / maxVal).coerceIn(0f, 1f), barH), radius)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Income: ${currency.code} ${"%,.0f".format(summary.totalIncomeKes * rate)}", style = MaterialTheme.typography.labelMedium, color = incomeColor)
                        Text("Expenses: ${currency.code} ${"%,.0f".format(summary.totalExpensesKes * rate)}", style = MaterialTheme.typography.labelMedium, color = expenseColor)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cost / kg produced: ${summary.costPerUnitProducedKes?.let { "${currency.code} ${"%.1f".format(it * rate)}" } ?: "Need harvest kg"}", style = MaterialTheme.typography.bodySmall)
                        Text("Rev / unit sold: ${summary.revenuePerUnitSoldKes?.let { "${currency.code} ${"%.1f".format(it * rate)}" } ?: "Need sales qty"}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(summary.formulaDisclosure, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(summary.currencyRateDisclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (summary.cropPerformance.isNotEmpty()) {
            item { Text("Crop Enterprise Comparison", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            items(summary.cropPerformance) { row ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.cropName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Yield: ${row.harvestedKg.toInt()} kg • Exp: ${currency.code} ${"%,.0f".format(row.recordedExpensesKes * currency.rateFromKes)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "Net ${currency.code} ${"%,.0f".format(row.netKes * currency.rateFromKes)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (row.netKes >= 0) incomeColor else expenseColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (summary.farmPerformance.isNotEmpty()) {
            item { Text("Farm-by-Farm Comparison", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            items(summary.farmPerformance) { row ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.farmName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Harvested: ${row.harvestedKg.toInt()} kg • In: ${"%,.0f".format(row.recordedIncomeKes * currency.rateFromKes)} • Out: ${"%,.0f".format(row.recordedExpensesKes * currency.rateFromKes)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${currency.code} ${"%,.0f".format(row.netKes * currency.rateFromKes)}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExpenseDialog(
    farmNames: List<String>,
    defaultCurrency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, String, Double, String, ByteArray?, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var farmName by remember { mutableStateOf(farmNames.firstOrNull().orEmpty().ifBlank { "Main Farm" }) }
    var category by remember { mutableStateOf(FarmManagementCatalog.EXPENSE_CATEGORIES_16.first()) }
    var title by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var amountText by remember { mutableStateOf("") }
    var cropOrActivity by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var receiptBytes by remember { mutableStateOf<ByteArray?>(null) }
    var receiptMime by remember { mutableStateOf("image/jpeg") }
    var receiptUriString by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            receiptUriString = uri.toString()
            receiptMime = context.contentResolver.getType(uri) ?: "image/jpeg"
            receiptBytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Farm Expense") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    farmNames.forEach { fn -> FilterChip(selected = farmName == fn, onClick = { farmName = fn }, label = { Text(fn) }) }
                }
                Text("Category (16)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FarmManagementCatalog.EXPENSE_CATEGORIES_16.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Item / Description *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CurrencyOption.entries.take(6).forEach { c -> FilterChip(selected = currency == c, onClick = { currency = c }, label = { Text(c.code) }) }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (${currency.code}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(value = cropOrActivity, onValueChange = { cropOrActivity = it }, label = { Text("Crop or Enterprise (e.g., Tomatoes)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedButton(
                    onClick = { receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().testTag("attach_receipt_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Text(if (receiptBytes != null) " Receipt Attached (${receiptBytes!!.size / 1024} KB)" else " Attach Receipt Photo (Optional)")
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (title.isBlank() || amt == null || amt <= 0.0) {
                        err = "Enter description and positive amount."
                    } else {
                        val kes = amt / currency.rateFromKes.coerceAtLeast(0.0001)
                        onSave(farmName, category, title.trim(), kes, currency.code, amt, cropOrActivity, receiptBytes, receiptMime, receiptUriString, notes)
                    }
                },
                modifier = Modifier.testTag("save_expense_btn")
            ) { Text("Save Expense") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddIncomeSaleDialog(
    farmNames: List<String>,
    defaultCurrency: CurrencyOption,
    onDismiss: () -> Unit,
    onSave: (FarmIncomeSaleEntity) -> Unit
) {
    var farmName by remember { mutableStateOf(farmNames.firstOrNull().orEmpty().ifBlank { "Main Farm" }) }
    var saleCategory by remember { mutableStateOf(FarmManagementCatalog.SALE_CATEGORIES.first()) }
    var itemName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var unitPriceText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var buyer by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Farm Sale / Income") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    farmNames.forEach { fn -> FilterChip(selected = farmName == fn, onClick = { farmName = fn }, label = { Text(fn) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FarmManagementCatalog.SALE_CATEGORIES.forEach { sc -> FilterChip(selected = saleCategory == sc, onClick = { saleCategory = sc }, label = { Text(sc) }) }
                }
                OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("Product Sold (e.g., Tomatoes, Fresh Milk) *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Qty *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (kg/L/crate)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = unitPriceText, onValueChange = { unitPriceText = it }, label = { Text("Unit Price (${currency.code}) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = buyer, onValueChange = { buyer = it }, label = { Text("Buyer / Market Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toDoubleOrNull()
                    val price = unitPriceText.toDoubleOrNull()
                    if (itemName.isBlank() || qty == null || qty <= 0.0 || price == null || price <= 0.0) {
                        err = "Enter item name, positive quantity, and positive unit price."
                    } else {
                        val unitKes = price / currency.rateFromKes.coerceAtLeast(0.0001)
                        onSave(
                            FarmIncomeSaleEntity(
                                farmName = farmName,
                                saleCategory = saleCategory,
                                itemName = itemName.trim(),
                                quantity = qty,
                                unit = unit.ifBlank { "unit" },
                                unitPriceKes = unitKes,
                                totalAmountKes = unitKes * qty,
                                originalCurrency = currency.code,
                                buyerName = buyer.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_sale_btn")
            ) { Text("Save Sale") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
