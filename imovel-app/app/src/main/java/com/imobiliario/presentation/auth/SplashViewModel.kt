package com.imobiliario.presentation.auth

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * ViewModel para a Splash Screen
 */
@HiltViewModel
class SplashViewModel @Inject constructor() : ViewModel() {
    // Funcionalidades futuras: verificar versão do app, baixar configurações, etc.
}
