package com.example.ui.multiplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BikeCatalog
import com.example.data.GuatemalaData
import com.example.data.MultiplayerRoom
import com.example.data.RoomRider
import com.example.data.UiState
import com.example.data.WeatherType
import com.example.ui.theme.BasaltSurface
import com.example.ui.theme.FuegoCrimson
import com.example.ui.theme.LavaAmber
import com.example.ui.theme.MayaJade
import com.example.ui.theme.MistBorder
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.SlateCard

@Composable
fun MultiplayerScreen(
    roomsState: UiState<List<MultiplayerRoom>>,
    activeRoomId: String?,
    roomRiders: List<RoomRider>,
    currentDeptId: String,
    currentWeather: WeatherType,
    onCreateRoom: (String, String, String, WeatherType) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onLeaveRoom: () -> Unit,
    onLaunchDrive: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roomName by remember { mutableStateOf("Rodada Volcán de Fuego") }
    var selectedDept by remember(currentDeptId) { mutableStateOf(currentDeptId) }
    var selectedMode by remember { mutableStateOf("OPEN_WORLD") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("MULTIJUGADOR ONLINE", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text(
                    "Rueda en vivo con otros pilotos en tiempo real vía Firebase Firestore.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Room Connected Banner
        if (!activeRoomId.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SlateCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, MayaJade, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("SALA ACTIVA · EN LÍNEA", style = MaterialTheme.typography.labelLarge, color = MayaJade)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${roomRiders.size.coerceAtLeast(1)} pilotos sincronizados",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        roomRiders.forEach { rider ->
                            val bike = BikeCatalog.bikeById(rider.bikeId)
                            val dept = GuatemalaData.byId(rider.departmentId)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${rider.displayName} · ${bike.name}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Text("${dept.name} · ${rider.speedKmh.toInt()} km/h", style = MaterialTheme.typography.labelSmall, color = QuetzalCyan)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onLaunchDrive,
                                colors = ButtonDefaults.buttonColors(containerColor = QuetzalCyan, contentColor = ObsidianNight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Entrar al 3D")
                            }
                            Button(
                                onClick = onLeaveRoom,
                                colors = ButtonDefaults.buttonColors(containerColor = FuegoCrimson.copy(alpha = 0.2f), contentColor = FuegoCrimson),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Salir")
                            }
                        }
                    }
                }
            }
        }

        // Create Room Panel
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MistBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CREAR RODADA", style = MaterialTheme.typography.labelLarge, color = LavaAmber)
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { if (it.length <= 44) roomName = it },
                        label = { Text("Nombre de la sala") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = QuetzalCyan,
                            unfocusedBorderColor = MistBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("room_name_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val quickDepts = listOf("sacatepequez", "solola", "peten", "guatemala", "escuintla", "quetzaltenango", "izabal", "alta_verapaz")
                        items(quickDepts) { id ->
                            val d = GuatemalaData.byId(id)
                            val sel = selectedDept == id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) QuetzalCyan.copy(alpha = 0.22f) else BasaltSurface,
                                modifier = Modifier
                                    .height(48.dp)
                                    .border(1.dp, if (sel) QuetzalCyan else MistBorder, RoundedCornerShape(10.dp))
                                    .clickable { selectedDept = id }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(d.name, style = MaterialTheme.typography.labelLarge, color = if (sel) QuetzalCyan else Color.White)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("OPEN_WORLD" to "Mundo", "RACE" to "Carrera", "FREE_ROAM" to "Libre").forEach { (code, label) ->
                            val sel = selectedMode == code
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) LavaAmber.copy(alpha = 0.22f) else BasaltSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .border(1.dp, if (sel) LavaAmber else MistBorder, RoundedCornerShape(10.dp))
                                    .clickable { selectedMode = code }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) LavaAmber else Color.White)
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { onCreateRoom(roomName, selectedDept, selectedMode, currentWeather) },
                        colors = ButtonDefaults.buttonColors(containerColor = QuetzalCyan, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_room_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Crear y abrir sala", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        item {
            Text("SALAS ACTIVAS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        when (roomsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = QuetzalCyan)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SlateCard,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    ) {
                        Text(roomsState.message, color = FuegoCrimson, modifier = Modifier.padding(16.dp))
                    }
                }
            }
            is UiState.Success -> {
                val rooms = roomsState.data
                if (rooms.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = BasaltSurface,
                            modifier = Modifier.fillMaxWidth().border(1.dp, MistBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.Group, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("No hay salas activas todavía", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text("Crea la primera rodada para invitar a otros pilotos.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(rooms, key = { it.id }) { room ->
                        val dept = GuatemalaData.byId(room.departmentId)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SlateCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (room.id == activeRoomId) MayaJade else MistBorder, RoundedCornerShape(16.dp))
                                .clickable { onJoinRoom(room) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.TwoWheeler, contentDescription = null, tint = QuetzalCyan, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(room.roomName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text("${dept.name} · Anfitrión: ${room.hostName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ObsidianNight.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        "${room.playerCount}/${room.maxPlayers}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LavaAmber,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
