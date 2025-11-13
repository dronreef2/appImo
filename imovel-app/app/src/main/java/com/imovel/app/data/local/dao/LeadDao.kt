package com.imovel.app.data.local.dao

import androidx.room.*
import com.imovel.app.data.local.entity.InteractionEntity
import com.imovel.app.data.local.entity.LeadEntity
import com.imovel.app.domain.model.LeadSortBy
import com.imovel.app.domain.model.LeadSource
import com.imovel.app.domain.model.LeadStatus
import kotlinx.coroutines.flow.Flow

/**
 * DAO para operações de Lead no Room Database
 * Implementa queries complexas para filtros, busca e ordenação
 */
@Dao
interface LeadDao {
    
    // ===== OPERAÇÕES BÁSICAS DE LEADS =====
    
    /**
     * Obtém todos os leads ativos
     */
    @Query("SELECT * FROM leads WHERE isActive = 1 ORDER BY updatedAt DESC")
    fun getAllLeads(): Flow<List<LeadEntity>>
    
    /**
     * Obtém lead por ID específico
     */
    @Query("SELECT * FROM leads WHERE id = :leadId AND isActive = 1")
    fun getLeadById(leadId: String): Flow<LeadEntity?>
    
    /**
     * Obtém lead por ID (blocking)
     */
    @Query("SELECT * FROM leads WHERE id = :leadId AND isActive = 1")
    suspend fun getLeadByIdBlocking(leadId: String): LeadEntity?
    
    /**
     * Obtém todos os leads (blocking)
     */
    @Query("SELECT * FROM leads WHERE isActive = 1")
    suspend fun getAllLeadsSync(): List<LeadEntity>
    
    // ===== OPERAÇÕES DE CRIAÇÃO E ATUALIZAÇÃO =====
    
    /**
     * Insere novo lead (com conflict resolution)
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLead(lead: LeadEntity): Long
    
    /**
     * Insere múltiplos leads
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeads(leads: List<LeadEntity>): List<Long>
    
    /**
     * Atualiza lead existente
     */
    @Update
    suspend fun updateLead(lead: LeadEntity)
    
    /**
     * Atualiza status do lead
     */
    @Query("UPDATE leads SET status = :status, updatedAt = :updatedAt WHERE id = :leadId")
    suspend fun updateLeadStatus(leadId: String, status: LeadStatus, updatedAt: Long = System.currentTimeMillis())
    
    /**
     * Atribui lead a corretor
     */
    @Query("UPDATE leads SET corretorId = :corretorId, corretorName = :corretorName, assignedAt = :assignedAt, updatedAt = :updatedAt WHERE id = :leadId")
    suspend fun assignLeadToCorretor(leadId: String, corretorId: String, corretorName: String, assignedAt: Long, updatedAt: Long = System.currentTimeMillis())
    
    /**
     * Atualiza qualificação (score)
     */
    @Query("UPDATE leads SET score = :score, qualificationLevel = :qualificationLevel, updatedAt = :updatedAt WHERE id = :leadId")
    suspend fun updateLeadQualification(leadId: String, score: Int, qualificationLevel: String, updatedAt: Long = System.currentTimeMillis())
    
    /**
     * Atualiza último contato
     */
    @Query("UPDATE leads SET lastContactAt = :lastContactAt, lastInteractionType = :interactionType, lastInteractionResult = :result, totalInteractions = totalInteractions + 1, updatedAt = :updatedAt WHERE id = :leadId")
    suspend fun updateLastContact(leadId: String, lastContactAt: Long, interactionType: String, result: String, updatedAt: Long = System.currentTimeMillis())
    
    /**
     * Agenda follow-up
     */
    @Query("UPDATE leads SET nextFollowUpAt = :nextFollowUpAt, followUpNote = :note, updatedAt = :updatedAt WHERE id = :leadId")
    suspend fun scheduleFollowUp(leadId: String, nextFollowUpAt: Long, note: String, updatedAt: Long = System.currentTimeMillis())
    
    /**
     * Marca como convertido
     */
    @Query("UPDATE leads SET isConverted = 1, status = 'GANHO', conversionDate = :conversionDate, updatedAt = :updatedAt WHERE id = :leadId")
    suspend fun markAsConverted(leadId: String, conversionDate: Long, updatedAt: Long = System.currentTimeMillis())
    
    /**
     * Marca como favorito
     */
    @Query("UPDATE leads SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :leadId")
    suspend fun updateFavoriteStatus(leadId: String, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())
    
