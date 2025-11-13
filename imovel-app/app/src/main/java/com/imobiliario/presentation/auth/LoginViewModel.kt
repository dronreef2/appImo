package com.imobiliario.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * ViewModel para a tela de Login
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()
    
    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = null) }
    }
    
    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null) }
    }
    
    fun onLoginClick() {
        if (!validateInputs()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            
            try {
                firebaseAuth.signInWithEmailAndPassword(
                    _uiState.value.email.trim(),
                    _uiState.value.password
                ).await()
                
                _uiState.update { it.copy(isLoading = false, loginSuccess = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = getErrorMessage(e)
                    )
                }
            }
        }
    }
    
    private fun validateInputs(): Boolean {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password
        
        var hasError = false
        
        // Validar email
        when {
            email.isEmpty() -> {
                _uiState.update { it.copy(emailError = "E-mail é obrigatório") }
                hasError = true
            }
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                _uiState.update { it.copy(emailError = "E-mail inválido") }
                hasError = true
            }
        }
        
        // Validar senha
        when {
            password.isEmpty() -> {
                _uiState.update { it.copy(passwordError = "Senha é obrigatória") }
                hasError = true
            }
            password.length < 6 -> {
                _uiState.update { it.copy(passwordError = "Senha deve ter no mínimo 6 caracteres") }
                hasError = true
            }
        }
        
        return !hasError
    }
    
    private fun getErrorMessage(exception: Exception): String {
        return when (exception.message) {
            "The email address is badly formatted." -> "E-mail inválido"
            "The password is invalid or the user does not have a password." -> "Senha incorreta"
            "There is no user record corresponding to this identifier. The user may have been deleted." -> "Usuário não encontrado"
            "Access to this account has been temporarily disabled due to many failed login attempts." -> "Conta temporariamente bloqueada. Tente novamente mais tarde."
            else -> "Erro ao fazer login. Verifique suas credenciais."
        }
    }
    
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}

/**
 * UI State para a tela de Login
 */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val loginSuccess: Boolean = false,
    val errorMessage: String? = null
)
