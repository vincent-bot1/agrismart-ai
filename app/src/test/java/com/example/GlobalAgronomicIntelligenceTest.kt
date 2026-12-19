package com.example

import com.example.data.ai.HybridNeonAiRepository
import com.example.data.catalog.AgronomicRiskEngine
import com.example.data.catalog.CropRecommenderEngine
import com.example.data.catalog.RecommendationInput
import com.example.data.catalog.SmartPlantingCalendarEngine
import com.example.data.catalog.YieldComparisonEngine
import com.example.data.local.AppLanguage
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmCropEntity
import com.example.data.local.FarmerProfile
import com.example.data.weather.DailyForecastPoint
import com.example.data.weather.GlobalFarmRegions
import com.example.data.weather.VerifiedWeatherReport
import com.example.data.weather.WeatherHazardIndicator
import com.example.i18n.AppStrings
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalAgronomicIntelligenceTest {

    private fun sampleWeather(
        minTempC: Double = 14.0,
        maxTempC: Double = 25.0,
        rainPerDayMm: Double = 3.0,
        humidityPct: Int = 65,
        hazards: List<WeatherHazardIndicator> = emptyList()
    ): VerifiedWeatherReport {
        val days = (1..7).map { idx ->
            DailyForecastPoint(
                date = "2026-04-0$idx",
                minTempC = minTempC,
                maxTempC = maxTempC,
                rainfallMm = rainPerDayMm,
                rainProbabilityPct = if (rainPerDayMm > 0) 60 else 10,
                windSpeedMaxKmh = 14.0,
                isHistorical = false
            )
        }
        return VerifiedWeatherReport(
            regionName = "Nakuru",
            country = "Kenya",
            providerName = "Open-Meteo",
            observationTime = "2026-04-01T08:00",
            lastUpdatedLabel = "08:00",
            latitude = -0.3031,
            longitude = 36.0800,
            elevationM = 1850.0,
            temperatureC = 21.0,
            humidityPct = humidityPct,
            precipitationMm = rainPerDayMm,
            windSpeedKmh = 12.0,
            windDirectionDeg = 120,
            cloudCoverPct = 40,
            conditionLabel = "Partly Cloudy",
            alerts = emptyList(),
            hazardIndicators = hazards,
            seasonalRecommendations = listOf("Monitor topsoil moisture prior to planting."),
            historicalDays = days.map { it.copy(isHistorical = true) },
            weeklyForecast = days,
            forecast14Days = days + days
        )
    }

    @Test
    fun plantingCalendarAdaptsByHemisphereMonsoonAndFrostHold() {
        val kenyaPlan = SmartPlantingCalendarEngine.generate(
            cropName = "Maize",
            country = "Kenya",
            region = "Nakuru",
            elevationM = 1850.0,
            weatherReport = sampleWeather()
        )
        assertTrue(kenyaPlan.primaryWindow.contains("Long Rains", ignoreCase = true))
        assertTrue(kenyaPlan.seasonalNotes.contains("1850"))
        assertTrue(kenyaPlan.risksAndUncertainties.contains("cannot guarantee", ignoreCase = true))

        val indiaPlan = SmartPlantingCalendarEngine.generate(
            cropName = "Rice",
            country = "India",
            region = "Pune"
        )
        assertTrue(indiaPlan.primaryWindow.contains("Kharif", ignoreCase = true))
        assertTrue(indiaPlan.alternativeWindow.contains("Rabi", ignoreCase = true))

        val brazilPlan = SmartPlantingCalendarEngine.generate(
            cropName = "Beans",
            country = "Brazil",
            region = "Londrina"
        )
        assertTrue(brazilPlan.primaryWindow.contains("Southern Spring", ignoreCase = true))

        val usFrostPlan = SmartPlantingCalendarEngine.generate(
            cropName = "Tomatoes",
            country = "United States",
            region = "Des Moines",
            weatherReport = sampleWeather(minTempC = 1.5, maxTempC = 12.0)
        )
        assertTrue(usFrostPlan.primaryWindow.contains("HOLD outdoors", ignoreCase = true))
    }

    @Test
    fun agronomicRiskEngineProduces5AxesAndSuitabilityMissingDataDisclosure() {
        val dryRainfedRisk = AgronomicRiskEngine.evaluate(
            cropName = "Tomatoes",
            country = "Kenya",
            region = "Machakos",
            soilType = "Unknown",
            waterAvailability = "Rainfed Only",
            budgetKes = 20_000.0,
            landSizeAcres = 1.0,
            experienceLevel = "Beginner",
            weatherReport = sampleWeather(rainPerDayMm = 0.2, humidityPct = 82)
        )
        assertEquals(5, dryRainfedRisk.axes.size)

        val irrigatedLoamRisk = AgronomicRiskEngine.evaluate(
            cropName = "Beans",
            country = "Kenya",
            region = "Nakuru",
            soilType = "Red Volcanic Loam",
            waterAvailability = "Drip Irrigation",
            budgetKes = 80_000.0,
            landSizeAcres = 1.0,
            experienceLevel = "Intermediate",
            weatherReport = sampleWeather(rainPerDayMm = 4.0, humidityPct = 60)
        )
        assertEquals(5, irrigatedLoamRisk.axes.size)
        assertTrue(dryRainfedRisk.overallScore > irrigatedLoamRisk.overallScore)
        assertTrue(dryRainfedRisk.uncertaintyNote.contains("Never treat scores as guaranteed", ignoreCase = true))

        val input = RecommendationInput(
            country = "Kenya",
            county = "Machakos",
            soilType = "Unknown",
            waterAvailability = "Rainfed Only",
            budgetKes = 40_000.0
        )
        val rec = CropRecommenderEngine.recommend(input).first()
        val detail = AgronomicRiskEngine.evaluateSuitability(
            rec = rec,
            input = input,
            elevationM = null,
            weatherReport = null
        )
        assertTrue(detail.missingDataDisclosure.contains("Lab soil test"))
        assertTrue(detail.missingDataDisclosure.contains("Exact plot elevation"))
        assertTrue(detail.missingDataDisclosure.contains("Live meteorological telemetry"))
        assertTrue(detail.educationalDisclaimer.contains("do not guarantee", ignoreCase = true))
    }

    @Test
    fun yieldComparisonEngineComputesWaterEfficiencyAndRanges() {
        val tomatoCrop = FarmCropEntity(
            cropName = "Tomatoes",
            variety = "Anna F1",
            plotName = "Greenhouse 1",
            areaAcres = 0.5,
            plantingDateMillis = 1_700_000_000_000L,
            expectedHarvestDays = 75,
            growthStage = "Harvesting",
            notes = "",
            irrigationMethod = "Drip Irrigation",
            status = "Harvested",
            waterUsageLiters = 20_000.0,
            actualYieldKg = 4_000.0
        )
        val series = YieldComparisonEngine.buildForCrop(tomatoCrop)
        assertEquals(4_000.0, series.actualRecordedKg ?: 0.0, 0.01)
        assertTrue(series.formulaEstimateLowKg <= series.formulaEstimateHighKg)
        assertTrue(series.historicalBenchmarkKg > 0.0)
        assertTrue(series.aiScenarioKg > 0.0)
        assertNotNull(series.waterEfficiencyKgPer1000L)
        assertEquals(200.0, series.waterEfficiencyKgPer1000L ?: 0.0, 0.01)
    }

    @Test
    fun globalRegionsCurrenciesAndAll7LanguagesAreSupported() = runTest {
        assertTrue(GlobalFarmRegions.curatedRegions.size >= 25)
        assertTrue(GlobalFarmRegions.supportedCountries.containsAll(listOf("Kenya", "United States", "India", "Brazil", "United Kingdom")))
        assertEquals(11, CurrencyOption.entries.size)
        assertEquals(7, AppLanguage.entries.size)

        val offlineGeo = GlobalFarmRegions.searchLocations("Eldoret")
        assertTrue(offlineGeo.any { it.name == "Eldoret" && it.country == "Kenya" })

        AppLanguage.entries.forEach { lang ->
            val strings = AppStrings.get(lang)
            assertTrue("Empty navHome for ${lang.code}", strings.navHome.isNotBlank())
            assertTrue("Empty safetyDisclaimer for ${lang.code}", strings.safetyDisclaimer.isNotBlank())
            assertEquals(lang, AppLanguage.fromCode(lang.code))
        }

        val repo = HybridNeonAiRepository(enableRemote = false)
        val frRes = repo.askFarmingAssistant(
            question = "Comment irriguer mes tomates?",
            profile = FarmerProfile(country = "France", region = "Toulouse", language = AppLanguage.FRENCH)
        )
        assertTrue(frRes.isPlaceholder)
        assertTrue(frRes.answer.isNotBlank())
    }
}
