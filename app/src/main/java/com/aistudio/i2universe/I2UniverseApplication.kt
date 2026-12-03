package com.aistudio.i2universe

import android.app.Application
import com.aistudio.i2universe.data.AppDatabase
import com.aistudio.i2universe.data.AssetContentLoader
import com.aistudio.i2universe.data.UniverseRepository
import com.aistudio.i2universe.firebase.CoupleAiRepository
import com.aistudio.i2universe.firebase.FirestoreCoupleRepository

class I2UniverseApplication : Application() {
    val contentLoader: AssetContentLoader by lazy {
        AssetContentLoader(this)
    }

    val repository: UniverseRepository by lazy {
        val db = AppDatabase.getInstance(this)
        UniverseRepository(db.universeDao(), contentLoader)
    }

    val firestoreRepository: FirestoreCoupleRepository by lazy {
        FirestoreCoupleRepository(this)
    }

    val aiRepository: CoupleAiRepository by lazy {
        CoupleAiRepository()
    }
}
