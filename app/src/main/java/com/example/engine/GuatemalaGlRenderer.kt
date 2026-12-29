package com.example.engine

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.BikeCatalog
import com.example.data.BikeSpec
import com.example.data.CameraMode
import com.example.data.Department
import com.example.data.LodQuality
import com.example.data.RoomRider
import com.example.data.SimulationHudState
import com.example.data.UserBikeState
import com.example.data.WeatherType
import com.example.data.safeExhaustStyle
import com.example.data.safeLodQuality
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-FPS OpenGL ES 2.0 3D engine rendering Guatemala's volcanoes, Maya temples,
 * colonial arches, city skylines, lakes, highways, traffic, weather, day-night cycle,
 * customized motorcycles, rider, and online multiplayer riders.
 */
class GuatemalaGlRenderer(
    private val garageMode: Boolean = false,
    val physics: BikePhysicsEngine = BikePhysicsEngine(),
    private val audio: EngineAudioSynth? = null,
    private val onHudUpdate: ((SimulationHudState) -> Unit)? = null
) : GLSurfaceView.Renderer {

    @Volatile var inputs: ControlInputs = ControlInputs()
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    @Volatile var activeBike: BikeSpec = BikeCatalog.bikes.first()
    @Volatile var activeBikeState: UserBikeState = UserBikeState(bikeId = activeBike.id)
    @Volatile var activeOutfitId: String = "cuero_pro"
    @Volatile var lodQuality: LodQuality = LodQuality.MEDIUM
    @Volatile var remoteRiders: List<RoomRider> = emptyList()
    @Volatile var garageYawDeg: Float = 36f
    @Volatile var garagePitchDeg: Float = 16f
    @Volatile var garageZoom: Float = 4.6f
    @Volatile var showLavaGlow: Boolean = true

    private var program = 0
    private var aPos = 0
    private var aNormal = 0
    private var aColor = 0
    private var uMvp = 0
    private var uModel = 0
    private var uLightDir = 0
    private var uLightColor = 0
    private var uAmbientColor = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uEmissive = 0

    // Matrices (pre-allocated to avoid GC churn per frame)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Reusable static meshes
    private lateinit var unitCube: GlMesh
    private lateinit var tireMesh: GlMesh
    private lateinit var tikalMesh: GlMesh
    private lateinit var colonialArchMesh: GlMesh
    private lateinit var torreMesh: GlMesh
    private lateinit var pineMesh: GlMesh
    private lateinit var palmMesh: GlMesh
    private lateinit var gasStationMesh: GlMesh
    private lateinit var workshopMesh: GlMesh
    private lateinit var houseYellow: GlMesh
    private lateinit var houseCoral: GlMesh
    private lateinit var houseWhite: GlMesh
    private lateinit var skyscraperDark: GlMesh
    private lateinit var skyscraperGlass: GlMesh
    private lateinit var turntableMesh: GlMesh
    private val trafficMeshes = mutableMapOf<Int, GlMesh>()

    // Dynamic customizable bike meshes (rebuilt only when paint/category/exhaust changes)
    private var cachedBikeKey = ""
    private var bikeBodyMesh: GlMesh? = null
    private var bikeRimMesh: GlMesh? = null

    // Procedural terrain/road strip rebuilt when department changes
    private var cachedDeptId = ""
    private var roadChunkMesh: GlMesh? = null
    private var terrainChunkMesh: GlMesh? = null
    private val volcanoMeshes = mutableListOf<Pair<com.example.data.VolcanoLandmark, GlMesh>>()

    // Timing & FPS
    private var lastFrameNs = 0L
    private var hudAccumSec = 0f
    private var fpsAccumSec = 0f
    private var fpsFrames = 0
    private var currentFps = 60
    private var simTime = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        program = buildShaderProgram()
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(program, "uLightColor")
        uAmbientColor = GLES20.glGetUniformLocation(program, "uAmbientColor")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")

        unitCube = GuatemalanMeshFactory.buildUnitCube(0xFFFFFFFF.toInt())
        tireMesh = GuatemalanMeshFactory.buildWheelTire(0.34f, 0.22f)
        tikalMesh = GuatemalanMeshFactory.buildTikalPyramid()
        colonialArchMesh = GuatemalanMeshFactory.buildColonialArch()
        torreMesh = GuatemalanMeshFactory.buildTorreReformador()
        pineMesh = GuatemalanMeshFactory.buildPineTree()
        palmMesh = GuatemalanMeshFactory.buildPalmTree()
        gasStationMesh = GuatemalanMeshFactory.buildGasStation()
        workshopMesh = GuatemalanMeshFactory.buildWorkshop()
        houseYellow = GuatemalanMeshFactory.buildColonialHouse(0xFFE8B458.toInt())
        houseCoral = GuatemalanMeshFactory.buildColonialHouse(0xFFD96D5A.toInt())
        houseWhite = GuatemalanMeshFactory.buildColonialHouse(0xFFE8EEF2.toInt())
        skyscraperDark = GuatemalanMeshFactory.buildSkyscraper(44f, 0xFF283B4A.toInt())
        skyscraperGlass = GuatemalanMeshFactory.buildSkyscraper(60f, 0xFF34566D.toInt())
        turntableMesh = GuatemalanMeshFactory.buildTurntableMesh()

        trafficMeshes.clear()
        val colors = listOf(0xFFE59E22.toInt(), 0xFFDC2626.toInt(), 0xFF0EA5E9.toInt(), 0xFF10B981.toInt(), 0xFFE2E8F0.toInt())
        TrafficType.entries.forEachIndexed { idx, type ->
            trafficMeshes[idx] = GuatemalanMeshFactory.buildTrafficMesh(type, colors[idx % colors.size])
        }
        cachedBikeKey = ""
        cachedDeptId = ""
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, if (garageMode) 42f else 58f, aspect, 0.25f, 920f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        simTime += dt

        fpsFrames++
        fpsAccumSec += dt
        if (fpsAccumSec >= 0.5f) {
            currentFps = (fpsFrames / fpsAccumSec).toInt().coerceIn(1, 120)
            fpsFrames = 0
            fpsAccumSec = 0f
        }

        rebuildBikeIfNeeded()

        if (garageMode) {
            drawGarageScene()
            return
        }

        val dept = physics.department ?: return
        if (cachedDeptId != dept.id) {
            rebuildWorldForDepartment(dept)
            cachedDeptId = dept.id
        }

        val hud = physics.step(dt, inputs, activeBike, activeBikeState)
        audio?.updateTelemetry(
            basePitchHz = activeBike.soundPitchHz,
            cylinders = activeBike.cylinderCount,
            rpmRatio = hud.rpm / activeBike.maxRpm,
            throttleActive = inputs.throttle && hud.mounted,
            mounted = hud.mounted
        )

        hudAccumSec += dt
        if (hudAccumSec >= 0.065f) {
            hudAccumSec = 0f
            val chunks = when (lodQuality) {
                LodQuality.LOW -> 5
                LodQuality.MEDIUM -> 9
                LodQuality.HIGH -> 13
            }
            onHudUpdate?.invoke(hud.copy(fps = currentFps, activeChunks = chunks))
        }

        drawWorldScene(dept, hud)
    }

    private fun rebuildBikeIfNeeded() {
        val key = "${activeBike.id}|${activeBikeState.paintHex}|${activeBikeState.wheelHex}|${activeBikeState.exhaustStyle}"
        if (key == cachedBikeKey) return
        cachedBikeKey = key
        val paint = safeParseColor(activeBikeState.paintHex, 0xFF1CD9C8.toInt())
        val wheel = safeParseColor(activeBikeState.wheelHex, 0xFFD1DCE3.toInt())
        val exhaust = when (safeExhaustStyle(activeBikeState.exhaustStyle)) {
            com.example.data.ExhaustStyle.STOCK -> 0xFF94A3B8.toInt()
            com.example.data.ExhaustStyle.SPORT -> 0xFF334155.toInt()
            com.example.data.ExhaustStyle.TITANIUM -> 0xFF60A5FA.toInt()
        }
        bikeBodyMesh = GuatemalanMeshFactory.buildBikeBodyMesh(activeBike.category, paint, exhaust)
        bikeRimMesh = GuatemalanMeshFactory.buildWheelRim(0.34f, 0.22f, wheel)
    }

    private fun rebuildWorldForDepartment(dept: Department) {
        val roadBuilder = MeshBuilder(16000)
        val terrainBuilder = MeshBuilder(24000)
        val roadColor = when (dept.surface) {
            com.example.data.RoadSurface.COBBLESTONE -> 0xFF565E66.toInt()
            com.example.data.RoadSurface.VOLCANIC_GRAVEL -> 0xFF5A4E45.toInt()
            com.example.data.RoadSurface.JUNGLE_DIRT -> 0xFF614E3A.toInt()
            else -> 0xFF232A30.toInt()
        }
        val groundColorL = when (dept.biome) {
            com.example.data.GuatemalaBiome.MAYA_JUNGLE, com.example.data.GuatemalaBiome.CLOUD_FOREST -> 0xFF1D4D33.toInt()
            com.example.data.GuatemalaBiome.DRY_VALLEY -> 0xFF666B3A.toInt()
            com.example.data.GuatemalaBiome.PACIFIC_COAST -> 0xFF325E3B.toInt()
            else -> 0xFF2A5438.toInt()
        }
        val groundColorR = when {
            dept.hasLake -> 0xFF154E70.toInt()
            dept.hasBeach -> 0xFF9E8A6A.toInt()
            else -> 0xFF234931.toInt()
        }
        val rr = Color.red(roadColor) / 255f; val rg = Color.green(roadColor) / 255f; val rb = Color.blue(roadColor) / 255f
        val glr = Color.red(groundColorL) / 255f; val glg = Color.green(groundColorL) / 255f; val glb = Color.blue(groundColorL) / 255f
        val grr = Color.red(groundColorR) / 255f; val grg = Color.green(groundColorR) / 255f; val grb = Color.blue(groundColorR) / 255f

        val segLen = 14f
        val startZ = 220f
        val endZ = -1900f
        var z = startZ
        var idx = 0
        while (z > endZ) {
            val z2 = z - segLen
            val cx1 = physics.roadCenterX(z); val y1 = physics.roadElevationY(z)
            val cx2 = physics.roadCenterX(z2); val y2 = physics.roadElevationY(z2)
            // Main 2-lane road
            roadBuilder.quad(cx1 - 7.8f, y1, z, cx1 + 7.8f, y1, z, cx2 + 7.8f, y2, z2, cx2 - 7.8f, y2, z2, rr, rg, rb)
            // Shoulder edges (white)
            roadBuilder.quad(cx1 - 7.5f, y1 + 0.03f, z, cx1 - 7.1f, y1 + 0.03f, z, cx2 - 7.1f, y2 + 0.03f, z2, cx2 - 7.5f, y2 + 0.03f, z2, 0.85f, 0.88f, 0.90f)
            roadBuilder.quad(cx1 + 7.1f, y1 + 0.03f, z, cx1 + 7.5f, y1 + 0.03f, z, cx2 + 7.5f, y2 + 0.03f, z2, cx2 + 7.1f, y2 + 0.03f, z2, 0.85f, 0.88f, 0.90f)
            // Dashed yellow center line
            if (idx % 2 == 0) {
                roadBuilder.quad(cx1 - 0.16f, y1 + 0.04f, z, cx1 + 0.16f, y1 + 0.04f, z, cx2 + 0.16f, y2 + 0.04f, z2, cx2 - 0.16f, y2 + 0.04f, z2, 0.96f, 0.78f, 0.18f)
            }

            // Rolling terrain wings (LOD-friendly quads)
            val hL1 = y1 + (sin(z * 0.015f) * 9f + 16f)
            val hL2 = y2 + (sin(z2 * 0.015f) * 9f + 16f)
            terrainBuilder.quad(cx1 - 140f, hL1, z, cx1 - 7.8f, y1 - 0.1f, z, cx2 - 7.8f, y2 - 0.1f, z2, cx2 - 140f, hL2, z2, glr, glg, glb)
            terrainBuilder.quad(cx1 - 360f, hL1 + 26f, z, cx1 - 140f, hL1, z, cx2 - 140f, hL2, z2, cx2 - 360f, hL2 + 26f, z2, glr * 0.82f, glg * 0.82f, glb * 0.82f)

            val hR1 = if (dept.hasLake) y1 - 2.6f else y1 + (cos(z * 0.014f) * 7f + 12f)
            val hR2 = if (dept.hasLake) y2 - 2.6f else y2 + (cos(z2 * 0.014f) * 7f + 12f)
            terrainBuilder.quad(cx1 + 7.8f, y1 - 0.1f, z, cx1 + 140f, hR1, z, cx2 + 140f, hR2, z2, cx2 + 7.8f, y2 - 0.1f, z2, grr, grg, grb)
            terrainBuilder.quad(cx1 + 140f, hR1, z, cx1 + 360f, if (dept.hasLake) hR1 else hR1 + 24f, z, cx2 + 360f, if (dept.hasLake) hR2 else hR2 + 24f, z2, cx2 + 140f, hR2, z2, grr * 0.82f, grg * 0.82f, grb * 0.82f)

            z = z2
            idx++
        }
        roadChunkMesh = roadBuilder.build()
        terrainChunkMesh = terrainBuilder.build()

        volcanoMeshes.clear()
        dept.volcanoes.forEach { v ->
            val vb = MeshBuilder(2400)
            val baseCol = if (v.activeLava) 0xFF2C2629.toInt() else 0xFF234232.toInt()
            val peakCol = if (v.activeLava) 0xFF523835.toInt() else 0xFF47575A.toInt()
            vb.volcanoCone(0f, -6f, 0f, v.radius, v.radius * 0.12f, v.height, 14, baseCol, peakCol, 0.11f)
            volcanoMeshes.add(v to vb.build())
        }
    }

    private fun drawGarageScene() {
        GLES20.glClearColor(0.04f, 0.07f, 0.10f, 1.0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        val radYaw = Math.toRadians(garageYawDeg.toDouble())
        val radPitch = Math.toRadians(garagePitchDeg.toDouble().coerceIn(5.0, 52.0))
        val camX = (cos(radPitch) * sin(radYaw) * garageZoom).toFloat()
        val camY = (sin(radPitch) * garageZoom).toFloat() + 0.9f
        val camZ = (cos(radPitch) * cos(radYaw) * garageZoom).toFloat()

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0.82f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUniform3f(uLightDir, 0.45f, 0.85f, 0.4f)
        GLES20.glUniform3f(uLightColor, 1.0f, 0.94f, 0.84f)
        GLES20.glUniform3f(uAmbientColor, 0.28f, 0.34f, 0.42f)
        GLES20.glUniform3f(uFogColor, 0.04f, 0.07f, 0.10f)
        GLES20.glUniform1f(uFogDensity, 0.015f)

        // Moody studio floor
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, -0.32f, 0f)
        Matrix.scaleM(modelMatrix, 0, 26f, 0.18f, 26f)
        drawMesh(unitCube, 0xFF0E1820.toInt(), 0f)

        // Turntable pedestal & glowing rim ring
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(turntableMesh, -1, 0f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, -0.02f, 0f)
        Matrix.scaleM(modelMatrix, 0, 5.2f, 0.04f, 5.2f)
        drawMesh(unitCube, 0xFF0A141A.toInt(), 0f)

        // Ambient LED cyan & amber strips on back studio wall
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 3.2f, -6.4f)
        Matrix.scaleM(modelMatrix, 0, 9.0f, 0.09f, 0.1f)
        drawMesh(unitCube, 0xFF1CD9C8.toInt(), 1.0f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 1.6f, -6.5f)
        Matrix.scaleM(modelMatrix, 0, 14f, 4.4f, 0.2f)
        drawMesh(unitCube, 0xFF121E26.toInt(), 0f)

        // Draw customized motorcycle centered on turntable
        drawMotorcycleAndRider(
            x = 0f, y = 0f, z = 0f,
            headingRad = 0.2f,
            leanRad = 0f,
            steerRad = 0.12f,
            wheelSpin = simTime * 0.45f,
            suspOffset = sin(simTime * 1.4f) * 0.015f,
            headlights = true,
            braking = false,
            leftSig = false,
            rightSig = false,
            drawRider = false
        )
    }

    private fun drawWorldScene(dept: Department, hud: SimulationHudState) {
        val sky = computeAtmosphere(physics.timeOfDayHours, physics.weather)
        val lightningFlash = if (physics.weather == WeatherType.STORM && (sin(simTime * 2.1f) * sin(simTime * 13.7f)) > 0.94f) 0.45f else 0f
        val bgR = (sky.fogR + lightningFlash).coerceAtMost(1f)
        val bgG = (sky.fogG + lightningFlash).coerceAtMost(1f)
        val bgB = (sky.fogB + lightningFlash).coerceAtMost(1f)

        GLES20.glClearColor(bgR, bgG, bgB, 1.0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        val targetX = if (physics.mounted) physics.bikeX else physics.riderX
        val targetY = physics.bikeY
        val targetZ = if (physics.mounted) physics.bikeZ else physics.riderZ
        val hRad = if (physics.mounted) physics.bikeHeadingRad else physics.riderHeadingRad

        // Camera placement
        val camX: Float; val camY: Float; val camZ: Float
        val lookX: Float; val lookY: Float; val lookZ: Float
        when {
            !physics.mounted -> {
                camX = targetX - sin(hRad) * 6.5f
                camY = targetY + 3.2f
                camZ = targetZ + cos(hRad) * 6.5f
                lookX = targetX + sin(hRad) * 6f
                lookY = targetY + 1.5f
                lookZ = targetZ - cos(hRad) * 6f
            }
            cameraMode == CameraMode.COCKPIT -> {
                camX = targetX + sin(hRad) * 0.25f
                camY = targetY + 1.48f + physics.suspensionOffset * 0.5f
                camZ = targetZ - cos(hRad) * 0.25f
                lookX = targetX + sin(hRad) * 30f
                lookY = targetY + 1.2f
                lookZ = targetZ - cos(hRad) * 30f
            }
            cameraMode == CameraMode.ORBIT -> {
                val oAngle = simTime * 0.45f
                camX = targetX + sin(oAngle) * 8.5f
                camY = targetY + 3.8f
                camZ = targetZ + cos(oAngle) * 8.5f
                lookX = targetX; lookY = targetY + 1.1f; lookZ = targetZ
            }
            else -> {
                val dist = 6.2f + (hud.speedKmh / 240f) * 1.8f
                camX = targetX - sin(hRad) * dist
                camY = targetY + 2.85f
                camZ = targetZ + cos(hRad) * dist
                lookX = targetX + sin(hRad) * 14f
                lookY = targetY + 1.15f
                lookZ = targetZ - cos(hRad) * 14f
            }
        }
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUniform3f(uLightDir, sky.sunDirX, sky.sunDirY, sky.sunDirZ)
        GLES20.glUniform3f(uLightColor, sky.sunR + lightningFlash, sky.sunG + lightningFlash, sky.sunB + lightningFlash)
        GLES20.glUniform3f(uAmbientColor, sky.ambR, sky.ambG, sky.ambB)
        GLES20.glUniform3f(uFogColor, bgR, bgG, bgB)
        GLES20.glUniform1f(uFogDensity, physics.weather.fogDensity)

        // Draw static road and terrain
        Matrix.setIdentityM(modelMatrix, 0)
        roadChunkMesh?.let { drawMesh(it, -1, 0f) }
        terrainChunkMesh?.let { drawMesh(it, -1, 0f) }

        // Draw anchored background volcanoes following player smoothly along Z so they always dominate Guatemala's skyline!
        val vAnchorZ = targetZ
        for ((volc, mesh) in volcanoMeshes) {
            val vx = physics.roadCenterX(vAnchorZ + volc.offsetZ) + volc.offsetX
            val vz = vAnchorZ + volc.offsetZ
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, vx, targetY - 6f, vz)
            drawMesh(mesh, -1, 0f)
            if (volc.activeLava && showLavaGlow) {
                val pulse = 0.85f + sin(simTime * 5.2f) * 0.25f
                // Glowing lava crater
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, vx, targetY + volc.height - 9.5f, vz)
                Matrix.scaleM(modelMatrix, 0, volc.radius * 0.16f * pulse, 5.5f, volc.radius * 0.16f * pulse)
                drawMesh(unitCube, 0xFFFF5511.toInt(), 1.0f)
                // Rising glowing ash plume particles
                for (p in 0 until 4) {
                    val py = ((simTime * 10f + p * 14f) % 56f)
                    val px = vx + sin(simTime * 0.8f + p * 1.4f) * (py * 0.26f)
                    val s = 6f + py * 0.22f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, px, targetY + volc.height + py - 4f, vz)
                    Matrix.scaleM(modelMatrix, 0, s, s * 0.7f, s)
                    val col = if (p == 0 && py < 22f) 0xFFFF7A2F.toInt() else 0xFF3F3D42.toInt()
                    drawMesh(unitCube, col, if (p == 0 && py < 22f) 0.75f else 0.05f)
                }
            }
        }

        // Draw zone landmarks within LOD drawDistance
        val drawDist = lodQuality.drawDistance

        // Tikal Maya Temple (Petén & Chimaltenango)
        if (dept.hasMayaTemple) {
            listOf(-180f, -620f, -1100f).forEachIndexed { i, tz ->
                if (abs(tz - targetZ) < drawDist) {
                    val side = if (i % 2 == 0) 58f else -62f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, physics.roadCenterX(tz) + side, physics.roadElevationY(tz) + 2f, tz)
                    Matrix.rotateM(modelMatrix, 0, if (i % 2 == 0) -35f else 35f, 0f, 1f, 0f)
                    drawMesh(tikalMesh, -1, 0f)
                }
            }
        }

        // Antigua Colonial Arch
        if (dept.hasColonialArch) {
            listOf(-95f, -490f, -920f).forEach { az ->
                if (abs(az - targetZ) < drawDist) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, physics.roadCenterX(az), physics.roadElevationY(az), az)
                    drawMesh(colonialArchMesh, -1, 0f)
                }
            }
        }

        // Guatemala City Torre del Reformador & skyscrapers
        if (dept.hasCitySkyline) {
            val torreZ = -190f
            if (abs(torreZ - targetZ) < drawDist) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, physics.roadCenterX(torreZ) + 42f, physics.roadElevationY(torreZ), torreZ)
                drawMesh(torreMesh, -1, 0f)
            }
            for (bz in -60 downTo -1400 step 95) {
                if (abs(bz - targetZ) < drawDist) {
                    val bx = physics.roadCenterX(bz.toFloat()) + (if ((bz / 95) % 2 == 0) -38f else 48f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, bx, physics.roadElevationY(bz.toFloat()), bz.toFloat())
                    drawMesh(if ((bz / 95) % 2 == 0) skyscraperDark else skyscraperGlass, -1, 0f)
                }
            }
        }

        // Roadside Gas Stations, Workshops, Traffic Lights & Department Towns
        for (gz in physics.gasStationsZ) {
            if (abs(gz - targetZ) < drawDist) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, physics.roadCenterX(gz) + 16.5f, physics.roadElevationY(gz), gz)
                drawMesh(gasStationMesh, -1, 0f)
            }
        }
        for (wz in physics.workshopsZ) {
            if (abs(wz - targetZ) < drawDist) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, physics.roadCenterX(wz) - 16.5f, physics.roadElevationY(wz), wz)
                Matrix.rotateM(modelMatrix, 0, 180f, 0f, 1f, 0f)
                drawMesh(workshopMesh, -1, 0f)
            }
        }
        val lampEmissive = if (physics.timeOfDayHours < 6.8f || physics.timeOfDayHours > 17.5f) 1.0f else 0.1f
        for (lz in physics.trafficLightsZ) {
            if (abs(lz - targetZ) < drawDist) {
                val lx = physics.roadCenterX(lz) + 8.8f
                val ly = physics.roadElevationY(lz)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, lx, ly + 4.2f, lz)
                Matrix.scaleM(modelMatrix, 0, 0.25f, 8.4f, 0.25f)
                drawMesh(unitCube, 0xFF334155.toInt(), 0f)
                val green = ((simTime.toInt() / 4) % 2 == 0)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, lx - 1.2f, ly + 7.2f, lz)
                Matrix.scaleM(modelMatrix, 0, 1.0f, 0.65f, 0.45f)
                drawMesh(unitCube, if (green) 0xFF22C55E.toInt() else 0xFFEF4444.toInt(), 1.0f)
            }
        }

        // Roadside trees & town houses (step scales with LOD!)
        val propStep = when (lodQuality) {
            LodQuality.LOW -> 52
            LodQuality.MEDIUM -> 36
            LodQuality.HIGH -> 26
        }
        val startPropZ = ((targetZ / propStep).toInt() * propStep) + 60
        val endPropZ = startPropZ - drawDist.toInt()
        val isTropical = dept.hasBeach || dept.hasMayaTemple
        var pz = startPropZ
        while (pz >= endPropZ) {
            val zf = pz.toFloat()
            val rx = physics.roadCenterX(zf)
            val ry = physics.roadElevationY(zf)
            val tree = if (isTropical) palmMesh else pineMesh
            // Left side tree
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, rx - 15f - ((abs(pz) * 7) % 18), ry + 0.5f, zf)
            drawMesh(tree, -1, 0f)
            // Right side house or tree (skip lake side!)
            if (!dept.hasLake && abs(pz) % (propStep * 3) == 0 && !dept.hasCitySkyline) {
                val house = when ((abs(pz) / propStep) % 3) {
                    0 -> houseYellow
                    1 -> houseCoral
                    else -> houseWhite
                }
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, rx + 20f, ry + 0.5f, zf)
                drawMesh(house, -1, 0f)
            } else if (!dept.hasLake) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, rx + 14f + ((abs(pz) * 11) % 16), ry + 0.5f, zf)
                drawMesh(tree, -1, 0f)
            }
            // Street lamp glowing at dusk/night
            if (lampEmissive > 0.5f && abs(pz) % (propStep * 2) == 0) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, rx - 8.4f, ry + 3.8f, zf)
                Matrix.scaleM(modelMatrix, 0, 0.22f, 7.6f, 0.22f)
                drawMesh(unitCube, 0xFF334155.toInt(), 0f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, rx - 7.3f, ry + 7.5f, zf)
                Matrix.scaleM(modelMatrix, 0, 1.4f, 0.35f, 0.5f)
                drawMesh(unitCube, 0xFFFFDDA0.toInt(), 1.0f)
            }
            pz -= propStep
        }

        // Draw active mission checkpoints (glowing turquoise portal gates)
        for (i in physics.checkpointsPassed until physics.checkpointPositionsZ.size) {
            val cpZ = physics.checkpointPositionsZ[i]
            if (abs(cpZ - targetZ) < drawDist) {
                val cx = physics.roadCenterX(cpZ)
                val cy = physics.roadElevationY(cpZ)
                val isNext = i == physics.checkpointsPassed
                val gateCol = if (isNext) 0xFF1CD9C8.toInt() else 0xFFFFB240.toInt()
                val pulse = 1f + sin(simTime * 6f) * 0.08f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, cx - 7.4f, cy + 4.5f, cpZ)
                Matrix.scaleM(modelMatrix, 0, 0.7f, 9f, 0.7f)
                drawMesh(unitCube, gateCol, 1.0f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, cx + 7.4f, cy + 4.5f, cpZ)
                Matrix.scaleM(modelMatrix, 0, 0.7f, 9f, 0.7f)
                drawMesh(unitCube, gateCol, 1.0f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, cx, cy + 9.0f * pulse, cpZ)
                Matrix.scaleM(modelMatrix, 0, 15.6f, 0.9f, 0.9f)
                drawMesh(unitCube, gateCol, 1.0f)
            }
        }

        // Draw local Guatemalan traffic vehicles
        for (v in physics.traffic) {
            if (abs(v.z - targetZ) < drawDist) {
                val mesh = trafficMeshes[v.type.ordinal] ?: continue
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, v.x, physics.roadElevationY(v.z), v.z)
                if (v.laneDir < 0f) Matrix.rotateM(modelMatrix, 0, 180f, 0f, 1f, 0f)
                drawMesh(mesh, -1, 0f)
            }
        }

        // Draw online multiplayer riders synced from Firestore!
        for (rider in remoteRiders) {
            val rx = rider.posX.toFloat()
            val rz = rider.posZ.toFloat()
            if (abs(rz - targetZ) < drawDist) {
                drawMotorcycleAndRider(
                    x = rx,
                    y = physics.roadElevationY(rz),
                    z = rz,
                    headingRad = Math.toRadians(rider.headingDeg).toFloat(),
                    leanRad = 0f,
                    steerRad = 0f,
                    wheelSpin = simTime * (rider.speedKmh.toFloat() / 10f),
                    suspOffset = 0f,
                    headlights = true,
                    braking = false,
                    leftSig = false,
                    rightSig = false,
                    drawRider = rider.mounted
                )
            }
        }

        // Draw player motorcycle & rider
        val blinkOn = sin(physics.signalBlinkPhase) > 0f
        drawMotorcycleAndRider(
            x = physics.bikeX,
            y = physics.bikeY,
            z = physics.bikeZ,
            headingRad = physics.bikeHeadingRad,
            leanRad = physics.leanRad,
            steerRad = physics.steerVisualRad,
            wheelSpin = physics.wheelAngleRad,
            suspOffset = physics.suspensionOffset,
            headlights = physics.headlightsOn,
            braking = hud.braking,
            leftSig = (physics.leftSignalOn || physics.hazardOn) && blinkOn,
            rightSig = (physics.rightSignalOn || physics.hazardOn) && blinkOn,
            drawRider = physics.mounted && cameraMode != CameraMode.COCKPIT
        )

        // When dismounted, draw articulated walking rider!
        if (!physics.mounted) {
            drawWalkingRider(physics.riderX, physics.roadElevationY(physics.riderZ), physics.riderZ, physics.riderHeadingRad, physics.walkCyclePhase)
        }

        // Dynamic Rain / Storm streaks in 3D space
        if (physics.weather == WeatherType.RAIN || physics.weather == WeatherType.STORM) {
            val dropCount = if (physics.weather == WeatherType.STORM) 70 else 40
            for (i in 0 until dropCount) {
                val dx = targetX + sin(i * 12.7f + simTime * 1.3f) * 18f
                val dz = targetZ - ((i * 3.9f + simTime * 14f) % 36f) + 6f
                val dy = targetY + 11f - ((simTime * 22f + i * 2.1f) % 12f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, dx, dy, dz)
                Matrix.scaleM(modelMatrix, 0, 0.04f, 0.95f, 0.04f)
                drawMesh(unitCube, 0xFFCBD5E1.toInt(), 0.55f)
            }
        }
    }

    private fun drawMotorcycleAndRider(
        x: Float, y: Float, z: Float,
        headingRad: Float, leanRad: Float, steerRad: Float,
        wheelSpin: Float, suspOffset: Float,
        headlights: Boolean, braking: Boolean,
        leftSig: Boolean, rightSig: Boolean,
        drawRider: Boolean
    ) {
        val base = FloatArray(16)
        Matrix.setIdentityM(base, 0)
        Matrix.translateM(base, 0, x, y, z)
        Matrix.rotateM(base, 0, -Math.toDegrees(headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.rotateM(base, 0, -Math.toDegrees(leanRad.toDouble()).toFloat(), 0f, 0f, 1f)

        // Wheels (grounded, spin with speed)
        listOf(-0.68f, 0.68f).forEachIndexed { idx, wz ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, 0.34f, wz)
            if (idx == 0) Matrix.rotateM(modelMatrix, 0, -Math.toDegrees(steerRad.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, -Math.toDegrees(wheelSpin.toDouble()).toFloat(), 1f, 0f, 0f)
            Matrix.multiplyMM(modelMatrix, 0, base, 0, modelMatrix, 0)
            drawMesh(tireMesh, -1, 0f)
            bikeRimMesh?.let { drawMesh(it, -1, 0f) }
        }

        // Sprung body (bounces with suspension!)
        val sprung = FloatArray(16)
        Matrix.setIdentityM(sprung, 0)
        Matrix.translateM(sprung, 0, 0f, suspOffset, 0f)
        Matrix.multiplyMM(sprung, 0, base, 0, sprung, 0)

        System.arraycopy(sprung, 0, modelMatrix, 0, 16)
        bikeBodyMesh?.let { drawMesh(it, -1, 0f) }

        // Headlight lens & soft ground cone
        val hlCol = if (headlights) 0xFFFFFBEB.toInt() else 0xFF64748B.toInt()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0.94f, -0.84f)
        Matrix.scaleM(modelMatrix, 0, 0.24f, 0.14f, 0.10f)
        Matrix.multiplyMM(modelMatrix, 0, sprung, 0, modelMatrix, 0)
        drawMesh(unitCube, hlCol, if (headlights) 1.0f else 0f)

        // Brake / Tail light
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0.92f, 0.96f)
        Matrix.scaleM(modelMatrix, 0, 0.28f, 0.10f, 0.08f)
        Matrix.multiplyMM(modelMatrix, 0, sprung, 0, modelMatrix, 0)
        drawMesh(unitCube, if (braking) 0xFFFF2222.toInt() else 0xFF991B1B.toInt(), if (braking) 1.0f else 0.4f)

        // Turn signals (direccionales)
        if (leftSig) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, -0.28f, 0.88f, 0.86f)
            Matrix.scaleM(modelMatrix, 0, 0.12f, 0.10f, 0.10f)
            Matrix.multiplyMM(modelMatrix, 0, sprung, 0, modelMatrix, 0)
            drawMesh(unitCube, 0xFFFFA500.toInt(), 1.0f)
        }
        if (rightSig) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0.28f, 0.88f, 0.86f)
            Matrix.scaleM(modelMatrix, 0, 0.12f, 0.10f, 0.10f)
            Matrix.multiplyMM(modelMatrix, 0, sprung, 0, modelMatrix, 0)
            drawMesh(unitCube, 0xFFFFA500.toInt(), 1.0f)
        }

        // Rider seated on motorcycle
        if (drawRider) {
            val outfit = BikeCatalog.outfitById(activeOutfitId)
            val jCol = safeParseColor(outfit.jacketHex, 0xFF1C2933.toInt())
            val hCol = safeParseColor(outfit.helmetHex, 0xFF1CD9C8.toInt())
            val pCol = safeParseColor(outfit.pantsHex, 0xFF0E161C.toInt())
            // Torso leaning forward
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, 1.24f, 0.12f)
            Matrix.rotateM(modelMatrix, 0, -24f, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.38f, 0.56f, 0.26f)
            Matrix.multiplyMM(modelMatrix, 0, sprung, 0, modelMatrix, 0)
            drawMesh(unitCube, jCol, 0f)
            // Helmet
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, 1.62f, -0.04f)
            Matrix.scaleM(modelMatrix, 0, 0.26f, 0.28f, 0.30f)
            Matrix.multiplyMM(modelMatrix, 0, sprung, 0, modelMatrix, 0)
            drawMesh(unitCube, hCol, 0f)
            // Legs
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, -0.22f, 0.72f, 0.08f)
            Matrix.scaleM(modelMatrix, 0, 0.15f, 0.44f, 0.28f)
            Matrix.multiplyMM(modelMatrix, 0, sprung, 0, modelMatrix, 0)
            drawMesh(unitCube, pCol, 0f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0.22f, 0.72f, 0.08f)
            Matrix.scaleM(modelMatrix, 0, 0.15f, 0.44f, 0.28f)
            Matrix.multiplyMM(modelMatrix, 0, sprung, 0, modelMatrix, 0)
            drawMesh(unitCube, pCol, 0f)
        }
    }

    private fun drawWalkingRider(x: Float, y: Float, z: Float, headingRad: Float, walkPhase: Float) {
        val outfit = BikeCatalog.outfitById(activeOutfitId)
        val jCol = safeParseColor(outfit.jacketHex, 0xFF1C2933.toInt())
        val hCol = safeParseColor(outfit.helmetHex, 0xFF1CD9C8.toInt())
        val pCol = safeParseColor(outfit.pantsHex, 0xFF0E161C.toInt())
        val swing = sin(walkPhase) * 28f

        val base = FloatArray(16)
        Matrix.setIdentityM(base, 0)
        Matrix.translateM(base, 0, x, y, z)
        Matrix.rotateM(base, 0, -Math.toDegrees(headingRad.toDouble()).toFloat(), 0f, 1f, 0f)

        // Left leg
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, -0.13f, 0.48f, 0f)
        Matrix.rotateM(modelMatrix, 0, swing, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.16f, 0.88f, 0.18f)
        Matrix.multiplyMM(modelMatrix, 0, base, 0, modelMatrix, 0)
        drawMesh(unitCube, pCol, 0f)

        // Right leg
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0.13f, 0.48f, 0f)
        Matrix.rotateM(modelMatrix, 0, -swing, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.16f, 0.88f, 0.18f)
        Matrix.multiplyMM(modelMatrix, 0, base, 0, modelMatrix, 0)
        drawMesh(unitCube, pCol, 0f)

        // Torso
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 1.18f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.42f, 0.62f, 0.25f)
        Matrix.multiplyMM(modelMatrix, 0, base, 0, modelMatrix, 0)
        drawMesh(unitCube, jCol, 0f)

        // Helmet
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 1.66f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.26f, 0.28f, 0.28f)
        Matrix.multiplyMM(modelMatrix, 0, base, 0, modelMatrix, 0)
        drawMesh(unitCube, hCol, 0f)
    }

    private fun drawMesh(mesh: GlMesh, overrideColorInt: Int, emissive: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform1f(uEmissive, emissive)

        val stride = 9 * 4
        val buf = mesh.buffer
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, buf)

        if (overrideColorInt != -1) {
            GLES20.glDisableVertexAttribArray(aColor)
            GLES20.glVertexAttrib3f(
                aColor,
                Color.red(overrideColorInt) / 255f,
                Color.green(overrideColorInt) / 255f,
                Color.blue(overrideColorInt) / 255f
            )
        } else {
            buf.position(6)
            GLES20.glEnableVertexAttribArray(aColor)
            GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, buf)
        }

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private data class Atmosphere(
        val fogR: Float, val fogG: Float, val fogB: Float,
        val sunR: Float, val sunG: Float, val sunB: Float,
        val ambR: Float, val ambG: Float, val ambB: Float,
        val sunDirX: Float, val sunDirY: Float, val sunDirZ: Float
    )

    private fun computeAtmosphere(hour: Float, weather: WeatherType): Atmosphere {
        val base = when {
            hour in 5.5f..8.0f -> Atmosphere(0.76f, 0.50f, 0.36f, 1.0f, 0.78f, 0.52f, 0.32f, 0.28f, 0.32f, 0.7f, 0.35f, -0.5f)
            hour in 8.0f..16.5f -> Atmosphere(0.45f, 0.67f, 0.84f, 1.0f, 0.98f, 0.92f, 0.38f, 0.44f, 0.52f, 0.3f, 0.88f, 0.35f)
            hour in 16.5f..19.2f -> Atmosphere(0.58f, 0.32f, 0.28f, 1.0f, 0.58f, 0.32f, 0.28f, 0.22f, 0.28f, -0.7f, 0.32f, -0.55f)
            else -> Atmosphere(0.05f, 0.09f, 0.14f, 0.28f, 0.38f, 0.58f, 0.14f, 0.18f, 0.25f, 0.2f, 0.65f, -0.4f)
        }
        return if (weather == WeatherType.RAIN || weather == WeatherType.STORM || weather == WeatherType.FOG) {
            base.copy(
                fogR = base.fogR * 0.55f + 0.16f,
                fogG = base.fogG * 0.58f + 0.18f,
                fogB = base.fogB * 0.62f + 0.22f,
                sunR = base.sunR * 0.55f,
                sunG = base.sunG * 0.58f,
                sunB = base.sunB * 0.65f
            )
        } else base
    }

    private fun safeParseColor(hex: String, fallback: Int): Int = try {
        Color.parseColor(hex)
    } catch (_: Throwable) {
        fallback
    }

    private fun buildShaderProgram(): Int {
        val vsCode = """
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vDist;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                gl_Position = uMvp * vec4(aPos, 1.0);
                vNormal = normalize(mat3(uModel) * aNormal);
                vColor = aColor;
                vDist = gl_Position.z;
            }
        """.trimIndent()

        val fsCode = """
            precision mediump float;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vDist;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uEmissive;
            void main() {
                float diff = max(dot(normalize(vNormal), normalize(uLightDir)), 0.0);
                vec3 lit = vColor * (uAmbientColor + uLightColor * diff);
                vec3 finalCol = mix(lit, vColor, uEmissive);
                float fog = 1.0 - exp(-pow(max(vDist, 0.0) * uFogDensity, 1.45));
                fog = clamp(fog, 0.0, 1.0);
                gl_FragColor = vec4(mix(finalCol, uFogColor, fog * (1.0 - uEmissive * 0.65)), 1.0);
            }
        """.trimIndent()

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsCode)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsCode)
        return GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
        }
    }

    private fun compileShader(type: Int, code: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, code)
            GLES20.glCompileShader(shader)
        }
    }
}
