package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameRepository
import com.example.data.GuatemalaData
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.drive.DriveScreen
import com.example.ui.garage.GarageScreen
import com.example.ui.home.HomeScreen
import com.example.ui.map.GuatemalaMapScreen
import com.example.ui.multiplayer.MultiplayerScreen
import com.example.ui.resources.ResourcesScreen
import com.example.ui.theme.BasaltSurface
import com.example.ui.theme.MotoSimuladorTheme
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.QuetzalCyan
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Filled.Home),
    MAP("Mapa GT", Icons.Filled.Map),
    GARAGE("Garaje", Icons.Filled.Build),
    ONLINE("Online", Icons.Filled.Group),
    DRIVE("Conducir", Icons.Filled.TwoWheeler)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MotoSimuladorTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedGameHost(
                currentUserId = user.uid,
                displayName = user.displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedGameHost(
    currentUserId: String,
    displayName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val bikesState by vm.bikesState.collectAsStateWithLifecycle()
    val roomsState by vm.roomsState.collectAsStateWithLifecycle()
    val roomRiders by vm.roomRidersState.collectAsStateWithLifecycle()
    val activeRoomId by vm.activeRoomId.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val selectedWeather by vm.selectedWeather.collectAsStateWithLifecycle()
    val selectedTime by vm.selectedTime.collectAsStateWithLifecycle()
    val activeMission by vm.activeMission.collectAsStateWithLifecycle()
    val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showResources by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearMessage()
    }

    val profile = (profileState as? UiState.Success)?.data
        ?: UserProfile(userId = currentUserId, displayName = displayName ?: "Piloto GT")
    val bikes = (bikesState as? UiState.Success)?.data ?: emptyList()

    // Fullscreen immersive 3D driving view
    if (currentTab == AppTab.DRIVE && !showResources) {
        val dept = GuatemalaData.byId(profile.selectedDeptId)
        DriveScreen(
            profile = profile,
            bikeState = vm.bikeStateFor(profile.selectedBikeId),
            department = dept,
            mode = selectedMode,
            mission = activeMission,
            initialWeather = selectedWeather,
            initialTime = selectedTime,
            remoteRiders = roomRiders,
            activeRoomId = activeRoomId,
            onExitAndSave = { hud ->
                vm.recordDriveCompletion(hud, dept)
                currentTab = AppTab.HOME
            },
            onBroadcastPresence = { hud -> vm.pushLivePresence(hud) },
            onWeatherChanged = { vm.setWeather(it) },
            onTimeChanged = { vm.setTimeOfDay(it) }
        )
        return
    }

    if (profileState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = QuetzalCyan)
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp
        Scaffold(
            containerColor = ObsidianNight,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && !showResources) {
                    NavigationBar(containerColor = BasaltSurface) {
                        AppTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianNight,
                                    selectedTextColor = QuetzalCyan,
                                    indicatorColor = QuetzalCyan,
                                    unselectedIconColor = Color(0xFF9FB7C6),
                                    unselectedTextColor = Color(0xFF9FB7C6)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !showResources) {
                    NavigationRail(containerColor = BasaltSurface) {
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when {
                        showResources -> {
                            ResourcesScreen(
                                profile = profile,
                                onLodChanged = { vm.setLodQuality(it) },
                                onBack = { showResources = false },
                                onSignOut = {
                                    vm.leaveRoom()
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                        currentTab == AppTab.HOME -> {
                            HomeScreen(
                                profile = profile,
                                selectedMode = selectedMode,
                                selectedWeather = selectedWeather,
                                selectedTime = selectedTime,
                                onSelectMode = { mode, mission -> vm.setMode(mode, mission) },
                                onSelectWeather = { vm.setWeather(it) },
                                onSelectTime = { vm.setTimeOfDay(it) },
                                onSelectDept = { vm.selectDepartment(it) },
                                onStartDrive = { currentTab = AppTab.DRIVE },
                                onOpenMap = { currentTab = AppTab.MAP },
                                onOpenGarage = { currentTab = AppTab.GARAGE },
                                onOpenOnline = { currentTab = AppTab.ONLINE },
                                onOpenResources = { showResources = true }
                            )
                        }
                        currentTab == AppTab.MAP -> {
                            GuatemalaMapScreen(
                                currentDeptId = profile.selectedDeptId,
                                onSelectAndTravel = { deptId ->
                                    vm.selectDepartment(deptId)
                                    currentTab = AppTab.DRIVE
                                }
                            )
                        }
                        currentTab == AppTab.GARAGE -> {
                            GarageScreen(
                                profile = profile,
                                bikes = bikes,
                                onBuyOrSelectBike = { vm.buyBike(it) },
                                onPaintChanged = { id, hex -> vm.customizeBikePaint(id, hex) },
                                onWheelChanged = { id, hex -> vm.customizeBikeWheels(id, hex) },
                                onExhaustChanged = { id, st -> vm.buyOrEquipExhaust(id, st) },
                                onUpgradePart = { id, part -> vm.upgradeBikePart(id, part) },
                                onRepairRefuel = { vm.repairAndRefuel(it) },
                                onSelectOutfit = { vm.selectOutfit(it) }
                            )
                        }
                        currentTab == AppTab.ONLINE -> {
                            MultiplayerScreen(
                                roomsState = roomsState,
                                activeRoomId = activeRoomId,
                                roomRiders = roomRiders,
                                currentDeptId = profile.selectedDeptId,
                                currentWeather = selectedWeather,
                                onCreateRoom = { name, deptId, mode, w ->
                                    vm.createMultiplayerRoom(name, deptId, mode, w)
                                },
                                onJoinRoom = { vm.joinRoom(it) },
                                onLeaveRoom = { vm.leaveRoom() },
                                onLaunchDrive = { currentTab = AppTab.DRIVE }
                            )
                        }
                    }
                }
            }
        }
    }
}
