package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.ui.MainShell
import com.example.ui.OnboardingScreen
import com.example.ui.SomnumViewModel
import com.example.ui.theme.LocalThemeColors
import com.example.ui.theme.SomnumThemeTokens

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Instantiate the main AndroidViewModel which runs the core operations of the app
        val viewModel = ViewModelProvider(this)[SomnumViewModel::class.java]

        setContent {
            val settings by viewModel.settings.collectAsState()
            val colors = SomnumThemeTokens.getColors(settings.currentTheme)
            val font = settings.currentFont

            CompositionLocalProvider(LocalThemeColors provides colors) {
                if (!settings.isOnboarded) {
                    OnboardingScreen(
                        viewModel = viewModel,
                        colors = colors,
                        fontName = font
                    )
                } else {
                    MainShell(
                        viewModel = viewModel,
                        colors = colors,
                        fontName = font
                    )
                }
            }
        }
    }
}
