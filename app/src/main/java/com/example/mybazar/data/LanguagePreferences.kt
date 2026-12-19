package com.example.mybazar.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LanguagePreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _languageFlow = MutableStateFlow(getSavedLanguage())
    val languageFlow: StateFlow<AppLanguage> = _languageFlow.asStateFlow()

    private fun getSavedLanguage(): AppLanguage {
        val name = prefs.getString(KEY_LANGUAGE, AppLanguage.BENGALI.name) ?: AppLanguage.BENGALI.name
        return AppLanguage.entries.firstOrNull { it.name == name } ?: AppLanguage.BENGALI
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _languageFlow.value = language
    }

    companion object {
        private const val PREFS_NAME = "mybazar_language_prefs"
        private const val KEY_LANGUAGE = "selected_app_language"
    }
}
