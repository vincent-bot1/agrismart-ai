package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.catalog.YieldComparisonEngine
import com.example.data.catalog.YieldComparisonSeries
import com.example.data.local.AppLanguage
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.i18n.AppStrings
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatMoneyFromKes(kesAmount: Double, currency: CurrencyOption): String {
    val converted = kesAmount * currency.rateFromKes
    return if (currency == CurrencyOption.USD) {
        "${currency.code} ${"%,.2f".format(converted)}"
    } else {
        "${currency.code} ${"%,.0f".format(converted)}"
    }
}

private fun formatEnteredCurrency(amount: Double, currency: CurrencyOption): String {
    return if (currency == CurrencyOption.USD) {
        "${currency.code} ${"%,.2f".format(amount)}"
    } else {
        "${currency.code} ${"%,.0f".format(amount)}"
    }
}

@Composable
fun CalculatorScreen(
    language: AppLanguage,
    currency: CurrencyOption,
    farmCrops: List<FarmCropEntity>,
    financials: List<FarmFinancialEntity>,
    onCurrencyChange: (CurrencyOption) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI
    val modes = listOf(
        "Crop Profit",
        "Harvest Forecast",
        "Enterprise Compare",
        "Farm Startup",
        "Livestock",
        "Greenhouse",
        "Irrigation"
    )
    var selectedMode by remember { mutableStateOf(modes.first()) }

    val totalLoggedIncomeKes = financials.filter { it.type == "INCOME" }.sumOf { it.amountKes }
    val totalLoggedExpenseKes = financials.filter { it.type == "EXPENSE" }.sumOf { it.amountKes }
    val loggedNetKes = totalLoggedIncomeKes - totalLoggedExpenseKes

    fun exportPlReport() {
        val report = buildString {
            appendLine("AgriSmart AI — Farm Business & P&L Report")
            appendLine("Currency: ${currency.code} (Reference rate from KES: ${currency.rateFromKes})")
            appendLine("\n--- Recorded Farm Ledger ---")
            appendLine("Total Recorded Income: ${formatMoneyFromKes(totalLoggedIncomeKes, currency)}")
            appendLine("Total Recorded Expenses: ${formatMoneyFromKes(totalLoggedExpenseKes, currency)}")
            appendLine("Net Recorded Cash Flow: ${formatMoneyFromKes(loggedNetKes, currency)}")
            appendLine("\n--- Active Farm Crops (${farmCrops.size}) ---")
            if (farmCrops.isEmpty()) {
                appendLine("No active crops logged in Farm Planner.")
            } else {
                farmCrops.forEach { c ->
                    appendLine("• ${c.cropName} (${c.variety}) — ${c.areaAcres} acres | Stage: ${c.growthStage}")
                }
            }
            appendLine("\n--- Ledger Transactions ---")
            financials.take(25).forEach { f ->
                appendLine("${f.type}: ${f.title} (${f.category}) = ${formatMoneyFromKes(f.amountKes, currency)}")
            }
            appendLine("\nNote: Calculator projections are estimates based on user assumptions and are not guaranteed yields or profits.")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "AgriSmart Farm P&L Report (${currency.code})")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        context.startActivity(Intent.createChooser(intent, "Export Farm Business P&L Report"))
    }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(title = "Farm Business & Calculators", onBack = onBack)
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
            item { SafetyNoticeCard(text = s.estimateDisclaimer, isWarning = true) }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isSw) "Sarafu ya Biashara / Display Currency" else "Display Currency (Indicative Conversion from KES)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = currency == opt,
                                    onClick = { onCurrencyChange(opt) },
                                    label = { Text(opt.code) },
                                    modifier = Modifier.testTag("currency_chip_${opt.code}")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Logged Ledger Net: ${formatMoneyFromKes(loggedNetKes, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (loggedNetKes >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Text(
                                "${financials.size} records",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { exportPlReport() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_pl_report_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSw) "Hamisha Ripoti ya Faida na Hasara" else "Export Farm P&L Report")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modes.forEach { m ->
                        FilterChip(
                            selected = selectedMode == m,
                            onClick = { selectedMode = m },
                            label = { Text(m) },
                            modifier = Modifier.testTag("calc_mode_$m")
                        )
                    }
                }
            }

            item {
                when (selectedMode) {
                    "Crop Profit" -> CropProfitCalculator(isSw, currency)
                    "Harvest Forecast" -> HarvestForecastSection(isSw, currency, farmCrops)
                    "Enterprise Compare" -> EnterpriseComparisonSection(isSw, currency)
                    "Farm Startup" -> StartupCalculator(isSw, currency)
                    "Livestock" -> LivestockCalculator(isSw, currency)
                    "Greenhouse" -> GreenhouseCalculator(isSw, currency)
                    else -> IrrigationCalculator(isSw, currency)
                }
            }
        }
    }
}

