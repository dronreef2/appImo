package com.imobiliario.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.imobiliario.domain.model.UserRole
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * ViewModel para a tela de Registro
 */
@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()
    
    fun onNomeChange(nome: String) {
        _uiState.update { it.copy(nome = nome, nomeError = null) }
    }
    
    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = null) }
    }
    
    fun onTelefoneChange(telefone: String) {
        _uiState.update { it.copy(telefone = telefone, telefoneError = null) }
    }
    
    fun onCreciChange(creci: String) {
        _uiState.update { it.copy(creci = creci) }
    }
    
    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null) }
    }
    
    fun onRegisterClick() {
        if (!validateInputs()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            
            try {
                // Criar usuário no Firebase Auth
                val authResult = firebaseAuth.createUserWithEmailAndPassword(
                    _uiState.value.email.trim(),
                    _uiState.value.password
                ).await()
                
                val user = authResult.user ?: throw Exception("Erro ao criar usuário")
                
                // Atualizar perfil com nome
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(_uiState.value.nome)
                    .build()
                user.updateProfile(profileUpdates).await()
                
                // Salvar dados adicionais no Firestore
                val userData = hashMapOf(
                    "id" to user.uid,
                    "nome" to _uiState.value.nome,
                    "email" to _uiState.value.email.trim(),
                    "telefone" to _uiState.value.telefone,
                    "creci" to _uiState.value.creci.ifEmpty { null },
                    "role" to UserRole.CORRETOR.name,
                    "criadoEm" to System.currentTimeMillis(),
                    "atualizadoEm" to System.currentTimeMillis()
                )
                
                firestore.collection("usuarios")
                    .document(user.uid)
                    .set(userData)
                    .await()
                
                _uiState.update { it.copy(isLoading = false, registerSuccess = true) }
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
        val nome = _uiState.value.nome.trim()
        val email = _uiState.value.email.trim()
        val telefone = _uiState.value.telefone.trim()
        val password = _uiState.value.password
        
        var hasError = false
        
        // Validar nome
        if (nome.isEmpty()) {
            _uiState.update { it.copy(nomeError = "Nome é obrigatório") }
            hasError = true
        }
        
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
        
        // Validar telefone
        if (telefone.isEmpty()) {
            _uiState.update { it.copy(telefoneError = "Telefone é obrigatório") }
            hasError = true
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
        return when {
            exception.message?.contains("email address is already in use") == true ->
                "Este e-mail já está cadastrado"
            exception.message?.contains("email address is badly formatted") == true ->
                "E-mail inválido"
            exception.message?.contains("password") == true ->
                "Senha inválida"
            else -> "Erro ao criar conta. Tente novamente."
        }
    }
    
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}

/**
 * UI State para a tela de Registro
 */
data class RegisterUiState(
    val nome: String = "",
    val email: String = "",
    val telefone: String = "",
    val creci: String = "",
    val password: String = "",
    val nomeError: String? = null,
    val emailError: String? = null,
    val telefoneError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val registerSuccess: Boolean = false,
    val errorMessage: String? = null
)
