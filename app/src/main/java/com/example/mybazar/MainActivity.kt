package com.example.mybazar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mybazar.data.AppTheme
import com.example.mybazar.ui.ShoppingScreen
import com.example.mybazar.ui.ShoppingViewModel
import com.example.mybazar.ui.ShoppingViewModelFactory
import com.example.mybazar.ui.theme.MyBazarTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ShoppingViewModel by viewModels {
        val app = application as MyBazarApp
        ShoppingViewModelFactory(app.repository, app.themePreferences, app.sttPreferences)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            // Collect only appTheme here — avoids a full uiState re-collection while
            // ShoppingScreen already subscribes to the complete uiState independently.
            val appTheme by viewModel.appThemeFlow.collectAsStateWithLifecycle(AppTheme.SYSTEM)
            MyBazarTheme(appTheme = appTheme) {
                ShoppingScreen(viewModel = viewModel)
            }
        }
    }
}
