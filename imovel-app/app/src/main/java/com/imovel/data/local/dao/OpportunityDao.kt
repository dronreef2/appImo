package com.imovel.data.local.dao

import androidx.room.*
import androidx.sqlite.db.SupportSQLiteQuery
import com.imovel.data.entity.DealHistoryEntity
import com.imovel.data.entity.OpportunityEntity
import com.imovel.domain.model.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO para operações de Oportunidades
 * Define todas as queries do banco de dados Room
 */
@Dao
interface OpportunityDao {
    
    // ==================== CRUD BÁSICO ====================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOpportunity(opportunity: OpportunityEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOpportunities(opportunities: List<OpportunityEntity>): List<Long>
    
    @Update
    suspend fun updateOpportunity(opportunity: OpportunityEntity)
    
    @Delete
    suspend fun deleteOpportunity(opportunity: OpportunityEntity)
    
    @Query("DELETE FROM opportunities WHERE id = :opportunityId")
    suspend fun deleteOpportunityById(opportunityId: String)
    
    @Query("SELECT * FROM opportunities WHERE id = :opportunityId LIMIT 1")
    suspend fun getOpportunityById(opportunityId: String): OpportunityEntity?
    
    @Query("SELECT * FROM opportunities WHERE id IN (:opportunityIds)")
    suspend fun getOpportunitiesByIds(opportunityIds: List<String>): List<OpportunityEntity>
    
    @Query("SELECT * FROM opportunities WHERE isActive = 1 ORDER BY updatedAt DESC")
    fun getAllActiveOpportunities(): Flow<List<OpportunityEntity>>
    
    @Query("SELECT * FROM opportunities WHERE isActive = 1")
    suspend fun getAllActiveOpportunitiesOnce(): List<OpportunityEntity>
    
    // ==================== FILTROS POR RELACIONAMENTOS ====================
    
    @Query("SELECT * FROM opportunities WHERE leadId = :leadId AND isActive = 1 ORDER BY updatedAt DESC")
    fun getOpportunitiesByLeadId(leadId: String): Flow<List<OpportunityEntity>>
    
    @Query("SELECT * FROM opportunities WHERE propertyId = :propertyId AND isActive = 1 ORDER BY updatedAt DESC")
    fun getOpportunitiesByPropertyId(propertyId: String): Flow<List<OpportunityEntity>>
    
    @Query("SELECT * FROM opportunities WHERE assignedRealtorId = :realtorId AND isActive = 1 ORDER BY updatedAt DESC")
    fun getOpportunitiesByRealtorId(realtorId: String): Flow<List<OpportunityEntity>>
    
    // ==================== FILTROS POR ETAPA ====================
    
