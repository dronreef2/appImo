package com.imobiliario.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imobiliario.presentation.viewmodel.SettingsViewModel

/**
 * Tela de configurações do app
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.settingsState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        SettingsHeader(
            onNavigateBack = onNavigateBack,
            onSaveAll = { viewModel.saveAllSettings() },
            isSaving = uiState.isSaving
        )

        // Conteúdo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            when {
                uiState.isLoading -> {
                    SettingsLoadingState()
                }
                uiState.error != null -> {
                    SettingsErrorState(
                        error = uiState.error,
                        onClearError = { viewModel.clearError() }
                    )
                }
                else -> {
                    SettingsContent(
                        uiState = uiState,
                        onUpdateNotificationSettings = { viewModel.updateNotificationSettings(it) },
                        onUpdatePrivacySettings = { viewModel.updatePrivacySettings(it) },
                        onUpdateDisplaySettings = { viewModel.updateDisplaySettings(it) },
                        onUpdateSyncSettings = { viewModel.updateSyncSettings(it) },
                        onUpdateSecuritySettings = { viewModel.updateSecuritySettings(it) },
                        onToggleDarkMode = { viewModel.toggleDarkMode(it) },
                        onChangeLanguage = { viewModel.changeLanguage(it) },
                        onToggleAutoSync = { viewModel.toggleAutoSync(it) },
                        onResetToDefaults = { viewModel.resetToDefaults() },
                        onClearCache = { viewModel.clearAppCache() },
                        onExportData = { viewModel.exportAppData() }
                    )
                }
            }
        }
    }

    // Snackbar para mensagens de sucesso
    if (uiState.showSaveSuccess || uiState.showResetSuccess || uiState.showCacheCleared || uiState.showExportSuccess) {
        SnackbarHost(
            hostState = remember { SnackbarHostState() }
        )
        
        LaunchedEffect(uiState.showSaveSuccess, uiState.showResetSuccess, uiState.showCacheCleared, uiState.showExportSuccess) {
            val message = when {
                uiState.showSaveSuccess -> "Configurações salvas!"
                uiState.showResetSuccess -> "Configurações resetadas!"
                uiState.showCacheCleared -> "Cache limpo!"
                uiState.showExportSuccess -> "Dados exportados!"
                else -> ""
            }
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long
            )
        }
    }
}

/**
 * Header da tela de configurações
 */
@Composable
fun SettingsHeader(
    onNavigateBack: () -> Unit,
    onSaveAll: () -> Unit,
    isSaving: Boolean,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = { Text("Configurações") },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Voltar"
                )
            }
        },
        actions = {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            } else {
                TextButton(onClick = onSaveAll) {
                    Text("Salvar")
                }
            }
        },
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Conteúdo principal das configurações
 */
