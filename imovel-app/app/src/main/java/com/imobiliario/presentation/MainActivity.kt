package com.imobiliario.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.imobiliario.presentation.navigation.ImovelNavigation
import com.imobiliario.presentation.theme.ImovelAppTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * MainActivity principal do aplicativo
 * Ponto de entrada da UI com Jetpack Compose
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ImovelAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ImovelNavigation()
                }
            }
        }
    }
}
