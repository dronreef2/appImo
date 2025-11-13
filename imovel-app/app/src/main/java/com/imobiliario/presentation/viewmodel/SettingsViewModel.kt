package com.imobiliario.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imobiliario.domain.model.*
import com.imobiliario.core.utils.Result
import com.imobiliario.core.utils.onSuccess
import com.imobiliario.core.utils.onError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel para tela de configurações
 */
@HiltViewModel
class SettingsViewModel @Inject constructor() : ViewModel() {

    private val _settingsState = MutableStateFlow(SettingsUiState())
    val settingsState: StateFlow<SettingsUiState> = _settingsState.asStateFlow()

    init {
        loadSettings()
        loadAppInfo()
    }

    /**
     * Carregar configurações do app
     */
    private fun loadSettings() {
        viewModelScope.launch {
            _settingsState.update { it.copy(isLoading = true) }

            try {
                val settings = AppSettings(
                    notifications = NotificationSettings(
                        enabled = true,
                        emailNotifications = true,
                        pushNotifications = true,
                        leadNotifications = true,
                        opportunityNotifications = true,
                        propertyNotifications = false
                    ),
                    privacy = PrivacySettings(
                        dataSharing = false,
                        analytics = true,
                        crashReporting = true
                    ),
                    display = DisplaySettings(
                        darkMode = false,
                        language = "pt_BR",
                        currency = "BRL",
                        dateFormat = "dd/MM/yyyy"
                    ),
                    sync = SyncSettings(
                        autoSync = true,
                        syncInterval = 30, // minutos
                        offlineMode = false,
                        syncWiFiOnly = false
                    ),
                    security = SecuritySettings(
                        biometricAuth = true,
                        autoLock = true,
                        autoLockTimeout = 300, // segundos
                        hideSensitiveData = false
                    )
                )

                _settingsState.update {
                    it.copy(
                        settings = settings,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _settingsState.update {
                    it.copy(
                        isLoading = false,
                        error = "Erro ao carregar configurações: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Carregar informações do app
     */
    private suspend fun loadAppInfo() {
        try {
            val packageInfo = android.content.pm.PackageManager.GET_META_DATA
            val packageName = "com.imobiliario.imovel"
            val context = android.content.Context
            val packageInfo = try {
                Class.forName("android.content.Context")
                    .getMethod("getPackageManager")
                    .invoke(android.content.Context)
            } catch (e: Exception) {
                null
            }

            val appInfo = AppInfo(
                version = "1.4.0",
                buildNumber = "140",
                releaseDate = "2024-12-01",
                changelog = listOf(
                    "Melhorias na performance do dashboard",
                    "Correções no módulo de oportunidades",
                    "Novo sistema de notificações",
                    "Melhorias na navegação"
                )
            )

            _settingsState.update { it.copy(appInfo = appInfo) }
        } catch (e: Exception) {
            // Log error but don't block UI
        }
    }

    /**
     * Atualizar configurações de notificação
     */
    fun updateNotificationSettings(settings: NotificationSettings) {
        viewModelScope.launch {
            _settingsState.update {
                it.copy(
                    settings = it.settings?.copy(notifications = settings),
                    showSaveSuccess = true
                )
            }
            
            kotlinx.coroutines.delay(2000)
            _settingsState.update { it.copy(showSaveSuccess = false) }
        }
    }

    /**
     * Atualizar configurações de privacidade
     */
    fun updatePrivacySettings(settings: PrivacySettings) {
        viewModelScope.launch {
            _settingsState.update {
                it.copy(
                    settings = it.settings?.copy(privacy = settings),
                    showSaveSuccess = true
                )
            }
            
            kotlinx.coroutines.delay(2000)
            _settingsState.update { it.copy(showSaveSuccess = false) }
        }
    }

    /**
     * Atualizar configurações de exibição
     */
    fun updateDisplaySettings(settings: DisplaySettings) {
        viewModelScope.launch {
            _settingsState.update {
                it.copy(
                    settings = it.settings?.copy(display = settings),
                    showSaveSuccess = true
                )
            }
            
            kotlinx.coroutines.delay(2000)
            _settingsState.update { it.copy(showSaveSuccess = false) }
        }
    }

    /**
     * Atualizar configurações de sincronização
     */
    fun updateSyncSettings(settings: SyncSettings) {
        viewModelScope.launch {
            _settingsState.update {
                it.copy(
                    settings = it.settings?.copy(sync = settings),
                    showSaveSuccess = true
                )
            }
            
            kotlinx.coroutines.delay(2000)
            _settingsState.update { it.copy(showSaveSuccess = false) }
        }
    }

    /**
     * Atualizar configurações de segurança
     */
    fun updateSecuritySettings(settings: SecuritySettings) {
        viewModelScope.launch {
            _settingsState.update {
                it.copy(
                    settings = it.settings?.copy(security = settings),
                    showSaveSuccess = true
                )
            }
            
            kotlinx.coroutines.delay(2000)
            _settingsState.update { it.copy(showSaveSuccess = false) }
        }
    }

    /**
     * Salvar todas as configurações
     */
    fun saveAllSettings() {
        viewModelScope.launch {
            _settingsState.update { it.copy(isSaving = true) }

            try {
                // Simular salvamento das configurações
                kotlinx.coroutines.delay(1000)

                _settingsState.update {
                    it.copy(
                        isSaving = false,
                        showSaveSuccess = true,
                        error = null
                    )
                }

                kotlinx.coroutines.delay(3000)
                _settingsState.update { it.copy(showSaveSuccess = false) }

            } catch (e: Exception) {
                _settingsState.update {
                    it.copy(
                        isSaving = false,
                        error = "Erro ao salvar configurações: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Resetar para configurações padrão
     */
    fun resetToDefaults() {
        viewModelScope.launch {
            _settingsState.update { it.copy(isResetting = true) }

            try {
                val defaultSettings = AppSettings(
                    notifications = NotificationSettings(
                        enabled = true,
                        emailNotifications = true,
                        pushNotifications = true,
                        leadNotifications = true,
                        opportunityNotifications = true,
                        propertyNotifications = false
                    ),
                    privacy = PrivacySettings(
                        dataSharing = false,
                        analytics = true,
                        crashReporting = true
                    ),
                    display = DisplaySettings(
                        darkMode = false,
                        language = "pt_BR",
                        currency = "BRL",
                        dateFormat = "dd/MM/yyyy"
                    ),
                    sync = SyncSettings(
                        autoSync = true,
                        syncInterval = 30,
                        offlineMode = false,
                        syncWiFiOnly = false
                    ),
                    security = SecuritySettings(
                        biometricAuth = true,
                        autoLock = true,
                        autoLockTimeout = 300,
                        hideSensitiveData = false
                    )
                )

                _settingsState.update {
                    it.copy(
                        settings = defaultSettings,
                        isResetting = false,
                        showResetSuccess = true,
                        error = null
                    )
                }

                kotlinx.coroutines.delay(3000)
                _settingsState.update { it.copy(showResetSuccess = false) }

            } catch (e: Exception) {
                _settingsState.update {
                    it.copy(
                        isResetting = false,
                        error = "Erro ao resetar configurações: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Limpar cache do app
     */
    fun clearAppCache() {
        viewModelScope.launch {
            _settingsState.update { it.copy(isClearingCache = true) }

            try {
                // Simular limpeza de cache
                kotlinx.delay(2000)

                _settingsState.update {
                    it.copy(
                        isClearingCache = false,
                        showCacheCleared = true,
                        error = null
                    )
                }

                kotlinx.coroutines.delay(3000)
                _settingsState.update { it.copy(showCacheCleared = false) }

            } catch (e: Exception) {
                _settingsState.update {
                    it.copy(
                        isClearingCache = false,
                        error = "Erro ao limpar cache: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Exportar dados do app
     */
    fun exportAppData() {
        viewModelScope.launch {
            _settingsState.update { it.copy(isExporting = true) }

            try {
                // Simular exportação de dados
                kotlinx.coroutines.delay(3000)

                _settingsState.update {
                    it.copy(
                        isExporting = false,
                        showExportSuccess = true,
                        error = null
                    )
                }

                kotlinx.coroutines.delay(3000)
                _settingsState.update { it.copy(showExportSuccess = false) }

            } catch (e: Exception) {
                _settingsState.update {
                    it.copy(
                        isExporting = false,
                        error = "Erro ao exportar dados: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Limpar erro
     */
    fun clearError() {
        _settingsState.update { it.copy(error = null) }
    }

    /**
     * Toggle tema escuro
     */
    fun toggleDarkMode(enabled: Boolean) {
        val currentDisplay = _settingsState.value.settings?.display ?: return
        updateDisplaySettings(currentDisplay.copy(darkMode = enabled))
    }

    /**
     * Alterar idioma
     */
    fun changeLanguage(language: String) {
        val currentDisplay = _settingsState.value.settings?.display ?: return
        updateDisplaySettings(currentDisplay.copy(language = language))
    }

    /**
     * Toggle sincronização automática
     */
    fun toggleAutoSync(enabled: Boolean) {
        val currentSync = _settingsState.value.settings?.sync ?: return
        updateSyncSettings(currentSync.copy(autoSync = enabled))
    }
}

/**
 * Estado da tela de configurações
 */
data class SettingsUiState(
    val settings: AppSettings? = null,
    val appInfo: AppInfo? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isResetting: Boolean = false,
    val isClearingCache: Boolean = false,
    val isExporting: Boolean = false,
    val error: String? = null,
    val showSaveSuccess: Boolean = false,
    val showResetSuccess: Boolean = false,
    val showCacheCleared: Boolean = false,
    val showExportSuccess: Boolean = false
)

/**
 * Configurações do app
 */
data class AppSettings(
    val notifications: NotificationSettings = NotificationSettings(),
    val privacy: PrivacySettings = PrivacySettings(),
    val display: DisplaySettings = DisplaySettings(),
    val sync: SyncSettings = SyncSettings(),
    val security: SecuritySettings = SecuritySettings()
)

/**
 * Configurações de notificação
 */
data class NotificationSettings(
    val enabled: Boolean = true,
    val emailNotifications: Boolean = true,
    val pushNotifications: Boolean = true,
    val leadNotifications: Boolean = true,
    val opportunityNotifications: Boolean = true,
    val propertyNotifications: Boolean = false
)

/**
 * Configurações de privacidade
 */
data class PrivacySettings(
    val dataSharing: Boolean = false,
    val analytics: Boolean = true,
    val crashReporting: Boolean = true
)

/**
 * Configurações de exibição
 */
data class DisplaySettings(
    val darkMode: Boolean = false,
    val language: String = "pt_BR",
    val currency: String = "BRL",
    val dateFormat: String = "dd/MM/yyyy"
)

/**
 * Configurações de sincronização
 */
data class SyncSettings(
    val autoSync: Boolean = true,
    val syncInterval: Int = 30, // minutos
    val offlineMode: Boolean = false,
    val syncWiFiOnly: Boolean = false
)

/**
 * Configurações de segurança
 */
data class SecuritySettings(
    val biometricAuth: Boolean = true,
    val autoLock: Boolean = true,
    val autoLockTimeout: Int = 300, // segundos
    val hideSensitiveData: Boolean = false
)

/**
 * Informações do app
 */
data class AppInfo(
    val version: String,
    val buildNumber: String,
    val releaseDate: String,
    val changelog: List<String>
)