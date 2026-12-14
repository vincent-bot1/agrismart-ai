package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.FarmLocationEntity
import com.example.data.weather.AgriRegionCoord
import com.example.data.weather.DailyForecastPoint
import com.example.data.weather.GeoSearchResult
import com.example.data.weather.SupportedRegions
import com.example.data.weather.WeatherUiState
import com.example.i18n.AppStrings
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(
    language: AppLanguage,
    selectedRegion: String,
    weatherState: WeatherUiState,
    savedFarms: List<FarmLocationEntity> = emptyList(),
    onSearchLocations: suspend (String) -> List<GeoSearchResult> = { emptyList() },
    onSelectGlobalCoord: (AgriRegionCoord) -> Unit = {},
    onSelectRegion: (String) -> Unit,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GeoSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var windowTab by remember { mutableIntStateOf(1) } // 0 = Past 7d Observed, 1 = 7d Forecast, 2 = 14d Forecast

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(
                    title = s.navWeather,
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh weather")
                        }
                    }
                )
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
            item {
                Text(
                    if (isSw) "Tafuta Eneo Lolote Duniani (Open-Meteo)" else "Search Any Global Town or Farm Region",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Town, state, or country (e.g., Eldoret, Pune, Des Moines)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("weather_search_input")
                    )
                    OutlinedButton(
                        onClick = {
                            if (searchQuery.trim().length >= 2) {
                                scope.launch {
                                    isSearching = true
                                    searchResults = onSearchLocations(searchQuery.trim())
                                    isSearching = false
                                }
                            }
                        },
                        enabled = !isSearching && searchQuery.trim().length >= 2
                    ) {
                        Icon(Icons.Default.LocationSearching, contentDescription = "Lookup global location")
                    }
                }
                if (searchResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        searchResults.forEach { res ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onSelectGlobalCoord(
                                        AgriRegionCoord(
                                            name = res.name,
                                            country = res.country,
                                            latitude = res.latitude,
                                            longitude = res.longitude,
                                            typicalElevationM = res.elevationM ?: 0.0
                                        )
                                    )
                                    searchResults = emptyList()
                                },
                                label = {
                                    val elev = res.elevationM?.roundToInt()?.let { " • ${it}m" }.orEmpty()
                                    Text("${res.name}, ${res.country}$elev")
                                }
                            )
                        }
                    }
                }
            }

            if (savedFarms.isNotEmpty()) {
                item {
                    Text("Your Registered Farms", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        savedFarms.forEach { f ->
                            FilterChip(
                                selected = f.region.equals(selectedRegion, ignoreCase = true),
                                onClick = {
                                    val lat = f.latitude
                                    val lon = f.longitude
                                    if (lat != null && lon != null) {
                                        onSelectGlobalCoord(
                                            AgriRegionCoord(
                                                name = f.townLocation.ifBlank { f.region },
                                                country = f.country,
                                                latitude = lat,
                                                longitude = lon,
                                                typicalElevationM = f.elevationM ?: 0.0
                                            )
                                        )
                                    } else {
                                        onSelectRegion(f.region)
                                    }
                                },
                                label = { Text("${f.farmName} (${f.country})") }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    if (isSw) "Miji na Kanda Kuu Duniani" else "Global Farming Hubs",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportedRegions.list.forEach { coord ->
                        FilterChip(
                            selected = coord.name.equals(selectedRegion, ignoreCase = true),
                            onClick = { onSelectRegion(coord.name) },
                            label = { Text("${coord.name}, ${coord.country}") }
                        )
                    }
                }
            }

            when (weatherState) {
                is WeatherUiState.Loading -> {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(if (isSw) "Inapakia utabiri halisi..." else "Loading verified live weather...")
                            }
                        }
                    }
                }

                is WeatherUiState.Unavailable -> {
                    item {
                        SafetyNoticeCard(text = weatherState.reason, isWarning = true)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onRefresh,
                            modifier = Modifier.fillMaxWidth().testTag("weather_retry_button")
                        ) {
                            Text(if (isSw) "Jaribu Tena" else "Retry Weather Connection")
                        }
                    }
                }

                is WeatherUiState.Verified -> {
                    val report = weatherState.report
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TagPill(text = report.providerName)
                                    Text("Updated: ${report.lastUpdatedLabel}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(
                                    "${report.regionName}, ${report.country}",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    "Obs Time: ${report.observationTime} • Lat ${"%.2f".format(report.latitude)}, Lon ${"%.2f".format(report.longitude)}" +
                                        (report.elevationM?.let { " • Elev ${it.roundToInt()} m" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "${report.temperatureC}°C • ${report.conditionLabel}",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text("Humidity: ${report.humidityPct}%", style = MaterialTheme.typography.bodyMedium)
                                    Text("Rain now: ${report.precipitationMm} mm", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Wind: ${report.windSpeedKmh} km/h" + (report.windDirectionDeg?.let { " (${it}°)" } ?: ""),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    report.cloudCoverPct?.let {
                                        Text("Cloud: $it%", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    if (report.hazardIndicators.isNotEmpty()) {
                        item {
                            SectionHeader(title = if (isSw) "Viashiria vya Hatari na Ukame" else "Drought & Extreme Weather Awareness")
                        }
                        items(report.hazardIndicators) { hazard ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(hazard.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        TagPill(text = hazard.severity.uppercase())
                                    }
                                    Text(hazard.guidance, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Uncertainty: ${hazard.uncertaintyNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(title = if (isSw) "Mapendekezo ya Msimu" else "Seasonal Farm Recommendations")
                    }
                    items(report.seasonalRecommendations) { rec ->
                        SafetyNoticeCard(text = rec, isWarning = false)
                    }

                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = windowTab == 0,
                                onClick = { windowTab = 0 },
                                label = { Text("Past 7d Observed (${report.historicalDays.size})") }
                            )
                            FilterChip(
                                selected = windowTab == 1,
                                onClick = { windowTab = 1 },
                                label = { Text("7-Day Forecast (${report.weeklyForecast.size})") }
                            )
                            FilterChip(
                                selected = windowTab == 2,
                                onClick = { windowTab = 2 },
                                label = { Text("14-Day Outlook (${report.forecast14Days.size})") }
                            )
                        }
                    }

                    val displayedDays = when (windowTab) {
                        0 -> report.historicalDays
                        2 -> report.forecast14Days
                        else -> report.weeklyForecast
                    }

                    if (displayedDays.isNotEmpty()) {
                        item {
                            val titleLabel = when (windowTab) {
                                0 -> "Observed Past 7 Days Rainfall (mm)"
                                2 -> "14-Day Extended Outlook (mm) — higher uncertainty past day 5"
                                else -> "7-Day Rainfall Forecast (mm)"
                            }
                            SectionHeader(title = titleLabel)
                            RainfallBarChart(displayedDays)
                        }
                        items(displayedDays) { day ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(day.date, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            if (day.isHistorical) "Observed" else "Forecast • Max wind ${day.windSpeedMaxKmh.roundToInt()} km/h",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("${day.minTempC}° – ${day.maxTempC}°C", style = MaterialTheme.typography.bodyMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.WaterDrop,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("${day.rainfallMm} mm (${day.rainProbabilityPct}%)", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RainfallBarChart(points: List<DailyForecastPoint>) {
    val forecastColor = MaterialTheme.colorScheme.primary
    val observedColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val maxRain = (points.maxOfOrNull { it.rainfallMm } ?: 10.0).coerceAtLeast(10.0)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = slotW * 0.55f
                points.forEachIndexed { idx, p ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    val ratio = (p.rainfallMm / maxRain).toFloat().coerceIn(0f, 1f)
                    val h = (size.height * ratio).coerceAtLeast(if (p.rainfallMm > 0) 8f else 0f)
                    drawRoundRect(
                        color = if (p.isHistorical) observedColor else forecastColor,
                        topLeft = Offset(left, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                val stride = if (points.size > 8) 2 else 1
                points.forEachIndexed { i, p ->
                    if (i % stride == 0) {
                        Text(
                            text = p.date.takeLast(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
