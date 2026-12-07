package com.example

import android.app.Application
import com.example.data.local.AppPreferences
import com.example.data.repository.FirestoreBingoRepository
import com.example.util.FeedbackManager
import com.google.firebase.firestore.FirebaseFirestore

class BingoApplication : Application() {
    lateinit var preferences: AppPreferences
        private set

    lateinit var feedbackManager: FeedbackManager
        private set

    lateinit var firestore: FirebaseFirestore
        private set

    lateinit var repository: FirestoreBingoRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(this)
        feedbackManager = FeedbackManager(this, preferences)
        val databaseId = getString(R.string.firestore_database_id)
        firestore = FirebaseFirestore.getInstance(databaseId)
        repository = FirestoreBingoRepository(firestore)
    }

    override fun onTerminate() {
        feedbackManager.release()
        super.onTerminate()
    }
}
