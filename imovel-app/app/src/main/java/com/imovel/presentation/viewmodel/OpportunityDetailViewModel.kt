package com.imovel.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imovel.domain.model.*
import com.imovel.domain.repository.OpportunityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel para tela de detalhes da Oportunidade
 * Gerencia visualização completa e interações com a oportunidade
 */
@HiltViewModel
class OpportunityDetailViewModel @Inject constructor(
    private val opportunityRepository: OpportunityRepository
) : ViewModel() {
    
    // ==================== ESTADO PRINCIPAL ====================
    
    private val _uiState = MutableStateFlow(OpportunityDetailUiState())
    val uiState: StateFlow<OpportunityDetailUiState> = _uiState.asStateFlow()
    
    // Estados derivados
    val opportunity = _uiState.map { it.opportunity }.distinctUntilChanged()
    val dealHistory = _uiState.map { it.dealHistory }.distinctUntilChanged()
    val showEditDialog = _uiState.map { it.showEditDialog }.distinctUntilChanged()
    val showFollowUpDialog = _uiState.map { it.showFollowUpDialog }.distinctUntilChanged()
    val showWonDialog = _uiState.map { it.showWonDialog }.distinctUntilChanged()
    val showLostDialog = _uiState.map { it.showLostDialog }.distinctUntilChanged()
    
    // ==================== CARREGAMENTO DE DADOS ====================
    
    /**
     * Carrega detalhes da oportunidade
     */
    fun loadOpportunity(opportunityId: String) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, error = null) }
                
                // Carregar oportunidade
                opportunityRepository.getOpportunityById(opportunityId).onSuccess { opportunity ->
                    _uiState.update { it.copy(opportunity = opportunity, isLoading = false) }
                    
                    opportunity?.let { opp ->
                        // Carregar histórico se oportunidade existe
                        loadDealHistory(opportunityId)
                    }
                }.onFailure { error ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            error = "Erro ao carregar oportunidade: ${error.message}"
                        ) 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        error = "Erro inesperado: ${e.message}"
                    ) 
                }
            }
        }
    }
    
    /**
     * Carrega histórico de movimentações
     */
    private fun loadDealHistory(opportunityId: String) {
        viewModelScope.launch {
            try {
                opportunityRepository.getOpportunityHistory(opportunityId)
                    .collect { history ->
                        _uiState.update { it.copy(dealHistory = history) }
                    }
            } catch (e: Exception) {
                // Log error silently
            }
        }
    }
    
    // ==================== AÇÕES DE USUÁRIO ====================
    
    /**
     * Atualiza oportunidade
     */
    fun updateOpportunity(
        opportunity: Opportunity,
        userId: String = "current_user"
    ) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isUpdating = true) }
                
                val updated = opportunity.copy(
                    modifiedBy = userId,
                    updatedAt = System.currentTimeMillis().toString()
                )
                
                opportunityRepository.updateOpportunity(updated).onSuccess {
                    _uiState.update { 
                        it.copy(
                            opportunity = updated,
                            isUpdating = false,
                            showEditDialog = false
                        ) 
                    }
                }.onFailure { error ->
                    _uiState.update { 
                        it.copy(
                            isUpdating = false,
                            error = "Erro ao atualizar oportunidade: ${error.message}"
                        ) 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isUpdating = false,
                        error = "Erro inesperado: ${e.message}"
                    ) 
                }
            }
        }
    }
    
    /**
     * Move oportunidade para nova etapa
     */
    fun moveToStage(
        newStage: OpportunityStage,
        notes: String? = null,
        userId: String = "current_user"
    ) {
        val currentOpportunity = _uiState.value.opportunity ?: return
        
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isMovingStage = true) }
                
                val result = opportunityRepository.updateOpportunityStage(
                    opportunityId = currentOpportunity.id,
                    newStage = newStage,
                    userId = userId,
                    notes = notes
                )
                
                if (result.isSuccess) {
                    // Recarregar dados
                    loadOpportunity(currentOpportunity.id)
                    _uiState.update { it.copy(isMovingStage = false) }
                } else {
                    _uiState.update { 
                        it.copy(
                            isMovingStage = false,
                            error = "Erro ao mover etapa: ${result.exceptionOrNull()?.message}"
                        ) 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isMovingStage = false,
                        error = "Erro inesperado: ${e.message}"
                    ) 
                }
            }
        }
    }
    
    /**
     * Adiciona visita à oportunidade
     */
    fun addVisit(
        notes: String? = null,
        userId: String = "current_user"
    ) {
        val currentOpportunity = _uiState.value.opportunity ?: return
        
        viewModelScope.launch {
            try {
                val updated = currentOpportunity.copy(
                    visitsCount = currentOpportunity.visitsCount + 1,
                    modifiedBy = userId,
                    updatedAt = System.currentTimeMillis().toString()
                )
                
                opportunityRepository.updateOpportunity(updated).onSuccess {
                    _uiState.update { it.copy(opportunity = updated) }
                }.onFailure { error ->
                    _uiState.update { 
                        it.copy(error = "Erro ao adicionar visita: ${error.message}") 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro inesperado: ${e.message}") 
                }
            }
        }
    }
    
    /**
     * Agenda follow-up
     */
    fun scheduleFollowUp(
        followUpDate: String,
        notes: String,
        userId: String = "current_user"
    ) {
        val currentOpportunity = _uiState.value.opportunity ?: return
        
        viewModelScope.launch {
            try {
                val result = opportunityRepository.scheduleFollowUp(
                    opportunityId = currentOpportunity.id,
                    followUpDate = followUpDate,
                    notes = notes
                )
                
                if (result.isSuccess) {
                    val updated = currentOpportunity.copy(
                        nextFollowUp = followUpDate,
                        followUpNotes = notes,
                        modifiedBy = userId,
                        updatedAt = System.currentTimeMillis().toString()
                    )
                    _uiState.update { 
                        it.copy(
                            opportunity = updated,
                            showFollowUpDialog = false
                        ) 
                    }
                } else {
                    _uiState.update { 
                        it.copy(error = "Erro ao agendar follow-up: ${result.exceptionOrNull()?.message}") 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro inesperado: ${e.message}") 
                }
            }
        }
    }
    
    /**
     * Marca como ganho
     */
    fun markAsWon(
        finalValue: Double,
        notes: String? = null,
        userId: String = "current_user"
    ) {
        val currentOpportunity = _uiState.value.opportunity ?: return
        
        viewModelScope.launch {
            try {
                val result = opportunityRepository.markAsWon(
                    opportunityId = currentOpportunity.id,
                    finalValue = finalValue,
                    notes = notes
                )
                
                if (result.isSuccess) {
                    val updated = currentOpportunity.copy(
                        stage = OpportunityStage.WON,
                        estimatedValue = finalValue,
                        probability = 100,
                        modifiedBy = userId,
                        updatedAt = System.currentTimeMillis().toString()
                    )
                    _uiState.update { 
                        it.copy(
                            opportunity = updated,
                            showWonDialog = false
                        ) 
                    }
                } else {
                    _uiState.update { 
                        it.copy(error = "Erro ao marcar como ganho: ${result.exceptionOrNull()?.message}") 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro inesperado: ${e.message}") 
                }
            }
        }
    }
    
    /**
     * Marca como perdido
     */
    fun markAsLost(
        reason: String,
        userId: String = "current_user"
    ) {
        val currentOpportunity = _uiState.value.opportunity ?: return
        
        viewModelScope.launch {
            try {
                val result = opportunityRepository.markAsLost(
                    opportunityId = currentOpportunity.id,
                    reason = reason
                )
                
                if (result.isSuccess) {
                    val updated = currentOpportunity.copy(
                        stage = OpportunityStage.LOST,
                        probability = 0,
                        modifiedBy = userId,
                        updatedAt = System.currentTimeMillis().toString()
                    )
                    _uiState.update { 
                        it.copy(
                            opportunity = updated,
                            showLostDialog = false
                        ) 
                    }
                } else {
                    _uiState.update { 
                        it.copy(error = "Erro ao marcar como perdido: ${result.exceptionOrNull()?.message}") 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro inesperado: ${e.message}") 
                }
            }
        }
    }
    
    /**
     * Adiciona tarefa
     */
    fun addTask(
        task: String,
        userId: String = "current_user"
    ) {
        val currentOpportunity = _uiState.value.opportunity ?: return
        
        viewModelScope.launch {
            try {
                val updatedTasks = currentOpportunity.tasks.toMutableList()
                updatedTasks.add(task)
                
                val updated = currentOpportunity.copy(
                    tasks = updatedTasks,
                    modifiedBy = userId,
                    updatedAt = System.currentTimeMillis().toString()
                )
                
                opportunityRepository.updateOpportunity(updated).onSuccess {
                    _uiState.update { it.copy(opportunity = updated) }
                }.onFailure { error ->
                    _uiState.update { 
                        it.copy(error = "Erro ao adicionar tarefa: ${error.message}") 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro inesperado: ${e.message}") 
                }
            }
        }
    }
    
    /**
     * Remove tarefa
     */
    fun removeTask(
        task: String,
        userId: String = "current_user"
    ) {
        val currentOpportunity = _uiState.value.opportunity ?: return
        
        viewModelScope.launch {
            try {
                val updatedTasks = currentOpportunity.tasks.toMutableList()
                updatedTasks.remove(task)
                
                val updated = currentOpportunity.copy(
                    tasks = updatedTasks,
                    modifiedBy = userId,
                    updatedAt = System.currentTimeMillis().toString()
                )
                
                opportunityRepository.updateOpportunity(updated).onSuccess {
                    _uiState.update { it.copy(opportunity = updated) }
                }.onFailure { error ->
                    _uiState.update { 
                        it.copy(error = "Erro ao remover tarefa: ${error.message}") 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro inesperado: ${e.message}") 
                }
            }
        }
    }
    
    // ==================== CONTROLE DE DIÁLOGOS ====================
    
    fun showEditDialog() {
        _uiState.update { it.copy(showEditDialog = true) }
    }
    
    fun hideEditDialog() {
        _uiState.update { it.copy(showEditDialog = false) }
    }
    
    fun showFollowUpDialog() {
        _uiState.update { it.copy(showFollowUpDialog = true) }
    }
    
    fun hideFollowUpDialog() {
        _uiState.update { it.copy(showFollowUpDialog = false) }
    }
    
    fun showWonDialog() {
        _uiState.update { it.copy(showWonDialog = true) }
    }
    
    fun hideWonDialog() {
        _uiState.update { it.copy(showWonDialog = false) }
    }
    
    fun showLostDialog() {
        _uiState.update { it.copy(showLostDialog = true) }
    }
    
    fun hideLostDialog() {
        _uiState.update { it.copy(showLostDialog = false) }
    }
    
    // ==================== AÇÕES GERAIS ====================
    
    /**
     * Atualiza dados
     */
    fun refresh() {
        val currentOpportunity = _uiState.value.opportunity
        currentOpportunity?.let { loadOpportunity(it.id) }
    }
    
    /**
     * Limpa mensagem de erro
     */
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
    
    /**
     * Navegação para tela de edição
     */
    fun navigateToEdit() {
        val currentOpportunity = _uiState.value.opportunity
        currentOpportunity?.let { opp ->
            _uiState.update { it.copy(navigationEvent = NavigationEvent.EditOpportunity(opp)) }
        }
    }
    
    /**
     * Navegação para detalhes do lead
     */
    fun navigateToLead() {
        val currentOpportunity = _uiState.value.opportunity
        currentOpportunity?.let { opp ->
            _uiState.update { it.copy(navigationEvent = NavigationEvent.LeadDetails(opp.leadId)) }
        }
    }
    
    /**
     * Navegação para detalhes da propriedade
     */
    fun navigateToProperty() {
        val currentOpportunity = _uiState.value.opportunity
        currentOpportunity?.propertyId?.let { propertyId ->
            _uiState.update { it.copy(navigationEvent = NavigationEvent.PropertyDetails(propertyId)) }
        }
    }
    
    /**
     * Limpa evento de navegação
     */
    fun clearNavigationEvent() {
        _uiState.update { it.copy(navigationEvent = null) }
    }
}

// ==================== DATA CLASSES ====================

/**
 * Estado da UI de detalhes da oportunidade
 */
data class OpportunityDetailUiState(
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val isMovingStage: Boolean = false,
    val error: String? = null,
    
    // Dados principais
    val opportunity: Opportunity? = null,
    val dealHistory: List<DealHistory> = emptyList(),
    
    // Controles de diálogo
    val showEditDialog: Boolean = false,
    val showFollowUpDialog: Boolean = false,
    val showWonDialog: Boolean = false,
    val showLostDialog: Boolean = false,
    
    // Navegação
    val navigationEvent: NavigationEvent? = null
)

/**
 * Eventos de navegação
 */
sealed class NavigationEvent {
    data class EditOpportunity(val opportunity: Opportunity) : NavigationEvent()
    data class LeadDetails(val leadId: String) : NavigationEvent()
    data class PropertyDetails(val propertyId: String) : NavigationEvent()
}