package com.example.engine

import com.example.data.BikeSpec
import com.example.data.Department
import com.example.data.ExhaustStyle
import com.example.data.GameMode
import com.example.data.MissionDef
import com.example.data.RoadSurface
import com.example.data.SimulationHudState
import com.example.data.UserBikeState
import com.example.data.WeatherType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class TrafficType { CHICKEN_BUS, TRUCK, PICKUP, SEDAN, MOTOTAXI }

data class TrafficVehicle(
    var id: Int,
    var type: TrafficType,
    var x: Float,
    var z: Float,
    var speedMs: Float,
    var laneDir: Float, // +1 toward -Z (forward), -1 toward +Z (oncoming)
    var colorHex: Int
)

data class ControlInputs(
    val throttle: Boolean = false,
    val brake: Boolean = false,
    val steerLeft: Boolean = false,
    val steerRight: Boolean = false,
    val walkForward: Boolean = false,
    val walkBackward: Boolean = false
)

/**
 * Pure Kotlin real-time motorcycle & dismounted rider physics engine.
 * Includes manual/auto 6-speed gearbox, suspension compression, lean banking,
 * surface/weather grip, fuel/wear, local Guatemalan traffic, and mission checkpoints.
 */
class BikePhysicsEngine {
    // World pose of motorcycle
    var bikeX = 0f
    var bikeY = 0f
    var bikeZ = 0f
    var bikeHeadingRad = 0f // 0 = facing -Z
    var speedMs = 0f
    var wheelAngleRad = 0f
    var leanRad = 0f
    var steerVisualRad = 0f
    var suspensionOffset = 0f
    private var suspensionVel = 0f

    // Rider pose when dismounted
    var mounted = true
    var riderX = 0f
    var riderZ = 0f
    var riderHeadingRad = 0f
    var walkCyclePhase = 0f

    // Gearbox & engine
    var gear = 1
    var manualGear = false
    var rpm = 1250f
    var distanceM = 0f
    var fuelPct = 100f
    var conditionPct = 100f
    var maxSpeedRecordKmh = 0f

    // Lights & signals
    var headlightsOn = true
    var leftSignalOn = false
    var rightSignalOn = false
    var hazardOn = false
    var signalBlinkPhase = 0f

    // Environment & mission
    var timeOfDayHours = 17.6f
    var autoCycleDayNight = false
    var weather: WeatherType = WeatherType.CLEAR
    var department: Department? = null
    var activeMission: MissionDef? = null
    var gameMode: GameMode = GameMode.OPEN_WORLD
    var checkpointsPassed = 0
    var missionElapsedSec = 0f
    var missionCompleted = false
    var speedTrapBestKmh = 0f
    var speedTrapTriggered = false
    private var notificationText: String? = null
    private var notificationTimer = 0f
    private var notificationSeq = 0

    // Traffic & checkpoints
    val traffic: MutableList<TrafficVehicle> = mutableListOf()
    val checkpointPositionsZ: MutableList<Float> = mutableListOf()
    val gasStationsZ = listOf(-160f, -520f, -920f, -1320f)
    val workshopsZ = listOf(-300f, -720f, -1120f)
    val trafficLightsZ = listOf(-120f, -380f, -660f, -960f)

    // Road curve function shared identically with the 3D terrain & road mesh generator!
    fun roadCenterX(z: Float): Float {
        return sin(z * 0.0085f) * 26f + sin(z * 0.0032f) * 44f
    }

    fun roadSlopeX(z: Float): Float {
        return cos(z * 0.0085f) * 26f * 0.0085f + cos(z * 0.0032f) * 44f * 0.0032f
    }

    fun roadElevationY(z: Float): Float {
        val altScale = ((department?.altitudeM ?: 1500) / 1500f).coerceIn(0.2f, 2.5f)
        return (sin(z * 0.0052f) * 3.8f + cos(z * 0.0021f) * 2.1f) * (0.45f + altScale * 0.35f)
    }

