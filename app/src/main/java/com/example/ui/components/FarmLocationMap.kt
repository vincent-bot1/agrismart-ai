package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FarmLocationEntity
import kotlin.math.roundToInt

@Composable
fun FarmLocationMap(
    farms: List<FarmLocationEntity>,
    selectedFarmId: Long? = null,
    onSelectFarm: (FarmLocationEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    val oceanColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val landFill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    val landStroke = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val primaryPin = MaterialTheme.colorScheme.primary
    val secondaryPin = MaterialTheme.colorScheme.secondary

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Global Farm Location Map",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Interactive coordinate view • ${farms.size} registered farm(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(4f) }) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in map")
                    }
                    IconButton(onClick = { zoom = (zoom / 1.25f).coerceAtLeast(1f) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out map")
                    }
                    IconButton(onClick = { zoom = 1f; panX = 0f; panY = 0f }) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Reset map view")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .testTag("farm_location_map_canvas")
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                            panX = (panX + pan.x).coerceIn(-size.width * 0.6f, size.width * 0.6f)
                            panY = (panY + pan.y).coerceIn(-size.height * 0.6f, size.height * 0.6f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(color = oceanColor)

                    fun project(lat: Double, lon: Double): Offset {
                        val normX = ((lon + 180.0) / 360.0).toFloat()
                        val normY = ((90.0 - lat) / 180.0).toFloat()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val x = cx + (normX * size.width - cx) * zoom + panX
                        val y = cy + (normY * size.height - cy) * zoom + panY
                        return Offset(x, y)
                    }

                    // Lat/lon grid lines
                    listOf(-60.0, -30.0, 0.0, 30.0, 60.0).forEach { lat ->
                        val p1 = project(lat, -180.0)
                        val p2 = project(lat, 180.0)
                        drawLine(gridColor, p1, p2, strokeWidth = if (lat == 0.0) 2f else 1f)
                    }
                    listOf(-120.0, -60.0, 0.0, 60.0, 120.0).forEach { lon ->
                        val p1 = project(85.0, lon)
                        val p2 = project(-85.0, lon)
                        drawLine(gridColor, p1, p2, strokeWidth = if (lon == 0.0) 2f else 1f)
                    }

                    // Simplified schematic landmass silhouettes for visual geographical orientation
                    val landmasses = listOf(
                        // North America
                        listOf(65.0 to -165.0, 70.0 to -95.0, 50.0 to -55.0, 25.0 to -80.0, 15.0 to -90.0, 32.0 to -118.0, 58.0 to -140.0),
                        // South America
                        listOf(11.0 to -75.0, 5.0 to -50.0, -7.0 to -35.0, -35.0 to -55.0, -54.0 to -68.0, -20.0 to -72.0, 2.0 to -80.0),
                        // Africa
                        listOf(35.0 to -6.0, 32.0 to 32.0, 12.0 to 50.0, -10.0 to 40.0, -34.0 to 20.0, -15.0 to 12.0, 5.0 to -10.0, 20.0 to -17.0),
                        // Europe & Eurasia
                        listOf(36.0 to -9.0, 58.0 to 5.0, 70.0 to 40.0, 66.0 to 135.0, 38.0 to 122.0, 22.0 to 108.0, 8.0 to 77.0, 25.0 to 62.0, 32.0 to 35.0),
                        // Australia
                        listOf(-12.0 to 130.0, -20.0 to 149.0, -37.0 to 149.0, -34.0 to 116.0, -22.0 to 114.0)
                    )
                    landmasses.forEach { poly ->
                        val path = Path()
                        poly.forEachIndexed { idx, (lat, lon) ->
                            val pt = project(lat, lon)
                            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                        }
                        path.close()
                        drawPath(path, color = landFill)
                        drawPath(path, color = landStroke, style = Stroke(width = 1.6f))
                    }

                    // Plot registered farms
                    farms.forEach { farm ->
                        val lat = farm.latitude
                        val lon = farm.longitude
                        if (lat != null && lon != null) {
                            val pt = project(lat, lon)
                            val isSelected = selectedFarmId == farm.id || (selectedFarmId == null && farm.isPrimary)
                            drawCircle(
                                color = (if (isSelected) primaryPin else secondaryPin).copy(alpha = 0.22f),
                                radius = if (isSelected) 22f else 15f,
                                center = pt
                            )
                            drawCircle(
                                color = Color.White,
                                radius = if (isSelected) 11f else 8f,
                                center = pt
                            )
                            drawCircle(
                                color = if (isSelected) primaryPin else secondaryPin,
                                radius = if (isSelected) 8f else 5.5f,
                                center = pt
                            )
                        }
                    }
                }
            }

            if (farms.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    farms.forEach { farm ->
                        val coordLabel = if (farm.latitude != null && farm.longitude != null) {
                            val elev = farm.elevationM?.roundToInt()?.let { " • ${it}m" }.orEmpty()
                            " (${"%.2f".format(farm.latitude)}, ${"%.2f".format(farm.longitude)}$elev)"
                        } else ""
                        FilterChip(
                            selected = selectedFarmId == farm.id || (selectedFarmId == null && farm.isPrimary),
                            onClick = { onSelectFarm(farm) },
                            label = { Text("${farm.farmName}: ${farm.country}$coordLabel") }
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Search a town or add farm coordinates below to plot your farms globally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
