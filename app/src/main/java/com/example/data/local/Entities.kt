package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey val email: String,
    val name: String,
    val salt: String,
    val passwordHash: String,
    val balance: Int,
    val wins: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "admins")
data class AdminEntity(
    @PrimaryKey val email: String,
    val name: String,
    val salt: String,
    val passwordHash: String
)
