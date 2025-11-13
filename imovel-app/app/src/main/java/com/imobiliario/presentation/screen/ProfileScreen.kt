package com.imobiliario.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imobiliario.presentation.viewmodel.ProfileViewModel

/**
 * Tela de perfil do usuário
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val uiState by viewModel.profileState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        ProfileHeader(
            onNavigateBack = onNavigateBack,
            onSettingsClick = onNavigateToSettings
        )

        // Conteúdo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            when {
                uiState.isLoading -> {
                    ProfileLoadingState()
                }
                uiState.error != null -> {
                    ProfileErrorState(
                        error = uiState.error,
                        onClearError = { viewModel.clearError() }
                    )
                }
                else -> {
                    ProfileContent(
                        uiState = uiState,
                        onUpdateProfile = { updates ->
                            viewModel.updateProfile(updates)
                        },
                        onLogout = {
                            viewModel.logout()
                        },
                        onDeleteAccount = {
                            viewModel.deleteAccount()
                        },
                        onSendEmailVerification = {
                            viewModel.sendEmailVerification()
                        },
                        onResetPassword = { email ->
                            viewModel.resetPassword(email)
                        },
                        onCheckEmailVerification = {
                            viewModel.checkEmailVerification()
                        },
                        onClearMessages = {
                            viewModel.clearSuccessMessages()
                        }
                    )
                }
            }
        }
    }

    // Snackbar para mensagens de sucesso/erro
    if (uiState.showSuccessMessage || uiState.showEmailSentMessage || uiState.showPasswordResetMessage) {
        SnackbarHost(
            hostState = remember { SnackbarHostState() }
        )
        
        LaunchedEffect(uiState.showSuccessMessage, uiState.showEmailSentMessage, uiState.showPasswordResetMessage) {
            val message = when {
                uiState.showSuccessMessage -> "Perfil atualizado com sucesso!"
                uiState.showEmailSentMessage -> "Email de verificação enviado!"
                uiState.showPasswordResetMessage -> "Email de redefinição enviado!"
                else -> ""
            }
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long
            )
            viewModel.clearSuccessMessages()
        }
    }

    // Dialogs
    if (uiState.isLoggingOut) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Fazendo logout...") },
            text = { Text("Aguarde enquanto finalizamos sua sessão.") },
            confirmButton = { }
        )
    }

    if (uiState.isDeletingAccount) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Excluindo conta...") },
            text = { Text("Sua conta está sendo excluída. Este processo é irreversível.") },
            confirmButton = { }
        )
    }
}

/**
 * Header da tela de perfil
 */
@Composable
fun ProfileHeader(
    onNavigateBack: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = { Text("Meu Perfil") },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Voltar"
                )
            }
        },
        actions = {
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Configurações"
                )
            }
        },
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Conteúdo principal da tela de perfil
 */
@Composable
fun ProfileContent(
    uiState: ProfileUiState,
    onUpdateProfile: (UserProfileUpdates) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSendEmailVerification: () -> Unit,
    onResetPassword: (String) -> Unit,
    onCheckEmailVerification: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Avatar e informações básicas
        ProfileInfoSection(
            user = uiState.user,
            onSendEmailVerification = onSendEmailVerification,
            onCheckEmailVerification = onCheckEmailVerification
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Estatísticas do usuário
        if (uiState.user != null) {
            ProfileStatsSection(user = uiState.user)
            Spacer(modifier = Modifier.height(24.dp))
        }
        
        // Ações de conta
        ProfileActionsSection(
            user = uiState.user,
            onLogout = onLogout,
            onDeleteAccount = onDeleteAccount,
            onResetPassword = onResetPassword
        )
        
        Spacer(modifier = Modifier.height(100.dp)) // espaço extra no final
    }
}

/**
 * Seção de informações do perfil
 */
@Composable
fun ProfileInfoSection(
    user: UserProfile?,
    onSendEmailVerification: () -> Unit,
    onCheckEmailVerification: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(100.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
            ) {
                if (!user?.photoUrl.isNullOrEmpty()) {
                    // TODO: Implementar loading de imagem do Firebase
                    Text(
                        text = user?.name?.firstOrNull()?.toString() ?: "?",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Foto do perfil",
                        tint = Color.White,
                        modifier = Modifier.size(50.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Nome
            Text(
                text = user?.name ?: "Usuário",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Email com status de verificação
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = user?.email ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                if (user?.emailVerified == true) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Email verificado",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    TextButton(
                        onClick = onSendEmailVerification,
                        content = { Text("Verificar") }
                    )
                }
            }
            
            // Telefone
            if (!user?.phone.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = user?.phone ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Seção de estatísticas do usuário
 */
@Composable
fun ProfileStatsSection(
    user: UserProfile,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Estatísticas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem(
                    label = "Conta desde",
                    value = if (user.createdAt != null) {
                        android.text.format.DateFormat.format("MM/yyyy", user.createdAt)
                    } else {
                        "N/A"
                    }
                )
                
                StatItem(
                    label = "Último acesso",
                    value = if (user.lastSignIn != null) {
                        android.text.format.DateFormat.format("dd/MM", user.lastSignIn)
                    } else {
                        "N/A"
                    }
                )
                
                StatItem(
                    label = "Status",
                    value = if (user.emailVerified) {
                        "Verificado"
                    } else {
                        "Pendente"
                    }
                )
            }
        }
    }
}

/**
 * Item individual de estatística
 */
@Composable
fun StatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Seção de ações da conta
 */
@Composable
fun ProfileActionsSection(
    user: UserProfile?,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onResetPassword: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "Conta",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // Botão de logout
        ActionCard(
            title = "Sair da conta",
            description = "Faça logout da sua conta",
            icon = Icons.Default.Logout,
            onClick = onLogout,
            tint = MaterialTheme.colorScheme.error
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Botão de excluir conta
        ActionCard(
            title = "Excluir conta",
            description = "Excluir permanentemente sua conta",
            icon = Icons.Default.DeleteForever,
            onClick = onDeleteAccount,
            tint = MaterialTheme.colorScheme.error
        )
    }
}

/**
 * Card de ação individual
 */
@Composable
fun ActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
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
 * Estado de carregamento
 */
@Composable
fun ProfileLoadingState(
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
            text = "Carregando perfil...",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/**
 * Estado de erro
 */
@Composable
fun ProfileErrorState(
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