    fun resetForDepartment(dept: Department, mode: GameMode, mission: MissionDef?) {
        department = dept
        gameMode = mode
        activeMission = mission
        bikeX = roadCenterX(0f) + 2.2f
        bikeZ = 0f
        bikeY = roadElevationY(0f)
        bikeHeadingRad = 0f
        speedMs = 0f
        leanRad = 0f
        steerVisualRad = 0f
        suspensionOffset = 0f
        suspensionVel = 0f
        gear = 1
        rpm = 1250f
        mounted = true
        riderX = bikeX + 1.4f
        riderZ = bikeZ
        riderHeadingRad = 0f
        distanceM = 0f
        checkpointsPassed = 0
        missionElapsedSec = 0f
        missionCompleted = false
        speedTrapBestKmh = 0f
        speedTrapTriggered = false
        checkpointPositionsZ.clear()
        if (mission != null) {
            for (i in 1..mission.checkpointCount) {
                checkpointPositionsZ.add(-i * mission.checkpointSpacingM)
            }
        } else if (mode == GameMode.RACE) {
            for (i in 1..5) checkpointPositionsZ.add(-i * 115f)
        } else if (mode == GameMode.SPEED_CHALLENGE) {
            checkpointPositionsZ.add(-220f)
        }
        spawnTraffic()
        pushNotification("${dept.name} · ${dept.highwayCode}")
    }

    private fun spawnTraffic() {
        traffic.clear()
        val colors = listOf(0xFFE59E22.toInt(), 0xFFDC2626.toInt(), 0xFF0EA5E9.toInt(), 0xFF10B981.toInt(), 0xFFE2E8F0.toInt(), 0xFFFACC15.toInt())
        val types = TrafficType.entries
        for (i in 0 until 14) {
            val z = -55f - i * 48f
            val laneDir = if (i % 2 == 0) 1f else -1f
            val laneOffset = if (laneDir > 0f) 3.4f else -3.4f
            val type = when {
                i % 5 == 0 -> TrafficType.CHICKEN_BUS
                i % 4 == 0 -> TrafficType.TRUCK
                i % 3 == 0 -> TrafficType.MOTOTAXI
                else -> types[i % types.size]
            }
            val baseSpeed = when (type) {
                TrafficType.CHICKEN_BUS -> 11.5f
                TrafficType.TRUCK -> 9.8f
                TrafficType.MOTOTAXI -> 8.2f
                TrafficType.PICKUP -> 14.2f
                TrafficType.SEDAN -> 16.0f
            }
            traffic.add(
                TrafficVehicle(
                    id = i,
                    type = type,
                    x = roadCenterX(z) + laneOffset,
                    z = z,
                    speedMs = baseSpeed + (i % 3) * 1.4f,
                    laneDir = laneDir,
                    colorHex = colors[i % colors.size]
                )
            )
        }
    }

    fun toggleMount() {
        if (mounted) {
            if (speedMs > 4.5f) {
                pushNotification("Frena antes de bajar de la moto")
                return
            }
            mounted = false
            riderX = bikeX + cos(bikeHeadingRad) * 1.55f
            riderZ = bikeZ - sin(bikeHeadingRad) * 1.55f
            riderHeadingRad = bikeHeadingRad
            speedMs = 0f
            leanRad = 0f
            pushNotification("Modo a pie · Explora ${department?.capital ?: "Guatemala"}")
        } else {
            val dx = riderX - bikeX
            val dz = riderZ - bikeZ
            if (sqrt(dx * dx + dz * dz) < 8.5f) {
                mounted = true
                pushNotification("En la motocicleta")
            } else {
                // Allow quick teleport mount if walked far
                mounted = true
                pushNotification("Regresaste a tu motocicleta")
            }
        }
    }

    fun shiftUp() {
        if (!manualGear) manualGear = true
        if (gear < 6) {
            gear++
            suspensionVel -= 0.14f
        }
    }

    fun shiftDown() {
        if (!manualGear) manualGear = true
        if (gear > 0) {
            gear--
            suspensionVel += 0.12f
        }
    }

    fun refuelAtStation(): Boolean {
        fuelPct = 100f
        pushNotification("Tanque lleno · Gasolinera GT")
        return true
    }

    fun repairAtWorkshop(): Boolean {
        conditionPct = 100f
        pushNotification("Moto reparada al 100%")
        return true
    }

    fun pushNotification(text: String) {
        notificationText = text
        notificationTimer = 3.2f
        notificationSeq++
    }

