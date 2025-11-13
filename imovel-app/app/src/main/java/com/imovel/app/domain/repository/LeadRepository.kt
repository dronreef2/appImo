package com.imovel.app.domain.repository

import com.imovel.app.domain.model.Interaction
import com.imovel.app.domain.model.Lead
import com.imovel.app.domain.model.LeadSource
import com.imovel.app.domain.model.LeadStatus
import com.imovel.app.utils.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface para operações de CRM - Gestão de Leads
 * Combina persistência local (Room) com sincronização cloud (Firestore)
 * Implementa arquitetura offline-first
 */
interface LeadRepository {
    
    // ===== OPERAÇÕES LOCAIS (ROOM) =====
    
    /**
     * Obtém lista de leads do cache local com paginação
     */
    fun getAllLeads(): Flow<List<Lead>>
    
    /**
     * Obtém leads por status específico
     */
    fun getLeadsByStatus(status: LeadStatus): Flow<List<Lead>>
    
    /**
     * Obtém leads por corretor atribuído
     */
    fun getLeadsByCorretor(corretorId: String): Flow<List<Lead>>
    
    /**
     * Obtém leads por fonte de origem
     */
    fun getLeadsBySource(source: LeadSource): Flow<List<Lead>>
    
    /**
     * Busca leads com query de texto
     */
    fun searchLeads(query: String): Flow<List<Lead>>
    
    /**
     * Obtém lead por ID específico
     */
    fun getLeadById(leadId: String): Flow<Lead?>
    
    /**
     * Obtém lead para edição (blocking)
     */
    suspend fun getLeadByIdBlocking(leadId: String): Lead?
    
    // ===== OPERAÇÕES DE PERSISTÊNCIA =====
    
    /**
     * Cria novo lead
     */
    suspend fun createLead(lead: Lead): Result<String>
    
    /**
     * Atualiza lead existente
     */
    suspend fun updateLead(lead: Lead): Result<Unit>
    
    /**
     * Atualiza status do lead
     */
    suspend fun updateLeadStatus(leadId: String, status: LeadStatus): Result<Unit>
    
    /**
     * Atribui lead a corretor
     */
    suspend fun assignLeadToCorretor(leadId: String, corretorId: String): Result<Unit>
    
    /**
     * Atualiza qualificação do lead (score)
     */
    suspend fun updateLeadQualification(leadId: String, qualification: Map<String, Any>): Result<Unit>
    
    /**
     * Converte lead para cliente
     */
    suspend fun convertToClient(leadId: String): Result<Unit>
    
    /**
     * Remove lead (soft delete)
     */
    suspend fun deleteLead(leadId: String): Result<Unit>
    
    // ===== OPERAÇÕES DE INTERAÇÕES =====
    
    /**
     * Obtém histórico de interações do lead
     */
    fun getLeadInteractions(leadId: String): Flow<List<Interaction>>
    
    /**
     * Adiciona nova interação
     */
    suspend fun addInteraction(interaction: Interaction): Result<Unit>
    
    /**
     * Registra novo contato (automático)
     */
    suspend fun registerContactInteraction(
        leadId: String,
        type: Interaction.InteractionType,
        content: String,
        result: String = ""
    ): Result<Unit>
    
    /**
     * Agenda follow-up para lead
     */
    suspend fun scheduleFollowUp(
        leadId: String,
        date: Long,
        note: String,
        interactionType: Interaction.InteractionType = Interaction.InteractionType.CALL
    ): Result<Unit>
    
    // ===== OPERAÇÕES DE FILTRO E BUSCA =====
    
    /**
     * Aplica filtros avançados aos leads
     */
    suspend fun applyFilters(
        status: LeadStatus? = null,
        source: LeadSource? = null,
        corretorId: String? = null,
        dateRange: Pair<Long, Long>? = null,
        scoreRange: Pair<Int, Int>? = null
    ): Flow<List<Lead>>
    
    /**
     * Ordena leads por critério específico
     */
    fun getLeadsSorted(
        sortBy: LeadSortBy = LeadSortBy.DATE_CREATED,
        ascending: Boolean = false
    ): Flow<List<Lead>>
    
    // ===== OPERAÇÕES DE RELATÓRIOS =====
    
    /**
     * Obtém estatísticas de leads por período
     */
    suspend fun getLeadStats(startDate: Long, endDate: Long): Result<LeadStatistics>
    
    /**
     * Obtém taxas de conversão por fonte
     */
    suspend fun getConversionRates(): Result<Map<LeadSource, Double>>
    
    /**
     * Obtém leads que necessitam follow-up
     */
    suspend fun getLeadsNeedingFollowUp(): Flow<List<Lead>>
    
    // ===== SINCRONIZAÇÃO =====
    
    /**
     * Sincroniza com Firebase Firestore
     * Bidirecional: Room ↔ Firestore
     */
    suspend fun syncWithFirebase(): Result<Unit>
    
    /**
     * Força sincronização em background
     */
    suspend fun forceSync(): Result<Unit>
    
    // ===== LISTENERS =====
    
    /**
     * Monitora mudanças em leads (reactive)
     */
    fun observeLeadChanges(): Flow<List<Lead>>
    
    /**
     * Monitora notificações de follow-up
     */
    fun observeFollowUpReminders(): Flow<List<Lead>>
}

// ===== ENUMS E TIPOS =====

enum class LeadSortBy {
    DATE_CREATED,
    DATE_UPDATED,
    NAME,
    SCORE,
    STATUS,
    SOURCE,
    CORRETOR
}

enum class LeadStatus {
    NOVO,           // Lead recém-capturado
    CONTATADO,      // Primeiramente contatado
    QUALIFICADO,    // Validado e qualificado
    VISITOU,        // Visitou propriedades
    NEGOCIANDO,     // Em processo de negociação
    PERDIDO,        // Não converteu
    GANHO           // Convertido para cliente
}

enum class LeadSource {
    MANUAL,         // Cadastro manual
    WEBSITE,        // Site institucional
    PORTAL,         // Portais (VivaReal, ZAP, OLX)
    REFERRAL,       // Indicação
    SOCIAL,         // Redes sociais
    PHONE,          // Ligação
    EMAIL,          // Email marketing
    EVENT,          // Eventos/Ferras
    OTHER           // Outros
}

data class LeadStatistics(
    val totalLeads: Int,
    val newLeads: Int,
    val contactedLeads: Int,
    val qualifiedLeads: Int,
    val convertedLeads: Int,
    val conversionRate: Double,
    val avgResponseTime: Long,
    val topSource: LeadSource?,
    val leadsByStatus: Map<LeadStatus, Int>
)