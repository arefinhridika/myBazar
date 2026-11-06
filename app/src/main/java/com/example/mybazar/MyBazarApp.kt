package com.example.mybazar

import android.app.Application
import com.example.mybazar.data.ShoppingDatabase
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.data.ShoppingRepositoryImpl
import com.example.mybazar.data.ThemePreferences
import com.example.mybazar.voice.ElevenLabsUserClient
import com.example.mybazar.voice.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MyBazarApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val themePreferences: ThemePreferences by lazy {
        ThemePreferences(this)
    }

    val database: ShoppingDatabase by lazy {
        ShoppingDatabase.getDatabase(this)
    }

    val repository: ShoppingRepository by lazy {
        ShoppingRepositoryImpl(database.shoppingDao())
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            try {
                if (NetworkUtils.isNetworkAvailable(this@MyBazarApp)) {
                    ElevenLabsUserClient.checkCredits()
                }
            } catch (_: Exception) {}
        }
    }
}
