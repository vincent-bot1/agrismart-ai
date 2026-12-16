package com.example.data.catalog

import com.example.data.local.CropHarvestEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmIncomeSaleEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class CropPerformanceRow(
    val cropName: String,
    val recordedIncomeKes: Double,
    val recordedExpensesKes: Double,
    val netKes: Double,
    val harvestedKg: Double
)

data class FarmPerformanceRow(
    val farmName: String,
    val recordedIncomeKes: Double,
    val recordedExpensesKes: Double,
    val netKes: Double,
    val harvestedKg: Double
)

data class SeasonComparisonRow(
    val seasonLabel: String,
    val totalHarvestKg: Double,
    val totalLossKg: Double,
    val plotCount: Int
)

data class FarmProfitabilitySummary(
    val totalExpensesKes: Double,
    val totalIncomeKes: Double,
    val grossMarginPct: Double?,
    val netOperatingResultKes: Double,
    val costPerUnitProducedKes: Double?,
    val revenuePerUnitSoldKes: Double?,
    val totalYieldKg: Double,
    val totalPostHarvestLossKg: Double,
    val totalUnitsSold: Double,
    val isConfirmedProfit: Boolean,
    val incompleteDataWarnings: List<String>,
    val formulaDisclosure: String,
    val expensesByCategory: List<Pair<String, Double>>,
    val incomeByCategory: List<Pair<String, Double>>,
    val monthlyNetSeries: List<Pair<String, Double>>,
    val cropPerformance: List<CropPerformanceRow>,
    val farmPerformance: List<FarmPerformanceRow>,
    val seasonComparisons: List<SeasonComparisonRow>,
    val currencyRateDisclaimer: String = FarmManagementCatalog.CURRENCY_RATE_NOTE
)

data class HarvestForecastEstimate(
    val cropName: String,
    val areaAcres: Double,
    val baselineLowKg: Double,
    val baselineMidKg: Double,
    val baselineHighKg: Double,
    val historicalAverageKgPerAcre: Double?,
    val assumptions: String
)

object FarmAnalyticsEngine {

