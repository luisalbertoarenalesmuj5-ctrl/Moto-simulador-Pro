package com.example.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.unit.dp
import com.example.data.Department
import com.example.data.GuatemalaData
import com.example.ui.theme.AtitlanBlue
import com.example.ui.theme.BasaltSurface
import com.example.ui.theme.LavaAmber
import com.example.ui.theme.MayaJade
import com.example.ui.theme.MistBorder
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.SlateCard
import kotlin.math.hypot

@Composable
fun GuatemalaMapScreen(
    currentDeptId: String,
    onSelectAndTravel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedDept by remember(currentDeptId) { mutableStateOf(GuatemalaData.byId(currentDeptId)) }
    val originDept = GuatemalaData.byId(currentDeptId)

    // Real Guatemala geographic bounding box
    val minLat = 13.70; val maxLat = 17.85
    val minLon = -92.30; val maxLon = -88.15

    fun project(lat: Double, lon: Double, w: Float, h: Float): Offset {
        val padX = w * 0.08f
        val padY = h * 0.08f
        val x = padX + (((lon - minLon) / (maxLon - minLon)).toFloat() * (w - padX * 2f))
        val y = padY + (((maxLat - lat) / (maxLat - minLat)).toFloat() * (h - padY * 2f))
        return Offset(x, y)
    }

    // Simplified real silhouette polygon of Guatemala
    val gtOutline = remember {
        listOf(
            17.81 to -90.98, 17.81 to -89.15, 16.00 to -89.15, 15.88 to -88.24,
            15.40 to -88.68, 14.56 to -89.35, 13.95 to -90.10, 13.74 to -90.24,
            14.53 to -92.22, 15.10 to -92.10, 16.08 to -91.75, 16.40 to -90.58,
            17.25 to -91.35
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("MAPA DE GUATEMALA · 22 DEPT.", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text(
                    "Toca un departamento para ver rutas reales, volcanes, superficie y viajar al instante.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Interactive vector map canvas
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BasaltSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.08f)
                    .border(1.dp, MistBorder, RoundedCornerShape(20.dp))
                    .testTag("guatemala_vector_map")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { tap ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val nearest = GuatemalaData.departments.minByOrNull { dept ->
                                    val p = project(dept.latitude, dept.longitude, w, h)
                                    hypot(tap.x - p.x, tap.y - p.y)
                                }
                                if (nearest != null) {
                                    inspectedDept = nearest
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height

                    // Subtle coordinate grid lines
                    for (g in 1..4) {
                        val gx = w * g / 5f
                        val gy = h * g / 5f
                        drawLine(MistBorder.copy(alpha = 0.25f), Offset(gx, 0f), Offset(gx, h), 1f)
                        drawLine(MistBorder.copy(alpha = 0.25f), Offset(0f, gy), Offset(w, gy), 1f)
                    }

                    // Country silhouette
                    val path = Path()
                    gtOutline.forEachIndexed { idx, (lat, lon) ->
                        val p = project(lat, lon, w, h)
                        if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    }
                    path.close()
                    drawPath(path, color = SlateCard)
                    drawPath(path, color = QuetzalCyan.copy(alpha = 0.55f), style = Stroke(width = 3f))

                    // Real highway network lines
                    GuatemalaData.highways.forEach { link ->
                        val from = GuatemalaData.byId(link.fromId)
                        val to = GuatemalaData.byId(link.toId)
                        val p1 = project(from.latitude, from.longitude, w, h)
                        val p2 = project(to.latitude, to.longitude, w, h)
                        val isActiveRoute = (link.fromId == inspectedDept.id || link.toId == inspectedDept.id)
                        drawLine(
                            color = if (isActiveRoute) LavaAmber else MistBorder.copy(alpha = 0.7f),
                            start = p1,
                            end = p2,
                            strokeWidth = if (isActiveRoute) 4.5f else 2.2f
                        )
                    }

                    // All 22 department pins
                    GuatemalaData.departments.forEach { dept ->
                        val p = project(dept.latitude, dept.longitude, w, h)
                        val isSelected = dept.id == inspectedDept.id
                        val isCurrent = dept.id == currentDeptId
                        val pinColor = when {
                            isSelected -> LavaAmber
                            isCurrent -> QuetzalCyan
                            dept.hasMayaTemple -> MayaJade
                            dept.hasLake -> AtitlanBlue
                            dept.volcanoes.any { it.activeLava } -> Color(0xFFEF4444)
                            else -> Color(0xFFCBD5E1)
                        }
                        if (isSelected) {
                            drawCircle(LavaAmber.copy(alpha = 0.28f), radius = 24f, center = p)
                        }
                        drawCircle(pinColor, radius = if (isSelected) 12f else 8f, center = p)
                        drawCircle(ObsidianNight, radius = if (isSelected) 4.5f else 2.8f, center = p)
                    }
                }
            }
        }

        // Inspected department details card
        item {
            val distKm = GuatemalaData.distanceKm(originDept, inspectedDept)
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateCard),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, QuetzalCyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${inspectedDept.name} · ${inspectedDept.capital}",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                "${inspectedDept.biome.label} · ${inspectedDept.highwayCode}",
                                style = MaterialTheme.typography.labelMedium,
                                color = QuetzalCyan
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianNight.copy(alpha = 0.7f)
                        ) {
                            Text(
                                "$distKm km",
                                style = MaterialTheme.typography.labelLarge,
                                color = LavaAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        inspectedDept.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InfoPill(Icons.Filled.Terrain, "${inspectedDept.altitudeM} m")
                        InfoPill(Icons.Filled.AltRoute, inspectedDept.surface.label)
                    }
                    if (inspectedDept.volcanoes.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Landscape, contentDescription = null, tint = LavaAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Volcanes: " + inspectedDept.volcanoes.joinToString { "${it.name} (${it.altitudeM} m)" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Pueblos: " + inspectedDept.keyTowns.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onSelectAndTravel(inspectedDept.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = QuetzalCyan, contentColor = Color(0xFF031F1D)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("map_travel_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Viajar y conducir en ${inspectedDept.name}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        // Scrollable index of all 22 departments
        item {
            Text(
                "TODOS LOS DEPARTAMENTOS (${GuatemalaData.departments.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(GuatemalaData.departments, key = { it.id }) { dept ->
            DepartmentRow(
                dept = dept,
                isSelected = dept.id == inspectedDept.id,
                onClick = { inspectedDept = dept }
            )
        }
    }
}

@Composable
private fun InfoPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(ObsidianNight.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun DepartmentRow(dept: Department, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) SlateCard else BasaltSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (isSelected) LavaAmber else MistBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = if (isSelected) LavaAmber else QuetzalCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(dept.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("${dept.capital} · ${dept.highwayCode}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("${dept.altitudeM} m", style = MaterialTheme.typography.labelMedium, color = QuetzalCyan)
        }
    }
}
