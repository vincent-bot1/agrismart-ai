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
    val longitude: Double,
    val continent: String = "Africa",
    val climateZone: String = "Tropical Highland",
    val typicalElevationM: Double = 1600.0
)

data class GeoSearchResponseDto(
    val results: List<GeoSearchItemDto>? = null
)

data class GeoSearchItemDto(
    val name: String = "",
    val country: String? = null,
    @Json(name = "admin1") val admin1: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val elevation: Double? = null
)

data class GeoSearchResult(
    val name: String,
    val country: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val elevationM: Double?
)

interface OpenMeteoGeoService {
    @GET("v1/search")
    suspend fun searchLocations(
        @Query("name") query: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeoSearchResponseDto
}

object GlobalFarmRegions {
    val curatedRegions: List<AgriRegionCoord> = listOf(
        // East & Horn of Africa
        AgriRegionCoord("Nakuru", "Kenya", -0.3031, 36.0800, "Africa", "Tropical Highland", 1850.0),
        AgriRegionCoord("Nairobi", "Kenya", -1.2921, 36.8219, "Africa", "Tropical Highland", 1795.0),
        AgriRegionCoord("Eldoret", "Kenya", 0.5143, 35.2698, "Africa", "Cool Highland", 2085.0),
        AgriRegionCoord("Kisumu", "Kenya", -0.0917, 34.7680, "Africa", "Warm Lake Basin", 1131.0),
        AgriRegionCoord("Nyeri", "Kenya", -0.4197, 36.9553, "Africa", "Humid Highland", 1759.0),
        AgriRegionCoord("Meru", "Kenya", 0.0463, 37.6559, "Africa", "Highland Slopes", 1550.0),
        AgriRegionCoord("Mombasa", "Kenya", -4.0435, 39.6682, "Africa", "Coastal Tropical", 50.0),
        AgriRegionCoord("Machakos", "Kenya", -1.5177, 37.2634, "Africa", "Semi-Arid Midland", 1600.0),
        AgriRegionCoord("Kampala", "Uganda", 0.3476, 32.5825, "Africa", "Equatorial Humid", 1190.0),
        AgriRegionCoord("Arusha", "Tanzania", -3.3869, 36.6830, "Africa", "Tropical Highland", 1400.0),
        AgriRegionCoord("Kigali", "Rwanda", -1.9441, 30.0619, "Africa", "Equatorial Highland", 1567.0),
        AgriRegionCoord("Addis Ababa", "Ethiopia", 9.0320, 38.7469, "Africa", "Cool Afro-Alpine", 2355.0),
        // West & Southern Africa
        AgriRegionCoord("Kano", "Nigeria", 12.0022, 8.5920, "Africa", "Sudan Savanna", 488.0),
        AgriRegionCoord("Ibadan", "Nigeria", 7.3775, 3.9470, "Africa", "Humid Forest-Savanna", 230.0),
        AgriRegionCoord("Kumasi", "Ghana", 6.6885, -1.6244, "Africa", "Tropical Humid", 250.0),
        AgriRegionCoord("Stellenbosch", "South Africa", -33.9321, 18.8602, "Africa", "Mediterranean", 136.0),
        // Americas
        AgriRegionCoord("Des Moines", "United States", 41.5868, -93.6250, "North America", "Temperate Continental", 291.0),
        AgriRegionCoord("Fresno", "United States", 36.7378, -119.7871, "North America", "Irrigated Mediterranean", 90.0),
        AgriRegionCoord("Saskatoon", "Canada", 52.1579, -106.6702, "North America", "Cool Prairie", 482.0),
        AgriRegionCoord("Londrina", "Brazil", -23.3045, -51.1696, "South America", "Subtropical", 610.0),
        // Europe, South Asia & Oceania
        AgriRegionCoord("Norwich", "United Kingdom", 52.6309, 1.2974, "Europe", "Maritime Temperate", 25.0),
        AgriRegionCoord("Toulouse", "France", 43.6047, 1.4442, "Europe", "Temperate-Mediterranean", 150.0),
        AgriRegionCoord("Munich", "Germany", 48.1351, 11.5820, "Europe", "Continental Temperate", 519.0),
        AgriRegionCoord("Córdoba", "Spain", 37.8882, -4.7794, "Europe", "Warm Mediterranean", 123.0),
        AgriRegionCoord("Ludhiana", "India", 30.9010, 75.8573, "Asia", "Subtropical Alluvial", 262.0),
        AgriRegionCoord("Pune", "India", 18.5204, 73.8567, "Asia", "Semi-Arid Deccan", 560.0),
        AgriRegionCoord("Toowoomba", "Australia", -27.5598, 151.9507, "Oceania", "Subtropical Plateau", 691.0)
    )

    val supportedCountries: List<String> = listOf(
        "Kenya", "Uganda", "Tanzania", "Rwanda", "Ethiopia",
        "Nigeria", "Ghana", "South Africa", "United States",
        "Canada", "United Kingdom", "Australia", "India",
        "Brazil", "France", "Germany", "Spain", "Other International"
    )

    val farmingSystems: List<String> = listOf(
        "Mixed Smallholder",
        "Rainfed Arable",
        "Irrigated Horticulture",
        "Greenhouse / Controlled",
        "Agroforestry & Tree Crops",
        "Dairy & Pasture",
        "Commercial Mechanized"
    )

    private val geoService: OpenMeteoGeoService by lazy {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeoService::class.java)
    }

    suspend fun searchLocations(query: String): List<GeoSearchResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        try {
            val resp = geoService.searchLocations(clean)
            val remote = resp.results.orEmpty().map {
                GeoSearchResult(
                    name = it.name,
                    country = it.country.orEmpty().ifBlank { "International" },
                    region = it.admin1.orEmpty().ifBlank { it.name },
                    latitude = it.latitude,
                    longitude = it.longitude,
                    elevationM = it.elevation
                )
            }
            if (remote.isNotEmpty()) return@withContext remote
        } catch (_: Exception) {
            // Fall back to curated offline hubs when geocoder cannot be reached
        }
        curatedRegions.filter {
            it.name.contains(clean, ignoreCase = true) ||
                it.country.contains(clean, ignoreCase = true) ||
                it.continent.contains(clean, ignoreCase = true)
        }.map {
            GeoSearchResult(
                name = it.name,
                country = it.country,
                region = it.name,
                latitude = it.latitude,
                longitude = it.longitude,
                elevationM = it.typicalElevationM
            )
        }
    }
}
