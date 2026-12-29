package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BikeCatalog
import com.example.data.Department
import com.example.data.ExhaustStyle
import com.example.data.GameMode
import com.example.data.GameRepository
import com.example.data.GuatemalaData
import com.example.data.LodQuality
import com.example.data.MissionDef
import com.example.data.MultiplayerRoom
import com.example.data.RoomRider
import com.example.data.SimulationHudState
import com.example.data.TimeOfDay
import com.example.data.UiState
import com.example.data.UserBikeState
import com.example.data.UserProfile
import com.example.data.WeatherType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    initialDisplayName: String?
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(profile ?: UserProfile(userId = currentUserId, displayName = initialDisplayName ?: "Piloto GT"))
        }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Profile observe error", root)
            emit(UiState.Error(root.message ?: "No se pudo cargar tu perfil"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val bikesState: StateFlow<UiState<List<UserBikeState>>> = repository.observeUserBikes(currentUserId)
        .map<List<UserBikeState>, UiState<List<UserBikeState>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Bikes observe error", root)
            emit(UiState.Error(root.message ?: "No se pudo cargar el garaje"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val roomsState: StateFlow<UiState<List<MultiplayerRoom>>> = repository.observeActiveRooms()
        .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Rooms observe error", root)
            emit(UiState.Error(root.message ?: "No se pudieron cargar salas"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    val roomRidersState: StateFlow<List<RoomRider>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomRiders(roomId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Room riders error", fsErr ?: error)
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Transient driving session state
    private val _selectedMode = MutableStateFlow(GameMode.OPEN_WORLD)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _selectedWeather = MutableStateFlow(WeatherType.CLEAR)
    val selectedWeather: StateFlow<WeatherType> = _selectedWeather.asStateFlow()

    private val _selectedTime = MutableStateFlow(TimeOfDay.SUNSET)
    val selectedTime: StateFlow<TimeOfDay> = _selectedTime.asStateFlow()

    private val _activeMission = MutableStateFlow<MissionDef?>(null)
    val activeMission: StateFlow<MissionDef?> = _activeMission.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _lastAwardedMissionId = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(currentUserId, initialDisplayName)
        }
    }

    fun currentProfile(): UserProfile =
        (profileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)

    fun currentBikes(): List<UserBikeState> =
        (bikesState.value as? UiState.Success)?.data ?: emptyList()

    fun bikeStateFor(bikeId: String): UserBikeState {
        val existing = currentBikes().firstOrNull { it.bikeId == bikeId }
        if (existing != null) return existing
        val spec = BikeCatalog.bikeById(bikeId)
        return UserBikeState(
            userId = currentUserId,
            bikeId = bikeId,
            paintHex = spec.defaultPaintHex,
            wheelHex = spec.defaultWheelHex,
            exhaustStyle = ExhaustStyle.STOCK.name
        )
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun setMode(mode: GameMode, mission: MissionDef? = null) {
        _selectedMode.value = mode
        _activeMission.value = mission
        _lastAwardedMissionId.value = null
        if (mission != null) {
            selectDepartment(mission.startDeptId)
        }
    }

    fun setWeather(weather: WeatherType) {
        _selectedWeather.value = weather
    }

    fun setTimeOfDay(time: TimeOfDay) {
        _selectedTime.value = time
    }

    fun selectDepartment(deptId: String) {
        val dept = GuatemalaData.byId(deptId)
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("selectedDeptId" to dept.id))
        }
    }

    fun selectBike(bikeId: String) {
        val profile = currentProfile()
        if (bikeId !in profile.ownedBikeIds) return
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("selectedBikeId" to bikeId))
        }
    }

    fun selectOutfit(outfitId: String) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("selectedOutfitId" to outfitId))
                .onSuccess { _actionMessage.value = "Vestimenta actualizada" }
        }
    }

    fun setLodQuality(quality: LodQuality) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("lodQuality" to quality.name))
                .onSuccess { _actionMessage.value = "Calidad gráfica: ${quality.label}" }
        }
    }

    fun buyBike(bikeId: String) {
        val profile = currentProfile()
        if (bikeId in profile.ownedBikeIds) {
            selectBike(bikeId)
            return
        }
        val spec = BikeCatalog.bikeById(bikeId)
        if (profile.quetzales < spec.priceQuetzales) {
            _actionMessage.value = "Necesitas Q${spec.priceQuetzales - profile.quetzales} más"
            return
        }
        viewModelScope.launch {
            val newOwned = (profile.ownedBikeIds + bikeId).distinct()
            val res = repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "quetzales" to (profile.quetzales - spec.priceQuetzales),
                    "ownedBikeIds" to newOwned,
                    "selectedBikeId" to bikeId
                )
            )
            if (res.isSuccess) {
                repository.upsertBikeState(
                    currentUserId,
                    UserBikeState(
                        userId = currentUserId,
                        bikeId = bikeId,
                        paintHex = spec.defaultPaintHex,
                        wheelHex = spec.defaultWheelHex
                    )
                )
                _actionMessage.value = "¡Compraste ${spec.name}!"
            } else {
                _actionMessage.value = "Error al guardar la compra"
            }
        }
    }

    fun customizeBikePaint(bikeId: String, paintHex: String) {
        val updated = bikeStateFor(bikeId).copy(paintHex = paintHex)
        viewModelScope.launch {
            repository.upsertBikeState(currentUserId, updated)
        }
    }

    fun customizeBikeWheels(bikeId: String, wheelHex: String) {
        val updated = bikeStateFor(bikeId).copy(wheelHex = wheelHex)
        viewModelScope.launch {
            repository.upsertBikeState(currentUserId, updated)
        }
    }

    fun buyOrEquipExhaust(bikeId: String, style: ExhaustStyle) {
        val profile = currentProfile()
        val current = bikeStateFor(bikeId)
        if (current.exhaustStyle == style.name) return
        val cost = style.cost.toLong()
        if (profile.quetzales < cost) {
            _actionMessage.value = "Saldo insuficiente (Q$cost)"
            return
        }
        viewModelScope.launch {
            if (cost > 0L) {
                repository.updateProfileFields(currentUserId, mapOf("quetzales" to (profile.quetzales - cost)))
            }
            repository.upsertBikeState(currentUserId, current.copy(exhaustStyle = style.name))
                .onSuccess { _actionMessage.value = "Escape ${style.label} instalado" }
        }
    }

    fun upgradeBikePart(bikeId: String, part: String) {
        val profile = currentProfile()
        val current = bikeStateFor(bikeId)
        val curLvl = when (part) {
            "engine" -> current.engineLvl
            "brakes" -> current.brakesLvl
            "suspension" -> current.suspensionLvl
            else -> current.tiresLvl
        }
        if (curLvl >= 5L) {
            _actionMessage.value = "Nivel máximo alcanzado"
            return
        }
        val cost = curLvl * 900L
        if (profile.quetzales < cost) {
            _actionMessage.value = "Necesitas Q$cost para mejorar"
            return
        }
        val next = when (part) {
            "engine" -> current.copy(engineLvl = curLvl + 1)
            "brakes" -> current.copy(brakesLvl = curLvl + 1)
            "suspension" -> current.copy(suspensionLvl = curLvl + 1)
            else -> current.copy(tiresLvl = curLvl + 1)
        }
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("quetzales" to (profile.quetzales - cost)))
            repository.upsertBikeState(currentUserId, next)
                .onSuccess { _actionMessage.value = "Mejora instalada (Nv. ${curLvl + 1})" }
        }
    }

    fun repairAndRefuel(bikeId: String) {
        val profile = currentProfile()
        val current = bikeStateFor(bikeId)
        val cost = 250L
        if (current.conditionPct >= 100L && current.fuelPct >= 100L) {
            _actionMessage.value = "Moto al 100%"
            return
        }
        if (profile.quetzales < cost) {
            _actionMessage.value = "Necesitas Q$cost para servicio"
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("quetzales" to (profile.quetzales - cost)))
            repository.upsertBikeState(currentUserId, current.copy(conditionPct = 100L, fuelPct = 100L))
                .onSuccess { _actionMessage.value = "Reparación y tanque lleno listos" }
        }
    }

    fun recordDriveCompletion(hud: SimulationHudState, dept: Department) {
        val profile = currentProfile()
        val missionKey = _activeMission.value?.id ?: "${_selectedMode.value.name}_${dept.id}"
        val alreadyRewarded = _lastAwardedMissionId.value == missionKey
        val earnedQ = if (hud.missionCompletedFlag && !alreadyRewarded) {
            _lastAwardedMissionId.value = missionKey
            _activeMission.value?.rewardQuetzales ?: 1600L
        } else 0L
        val earnedXp = if (earnedQ > 0L) _activeMission.value?.rewardXp ?: 250L else 0L
        val newKm = profile.totalKm + hud.distanceTraveledKm.toDouble().coerceAtLeast(0.0)
        val currentBike = bikeStateFor(profile.selectedBikeId)

        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "totalKm" to newKm,
                    "quetzales" to (profile.quetzales + earnedQ).coerceAtMost(10000000L),
                    "xp" to (profile.xp + earnedXp).coerceAtMost(10000000L),
                    "missionsCompleted" to (profile.missionsCompleted + if (earnedQ > 0L) 1L else 0L)
                )
            )
            repository.upsertBikeState(
                currentUserId,
                currentBike.copy(
                    conditionPct = hud.conditionPct.toLong().coerceIn(10L, 100L),
                    fuelPct = hud.fuelPct.toLong().coerceIn(0L, 100L)
                )
            )
            if (earnedQ > 0L) {
                _actionMessage.value = "¡Misión completada! +Q$earnedQ · +$earnedXp XP"
            }
        }
    }

    fun createMultiplayerRoom(roomName: String, deptId: String, mode: String, weather: WeatherType) {
        val profile = currentProfile()
        viewModelScope.launch {
            repository.createRoom(
                roomName = roomName,
                hostName = profile.displayName,
                departmentId = deptId,
                gameMode = mode,
                weather = weather.name,
                maxPlayers = 8L
            ).onSuccess { roomId ->
                _activeRoomId.value = roomId
                _actionMessage.value = "Sala creada · Lista para rodar"
            }.onFailure {
                _actionMessage.value = "No se pudo crear la sala"
            }
        }
    }

    fun joinRoom(room: MultiplayerRoom) {
        _activeRoomId.value = room.id
        selectDepartment(room.departmentId)
        val nextCount = (room.playerCount + 1L).coerceAtMost(room.maxPlayers)
        viewModelScope.launch {
            repository.updateRoomPlayerCount(room.id, nextCount, room.maxPlayers)
            _actionMessage.value = "Conectado a ${room.roomName}"
        }
    }

    fun leaveRoom() {
        val rid = _activeRoomId.value ?: return
        _activeRoomId.value = null
        viewModelScope.launch {
            repository.removeRiderPresence(rid)
        }
    }

    fun pushLivePresence(hud: SimulationHudState) {
        val rid = _activeRoomId.value ?: return
        val profile = currentProfile()
        val bike = bikeStateFor(profile.selectedBikeId)
        viewModelScope.launch {
            repository.publishRiderPresence(
                roomId = rid,
                displayName = profile.displayName,
                bikeId = profile.selectedBikeId,
                paintHex = bike.paintHex,
                departmentId = profile.selectedDeptId,
                hud = hud
            )
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}
