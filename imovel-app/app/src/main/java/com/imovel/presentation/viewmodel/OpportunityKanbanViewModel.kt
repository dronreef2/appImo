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
 * ViewModel para tela principal do Funil de Vendas (Kanban)
 * Gerencia estado de todas as oportunidades organizadas por etapa
 */
@HiltViewModel
class OpportunityKanbanViewModel @Inject constructor(
    private val opportunityRepository: OpportunityRepository
) : ViewModel() {
    
    // ==================== ESTADO PRINCIPAL ====================
    
    private val _uiState = MutableStateFlow(OpportunityKanbanUiState())
    val uiState: StateFlow<OpportunityKanbanUiState> = _uiState.asStateFlow()
    
    // Estados derivados para cada coluna do Kanban
    val prospectingStage = _uiState.map { it.opportunitiesByStage[OpportunityStage.PROSPECTING] }
        .distinctUntilChanged()
    
    val qualificationStage = _uiState.map { it.opportunitiesByStage[OpportunityStage.QUALIFICATION] }
        .distinctUntilChanged()
    
    val proposalStage = _uiState.map { it.opportunitiesByStage[OpportunityStage.PROPOSAL] }
        .distinctUntilChanged()
    
    val negotiationStage = _uiState.map { it.opportunitiesByStage[OpportunityStage.NEGOTIATION] }
        .distinctUntilChanged()
    
    val closingStage = _uiState.map { it.opportunitiesByStage[OpportunityStage.CLOSING] }
        .distinctUntilChanged()
    
    val wonStage = _uiState.map { it.opportunitiesByStage[OpportunityStage.WON] }
        .distinctUntilChanged()
    
    // ==================== INICIALIZAÇÃO ====================
    
    init {
        loadOpportunities()
        loadRealTimeMetrics()
        loadPipelineStats()
    }
    
    // ==================== CARREGAMENTO DE DADOS ====================
    
    /**
     * Carrega todas as oportunidades para o Kanban
     */
    private fun loadOpportunities() {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true, error = null) }
                
                opportunityRepository.getAllOpportunities()
                    .collect { opportunities ->
                        val groupedOpportunities = opportunities.groupBy { it.stage }
                            .mapValues { it.value.sortedByDescending { opp -> opp.score } }
                        
                        _uiState.update { state ->
                            state.copy(
                                opportunitiesByStage = groupedOpportunities,
                                isLoading = false,
                                error = null
                            )
                        }
                    }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        error = "Erro ao carregar oportunidades: ${e.message}"
                    )
                }
            }
        }
    }
    
    /**
     * Carrega métricas em tempo real
     */
    private fun loadRealTimeMetrics() {
        viewModelScope.launch {
            try {
                opportunityRepository.getRealtimeMetrics()
                    .collect { metrics ->
                        _uiState.update { it.copy(realTimeMetrics = metrics) }
                    }
            } catch (e: Exception) {
                // Log error silently
            }
        }
    }
    
    /**
     * Carrega estatísticas do pipeline
     */
    private fun loadPipelineStats() {
        viewModelScope.launch {
            try {
                opportunityRepository.getRealTimePipelineStats()
                    .collect { stats ->
                        _uiState.update { it.copy(pipelineStats = stats) }
                    }
            } catch (e: Exception) {
                // Log error silently
            }
        }
    }
    
    // ==================== AÇÕES DE USUÁRIO ====================
    
    /**
     * Move oportunidade entre etapas (drag & drop)
     */
    fun moveOpportunityToStage(
        opportunityId: String,
        newStage: OpportunityStage,
        userId: String = "current_user" // TODO: Pegar do auth
    ) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isMovingOpportunity = true) }
                
                val result = opportunityRepository.moveOpportunityToStage(
                    opportunityId = opportunityId,
                    newStage = newStage,
                    userId = userId
                )
                
                if (result.isFailure) {
                    _uiState.update { 
                        it.copy(
                            isMovingOpportunity = false,
                            error = "Erro ao mover oportunidade: ${result.exceptionOrNull()?.message}"
                        )
                    }
                } else {
                    _uiState.update { it.copy(isMovingOpportunity = false) }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isMovingOpportunity = false,
                        error = "Erro inesperado: ${e.message}"
                    )
                }
            }
        }
    }
    
    /**
     * Atualiza probabilidade da oportunidade
     */
    fun updateOpportunityProbability(
        opportunityId: String,
        newProbability: Int,
        userId: String = "current_user"
    ) {
        viewModelScope.launch {
            try {
                val opportunity = opportunityRepository.getOpportunityById(opportunityId).getOrNull()
                opportunity?.let { opp ->
                    val updated = opp.copy(
                        probability = newProbability,
                        modifiedBy = userId,
                        updatedAt = System.currentTimeMillis().toString()
                    )
                    
                    opportunityRepository.updateOpportunity(updated)
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro ao atualizar probabilidade: ${e.message}") 
                }
            }
        }
    }
    
    /**
     * Agenda follow-up
     */
    fun scheduleFollowUp(
        opportunityId: String,
        followUpDate: String,
        notes: String,
        userId: String = "current_user"
    ) {
        viewModelScope.launch {
            try {
                val result = opportunityRepository.scheduleFollowUp(
                    opportunityId = opportunityId,
                    followUpDate = followUpDate,
                    notes = notes
                )
                
                if (result.isFailure) {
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
     * Marca oportunidade como ganha
     */
    fun markAsWon(
        opportunityId: String,
        finalValue: Double,
        notes: String? = null,
        userId: String = "current_user"
    ) {
        viewModelScope.launch {
            try {
                val result = opportunityRepository.markAsWon(
                    opportunityId = opportunityId,
                    finalValue = finalValue,
                    notes = notes
                )
                
                if (result.isFailure) {
                    _uiState.update { 
                        it.copy(error = "Erro ao marcar como ganha: ${result.exceptionOrNull()?.message}") 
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
     * Marca oportunidade como perdida
     */
    fun markAsLost(
        opportunityId: String,
        reason: String,
        userId: String = "current_user"
    ) {
        viewModelScope.launch {
            try {
                val result = opportunityRepository.markAsLost(
                    opportunityId = opportunityId,
                    reason = reason
                )
                
                if (result.isFailure) {
                    _uiState.update { 
                        it.copy(error = "Erro ao marcar como perdida: ${result.exceptionOrNull()?.message}") 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro inesperado: ${e.message}") 
                }
            }
        }
    }
    
    // ==================== BUSCA E FILTROS ====================
    
    /**
     * Atualiza filtros do Kanban
     */
    fun updateFilters(
        searchQuery: String? = null,
        stages: List<OpportunityStage>? = null,
        realtorId: String? = null,
        minValue: Double? = null,
        maxValue: Double? = null
    ) {
        _uiState.update { state ->
            state.copy(
                searchQuery = searchQuery ?: state.searchQuery,
                filterStages = stages ?: state.filterStages,
                selectedRealtorId = realtorId ?: state.selectedRealtorId,
                minValueFilter = minValue ?: state.minValueFilter,
                maxValueFilter = maxValue ?: state.maxValueFilter
            )
        }
        
        // Recarregar com novos filtros
        reloadWithFilters()
    }
    
    /**
     * Recarrega oportunidades com filtros aplicados
     */
    private fun reloadWithFilters() {
        viewModelScope.launch {
            try {
                val currentState = _uiState.value
                
                opportunityRepository.getFilteredOpportunities(
                    stages = currentState.filterStages,
                    realtorId = currentState.selectedRealtorId,
                    minValue = currentState.minValueFilter,
                    maxValue = currentState.maxValueFilter
                ).collect { opportunities ->
                    val filtered = if (currentState.searchQuery.isNotBlank()) {
                        opportunities.filter { 
                            it.title.contains(currentState.searchQuery, ignoreCase = true) ||
                            it.description?.contains(currentState.searchQuery, ignoreCase = true) == true
                        }
                    } else {
                        opportunities
                    }
                    
                    val groupedOpportunities = filtered.groupBy { it.stage }
                        .mapValues { it.value.sortedByDescending { opp -> opp.score } }
                    
                    _uiState.update { it.copy(opportunitiesByStage = groupedOpportunities) }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro ao aplicar filtros: ${e.message}") 
                }
            }
        }
    }
    
    /**
     * Limpa filtros
     */
    fun clearFilters() {
        _uiState.update { state ->
            state.copy(
                searchQuery = "",
                filterStages = emptyList(),
                selectedRealtorId = null,
                minValueFilter = null,
                maxValueFilter = null
            )
        }
        loadOpportunities()
    }
    
    // ==================== RELATÓRIOS E MÉTRICAS ====================
    
    /**
     * Atualiza período para relatórios
     */
    fun updateReportPeriod(period: String) {
        _uiState.update { it.copy(selectedReportPeriod = period) }
        loadReportData(period)
    }
    
    /**
     * Carrega dados de relatório
     */
    private fun loadReportData(period: String) {
        viewModelScope.launch {
            try {
                // Carregar métricas
                opportunityRepository.getSalesMetrics(period).onSuccess { metrics ->
                    _uiState.update { it.copy(reportMetrics = metrics) }
                }
                
                // Carregar taxa de conversão
                opportunityRepository.getConversionRates(period).onSuccess { conversionRates ->
                    _uiState.update { it.copy(conversionRates = conversionRates) }
                }
                
                // Carregar analytics de etapa
                opportunityRepository.getStageTimeAnalytics(period).onSuccess { stageTimes ->
                    _uiState.update { it.copy(stageTimeAnalytics = stageTimes) }
                }
                
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "Erro ao carregar relatórios: ${e.message}") 
                }
            }
        }
    }
    
    // ==================== AÇÕES GERAIS ====================
    
    /**
     * Atualiza dados (pull to refresh)
     */
    fun refresh() {
        loadOpportunities()
        loadRealTimeMetrics()
        loadPipelineStats()
        
        val currentPeriod = _uiState.value.selectedReportPeriod
        loadReportData(currentPeriod)
    }
    
    /**
     * Limpa mensagem de erro
     */
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
    
    /**
     * Sincroniza com Firebase
     */
    fun syncWithFirebase() {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isSyncing = true) }
                
                val result = opportunityRepository.syncOpportunities()
                
                _uiState.update { it.copy(isSyncing = false) }
                
                if (result.isFailure) {
                    _uiState.update { 
                        it.copy(error = "Erro na sincronização: ${result.exceptionOrNull()?.message}") 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isSyncing = false,
                        error = "Erro inesperado na sincronização: ${e.message}"
                    ) 
                }
            }
        }
    }
}

// ==================== DATA CLASSES ====================

/**
 * Estado da UI do Kanban
 */
data class OpportunityKanbanUiState(
    val isLoading: Boolean = false,
    val isMovingOpportunity: Boolean = false,
    val isSyncing: Boolean = false,
    val error: String? = null,
    
    // Dados principais
    val opportunitiesByStage: Map<OpportunityStage, List<Opportunity>> = emptyMap(),
    
    // Filtros
    val searchQuery: String = "",
    val filterStages: List<OpportunityStage> = emptyList(),
    val selectedRealtorId: String? = null,
    val minValueFilter: Double? = null,
    val maxValueFilter: Double? = null,
    
    // Métricas e relatórios
    val realTimeMetrics: SalesMetrics? = null,
    val pipelineStats: Map<OpportunityStage, Int> = emptyMap(),
    val reportMetrics: SalesMetrics? = null,
    val conversionRates: Map<OpportunityStage, Double> = emptyMap(),
    val stageTimeAnalytics: Map<OpportunityStage, Double> = emptyMap(),
    val selectedReportPeriod: String = "30d"
)