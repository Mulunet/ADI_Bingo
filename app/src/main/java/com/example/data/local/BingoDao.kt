package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BingoDao {

    @Query("SELECT * FROM players ORDER BY createdAt DESC")
    fun observeAllPlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE email = :email LIMIT 1")
    fun observePlayerByEmail(email: String): Flow<PlayerEntity?>

    @Query("SELECT * FROM players WHERE email = :email LIMIT 1")
    suspend fun getPlayerByEmail(email: String): PlayerEntity?

    @Query("SELECT COUNT(*) FROM players")
    suspend fun getPlayerCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlayer(player: PlayerEntity)

    @Update
    suspend fun updatePlayer(player: PlayerEntity)

    @Query("DELETE FROM players WHERE email = :email")
    suspend fun deletePlayerByEmail(email: String)

    @Query("SELECT * FROM admins WHERE email = :email LIMIT 1")
    suspend fun getAdminByEmail(email: String): AdminEntity?

    @Query("SELECT COUNT(*) FROM admins")
    suspend fun getAdminCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdmin(admin: AdminEntity)
}
