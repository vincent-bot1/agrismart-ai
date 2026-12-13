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

data class AgriRegionCoord(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

object SupportedRegions {
    val list = listOf(
        AgriRegionCoord("Nakuru", "Kenya", -0.3031, 36.0800),
        AgriRegionCoord("Nairobi", "Kenya", -1.2921, 36.8219),
        AgriRegionCoord("Eldoret", "Kenya", 0.5143, 35.2698),
        AgriRegionCoord("Kisumu", "Kenya", -0.0917, 34.7680),
        AgriRegionCoord("Nyeri", "Kenya", -0.4197, 36.9553),
        AgriRegionCoord("Meru", "Kenya", 0.0463, 37.6559),
        AgriRegionCoord("Mombasa", "Kenya", -4.0435, 39.6682),
        AgriRegionCoord("Machakos", "Kenya", -1.5177, 37.2634),
        AgriRegionCoord("Kampala", "Uganda", 0.3476, 32.5825),
        AgriRegionCoord("Arusha", "Tanzania", -3.3869, 36.6830),
        AgriRegionCoord("Kigali", "Rwanda", -1.9441, 30.0619)
    )

    fun findByName(name: String): AgriRegionCoord =
        list.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: list.first()
}

data class OpenMeteoResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val current: CurrentWeatherDto? = null,
    val daily: DailyWeatherDto? = null
)

data class CurrentWeatherDto(
    val time: String = "",
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 0,
    @Json(name = "precipitation") val precipitationMm: Double = 0.0,
    @Json(name = "wind_speed_10m") val windSpeedKmh: Double = 0.0,
    @Json(name = "weather_code") val weatherCode: Int = 0
)

data class DailyWeatherDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m_max") val tempMax: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val tempMin: List<Double> = emptyList(),
    @Json(name = "precipitation_sum") val precipitationSum: List<Double> = emptyList(),
    @Json(name = "precipitation_probability_max") val precipitationProbMax: List<Int> = emptyList()
)

interface OpenMeteoService {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,weather_code",
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): OpenMeteoResponse
}

data class DailyForecastPoint(
    val date: String,
    val minTempC: Double,
    val maxTempC: Double,
    val rainfallMm: Double,
    val rainProbabilityPct: Int
)

data class VerifiedWeatherReport(
    val regionName: String,
    val country: String,
    val providerName: String,
    val observationTime: String,
    val temperatureC: Double,
    val humidityPct: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val conditionLabel: String,
    val alerts: List<String>,
    val seasonalRecommendations: List<String>,
    val weeklyForecast: List<DailyForecastPoint>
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
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoService::class.java)
    }

    suspend fun fetchVerifiedWeather(regionName: String, isSwahili: Boolean): WeatherUiState =
        withContext(Dispatchers.IO) {
            val coord = SupportedRegions.findByName(regionName)
            try {
                val resp = service.getForecast(coord.latitude, coord.longitude)
                val current = resp.current ?: return@withContext WeatherUiState.Unavailable(
                    if (isSwahili) "Hakuna data ya sasa kutoka mtoa huduma." else "No current observation returned by weather provider.",
                    coord.name
                )
                val daily = resp.daily
                val weekly = buildList {
                    val count = daily?.time?.size ?: 0
                    for (i in 0 until count) {
                        add(
                            DailyForecastPoint(
                                date = daily?.time?.getOrNull(i).orEmpty(),
                                minTempC = daily?.tempMin?.getOrNull(i) ?: 0.0,
                                maxTempC = daily?.tempMax?.getOrNull(i) ?: 0.0,
                                rainfallMm = daily?.precipitationSum?.getOrNull(i) ?: 0.0,
                                rainProbabilityPct = daily?.precipitationProbMax?.getOrNull(i) ?: 0
                            )
                        )
                    }
                }

                val total7DayRain = weekly.sumOf { it.rainfallMm }
                val maxProb = weekly.maxOfOrNull { it.rainProbabilityPct } ?: 0
                val alerts = buildList {
                    if (total7DayRain >= 45.0 || maxProb >= 75) {
                        add(
                            if (isSwahili) "Tahadhari ya Mvua: Mvua kubwa inatarajiwa (~${"%.1f".format(total7DayRain)} mm kwa siku 7). Hakikisha mifereji ya maji iko wazi na epuka kunyunyizia dawa kabla ya mvua."
                            else "Rain Advisory: Significant rainfall forecast (~${"%.1f".format(total7DayRain)} mm over 7 days). Clear field drainage channels and avoid spraying right before rain."
                        )
                    }
                    if (current.relativeHumidity2m >= 80) {
                        add(
                            if (isSwahili) "Unyevu Mkubwa (${current.relativeHumidity2m}%): Kagua mazao kama nyanya na viazi kuona dalili za mapema za ukungu (blight)."
                            else "High Humidity (${current.relativeHumidity2m}%): Scout tomatoes, potatoes, and leafy greens closely for early signs of fungal blight."
                        )
                    }
                    if (total7DayRain < 5.0 && current.temperature2m >= 28.0) {
                        add(
                            if (isSwahili) "Hali Kavu na Joto: Weka matandazo na mwagilia maji asubuhi au jioni kupunguza uvukizi."
                            else "Dry & Warm Spell: Apply organic mulch and schedule drip/root irrigation early morning or late afternoon to reduce evaporation."
                        )
                    }
                }

                val recs = buildList {
                    if (total7DayRain >= 20.0) {
                        add(
                            if (isSwahili) "Unyevu unafaa kwa maandalizi ya upandaji au kuweka mbolea ya kukuzia baada ya udongo kulowa."
                            else "Upcoming moisture supports planting preparation and top-dressing once topsoil is moist (avoid waterlogged fields)."
                        )
                    } else {
                        add(
                            if (isSwahili) "Mvua ni ndogo wiki hii; hakikisha hifadhi ya maji ya umwagiliaji kwa mazao ya mboga."
                            else "Low rainfall expected this week; prioritize water-conserving mulch and scheduled irrigation for high-value vegetables."
                        )
                    }
                    add(
                        if (isSwahili) "Kasi ya upepo ni ${current.windSpeedKmh} km/h: chagua saa tulivu asubuhi kwa shughuli yoyote ya shambani."
                        else "Wind speed is ${current.windSpeedKmh} km/h: calm early-morning windows are best for field operations and pollinator safety."
                    )
                }

                WeatherUiState.Verified(
                    WeatherUiState.Verified(
                        VerifiedWeatherReport(
                            regionName = coord.name,
                            country = coord.country,
                            providerName = "Open-Meteo Verified Forecast",
                            observationTime = current.time,
                            temperatureC = current.temperature2m,
                            humidityPct = current.relativeHumidity2m,
                            precipitationMm = current.precipitationMm,
                            windSpeedKmh = current.windSpeedKmh,
                            conditionLabel = mapWeatherCode(current.weatherCode, isSwahili),
                            alerts = alerts,
                            seasonalRecommendations = recs,
                            weeklyForecast = weekly
                        )
                    ).report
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
