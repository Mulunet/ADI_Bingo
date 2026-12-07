package com.example

import android.app.Application
import com.example.data.local.BingoDatabase
import com.example.data.local.SessionManager
import com.example.data.repository.BingoRepository

class BingoApplication : Application() {
    lateinit var repository: BingoRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = BingoDatabase.getInstance(this)
        val sessionManager = SessionManager(this)
        repository = BingoRepository(database.bingoDao(), sessionManager)
    }
}
