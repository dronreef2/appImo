package com.imovel.app.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imovel.app.domain.model.Interaction
import com.imovel.app.domain.model.InteractionType
import com.imovel.app.domain.model.Lead
import com.imovel.app.domain.model.LeadStatus
import com.imovel.app.domain.repository.LeadRepository
import com.imovel.app.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

/**
 * ViewModel para a tela de detalhes do lead
 * Gerencia estado da UI, interações, ações rápidas e histórico
 */
@HiltViewModel
class LeadDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val leadRepository: LeadRepository
) : ViewModel() {
    
    private val leadId: String = checkNotNull(savedStateHandle["leadId"])
    
    private val _state = MutableStateFlow(LeadDetailState())
    val state: StateFlow<LeadDetailState> = _state.asStateFlow()
    
    private val _event = MutableSharedFlow<LeadDetailEvent>()
    val event: SharedFlow<LeadDetailEvent> = _event.asSharedFlow()
    
    init {
        loadLead()
        observeLeadChanges()
        observeInteractions()
    }
    
    // ===== CARREGAMENTO DE DADOS =====
    
    private fun loadLead() {
        viewModelScope.launch {
            try {
                _state.update { it.copy(isLoading = true, error = null) }
                
                leadRepository.getLeadById(leadId).collect { lead ->
                    _state.update { currentState ->
                        currentState.copy(
                            lead = lead,
                            isLoading = false,
                            error = null
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = "Erro ao carregar lead") }
            }
        }
    }
    
    private fun observeLeadChanges() {
        viewModelScope.launch {
            leadRepository.getLeadById(leadId).collect { lead ->
                _state.update { currentState ->
                    currentState.copy(
                        lead = lead,
                        isLoading = false
                    )
                }
            }
        }
    }
    
    private fun observeInteractions() {
        viewModelScope.launch {
            leadRepository.getLeadInteractions(leadId).collect { interactions ->
                _state.update { currentState ->
                    currentState.copy(
                        interactions = interactions,
                        isInteractionsLoading = false
                    )
                }
            }
        }
    }
    
    // ===== AÇÕES RÁPIDAS =====
    
    fun callLead() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            if (lead.phone.isNotEmpty()) {
                _event.emit(LeadDetailEvent.MakePhoneCall(lead.phone))
            } else {
                _event.emit(LeadDetailEvent.ShowMessage("Telefone não informado"))
            }
        }
    }
    
    fun openWhatsApp() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            val whatsappNumber = if (lead.whatsapp.isNotEmpty()) {
                lead.whatsapp
            } else {
                // Remove caracteres especiais e adiciona código do país se necessário
                lead.phone.replace(Regex("[^0-9]"), "")
            }
            
            if (whatsappNumber.isNotEmpty()) {
                _event.emit(LeadDetailEvent.OpenWhatsApp(whatsappNumber))
            } else {
                _event.emit(LeadDetailEvent.ShowMessage("WhatsApp não disponível"))
            }
        }
    }
    
    fun sendEmail() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            if (lead.email.isNotEmpty()) {
                _event.emit(LeadDetailEvent.ComposeEmail(lead.email, lead.name))
            } else {
                _event.emit(LeadDetailEvent.ShowMessage("Email não informado"))
            }
        }
    }
    
    fun shareLead() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            val shareText = """
                ${lead.name}
                ${lead.phone}
                ${lead.email}
                
                Status: ${lead.getStatusDisplayName()}
                Fonte: ${lead.getSourceDisplayName()}
                Score: ${lead.score}/100
                
                ${lead.notes}
            """.trimIndent()
            
            _event.emit(LeadDetailEvent.ShareLead(shareText))
        }
    }
    
    fun openMap() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            if (lead.address.isNotEmpty()) {
                _event.emit(LeadDetailEvent.OpenMap(lead.address))
            } else {
                _event.emit(LeadDetailEvent.ShowMessage("Endereço não informado"))
            }
        }
    }
    
    // ===== GESTÃO DE STATUS =====
    
    fun updateStatus(newStatus: LeadStatus) {
        viewModelScope.launch {
            try {
                val result = leadRepository.updateLeadStatus(leadId, newStatus)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadDetailEvent.ShowMessage("Status atualizado para ${newStatus.getDisplayName()}"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao atualizar status: ${e.message}"))
            }
        }
    }
    
    fun convertToClient() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            try {
                val result = leadRepository.convertToClient(leadId)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadDetailEvent.ShowMessage("🎉 Lead convertido para cliente!"))
                        _event.emit(LeadDetailEvent.LeadConverted(leadId))
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao converter lead: ${e.message}"))
            }
        }
    }
    
    fun markAsLost() {
        viewModelScope.launch {
            try {
                leadRepository.updateLeadStatus(leadId, LeadStatus.PERDIDO)
                _event.emit(LeadDetailEvent.ShowMessage("Lead marcado como perdido"))
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao marcar como perdido: ${e.message}"))
            }
        }
    }
    
    // ===== INTERAÇÕES =====
    
    fun addQuickInteraction(type: InteractionType, result: String = "") {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            try {
                val result = leadRepository.registerContactInteraction(
                    leadId = leadId,
                    type = type,
                    content = "${type.getDisplayName()} realizado",
                    result = result
                )
                
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadDetailEvent.ShowMessage("${type.getDisplayName()} registrado"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao registrar interação: ${e.message}"))
            }
        }
    }
    
    fun addNoteInteraction(note: String) {
        viewModelScope.launch {
            val interaction = Interaction(
                id = UUID.randomUUID().toString(),
                leadId = leadId,
                type = InteractionType.NOTE,
                title = "Anotação",
                description = note,
                createdAt = System.currentTimeMillis(),
                isCompleted = true
            )
            
            try {
                val result = leadRepository.addInteraction(interaction)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadDetailEvent.ShowMessage("Anotação adicionada"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao adicionar anotação: ${e.message}"))
            }
        }
    }
    
    fun scheduleFollowUp(date: Long, note: String, type: InteractionType = InteractionType.CALL) {
        viewModelScope.launch {
            try {
                val result = leadRepository.scheduleFollowUp(leadId, date, note, type)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadDetailEvent.ShowMessage("Follow-up agendado"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao agendar follow-up: ${e.message}"))
            }
        }
    }
    
    // ===== FAVORITOS E PRIORIDADE =====
    
    fun toggleFavorite() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            try {
                val updatedLead = lead.copy(isFavorite = !lead.isFavorite)
                val result = leadRepository.updateLead(updatedLead)
                
                when (result) {
                    is Result.Success -> {
                        val message = if (updatedLead.isFavorite) {
                            "Adicionado aos favoritos"
                        } else {
                            "Removido dos favoritos"
                        }
                        _event.emit(LeadDetailEvent.ShowMessage(message))
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao gerenciar favoritos: ${e.message}"))
            }
        }
    }
    
    fun togglePriority() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            try {
                val updatedLead = lead.copy(isPriority = !lead.isPriority)
                val result = leadRepository.updateLead(updatedLead)
                
                when (result) {
                    is Result.Success -> {
                        val message = if (updatedLead.isPriority) {
                            "Marcado como prioritário"
                        } else {
                            "Prioridade removida"
                        }
                        _event.emit(LeadDetailEvent.ShowMessage(message))
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao gerenciar prioridade: ${e.message}"))
            }
        }
    }
    
    // ===== QUALIFICAÇÃO =====
    
    fun updateQualification(score: Int, notes: String = "") {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            
            try {
                val qualification = mapOf(
                    "score" to score,
                    "notes" to notes,
                    "updatedAt" to System.currentTimeMillis()
                )
                
                val result = leadRepository.updateLeadQualification(leadId, qualification)
                
                when (result) {
                    is Result.Success -> {
                        val level = when {
                            score >= 80 -> "High"
                            score >= 60 -> "Medium"
                            score >= 40 -> "Low"
                            else -> "Very Low"
                        }
                        
                        _event.emit(LeadDetailEvent.ShowMessage("Qualificação atualizada: $level"))
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao atualizar qualificação: ${e.message}"))
            }
        }
    }
    
    // ===== NAVEGAÇÃO =====
    
    fun editLead() {
        viewModelScope.launch {
            _event.emit(LeadDetailEvent.NavigateToEdit(leadId))
        }
    }
    
    fun deleteLead() {
        viewModelScope.launch {
            val lead = _state.value.lead ?: return@launch
            _event.emit(LeadDetailEvent.ConfirmDelete(lead.id, lead.name))
        }
    }
    
    fun confirmDelete() {
        viewModelScope.launch {
            try {
                val result = leadRepository.deleteLead(leadId)
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadDetailEvent.ShowMessage("Lead removido com sucesso"))
                        _event.emit(LeadDetailEvent.NavigateBack)
                    }
                    is Result.Error -> {
                        _event.emit(LeadDetailEvent.ShowError(result.message))
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao remover lead: ${e.message}"))
            }
        }
    }
    
    fun refreshData() {
        viewModelScope.launch {
            try {
                _state.update { it.copy(isLoading = true) }
                
                // Força sync para obter dados mais recentes
                val syncResult = leadRepository.forceSync()
                
                when (syncResult) {
                    is Result.Success -> {
                        loadLead()
                        _event.emit(LeadDetailEvent.ShowMessage("Dados atualizados"))
                    }
                    is Result.Error -> {
                        loadLead() // Mesmo com erro no sync, tenta recarregar dados locais
                    }
                }
            } catch (e: Exception) {
                _event.emit(LeadDetailEvent.ShowError("Erro ao atualizar dados: ${e.message}"))
            }
        }
    }
    
    // ===== MÉTODOS AUXILIARES =====
    
    fun formatPhoneForCall(phone: String): String {
        return phone.replace(Regex("[^0-9]"), "")
    }
    
    fun formatPhoneForWhatsApp(phone: String): String {
        var cleaned = phone.replace(Regex("[^0-9]"), "")
        
        // Adiciona código do país se não tiver
        if (!cleaned.startsWith("55") && cleaned.length == 11) {
            cleaned = "55$cleaned"
        }
        
        return cleaned
    }
}

// ===== DATA CLASSES =====

data class LeadDetailState(
    val lead: Lead? = null,
    val interactions: List<Interaction> = emptyList(),
    val isLoading: Boolean = true,
    val isInteractionsLoading: Boolean = false,
    val error: String? = null,
    val showAddInteraction: Boolean = false,
    val showScheduleFollowUp: Boolean = false,
    val showQualificationDialog: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val showStatusDialog: Boolean = false
)

sealed class LeadDetailEvent {
    data class ShowMessage(val message: String) : LeadDetailEvent()
    data class ShowError(val message: String) : LeadDetailEvent()
    data class MakePhoneCall(val phone: String) : LeadDetailEvent()
    data class OpenWhatsApp(val phone: String) : LeadDetailEvent()
    data class ComposeEmail(val email: String, val name: String) : LeadDetailEvent()
    data class ShareLead(val text: String) : LeadDetailEvent()
    data class OpenMap(val address: String) : LeadDetailEvent()
    data class NavigateToEdit(val leadId: String) : LeadDetailEvent()
    data class LeadConverted(val leadId: String) : LeadDetailEvent()
    object NavigateBack : LeadDetailEvent()
    data class ConfirmDelete(val leadId: String, val leadName: String) : LeadDetailEvent()
}

// ===== EXTENSION FUNCTIONS =====

fun LeadStatus.getDisplayName(): String = when (this) {
    LeadStatus.NOVO -> "Novo"
    LeadStatus.CONTATADO -> "Contatado"
    LeadStatus.QUALIFICADO -> "Qualificado"
    LeadStatus.VISITOU -> "Visitou"
    LeadStatus.NEGOCIANDO -> "Negociando"
    LeadStatus.PERDIDO -> "Perdido"
    LeadStatus.GANHO -> "Ganho"
}

fun Lead.getStatusDisplayName(): String = this.status.getDisplayName()

fun Lead.getSourceDisplayName(): String = when (this.source) {
    com.imovel.app.domain.model.LeadSource.MANUAL -> "Manual"
    com.imovel.app.domain.model.LeadSource.WEBSITE -> "Site"
    com.imovel.app.domain.model.LeadSource.PORTAL -> "Portal"
    com.imovel.app.domain.model.LeadSource.REFERRAL -> "Indicação"
    com.imovel.app.domain.model.LeadSource.SOCIAL -> "Redes Sociais"
    com.imovel.app.domain.model.LeadSource.PHONE -> "Ligação"
    com.imovel.app.domain.model.LeadSource.EMAIL -> "Email"
    com.imovel.app.domain.model.LeadSource.EVENT -> "Evento"
    com.imovel.app.domain.model.LeadSource.OTHER -> "Outros"
}

fun InteractionType.getDisplayName(): String = when (this) {
    InteractionType.CALL -> "Ligação"
    InteractionType.WHATSAPP -> "WhatsApp"
    InteractionType.EMAIL -> "Email"
    InteractionType.VISIT -> "Visita"
    InteractionType.MEETING -> "Reunião"
    InteractionType.NOTE -> "Anotação"
    InteractionType.DOCUMENT -> "Documento"
    InteractionType.FOLLOW_UP -> "Follow-up"
    InteractionType.OTHER -> "Outros"
}