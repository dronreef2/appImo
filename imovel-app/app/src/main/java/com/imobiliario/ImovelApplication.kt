package com.imobiliario.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class principal do app
 * Configurada para usar Hilt para injeção de dependência
 */
@HiltAndroidApp
class ImovelApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        // Inicializações globais aqui
    }
}