@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onUpdateNotificationSettings: (NotificationSettings) -> Unit,
    onUpdatePrivacySettings: (PrivacySettings) -> Unit,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit,
    onUpdateSyncSettings: (SyncSettings) -> Unit,
    onUpdateSecuritySettings: (SecuritySettings) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onResetToDefaults: () -> Unit,
    onClearCache: () -> Unit,
    onExportData: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Seção de notificações
        if (uiState.settings != null) {
            NotificationsSection(
                settings = uiState.settings.notifications,
                onUpdate = onUpdateNotificationSettings,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Seção de exibição
            DisplaySection(
                settings = uiState.settings.display,
                onUpdate = onUpdateDisplaySettings,
                onToggleDarkMode = onToggleDarkMode,
                onChangeLanguage = onChangeLanguage,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Seção de sincronização
            SyncSection(
                settings = uiState.settings.sync,
                onUpdate = onUpdateSyncSettings,
                onToggleAutoSync = onToggleAutoSync,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Seção de privacidade
            PrivacySection(
                settings = uiState.settings.privacy,
                onUpdate = onUpdatePrivacySettings,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Seção de segurança
            SecuritySection(
                settings = uiState.settings.security,
                onUpdate = onUpdateSecuritySettings,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
        }
        
        // Seção de dados e armazenamento
        DataSection(
            onClearCache = onClearCache,
            onExportData = onExportData,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Seção de informações do app
        if (uiState.appInfo != null) {
            AppInfoSection(
                appInfo = uiState.appInfo,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
        }
        
        // Botão de reset
        ResetSection(
            onResetToDefaults = onResetToDefaults,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(100.dp)) // espaço extra no final
    }
}

/**
 * Seção de configurações de notificação
 */
@Composable
fun NotificationsSection(
    settings: NotificationSettings,
    onUpdate: (NotificationSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        title = "Notificações",
        icon = Icons.Default.Notifications,
        modifier = modifier
    ) {
        SwitchWithLabel(
            label = "Ativar notificações",
            checked = settings.enabled,
            onCheckedChange = { 
                onUpdate(settings.copy(enabled = it))
            }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        SwitchWithLabel(
            label = "Notificações por email",
            checked = settings.emailNotifications,
            onCheckedChange = { 
                onUpdate(settings.copy(emailNotifications = it))
            },
            enabled = settings.enabled
        )
        
        SwitchWithLabel(
            label = "Notificações push",
            checked = settings.pushNotifications,
            onCheckedChange = { 
                onUpdate(settings.copy(pushNotifications = it))
            },
            enabled = settings.enabled
        )
        
        SwitchWithLabel(
            label = "Notificações de leads",
            checked = settings.leadNotifications,
            onCheckedChange = { 
                onUpdate(settings.copy(leadNotifications = it))
            },
            enabled = settings.enabled
        )
        
        SwitchWithLabel(
            label = "Notificações de oportunidades",
            checked = settings.opportunityNotifications,
            onCheckedChange = { 
                onUpdate(settings.copy(opportunityNotifications = it))
            },
            enabled = settings.enabled
        )
    }
}

/**
 * Seção de configurações de exibição
 */
@Composable
fun DisplaySection(
    settings: DisplaySettings,
    onUpdate: (DisplaySettings) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        title = "Exibição",
        icon = Icons.Default.Palette,
        modifier = modifier
    ) {
        SwitchWithLabel(
            label = "Modo escuro",
            checked = settings.darkMode,
            onCheckedChange = onToggleDarkMode
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        DropdownWithLabel(
            label = "Idioma",
            selectedValue = settings.language,
            options = listOf(
                "pt_BR" to "Português (Brasil)",
                "en_US" to "English (US)",
                "es_ES" to "Español"
            ),
            onValueChange = { onChangeLanguage(it) }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        DropdownWithLabel(
            label = "Moeda",
            selectedValue = settings.currency,
            options = listOf(
                "BRL" to "Real (R$)",
                "USD" to "Dólar ($)",
                "EUR" to "Euro (€)"
            ),
            onValueChange = { 
                onUpdate(settings.copy(currency = it))
            }
        )
    }
}

/**
 * Seção de configurações de sincronização
 */
@Composable
fun SyncSection(
    settings: SyncSettings,
    onUpdate: (SyncSettings) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        title = "Sincronização",
        icon = Icons.Default.Sync,
        modifier = modifier
    ) {
        SwitchWithLabel(
            label = "Sincronização automática",
            checked = settings.autoSync,
            onCheckedChange = onToggleAutoSync
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        SliderWithLabel(
            label = "Intervalo de sincronização (minutos)",
            value = settings.syncInterval.toFloat(),
            onValueChange = { value ->
                onUpdate(settings.copy(syncInterval = value.toInt()))
            },
            valueRange = 5f..60f,
            steps = 11, // 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 60
            enabled = settings.autoSync
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        SwitchWithLabel(
            label = "Modo offline",
            checked = settings.offlineMode,
            onCheckedChange = { 
                onUpdate(settings.copy(offlineMode = it))
            }
        )
        
        SwitchWithLabel(
            label = "Somente WiFi",
            checked = settings.syncWiFiOnly,
            onCheckedChange = { 
                onUpdate(settings.copy(syncWiFiOnly = it))
            },
            enabled = settings.autoSync
        )
    }
}

/**
 * Seção de configurações de privacidade
 */
@Composable
fun PrivacySection(
    settings: PrivacySettings,
    onUpdate: (PrivacySettings) -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        title = "Privacidade",
        icon = Icons.Default.Security,
        modifier = modifier
    ) {
        SwitchWithLabel(
            label = "Compartilhamento de dados",
            checked = settings.dataSharing,
            onCheckedChange = { 
                onUpdate(settings.copy(dataSharing = it))
            }
        )
        
        SwitchWithLabel(
            label = "Analytics",
            checked = settings.analytics,
            onCheckedChange = { 
                onUpdate(settings.copy(analytics = it))
            }
        )
        
        SwitchWithLabel(
            label = "Relatórios de crash",
            checked = settings.crashReporting,
            onCheckedChange = { 
                onUpdate(settings.copy(crashReporting = it))
            }
        )
    }
}

/**
 * Seção de configurações de segurança
 */
@Composable
fun SecuritySection(
    settings: SecuritySettings,
    onUpdate: (SecuritySettings) -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        title = "Segurança",
        icon = Icons.Default.Fingerprint,
        modifier = modifier
    ) {
        SwitchWithLabel(
            label = "Autenticação biométrica",
            checked = settings.biometricAuth,
            onCheckedChange = { 
                onUpdate(settings.copy(biometricAuth = it))
            }
        )
        
        SwitchWithLabel(
            label = "Bloqueio automático",
            checked = settings.autoLock,
            onCheckedChange = { 
                onUpdate(settings.copy(autoLock = it))
            }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        SliderWithLabel(
            label = "Timeout de bloqueio (segundos)",
            value = settings.autoLockTimeout.toFloat(),
            onValueChange = { value ->
                onUpdate(settings.copy(autoLockTimeout = value.toInt()))
            },
            valueRange = 30f..1800f, // 30s a 30min
            steps = 17, // aproximadamente cada 2 minutos
            enabled = settings.autoLock
        )
        
        SwitchWithLabel(
            label = "Ocultar dados sensíveis",
            checked = settings.hideSensitiveData,
            onCheckedChange = { 
                onUpdate(settings.copy(hideSensitiveData = it))
            }
        )
    }
}

/**
 * Seção de dados e armazenamento
 */
@Composable
fun DataSection(
    onClearCache: () -> Unit,
    onExportData: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        title = "Dados e Armazenamento",
        icon = Icons.Default.Storage,
        modifier = modifier
    ) {
        ActionButton(
            title = "Limpar cache",
            description = "Remove arquivos temporários e libera espaço",
            icon = Icons.Default.CleaningServices,
            onClick = onClearCache
        )
        
        ActionButton(
            title = "Exportar dados",
            description = "Exporta todos os seus dados em formato JSON",
            icon = Icons.Default.FileDownload,
            onClick = onExportData
        )
    }
}

/**
 * Seção de informações do app
 */
@Composable
fun AppInfoSection(
    appInfo: AppInfo,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        title = "Sobre o App",
        icon = Icons.Default.Info,
        modifier = modifier
    ) {
        AppInfoItem("Versão", "${appInfo.version} (${appInfo.buildNumber})")
        AppInfoItem("Data de lançamento", appInfo.releaseDate)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Últimas atualizações:",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        
        appInfo.changelog.forEach { change ->
            Text(
                text = "• $change",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

/**
 * Seção de reset
 */
@Composable
fun ResetSection(
    onResetToDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        title = "Redefinir",
        icon = Icons.Default.RestartAlt,
        modifier = modifier
    ) {
        ActionButton(
            title = "Restaurar padrões",
            description = "Redefine todas as configurações para os valores padrão",
            icon = Icons.Default.Restore,
            onClick = onResetToDefaults,
            tint = MaterialTheme.colorScheme.error
        )
    }
}

/**
 * Card de seção de configurações
 */
@Composable
fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            content()
        }
    }
}

/**
 * Switch com label
 */
@Composable
fun SwitchWithLabel(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            enabled = enabled
        )
        
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

/**
 * Dropdown com label
 */
@Composable
fun DropdownWithLabel(
    label: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = options.find { it.first == selectedValue }?.second ?: selectedValue,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.second) },
                        onClick = {
                            onValueChange(option.first)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * Slider com label
 */
@Composable
fun SliderWithLabel(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                enabled = enabled
            )
            
            Text(
                text = value.toInt().toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                enabled = enabled
            )
        }
        
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Botão de ação
 */
@Composable
fun ActionButton(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Item de informações do app
 */
@Composable
fun AppInfoItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Estado de carregamento
 */
@Composable
fun SettingsLoadingState(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Carregando configurações...",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/**
 * Estado de erro
 */
@Composable
fun SettingsErrorState(
    error: String,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = "Erro",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(64.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = error,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Button(
            onClick = onClearError
        ) {
            Text("Tentar Novamente")
        }
    }
}