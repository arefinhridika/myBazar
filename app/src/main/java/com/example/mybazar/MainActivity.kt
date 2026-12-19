package com.example.mybazar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mybazar.data.AppLanguage
import com.example.mybazar.data.AppTheme
import com.example.mybazar.ui.ShoppingScreen
import com.example.mybazar.ui.ShoppingViewModel
import com.example.mybazar.ui.ShoppingViewModelFactory
import com.example.mybazar.ui.theme.MyBazarTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ShoppingViewModel by viewModels {
        val app = application as MyBazarApp
        ShoppingViewModelFactory(
            repository = app.repository,
            themePreferences = app.themePreferences,
            sttPreferences = app.sttPreferences,
            languagePreferences = app.languagePreferences,
            cloudSyncRepository = app.cloudSyncRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val appTheme by viewModel.appThemeFlow.collectAsStateWithLifecycle(AppTheme.SYSTEM)
            val appLanguage by viewModel.appLanguageFlow.collectAsStateWithLifecycle(AppLanguage.BENGALI)
            MyBazarTheme(appTheme = appTheme, appLanguage = appLanguage) {
                ShoppingScreen(viewModel = viewModel)
            }
        }
    }
}
