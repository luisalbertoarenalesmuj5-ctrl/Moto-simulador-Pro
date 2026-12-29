package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BikeCatalog
import com.example.data.GameMode
import com.example.data.GuatemalaData
import com.example.data.MissionDef
import com.example.data.TimeOfDay
import com.example.data.UserProfile
import com.example.data.WeatherType
import com.example.ui.theme.LavaAmber
import com.example.ui.theme.MayaJade
import com.example.ui.theme.MistBorder
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.SlateCard
import java.util.Locale

@Composable
fun HomeScreen(
    profile: UserProfile,
    selectedMode: GameMode,
    selectedWeather: WeatherType,
    selectedTime: TimeOfDay,
    onSelectMode: (GameMode, MissionDef?) -> Unit,
    onSelectWeather: (WeatherType) -> Unit,
    onSelectTime: (TimeOfDay) -> Unit,
    onSelectDept: (String) -> Unit,
    onStartDrive: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenOnline: () -> Unit,
    onOpenResources: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDept = GuatemalaData.byId(profile.selectedDeptId)
    val activeBike = BikeCatalog.bikeById(profile.selectedBikeId)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Hero Banner: Volcán de Fuego & Highway
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10.5f)
            ) {
                val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_fuego_1798507835578) else null
                AsyncImage(
                    model = R.drawable.img_hero_fuego_1798507835578,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to ObsidianNight.copy(alpha = 0.45f),
                                0.5f to Color.Transparent,
                                1f to ObsidianNight
                            )
                        )
                )

                // Top Header Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "MOTO SIMULADOR PRO",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "GUATEMALA 3D · ${activeDept.highwayCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QuetzalCyan
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ObsidianNight.copy(alpha = 0.78f),
                            modifier = Modifier.border(1.dp, MistBorder, RoundedCornerShape(50))
                        ) {
                            Text(
                                text = "Q${"%,d".format(profile.quetzales)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = LavaAmber,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenResources,
                            modifier = Modifier.testTag("open_resources_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = stringResource(R.string.cd_resources),
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Hero Info & CTA
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = LavaAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${activeDept.name} · ${activeDept.capital} (${activeDept.altitudeM} m)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = activeDept.landmarkName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onStartDrive,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = QuetzalCyan,
                                contentColor = Color(0xFF031F1D)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("home_drive_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Conducir ${activeBike.name}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SlateCard.copy(alpha = 0.92f),
                            modifier = Modifier
                                .height(50.dp)
                                .border(1.dp, MistBorder, RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenMap)
                                .testTag("home_map_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(Icons.Filled.AltRoute, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("22 Dept.", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Player Telemetry Summary Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChip("KM", String.format(Locale.US, "%.1f", profile.totalKm), QuetzalCyan, Modifier.weight(1f))
                StatChip("XP", "${profile.xp}", MayaJade, Modifier.weight(1f))
                StatChip("Misiones", "${profile.missionsCompleted}", LavaAmber, Modifier.weight(1f))
                StatChip("Motos", "${profile.ownedBikeIds.size}/${BikeCatalog.bikes.size}", Color.White, Modifier.weight(1f))
            }
        }

        // Environment Quick Controls: Clima & Hora
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Cloud, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(16.dp))
                    Text("CLIMA Y CICLO DÍA/NOCHE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WeatherType.entries) { w ->
                        val active = w == selectedWeather
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) QuetzalCyan.copy(alpha = 0.22f) else SlateCard,
                            modifier = Modifier
                                .height(48.dp)
                                .border(1.dp, if (active) QuetzalCyan else MistBorder, RoundedCornerShape(12.dp))
                                .clickable { onSelectWeather(w) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(w.label, style = MaterialTheme.typography.labelLarge, color = if (active) QuetzalCyan else Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TimeOfDay.entries) { t ->
                        val active = t == selectedTime
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) LavaAmber.copy(alpha = 0.22f) else SlateCard,
                            modifier = Modifier
                                .height(48.dp)
                                .border(1.dp, if (active) LavaAmber else MistBorder, RoundedCornerShape(12.dp))
                                .clickable { onSelectTime(t) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(Icons.Filled.WbSunny, contentDescription = null, tint = if (active) LavaAmber else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(t.label, style = MaterialTheme.typography.labelLarge, color = if (active) LavaAmber else Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Game Modes Carousel (all 7 modes)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("MODOS DE JUEGO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GameMode.entries) { mode ->
                    val selected = mode == selectedMode
                    val icon: ImageVector = when (mode) {
                        GameMode.OPEN_WORLD -> Icons.Filled.TwoWheeler
                        GameMode.RACE -> Icons.Filled.Flag
                        GameMode.MISSIONS -> Icons.Filled.EmojiEvents
                        GameMode.FREE_ROAM -> Icons.AutoMirrored.Filled.DirectionsRun
                        GameMode.INTERDEPT -> Icons.Filled.AltRoute
                        GameMode.SPEED_CHALLENGE -> Icons.Filled.Speed
                        GameMode.MULTIPLAYER -> Icons.Filled.Group
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) SlateCard.copy(alpha = 1f) else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .width(152.dp)
                            .border(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) QuetzalCyan else MistBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                if (mode == GameMode.MULTIPLAYER) {
                                    onOpenOnline()
                                } else {
                                    onSelectMode(mode, null)
                                }
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(icon, contentDescription = null, tint = if (selected) QuetzalCyan else LavaAmber, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(mode.label, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                mode.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Featured Guatemala Scenic Destinations
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("DESTINOS EMBLEMÁTICOS 3D", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DestinationCard(
                        title = "Lago de Atitlán",
                        subtitle = "Sololá · Panajachel",
                        imageRes = R.drawable.img_lake_atitlan_1798507836514,
                        onClick = {
                            onSelectDept("solola")
                            onStartDrive()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DestinationCard(
                        title = "Tikal, Petén",
                        subtitle = "Selva Maya · Flores",
                        imageRes = R.drawable.img_tikal_peten_1798507836449,
                        onClick = {
                            onSelectDept("peten")
                            onStartDrive()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Missions List
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("RUTAS Y MISIONES ACTIVAS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(GuatemalaData.missions) { mission ->
            val startDept = GuatemalaData.byId(mission.startDeptId)
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(1.dp, MistBorder, RoundedCornerShape(16.dp))
                    .clickable {
                        onSelectMode(mission.mode, mission)
                        onStartDrive()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mission.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${startDept.name} · ${mission.description}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("+Q${mission.rewardQuetzales}", style = MaterialTheme.typography.labelLarge, color = LavaAmber)
                        Text("+${mission.rewardXp} XP", style = MaterialTheme.typography.labelSmall, color = MayaJade)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateCard,
        modifier = modifier.border(1.dp, MistBorder, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DestinationCard(
    title: String,
    subtitle: String,
    imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = if (LocalInspectionMode.current) painterResource(imageRes) else null
    Box(
        modifier = modifier
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MistBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = imageRes,
            contentDescription = title,
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.3f to Color.Transparent,
                        1f to ObsidianNight.copy(alpha = 0.9f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = QuetzalCyan, maxLines = 1)
        }
    }
}
