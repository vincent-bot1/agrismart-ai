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
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.weather.DailyForecastPoint
import com.example.data.weather.SupportedRegions
import com.example.data.weather.WeatherUiState
import com.example.i18n.AppStrings
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagPill

@Composable
fun WeatherScreen(
    language: AppLanguage,
    selectedRegion: String,
    weatherState: WeatherUiState,
    onSelectRegion: (String) -> Unit,
    onRefresh: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val s = AppStrings.get(language)
    val isSw = language == AppLanguage.SWAHILI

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
                    if (isSw) "Chagua Eneo / Kaunti" else "Select Region / County",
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
                                    Text(report.observationTime, style = MaterialTheme.typography.labelSmall)
                                }
                                Text(
                                    "${report.regionName}, ${report.country}",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "${report.temperatureC}°C • ${report.conditionLabel}",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text("Humidity: ${report.humidityPct}%", style = MaterialTheme.typography.bodyMedium)
                                    Text("Rain now: ${report.precipitationMm} mm", style = MaterialTheme.typography.bodyMedium)
                                    Text("Wind: ${report.windSpeedKmh} km/h", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    if (report.alerts.isNotEmpty()) {
                        item {
                            SectionHeader(title = if (isSw) "Tahadhari za Hali ya Hewa" else "Weather Alerts")
                        }
                        items(report.alerts) { alert ->
                            SafetyNoticeCard(text = alert, isWarning = true)
                        }
                    }

                    item {
                        SectionHeader(title = if (isSw) "Mapendekezo ya Msimu" else "Seasonal Farm Recommendations")
                    }
                    items(report.seasonalRecommendations) { rec ->
                        SafetyNoticeCard(text = rec, isWarning = false)
                    }

                    if (report.weeklyForecast.isNotEmpty()) {
                        item {
                            SectionHeader(title = if (isSw) "Utabiri wa Mvua (Siku 7)" else "7-Day Rainfall Forecast (mm)")
                            RainfallBarChart(report.weeklyForecast)
                        }
                        items(report.weeklyForecast) { day ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(day.date, style = MaterialTheme.typography.titleSmall)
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
    val barColor = MaterialTheme.colorScheme.primary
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
                        color = barColor,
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
                points.forEach { p ->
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
