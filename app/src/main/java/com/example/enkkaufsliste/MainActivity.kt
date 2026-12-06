package com.example.enkkaufsliste

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

class MainActivity : ComponentActivity() {
    private val viewModel: ItemViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val list by viewModel.currentList.collectAsState()
            val primary = paletteColor(list?.color ?: 0)
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = primary,
                    onPrimary = Color.White,
                    background = Color(0xFFEEF2EF),
                    onBackground = Color(0xFF18201B),
                    surface = Color.White,
                    onSurface = Color(0xFF18201B),
                    onSurfaceVariant = Color(0xFF68746C),
                    secondaryContainer = lerp(Color.White, primary, 0.16f),
                    onSecondaryContainer = Color(0xFF18201B),
                    outlineVariant = Color(0xFFDDE4DF)
                )
            ) {
                ShoppingScreen(viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.startAutoSync()
    }

    override fun onStop() {
        super.onStop()
        viewModel.stopAutoSync()
    }
}