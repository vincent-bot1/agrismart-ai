package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.FarmAnalyticsEngine
import com.example.data.catalog.FarmManagementCatalog
import com.example.data.catalog.LandUnit
import com.example.data.local.AgriDatabase
import com.example.data.local.AssetMaintenanceEntity
import com.example.data.local.CropHarvestEntity
import com.example.data.local.FarmAssetEntity
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmIncomeSaleEntity
import com.example.data.local.FarmPlotEntity
import com.example.data.local.IrrigationLogEntity
import com.example.data.local.SoilTestEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartFarmManagementTest {

    private lateinit var db: AgriDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AgriDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun landUnitConversionsRoundTripAccurately() {
        val oneHaInAcres = LandUnit.HECTARES.toAcres(1.0)
        assertEquals(2.47105, oneHaInAcres, 0.001)
        assertEquals(1.0, LandUnit.HECTARES.fromAcres(oneHaInAcres), 0.001)

        val acreInSqM = LandUnit.SQUARE_METRES.fromAcres(1.0)
        assertEquals(4046.8564, acreInSqM, 0.1)
        assertEquals(1.0, LandUnit.SQUARE_METRES.toAcres(acreInSqM), 0.001)
    }

    @Test
    fun rotationSuggestionEncouragesFamilyShiftWithRegionalCaveat() {
        val advice = FarmManagementCatalog.suggestCropRotation(
            currentCrop = "Tomatoes",
            previousCrop = "Potatoes",
            soilType = "Red Volcanic Loam",
            climateOrWater = "Drip Irrigation",
            regionCountry = "Nakuru, Kenya"
        )
        assertEquals("Solanaceae", advice.currentFamily)
        assertTrue(advice.rationale.contains("Consecutive Solanaceae"))
        assertTrue(advice.recommendedNextCrops.isNotEmpty())
        assertTrue(advice.regionalCaveat.contains("Nakuru, Kenya"))
    }

    @Test
    fun irrigationEstimateLabelsNonSensorEstimateAndSkipsWaterloggedSoil() {
        val dryEstimate = FarmManagementCatalog.estimateIrrigationNeed(
            cropName = "Tomatoes",
            growthStage = "Flowering / Podding",
            soilType = "Sandy Loam",
            plotSizeAcres = 1.0,
            irrigationMethod = "Drip",
            recentRainfallMm = 0.0,
            forecastRain7dMm = 5.0,
            farmerMoistureObservation = "Dry / Dusty"
        )
        assertTrue(dryEstimate.classificationLabel.contains("Not a Live Soil Sensor Reading"))
        assertTrue(dryEstimate.estimatedLitersPerApplication > 0.0)
        assertTrue(dryEstimate.assumptionsSummary.contains("Drip efficiency"))

        val wetEstimate = FarmManagementCatalog.estimateIrrigationNeed(
            cropName = "Tomatoes",
            growthStage = "Flowering / Podding",
            soilType = "Clay",
            plotSizeAcres = 1.0,
            irrigationMethod = "Drip",
            recentRainfallMm = 25.0,
            forecastRain7dMm = 40.0,
            farmerMoistureObservation = "Wet / Waterlogged"
        )
        assertEquals(0.0, wetEstimate.estimatedLitersPerApplication, 0.01)
        assertTrue(wetEstimate.waterSavingTips.any { it.contains("waterlogged", ignoreCase = true) })
    }

    @Test
    fun soilInterpretationFlagsMissingLabDataAndAvoidsDosages() {
        val interp = FarmManagementCatalog.interpretSoilRecord(
            soilType = "Sandy Loam",
            phValue = null,
            organicMatterPct = null,
            labTested = false,
            nitrogenLevel = "Not tested",
            phosphorusLevel = "Not tested",
            potassiumLevel = "Not tested"
        )
        assertEquals("pH Not Measured", interp.phBandLabel)
        assertNotNull(interp.missingDataNote)
        assertTrue(interp.missingDataNote!!.contains("NOT equivalent to laboratory soil testing"))
        assertTrue(interp.labTestRecommendation.contains("accredited soil lab", ignoreCase = true))
        assertTrue(interp.safetyDisclaimer.contains("does not prescribe chemical or fertilizer dosage", ignoreCase = true))
        val dosageRegex = Regex("\\b\\d+\\s*(kg/ha|kg/acre|g/plant|ml/l)\\b", RegexOption.IGNORE_CASE)
        assertFalse(dosageRegex.containsMatchIn(interp.summary + interp.conservationPractices.joinToString()))
    }

    @Test
    fun profitabilityAnalyticsMarksPartialRecordsAsUnconfirmedProfit() {
        val expenses = listOf(
            FarmFinancialEntity(
                type = "EXPENSE",
                category = "Seeds",
                title = "Tomato Seeds",
                amountKes = 4000.0,
                dateMillis = System.currentTimeMillis(),
                farmName = "Plot Farm",
                cropOrActivity = "Tomatoes"
            )
        )
        val partialSummary = FarmAnalyticsEngine.computeProfitabilityAnalytics(
            financials = expenses,
            incomeSales = emptyList(),
            harvests = emptyList(),
            crops = emptyList()
        )
        assertFalse(partialSummary.isConfirmedProfit)
        assertTrue(partialSummary.incompleteDataWarnings.any { it.contains("No income or sales", ignoreCase = true) })
        assertTrue(partialSummary.incompleteDataWarnings.any { it.contains("No actual harvest yields", ignoreCase = true) })

        val completeSummary = FarmAnalyticsEngine.computeProfitabilityAnalytics(
            financials = expenses,
            incomeSales = listOf(
                FarmIncomeSaleEntity(
                    farmName = "Plot Farm",
                    saleCategory = "Crop Sale",
                    itemName = "Tomatoes",
                    quantity = 500.0,
                    unit = "kg",
                    unitPriceKes = 60.0,
                    totalAmountKes = 30000.0
                )
            ),
            harvests = listOf(
                CropHarvestEntity(
                    farmName = "Plot Farm",
                    plotName = "Block A",
                    cropName = "Tomatoes",
                    seasonLabel = "2026 Long Rains",
                    areaAcres = 0.5,
                    expectedYieldKg = 600.0,
                    actualYieldKg = 550.0,
                    postHarvestLossKg = 25.0
                )
            ),
            crops = emptyList<FarmCropEntity>()
        )
        assertTrue(completeSummary.isConfirmedProfit)
        assertEquals(30000.0, completeSummary.totalIncomeKes, 0.01)
        assertEquals(4000.0, completeSummary.totalExpensesKes, 0.01)
        assertEquals(26000.0, completeSummary.netOperatingResultKes, 0.01)
        assertEquals(4000.0 / 550.0, completeSummary.costPerUnitProducedKes ?: 0.0, 0.01)
    }

    @Test
    fun roomV7DaosPersistPlotsIrrigationSoilSalesHarvestsAndAssets() = runTest {
        db.farmPlotDao().insert(
            FarmPlotEntity(
                farmName = "Highland Farm",
                plotName = "Terrace 1",
                plotCode = "T-01",
                sizeValue = 1.5,
                sizeUnit = "Acres",
                sizeAcres = 1.5,
                currentCrop = "Maize"
            )
        )
        assertEquals(1, db.farmPlotDao().observeAll().first().size)

        db.irrigationLogDao().insert(
            IrrigationLogEntity(
                farmName = "Highland Farm",
                plotName = "Terrace 1",
                cropName = "Maize",
                waterAppliedLiters = 1200.0,
                durationMinutes = 40
            )
        )
        assertEquals(1, db.irrigationLogDao().observeAll().first().size)

        db.soilTestDao().insert(
            SoilTestEntity(
                farmName = "Highland Farm",
                plotName = "Terrace 1",
                soilType = "Red Volcanic Loam",
                phValue = 6.3,
                labTested = true,
                labOrSourceName = "Cropnuts Lab"
            )
        )
        assertEquals(1, db.soilTestDao().observeAll().first().size)

        db.farmIncomeSaleDao().insert(
            FarmIncomeSaleEntity(
                farmName = "Highland Farm",
                saleCategory = "Milk Sale",
                itemName = "Fresh Milk",
                quantity = 80.0,
                unit = "L",
                unitPriceKes = 55.0,
                totalAmountKes = 4400.0
            )
        )
        assertEquals(4400.0, db.farmIncomeSaleDao().observeAll().first().first().totalAmountKes, 0.01)

        db.cropHarvestDao().insert(
            CropHarvestEntity(
                farmName = "Highland Farm",
                plotName = "Terrace 1",
                cropName = "Maize",
                actualYieldKg = 1400.0,
                postHarvestLossKg = 30.0
            )
        )
        assertEquals(1400.0, db.cropHarvestDao().observeAll().first().first().actualYieldKg ?: 0.0, 0.01)

        val assetId = db.farmAssetDao().insert(
            FarmAssetEntity(
                assetName = "Solar Drip Pump",
                assetCategory = "Irrigation Equipment",
                assignedFarmName = "Highland Farm",
                purchaseCostKes = 35000.0
            )
        )
        db.assetMaintenanceDao().insert(
            AssetMaintenanceEntity(
                assetId = assetId,
                serviceType = "Filter Flush",
                costKes = 500.0
            )
        )
        assertEquals(1, db.farmAssetDao().observeAll().first().size)
        assertEquals(1, db.assetMaintenanceDao().observeAll().first().size)
    }
}
