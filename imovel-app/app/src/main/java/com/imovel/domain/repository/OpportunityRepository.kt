package com.imovel.domain.repository

import com.imovel.domain.model.DealHistory
import com.imovel.domain.model.Opportunity
import com.imovel.domain.model.SalesMetrics
import com.imovel.domain.model.OpportunityStage
import kotlinx.coroutines.flow.Flow

/**
 * Repository Interface para Gestão de Oportunidades (Sales Funnel)
 * Implementa padrão Repository para abstrair fontes de dados
 */
interface OpportunityRepository {
    
    // ==================== CRUD DE OPORTUNIDADES ====================
    
    suspend fun createOpportunity(opportunity: Opportunity): Result<String>
    
    suspend fun updateOpportunity(opportunity: Opportunity): Result<Unit>
    
    suspend fun deleteOpportunity(opportunityId: String): Result<Unit>
    
    suspend fun getOpportunityById(opportunityId: String): Result<Opportunity?>
    
    fun getAllOpportunities(): Flow<List<Opportunity>>
    
    fun getOpportunitiesByStage(stage: OpportunityStage): Flow<List<Opportunity>>
    
    fun getOpportunitiesByLead(leadId: String): Flow<List<Opportunity>>
    
    fun getOpportunitiesByProperty(propertyId: String): Flow<List<Opportunity>>
    
    fun getOpportunitiesByRealtor(realtorId: String): Flow<List<Opportunity>>
    
    // ==================== GESTÃO DE ETAPAS E MOVIMENTAÇÃO ====================
    
    suspend fun moveOpportunityToStage(
        opportunityId: String,
        newStage: OpportunityStage,
        userId: String,
        notes: String? = null
    ): Result<Unit>
    
    suspend fun updateOpportunityStage(
        opportunityId: String,
        newStage: OpportunityStage,
        userId: String,
        notes: String? = null
    ): Result<DealHistory>
    
    fun getOpportunityHistory(opportunityId: String): Flow<List<DealHistory>>
    
    // ==================== FILTROS E BUSCA AVANÇADA ====================
    
    suspend fun searchOpportunities(
        query: String,
        stages: List<OpportunityStage> = emptyList(),
        realtorId: String? = null,
        propertyType: String? = null,
        minValue: Double? = null,
        maxValue: Double? = null,
        dateFrom: String? = null,
        dateTo: String? = null
    ): Result<List<Opportunity>>
    
    fun getFilteredOpportunities(
        stages: List<OpportunityStage> = emptyList(),
        realtorId: String? = null,
        minValue: Double? = null,
        maxValue: Double? = null,
        sortBy: String = "createdAt"
    ): Flow<List<Opportunity>>
    
    // ==================== RELATÓRIOS E MÉTRICAS ====================
    
    suspend fun getSalesMetrics(
        period: String = "30d",
        realtorId: String? = null
    ): Result<SalesMetrics>
    
    suspend fun getConversionRates(
        period: String = "30d"
    ): Result<Map<OpportunityStage, Double>>
    
    suspend fun getStageTimeAnalytics(
        period: String = "30d"
    ): Result<Map<OpportunityStage, Double>> // Tempo médio em dias por etapa
    
    suspend fun getPipelineValue(
        stage: OpportunityStage? = null
    ): Result<Double>
    
    suspend fun getWonLostDeals(
        period: String = "30d",
        status: String? = null // "won", "lost", null para ambos
    ): Result<List<Opportunity>>
    
    suspend fun getRealtorPerformance(
        period: String = "30d"
    ): Result<Map<String, SalesMetrics>>
    
    // ==================== CONVERSÃO DE LEADS ====================
    
    suspend fun convertLeadToOpportunity(
        leadId: String,
        propertyId: String?,
        estimatedValue: Double,
        userId: String
    ): Result<String> // Retorna ID da oportunidade criada
    
    suspend fun batchUpdateOpportunities(
        opportunityIds: List<String>,
        updates: Map<String, Any>
    ): Result<Unit>
    
    // ==================== OPERAÇÕES EM LOTE ====================
    
    suspend fun updateOpportunityTasks(
        opportunityId: String,
        tasks: List<String>
    ): Result<Unit>
    
    suspend fun scheduleFollowUp(
        opportunityId: String,
        followUpDate: String,
        notes: String
    ): Result<Unit>
    
    suspend fun markAsWon(
        opportunityId: String,
        finalValue: Double,
        notes: String? = null
    ): Result<Unit>
    
    suspend fun markAsLost(
        opportunityId: String,
        reason: String
    ): Result<Unit>
    
    // ==================== SINCronização ====================
    
    suspend fun syncOpportunities(): Result<Unit>
    
    suspend fun getPendingSyncOperations(): Result<List<String>>
    
    suspend fun clearSyncQueue(): Result<Unit>
    
    // ==================== ESTATÍSTICAS EM TEMPO REAL ====================
    
    fun getRealTimePipelineStats(): Flow<Map<OpportunityStage, Int>>
    
    fun getRealtimeMetrics(): Flow<SalesMetrics>
    
    // ==================== BUSCA POR CRITÉRIOS ESPECÍFICOS ====================
    
    suspend fun getOverdueOpportunities(): Result<List<Opportunity>>
    
    suspend fun getOpportunitiesDueToday(): Result<List<Opportunity>>
    
    suspend fun getHotOpportunities(
        minScore: Int = 80
    ): Result<List<Opportunity>>
    
    suspend fun getStaleOpportunities(
        daysSinceUpdate: Int = 7
    ): Result<List<Opportunity>>
    
    suspend fun getOpportunitiesWithFollowUps(): Result<List<Opportunity>>
}