    /**
     * Soft delete do lead
     */
    @Query("UPDATE leads SET isActive = 0, updatedAt = :updatedAt WHERE id = :leadId")
    suspend fun softDeleteLead(leadId: String, updatedAt: Long = System.currentTimeMillis())
    
    // ===== FILTROS POR STATUS =====
    
    /**
     * Obtém leads por status específico
     */
    @Query("SELECT * FROM leads WHERE status = :status AND isActive = 1 ORDER BY updatedAt DESC")
    fun getLeadsByStatus(status: LeadStatus): Flow<List<LeadEntity>>
    
    /**
     * Obtém leads por múltiplos status
     */
    @Query("SELECT * FROM leads WHERE status IN (:statuses) AND isActive = 1 ORDER BY updatedAt DESC")
    fun getLeadsByStatuses(statuses: List<LeadStatus>): Flow<List<LeadEntity>>
    
    // ===== FILTROS POR CORRETOR =====
    
    /**
     * Obtém leads por corretor específico
     */
    @Query("SELECT * FROM leads WHERE corretorId = :corretorId AND isActive = 1 ORDER BY updatedAt DESC")
    fun getLeadsByCorretor(corretorId: String): Flow<List<LeadEntity>>
    
    /**
     * Obtém leads não atribuídos (sem corretor)
     */
    @Query("SELECT * FROM leads WHERE corretorId IS NULL AND isActive = 1 ORDER BY createdAt DESC")
    fun getUnassignedLeads(): Flow<List<LeadEntity>>
    
    // ===== FILTROS POR FONTE =====
    
    /**
     * Obtém leads por fonte de origem
     */
    @Query("SELECT * FROM leads WHERE source = :source AND isActive = 1 ORDER BY updatedAt DESC")
    fun getLeadsBySource(source: LeadSource): Flow<List<LeadEntity>>
    
    /**
     * Obtém leads por múltiplas fontes
     */
    @Query("SELECT * FROM leads WHERE source IN (:sources) AND isActive = 1 ORDER BY updatedAt DESC")
    fun getLeadsBySources(sources: List<LeadSource>): Flow<List<LeadEntity>>
    
    // ===== BUSCA POR TEXTO =====
    
    /**
     * Busca leads por query de texto
     * Procura em nome, email, telefone, notas e endereço
     */
    @Query("""
        SELECT * FROM leads 
        WHERE isActive = 1 
        AND (
            :searchQuery IS NULL 
            OR lower(name) LIKE '%' || lower(:searchQuery) || '%'
            OR lower(email) LIKE '%' || lower(:searchQuery) || '%'
            OR phone LIKE '%' || :searchQuery || '%'
            OR lower(notes) LIKE '%' || lower(:searchQuery) || '%'
            OR lower(address) LIKE '%' || lower(:searchQuery) || '%'
            OR lower(city) LIKE '%' || lower(:searchQuery) || '%'
        )
        ORDER BY 
            CASE WHEN lower(name) LIKE '%' || lower(:searchQuery) || '%' THEN 1 ELSE 2 END,
            updatedAt DESC
    """)
    fun searchLeads(searchQuery: String?): Flow<List<LeadEntity>>
    
    // ===== FILTROS AVANÇADOS =====
    
    /**
     * Filtros avançados com parâmetros opcionais
     */
    @Query("""
        SELECT * FROM leads 
        WHERE isActive = 1
        AND (:status IS NULL OR status = :status)
        AND (:source IS NULL OR source = :source)
        AND (:corretorId IS NULL OR corretorId = :corretorId)
        AND (:budgetMin IS NULL OR budget >= :budgetMin)
        AND (:budgetMax IS NULL OR budget <= :budgetMax)
        AND (:scoreMin IS NULL OR score >= :scoreMin)
        AND (:scoreMax IS NULL OR score <= :scoreMax)
        AND (:startDate IS NULL OR createdAt >= :startDate)
        AND (:endDate IS NULL OR createdAt <= :endDate)
        AND (:onlyFavorites IS NULL OR isFavorite = :onlyFavorites)
        AND (:onlyPriority IS NULL OR isPriority = :onlyPriority)
        ORDER BY updatedAt DESC
    """)
    fun getFilteredLeads(
        status: LeadStatus? = null,
        source: LeadSource? = null,
        corretorId: String? = null,
        budgetMin: Double? = null,
        budgetMax: Double? = null,
        scoreMin: Int? = null,
        scoreMax: Int? = null,
        startDate: Long? = null,
        endDate: Long? = null,
        onlyFavorites: Boolean? = null,
        onlyPriority: Boolean? = null
    ): Flow<List<LeadEntity>>
    
