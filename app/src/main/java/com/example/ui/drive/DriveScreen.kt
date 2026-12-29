package com.example.ui.drive

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BikeCatalog
import com.example.data.CameraMode
import com.example.data.Department
import com.example.data.GameMode
import com.example.data.LodQuality
import com.example.data.MissionDef
import com.example.data.RoomRider
import com.example.data.SimulationHudState
import com.example.data.TimeOfDay
import com.example.data.UserBikeState
import com.example.data.UserProfile
import com.example.data.WeatherType
import com.example.data.safeLodQuality
import com.example.engine.ControlInputs
import com.example.engine.EngineAudioSynth
import com.example.engine.GuatemalaGlRenderer
import com.example.engine.GuatemalaGlSurface
import com.example.ui.theme.FuegoCrimson
import com.example.ui.theme.LavaAmber
import com.example.ui.theme.LavaGlow
import com.example.ui.theme.MayaJade
import com.example.ui.theme.MistBorder
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.SlateCard
import kotlinx.coroutines.delay

@Composable
fun DriveScreen(
    profile: UserProfile,
    bikeState: UserBikeState,
    department: Department,
    mode: GameMode,
    mission: MissionDef?,
    initialWeather: WeatherType,
    initialTime: TimeOfDay,
    remoteRiders: List<RoomRider>,
    activeRoomId: String?,
    onExitAndSave: (SimulationHudState) -> Unit,
    onBroadcastPresence: (SimulationHudState) -> Unit,
    onWeatherChanged: (WeatherType) -> Unit,
    onTimeChanged: (TimeOfDay) -> Unit
) {
    val activeBike = remember(profile.selectedBikeId) { BikeCatalog.bikeById(profile.selectedBikeId) }
    val audio = remember { EngineAudioSynth() }
    var hud by remember { mutableStateOf(SimulationHudState(activeZoneName = department.capital)) }
    var weather by remember(initialWeather) { mutableStateOf(initialWeather) }
    var timeOfDay by remember(initialTime) { mutableStateOf(initialTime) }
    var cameraMode by remember { mutableStateOf(CameraMode.CHASE) }
    var muted by remember { mutableStateOf(false) }

    var holdLeft by remember { mutableStateOf(false) }
    var holdRight by remember { mutableStateOf(false) }
    var holdGas by remember { mutableStateOf(false) }
    var holdBrake by remember { mutableStateOf(false) }

    val renderer = remember {
        GuatemalaGlRenderer(
            garageMode = false,
            audio = audio,
            onHudUpdate = { latest -> hud = latest }
        )
    }

    // Initialize world & audio lifecycle
    LaunchedEffect(department.id, mode, mission?.id) {
        renderer.physics.resetForDepartment(department, mode, mission)
        renderer.physics.fuelPct = bikeState.fuelPct.toFloat().coerceIn(5f, 100f)
        renderer.physics.conditionPct = bikeState.conditionPct.toFloat().coerceIn(10f, 100f)
        renderer.physics.weather = weather
        renderer.physics.timeOfDayHours = timeOfDay.hour
    }

    LaunchedEffect(activeBike, bikeState, profile.selectedOutfitId, profile.lodQuality) {
        renderer.activeBike = activeBike
        renderer.activeBikeState = bikeState
        renderer.activeOutfitId = profile.selectedOutfitId
        renderer.lodQuality = safeLodQuality(profile.lodQuality)
    }

    LaunchedEffect(remoteRiders) {
        renderer.remoteRiders = remoteRiders.filter { it.userId != profile.userId }
    }

    LaunchedEffect(cameraMode) {
        renderer.cameraMode = cameraMode
    }

    LaunchedEffect(holdLeft, holdRight, holdGas, holdBrake) {
        renderer.inputs = ControlInputs(
            throttle = holdGas,
            brake = holdBrake,
            steerLeft = holdLeft,
            steerRight = holdRight,
            walkForward = holdGas,
            walkBackward = holdBrake
        )
    }

    // Live multiplayer presence sync every ~2s when connected to a room
    LaunchedEffect(activeRoomId) {
        while (!activeRoomId.isNullOrBlank()) {
            onBroadcastPresence(hud)
            delay(2000L)
        }
    }

    DisposableEffect(Unit) {
        audio.start()
        onDispose {
            audio.stop()
        }
    }

    BackHandler {
        onExitAndSave(hud)
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        // Fullscreen 3D OpenGL ES World
        GuatemalaGlSurface(
            renderer = renderer,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianNight.copy(alpha = 0.72f),
                        modifier = Modifier.border(1.dp, MistBorder, CircleShape)
                    ) {
                        IconButton(
                            onClick = { onExitAndSave(hud) },
                            modifier = Modifier.testTag("drive_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Salir", tint = Color.White)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianNight.copy(alpha = 0.72f),
                        modifier = Modifier.border(1.dp, MistBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(
                                "${department.name} · ${department.highwayCode}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                "${hud.roadSurface.label} · ${hud.fps} FPS · ${if (activeRoomId != null) "${remoteRiders.size} online" else "${hud.activeChunks} zonas LOD"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = QuetzalCyan
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Weather cycler
                    HudIconChip(
                        icon = Icons.Filled.Cloud,
                        tint = QuetzalCyan,
                        contentDescription = "Cambiar clima",
                        onClick = {
                            val next = WeatherType.entries[(weather.ordinal + 1) % WeatherType.entries.size]
                            weather = next
                            renderer.physics.weather = next
                            onWeatherChanged(next)
                            renderer.physics.pushNotification("Clima: ${next.label}")
                        }
                    )
                    // Time of day cycler
                    HudIconChip(
                        icon = Icons.Filled.WbSunny,
                        tint = LavaAmber,
                        contentDescription = "Cambiar hora",
                        onClick = {
                            val next = TimeOfDay.entries[(timeOfDay.ordinal + 1) % TimeOfDay.entries.size]
                            timeOfDay = next
                            renderer.physics.timeOfDayHours = next.hour
                            onTimeChanged(next)
                            renderer.physics.pushNotification("Hora: ${next.label}")
                        }
                    )
                    // Camera mode
                    HudIconChip(
                        icon = Icons.Filled.CameraAlt,
                        tint = Color.White,
                        contentDescription = "Cambiar cámara",
                        onClick = {
                            val next = CameraMode.entries[(cameraMode.ordinal + 1) % CameraMode.entries.size]
                            cameraMode = next
                            renderer.physics.pushNotification("Cámara: ${next.label}")
                        }
                    )
                    // Mute audio
                    HudIconChip(
                        icon = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        tint = if (muted) FuegoCrimson else MayaJade,
                        contentDescription = "Silenciar motor",
                        onClick = {
                            muted = !muted
                            audio.setMuted(muted)
                        }
                    )
                }
            }

            // Mission / Race progress chip
            if (hud.checkpointsTotal > 0) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianNight.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .border(1.dp, LavaAmber, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        if (mode == GameMode.SPEED_CHALLENGE || mission?.mode == GameMode.SPEED_CHALLENGE) {
                            "RADAR · ${hud.missionDistanceM.toInt()} m · Récord ${hud.speedTrapBestKmh.toInt()} km/h"
                        } else {
                            "PUNTOS ${hud.checkpointsPassed}/${hud.checkpointsTotal} · ${hud.missionDistanceM.toInt()} m · ${hud.missionElapsedSec.toInt()}s"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = LavaGlow,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Toast notification banner
            AnimatedVisibility(visible = hud.lastNotification != null) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = QuetzalCyan.copy(alpha = 0.9f)
                    ) {
                        Text(
                            hud.lastNotification.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = ObsidianNight,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Gasolinera / Taller prompt
            AnimatedVisibility(visible = hud.nearServiceType != null) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    val isGas = hud.nearServiceType == "GASOLINERA"
                    Button(
                        onClick = {
                            if (isGas) renderer.physics.refuelAtStation() else renderer.physics.repairAtWorkshop()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isGas) LavaAmber else MayaJade, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(if (isGas) Icons.Filled.LocalGasStation else Icons.Filled.Build, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGas) "Llenar gasolina" else "Reparar moto")
                    }
                }
            }
        }

        // Mission Complete Celebration Overlay
        if (hud.missionCompletedFlag) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianNight.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SlateCard,
                    modifier = Modifier
                        .padding(24.dp)
                        .border(2.dp, QuetzalCyan, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("¡META ALCANZADA!", style = MaterialTheme.typography.headlineLarge, color = QuetzalCyan)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            mission?.title ?: department.landmarkName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Tiempo: ${hud.missionElapsedSec.toInt()} s · Vel. máx.: ${hud.maxSpeedRecordKmh.toInt()} km/h",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { onExitAndSave(hud) },
                            colors = ButtonDefaults.buttonColors(containerColor = LavaAmber, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("Reclamar Q${mission?.rewardQuetzales ?: 1600L}", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        // Bottom Controls & Telemetry Cluster
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Secondary light/signal/mount bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudTogglePill("◀", hud.leftSignalOn || hud.hazardOn, LavaAmber) {
                        renderer.physics.leftSignalOn = !renderer.physics.leftSignalOn
                        if (renderer.physics.leftSignalOn) renderer.physics.rightSignalOn = false
                    }
                    HudTogglePill("▶", hud.rightSignalOn || hud.hazardOn, LavaAmber) {
                        renderer.physics.rightSignalOn = !renderer.physics.rightSignalOn
                        if (renderer.physics.rightSignalOn) renderer.physics.leftSignalOn = false
                    }
                    HudTogglePill("⚠", hud.hazardOn, FuegoCrimson) {
                        renderer.physics.hazardOn = !renderer.physics.hazardOn
                    }
                    HudIconChip(
                        icon = Icons.Filled.Highlight,
                        tint = if (hud.headlightsOn) LavaGlow else Color.Gray,
                        contentDescription = "Luces",
                        onClick = { renderer.physics.headlightsOn = !renderer.physics.headlightsOn }
                    )
                }

                // Mount / Dismount (Subir / Bajar de la moto)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (hud.mounted) SlateCard.copy(alpha = 0.88f) else QuetzalCyan,
                    modifier = Modifier
                        .height(48.dp)
                        .border(1.dp, QuetzalCyan, RoundedCornerShape(50))
                        .clickable { renderer.physics.toggleMount() }
                        .testTag("drive_mount_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = if (hud.mounted) Icons.AutoMirrored.Filled.DirectionsRun else Icons.Filled.TwoWheeler,
                            contentDescription = null,
                            tint = if (hud.mounted) QuetzalCyan else ObsidianNight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (hud.mounted) "Bajar" else "Subir",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hud.mounted) Color.White else ObsidianNight
                        )
                    }
                }
            }

            // Main driving controls: Left Steer | Center Dash | Right Brake/Gas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Steering Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HoldControlButton(
                        label = "IZQ",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        active = holdLeft,
                        accent = QuetzalCyan,
                        tag = "steer_left_button",
                        onHoldChange = { holdLeft = it }
                    )
                    HoldControlButton(
                        label = "DER",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        active = holdRight,
                        accent = QuetzalCyan,
                        tag = "steer_right_button",
                        onHoldChange = { holdRight = it }
                    )
                }

                // Speedometer / Gear / RPM Center Cluster
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianNight.copy(alpha = 0.84f),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .border(1.dp, MistBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(
                            progress = { (hud.rpm / hud.maxRpm.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                            color = if (hud.rpm / hud.maxRpm > 0.85f) FuegoCrimson else QuetzalCyan,
                            trackColor = SlateCard,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${hud.speedKmh.toInt()}",
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
                                color = Color.White
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("km/h", style = MaterialTheme.typography.labelSmall, color = QuetzalCyan)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SlateCard,
                                modifier = Modifier
                                    .size(width = 34.dp, height = 28.dp)
                                    .clickable { renderer.physics.shiftDown() }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text("-", color = Color.White, style = MaterialTheme.typography.labelLarge) }
                            }
                            Text(
                                text = "${if (hud.gear == 0) "N" else hud.gear} ${if (hud.manualGear) "M" else "A"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = LavaAmber,
                                modifier = Modifier
                                    .clickable { renderer.physics.manualGear = !renderer.physics.manualGear }
                                    .padding(horizontal = 4.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SlateCard,
                                modifier = Modifier
                                    .size(width = 34.dp, height = 28.dp)
                                    .clickable { renderer.physics.shiftUp() }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text("+", color = Color.White, style = MaterialTheme.typography.labelLarge) }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("G ${hud.fuelPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = if (hud.fuelPct < 20f) FuegoCrimson else LavaGlow)
                            Text("M ${hud.conditionPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = MayaJade)
                        }
                    }
                }

                // Brake & Throttle Pedals
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HoldPedalButton(
                        label = "FRENO",
                        active = holdBrake,
                        baseColor = FuegoCrimson,
                        heightDp = 72,
                        tag = "brake_button",
                        onHoldChange = { holdBrake = it }
                    )
                    HoldPedalButton(
                        label = if (hud.mounted) "GAS" else "CAM.",
                        active = holdGas,
                        baseColor = MayaJade,
                        heightDp = 86,
                        tag = "throttle_button",
                        onHoldChange = { holdGas = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    accent: Color,
    tag: String,
    onHoldChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) accent.copy(alpha = 0.85f) else ObsidianNight.copy(alpha = 0.72f),
        modifier = Modifier
            .size(width = 56.dp, height = 66.dp)
            .border(1.5.dp, if (active) Color.White else accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onHoldChange(true)
                        tryAwaitRelease()
                        onHoldChange(false)
                    }
                )
            }
            .testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = if (active) ObsidianNight else Color.White, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) ObsidianNight else Color.White)
        }
    }
}

@Composable
private fun HoldPedalButton(
    label: String,
    active: Boolean,
    baseColor: Color,
    heightDp: Int,
    tag: String,
    onHoldChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) baseColor else ObsidianNight.copy(alpha = 0.76f),
        modifier = Modifier
            .size(width = 60.dp, height = heightDp.dp)
            .border(1.5.dp, baseColor, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onHoldChange(true)
                        tryAwaitRelease()
                        onHoldChange(false)
                    }
                )
            }
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) ObsidianNight else baseColor
            )
        }
    }
}

@Composable
private fun HudIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = ObsidianNight.copy(alpha = 0.72f),
        modifier = Modifier.border(1.dp, MistBorder, CircleShape)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun HudTogglePill(text: String, active: Boolean, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) color else ObsidianNight.copy(alpha = 0.72f),
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, if (active) Color.White else MistBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = if (active) ObsidianNight else Color.White)
        }
    }
}
