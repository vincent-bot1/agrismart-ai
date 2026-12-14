package com.example.data.weather

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

object SupportedRegions {
    val list: List<AgriRegionCoord>
        get() = GlobalFarmRegions.curatedRegions

    fun findByName(name: String): AgriRegionCoord =
        list.firstOrNull {
            it.name.equals(name, ignoreCase = true) || it.country.equals(name, ignoreCase = true)
        } ?: list.first()
}

data class OpenMeteoResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val elevation: Double? = null,
    val current: CurrentWeatherDto? = null,
    val daily: DailyWeatherDto? = null
)

data class CurrentWeatherDto(
    val time: String = "",
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 0,
    @Json(name = "precipitation") val precipitationMm: Double = 0.0,
    @Json(name = "wind_speed_10m") val windSpeedKmh: Double = 0.0,
    @Json(name = "wind_direction_10m") val windDirectionDeg: Int? = null,
    @Json(name = "cloud_cover") val cloudCoverPct: Int? = null,
    @Json(name = "weather_code") val weatherCode: Int = 0
)

data class DailyWeatherDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m_max") val tempMax: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val tempMin: List<Double> = emptyList(),
    @Json(name = "precipitation_sum") val precipitationSum: List<Double> = emptyList(),
    @Json(name = "precipitation_probability_max") val precipitationProbMax: List<Int> = emptyList(),
    @Json(name = "wind_speed_10m_max") val windSpeedMax: List<Double> = emptyList()
)

interface OpenMeteoService {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,wind_direction_10m,cloud_cover,weather_code",
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max,wind_speed_10m_max",
        @Query("timezone") timezone: String = "auto",
        @Query("past_days") pastDays: Int = 7,
        @Query("forecast_days") forecastDays: Int = 14
    ): OpenMeteoResponse
}

data class DailyForecastPoint(
    val date: String,
    val minTempC: Double,
    val maxTempC: Double,
    val rainfallMm: Double,
    val rainProbabilityPct: Int,
    val windSpeedMaxKmh: Double = 0.0,
    val isHistorical: Boolean = false
)

data class WeatherHazardIndicator(
    val alertType: String,
    val severity: String, // low | moderate | high
    val title: String,
    val guidance: String,
    val uncertaintyNote: String
)

data class VerifiedWeatherReport(
    val regionName: String,
    val country: String,
    val providerName: String,
    val observationTime: String,
    val lastUpdatedLabel: String,
    val latitude: Double,
    val longitude: Double,
    val elevationM: Double?,
    val temperatureC: Double,
    val humidityPct: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int?,
    val cloudCoverPct: Int?,
    val conditionLabel: String,
    val alerts: List<String>,
    val hazardIndicators: List<WeatherHazardIndicator>,
    val seasonalRecommendations: List<String>,
    val historicalDays: List<DailyForecastPoint>,
    val weeklyForecast: List<DailyForecastPoint>,
    val forecast14Days: List<DailyForecastPoint>
)

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Verified(val report: VerifiedWeatherReport) : WeatherUiState
    data class Unavailable(val reason: String, val regionName: String) : WeatherUiState
}

