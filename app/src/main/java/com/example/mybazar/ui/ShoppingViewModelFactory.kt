package com.example.mybazar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.mybazar.data.ShoppingRepository
import com.example.mybazar.data.SttPreferences
import com.example.mybazar.data.ThemePreferences

class ShoppingViewModelFactory(
    private val repository: ShoppingRepository,
    private val themePreferences: ThemePreferences,
    private val sttPreferences: SttPreferences
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShoppingViewModel::class.java)) {
            return ShoppingViewModel(repository, themePreferences, sttPreferences) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