@Composable
private fun HarvestForecastSection(
    isSw: Boolean,
    currency: CurrencyOption,
    farmCrops: List<FarmCropEntity>
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = if (isSw) "Utabiri wa Mavuno ya Shamba Lako" else "Harvest Forecasting (From Farm Planner)",
            subtitle = if (isSw) "Kulingana na mazao yaliyosajiliwa shambani" else "Projected harvest window and conservative yield bands (not guaranteed)"
        )

        if (farmCrops.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (isSw) "Hakuna mazao kwenye Mpango wa Shamba bado." else "No active crops logged in Farm Planner yet.",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        if (isSw) "Ongeza zao kwenye Farm Planner ili kuona tarehe ya mavuno na makadirio ya tani/kilo."
                        else "Add a crop in Farm Planner to generate harvest date forecasts and indicative yield ranges.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            farmCrops.forEach { crop ->
                val harvestMillis = crop.plantingDateMillis + crop.expectedHarvestDays * 86_400_000L
                val daysLeft = ((harvestMillis - System.currentTimeMillis()) / 86_400_000L).toInt()
                val (lowKgPerAcre, highKgPerAcre, refPriceKes) = benchmarkYieldForCrop(crop.cropName)
                val lowTotal = lowKgPerAcre * crop.areaAcres
                val highTotal = highKgPerAcre * crop.areaAcres
                val estLowRevKes = lowTotal * refPriceKes
                val estHighRevKes = highTotal * refPriceKes

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${crop.cropName} (${crop.plotName})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TagPill(text = crop.growthStage)
                        }
                        Text(
                            "Expected Harvest Date: ${dateFmt.format(Date(harvestMillis))} (" +
                                (if (daysLeft >= 0) "$daysLeft days remaining" else "Ready / past window") + ")",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Indicative Yield Range (${crop.areaAcres} ac): ${"%,.0f".format(lowTotal)} – ${"%,.0f".format(highTotal)} kg",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Reference Gross Range (at ~${formatMoneyFromKes(refPriceKes, currency)}/kg): " +
                                "${formatMoneyFromKes(estLowRevKes, currency)} – ${formatMoneyFromKes(estHighRevKes, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        val comparison = remember(crop) { YieldComparisonEngine.buildForCrop(crop) }
                        YieldComparisonChartCard(comparison = comparison)
                    }
                }
            }
        }
    }
}