    fun computeProfitabilityAnalytics(
        financials: List<FarmFinancialEntity>,
        incomeSales: List<FarmIncomeSaleEntity>,
        harvests: List<CropHarvestEntity>,
        crops: List<FarmCropEntity>
    ): FarmProfitabilitySummary {
        val expenses = financials.filter { it.type == "EXPENSE" }
        val legacyIncome = financials.filter { it.type == "INCOME" }

        val totalExpenses = expenses.sumOf { it.amountKes }
        val salesTotal = incomeSales.sumOf { it.totalAmountKes }
        val legacyTotal = legacyIncome.sumOf { it.amountKes }
        val totalIncome = salesTotal + legacyTotal
        val netResult = totalIncome - totalExpenses
        val grossMarginPct = if (totalIncome > 0.0) {
            ((totalIncome - totalExpenses) / totalIncome) * 100.0
        } else null

        val harvestKgFromRecords = harvests.sumOf { it.actualYieldKg ?: 0.0 }
        val harvestKgFromCrops = crops.sumOf { it.actualYieldKg ?: 0.0 }
        val totalYieldKg = if (harvestKgFromRecords > 0.0) harvestKgFromRecords else harvestKgFromCrops
        val totalLossKg = harvests.sumOf { it.postHarvestLossKg }
        val totalUnitsSold = incomeSales.sumOf { it.quantity }

        val costPerUnit = if (totalYieldKg > 0.0 && totalExpenses > 0.0) totalExpenses / totalYieldKg else null
        val revenuePerUnit = if (totalUnitsSold > 0.0 && salesTotal > 0.0) salesTotal / totalUnitsSold else null

        val warnings = buildList {
            if (expenses.isEmpty()) add("No expense records logged yet — operating cost is incomplete.")
            if (incomeSales.isEmpty() && legacyIncome.isEmpty()) add("No income or sales records logged yet — revenue is incomplete.")
            if (totalYieldKg <= 0.0) add("No actual harvest yields recorded yet — cost per unit produced cannot be verified.")
            if (expenses.any { it.cropOrActivity.isBlank() } && crops.isNotEmpty()) {
                add("Some expenses are not tagged to a crop or enterprise — crop profitability split is approximate.")
            }
        }

        val expensesByCat = expenses
            .groupBy { it.category.ifBlank { "Other expenses" } }
            .mapValues { (_, list) -> list.sumOf { it.amountKes } }
            .toList()
            .sortedByDescending { it.second }

        val incomeByCat = buildMap<String, Double> {
            incomeSales.forEach { s ->
                val cat = s.saleCategory.ifBlank { "Crop Sale" }
                put(cat, (get(cat) ?: 0.0) + s.totalAmountKes)
            }
            legacyIncome.forEach { l ->
                val cat = l.category.ifBlank { "Other Farm Income" }
                put(cat, (get(cat) ?: 0.0) + l.amountKes)
            }
        }.toList().sortedByDescending { it.second }

        val monthFmt = SimpleDateFormat("MMM yy", Locale.US)
        val monthlyBuckets = linkedMapOf<String, Double>()
        expenses.forEach { e ->
            val key = monthFmt.format(Date(e.dateMillis))
            monthlyBuckets[key] = (monthlyBuckets[key] ?: 0.0) - e.amountKes
        }
        incomeSales.forEach { s ->
            val key = monthFmt.format(Date(s.saleDateMillis))
            monthlyBuckets[key] = (monthlyBuckets[key] ?: 0.0) + s.totalAmountKes
        }
        legacyIncome.forEach { l ->
            val key = monthFmt.format(Date(l.dateMillis))
            monthlyBuckets[key] = (monthlyBuckets[key] ?: 0.0) + l.amountKes
        }

        val allCropNames = (crops.map { it.cropName } + harvests.map { it.cropName } +
            incomeSales.filter { it.saleCategory == "Crop Sale" }.map { it.itemName } +
            expenses.mapNotNull { it.cropOrActivity.takeIf(String::isNotBlank) })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        val cropRows = allCropNames.map { crop ->
            val inc = incomeSales.filter { it.itemName.contains(crop, ignoreCase = true) }.sumOf { it.totalAmountKes } +
                legacyIncome.filter { it.title.contains(crop, ignoreCase = true) }.sumOf { it.amountKes }
            val exp = expenses.filter {
                it.cropOrActivity.equals(crop, ignoreCase = true) || it.title.contains(crop, ignoreCase = true)
            }.sumOf { it.amountKes }
            val kg = harvests.filter { it.cropName.equals(crop, ignoreCase = true) }.sumOf { it.actualYieldKg ?: 0.0 }
                .takeIf { it > 0.0 } ?: crops.filter { it.cropName.equals(crop, ignoreCase = true) }.sumOf { it.actualYieldKg ?: 0.0 }
            CropPerformanceRow(crop, inc, exp, inc - exp, kg)
        }.sortedByDescending { it.recordedIncomeKes + it.recordedExpensesKes }

        val allFarmNames = (expenses.map { it.farmName } + incomeSales.map { it.farmName } + harvests.map { it.farmName })
            .map { it.ifBlank { "Main Farm" } }
            .distinct()
            .ifEmpty { listOf("Main Farm") }

        val farmRows = allFarmNames.map { fName ->
            val inc = incomeSales.filter { it.farmName.ifBlank { "Main Farm" }.equals(fName, ignoreCase = true) }
                .sumOf { it.totalAmountKes }
            val exp = expenses.filter { it.farmName.ifBlank { "Main Farm" }.equals(fName, ignoreCase = true) }
                .sumOf { it.amountKes }
            val kg = harvests.filter { it.farmName.ifBlank { "Main Farm" }.equals(fName, ignoreCase = true) }
                .sumOf { it.actualYieldKg ?: 0.0 }
            FarmPerformanceRow(fName, inc, exp, inc - exp, kg)
        }

        val seasonRows = harvests
            .groupBy { it.seasonLabel.ifBlank { "Current Season" } }
            .map { (season, list) ->
                SeasonComparisonRow(
                    seasonLabel = season,
                    totalHarvestKg = list.sumOf { it.actualYieldKg ?: 0.0 },
                    totalLossKg = list.sumOf { it.postHarvestLossKg },
                    plotCount = list.size
                )
            }

        return FarmProfitabilitySummary(
            totalExpensesKes = totalExpenses,
            totalIncomeKes = totalIncome,
            grossMarginPct = grossMarginPct,
            netOperatingResultKes = netResult,
            costPerUnitProducedKes = costPerUnit,
            revenuePerUnitSoldKes = revenuePerUnit,
            totalYieldKg = totalYieldKg,
            totalPostHarvestLossKg = totalLossKg,
            totalUnitsSold = totalUnitsSold,
            isConfirmedProfit = warnings.isEmpty(),
            incompleteDataWarnings = warnings,
            formulaDisclosure = "Net Operating Result = Recorded Income - Recorded Expenses. Gross Margin % = (Net / Income) * 100. Cost/unit = Total Recorded Expenses / Total Harvested kg.",
            expensesByCategory = expensesByCat,
            incomeByCategory = incomeByCat,
            monthlyNetSeries = monthlyBuckets.toList().takeLast(6),
            cropPerformance = cropRows,
            farmPerformance = farmRows,
            seasonComparisons = seasonRows
        )
    }

