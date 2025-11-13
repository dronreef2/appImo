package com.imovel.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imovel.domain.model.*
import com.imovel.domain.repository.OpportunityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel para formulário de criação/edição de Oportunidade
 * Gerencia validação, persistência e lógica de negócio
 */
@HiltViewModel
class OpportunityFormViewModel @Inject constructor(
    private val opportunityRepository: OpportunityRepository
) : ViewModel() {
    
    // ==================== ESTADO PRINCIPAL ====================
    
    private val _uiState = MutableStateFlow(OpportunityFormUiState())
    val uiState: StateFlow<OpportunityFormUiState> = _uiState.asStateFlow()
    
    // Estados derivados para validação
    val isFormValid = _uiState.map { it.validationErrors.isEmpty() }
    val isTitleValid = _uiState.map { it.validationErrors["title"] == null }
    val isEstimatedValueValid = _uiState.map { it.validationErrors["estimatedValue"] == null }
    val isLeadIdValid = _uiState.map { it.validationErrors["leadId"] == null }
    val isRealtorIdValid = _uiState.map { it.validationErrors["assignedRealtorId"] == null }
    
    // ==================== INICIALIZAÇÃO ====================
    
    init {
        // Inicializar com dados padrão
        initializeForm()
    }
    
    /**
     * Inicializa formulário com valores padrão
     */
    private fun initializeForm() {
        val defaultOpportunity = Opportunity(
            id = "",
            title = "",
            description = null,
            leadId = "",
            propertyId = null,
            assignedRealtorId = "current_user", // TODO: Pegar do auth
            estimatedValue = 0.0,
            probability = 30,
            stage = OpportunityStage.PROSPECTING,
            dealType = DealType.SALE,
            priority = OpportunityPriority.MEDIUM,
            score = 0,
            isActive = true,
            createdAt = System.currentTimeMillis().toString(),
            updatedAt = System.currentTimeMillis().toString(),
            createdBy = "current_user",
            source = "MANUAL"
        )
        
        _uiState.value = _uiState.value.copy(
            currentOpportunity = defaultOpportunity,
            isEditMode = false
        )
    }
    
    // ==================== ATUALIZAÇÃO DE CAMPOS ====================
    
    /**
     * Atualiza título da oportunidade
     */
    fun updateTitle(title: String) {
        updateOpportunity { it.copy(title = title) }
        validateField("title", title)
    }
    
    /**
     * Atualiza descrição
     */
    fun updateDescription(description: String) {
        updateOpportunity { it.copy(description = description.ifBlank { null }) }
    }
    
    /**
     * Atualiza ID do lead
     */
    fun updateLeadId(leadId: String) {
        updateOpportunity { it.copy(leadId = leadId) }
        validateField("leadId", leadId)
    }
    
    /**
     * Atualiza ID da propriedade
     */
    fun updatePropertyId(propertyId: String) {
        updateOpportunity { it.copy(propertyId = propertyId.ifBlank { null }) }
    }
    
    /**
     * Atualiza valor estimado
     */
    fun updateEstimatedValue(value: Double) {
        updateOpportunity { it.copy(estimatedValue = value) }
        validateField("estimatedValue", value)
    }
    
    /**
     * Atualiza probabilidade de conversão
     */
    fun updateProbability(probability: Int) {
        updateOpportunity { it.copy(probability = probability.coerceIn(0, 100)) }
        // Recalcular score baseado na nova probabilidade
        recalculateScore()
    }
    
    /**
     * Atualiza etapa da oportunidade
     */
    fun updateStage(stage: OpportunityStage) {
        updateOpportunity { it.copy(stage = stage) }
        // Ajustar probabilidade baseado na etapa
        adjustProbabilityForStage(stage)
        recalculateScore()
    }
    
    /**
     * Atualiza tipo de negócio
     */
    fun updateDealType(dealType: DealType) {
        updateOpportunity { it.copy(dealType = dealType) }
        recalculateScore()
    }
    
    /**
     * Atualiza prioridade
     */
    fun updatePriority(priority: OpportunityPriority) {
        updateOpportunity { it.copy(priority = priority) }
        recalculateScore()
    }
    
    /**
     * Atualiza valor da comissão
     */
    fun updateCommission(commission: Double) {
        updateOpportunity { it.copy(commission = if (commission > 0) commission else null) }
    }
    
    /**
     * Atualiza impostos
     */
    fun updateTax(tax: Double) {
        updateOpportunity { it.copy(tax = if (tax > 0) tax else null) }
    }
    
    /**
     * Atualiza data de fechamento esperada
     */
    fun updateExpectedCloseDate(date: String) {
        updateOpportunity { it.copy(expectedCloseDate = date.ifBlank { null }) }
    }
    
    /**
     * Atualiza necessidade de financiamento
     */
    fun updateFinancingNeeded(needed: Boolean) {
        updateOpportunity { it.copy(financingNeeded = needed) }
        if (!needed) {
            updateOpportunity { it.copy(financingAmount = null) }
        }
        recalculateScore()
    }
    
    /**
     * Atualiza valor do financiamento
     */
    fun updateFinancingAmount(amount: Double) {
        updateOpportunity { it.copy(financingAmount = if (amount > 0) amount else null) }
    }
    
    /**
     * Atualiza status da documentação
     */
    fun updateDocumentationReady(ready: Boolean) {
        updateOpportunity { it.copy(documentationReady = ready) }
        recalculateScore()
    }
    
    /**
     * Atualiza notas internas
     */
    fun updateInternalNotes(notes: String) {
        updateOpportunity { it.copy(internalNotes = notes.ifBlank { null }) }
    }
    
    /**
     * Atualiza notas públicas
     */
    fun updatePublicNotes(notes: String) {
        updateOpportunity { it.copy(publicNotes = notes.ifBlank { null }) }
    }
    
    // ==================== VALIDAÇÃO ====================
    
    /**
     * Valida campo específico
     */
    private fun validateField(fieldName: String, value: Any) {
        val validationErrors = _uiState.value.validationErrors.toMutableMap()
        
        when (fieldName) {
            "title" -> {
                validationErrors.remove(fieldName)
                if (value !is String || value.isBlank()) {
                    validationErrors[fieldName] = "Título é obrigatório"
                }
            }
            "leadId" -> {
                validationErrors.remove(fieldName)
                if (value !is String || value.isBlank()) {
                    validationErrors[fieldName] = "Lead é obrigatório"
                }
            }
            "estimatedValue" -> {
                validationErrors.remove(fieldName)
                if (value !is Double || value <= 0) {
                    validationErrors[fieldName] = "Valor estimado deve ser maior que zero"
                }
            }
        }
        
        _uiState.value = _uiState.value.copy(validationErrors = validationErrors)
    }
    
    /**
     * Valida formulário completo
     */
    private fun validateForm(): Boolean {
        val currentOpportunity = _uiState.value.currentOpportunity
        val validationErrors = mutableMapOf<String, String>()
        
        // Validar campos obrigatórios
        if (currentOpportunity.title.isBlank()) {
            validationErrors["title"] = "Título é obrigatório"
        }
        
        if (currentOpportunity.leadId.isBlank()) {
            validationErrors["leadId"] = "Lead é obrigatório"
        }
        
        if (currentOpportunity.estimatedValue <= 0) {
            validationErrors["estimatedValue"] = "Valor estimado deve ser maior que zero"
        }
        
        if (currentOpportunity.assignedRealtorId.isBlank()) {
            validationErrors["assignedRealtorId"] = "Corretor é obrigatório"
        }
        
        _uiState.value = _uiState.value.copy(validationErrors = validationErrors)
        return validationErrors.isEmpty()
    }
    
    // ==================== LÓGICA DE NEGÓCIO ====================
    
    /**
     * Recalcula score da oportunidade baseado nos dados atuais
     */
    private fun recalculateScore() {
        val opportunity = _uiState.value.currentOpportunity
        val newScore = calculateOpportunityScore(opportunity)
        updateOpportunity { it.copy(score = newScore) }
    }
    
    /**
     * Ajusta probabilidade baseado na etapa
     */
    private fun adjustProbabilityForStage(stage: OpportunityStage) {
        val newProbability = when (stage) {
            OpportunityStage.PROSPECTING -> 10
            OpportunityStage.QUALIFICATION -> 30
            OpportunityStage.PROPOSAL -> 60
            OpportunityStage.NEGOTIATION -> 80
            OpportunityStage.CLOSING -> 90
            OpportunityStage.WON -> 100
            OpportunityStage.LOST -> 0
        }
        
        updateOpportunity { it.copy(probability = newProbability) }
    }
    
    /**
     * Calcula score da oportunidade
     */
    private fun calculateOpportunityScore(opportunity: Opportunity): Int {
        var score = 0
        
        // Score baseado no valor
        score += when {
            opportunity.estimatedValue >= 1000000 -> 30
            opportunity.estimatedValue >= 500000 -> 20
            opportunity.estimatedValue >= 200000 -> 15
            opportunity.estimatedValue >= 100000 -> 10
            else -> 5
        }
        
        // Score baseado na probabilidade
        score += (opportunity.probability * 0.3).toInt()
        
        // Score baseado no estágio
        score += when (opportunity.stage) {
            OpportunityStage.PROSPECTING -> 5
            OpportunityStage.QUALIFICATION -> 10
            OpportunityStage.PROPOSAL -> 15
            OpportunityStage.NEGOTIATION -> 20
            OpportunityStage.CLOSING -> 25
            OpportunityStage.WON -> 30
            OpportunityStage.LOST -> 0
        }
        
        // Score baseado em dados completos
        if (opportunity.propertyId != null) score += 10
        if (opportunity.financingAmount != null) score += 5
        if (opportunity.documentationReady) score += 5
        if (opportunity.internalNotes?.isNotEmpty() == true) score += 5
        
        return score.coerceIn(0, 100)
    }
    
    /**
     * Helper para atualizar oportunidade
     */
    private fun updateOpportunity(block: (Opportunity) -> Opportunity) {
        val current = _uiState.value.currentOpportunity
        val updated = block(current)
        _uiState.value = _uiState.value.copy(currentOpportunity = updated)
    }
    
    // ==================== PERSISTÊNCIA ====================
    
    /**
     * Salva oportunidade
     */
    fun saveOpportunity() {
        if (!validateForm()) {
            _uiState.value = _uiState.value.copy(showValidationErrors = true)
            return
        }
        
        val currentOpportunity = _uiState.value.currentOpportunity
        
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isSaving = true, error = null)
                
                val result = if (_uiState.value.isEditMode) {
                    opportunityRepository.updateOpportunity(currentOpportunity)
                } else {
                    opportunityRepository.createOpportunity(currentOpportunity)
                }
                
                if (result.isSuccess) {
                    val opportunityId = result.getOrNull() ?: currentOpportunity.id
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        saveSuccess = true,
                        navigationEvent = NavigationEvent.SaveSuccess(opportunityId)
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        error = "Erro ao salvar: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = "Erro inesperado: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Carrega oportunidade para edição
     */
    fun loadOpportunityForEdit(opportunityId: String) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                
                opportunityRepository.getOpportunityById(opportunityId).onSuccess { opportunity ->
                    opportunity?.let { opp ->
                        _uiState.value = _uiState.value.copy(
                            currentOpportunity = opp,
                            isEditMode = true,
                            isLoading = false
                        )
                    }
                }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Erro ao carregar oportunidade: ${error.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Erro inesperado: ${e.message}"
                )
            }
        }
    }
    
    // ==================== CONVERSÃO DE LEADS ====================
    
    /**
     * Converte lead em oportunidade
     */
    fun convertFromLead(
        leadId: String,
        propertyId: String? = null,
        estimatedValue: Double,
        userId: String = "current_user"
    ) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isConverting = true)
                
                val result = opportunityRepository.convertLeadToOpportunity(
                    leadId = leadId,
                    propertyId = propertyId,
                    estimatedValue = estimatedValue,
                    userId = userId
                )
                
                if (result.isSuccess) {
                    val opportunityId = result.getOrNull()
                    _uiState.value = _uiState.value.copy(
                        isConverting = false,
                        navigationEvent = NavigationEvent.ConvertedFromLead(opportunityId ?: "")
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isConverting = false,
                        error = "Erro ao converter lead: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isConverting = false,
                    error = "Erro inesperado: ${e.message}"
                )
            }
        }
    }
    
    // ==================== AÇÕES GERAIS ====================
    
    /**
     * Limpa mensagem de erro
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    /**
     * Limpa evento de navegação
     */
    fun clearNavigationEvent() {
        _uiState.value = _uiState.value.copy(navigationEvent = null)
    }
    
    /**
     * Reseta formulário
     */
    fun resetForm() {
        initializeForm()
        _uiState.value = _uiState.value.copy(
            validationErrors = emptyMap(),
            showValidationErrors = false,
            error = null
        )
    }
    
    /**
     * Atualiza ID do corretor
     */
    fun updateRealtorId(realtorId: String) {
        updateOpportunity { it.copy(assignedRealtorId = realtorId) }
        validateField("assignedRealtorId", realtorId)
    }
}

// ==================== DATA CLASSES ====================

/**
 * Estado da UI do formulário
 */
data class OpportunityFormUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isConverting: Boolean = false,
    val isEditMode: Boolean = false,
    val error: String? = null,
    
    // Dados do formulário
    val currentOpportunity: Opportunity,
    val validationErrors: Map<String, String> = emptyMap(),
    val showValidationErrors: Boolean = false,
    val saveSuccess: Boolean = false,
    
    // Navegação
    val navigationEvent: NavigationEvent? = null
)

/**
 * Eventos de navegação do formulário
 */
sealed class NavigationEvent {
    data class SaveSuccess(val opportunityId: String) : NavigationEvent()
    data class ConvertedFromLead(val opportunityId: String) : NavigationEvent()
}