    // ===== ORDENAÇÃO =====
    
    /**
     * Ordenação dinâmica por múltiplos critérios
     */
    @Query("""
        SELECT * FROM leads 
        WHERE isActive = 1
        ORDER BY 
            CASE WHEN :sortBy = 'DATE_CREATED' AND :ascending = 1 THEN createdAt END ASC,
            CASE WHEN :sortBy = 'DATE_CREATED' AND :ascending = 0 THEN createdAt END DESC,
            CASE WHEN :sortBy = 'DATE_UPDATED' AND :ascending = 1 THEN updatedAt END ASC,
            CASE WHEN :sortBy = 'DATE_UPDATED' AND :ascending = 0 THEN updatedAt END DESC,
            CASE WHEN :sortBy = 'NAME' AND :ascending = 1 THEN lower(name) END ASC,
            CASE WHEN :sortBy = 'NAME' AND :ascending = 0 THEN lower(name) END DESC,
            CASE WHEN :sortBy = 'SCORE' AND :ascending = 1 THEN score END ASC,
            CASE WHEN :sortBy = 'SCORE' AND :ascending = 0 THEN score END DESC,
            CASE WHEN :sortBy = 'STATUS' AND :ascending = 1 THEN status END ASC,
            CASE WHEN :sortBy = 'STATUS' AND :ascending = 0 THEN status END DESC,
            CASE WHEN :sortBy = 'SOURCE' AND :ascending = 1 THEN source END ASC,
            CASE WHEN :sortBy = 'SOURCE' AND :ascending = 0 THEN source END DESC,
            CASE WHEN :sortBy = 'CORRETOR' AND :ascending = 1 THEN lower(corretorName) END ASC,
            CASE WHEN :sortBy = 'CORRETOR' AND :ascending = 0 THEN lower(corretorName) END DESC,
            updatedAt DESC
    """)
    fun getLeadsSorted(
        sortBy: String = "DATE_UPDATED",
        ascending: Boolean = false
    ): Flow<List<LeadEntity>>
    
    // ===== FOLLOW-UP E URGÊNCIA =====
    
    /**
     * Leads que precisam de follow-up
     */
    @Query("""
        SELECT * FROM leads 
        WHERE isActive = 1 
        AND nextFollowUpAt IS NOT NULL 
        AND nextFollowUpAt <= :currentTime
        ORDER BY nextFollowUpAt ASC
    """)
    fun getLeadsNeedingFollowUp(currentTime: Long = System.currentTimeMillis()): Flow<List<LeadEntity>>
    
    /**
     * Leads prioritários (high urgency)
     */
    @Query("""
        SELECT * FROM leads 
        WHERE isActive = 1 
        AND (
            score >= 80 
            OR isPriority = 1 
            OR (nextFollowUpAt IS NOT NULL AND nextFollowUpAt <= :currentTime)
        )
        ORDER BY score DESC, updatedAt DESC
    """)
    fun getPriorityLeads(currentTime: Long = System.currentTimeMillis()): Flow<List<LeadEntity>>
    
    /**
     * Leads recentes (últimos 7 dias)
     */
    @Query("""
        SELECT * FROM leads 
        WHERE isActive = 1 
        AND createdAt >= :sevenDaysAgo
        ORDER BY createdAt DESC
    """)
    fun getRecentLeads(sevenDaysAgo: Long = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000): Flow<List<LeadEntity>>
    
    // ===== ESTATÍSTICAS E RELATÓRIOS =====
    
    /**
     * Total de leads por status
     */
    @Query("""
        SELECT status, COUNT(*) as count
        FROM leads 
        WHERE isActive = 1
        GROUP BY status
    """)
    suspend fun getLeadsCountByStatus(): List<StatusCount>
    
    /**
     * Total de leads por fonte
     */
    @Query("""
        SELECT source, COUNT(*) as count
        FROM leads 
        WHERE isActive = 1
        GROUP BY source
    """)
    suspend fun getLeadsCountBySource(): List<SourceCount>
    
