package com.example.data.repository

import com.example.data.local.AdminEntity
import com.example.data.local.BingoDao
import com.example.data.local.PasswordHasher
import com.example.data.local.PlayerEntity
import com.example.data.local.SessionManager
import com.example.data.model.GameConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed class AuthResult {
    data object Success : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class BingoRepository(
    private val dao: BingoDao,
    private val sessionManager: SessionManager
) {
    private val seedMutex = Mutex()
    private var seeded = false

    val currentPlayerEmail = sessionManager.playerEmail
    val currentAdminEmail = sessionManager.adminEmail

    suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            if (dao.getAdminCount() == 0) {
                val adminSalt = PasswordHasher.generateSalt()
                dao.insertAdmin(
                    AdminEntity(
                        email = "testadmin@bingobigul.com",
                        name = "Admin",
                        salt = adminSalt,
                        passwordHash = PasswordHasher.hashPassword("Bingo!@#", adminSalt)
                    )
                )
            }
            if (dao.getPlayerCount() == 0) {
                val demoPlayers = listOf(
                    Triple("player@bingobigul.com", "Alex Rivera", "Bingo123!") to (50 to 2),
                    Triple("mihail.gaberov@gmail.com", "Mihail Gaberov", "Bingo123!") to (555 to 12),
                    Triple("elena.vance@bingobigul.com", "Elena Vance", "Bingo123!") to (120 to 5)
                )
                demoPlayers.forEach { (credentials, stats) ->
                    val (email, name, pass) = credentials
                    val (balance, wins) = stats
                    val salt = PasswordHasher.generateSalt()
                    dao.insertPlayer(
                        PlayerEntity(
                            email = email,
                            name = name,
                            salt = salt,
                            passwordHash = PasswordHasher.hashPassword(pass, salt),
                            balance = balance,
                            wins = wins
                        )
                    )
                }
            }
            seeded = true
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCurrentPlayer(): Flow<PlayerEntity?> {
        return sessionManager.playerEmail.flatMapLatest { email ->
            if (email.isNullOrBlank()) {
                flowOf(null)
            } else {
                dao.observePlayerByEmail(email)
            }
        }
    }

    fun observeAllPlayers(): Flow<List<PlayerEntity>> = dao.observeAllPlayers()

    suspend fun loginPlayer(email: String, password: String): AuthResult {
        ensureSeeded()
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return AuthResult.Error("Please enter both email and password.")
        }
        val player = dao.getPlayerByEmail(cleanEmail)
            ?: return AuthResult.Error("Wrong login details.")
        if (!PasswordHasher.verifyPassword(password, player.salt, player.passwordHash)) {
            return AuthResult.Error("Wrong login details.")
        }
        sessionManager.setPlayerSession(cleanEmail)
        return AuthResult.Success
    }

    suspend fun registerPlayer(name: String, email: String, password: String): AuthResult {
        ensureSeeded()
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.isBlank() || cleanEmail.isBlank() || password.isBlank()) {
            return AuthResult.Error("Please fill in name, email, and password.")
        }
        if (!cleanEmail.contains("@")) {
            return AuthResult.Error("Please enter a valid email address.")
        }
        if (dao.getPlayerByEmail(cleanEmail) != null) {
            return AuthResult.Error("User already exists.")
        }
        val salt = PasswordHasher.generateSalt()
        dao.insertPlayer(
            PlayerEntity(
                email = cleanEmail,
                name = cleanName,
                salt = salt,
                passwordHash = PasswordHasher.hashPassword(password, salt),
                balance = GameConfig.INITIAL_PLAYER_BALANCE,
                wins = 0
            )
        )
        sessionManager.setPlayerSession(cleanEmail)
        return AuthResult.Success
    }

    fun logoutPlayer() {
        sessionManager.clearPlayerSession()
    }

    suspend fun spendForCards(cardCount: Int): Boolean {
        val email = sessionManager.playerEmail.value ?: return false
        val player = dao.getPlayerByEmail(email) ?: return false
        val cost = cardCount * GameConfig.CARD_PRICE
        if (player.balance < cost) return false
        dao.updatePlayer(player.copy(balance = player.balance - cost))
        return true
    }

    suspend fun recordRoundResult(bingosWon: Int) {
        if (bingosWon <= 0) return
        val email = sessionManager.playerEmail.value ?: return
        val player = dao.getPlayerByEmail(email) ?: return
        val prize = bingosWon * GameConfig.PRIZE_PER_BINGO
        dao.updatePlayer(
            player.copy(
                balance = player.balance + prize,
                wins = player.wins + bingosWon
            )
        )
    }

    suspend fun loginAdmin(email: String, password: String): AuthResult {
        ensureSeeded()
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return AuthResult.Error("Please enter admin email and password.")
        }
        val admin = dao.getAdminByEmail(cleanEmail)
            ?: return AuthResult.Error("Invalid admin credentials.")
        if (!PasswordHasher.verifyPassword(password, admin.salt, admin.passwordHash)) {
            return AuthResult.Error("Invalid admin credentials.")
        }
        sessionManager.setAdminSession(cleanEmail)
        return AuthResult.Success
    }

    fun logoutAdmin() {
        sessionManager.clearAdminSession()
    }

    suspend fun createPlayerByAdmin(
        name: String,
        email: String,
        password: String,
        balance: Int,
        wins: Int
    ): AuthResult {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.isBlank() || cleanEmail.isBlank() || password.isBlank()) {
            return AuthResult.Error("Name, email, and password are required.")
        }
        if (dao.getPlayerByEmail(cleanEmail) != null) {
            return AuthResult.Error("User already exists!")
        }
        val salt = PasswordHasher.generateSalt()
        dao.insertPlayer(
            PlayerEntity(
                email = cleanEmail,
                name = cleanName,
                salt = salt,
                passwordHash = PasswordHasher.hashPassword(password, salt),
                balance = balance.coerceAtLeast(0),
                wins = wins.coerceAtLeast(0)
            )
        )
        return AuthResult.Success
    }

    suspend fun updatePlayerByAdmin(
        email: String,
        name: String,
        balance: Int,
        wins: Int,
        newPassword: String?
    ): AuthResult {
        val existing = dao.getPlayerByEmail(email)
            ?: return AuthResult.Error("Updating player data failed.")
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return AuthResult.Error("Player name cannot be empty.")
        }
        val (salt, hash) = if (!newPassword.isNullOrBlank()) {
            val newSalt = PasswordHasher.generateSalt()
            newSalt to PasswordHasher.hashPassword(newPassword, newSalt)
        } else {
            existing.salt to existing.passwordHash
        }
        dao.updatePlayer(
            existing.copy(
                name = cleanName,
                balance = balance.coerceAtLeast(0),
                wins = wins.coerceAtLeast(0),
                salt = salt,
                passwordHash = hash
            )
        )
        return AuthResult.Success
    }

    suspend fun deletePlayerByAdmin(email: String) {
        dao.deletePlayerByEmail(email)
        if (sessionManager.playerEmail.value == email) {
            sessionManager.clearPlayerSession()
        }
    }
}
