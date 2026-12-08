package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BingoGameType
import com.example.data.model.BingoRoom
import com.example.data.model.GameConfig
import com.example.data.model.GameMode
import com.example.data.model.PaymentMethod
import com.example.data.model.RoomRosterEntry
import com.example.data.model.RoomStatus
import com.example.data.model.RoundRecord
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WalletTxStatus
import com.example.data.model.WalletTxType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import kotlin.random.Random

class FirestoreBingoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun isBootstrappedAdminCurrentUser(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun ensureUserProfile(displayNameOverride: String? = null): Result<UserProfile> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(id = uid, userId = uid, name = "Player")
                return Result.success(existing)
            }

            val rawName = displayNameOverride?.trim()?.takeIf { it.isNotBlank() }
                ?: user?.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: user?.phoneNumber?.takeLast(4)?.let { "Player $it" }
                ?: "Player ${uid.take(5)}"
            val cleanName = rawName.take(50)
            val email = user?.email?.trim()?.takeIf { it.isNotBlank() }?.take(120)
            val phone = user?.phoneNumber?.trim()?.takeIf { it.isNotBlank() }?.take(30)

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to cleanName,
                "email" to email,
                "phone" to phone,
                "balance" to GameConfig.INITIAL_PLAYER_BALANCE,
                "withdrawableBalance" to 0L,
                "wins" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            val created = docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                id = uid,
                userId = uid,
                name = cleanName,
                email = email,
                phone = phone,
                balance = GameConfig.INITIAL_PLAYER_BALANCE,
                withdrawableBalance = 0L,
                wins = 0L
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeIsAdmin(userId: String): Flow<Boolean> = flow {
        if (userId.isBlank()) {
            emit(false)
            return@flow
        }
        if (isBootstrappedAdminCurrentUser()) {
            emit(true)
            return@flow
        }
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { it.exists() || isBootstrappedAdminCurrentUser() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    emit(isBootstrappedAdminCurrentUser())
                }
        )
    }

    fun observeUserRounds(userId: String): Flow<List<RoundRecord>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/rounds"
        emitAll(
            db.collection("users").document(userId).collection("rounds")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoundRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(20)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicWaitingRooms(): Flow<List<BingoRoom>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicRoom", true)
                .whereEqualTo("status", RoomStatus.WAITING.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BingoRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<BingoRoom?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || roomCode.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        BingoRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun deductSoloBuyIn(
        cardCount: Int,
        stakePerCard: Int = GameConfig.MIN_CARD_PRICE
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(cardCount in 1..GameConfig.MAX_CARDS) { "Invalid card count: $cardCount" }
            require(stakePerCard in GameConfig.STAKE_TIERS) { "Minimum stake is ${GameConfig.MIN_CARD_PRICE} ETB." }
            val cost = (cardCount * stakePerCard).toLong()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentWithdrawable = (userSnap.getLong("withdrawableBalance") ?: 0L).coerceIn(0L, currentBalance)
                check(currentBalance >= cost) { "Insufficient balance" }
                val newBalance = currentBalance - cost
                val newWithdrawable = currentWithdrawable.coerceAtMost(newBalance)
                tx.update(
                    userRef,
                    mapOf(
                        "balance" to newBalance,
                        "withdrawableBalance" to newWithdrawable,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSoloOutcome(
        mode: GameMode,
        gameType: BingoGameType,
        cardCount: Int,
        cost: Int,
        prize: Int,
        bingosWon: Int,
        winningPattern: String?,
        calledBallsCount: Int = 0,
        roomCode: String? = null
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val roundRef = userRef.collection("rounds").document()
            docPath = userRef.path

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentWithdrawable = (userSnap.getLong("withdrawableBalance") ?: 0L).coerceIn(0L, currentBalance)
                val currentWins = userSnap.getLong("wins") ?: 0L
                val safeCost = cost.coerceIn(GameConfig.MIN_CARD_PRICE, 10_000).toLong()
                val safePrize = prize.coerceIn(0, 50_000).toLong()
                val safeBingos = bingosWon.coerceIn(0, GameConfig.MAX_CARDS).toLong()
                val safeCalled = calledBallsCount.coerceIn(0, GameConfig.TOTAL_BALLS).toLong()

                if (safePrize > 0L || safeBingos > 0L) {
                    val newBalance = (currentBalance + safePrize).coerceAtMost(1_000_000L)
                    val newWithdrawable = (currentWithdrawable + safePrize).coerceAtMost(newBalance)
                    tx.update(
                        userRef,
                        mapOf(
                            "balance" to newBalance,
                            "withdrawableBalance" to newWithdrawable,
                            "wins" to (currentWins + safeBingos),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val roundPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "mode" to mode.name,
                    "gameType" to gameType.wireValue,
                    "cardCount" to cardCount.coerceIn(1, GameConfig.MAX_CARDS).toLong(),
                    "cost" to safeCost,
                    "prize" to safePrize,
                    "bingosWon" to safeBingos,
                    "winningPattern" to winningPattern?.take(60),
                    "roomCode" to roomCode?.take(12),
                    "calledBallsCount" to safeCalled,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                tx.set(roundRef, roundPayload)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createRoom(
        hostName: String,
        cardCount: Int,
        publicRoom: Boolean,
        gameType: BingoGameType = BingoGameType.ONE_LINE,
        cardPrice: Int = GameConfig.MIN_CARD_PRICE
    ): Result<String> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            require(cardCount in 1..GameConfig.MAX_CARDS) { "Invalid card count" }
            require(cardPrice in GameConfig.STAKE_TIERS) { "Minimum stake is ${GameConfig.MIN_CARD_PRICE} ETB." }
            val cost = (cardCount * cardPrice).toLong()
            val safeHostName = hostName.trim().ifBlank { "Host" }.take(50)

            var createdCode = ""
            repeat(4) { attempt ->
                val candidate = generateRoomCode()
                val roomRef = db.collection("rooms").document(candidate)
                val userRef = db.collection("users").document(uid)
                docPath = roomRef.path

                val committed = db.runTransaction { tx ->
                    val roomSnap = tx.get(roomRef)
                    if (roomSnap.exists()) {
                        return@runTransaction false
                    }
                    val userSnap = tx.get(userRef)
                    val currentBalance = userSnap.getLong("balance") ?: 0L
                    val currentWithdrawable = (userSnap.getLong("withdrawableBalance") ?: 0L).coerceIn(0L, currentBalance)
                    check(currentBalance >= cost) { "Insufficient balance" }
                    val newBalance = currentBalance - cost
                    val newWithdrawable = currentWithdrawable.coerceAtMost(newBalance)

                    tx.update(
                        userRef,
                        mapOf(
                            "balance" to newBalance,
                            "withdrawableBalance" to newWithdrawable,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    val sequence = (1L..75L).shuffled()
                    val roomPayload = mapOf(
                        "roomCode" to candidate,
                        "hostId" to uid,
                        "hostName" to safeHostName,
                        "publicRoom" to publicRoom,
                        "status" to RoomStatus.WAITING.wireValue,
                        "gameType" to gameType.wireValue,
                        "cardPrice" to cardPrice.toLong(),
                        "potAmount" to cost,
                        "playerCount" to 1L,
                        "memberUids" to listOf(uid),
                        "memberRoster" to listOf(RoomRosterEntry.encode(uid, safeHostName, cardCount)),
                        "drawSequence" to sequence,
                        "drawnCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(roomRef, roomPayload)
                    true
                }.await()

                if (committed) {
                    createdCode = candidate
                    return Result.success(createdCode)
                } else if (attempt == 3) {
                    error("Could not allocate a unique room code. Please try again.")
                }
            }
            Result.failure(IllegalStateException("Failed to create room"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        displayName: String,
        roomCode: String,
        cardCount: Int
    ): Result<BingoRoom> {
        val cleanCode = roomCode.trim().uppercase()
        var docPath = "rooms/$cleanCode"
        return try {
            val uid = requireUserId()
            require(ROOM_CODE_REGEX.matches(cleanCode)) { "Room code must be 6 letters/numbers." }
            require(cardCount in 1..GameConfig.MAX_CARDS) { "Invalid card count" }

            val safeName = displayName.trim().ifBlank { "Player" }.take(50)
            val roomRef = db.collection("rooms").document(cleanCode)
            val userRef = db.collection("users").document(uid)
            docPath = roomRef.path

            val joinedRoom = db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                if (!roomSnap.exists()) {
                    throw IllegalArgumentException("Room $cleanCode not found.")
                }
                val room = roomSnap.toObject(
                    BingoRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: throw IllegalStateException("Corrupted room state")

                if (uid in room.memberUids) {
                    return@runTransaction room
                }
                check(room.parsedStatus() == RoomStatus.WAITING) {
                    "This room has already started or finished."
                }
                check(room.playerCount < GameConfig.MAX_ROOM_PLAYERS) {
                    "This room is full (max ${GameConfig.MAX_ROOM_PLAYERS} players)."
                }

                val roomStake = room.cardPrice.coerceAtLeast(GameConfig.MIN_CARD_PRICE.toLong())
                val cost = cardCount.toLong() * roomStake

                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentWithdrawable = (userSnap.getLong("withdrawableBalance") ?: 0L).coerceIn(0L, currentBalance)
                check(currentBalance >= cost) { "Insufficient balance" }
                val newBalance = currentBalance - cost
                val newWithdrawable = currentWithdrawable.coerceAtMost(newBalance)

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to newBalance,
                        "withdrawableBalance" to newWithdrawable,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val newMembers = room.memberUids + uid
                val newRoster = room.memberRoster + RoomRosterEntry.encode(uid, safeName, cardCount)
                val newCount = room.playerCount + 1L
                val newPot = room.potAmount + cost

                tx.update(
                    roomRef,
                    mapOf(
                        "memberUids" to newMembers,
                        "memberRoster" to newRoster,
                        "playerCount" to newCount,
                        "potAmount" to newPot,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                room.copy(
                    memberUids = newMembers,
                    memberRoster = newRoster,
                    playerCount = newCount,
                    potAmount = newPot
                )
            }.await()

            Result.success(joinedRoom)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun startRoomCountdown(roomCode: String): Result<Unit> =
        updateRoomStatus(roomCode, RoomStatus.COUNTDOWN)

    suspend fun startRoomPlaying(roomCode: String): Result<Unit> =
        updateRoomStatus(roomCode, RoomStatus.PLAYING)

    private suspend fun updateRoomStatus(roomCode: String, status: RoomStatus): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to status.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceRoomDraw(
        roomCode: String,
        nextDrawnCount: Int,
        markFinished: Boolean = false
    ): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            val clampedCount = nextDrawnCount.coerceIn(0, GameConfig.TOTAL_BALLS).toLong()
            val updates = mutableMapOf<String, Any>(
                "drawnCount" to clampedCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (markFinished) {
                updates["status"] = RoomStatus.FINISHED.wireValue
            }
            db.collection("rooms").document(roomCode).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimMultiplayerBingo(
        winnerName: String,
        roomCode: String,
        cardId: Int,
        winningPattern: String,
        localCardCount: Int,
        calledBallsCount: Int = 0
    ): Result<Long> {
        val docPath = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(roomCode)
            val userRef = db.collection("users").document(uid)
            val roundRef = userRef.collection("rounds").document()
            val safeName = winnerName.trim().ifBlank { "Player" }.take(50)
            val safePattern = winningPattern.trim().ifBlank { "Bingo" }.take(60)
            val safeCardId = cardId.coerceIn(1, GameConfig.MAX_PICKER_CARD_NUMBER).toLong()
            val safeCount = localCardCount.coerceIn(1, GameConfig.MAX_CARDS)
            val safeCalled = calledBallsCount.coerceIn(0, GameConfig.TOTAL_BALLS).toLong()

            val wonPot = db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val room = roomSnap.toObject(
                    BingoRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: throw IllegalStateException("Room not found")

                if (room.parsedStatus() != RoomStatus.PLAYING || room.winnerId != null) {
                    throw IllegalStateException("Another player already claimed Bingo!")
                }
                check(uid in room.memberUids) { "Player is not a member of this room" }

                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentWithdrawable = (userSnap.getLong("withdrawableBalance") ?: 0L).coerceIn(0L, currentBalance)
                val currentWins = userSnap.getLong("wins") ?: 0L
                val pot = room.potAmount.coerceIn(0L, 50_000L)
                val newBalance = (currentBalance + pot).coerceAtMost(1_000_000L)
                val newWithdrawable = (currentWithdrawable + pot).coerceAtMost(newBalance)
                val roundCost = (safeCount * room.cardPrice.coerceAtLeast(GameConfig.MIN_CARD_PRICE.toLong()))
                    .coerceIn(GameConfig.MIN_CARD_PRICE.toLong(), 10_000L)

                tx.update(
                    roomRef,
                    mapOf(
                        "status" to RoomStatus.FINISHED.wireValue,
                        "winnerId" to uid,
                        "winnerName" to safeName,
                        "winningPattern" to safePattern,
                        "winningCardId" to safeCardId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to newBalance,
                        "withdrawableBalance" to newWithdrawable,
                        "wins" to (currentWins + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val roundPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "mode" to GameMode.MULTIPLAYER.name,
                    "gameType" to room.parsedGameType().wireValue,
                    "cardCount" to safeCount.toLong(),
                    "cost" to roundCost,
                    "prize" to pot,
                    "bingosWon" to 1L,
                    "winningPattern" to safePattern,
                    "roomCode" to roomCode,
                    "calledBallsCount" to safeCalled,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                tx.set(roundRef, roundPayload)
                pot
            }.await()

            Result.success(wonPot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordMultiplayerLoss(
        roomCode: String,
        gameType: BingoGameType,
        cardCount: Int,
        cardPrice: Long = GameConfig.MIN_CARD_PRICE.toLong(),
        calledBallsCount: Int = 0
    ): Result<Unit> {
        var docPath = "users/unauthenticated/rounds"
        return try {
            val uid = requireUserId()
            val roundRef = db.collection("users").document(uid).collection("rounds").document()
            docPath = roundRef.path
            val safeCount = cardCount.coerceIn(1, GameConfig.MAX_CARDS)
            val safeCost = (safeCount * cardPrice.coerceAtLeast(GameConfig.MIN_CARD_PRICE.toLong()))
                .coerceIn(GameConfig.MIN_CARD_PRICE.toLong(), 10_000L)
            val safeCalled = calledBallsCount.coerceIn(0, GameConfig.TOTAL_BALLS).toLong()
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "mode" to GameMode.MULTIPLAYER.name,
                "gameType" to gameType.wireValue,
                "cardCount" to safeCount.toLong(),
                "cost" to safeCost,
                "prize" to 0L,
                "bingosWon" to 0L,
                "roomCode" to roomCode,
                "calledBallsCount" to safeCalled,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            roundRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWaitingRoom(roomCode: String): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- BACK OFFICE ADMIN OPERATIONS ---

    fun observeAllPlayers(): Flow<List<UserProfile>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun adminUpdatePlayer(
        targetUserId: String,
        name: String,
        balance: Long,
        wins: Long,
        withdrawableBalance: Long? = null
    ): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "User ID missing" }
            val safeName = name.trim().ifBlank { "Player" }.take(50)
            val safeBalance = balance.coerceIn(0L, 1_000_000L)
            val safeWins = wins.coerceIn(0L, 100_000L)
            val updates = mutableMapOf<String, Any>(
                "name" to safeName,
                "balance" to safeBalance,
                "wins" to safeWins,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (withdrawableBalance != null) {
                updates["withdrawableBalance"] = withdrawableBalance.coerceIn(0L, safeBalance)
            }
            db.collection("users").document(targetUserId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminDeletePlayer(targetUserId: String): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "User ID missing" }
            db.collection("users").document(targetUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- ETHIOPIAN WALLET TRANSACTIONS (TELEBIRR, CBE, CBE BIRR, M-PESA, BOA) ---

    fun observeUserWalletTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "walletTransactions"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(30)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitDepositRequest(
        userName: String,
        method: PaymentMethod,
        amount: Long,
        accountNumber: String,
        accountHolderName: String,
        referenceCode: String
    ): Result<Unit> {
        var docPath = "walletTransactions"
        return try {
            val uid = requireUserId()
            require(amount in GameConfig.MIN_DEPOSIT_AMOUNT..GameConfig.MAX_WALLET_AMOUNT) {
                "Deposit amount must be between ${GameConfig.MIN_DEPOSIT_AMOUNT} and ${GameConfig.MAX_WALLET_AMOUNT} ETB."
            }
            val cleanAccount = accountNumber.trim()
            val cleanHolder = accountHolderName.trim()
            val cleanRef = referenceCode.trim()
            require(cleanAccount.length in 4..40) { "Enter a valid phone or bank account number." }
            require(cleanHolder.length in 2..60) { "Enter the account holder name." }
            require(cleanRef.length in 3..64) { "Enter the payment reference / transaction ID." }

            val txRef = db.collection("walletTransactions").document()
            docPath = txRef.path
            val safeUserName = userName.trim().ifBlank { "Player" }.take(50)

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "userName" to safeUserName,
                "type" to WalletTxType.DEPOSIT.name,
                "method" to method.wireValue,
                "amount" to amount,
                "accountNumber" to cleanAccount.take(40),
                "accountHolderName" to cleanHolder.take(60),
                "referenceCode" to cleanRef.take(64),
                "status" to WalletTxStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            txRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawRequest(
        userName: String,
        method: PaymentMethod,
        amount: Long,
        accountNumber: String,
        accountHolderName: String
    ): Result<Unit> {
        var docPath = "walletTransactions"
        return try {
            val uid = requireUserId()
            require(amount in GameConfig.MIN_WITHDRAW_AMOUNT..GameConfig.MAX_WALLET_AMOUNT) {
                "Withdrawal amount must be between ${GameConfig.MIN_WITHDRAW_AMOUNT} and ${GameConfig.MAX_WALLET_AMOUNT} ETB."
            }
            val cleanAccount = accountNumber.trim()
            val cleanHolder = accountHolderName.trim()
            require(cleanAccount.length in 4..40) { "Enter a valid recipient phone or bank account number." }
            require(cleanHolder.length in 2..60) { "Enter the recipient account holder name." }

            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("walletTransactions").document()
            docPath = txRef.path
            val safeUserName = userName.trim().ifBlank { "Player" }.take(50)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentWithdrawable = (userSnap.getLong("withdrawableBalance") ?: 0L).coerceIn(0L, currentBalance)
                check(currentWithdrawable >= amount && currentBalance >= amount) {
                    "Insufficient withdrawable balance."
                }

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (currentBalance - amount),
                        "withdrawableBalance" to (currentWithdrawable - amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "userName" to safeUserName,
                    "type" to WalletTxType.WITHDRAW.name,
                    "method" to method.wireValue,
                    "amount" to amount,
                    "accountNumber" to cleanAccount.take(40),
                    "accountHolderName" to cleanHolder.take(60),
                    "status" to WalletTxStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(txRef, payload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllWalletTransactions(): Flow<List<WalletTransaction>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "walletTransactions"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun adminResolveWalletTransaction(
        txModel: WalletTransaction,
        approve: Boolean,
        adminNote: String? = null,
        payoutReference: String? = null
    ): Result<Unit> {
        val docPath = "walletTransactions/${txModel.id}"
        return try {
            requireUserId()
            require(txModel.id.isNotBlank()) { "Transaction ID missing" }
            val txRef = db.collection("walletTransactions").document(txModel.id)
            val userRef = db.collection("users").document(txModel.userId)
            val newStatus = if (approve) WalletTxStatus.APPROVED.name else WalletTxStatus.REJECTED.name

            db.runTransaction { tx ->
                val txSnap = tx.get(txRef)
                val currentStatus = txSnap.getString("status") ?: WalletTxStatus.PENDING.name
                check(currentStatus == WalletTxStatus.PENDING.name) {
                    "This request has already been processed."
                }
                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentWithdrawable = (userSnap.getLong("withdrawableBalance") ?: 0L).coerceIn(0L, currentBalance)
                val txType = WalletTxType.fromString(txSnap.getString("type") ?: txModel.type)
                val txAmount = txSnap.getLong("amount") ?: txModel.amount

                val shouldCreditUser =
                    (txType == WalletTxType.DEPOSIT && approve) ||
                        (txType == WalletTxType.WITHDRAW && !approve)

                if (shouldCreditUser) {
                    val newBalance = (currentBalance + txAmount).coerceAtMost(1_000_000L)
                    val newWithdrawable = (currentWithdrawable + txAmount).coerceAtMost(newBalance)
                    tx.update(
                        userRef,
                        mapOf(
                            "balance" to newBalance,
                            "withdrawableBalance" to newWithdrawable,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val updates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val cleanNote = adminNote?.trim()?.takeIf { it.isNotBlank() }?.take(160)
                if (cleanNote != null) {
                    updates["adminNote"] = cleanNote
                }
                val cleanRef = payoutReference?.trim()?.takeIf { it.isNotBlank() }?.take(64)
                if (cleanRef != null) {
                    updates["referenceCode"] = cleanRef
                }
                tx.update(txRef, updates)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet[Random.nextInt(alphabet.length)])
            }
        }
    }

    private companion object {
        const val ADMIN_EMAIL = "gmulunet@gmail.com"
        val ROOM_CODE_REGEX = Regex("^[A-Z0-9]{6}$")
    }
}
