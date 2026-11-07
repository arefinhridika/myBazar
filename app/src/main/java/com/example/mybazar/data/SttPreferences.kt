package com.example.mybazar.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SttPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _modeFlow = MutableStateFlow(getSavedMode())
    val modeFlow: StateFlow<SttMode> = _modeFlow.asStateFlow()

    private fun getSavedMode(): SttMode {
        val modeName = prefs.getString(KEY_MODE, SttMode.AUTO.name) ?: SttMode.AUTO.name
        return try {
            SttMode.valueOf(modeName)
        } catch (_: Exception) {
            SttMode.AUTO
        }
    }

    fun setMode(mode: SttMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _modeFlow.value = mode
    }

    companion object {
        private const val PREFS_NAME = "mybazar_stt_prefs"
        private const val KEY_MODE = "selected_stt_mode"
    }
}
