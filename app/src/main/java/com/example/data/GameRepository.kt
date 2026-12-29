package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para guardar en la nube.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(userId: String, rawDisplayName: String?): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió." }
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = (rawDisplayName?.trim()?.take(36)).orEmpty().ifBlank { "Piloto GT" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "quetzales" to 12500L,
                    "totalKm" to 0.0,
                    "xp" to 0L,
                    "missionsCompleted" to 0L,
                    "selectedBikeId" to "calle_quetzal_400",
                    "selectedOutfitId" to "cuero_pro",
                    "selectedDeptId" to "sacatepequez",
                    "ownedBikeIds" to listOf("calle_quetzal_400", "cross_fuego_250"),
                    "lodQuality" to LodQuality.MEDIUM.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                // Seed starter bike customization docs
                listOf("calle_quetzal_400", "cross_fuego_250").forEach { bikeId ->
                    val spec = BikeCatalog.bikeById(bikeId)
                    saveBikeStateInternal(
                        uid,
                        UserBikeState(
                            userId = uid,
                            bikeId = bikeId,
                            paintHex = spec.defaultPaintHex,
                            wheelHex = spec.defaultWheelHex,
                            exhaustStyle = ExhaustStyle.STOCK.name,
                            conditionPct = 100L,
                            fuelPct = 100L,
                            engineLvl = 1L,
                            brakesLvl = 1L,
                            suspensionLvl = 1L,
                            tiresLvl = 1L
                        ),
                        isCreate = true
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserBikes(userId: String): Flow<List<UserBikeState>> = flow {
        val path = "users/$userId/bikes"
        emitAll(
            db.collection("users").document(userId).collection("bikes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserBikeState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfileFields(userId: String, updates: Map<String, Any>): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Acceso denegado." }
            val safeUpdates = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertBikeState(userId: String, state: UserBikeState): Result<Unit> {
        val path = "users/$userId/bikes/${state.bikeId}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Acceso denegado." }
            val docRef = db.collection("users").document(uid).collection("bikes").document(state.bikeId)
            val exists = docRef.get().await().exists()
            saveBikeStateInternal(uid, state, isCreate = !exists)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun saveBikeStateInternal(uid: String, state: UserBikeState, isCreate: Boolean) {
        val docRef = db.collection("users").document(uid).collection("bikes").document(state.bikeId)
        val safePaint = if (state.paintHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) state.paintHex else "#1CD9C8"
        val safeWheel = if (state.wheelHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) state.wheelHex else "#D1DCE3"
        val exhaust = safeExhaustStyle(state.exhaustStyle).name
        if (isCreate) {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "bikeId" to state.bikeId,
                    "paintHex" to safePaint,
                    "wheelHex" to safeWheel,
                    "exhaustStyle" to exhaust,
                    "conditionPct" to state.conditionPct.coerceIn(0L, 100L),
                    "fuelPct" to state.fuelPct.coerceIn(0L, 100L),
                    "engineLvl" to state.engineLvl.coerceIn(1L, 5L),
                    "brakesLvl" to state.brakesLvl.coerceIn(1L, 5L),
                    "suspensionLvl" to state.suspensionLvl.coerceIn(1L, 5L),
                    "tiresLvl" to state.tiresLvl.coerceIn(1L, 5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.update(
                mapOf(
                    "paintHex" to safePaint,
                    "wheelHex" to safeWheel,
                    "exhaustStyle" to exhaust,
                    "conditionPct" to state.conditionPct.coerceIn(0L, 100L),
                    "fuelPct" to state.fuelPct.coerceIn(0L, 100L),
                    "engineLvl" to state.engineLvl.coerceIn(1L, 5L),
                    "brakesLvl" to state.brakesLvl.coerceIn(1L, 5L),
                    "suspensionLvl" to state.suspensionLvl.coerceIn(1L, 5L),
                    "tiresLvl" to state.tiresLvl.coerceIn(1L, 5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // ---- Multiplayer Online Rooms & Live Rider Telemetry ----

    fun observeActiveRooms(): Flow<List<MultiplayerRoom>> = flow {
        val path = "multiplayer_rooms"
        emitAll(
            db.collection(path)
                .whereIn("status", listOf("OPEN", "RACING"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        roomName: String,
        hostName: String,
        departmentId: String,
        gameMode: String,
        weather: String,
        maxPlayers: Long
    ): Result<String> {
        val col = db.collection("multiplayer_rooms")
        val docRef = col.document()
        return try {
            val uid = requireUserId()
            val cleanName = roomName.trim().take(46).ifBlank { "Rodada Guatemala" }
            val cleanHost = hostName.trim().take(36).ifBlank { "Piloto GT" }
            val validMode = if (gameMode in listOf("OPEN_WORLD", "RACE", "FREE_ROAM", "INTERDEPT")) gameMode else "OPEN_WORLD"
            val validWeather = safeWeather(weather).name
            val payload = mapOf(
                "hostUserId" to uid,
                "hostName" to cleanHost,
                "roomName" to cleanName,
                "departmentId" to departmentId.take(36),
                "gameMode" to validMode,
                "weather" to validWeather,
                "status" to "OPEN",
                "maxPlayers" to maxPlayers.coerceIn(2L, 12L),
                "playerCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeRoomRiders(roomId: String): Flow<List<RoomRider>> = flow {
        val path = "multiplayer_rooms/$roomId/riders"
        emitAll(
            db.collection("multiplayer_rooms").document(roomId).collection("riders")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomRider::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun publishRiderPresence(
        roomId: String,
        displayName: String,
        bikeId: String,
        paintHex: String,
        departmentId: String,
        hud: SimulationHudState
    ): Result<Unit> {
        var docPath = "multiplayer_rooms/$roomId/riders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("multiplayer_rooms").document(roomId).collection("riders").document(uid)
            docPath = docRef.path
            val safePaint = if (paintHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) paintHex else "#1CD9C8"
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "roomId" to roomId,
                        "userId" to uid,
                        "displayName" to displayName.trim().take(36).ifBlank { "Piloto GT" },
                        "bikeId" to bikeId,
                        "paintHex" to safePaint,
                        "departmentId" to departmentId,
                        "speedKmh" to hud.speedKmh.toDouble().coerceIn(0.0, 450.0),
                        "posX" to hud.posX.toDouble().coerceIn(-50000.0, 50000.0),
                        "posZ" to hud.posZ.toDouble().coerceIn(-50000.0, 50000.0),
                        "headingDeg" to hud.headingDeg.toDouble().coerceIn(-360.0, 720.0),
                        "mounted" to hud.mounted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to displayName.trim().take(36).ifBlank { "Piloto GT" },
                        "bikeId" to bikeId,
                        "paintHex" to safePaint,
                        "departmentId" to departmentId,
                        "speedKmh" to hud.speedKmh.toDouble().coerceIn(0.0, 450.0),
                        "posX" to hud.posX.toDouble().coerceIn(-50000.0, 50000.0),
                        "posZ" to hud.posZ.toDouble().coerceIn(-50000.0, 50000.0),
                        "headingDeg" to hud.headingDeg.toDouble().coerceIn(-360.0, 720.0),
                        "mounted" to hud.mounted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeRiderPresence(roomId: String): Result<Unit> {
        var docPath = "multiplayer_rooms/$roomId/riders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("multiplayer_rooms").document(roomId).collection("riders").document(uid)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoomPlayerCount(roomId: String, newCount: Long, maxPlayers: Long): Result<Unit> {
        val path = "multiplayer_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("multiplayer_rooms").document(roomId).update(
                mapOf(
                    "playerCount" to newCount.coerceIn(1L, maxPlayers),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
