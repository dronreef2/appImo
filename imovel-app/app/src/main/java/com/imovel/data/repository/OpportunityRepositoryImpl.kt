package com.imovel.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.imovel.data.entity.DealHistoryEntity
import com.imovel.data.entity.OpportunityEntity
import com.imovel.data.local.dao.OpportunityDao
import com.imovel.data.local.source.LocalDataSource
import com.imovel.data.remote.source.FirebaseDataSource
import com.imovel.domain.model.*
import com.imovel.domain.repository.OpportunityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementação do OpportunityRepository
 * Implementa padrão Repository com estratégia offline-first
 */
@Singleton
class OpportunityRepositoryImpl @Inject constructor(
    private val localDataSource: LocalDataSource,
    private val firebaseDataSource: FirebaseDataSource,
    private val opportunityDao: OpportunityDao,
    private val firestore: FirebaseFirestore
) : OpportunityRepository {
    
    companion object {
        private const val OPPORTUNITIES_COLLECTION = "opportunities"
        private const val DEAL_HISTORY_COLLECTION = "deal_history"
    }
    
    // ==================== CRUD DE OPORTUNIDADES ====================
    
    override suspend fun createOpportunity(opportunity: Opportunity): Result<String> {
        return try {
            // 1. Criar ID único
            val opportunityId = java.util.UUID.randomUUID().toString()
            val opportunityWithId = opportunity.copy(id = opportunityId)
            
            // 2. Converter para entidade Room
            val entity = OpportunityEntity(
                id = opportunityId,
                title = opportunityWithId.title,
                description = opportunityWithId.description,
                leadId = opportunityWithId.leadId,
                propertyId = opportunityWithId.propertyId,
                assignedRealtorId = opportunityWithId.assignedRealtorId,
                estimatedValue = opportunityWithId.estimatedValue,
                probability = calculateInitialProbability(opportunityWithId.stage),
                stage = opportunityWithId.stage,
                dealType = opportunityWithId.dealType,
                commission = opportunityWithId.commission,
                tax = opportunityWithId.tax,
                priority = opportunityWithId.priority,
                score = calculateOpportunityScore(opportunityWithId),
                isActive = opportunityWithId.isActive,
                createdAt = opportunityWithId.createdAt,
                updatedAt = opportunityWithId.updatedAt,
                lastActivityAt = opportunityWithId.lastActivityAt,
                expectedCloseDate = opportunityWithId.expectedCloseDate,
                nextFollowUp = opportunityWithId.nextFollowUp,
                followUpNotes = opportunityWithId.followUpNotes,
                tasksJson = gsonToJson(opportunityWithId.tasks),
                createdBy = opportunityWithId.createdBy,
                modifiedBy = opportunityWithId.modifiedBy,
                source = opportunityWithId.source,
                financingNeeded = opportunityWithId.financingNeeded,
                financingAmount = opportunityWithId.financingAmount,
                documentationReady = opportunityWithId.documentationReady,
                internalNotes = opportunityWithId.internalNotes,
                publicNotes = opportunityWithId.publicNotes,
                visitsCount = opportunityWithId.visitsCount,
                offersMade = opportunityWithId.offersMade,
                counterOffers = opportunityWithId.counterOffers,
                documentsSigned = opportunityWithId.documentsSigned,
                isDirty = true
            )
            
            // 3. Salvar localmente
            opportunityDao.insertOpportunity(entity)
            
            // 4. Criar histórico de criação
            val creationHistory = DealHistoryEntity.createCreationHistory(
                opportunityId = opportunityId,
                userId = opportunityWithId.createdBy,
                stage = opportunityWithId.stage
            )
            opportunityDao.insertDealHistory(creationHistory)
            
            // 5. Sincronizar com Firebase (async)
            syncOpportunityToFirebase(entity)
            
            Result.success(opportunityId)
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun updateOpportunity(opportunity: Opportunity): Result<Unit> {
        return try {
            val entity = opportunity.toEntity().markAsDirty(opportunity.modifiedBy ?: "system")
            opportunityDao.updateOpportunity(entity)
            syncOpportunityToFirebase(entity)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun deleteOpportunity(opportunityId: String): Result<Unit> {
        return try {
            opportunityDao.getOpportunityById(opportunityId)?.let { entity ->
                opportunityDao.deleteOpportunity(entity)
                // Also delete related history
                opportunityDao.deleteDealHistoryByOpportunityId(opportunityId)
                // Remove from Firebase
                firebaseDataSource.deleteDocument(OPPORTUNITIES_COLLECTION, opportunityId)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getOpportunityById(opportunityId: String): Result<Opportunity?> {
        return try {
            val entity = opportunityDao.getOpportunityById(opportunityId)
            Result.success(entity?.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override fun getAllOpportunities(): Flow<List<Opportunity>> {
        return opportunityDao.getAllActiveOpportunities().map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    override fun getOpportunitiesByStage(stage: OpportunityStage): Flow<List<Opportunity>> {
        return opportunityDao.getOpportunitiesByStage(stage).map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    override fun getOpportunitiesByLead(leadId: String): Flow<List<Opportunity>> {
        return opportunityDao.getOpportunitiesByLeadId(leadId).map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    override fun getOpportunitiesByProperty(propertyId: String): Flow<List<Opportunity>> {
        return opportunityDao.getOpportunitiesByPropertyId(propertyId).map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    override fun getOpportunitiesByRealtor(realtorId: String): Flow<List<Opportunity>> {
        return opportunityDao.getOpportunitiesByRealtorId(realtorId).map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    // ==================== GESTÃO DE ETAPAS ====================
    
    override suspend fun moveOpportunityToStage(
        opportunityId: String,
        newStage: OpportunityStage,
        userId: String,
        notes: String?
    ): Result<Unit> {
        return try {
            val current = opportunityDao.getOpportunityById(opportunityId)
                ?: return Result.failure(IllegalStateException("Opportunity not found"))
            
            val updated = current.updateStage(newStage, userId, notes)
            opportunityDao.updateOpportunity(updated)
            
            // Criar histórico de movimentação
            val history = DealHistoryEntity.createStageChangeHistory(
                opportunityId = opportunityId,
                previousStage = current.stage,
                newStage = newStage,
                userId = userId,
                notes = notes
            )
            opportunityDao.insertDealHistory(history)
            
            // Sincronizar
            syncOpportunityToFirebase(updated)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun updateOpportunityStage(
        opportunityId: String,
        newStage: OpportunityStage,
        userId: String,
        notes: String?
    ): Result<DealHistory> {
        return try {
            val current = opportunityDao.getOpportunityById(opportunityId)
                ?: return Result.failure(IllegalStateException("Opportunity not found"))
            
            val updated = current.updateStage(newStage, userId, notes)
            opportunityDao.updateOpportunity(updated)
            
            // Criar e retornar histórico
            val history = DealHistoryEntity.createStageChangeHistory(
                opportunityId = opportunityId,
                previousStage = current.stage,
                newStage = newStage,
                userId = userId,
                notes = notes
            )
            opportunityDao.insertDealHistory(history)
            
            // Sincronizar
            syncOpportunityToFirebase(updated)
            
            Result.success(history.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override fun getOpportunityHistory(opportunityId: String): Flow<List<DealHistory>> {
        return opportunityDao.getDealHistory(opportunityId).map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    // ==================== BUSCA E FILTROS ====================
    
    override suspend fun searchOpportunities(
        query: String,
        stages: List<OpportunityStage>,
        realtorId: String?,
        propertyType: String?,
        minValue: Double?,
        maxValue: Double?,
        dateFrom: String?,
        dateTo: String?
    ): Result<List<Opportunity>> {
        return try {
            val entities = opportunityDao.searchOpportunities(
                query = query,
                stages = stages.ifEmpty { null },
                realtorId = realtorId,
                minValue = minValue,
                maxValue = maxValue,
                dateFrom = dateFrom,
                dateTo = dateTo
            )
            Result.success(entities.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override fun getFilteredOpportunities(
        stages: List<OpportunityStage>,
        realtorId: String?,
        minValue: Double?,
        maxValue: Double?,
        sortBy: String
    ): Flow<List<Opportunity>> {
        return if (stages.isNotEmpty()) {
            opportunityDao.getOpportunitiesByStages(stages).map { entities ->
                filterAndSort(entities.map { it.toDomain() }, realtorId, minValue, maxValue, sortBy)
            }
        } else {
            opportunityDao.getAllActiveOpportunities().map { entities ->
                filterAndSort(entities.map { it.toDomain() }, realtorId, minValue, maxValue, sortBy)
            }
        }
    }
    
    // ==================== RELATÓRIOS E MÉTRICAS ====================
    
    override suspend fun getSalesMetrics(period: String, realtorId: String?): Result<SalesMetrics> {
        return try {
            val periodRange = calculateDateRange(period)
            val opportunities = opportunityDao.getAllActiveOpportunitiesOnce()
                .filter { it.createdAt >= periodRange.first && it.createdAt <= periodRange.second }
            
            val metrics = calculateSalesMetrics(opportunities, period)
            Result.success(metrics)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getConversionRates(period: String): Result<Map<OpportunityStage, Double>> {
        return try {
            val periodRange = calculateDateRange(period)
            val opportunities = opportunityDao.getAllActiveOpportunitiesOnce()
                .filter { it.createdAt >= periodRange.first && it.createdAt <= periodRange.second }
            
            val conversionRates = calculateConversionRates(opportunities)
            Result.success(conversionRates)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getStageTimeAnalytics(period: String): Result<Map<OpportunityStage, Double>> {
        return try {
            val periodRange = calculateDateRange(period)
            val histories = opportunityDao.getActivityHistory(
                types = HistoryType.getMovementTypes(),
                dateFrom = periodRange.first,
                dateTo = periodRange.second
            )
            
            val stageTimes = calculateStageAverageTimes(histories)
            Result.success(stageTimes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getPipelineValue(stage: OpportunityStage?): Result<Double> {
        return try {
            val opportunities = if (stage != null) {
                opportunityDao.getOpportunitiesByStageOnce(stage)
            } else {
                opportunityDao.getAllActiveOpportunitiesOnce()
            }
            
            val totalValue = opportunities.filter { !it.isFinalStage() }
                .sumOf { it.estimatedValue }
            
            Result.success(totalValue)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getWonLostDeals(period: String, status: String?): Result<List<Opportunity>> {
        return try {
            val periodRange = calculateDateRange(period)
            var opportunities = opportunityDao.getAllActiveOpportunitiesOnce()
                .filter { it.createdAt >= periodRange.first && it.createdAt <= periodRange.second }
            
            if (status != null) {
                opportunities = when (status.lowercase()) {
                    "won" -> opportunities.filter { it.stage == OpportunityStage.WON }
                    "lost" -> opportunities.filter { it.stage == OpportunityStage.LOST }
                    else -> opportunities
                }
            }
            
            Result.success(opportunities.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getRealtorPerformance(period: String): Result<Map<String, SalesMetrics>> {
        return try {
            val periodRange = calculateDateRange(period)
            val realtorActivity = opportunityDao.getRealtorActivity()
            
            val performance = mutableMapOf<String, SalesMetrics>()
            
            realtorActivity.forEach { activity ->
                val opportunities = opportunityDao.getAllActiveOpportunitiesOnce()
                    .filter { 
                        it.assignedRealtorId == activity.realtorId &&
                        it.createdAt >= periodRange.first && 
                        it.createdAt <= periodRange.second 
                    }
                
                val metrics = calculateSalesMetrics(opportunities, period)
                performance[activity.realtorId] = metrics
            }
            
            Result.success(performance)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // ==================== CONVERSÃO DE LEADS ====================
    
    override suspend fun convertLeadToOpportunity(
        leadId: String,
        propertyId: String?,
        estimatedValue: Double,
        userId: String
    ): Result<String> {
        return try {
            val opportunity = Opportunity(
                id = "",
                title = "Oportunidade do Lead $leadId",
                leadId = leadId,
                propertyId = propertyId,
                assignedRealtorId = userId,
                estimatedValue = estimatedValue,
                stage = OpportunityStage.PROSPECTING,
                dealType = DealType.SALE,
                probability = 30, // Probabilidade inicial padrão
                priority = OpportunityPriority.MEDIUM,
                createdAt = System.currentTimeMillis().toString(),
                updatedAt = System.currentTimeMillis().toString(),
                createdBy = userId,
                source = "LEAD_CONVERSION"
            )
            
            createOpportunity(opportunity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // ==================== OPERAÇÕES EM LOTE ====================
    
    override suspend fun updateOpportunityTasks(opportunityId: String, tasks: List<String>): Result<Unit> {
        return try {
            val current = opportunityDao.getOpportunityById(opportunityId)
                ?: return Result.failure(IllegalStateException("Opportunity not found"))
            
            val updated = current.copy(
                tasksJson = gsonToJson(tasks),
                isDirty = true,
                updatedAt = System.currentTimeMillis().toString()
            )
            
            opportunityDao.updateOpportunity(updated)
            syncOpportunityToFirebase(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun scheduleFollowUp(
        opportunityId: String,
        followUpDate: String,
        notes: String
    ): Result<Unit> {
        return try {
            val current = opportunityDao.getOpportunityById(opportunityId)
                ?: return Result.failure(IllegalStateException("Opportunity not found"))
            
            val updated = current.scheduleFollowUp(followUpDate, notes, "system")
            opportunityDao.updateOpportunity(updated)
            
            // Criar histórico
            val history = DealHistoryEntity.createActivityHistory(
                opportunityId = opportunityId,
                type = HistoryType.FOLLOWUP_SCHEDULED,
                userId = "system",
                notes = notes,
                metadata = mapOf("followUpDate" to followUpDate)
            )
            opportunityDao.insertDealHistory(history)
            
            syncOpportunityToFirebase(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun markAsWon(opportunityId: String, finalValue: Double, notes: String?): Result<Unit> {
        return try {
            val current = opportunityDao.getOpportunityById(opportunityId)
                ?: return Result.failure(IllegalStateException("Opportunity not found"))
            
            val updated = current.markAsWon(finalValue, notes, "system")
            opportunityDao.updateOpportunity(updated)
            
            // Criar histórico
            val history = DealHistoryEntity.createDealClosedHistory(
                opportunityId = opportunityId,
                type = HistoryType.DEAL_WON,
                userId = "system",
                finalValue = finalValue,
                reason = notes
            )
            opportunityDao.insertDealHistory(history)
            
            syncOpportunityToFirebase(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun markAsLost(opportunityId: String, reason: String): Result<Unit> {
        return try {
            val current = opportunityDao.getOpportunityById(opportunityId)
                ?: return Result.failure(IllegalStateException("Opportunity not found"))
            
            val updated = current.markAsLost(reason, "system")
            opportunityDao.updateOpportunity(updated)
            
            // Criar histórico
            val history = DealHistoryEntity.createDealClosedHistory(
                opportunityId = opportunityId,
                type = HistoryType.DEAL_LOST,
                userId = "system",
                reason = reason
            )
            opportunityDao.insertDealHistory(history)
            
            syncOpportunityToFirebase(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // ==================== SINCRONIZAÇÃO ====================
    
    override suspend fun syncOpportunities(): Result<Unit> {
        return try {
            val dirtyOpportunities = opportunityDao.getDirtyOpportunities()
            
            dirtyOpportunities.forEach { opportunity ->
                runCatching {
                    syncOpportunityToFirebase(opportunity)
                }.onFailure { error ->
                    opportunityDao.markSyncError(opportunity.id, error.message ?: "Sync error")
                }
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getPendingSyncOperations(): Result<List<String>> {
        return try {
            val dirtyOpportunities = opportunityDao.getDirtyOpportunities()
            Result.success(dirtyOpportunities.map { it.id })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun clearSyncQueue(): Result<Unit> {
        return try {
            val dirtyOpportunities = opportunityDao.getDirtyOpportunities()
            opportunityDao.markAsSynced(dirtyOpportunities.map { it.id }, System.currentTimeMillis().toString())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // ==================== ESTATÍSTICAS EM TEMPO REAL ====================
    
    override fun getRealTimePipelineStats(): Flow<Map<OpportunityStage, Int>> {
        return opportunityDao.getAllActiveOpportunities().map { opportunities ->
            opportunities.groupBy { it.stage }.mapValues { it.value.size }
        }
    }
    
    override fun getRealtimeMetrics(): Flow<SalesMetrics> {
        return opportunityDao.getAllActiveOpportunities().map { opportunities ->
            calculateSalesMetrics(opportunities.map { it.toDomain() }, "realtime")
        }
    }
    
    // ==================== BUSCAS ESPECÍFICAS ====================
    
    override suspend fun getOverdueOpportunities(): Result<List<Opportunity>> {
        return try {
            val currentTimestamp = System.currentTimeMillis()
            val entities = opportunityDao.getOverdueOpportunities(currentTimestamp)
            Result.success(entities.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getOpportunitiesDueToday(): Result<List<Opportunity>> {
        return try {
            val startOfDay = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                .parse(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    .format(java.util.Date()))?.time ?: 0
            val endOfDay = startOfDay + (24 * 60 * 60 * 1000)
            
            val entities = opportunityDao.getFollowUpsForToday(startOfDay, endOfDay)
            Result.success(entities.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getHotOpportunities(minScore: Int): Result<List<Opportunity>> {
        return try {
            val entities = opportunityDao.getHotOpportunities(minScore)
            Result.success(entities.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getStaleOpportunities(daysSinceUpdate: Int): Result<List<Opportunity>> {
        return try {
            val staleThreshold = System.currentTimeMillis() - (daysSinceUpdate * 24 * 60 * 60 * 1000)
            val entities = opportunityDao.getStaleOpportunities(staleThreshold)
            Result.success(entities.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getOpportunitiesWithFollowUps(): Result<List<Opportunity>> {
        return try {
            // Lógica simplificada - buscar oportunidades com nextFollowUp
            val allOpportunities = opportunityDao.getAllActiveOpportunitiesOnce()
            val withFollowUps = allOpportunities.filter { it.nextFollowUp != null }
                .map { it.toDomain() }
            Result.success(withFollowUps)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // ==================== MÉTODOS PRIVADOS DE APOIO ====================
    
    private fun Opportunity.toEntity(): OpportunityEntity {
        return OpportunityEntity(
            id = id,
            title = title,
            description = description,
            leadId = leadId,
            propertyId = propertyId,
            assignedRealtorId = assignedRealtorId,
            estimatedValue = estimatedValue,
            probability = probability,
            stage = stage,
            dealType = dealType,
            commission = commission,
            tax = tax,
            priority = priority,
            score = score,
            isActive = isActive,
            createdAt = createdAt,
            updatedAt = updatedAt,
            lastActivityAt = lastActivityAt,
            expectedCloseDate = expectedCloseDate,
            nextFollowUp = nextFollowUp,
            followUpNotes = followUpNotes,
            tasksJson = gsonToJson(tasks),
            createdBy = createdBy,
            modifiedBy = modifiedBy,
            source = source,
            financingNeeded = financingNeeded,
            financingAmount = financingAmount,
            documentationReady = documentationReady,
            internalNotes = internalNotes,
            publicNotes = publicNotes,
            visitsCount = visitsCount,
            offersMade = offersMade,
            counterOffers = counterOffers,
            documentsSigned = documentsSigned
        )
    }
    
    private fun OpportunityEntity.toDomain(): Opportunity {
        return Opportunity(
            id = id,
            title = title,
            description = description,
            leadId = leadId,
            propertyId = propertyId,
            assignedRealtorId = assignedRealtorId,
            estimatedValue = estimatedValue,
            probability = probability,
            stage = stage,
            dealType = dealType,
            commission = commission,
            tax = tax,
            priority = priority,
            score = score,
            isActive = isActive,
            createdAt = createdAt,
            updatedAt = updatedAt,
            lastActivityAt = lastActivityAt,
            expectedCloseDate = expectedCloseDate,
            nextFollowUp = nextFollowUp,
            followUpNotes = followUpNotes,
            tasks = parseTasksJson(),
            createdBy = createdBy,
            modifiedBy = modifiedBy,
            source = source,
            financingNeeded = financingNeeded,
            financingAmount = financingAmount,
            documentationReady = documentationReady,
            internalNotes = internalNotes,
            publicNotes = publicNotes,
            visitsCount = visitsCount,
            offersMade = offersMade,
            counterOffers = counterOffers,
            documentsSigned = documentsSigned
        )
    }
    
    private suspend fun syncOpportunityToFirebase(entity: OpportunityEntity) {
        try {
            val documentData = entityToFirebaseData(entity)
            firestore.collection(OPPORTUNITIES_COLLECTION)
                .document(entity.id)
                .set(documentData)
                .await()
            
            opportunityDao.markAsSynced(listOf(entity.id), System.currentTimeMillis().toString())
        } catch (e: Exception) {
            opportunityDao.markSyncError(entity.id, e.message ?: "Firebase sync error")
        }
    }
    
    private fun entityToFirebaseData(entity: OpportunityEntity): Map<String, Any> {
        return mapOf(
            "id" to entity.id,
            "title" to entity.title,
            "description" to entity.description,
            "leadId" to entity.leadId,
            "propertyId" to entity.propertyId,
            "assignedRealtorId" to entity.assignedRealtorId,
            "estimatedValue" to entity.estimatedValue,
            "probability" to entity.probability,
            "stage" to entity.stage.name,
            "dealType" to entity.dealType.name,
            "commission" to entity.commission,
            "tax" to entity.tax,
            "priority" to entity.priority.name,
            "score" to entity.score,
            "isActive" to entity.isActive,
            "createdAt" to entity.createdAt,
            "updatedAt" to entity.updatedAt,
            "lastActivityAt" to entity.lastActivityAt,
            "expectedCloseDate" to entity.expectedCloseDate,
            "nextFollowUp" to entity.nextFollowUp,
            "followUpNotes" to entity.followUpNotes,
            "tasksJson" to entity.tasksJson,
            "createdBy" to entity.createdBy,
            "modifiedBy" to entity.modifiedBy,
            "source" to entity.source,
            "financingNeeded" to entity.financingNeeded,
            "financingAmount" to entity.financingAmount,
            "documentationReady" to entity.documentationReady,
            "internalNotes" to entity.internalNotes,
            "publicNotes" to entity.publicNotes,
            "visitsCount" to entity.visitsCount,
            "offersMade" to entity.offersMade,
            "counterOffers" to entity.counterOffers,
            "documentsSigned" to entity.documentsSigned
        )
    }
    
    private fun calculateInitialProbability(stage: OpportunityStage): Int {
        return when (stage) {
            OpportunityStage.PROSPECTING -> 10
            OpportunityStage.QUALIFICATION -> 30
            OpportunityStage.PROPOSAL -> 60
            OpportunityStage.NEGOTIATION -> 80
            OpportunityStage.CLOSING -> 90
            OpportunityStage.WON -> 100
            OpportunityStage.LOST -> 0
        }
    }
    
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
    
    private fun filterAndSort(
        opportunities: List<Opportunity>,
        realtorId: String?,
        minValue: Double?,
        maxValue: Double?,
        sortBy: String
    ): List<Opportunity> {
        var filtered = opportunities
        
        // Aplicar filtros
        realtorId?.let { id -> filtered = filtered.filter { it.assignedRealtorId == id } }
        minValue?.let { min -> filtered = filtered.filter { it.estimatedValue >= min } }
        maxValue?.let { max -> filtered = filtered.filter { it.estimatedValue <= max } }
        
        // Ordenar
        return when (sortBy) {
            "value" -> filtered.sortedByDescending { it.estimatedValue }
            "probability" -> filtered.sortedByDescending { it.probability }
            "score" -> filtered.sortedByDescending { it.score }
            "createdAt" -> filtered.sortedByDescending { it.createdAt.toLong() }
            else -> filtered.sortedByDescending { it.updatedAt.toLong() }
        }
    }
    
    private fun calculateSalesMetrics(opportunities: List<OpportunityEntity>, period: String): SalesMetrics {
        val totalOpportunities = opportunities.size
        val totalPipelineValue = opportunities.filter { !it.isFinalStage() }
            .sumOf { it.estimatedValue }
        val totalWeightedValue = opportunities.filter { !it.isFinalStage() }
            .sumOf { it.estimatedValue * (it.probability / 100.0) }
        
        val activeOpportunities = opportunities.filter { !it.isFinalStage() }
        val averageDealSize = if (activeOpportunities.isNotEmpty()) {
            activeOpportunities.map { it.estimatedValue }.average()
        } else 0.0
        
        val averageProbability = if (activeOpportunities.isNotEmpty()) {
            activeOpportunities.map { it.probability }.average()
        } else 0.0
        
        val opportunitiesByStage = opportunities.groupBy { it.stage }.mapValues { it.value.size }
        val valueByStage = opportunities.filter { !it.isFinalStage() }
            .groupBy { it.stage }.mapValues { it.sumOf { opp -> opp.estimatedValue } }
        
        val totalDeals = opportunities.size
        val wonDeals = opportunities.count { it.stage == OpportunityStage.WON }
        val wonDealsForConversion = opportunities.count { it.stage != OpportunityStage.PROSPECTING }
        
        val conversionRate = if (wonDealsForConversion > 0) {
            wonDeals.toDouble() / wonDealsForConversion
        } else 0.0
        
        val winRate = if (totalDeals > 0) {
            wonDeals.toDouble() / totalDeals
        } else 0.0
        
        // Date range for metrics
        val now = System.currentTimeMillis()
        val dateFrom = calculateDateRange(period).first
        val dateTo = calculateDateRange(period).second
        
        return SalesMetrics(
            totalOpportunities = totalOpportunities,
            totalPipelineValue = totalPipelineValue,
            totalWeightedValue = totalWeightedValue,
            averageDealSize = averageDealSize,
            averageProbability = averageProbability,
            opportunitiesByStage = opportunitiesByStage.mapKeys { it.key },
            valueByStage = valueByStage.mapKeys { it.key },
            conversionRate = conversionRate,
            winRate = winRate,
            period = period,
            dateFrom = dateFrom.toString(),
            dateTo = dateTo.toString()
        )
    }
    
    private fun calculateConversionRates(opportunities: List<OpportunityEntity>): Map<OpportunityStage, Double> {
        val conversionRates = mutableMapOf<OpportunityStage, Double>()
        
        OpportunityStage.getActiveStages().forEach { stage ->
            val stageCount = opportunities.count { it.stage == stage }
            val nextStage = stage.getNextStage()
            val nextStageCount = nextStage?.let { ns -> 
                opportunities.count { it.stage == ns } 
            } ?: 0
            
            conversionRates[stage] = if (stageCount > 0) {
                nextStageCount.toDouble() / stageCount
            } else 0.0
        }
        
        return conversionRates
    }
    
    private fun calculateStageAverageTimes(histories: List<DealHistoryEntity>): Map<OpportunityStage, Double> {
        val stageTimes = mutableMapOf<OpportunityStage, MutableList<Long>>()
        
        histories.forEach { history ->
            history.previousStage?.let { prevStage ->
                val stageTime = history.timestamp.toLong() - (System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000) // Simplified
                stageTimes.getOrPut(prevStage) { mutableListOf() }.add(stageTime)
            }
        }
        
        return stageTimes.mapValues { it.value.average() }
    }
    
    private fun calculateDateRange(period: String): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        
        return when (period.lowercase()) {
            "today" -> {
                val startOfDay = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    .parse(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()))?.time ?: 0
                Pair(startOfDay, now)
            }
            "week" -> Pair(now - (7 * 24 * 60 * 60 * 1000), now)
            "month" -> Pair(now - (30 * 24 * 60 * 60 * 1000), now)
            "quarter" -> Pair(now - (90 * 24 * 60 * 60 * 1000), now)
            "year" -> Pair(now - (365 * 24 * 60 * 60 * 1000), now)
            else -> Pair(now - (30 * 24 * 60 * 60 * 1000), now) // Default: 30 days
        }
    }
    
    private fun OpportunityEntity.isFinalStage(): Boolean {
        return stage == OpportunityStage.WON || stage == OpportunityStage.LOST
    }
    
    private fun parseTasksJson(): List<String> {
        return try {
            val cleanJson = tasksJson.trim('"')
            if (cleanJson.isEmpty()) emptyList() else cleanJson.split(",")
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    private fun gsonToJson(data: List<String>): String {
        return data.joinToString(",", "\"", "\"")
    }
}