@Composable
private fun YieldComparisonChartCard(comparison: YieldComparisonSeries) {
    val actualColor = MaterialTheme.colorScheme.primary
    val histColor = MaterialTheme.colorScheme.secondary
    val formulaColor = MaterialTheme.colorScheme.tertiary
    val aiColor = MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val actualVal = comparison.actualRecordedKg ?: 0.0
    val formulaMid = (comparison.formulaEstimateLowKg + comparison.formulaEstimateHighKg) / 2.0
    val maxVal = maxOf(actualVal, comparison.historicalBenchmarkKg, formulaMid, comparison.aiScenarioKg, 1.0).toFloat()

    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    Text("Yield Source Comparison (${comparison.cropName})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
        val barH = 11.dp.toPx()
        val gap = 7.dp.toPx()
        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        val rows = listOf(
            actualVal to actualColor,
            comparison.historicalBenchmarkKg to histColor,
            formulaMid to formulaColor,
            comparison.aiScenarioKg to aiColor
        )
        rows.forEachIndexed { idx, (value, color) ->
            val y = idx * (barH + gap)
            drawRoundRect(trackColor, Offset(0f, y), Size(size.width, barH), radius)
            val w = (size.width * (value.toFloat() / maxVal)).coerceIn(0f, size.width)
            if (value > 0) {
                drawRoundRect(color, Offset(0f, y), Size(w.coerceAtLeast(8f), barH), radius)
            }
        }
    }
    Text(
        "• Actual Recorded: " + (comparison.actualRecordedKg?.let { "${"%,.0f".format(it)} kg" } ?: "Not logged yet (tap Log kg / Water in Planner)"),
        style = MaterialTheme.typography.labelSmall,
        color = actualColor
    )
    Text("• Historical Benchmark Avg: ${"%,.0f".format(comparison.historicalBenchmarkKg)} kg", style = MaterialTheme.typography.labelSmall, color = histColor)
    Text(
        "• Formula Estimate Band: ${"%,.0f".format(comparison.formulaEstimateLowKg)} – ${"%,.0f".format(comparison.formulaEstimateHighKg)} kg",
        style = MaterialTheme.typography.labelSmall,
        color = formulaColor
    )
    Text("• AI Care Scenario (Illustrative): ${"%,.0f".format(comparison.aiScenarioKg)} kg", style = MaterialTheme.typography.labelSmall)
    comparison.waterEfficiencyKgPer1000L?.let { eff ->
        Text(
            "• Water Productivity: ${"%.2f".format(eff)} kg / 1,000 L (${"%,.0f".format(comparison.waterUsageLiters)} L used)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Text(comparison.formulaAssumptions, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(comparison.dataClassificationNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun benchmarkYieldForCrop(cropName: String): Triple<Double, Double, Double> {
    val c = cropName.lowercase()
    return when {
        "tomato" in c || "nyanya" in c -> Triple(6000.0, 12000.0, 55.0)
        "potato" in c || "viazi" in c -> Triple(4500.0, 9000.0, 42.0)
        "onion" in c || "kitunguu" in c -> Triple(5000.0, 10000.0, 65.0)
        "cabbage" in c -> Triple(7000.0, 14000.0, 28.0)
        "bean" in c || "maharagwe" in c -> Triple(450.0, 850.0, 115.0)
        "maize" in c || "mahindi" in c -> Triple(1100.0, 2200.0, 45.0)
        else -> Triple(800.0, 2000.0, 50.0)
    }
}

private data class EnterpriseBenchmark(
    val name: String,
    val cycle: String,
    val startupPerUnitKes: Double,
    val waterNeed: String,
    val riskProfile: String,
    val notes: String
)

@Composable
private fun EnterpriseComparisonSection(isSw: Boolean, currency: CurrencyOption) {
    val benchmarks = remember {
        listOf(
            EnterpriseBenchmark(
                "Dry Maize (1 Acre)",
                "4–5 months",
                36_000.0,
                "Moderate (Rainfed / Supplemental)",
                "Low-Moderate (Price swings at harvest)",
                "Lower capital per acre; storage prevents forced post-harvest selling."
            ),
            EnterpriseBenchmark(
                "Open-Field Tomatoes (0.5 Acre)",
                "3–4 months",
                68_000.0,
                "High (Consistent drip ideal)",
                "High (Blight, Tuta absoluta, perishability)",
                "Fast turnover and higher gross margin potential if disease & market timing are managed."
            ),
            EnterpriseBenchmark(
                "Bulb Onions (0.5 Acre)",
                "3.5–4 months",
                62_000.0,
                "Moderate-High (Dry finish needed)",
                "Moderate (Curing & import competition)",
                "Well-cured bulbs store 2–4 months to wait for better prices."
            ),
            EnterpriseBenchmark(
                "Improved Kienyeji Poultry (100 Birds)",
                "5–6 months to lay",
                75_000.0,
                "Low-Moderate (Clean drinkers)",
                "Moderate (Newcastle/Gumboro & feed cost)",
                "Daily egg cash flow once laying starts; feed represents ~70% of operating cost."
            ),
            EnterpriseBenchmark(
                "Zero-Grazing Dairy (1 Cow)",
                "Ongoing daily yield",
                145_000.0,
                "High (60–90 L/day/cow)",
                "Moderate (Mastitis, fodder shortage)",
                "Requires established Napier/Boma Rhodes fodder 3 months before cow arrival."
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = if (isSw) "Ulinganisho wa Miradi ya Kilimo" else "Enterprise Comparison (Illustrative Benchmarks)",
            subtitle = "Compare startup capital, cycle length, water dependence & risk before investing"
        )
        benchmarks.forEach { b ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(b.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TagPill(text = b.cycle)
                    }
                    Text(
                        "Indicative Startup Budget: ${formatMoneyFromKes(b.startupPerUnitKes, currency)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Water Need: ${b.waterNeed}", style = MaterialTheme.typography.bodySmall)
                    Text("Risk Profile: ${b.riskProfile}", style = MaterialTheme.typography.bodySmall)
                    Text(b.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CropProfitCalculator(isSw: Boolean, currency: CurrencyOption) {
    var acres by remember { mutableStateOf("1") }
    var landPrep by remember { mutableStateOf("6000") }
    var seedCost by remember { mutableStateOf("5500") }
    var nutritionCost by remember { mutableStateOf("11000") }
    var labourCost by remember { mutableStateOf("9000") }
    var transportCost by remember { mutableStateOf("4000") }
    var expectedUnits by remember { mutableStateOf("1800") }
    var pricePerUnit by remember { mutableStateOf("45") }

    val a = acres.toDoubleOrNull() ?: 0.0
    val costPerAcre = (landPrep.toDoubleOrNull() ?: 0.0) +
        (seedCost.toDoubleOrNull() ?: 0.0) +
        (nutritionCost.toDoubleOrNull() ?: 0.0) +
        (labourCost.toDoubleOrNull() ?: 0.0) +
        (transportCost.toDoubleOrNull() ?: 0.0)
    val totalCost = costPerAcre * a
    val yieldTotal = (expectedUnits.toDoubleOrNull() ?: 0.0) * a
    val revenue = yieldTotal * (pricePerUnit.toDoubleOrNull() ?: 0.0)
    val profit = revenue - totalCost
    val breakEvenPrice = if (yieldTotal > 0) totalCost / yieldTotal else 0.0
    val code = currency.code

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NumField(if (isSw) "Ukubwa (Ekari)" else "Area (Acres)", acres) { acres = it }
        NumField(if (isSw) "Maandalizi ya Shamba / Ekari ($code)" else "Land Prep / Acre ($code)", landPrep) { landPrep = it }
        NumField(if (isSw) "Mbegu / Ekari ($code)" else "Seeds / Seedlings / Acre ($code)", seedCost) { seedCost = it }
        NumField(if (isSw) "Mbolea & Ulinzi / Ekari ($code)" else "Fertilizer & Protection / Acre ($code)", nutritionCost) { nutritionCost = it }
        NumField(if (isSw) "Vibarua / Ekari ($code)" else "Labour / Acre ($code)", labourCost) { labourCost = it }
        NumField(if (isSw) "Usafiri & Magunia / Ekari ($code)" else "Harvest & Transport / Acre ($code)", transportCost) { transportCost = it }
        NumField(if (isSw) "Mavuno Yanayotarajiwa / Ekari (kg)" else "Expected Yield / Acre (kg)", expectedUnits) { expectedUnits = it }
        NumField(if (isSw) "Bei Inayokadiriwa / kg ($code)" else "Estimated Selling Price / kg ($code)", pricePerUnit) { pricePerUnit = it }

        ResultSummaryCard(
            title = "Estimated Crop Profit & Loss ($code)",
            rows = listOf(
                "Total Estimated Expenses" to formatEnteredCurrency(totalCost, currency),
                "Estimated Gross Revenue" to formatEnteredCurrency(revenue, currency),
                "Estimated Net Profit / Loss" to formatEnteredCurrency(profit, currency),
                "Break-even Price" to "$code ${"%.2f".format(breakEvenPrice)} / kg"
            ),
            isProfit = profit >= 0
        )
    }
}

@Composable
private fun StartupCalculator(isSw: Boolean, currency: CurrencyOption) {
    var lease by remember { mutableStateOf("25000") }
    var fencing by remember { mutableStateOf("35000") }
    var tools by remember { mutableStateOf("15000") }
    var waterSetup by remember { mutableStateOf("40000") }
    var workingCapital by remember { mutableStateOf("35000") }
    val total = (lease.toDoubleOrNull() ?: 0.0) + (fencing.toDoubleOrNull() ?: 0.0) +
        (tools.toDoubleOrNull() ?: 0.0) + (waterSetup.toDoubleOrNull() ?: 0.0) +
        (workingCapital.toDoubleOrNull() ?: 0.0)
    val reserve = total * 0.15
    val code = currency.code

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NumField("Land Lease / Preparation ($code)", lease) { lease = it }
        NumField("Fencing & Security ($code)", fencing) { fencing = it }
        NumField("Farm Tools & Protective Gear ($code)", tools) { tools = it }
        NumField("Water Tank / Borehole Connection ($code)", waterSetup) { waterSetup = it }
        NumField("First-Season Working Capital ($code)", workingCapital) { workingCapital = it }
        ResultSummaryCard(
            title = if (isSw) "Makadirio ya Mtaji wa Kuanzia ($code)" else "Estimated Startup Capital ($code)",
            rows = listOf(
                "Core Startup Budget" to formatEnteredCurrency(total, currency),
                "Recommended 15% Contingency" to formatEnteredCurrency(reserve, currency),
                "Total Capital Buffer" to formatEnteredCurrency(total + reserve, currency)
            ),
            isProfit = true
        )
    }
}

@Composable
private fun LivestockCalculator(isSw: Boolean, currency: CurrencyOption) {
    var headCount by remember { mutableStateOf("100") }
    var unitCost by remember { mutableStateOf("120") }
    var feedTotal by remember { mutableStateOf("45000") }
    var vetHousing by remember { mutableStateOf("12000") }
    var salePrice by remember { mutableStateOf("750") }
    var survivalPct by remember { mutableStateOf("92") }
    val code = currency.code

    val n = headCount.toDoubleOrNull() ?: 0.0
    val totalCost = n * (unitCost.toDoubleOrNull() ?: 0.0) + (feedTotal.toDoubleOrNull() ?: 0.0) + (vetHousing.toDoubleOrNull() ?: 0.0)
    val marketable = n * ((survivalPct.toDoubleOrNull() ?: 0.0) / 100.0)
    val revenue = marketable * (salePrice.toDoubleOrNull() ?: 0.0)
    val profit = revenue - totalCost

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NumField("Number of Animals / Birds", headCount) { headCount = it }
        NumField("Purchase Cost per Head / Chick ($code)", unitCost) { unitCost = it }
        NumField("Total Feed & Minerals Budget ($code)", feedTotal) { feedTotal = it }
        NumField("Housing, Bedding & Vet Budget ($code)", vetHousing) { vetHousing = it }
        NumField("Estimated Survival Rate (%)", survivalPct) { survivalPct = it }
        NumField("Estimated Sale Price per Head ($code)", salePrice) { salePrice = it }
        ResultSummaryCard(
            title = "Estimated Livestock Cycle Result ($code)",
            rows = listOf(
                "Total Estimated Cost" to formatEnteredCurrency(totalCost, currency),
                "Marketable Stock" to "${"%.0f".format(marketable)} head",
                "Estimated Revenue" to formatEnteredCurrency(revenue, currency),
                "Estimated Net Margin" to formatEnteredCurrency(profit, currency)
            ),
            isProfit = profit >= 0
        )
    }
}

@Composable
private fun GreenhouseCalculator(isSw: Boolean, currency: CurrencyOption) {
    var structureCost by remember { mutableStateOf("280000") }
    var dripAndTank by remember { mutableStateOf("65000") }
    var seasonalInputs by remember { mutableStateOf("55000") }
    var cycleRevenue by remember { mutableStateOf("180000") }
    val code = currency.code

    val capex = (structureCost.toDoubleOrNull() ?: 0.0) + (dripAndTank.toDoubleOrNull() ?: 0.0)
    val opex = seasonalInputs.toDoubleOrNull() ?: 0.0
    val rev = cycleRevenue.toDoubleOrNull() ?: 0.0
    val marginPerCycle = rev - opex
    val paybackCycles = if (marginPerCycle > 0) capex / marginPerCycle else 0.0

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NumField("Greenhouse Frame, Polythene & Net ($code)", structureCost) { structureCost = it }
        NumField("Drip Kit & Elevated Tank ($code)", dripAndTank) { dripAndTank = it }
        NumField("Seasonal Seed, Media & Labour ($code)", seasonalInputs) { seasonalInputs = it }
        NumField("Estimated Harvest Revenue / Cycle ($code)", cycleRevenue) { cycleRevenue = it }
        ResultSummaryCard(
            title = if (isSw) "Uwekezaji wa Greenhouse ($code)" else "Estimated Greenhouse Investment ($code)",
            rows = listOf(
                "Initial CapEx" to formatEnteredCurrency(capex, currency),
                "Estimated Margin / Cycle" to formatEnteredCurrency(marginPerCycle, currency),
                "Estimated Payback Cycles" to if (marginPerCycle > 0) "${"%.1f".format(paybackCycles)} seasons" else "Not profitable at inputs"
            ),
            isProfit = marginPerCycle > 0
        )
    }
}

@Composable
private fun IrrigationCalculator(isSw: Boolean, currency: CurrencyOption) {
    var kitCost by remember { mutableStateOf("45000") }
    var pumpCost by remember { mutableStateOf("35000") }
    var tankStand by remember { mutableStateOf("50000") }
    var monthlyFuelPower by remember { mutableStateOf("3500") }
    val code = currency.code
    val setup = (kitCost.toDoubleOrNull() ?: 0.0) + (pumpCost.toDoubleOrNull() ?: 0.0) + (tankStand.toDoubleOrNull() ?: 0.0)
    val annualOp = (monthlyFuelPower.toDoubleOrNull() ?: 0.0) * 12

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NumField("Drip Pipes, Emitters & Filter ($code)", kitCost) { kitCost = it }
        NumField("Solar / Fuel Water Pump ($code)", pumpCost) { pumpCost = it }
        NumField("Storage Tank & Stand ($code)", tankStand) { tankStand = it }
        NumField("Monthly Pumping Fuel / Maintenance ($code)", monthlyFuelPower) { monthlyFuelPower = it }
        ResultSummaryCard(
            title = if (isSw) "Gharama za Umwagiliaji ($code)" else "Estimated Irrigation Cost ($code)",
            rows = listOf(
                "Total Setup Investment" to formatEnteredCurrency(setup, currency),
                "Estimated Annual Operating Cost" to formatEnteredCurrency(annualOp, currency),
                "Year-1 Total Cash Outlay" to formatEnteredCurrency(setup + annualOp, currency)
            ),
            isProfit = true
        )
    }
}

@Composable
private fun NumField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ResultSummaryCard(
    title: String,
    rows: List<Pair<String, String>>,
    isProfit: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isProfit) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            rows.forEach { (k, v) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(k, style = MaterialTheme.typography.bodyMedium)
                    Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
