package com.example.mybazar

import android.app.Application
import com.example.mybazar.data.LanguagePreferences
import com.example.mybazar.data.ShoppingDatabase
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.data.ShoppingRepositoryImpl
import com.example.mybazar.data.SttMode
import com.example.mybazar.data.SttPreferences
import com.example.mybazar.data.ThemePreferences
import com.example.mybazar.firebase.CloudSyncRepository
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

    val sttPreferences: SttPreferences by lazy {
        SttPreferences(this)
    }

    val languagePreferences: LanguagePreferences by lazy {
        LanguagePreferences(this)
    }

    val database: ShoppingDatabase by lazy {
        ShoppingDatabase.getDatabase(this)
    }

    val repository: ShoppingRepository by lazy {
        ShoppingRepositoryImpl(database.shoppingDao())
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        CloudSyncRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            try {
                if (sttPreferences.modeFlow.value != SttMode.GOOGLE &&
                    NetworkUtils.isNetworkAvailable(this@MyBazarApp)
                ) {
                    ElevenLabsUserClient.refresh()
                }
            } catch (_: Exception) {}
        }
    }
}
