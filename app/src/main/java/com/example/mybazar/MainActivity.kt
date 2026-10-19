package com.example.mybazar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.example.mybazar.ui.ShoppingScreen
import com.example.mybazar.ui.ShoppingViewModel
import com.example.mybazar.ui.ShoppingViewModelFactory
import com.example.mybazar.ui.theme.MyBazarTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ShoppingViewModel by viewModels {
        val app = application as MyBazarApp
        ShoppingViewModelFactory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MyBazarTheme {
                ShoppingScreen(viewModel = viewModel)
            }
        }
    }
}