    fun step(
        dtRaw: Float,
        inputs: ControlInputs,
        bike: BikeSpec,
        bikeState: UserBikeState
    ): SimulationHudState {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        signalBlinkPhase += dt * 4.5f

        if (autoCycleDayNight) {
            timeOfDayHours = (timeOfDayHours + dt * 0.22f) % 24f
        }

        if (notificationTimer > 0f) {
            notificationTimer -= dt
            if (notificationTimer <= 0f) notificationText = null
        }

        // Upgrades multipliers
        val engineMult = 1f + (bikeState.engineLvl - 1) * 0.08f +
            ExhaustStyle.entries.firstOrNull { it.name == bikeState.exhaustStyle }?.powerBonus.orZero()
        val brakeMult = 1f + (bikeState.brakesLvl - 1) * 0.09f
        val tireMult = 1f + (bikeState.tiresLvl - 1) * 0.06f
        val suspMult = 1f + (bikeState.suspensionLvl - 1) * 0.08f
        val condFactor = 0.72f + (conditionPct / 100f) * 0.28f

        val topSpeedMs = (bike.topSpeedKmh / 3.6f) * engineMult * condFactor
        val baseSurface = department?.surface ?: RoadSurface.ASPHALT
        val currentRoadCenter = roadCenterX(bikeZ)
        val distFromCenter = abs(bikeX - currentRoadCenter)
        val activeSurface = if (distFromCenter <= 7.8f) baseSurface else RoadSurface.VOLCANIC_GRAVEL
        val surfaceGrip = (activeSurface.grip + if (activeSurface != RoadSurface.ASPHALT) bike.offroadGripBonus else 0f)
            .coerceIn(0.55f, 1.15f)
        val totalGrip = (surfaceGrip * weather.gripFactor * tireMult).coerceIn(0.50f, 1.25f)

        if (mounted) {
            val steerInput = (if (inputs.steerLeft) -1f else 0f) + (if (inputs.steerRight) 1f else 0f)
            val gearRatioFactor = when (gear) {
                0 -> 0f
                1 -> 0.28f
                2 -> 0.45f
                3 -> 0.62f
                4 -> 0.78f
                5 -> 0.91f
                else -> 1.0f
            }
            val gearMaxMs = topSpeedMs * gearRatioFactor.coerceAtLeast(0.01f)
            val hasFuel = fuelPct > 0.2f

            var accel = 0f
            if (inputs.throttle && hasFuel && gear > 0) {
                val torqueCurve = (1.18f - (speedMs / gearMaxMs).coerceIn(0f, 1f) * 0.52f)
                accel = 13.8f * bike.accelPower * engineMult * condFactor * torqueCurve * totalGrip
                fuelPct = (fuelPct - dt * (0.28f + speedMs * 0.012f)).coerceAtLeast(0f)
                // Squat rear suspension under acceleration
                suspensionVel += 0.24f * dt
            }
            if (inputs.brake) {
                accel = if (speedMs > 0.4f) {
                    -22.5f * bike.brakingPower * brakeMult * totalGrip
                } else {
                    -3.5f // reverse crawl when stopped
                }
                // Dive front suspension under braking
                suspensionVel -= 0.42f * dt
            }

            // Rolling & aerodynamic drag
            val drag = speedMs * abs(speedMs) * 0.0085f + speedMs * 0.14f
            speedMs += (accel - drag) * dt
            if (!inputs.brake && speedMs < 0f) speedMs = 0f
            speedMs = speedMs.coerceIn(-4.2f, gearMaxMs * 1.06f)

            // Automatic transmission logic
            val speedRatio = (speedMs / topSpeedMs).coerceIn(0f, 1.05f)
            if (!manualGear) {
                gear = when {
                    speedRatio < 0.19f -> 1
                    speedRatio < 0.36f -> 2
                    speedRatio < 0.53f -> 3
                    speedRatio < 0.71f -> 4
                    speedRatio < 0.87f -> 5
                    else -> 6
                }
            }

            // RPM computation
            val minRpm = 1250f
            val targetRpm = if (gear == 0) {
                if (inputs.throttle) bike.maxRpm * 0.85f else minRpm
            } else {
                val gMax = (topSpeedMs * gearRatioFactor).coerceAtLeast(4f)
                minRpm + (abs(speedMs) / gMax).coerceIn(0f, 1.04f) * (bike.maxRpm - minRpm)
            }
            rpm += (targetRpm - rpm) * (dt * 8.5f).coerceIn(0f, 1f)

            // Lean banking & steering
            val speedTurnFactor = (abs(speedMs) / 14f).coerceIn(0.18f, 1.0f)
            val turnRate = if (speedMs >= 0f) -steerInput else steerInput
            bikeHeadingRad += turnRate * (1.28f * bike.handlingLean * totalGrip) * speedTurnFactor * dt
            val targetLean = steerInput * (0.58f * (abs(speedMs) / 18f).coerceIn(0.12f, 1.0f)) * bike.handlingLean
            leanRad += (targetLean - leanRad) * (dt * 7.5f).coerceIn(0f, 1f)
            steerVisualRad += (steerInput * 0.28f - steerVisualRad) * (dt * 9f).coerceIn(0f, 1f)

            // Move motorcycle forward along heading (0 = -Z)
            val dx = sin(bikeHeadingRad) * speedMs * dt
            val dz = -cos(bikeHeadingRad) * speedMs * dt
            bikeX += dx
            bikeZ += dz
            wheelAngleRad += (speedMs / 0.34f) * dt

            // Keep loosely inside playable corridor around road
            val newRoadCenter = roadCenterX(bikeZ)
            val maxCorridor = 42f
            if (bikeX < newRoadCenter - maxCorridor) {
                bikeX = newRoadCenter - maxCorridor
                speedMs *= 0.92f
            } else if (bikeX > newRoadCenter + maxCorridor) {
                bikeX = newRoadCenter + maxCorridor
                speedMs *= 0.92f
            }

            // Soft road bumps for off-asphalt / cobblestone suspension realism
            if (activeSurface != RoadSurface.ASPHALT && abs(speedMs) > 2f) {
                val bump = sin(bikeZ * 3.1f) * 0.045f * (1f / suspMult)
                suspensionVel += bump * (abs(speedMs) * 0.12f)
            }

            val stepDist = sqrt(dx * dx + dz * dz)
            distanceM += stepDist
            bikeY = roadElevationY(bikeZ)

            // Keep rider snapped beside motorcycle
            riderX = bikeX + cos(bikeHeadingRad) * 1.4f
            riderZ = bikeZ - sin(bikeHeadingRad) * 1.4f
            riderHeadingRad = bikeHeadingRad
        } else {
            // Free-walk mode!
            val moveDir = (if (inputs.walkForward || inputs.throttle) 1f else 0f) +
                (if (inputs.walkBackward || inputs.brake) -1f else 0f)
            val turnDir = (if (inputs.steerLeft) -1f else 0f) + (if (inputs.steerRight) 1f else 0f)
            riderHeadingRad -= turnDir * 2.1f * dt
            val walkSpeed = 5.4f
            riderX += sin(riderHeadingRad) * moveDir * walkSpeed * dt
            riderZ -= cos(riderHeadingRad) * moveDir * walkSpeed * dt
            if (abs(moveDir) > 0.1f) {
                walkCyclePhase += dt * 9.5f
            } else {
                walkCyclePhase *= 0.9f
            }
            speedMs *= 0.85f
            rpm += (1200f - rpm) * dt * 4f
        }

        // Spring-damper suspension integration
        val k = 28f * suspMult
        val c = 7.5f
        val accSusp = -k * suspensionOffset - c * suspensionVel
        suspensionVel += accSusp * dt
        suspensionOffset = (suspensionOffset + suspensionVel * dt).coerceIn(-bike.suspensionTravel, bike.suspensionTravel)

        // Update local traffic & check gentle collisions
        updateTraffic(dt, bikeZ)

        // Check nearby fuel station or workshop
        val nearService = when {
            gasStationsZ.any { abs(bikeZ - it) < 22f } -> "GASOLINERA"
            workshopsZ.any { abs(bikeZ - it) < 22f } -> "TALLER"
            else -> null
        }

        val speedKmh = abs(speedMs) * 3.6f
        if (speedKmh > maxSpeedRecordKmh) maxSpeedRecordKmh = speedKmh

        // Mission & checkpoint progression
        if (!missionCompleted && (activeMission != null || gameMode == GameMode.RACE || gameMode == GameMode.SPEED_CHALLENGE)) {
            missionElapsedSec += dt
            if (checkpointPositionsZ.isNotEmpty() && checkpointsPassed < checkpointPositionsZ.size) {
                val targetZ = checkpointPositionsZ[checkpointsPassed]
                if (bikeZ <= targetZ) {
                    checkpointsPassed++
                    if (gameMode == GameMode.SPEED_CHALLENGE || activeMission?.mode == GameMode.SPEED_CHALLENGE) {
                        speedTrapBestKmh = maxOf(speedTrapBestKmh, speedKmh)
                        speedTrapTriggered = true
                        val target = activeMission?.targetSpeedKmh ?: 160f
                        if (speedKmh >= target) {
                            missionCompleted = true
                            pushNotification("¡Récord! ${speedKmh.toInt()} km/h")
                        } else {
                            pushNotification("Radar: ${speedKmh.toInt()} km/h (meta ${target.toInt()})")
                        }
                    } else if (checkpointsPassed >= checkpointPositionsZ.size) {
                        missionCompleted = true
                        pushNotification("¡Completado en ${missionElapsedSec.toInt()} s!")
                    } else {
                        pushNotification("Punto ${checkpointsPassed}/${checkpointPositionsZ.size}")
                    }
                }
            }
        }

        val nextMissionDist = if (checkpointsPassed < checkpointPositionsZ.size) {
            abs(bikeZ - checkpointPositionsZ[checkpointsPassed])
        } else 0f

        return SimulationHudState(
            speedKmh = speedKmh,
            maxSpeedRecordKmh = maxSpeedRecordKmh,
            rpm = rpm,
            maxRpm = bike.maxRpm,
            gear = gear,
            manualGear = manualGear,
            leanDeg = Math.toDegrees(leanRad.toDouble()).toFloat(),
            suspensionOffset = suspensionOffset,
            posX = if (mounted) bikeX else riderX,
            posY = bikeY,
            posZ = if (mounted) bikeZ else riderZ,
            headingDeg = Math.toDegrees((if (mounted) bikeHeadingRad else riderHeadingRad).toDouble()).toFloat(),
            distanceTraveledKm = distanceM / 1000f,
            fuelPct = fuelPct,
            conditionPct = conditionPct,
            mounted = mounted,
            headlightsOn = headlightsOn,
            leftSignalOn = leftSignalOn,
            rightSignalOn = rightSignalOn,
            hazardOn = hazardOn,
            braking = inputs.brake && mounted,
            nearServiceType = nearService,
            activeZoneName = department?.capital ?: "Antigua Guatemala",
            roadSurface = activeSurface,
            missionElapsedSec = missionElapsedSec,
            checkpointsPassed = checkpointsPassed,
            checkpointsTotal = checkpointPositionsZ.size,
            missionDistanceM = nextMissionDist,
            speedTrapBestKmh = speedTrapBestKmh,
            speedTrapTriggered = speedTrapTriggered,
            missionCompletedFlag = missionCompleted,
            lastNotification = notificationText,
            notificationSeq = notificationSeq
        )
    }

