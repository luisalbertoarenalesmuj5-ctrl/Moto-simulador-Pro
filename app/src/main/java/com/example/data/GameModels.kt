package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameMode(val label: String, val shortLabel: String, val description: String) {
    OPEN_WORLD("Mundo Abierto", "Mundo", "Recorre los 22 departamentos con tráfico, clima y estaciones"),
    RACE("Carreras", "Carrera", "Vueltas cronometradas por rutas de volcanes y carreteras"),
    MISSIONS("Misiones", "Misión", "Entregas rápidas, miradores turísticos y rutas de emergencia"),
    FREE_ROAM("Exploración Libre", "Libre", "Baja de la moto y camina por pueblos, templos y plazas"),
    INTERDEPT("Viaje Interdept.", "Viaje", "Rutas reales entre ciudades y pueblos de Guatemala"),
    SPEED_CHALLENGE("Desafío Velocidad", "Velocidad", "Radares de velocidad y récords por carretera"),
    MULTIPLAYER("Multijugador", "Online", "Rodadas sincronizadas en vivo con otros pilotos")
}

enum class WeatherType(val label: String, val gripFactor: Float, val fogDensity: Float) {
    CLEAR("Despejado", 1.0f, 0.0020f),
    FOG("Neblina", 0.90f, 0.0075f),
    RAIN("Lluvia", 0.76f, 0.0046f),
    STORM("Tormenta", 0.66f, 0.0068f)
}

enum class TimeOfDay(val label: String, val hour: Float) {
    DAWN("Amanecer", 6.2f),
    DAY("Día", 13.0f),
    SUNSET("Atardecer", 17.8f),
    NIGHT("Noche", 22.0f)
}

enum class CameraMode(val label: String) {
    CHASE("Persecución"),
    COCKPIT("Cabina"),
    ORBIT("Orbital")
}

enum class LodQuality(val label: String, val drawDistance: Float, val detailSegments: Int) {
    LOW("Baja · Ahorro", 260f, 1),
    MEDIUM("Media · Balance", 380f, 2),
    HIGH("Alta · HD", 520f, 3)
}

enum class ExhaustStyle(val label: String, val powerBonus: Float, val cost: Int) {
    STOCK("Original", 0f, 0),
    SPORT("Deportivo", 0.06f, 1800),
    TITANIUM("Titanio Pro", 0.12f, 4200)
}

enum class BikeCategory(val label: String) {
    SPORT("Deportiva"),
    RACE("Carreras"),
    CROSS("Cross"),
    ENDURO("Enduro"),
    STREET("Calle"),
    TOURING("Touring")
}

enum class RoadSurface(val label: String, val grip: Float) {
    ASPHALT("Asfalto", 1.0f),
    COBBLESTONE("Adoquín Colonial", 0.85f),
    VOLCANIC_GRAVEL("Terracería Volcánica", 0.72f),
    JUNGLE_DIRT("Camino de Selva", 0.68f)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val displayName: String = "Piloto GT",
    val quetzales: Long = 12500L,
    val totalKm: Double = 0.0,
    val xp: Long = 0L,
    val missionsCompleted: Long = 0L,
    val selectedBikeId: String = "calle_quetzal_400",
    val selectedOutfitId: String = "cuero_pro",
    val selectedDeptId: String = "sacatepequez",
    val ownedBikeIds: List<String> = listOf("calle_quetzal_400", "cross_fuego_250"),
    val lodQuality: String = LodQuality.MEDIUM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBikeState(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val bikeId: String = "",
    val paintHex: String = "#1CD9C8",
    val wheelHex: String = "#D1DCE3",
    val exhaustStyle: String = ExhaustStyle.STOCK.name,
    val conditionPct: Long = 100L,
    val fuelPct: Long = 100L,
    val engineLvl: Long = 1L,
    val brakesLvl: Long = 1L,
    val suspensionLvl: Long = 1L,
    val tiresLvl: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MultiplayerRoom(
    @DocumentId val id: String = "",
    val hostUserId: String = "",
    val hostName: String = "",
    val roomName: String = "",
    val departmentId: String = "sacatepequez",
    val gameMode: String = "OPEN_WORLD",
    val weather: String = "CLEAR",
    val status: String = "OPEN",
    val maxPlayers: Long = 8L,
    val playerCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomRider(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bikeId: String = "calle_quetzal_400",
    val paintHex: String = "#1CD9C8",
    val departmentId: String = "sacatepequez",
    val speedKmh: Double = 0.0,
    val posX: Double = 0.0,
    val posZ: Double = 0.0,
    val headingDeg: Double = 0.0,
    val mounted: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SimulationHudState(
    val speedKmh: Float = 0f,
    val maxSpeedRecordKmh: Float = 0f,
    val rpm: Float = 1200f,
    val maxRpm: Float = 12000f,
    val gear: Int = 1,
    val manualGear: Boolean = false,
    val leanDeg: Float = 0f,
    val suspensionOffset: Float = 0f,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val headingDeg: Float = 0f,
    val distanceTraveledKm: Float = 0f,
    val fuelPct: Float = 100f,
    val conditionPct: Float = 100f,
    val mounted: Boolean = true,
    val headlightsOn: Boolean = true,
    val leftSignalOn: Boolean = false,
    val rightSignalOn: Boolean = false,
    val hazardOn: Boolean = false,
    val braking: Boolean = false,
    val nearServiceType: String? = null, // "GASOLINERA" or "TALLER"
    val activeZoneName: String = "Antigua Guatemala",
    val roadSurface: RoadSurface = RoadSurface.ASPHALT,
    val fps: Int = 60,
    val activeChunks: Int = 9,
    val missionElapsedSec: Float = 0f,
    val checkpointsPassed: Int = 0,
    val checkpointsTotal: Int = 0,
    val missionDistanceM: Float = 0f,
    val speedTrapBestKmh: Float = 0f,
    val speedTrapTriggered: Boolean = false,
    val missionCompletedFlag: Boolean = false,
    val lastNotification: String? = null,
    val notificationSeq: Int = 0
)

fun safeLodQuality(raw: String): LodQuality =
    LodQuality.entries.firstOrNull { it.name == raw } ?: LodQuality.MEDIUM

fun safeExhaustStyle(raw: String): ExhaustStyle =
    ExhaustStyle.entries.firstOrNull { it.name == raw } ?: ExhaustStyle.STOCK

fun safeWeather(raw: String): WeatherType =
    WeatherType.entries.firstOrNull { it.name == raw } ?: WeatherType.CLEAR