    @Query("SELECT * FROM opportunities WHERE stage = :stage AND isActive = 1 ORDER BY updatedAt DESC")
    fun getOpportunitiesByStage(stage: OpportunityStage): Flow<List<OpportunityEntity>>
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE stage IN (:stages) AND isActive = 1 
        ORDER BY 
            CASE stage
                WHEN 'PROSPECTING' THEN 1
                WHEN 'QUALIFICATION' THEN 2  
                WHEN 'PROPOSAL' THEN 3
                WHEN 'NEGOTIATION' THEN 4
                WHEN 'CLOSING' THEN 5
                WHEN 'WON' THEN 6
                WHEN 'LOST' THEN 7
                ELSE 8
            END, updatedAt DESC
    """)
    fun getOpportunitiesByStages(stages: List<OpportunityStage>): Flow<List<OpportunityEntity>>
    
    @Query("SELECT * FROM opportunities WHERE stage = :stage AND isActive = 1")
    suspend fun getOpportunitiesByStageOnce(stage: OpportunityStage): List<OpportunityEntity>
    
    // ==================== BUSCA E FILTROS AVANÇADOS ====================
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE (title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')
        AND (:stages IS NULL OR stage IN (:stages))
        AND (:realtorId IS NULL OR assignedRealtorId = :realtorId)
        AND (:minValue IS NULL OR estimatedValue >= :minValue)
        AND (:maxValue IS NULL OR estimatedValue <= :maxValue)
        AND (:dateFrom IS NULL OR createdAt >= :dateFrom)
        AND (:dateTo IS NULL OR createdAt <= :dateTo)
        AND isActive = 1
        ORDER BY updatedAt DESC
        LIMIT :limit
        OFFSET :offset
    """)
    suspend fun searchOpportunities(
        query: String,
        stages: List<OpportunityStage>?,
        realtorId: String?,
        minValue: Double?,
        maxValue: Double?,
        dateFrom: String?,
        dateTo: String?,
        limit: Int = 100,
        offset: Int = 0
    ): List<OpportunityEntity>
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE (title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')
        AND isActive = 1
        ORDER BY updatedAt DESC
    """)
    fun searchOpportunitiesFlow(query: String): Flow<List<OpportunityEntity>>
    
    // ==================== FILTROS POR VALOR E DATA ====================
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE estimatedValue BETWEEN :minValue AND :maxValue
        AND isActive = 1
        ORDER BY estimatedValue DESC
    """)
    fun getOpportunitiesByValueRange(
        minValue: Double,
        maxValue: Double
    ): Flow<List<OpportunityEntity>>
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE createdAt BETWEEN :dateFrom AND :dateTo
        AND isActive = 1
        ORDER BY createdAt DESC
    """)
    fun getOpportunitiesByDateRange(
        dateFrom: String,
        dateTo: String
    ): Flow<List<OpportunityEntity>>
    
    // ==================== FILTROS POR STATUS ESPECÍFICOS ====================
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE expectedCloseDate IS NOT NULL 
        AND CAST(expectedCloseDate AS INTEGER) < :currentTimestamp
        AND stage NOT IN ('WON', 'LOST')
        AND isActive = 1
        ORDER BY expectedCloseDate ASC
    """)
    fun getOverdueOpportunities(currentTimestamp: Long): Flow<List<OpportunityEntity>>
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE nextFollowUp IS NOT NULL 
        AND CAST(nextFollowUp AS INTEGER) BETWEEN :startOfDay AND :endOfDay
        AND isActive = 1
        ORDER BY nextFollowUp ASC
    """)
    fun getFollowUpsForToday(
        startOfDay: Long,
        endOfDay: Long
    ): Flow<List<OpportunityEntity>>
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE probability >= :minScore
        AND estimatedValue >= :minValue
        AND stage NOT IN ('WON', 'LOST')
        AND isActive = 1
        ORDER BY score DESC, probability DESC
    """)
    fun getHotOpportunities(
        minScore: Int = 80,
        minValue: Double = 500000.0
    ): Flow<List<OpportunityEntity>>
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE CAST(lastActivityAt AS INTEGER) < :staleThreshold
        AND stage NOT IN ('WON', 'LOST')
        AND isActive = 1
        ORDER BY lastActivityAt ASC
    """)
    fun getStaleOpportunities(staleThreshold: Long): Flow<List<OpportunityEntity>>
    
    // ==================== ORDENAÇÃO E PAGINAÇÃO ====================
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE isActive = 1
        ORDER BY 
            CASE :sortBy
                WHEN 'createdAt' THEN createdAt
                WHEN 'updatedAt' THEN updatedAt
                WHEN 'estimatedValue' THEN estimatedValue
                WHEN 'probability' THEN probability
                WHEN 'score' THEN score
                ELSE updatedAt
            END DESC
        LIMIT :limit OFFSET :offset
    """)
    suspend fun getPagedOpportunities(
        sortBy: String = "updatedAt",
        limit: Int = 20,
        offset: Int = 0
    ): List<OpportunityEntity>
    
    // ==================== ESTATÍSTICAS E AGREGADOS ====================
    
    @Query("""
        SELECT stage, COUNT(*) as count, SUM(estimatedValue) as totalValue
        FROM opportunities 
        WHERE isActive = 1
        GROUP BY stage
        ORDER BY stage
    """)
    suspend fun getOpportunitiesByStageStats(): List<OpportunityStageStats>
    
    @Query("""
        SELECT 
            COUNT(*) as totalCount,
            SUM(estimatedValue) as totalValue,
            AVG(estimatedValue) as avgValue,
            AVG(probability) as avgProbability,
            COUNT(CASE WHEN stage = 'WON' THEN 1 END) as wonCount,
            COUNT(CASE WHEN stage = 'LOST' THEN 1 END) as lostCount
        FROM opportunities 
        WHERE isActive = 1
    """)
    suspend fun getOverallStats(): OverallOpportunityStats
    
    @Query("""
        SELECT assignedRealtorId, COUNT(*) as opportunityCount
        FROM opportunities 
        WHERE isActive = 1
        GROUP BY assignedRealtorId
        ORDER BY opportunityCount DESC
    """)
    suspend fun getRealtorActivity(): List<RealtorActivity>
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE expectedCloseDate IS NOT NULL
        AND isActive = 1
        ORDER BY expectedCloseDate ASC
        LIMIT :limit
    """)
    suspend fun getClosestDeadlines(limit: Int = 10): List<OpportunityEntity>
    
    // ==================== ATUALIZAÇÕES EM LOTE ====================
    
    @Query("""
        UPDATE opportunities 
        SET stage = :newStage,
            updatedAt = :timestamp,
            isDirty = 1,
            modifiedBy = :userId
        WHERE id = :opportunityId
    """)
    suspend fun updateStage(
        opportunityId: String,
        newStage: OpportunityStage,
        userId: String,
        timestamp: String
    ): Int
    
    @Query("""
        UPDATE opportunities 
        SET probability = :newProbability,
            updatedAt = :timestamp,
            isDirty = 1,
            modifiedBy = :userId
        WHERE id = :opportunityId
    """)
    suspend fun updateProbability(
        opportunityId: String,
        newProbability: Int,
        userId: String,
        timestamp: String
    ): Int
    
    @Query("""
        UPDATE opportunities 
        SET nextFollowUp = :followUpDate,
            followUpNotes = :notes,
            updatedAt = :timestamp,
            isDirty = 1,
            modifiedBy = :userId
        WHERE id = :opportunityId
    """)
    suspend fun scheduleFollowUp(
        opportunityId: String,
        followUpDate: String,
        notes: String,
        userId: String,
        timestamp: String
    ): Int
    
    // ==================== OPERAÇÕES DE LIMPEZA ====================
    
    @Query("""
        DELETE FROM opportunities 
        WHERE isActive = 0 
        OR (stage IN ('WON', 'LOST') AND CAST(updatedAt AS INTEGER) < :archiveThreshold)
    """)
    suspend fun cleanInactiveOpportunities(archiveThreshold: Long): Int
    
    @Query("DELETE FROM opportunities WHERE isDirty = 1")
    suspend fun getDirtyOpportunities(): List<OpportunityEntity>
    
    @Query("""
        UPDATE opportunities 
        SET isDirty = 0, syncError = NULL, lastSyncAt = :timestamp
        WHERE id IN (:opportunityIds)
    """)
    suspend fun markAsSynced(
        opportunityIds: List<String>,
        timestamp: String
    ): Int
    
    @Query("UPDATE opportunities SET syncError = :error WHERE id = :opportunityId")
    suspend fun markSyncError(opportunityId: String, error: String): Int
    
    // ==================== QUERY PERSONALIZADA PARA KANBAN ====================
    
    @Query("""
        SELECT * FROM opportunities 
        WHERE isActive = 1
        ORDER BY 
            CASE stage
                WHEN 'PROSPECTING' THEN 1
                WHEN 'QUALIFICATION' THEN 2
                WHEN 'PROPOSAL' THEN 3
                WHEN 'NEGOTIATION' THEN 4
                WHEN 'CLOSING' THEN 5
                WHEN 'WON' THEN 6
                WHEN 'LOST' THEN 7
                ELSE 8
            END,
            priority DESC,
            updatedAt DESC
    """)
    fun getKanbanOpportunities(): Flow<List<OpportunityEntity>>
    
    // ==================== HISTÓRICO ====================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDealHistory(history: DealHistoryEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDealHistoryBatch(historyList: List<DealHistoryEntity>): List<Long>
    
    @Query("""
        SELECT * FROM deal_history 
        WHERE opportunityId = :opportunityId
        ORDER BY timestamp DESC
        LIMIT :limit
    """)
    fun getDealHistory(
        opportunityId: String,
        limit: Int = 50
    ): Flow<List<DealHistoryEntity>>
    
    @Query("""
        SELECT * FROM deal_history 
        WHERE opportunityId = :opportunityId
        ORDER BY timestamp DESC
    """)
    suspend fun getDealHistoryOnce(opportunityId: String): List<DealHistoryEntity>
    
    @Query("""
        SELECT * FROM deal_history 
        WHERE type IN (:types)
        AND timestamp BETWEEN :dateFrom AND :dateTo
        ORDER BY timestamp DESC
    """)
    suspend fun getActivityHistory(
        types: List<HistoryType>,
        dateFrom: String,
        dateTo: String
    ): List<DealHistoryEntity>
    
    @Query("DELETE FROM deal_history WHERE opportunityId = :opportunityId")
    suspend fun deleteDealHistoryByOpportunityId(opportunityId: String)
}

// ==================== CLASSES PARA RESULTADOS DE AGREGADOS ====================

data class OpportunityStageStats(
    val stage: OpportunityStage,
    val count: Int,
    val totalValue: Double
)

data class OverallOpportunityStats(
    val totalCount: Int,
    val totalValue: Double,
    val avgValue: Double,
    val avgProbability: Double,
    val wonCount: Int,
    val lostCount: Int
)

data class RealtorActivity(
    val realtorId: String,
    val opportunityCount: Int
)