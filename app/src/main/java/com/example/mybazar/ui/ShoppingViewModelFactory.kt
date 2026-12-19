package com.example.mybazar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.mybazar.data.LanguagePreferences
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.data.SttPreferences
import com.example.mybazar.data.ThemePreferences
import com.example.mybazar.firebase.CloudSyncRepository

class ShoppingViewModelFactory(
    private val repository: ShoppingRepository,
    private val themePreferences: ThemePreferences,
    private val sttPreferences: SttPreferences,
    private val languagePreferences: LanguagePreferences,
    private val cloudSyncRepository: CloudSyncRepository? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShoppingViewModel::class.java)) {
            return ShoppingViewModel(
                repository = repository,
                themePreferences = themePreferences,
                sttPreferences = sttPreferences,
                languagePreferences = languagePreferences,
                cloudSyncRepository = cloudSyncRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