    /**
     * Total de leads por corretor
     */
    @Query("""
        SELECT corretorId, corretorName, COUNT(*) as count
        FROM leads 
        WHERE isActive = 1 AND corretorId IS NOT NULL
        GROUP BY corretorId, corretorName
    """)
    suspend fun getLeadsCountByCorretor(): List<CorretorCount>
    
    /**
     * Taxa de conversão geral
     */
    @Query("""
        SELECT 
            (COUNT(CASE WHEN status = 'GANHO' THEN 1 END) * 100.0 / COUNT(*)) as conversionRate,
            COUNT(*) as totalLeads
        FROM leads 
        WHERE isActive = 1
    """)
    suspend fun getConversionRate(): ConversionStats
    
    /**
     * Leads perdidos com motivo
     */
    @Query("""
        SELECT * FROM leads 
        WHERE status = 'PERDIDO' AND isActive = 1
        ORDER BY updatedAt DESC
    """)
    fun getLostLeads(): Flow<List<LeadEntity>>
    
    /**
     * Leads convertidos
     */
    @Query("""
        SELECT * FROM leads 
        WHERE status = 'GANHO' AND isActive = 1
        ORDER BY conversionDate DESC
    """)
    fun getConvertedLeads(): Flow<List<LeadEntity>>
    
    // ===== INTERAÇÕES =====
    
    /**
     * Adiciona nova interação
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInteraction(interaction: InteractionEntity): Long
    
    /**
     * Obtém interações do lead
     */
    @Query("SELECT * FROM interactions WHERE leadId = :leadId ORDER BY createdAt DESC")
    fun getLeadInteractions(leadId: String): Flow<List<InteractionEntity>>
    
    /**
     * Obtém todas as interações (blocking)
     */
    @Query("SELECT * FROM interactions ORDER BY createdAt DESC")
    suspend fun getAllInteractions(): List<InteractionEntity>
    
    /**
     * Atualiza interação como concluída
     */
    @Query("UPDATE interactions SET isCompleted = 1, isSuccessful = :successful, result = :result, completedAt = :completedAt WHERE id = :interactionId")
    suspend fun markInteractionCompleted(interactionId: String, successful: Boolean, result: String, completedAt: Long = System.currentTimeMillis())
    
    /**
     * Interações que precisam de follow-up
     */
    @Query("""
        SELECT * FROM interactions 
        WHERE reminderScheduled = 1 
        AND reminderAt IS NOT NULL 
        AND reminderAt <= :currentTime
        AND isCompleted = 0
        ORDER BY reminderAt ASC
    """)
    fun getInteractionsNeedingFollowUp(currentTime: Long = System.currentTimeMillis()): Flow<List<InteractionEntity>>
    
    // ===== LIMPEZA E MANUTENÇÃO =====
    
    /**
     * Remove leads duplicados (mesmo email e telefone)
     */
    @Query("""
        DELETE FROM leads 
        WHERE id NOT IN (
            SELECT MIN(id) 
            FROM leads 
            GROUP BY email, phone
        )
        AND isActive = 1
    """)
    suspend fun removeDuplicateLeads(): Int
    
    /**
     * Limpa leads muito antigos (mais de 2 anos)
     */
    @Query("""
        UPDATE leads 
        SET isActive = 0 
        WHERE createdAt < :cutoffDate 
        AND status IN ('PERDIDO', 'NOVO')
    """)
    suspend fun cleanupOldLeads(cutoffDate: Long = System.currentTimeMillis() - 2 * 365 * 24 * 60 * 60 * 1000L): Int
    
    /**
     * Remove interações antigas (mais de 1 ano) de leads perdidos
     */
    @Query("""
        DELETE FROM interactions 
        WHERE leadId IN (
            SELECT id FROM leads 
            WHERE status = 'PERDIDO' 
            AND updatedAt < :cutoffDate
        )
        AND createdAt < :cutoffDate
    """)
    suspend fun cleanupOldInteractions(cutoffDate: Long = System.currentTimeMillis() - 365 * 24 * 60 * 60 * 1000L): Int
    
    // ===== DATA CLASSES PARA RELATÓRIOS =====
    
    data class StatusCount(
        val status: LeadStatus,
        val count: Int
    )
    
    data class SourceCount(
        val source: LeadSource,
        val count: Int
    )
    
    data class CorretorCount(
        val corretorId: String,
        val corretorName: String,
        val count: Int
    )
    
    data class ConversionStats(
        val conversionRate: Double,
        val totalLeads: Int
    )
}