    fun forecastHarvestRange(
        cropName: String,
        areaAcres: Double,
        historicalHarvests: List<CropHarvestEntity>
    ): HarvestForecastEstimate {
        val safeAcres = areaAcres.coerceAtLeast(0.05)
        val matching = historicalHarvests.filter {
            it.cropName.equals(cropName, ignoreCase = true) && (it.actualYieldKg ?: 0.0) > 0.0 && it.areaAcres > 0.0
        }
        val histAvgPerAcre = if (matching.isNotEmpty()) {
            matching.sumOf { it.actualYieldKg ?: 0.0 } / matching.sumOf { it.areaAcres }
        } else null

        val refPerAcre = histAvgPerAcre ?: when {
            "tomato" in cropName.lowercase() -> 9000.0
            "potato" in cropName.lowercase() -> 6500.0
            "cabbage" in cropName.lowercase() -> 11000.0
            "onion" in cropName.lowercase() -> 6000.0
            "maize" in cropName.lowercase() -> 1600.0
            "bean" in cropName.lowercase() -> 750.0
            "rice" in cropName.lowercase() -> 2000.0
            "wheat" in cropName.lowercase() -> 1400.0
            else -> 1500.0
        }

        val mid = (refPerAcre * safeAcres).roundToInt().toDouble()
        val low = (mid * 0.72).roundToInt().toDouble()
        val high = (mid * 1.22).roundToInt().toDouble()
        val basis = if (histAvgPerAcre != null) {
            "Calculated using your own ${matching.size} recorded harvest(s) averaging ${histAvgPerAcre.roundToInt()} kg/acre (-28% weather risk to +22% optimal band)."
        } else {
            "No past harvest recorded for $cropName yet; using smallholder reference baseline (${refPerAcre.roundToInt()} kg/acre, -28% to +22% band). Forecast is an estimate, not a guarantee."
        }

        return HarvestForecastEstimate(
            cropName = cropName,
            areaAcres = safeAcres,
            baselineLowKg = low,
            baselineMidKg = mid,
            baselineHighKg = high,
            historicalAverageKgPerAcre = histAvgPerAcre,
            assumptions = basis
        )
    }
}