    private fun updateTraffic(dt: Float, playerZ: Float) {
        for (v in traffic) {
            v.z -= v.speedMs * v.laneDir * dt
            val laneOffset = if (v.laneDir > 0f) 3.4f else -3.4f
            v.x = roadCenterX(v.z) + laneOffset

            // Recycle far traffic relative to player to maintain seamless endless world
            if (v.z > playerZ + 120f) {
                v.z = playerZ - 380f - (v.id % 5) * 28f
            } else if (v.z < playerZ - 480f) {
                v.z = playerZ + 70f + (v.id % 4) * 22f
            }

            // Soft collision response with mounted bike
            if (mounted) {
                val halfLen = when (v.type) {
                    TrafficType.CHICKEN_BUS -> 4.6f
                    TrafficType.TRUCK -> 4.1f
                    TrafficType.PICKUP -> 2.7f
                    TrafficType.SEDAN -> 2.3f
                    TrafficType.MOTOTAXI -> 1.5f
                }
                val halfW = when (v.type) {
                    TrafficType.CHICKEN_BUS, TrafficType.TRUCK -> 1.35f
                    TrafficType.MOTOTAXI -> 0.85f
                    else -> 1.15f
                }
                val dx = bikeX - v.x
                val dz = bikeZ - v.z
                if (abs(dx) < halfW + 0.6f && abs(dz) < halfLen + 0.9f) {
                    bikeX += if (dx >= 0f) 1.4f else -1.4f
                    if (speedMs > 8f) {
                        conditionPct = (conditionPct - 4.5f).coerceAtLeast(10f)
                        pushNotification("¡Cuidado con el tráfico!")
                    }
                    speedMs *= 0.55f
                    suspensionVel -= 0.8f
                }
            }
        }
    }

    private fun Float?.orZero(): Float = this ?: 0f
}
