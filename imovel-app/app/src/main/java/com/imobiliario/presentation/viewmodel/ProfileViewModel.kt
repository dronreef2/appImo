package com.imobiliario.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imobiliario.domain.model.*
import com.imobiliario.core.utils.Result
import com.imobiliario.core.utils.onSuccess
import com.imobiliario.core.utils.onError
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel para tela de perfil do usuário
 */
@HiltViewModel
class ProfileViewModel @ViewModelConstructor constructor(
    private val firebaseAuth: FirebaseAuth
) : ViewModel() {

    private val _profileState = MutableStateFlow(ProfileUiState())
    val profileState: StateFlow<ProfileUiState> = _profileState.asStateFlow()

    init {
        loadUserProfile()
    }

    /**
     * Carregar dados do perfil do usuário
     */
    private fun loadUserProfile() {
        viewModelScope.launch {
            _profileState.update { it.copy(isLoading = true) }

            val currentUser = firebaseAuth.currentUser
            if (currentUser != null) {
                val userProfile = UserProfile(
                    id = currentUser.uid,
                    name = currentUser.displayName ?: "",
                    email = currentUser.email ?: "",
                    phone = currentUser.phoneNumber ?: "",
                    photoUrl = currentUser.photoUrl?.toString(),
                    emailVerified = currentUser.isEmailVerified,
                    createdAt = currentUser.metadata?.creationTimestamp,
                    lastSignIn = currentUser.metadata?.lastSignInTimestamp
                )

                _profileState.update {
                    it.copy(
                        user = userProfile,
                        isLoading = false,
                        error = null
                    )
                }
            } else {
                _profileState.update {
                    it.copy(
                        isLoading = false,
                        error = "Usuário não autenticado"
                    )
                }
            }
        }
    }

    /**
     * Atualizar dados do perfil
     */
    fun updateProfile(updates: UserProfileUpdates) {
        viewModelScope.launch {
            _profileState.update { it.copy(isUpdating = true) }

            try {
                // Atualizar no Firebase Auth se necessário
                val currentUser = firebaseAuth.currentUser
                if (currentUser != null) {
                    // Update display name
                    updates.name?.let { name ->
                        currentUser.updateProfile(
                            com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                .setDisplayName(name)
                                .build()
                        ).await()
                    }
                }

                // Atualizar estado local
                val updatedUser = _profileState.value.user?.copy(
                    name = updates.name ?: _profileState.value.user?.name ?: "",
                    phone = updates.phone ?: _profileState.value.user?.phone ?: "",
                    photoUrl = updates.photoUrl ?: _profileState.value.user?.photoUrl
                )

                _profileState.update {
                    it.copy(
                        user = updatedUser,
                        isUpdating = false,
                        showSuccessMessage = true,
                        error = null
                    )
                }

                // Clear success message after delay
                kotlinx.coroutines.delay(3000)
                _profileState.update { it.copy(showSuccessMessage = false) }

            } catch (e: Exception) {
                _profileState.update {
                    it.copy(
                        isUpdating = false,
                        error = "Erro ao atualizar perfil: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Fazer logout
     */
    fun logout() {
        viewModelScope.launch {
            _profileState.update { it.copy(isLoggingOut = true) }

            try {
                firebaseAuth.signOut()
                _profileState.update {
                    it.copy(
                        isLoggedOut = true,
                        isLoggingOut = false
                    )
                }
            } catch (e: Exception) {
                _profileState.update {
                    it.copy(
                        isLoggingOut = false,
                        error = "Erro ao fazer logout: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Excluir conta do usuário
     */
    fun deleteAccount() {
        viewModelScope.launch {
            _profileState.update { it.copy(isDeletingAccount = true) }

            try {
                val currentUser = firebaseAuth.currentUser
                currentUser?.delete()?.await()

                _profileState.update {
                    it.copy(
                        isAccountDeleted = true,
                        isDeletingAccount = false
                    )
                }
            } catch (e: Exception) {
                _profileState.update {
                    it.copy(
                        isDeletingAccount = false,
                        error = "Erro ao excluir conta: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Verificar se email está verificado
     */
    fun checkEmailVerification() {
        val currentUser = firebaseAuth.currentUser
        currentUser?.reload()?.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val updatedUser = _profileState.value.user?.copy(
                    emailVerified = currentUser.isEmailVerified
                )
                _profileState.update { it.copy(user = updatedUser) }
            }
        }
    }

    /**
     * Enviar email de verificação
     */
    fun sendEmailVerification() {
        viewModelScope.launch {
            _profileState.update { it.copy(isSendingEmailVerification = true) }

            try {
                firebaseAuth.currentUser?.sendEmailVerification()?.await()
                _profileState.update {
                    it.copy(
                        isSendingEmailVerification = false,
                        showEmailSentMessage = true
                    )
                }
                kotlinx.coroutines.delay(3000)
                _profileState.update { it.copy(showEmailSentMessage = false) }
            } catch (e: Exception) {
                _profileState.update {
                    it.copy(
                        isSendingEmailVerification = false,
                        error = "Erro ao enviar email: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Resetar senha
     */
    fun resetPassword(email: String) {
        viewModelScope.launch {
            _profileState.update { it.copy(isResettingPassword = true) }

            try {
                firebaseAuth.sendPasswordResetEmail(email).await()
                _profileState.update {
                    it.copy(
                        isResettingPassword = false,
                        showPasswordResetMessage = true
                    )
                }
                kotlinx.coroutines.delay(3000)
                _profileState.update { it.copy(showPasswordResetMessage = false) }
            } catch (e: Exception) {
                _profileState.update {
                    it.copy(
                        isResettingPassword = false,
                        error = "Erro ao resetar senha: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Limpar erro
     */
    fun clearError() {
        _profileState.update { it.copy(error = null) }
    }

    /**
     * Limpar mensagens de sucesso
     */
    fun clearSuccessMessages() {
        _profileState.update {
            it.copy(
                showSuccessMessage = false,
                showEmailSentMessage = false,
                showPasswordResetMessage = false
            )
        }
    }
}

/**
 * Estado da tela de perfil
 */
data class ProfileUiState(
    val user: UserProfile? = null,
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val isLoggingOut: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val isSendingEmailVerification: Boolean = false,
    val isResettingPassword: Boolean = false,
    val isLoggedOut: Boolean = false,
    val isAccountDeleted: Boolean = false,
    val error: String? = null,
    val showSuccessMessage: Boolean = false,
    val showEmailSentMessage: Boolean = false,
    val showPasswordResetMessage: Boolean = false
)

/**
 * Modelo de usuário para exibição
 */
data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val photoUrl: String?,
    val emailVerified: Boolean,
    val createdAt: Long?,
    val lastSignIn: Long?
)

/**
 * Updates para perfil do usuário
 */
data class UserProfileUpdates(
    val name: String? = null,
    val phone: String? = null,
    val photoUrl: String? = null
)