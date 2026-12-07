package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlayerEntity::class, AdminEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BingoDatabase : RoomDatabase() {
    abstract fun bingoDao(): BingoDao

    companion object {
        @Volatile
        private var instance: BingoDatabase? = null

        fun getInstance(context: Context): BingoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BingoDatabase::class.java,
                    "bingo_bigul.db"
                ).build().also { instance = it }
            }
        }
    }
}
