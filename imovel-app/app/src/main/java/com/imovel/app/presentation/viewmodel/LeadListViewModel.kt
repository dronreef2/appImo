package com.imovel.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imovel.app.domain.model.Lead
import com.imovel.app.domain.model.LeadSource
import com.imovel.app.domain.model.LeadStatus
import com.imovel.app.domain.repository.LeadRepository
import com.imovel.app.domain.repository.LeadSortBy
import com.imovel.app.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

/**
 * ViewModel para a tela de listagem de leads
 * Gerencia estado da UI, filtros, busca e operações de lead
 */
@HiltViewModel
class LeadListViewModel @Inject constructor(
    private val leadRepository: LeadRepository
) : ViewModel() {
    
    private val _state = MutableStateFlow(LeadListState())
    val state: StateFlow<LeadListState> = _state.asStateFlow()
    
    private val _event = MutableSharedFlow<LeadListEvent>()
    val event: SharedFlow<LeadListEvent> = _event.asSharedFlow()
    
    init {
        // Observa mudanças nos leads
        observeLeadChanges()
        
        // Verifica follow-ups pendentes
        observeFollowUpReminders()
    }
    
    // ===== OBSERVAÇÃO DE DADOS =====
    
    private fun observeLeadChanges() {
        viewModelScope.launch {
            combine(
                leadRepository.getAllLeads(),
                _state.map { it.searchQuery }.debounce(300),
                _state.map { it.filters },
                _state.map { it.sortOption },
                _state.map { it.sortAscending }
            ) { leads, searchQuery, filters, sortBy, ascending ->
                filterAndSortLeads(leads, searchQuery, filters, sortBy, ascending)
            }.collect { filteredLeads ->
                _state.update { currentState ->
                    currentState.copy(
                        filteredLeads = filteredLeads,
                        isLoading = false,
                        error = null
                    )
                }
            }
        }
    }
    
    private fun observeFollowUpReminders() {
        viewModelScope.launch {
            leadRepository.getLeadsNeedingFollowUp().collect { pendingLeads ->
                if (pendingLeads.isNotEmpty()) {
                    _event.emit(LeadListEvent.ShowFollowUpReminder(pendingLeads))
                }
            }
        }
    }
    
    // ===== OPERAÇÕES DE BUSCA E FILTRO =====
    
    fun updateSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }
    
    fun clearSearch() {
        _state.update { it.copy(searchQuery = "") }
    }
    
    fun updateFilters(filters: LeadFilters) {
        _state.update { it.copy(filters = filters) }
    }
    
    fun clearFilters() {
        _state.update { it.copy(filters = LeadFilters()) }
    }
    
    fun updateSorting(sortBy: LeadSortBy, ascending: Boolean = false) {
        _state.update { 
            it.copy(
                sortOption = sortBy,
                sortAscending = ascending
            )
        }
    }
    
    // ===== OPERAÇÕES DE LEADS =====
    
    fun toggleFavorite(leadId: String) {
        viewModelScope.launch {
            try {
                val currentState = _state.value
                val lead = currentState.filteredLeads.find { it.id == leadId }
                if (lead != null) {
                    val updatedLead = lead.copy(isFavorite = !lead.isFavorite)
                    leadRepository.updateLead(updatedLead)
                }
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro ao favoritar lead: ${e.message}"))
            }
        }
    }
    
    fun updateStatus(leadId: String, newStatus: LeadStatus) {
        viewModelScope.launch {
            try {
                val result = leadRepository.updateLeadStatus(leadId, newStatus)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadListEvent.ShowMessage("Status atualizado com sucesso"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadListEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro ao atualizar status: ${e.message}"))
            }
        }
    }
    
    fun assignToCorretor(leadId: String, corretorId: String) {
        viewModelScope.launch {
            try {
                val result = leadRepository.assignLeadToCorretor(leadId, corretorId)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadListEvent.ShowMessage("Lead atribuído com sucesso"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadListEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro ao atribuir lead: ${e.message}"))
            }
        }
    }
    
    fun convertToClient(leadId: String) {
        viewModelScope.launch {
            try {
                val result = leadRepository.convertToClient(leadId)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadListEvent.ShowMessage("Lead convertido para cliente!"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadListEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro ao converter lead: ${e.message}"))
            }
        }
    }
    
    fun deleteLead(leadId: String) {
        viewModelScope.launch {
            try {
                val result = leadRepository.deleteLead(leadId)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadListEvent.ShowMessage("Lead removido com sucesso"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadListEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro ao remover lead: ${e.message}"))
            }
        }
    }
    
    fun markAsLost(leadId: String, reason: String = "") {
        viewModelScope.launch {
            try {
                // Atualiza status para perdido
                leadRepository.updateLeadStatus(leadId, LeadStatus.PERDIDO)
                _event.emit(LeadListEvent.ShowMessage("Lead marcado como perdido"))
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro ao marcar como perdido: ${e.message}"))
            }
        }
    }
    
    // ===== OPERAÇÕES DE FOLLOW-UP =====
    
    fun scheduleFollowUp(leadId: String, date: Long, note: String) {
        viewModelScope.launch {
            try {
                val result = leadRepository.scheduleFollowUp(leadId, date, note)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadListEvent.ShowMessage("Follow-up agendado com sucesso"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadListEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro ao agendar follow-up: ${e.message}"))
            }
        }
    }
    
    // ===== ESTATÍSTICAS =====
    
    fun refreshStatistics() {
        viewModelScope.launch {
            try {
                val currentTime = System.currentTimeMillis()
                val weekAgo = currentTime - (7L * 24 * 60 * 60 * 1000)
                
                val result = leadRepository.getLeadStats(weekAgo, currentTime)
                when (result) {
                    is Result.Success -> {
                        _state.update { it.copy(statistics = result.data) }
                    }
                    is Result.Error -> {
                        _event.emit(LeadListEvent.ShowError("Erro ao carregar estatísticas: ${result.message}"))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro ao carregar estatísticas: ${e.message}"))
            }
        }
    }
    
    // ===== SINCRONIZAÇÃO =====
    
    fun syncData() {
        viewModelScope.launch {
            try {
                _state.update { it.copy(isSyncing = true) }
                
                val result = leadRepository.syncWithFirebase()
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadListEvent.ShowMessage("Dados sincronizados com sucesso"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadListEvent.ShowError("Erro na sincronização: ${result.message}"))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadListEvent.ShowError("Erro na sincronização: ${e.message}"))
            } finally {
                _state.update { it.copy(isSyncing = false) }
            }
        }
    }
    
    // ===== MÉTODOS AUXILIARES =====
    
    private fun filterAndSortLeads(
        leads: List<Lead>,
        searchQuery: String,
        filters: LeadFilters,
        sortBy: LeadSortBy,
        ascending: Boolean
    ): List<Lead> {
        var filteredLeads = leads
        
        // Filtro por texto
        if (searchQuery.isNotEmpty()) {
            val query = searchQuery.lowercase()
            filteredLeads = filteredLeads.filter { lead ->
                lead.name.lowercase().contains(query) ||
                lead.email.lowercase().contains(query) ||
                lead.phone.contains(query) ||
                lead.notes.lowercase().contains(query) ||
                lead.address.lowercase().contains(query)
            }
        }
        
        // Filtro por status
        filters.status?.let { status ->
            filteredLeads = filteredLeads.filter { it.status == status }
        }
        
        // Filtro por fonte
        filters.source?.let { source ->
            filteredLeads = filteredLeads.filter { it.source == source }
        }
        
        // Filtro por corretor
        filters.corretorId?.let { corretorId ->
            filteredLeads = filteredLeads.filter { it.corretorId == corretorId }
        }
        
        // Filtro por favorito
        filters.onlyFavorites?.let { onlyFavorites ->
            if (onlyFavorites) {
                filteredLeads = filteredLeads.filter { it.isFavorite }
            }
        }
        
        // Filtro por prioridade
        filters.onlyPriority?.let { onlyPriority ->
            if (onlyPriority) {
                filteredLeads = filteredLeads.filter { it.isPriority }
            }
        }
        
        // Filtro por score
        filters.scoreMin?.let { minScore ->
            filteredLeads = filteredLeads.filter { it.score >= minScore }
        }
        
        filters.scoreMax?.let { maxScore ->
            filteredLeads = filteredLeads.filter { it.score <= maxScore }
        }
        
        // Ordenação
        filteredLeads = when (sortBy) {
            LeadSortBy.DATE_CREATED -> if (ascending) {
                filteredLeads.sortedBy { it.createdAt }
            } else {
                filteredLeads.sortedByDescending { it.createdAt }
            }
            LeadSortBy.DATE_UPDATED -> if (ascending) {
                filteredLeads.sortedBy { it.updatedAt }
            } else {
                filteredLeads.sortedByDescending { it.updatedAt }
            }
            LeadSortBy.NAME -> if (ascending) {
                filteredLeads.sortedBy { it.name }
            } else {
                filteredLeads.sortedByDescending { it.name }
            }
            LeadSortBy.SCORE -> if (ascending) {
                filteredLeads.sortedBy { it.score }
            } else {
                filteredLeads.sortedByDescending { it.score }
            }
            LeadSortBy.STATUS -> if (ascending) {
                filteredLeads.sortedBy { it.status.name }
            } else {
                filteredLeads.sortedByDescending { it.status.name }
            }
            LeadSortBy.SOURCE -> if (ascending) {
                filteredLeads.sortedBy { it.source.name }
            } else {
                filteredLeads.sortedByDescending { it.source.name }
            }
            LeadSortBy.CORRETOR -> if (ascending) {
                filteredLeads.sortedBy { it.corretorName }
            } else {
                filteredLeads.sortedByDescending { it.corretorName }
            }
        }
        
        return filteredLeads
    }
}

// ===== DATA CLASSES =====

data class LeadListState(
    val allLeads: List<Lead> = emptyList(),
    val filteredLeads: List<Lead> = emptyList(),
    val searchQuery: String = "",
    val filters: LeadFilters = LeadFilters(),
    val sortOption: LeadSortBy = LeadSortBy.DATE_UPDATED,
    val sortAscending: Boolean = false,
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val error: String? = null,
    val statistics: com.imovel.app.domain.repository.LeadStatistics? = null,
    val showFilters: Boolean = false,
    val selectedLeads: Set<String> = emptySet(),
    val selectMode: Boolean = false
)

data class LeadFilters(
    val status: LeadStatus? = null,
    val source: LeadSource? = null,
    val corretorId: String? = null,
    val scoreMin: Int? = null,
    val scoreMax: Int? = null,
    val onlyFavorites: Boolean? = null,
    val onlyPriority: Boolean? = null,
    val dateRange: Pair<Long, Long>? = null
)

sealed class LeadListEvent {
    data class ShowMessage(val message: String) : LeadListEvent()
    data class ShowError(val message: String) : LeadListEvent()
    data class NavigateToDetail(val leadId: String) : LeadListEvent()
    data class NavigateToForm(val leadId: String? = null) : LeadListEvent()
    data class ShowFollowUpReminder(val leads: List<Lead>) : LeadListEvent()
    data class ConfirmDelete(val leadId: String, val leadName: String) : LeadListEvent()
    data class ShowConversionDialog(val leadId: String, val leadName: String) : LeadListEvent()
    data class ShowStatusChangeDialog(val leadId: String, val leadName: String) : LeadListEvent()
}