class WeatherRepository {
    private val service: OpenMeteoService by lazy {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoService::class.java)
    }

    suspend fun searchGlobalLocations(query: String): List<GeoSearchResult> =
        GlobalFarmRegions.searchLocations(query)

    suspend fun fetchVerifiedWeather(
        regionName: String,
        isSwahili: Boolean,
        customCoord: AgriRegionCoord? = null
    ): WeatherUiState = withContext(Dispatchers.IO) {
        val coord = customCoord ?: SupportedRegions.findByName(regionName)
        try {
            val resp = service.getForecast(coord.latitude, coord.longitude)
            val current = resp.current ?: return@withContext WeatherUiState.Unavailable(
                if (isSwahili) "Hakuna data ya sasa kutoka mtoa huduma." else "No current observation returned by weather provider.",
                coord.name
            )

            val daily = resp.daily
            val allPoints = buildList {
                val count = daily?.time?.size ?: 0
                for (i in 0 until count) {
                    val isPast = i < 7 && count > 7
                    add(
                        DailyForecastPoint(
                            date = daily?.time?.getOrNull(i).orEmpty(),
                            minTempC = daily?.tempMin?.getOrNull(i) ?: 0.0,
                            maxTempC = daily?.tempMax?.getOrNull(i) ?: 0.0,
                            rainfallMm = daily?.precipitationSum?.getOrNull(i) ?: 0.0,
                            rainProbabilityPct = daily?.precipitationProbMax?.getOrNull(i) ?: 0,
                            windSpeedMaxKmh = daily?.windSpeedMax?.getOrNull(i) ?: 0.0,
                            isHistorical = isPast
                        )
                    )
                }
            }
            val historical = allPoints.filter { it.isHistorical }
            val futureAll = allPoints.filter { !it.isHistorical }
            val weekly = futureAll.take(7)

            val hazardIndicators = evaluateHazards(
                region = coord.name,
                currentTemp = current.temperature2m,
                humidityPct = current.relativeHumidity2m,
                historical = historical,
                forecast = weekly,
                isSwahili = isSwahili
            )
            val alerts = hazardIndicators.map { "${it.title}: ${it.guidance} (${it.uncertaintyNote})" }

            val total7DayRain = weekly.sumOf { it.rainfallMm }
            val recs = buildList {
                if (total7DayRain >= 20.0) {
                    add(
                        if (isSwahili) "Unyevu unafaa kwa maandalizi ya upandaji au kuweka mbolea ya kukuzia baada ya udongo kulowa."
                        else "Upcoming moisture supports planting preparation and top-dressing once topsoil is moist (avoid waterlogged fields)."
                    )
                } else {
                    add(
                        if (isSwahili) "Mvua ni ndogo wiki hii; hakikisha hifadhi ya maji ya umwagiliaji kwa mazao ya mboga."
                        else "Low rainfall expected this week; prioritize water-conserving mulch and scheduled irrigation for high-value crops."
                    )
                }
                add(
                    if (isSwahili) "Kasi ya upepo ni ${current.windSpeedKmh} km/h: chagua saa tulivu asubuhi kwa shughuli yoyote ya shambani."
                    else "Wind speed is ${current.windSpeedKmh} km/h: calm early-morning windows are best for field operations and pollinator safety."
                )
            }

            WeatherUiState.Verified(
                VerifiedWeatherReport(
                    regionName = coord.name,
                    country = coord.country,
                    providerName = "Open-Meteo Live & Historical Forecast",
                    observationTime = current.time,
                    lastUpdatedLabel = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date()),
                    latitude = resp.latitude,
                    longitude = resp.longitude,
                    elevationM = resp.elevation ?: coord.typicalElevationM,
                    temperatureC = current.temperature2m,
                    humidityPct = current.relativeHumidity2m,
                    precipitationMm = current.precipitationMm,
                    windSpeedKmh = current.windSpeedKmh,
                    windDirectionDeg = current.windDirectionDeg,
                    cloudCoverPct = current.cloudCoverPct,
                    conditionLabel = mapWeatherCode(current.weatherCode, isSwahili),
                    alerts = alerts,
                    hazardIndicators = hazardIndicators,
                    seasonalRecommendations = recs,
                    historicalDays = historical,
                    weeklyForecast = weekly,
                    forecast14Days = futureAll
                )
            )
        } catch (e: Exception) {
            WeatherUiState.Unavailable(
                reason = if (isSwahili) {
                    "Imeshindikana kupata hali ya hewa ya moja kwa moja (${e.localizedMessage ?: "hakuna mtandao"}). Hatubuni data ya hewa ya uongo."
                } else {
                    "Unable to reach verified weather provider (${e.localizedMessage ?: "offline"}). Live weather is never fabricated."
                },
                regionName = coord.name
            )
        }
    }

    companion object {
        fun evaluateHazards(
            region: String,
            currentTemp: Double,
            humidityPct: Int,
            historical: List<DailyForecastPoint>,
            forecast: List<DailyForecastPoint>,
            isSwahili: Boolean = false
        ): List<WeatherHazardIndicator> {
            val pastRain = historical.sumOf { it.rainfallMm }
            val futureRain = forecast.sumOf { it.rainfallMm }
            val maxTemp = forecast.maxOfOrNull { it.maxTempC } ?: currentTemp
            val minTemp = forecast.minOfOrNull { it.minTempC } ?: currentTemp
            val maxWind = forecast.maxOfOrNull { it.windSpeedMaxKmh } ?: 0.0
            val maxProb = forecast.maxOfOrNull { it.rainProbabilityPct } ?: 0

            val list = mutableListOf<WeatherHazardIndicator>()
            if (pastRain < 4.0 && futureRain < 6.0 && maxTemp >= 28.0) {
                list += WeatherHazardIndicator(
                    alertType = "drought_dry_spell",
                    severity = if (maxTemp >= 32.0) "high" else "moderate",
                    title = if (isSwahili) "Tahadhari ya Ukame ($region)" else "Prolonged Dry Spell Watch ($region)",
                    guidance = if (isSwahili) {
                        "Mvua ya siku 7 zilizopita (${"%.1f".format(pastRain)} mm) na zijazo (${"%.1f".format(futureRain)} mm) ni ndogo. Weka matandazo na mwagilia asubuhi mapema."
                    } else {
                        "Observed rain (${"%.1f".format(pastRain)} mm) + 7-day forecast (${"%.1f".format(futureRain)} mm) remain very low. Mulch root zones and shift irrigation to early morning."
                    },
                    uncertaintyNote = "Soil moisture varies by texture and shade; check topsoil at 10 cm."
                )
            }
            if (futureRain >= 60.0 || maxProb >= 80) {
                list += WeatherHazardIndicator(
                    alertType = "excess_rain_flood",
                    severity = if (futureRain >= 100.0) "high" else "moderate",
                    title = if (isSwahili) "Mvua Kubwa & Mafuriko ($region)" else "Excess Rain & Waterlogging Risk ($region)",
                    guidance = if (isSwahili) {
                        "Takriban ${"%.1f".format(futureRain)} mm za mvua zinatarajiwa. Safisha mifereji ya maji na epuka kunyunyizia dawa kabla ya mvua."
                    } else {
                        "Projected ~${"%.1f".format(futureRain)} mm rain over 7 days. Clear drainage furrows, delay foliar sprays, and watch low plots for waterlogging."
                    },
                    uncertaintyNote = "Convective storm totals can vary sharply across neighboring ridges."
                )
            }
            if (maxTemp >= 33.0) {
                list += WeatherHazardIndicator(
                    alertType = "heat_stress",
                    severity = if (maxTemp >= 37.0) "high" else "moderate",
                    title = if (isSwahili) "Hatari ya Joto Kali ($region)" else "Heat Stress Indicator ($region)",
                    guidance = "Peak forecast reaches ${"%.1f".format(maxTemp)}°C. Shade tender nurseries, hydrate livestock, and mulch around flowering crops.",
                    uncertaintyNote = "Microclimate canopy temperatures can differ 2–4°C from station estimates."
                )
            }
            if (minTemp <= 4.0) {
                list += WeatherHazardIndicator(
                    alertType = "frost_risk",
                    severity = if (minTemp <= 1.0) "high" else "moderate",
                    title = "Frost / Cold Night Risk ($region)",
                    guidance = "Minimum temperature drops near ${"%.1f".format(minTemp)}°C. Cover frost-sensitive seedlings overnight and avoid cold-air valley pockets.",
                    uncertaintyNote = "Clear calm nights increase ground radiation frost risk beyond forecast air temp."
                )
            }
            if (maxWind >= 40.0) {
                list += WeatherHazardIndicator(
                    alertType = "strong_wind",
                    severity = if (maxWind >= 55.0) "high" else "moderate",
                    title = "Strong Wind Advisory ($region)",
                    guidance = "Gusts up to ${"%.0f".format(maxWind)} km/h forecast. Inspect stakes, trellises, greenhouse vents, and skip spraying during windy hours.",
                    uncertaintyNote = "Open hillsides experience stronger gusts than sheltered valleys."
                )
            }
            if (humidityPct >= 80) {
                list += WeatherHazardIndicator(
                    alertType = "unusual_pattern",
                    severity = "moderate",
                    title = if (isSwahili) "Unyevu Mkubwa wa Ukungu ($region)" else "Fungal Blight Humidity Window ($region)",
                    guidance = if (isSwahili) {
                        "Unyevu wa hewa ($humidityPct%) unaweza kuongeza ukungu. Kagua nyanya na viazi asubuhi."
                    } else {
                        "Relative humidity ($humidityPct%) favors fungal leaf diseases. Increase spacing airflow and scout tomatoes/potatoes early."
                    },
                    uncertaintyNote = "Disease development also depends on variety resistance and leaf wetness duration."
                )
            }
            return list
        }
    }

    private fun mapWeatherCode(code: Int, isSw: Boolean): String = when (code) {
        0 -> if (isSw) "Anga Safi" else "Clear Sky"
        1, 2, 3 -> if (isSw) "Mawingu Kiasi" else "Partly Cloudy"
        45, 48 -> if (isSw) "Ukungu" else "Foggy"
        51, 53, 55 -> if (isSw) "Manyunyu" else "Light Drizzle"
        61, 63, 65 -> if (isSw) "Mvua" else "Rain"
        80, 81, 82 -> if (isSw) "Mvua ya Msimu" else "Rain Showers"
        95, 96, 99 -> if (isSw) "Mvua na Radi" else "Thunderstorms"
        else -> if (isSw) "Hali ya Kawaida" else "Fair Conditions"
    }
}
