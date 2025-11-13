package com.imovel.app.data.repository

import com.google.firebase.firestore.*
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.firestore.ktx.toObjects
import com.imovel.app.data.local.dao.LeadDao
import com.imovel.app.data.local.entity.InteractionEntity
import com.imovel.app.data.local.entity.LeadEntity
import com.imovel.app.domain.model.*
import com.imovel.app.domain.repository.LeadRepository
import com.imovel.app.utils.Result
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.*

/**
 * Implementação do LeadRepository seguindo arquitetura offline-first
 * Room como fonte única de verdade, Firebase para sincronização
 */
class LeadRepositoryImpl(
    private val leadDao: LeadDao,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage? = null // Opcional para documentos
) : LeadRepository {
    
    private val leadsCollection = firestore.collection("leads")
    private val interactionsCollection = firestore.collection("interactions")
    private val gson = com.google.gson.Gson()
    
    // ===== OPERAÇÕES LOCAIS (ROOM) =====
    
    override fun getAllLeads(): Flow<List<Lead>> {
        return leadDao.getAllLeads().map { entities ->
            entities.map { LeadEntity.toDomain(it) }
        }
    }
    
    override fun getLeadsByStatus(status: LeadStatus): Flow<List<Lead>> {
        return leadDao.getLeadsByStatus(status).map { entities ->
            entities.map { LeadEntity.toDomain(it) }
        }
    }
    
    override fun getLeadsByCorretor(corretorId: String): Flow<List<Lead>> {
        return leadDao.getLeadsByCorretor(corretorId).map { entities ->
            entities.map { LeadEntity.toDomain(it) }
        }
    }
    
    override fun getLeadsBySource(source: LeadSource): Flow<List<Lead>> {
        return leadDao.getLeadsBySource(source).map { entities ->
            entities.map { LeadEntity.toDomain(it) }
        }
    }
    
    override fun searchLeads(query: String): Flow<List<Lead>> {
        return leadDao.searchLeads(query).map { entities ->
            entities.map { LeadEntity.toDomain(it) }
        }
    }
    
    override fun getLeadById(leadId: String): Flow<Lead?> {
        return leadDao.getLeadById(leadId).map { entity ->
            entity?.let { LeadEntity.toDomain(it) }
        }
    }
    
    override suspend fun getLeadByIdBlocking(leadId: String): Lead? {
        return leadDao.getLeadByIdBlocking(leadId)?.let { LeadEntity.toDomain(it) }
    }
    
    // ===== OPERAÇÕES DE PERSISTÊNCIA =====
    
    override suspend fun createLead(lead: Lead): Result<String> {
        return try {
            val leadEntity = lead.toEntity().updated()
            
            // Salva no Room primeiro (offline-first)
            val leadId = leadDao.insertLead(leadEntity).toString()
            
            // Dispara sync em background
            syncSingleLeadWithFirebase(leadEntity)
            
            Result.Success(leadId)
        } catch (e: Exception) {
            Result.Error("Erro ao criar lead: ${e.message}")
        }
    }
    
    override suspend fun updateLead(lead: Lead): Result<Unit> {
        return try {
            val leadEntity = lead.toEntity().updated()
            
            // Atualiza no Room
            leadDao.updateLead(leadEntity)
            
            // Dispara sync em background
            syncSingleLeadWithFirebase(leadEntity)
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Erro ao atualizar lead: ${e.message}")
        }
    }
    
    override suspend fun updateLeadStatus(leadId: String, status: LeadStatus): Result<Unit> {
        return try {
            leadDao.updateLeadStatus(leadId, status)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Erro ao atualizar status: ${e.message}")
        }
    }
    
    override suspend fun assignLeadToCorretor(leadId: String, corretorId: String): Result<Unit> {
        return try {
            leadDao.assignLeadToCorretor(
                leadId, 
                corretorId, 
                "", // Nome será obtido do user profile
                System.currentTimeMillis()
            )
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Erro ao atribuir lead: ${e.message}")
        }
    }
    
    override suspend fun updateLeadQualification(leadId: String, qualification: Map<String, Any>): Result<Unit> {
        return try {
            val score = (qualification["score"] as? Int) ?: 0
            val level = when {
                score >= 80 -> "High"
                score >= 60 -> "Medium"
                score >= 40 -> "Low"
                else -> "Very Low"
            }
            
            leadDao.updateLeadQualification(leadId, score, level)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Erro ao atualizar qualificação: ${e.message}")
        }
    }
    
    override suspend fun convertToClient(leadId: String): Result<Unit> {
        return try {
            leadDao.markAsConverted(leadId, System.currentTimeMillis())
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Erro ao converter lead: ${e.message}")
        }
    }
    
    override suspend fun deleteLead(leadId: String): Result<Unit> {
        return try {
            leadDao.softDeleteLead(leadId)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Erro ao excluir lead: ${e.message}")
        }
    }
    
    // ===== OPERAÇÕES DE INTERAÇÕES =====
    
    override fun getLeadInteractions(leadId: String): Flow<List<Interaction>> {
        return leadDao.getLeadInteractions(leadId).map { entities ->
            entities.map { InteractionEntity.toDomain(it) }
        }
    }
    
    override suspend fun addInteraction(interaction: Interaction): Result<Unit> {
        return try {
            val interactionEntity = interaction.toEntity().updated()
            leadDao.insertInteraction(interactionEntity)
            
            // Atualiza último contato no lead se for uma interação real
            if (interaction.type != InteractionType.NOTE) {
                leadDao.updateLastContact(
                    interaction.leadId,
                    System.currentTimeMillis(),
                    interaction.type.name,
                    interaction.result
                )
            }
            
            // Sync da interação
            syncSingleInteractionWithFirebase(interactionEntity)
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Erro ao adicionar interação: ${e.message}")
        }
    }
    
    override suspend fun registerContactInteraction(
        leadId: String,
        type: InteractionType,
        content: String,
        result: String
    ): Result<Unit> {
        return try {
            val interaction = Interaction(
                id = UUID.randomUUID().toString(),
                leadId = leadId,
                type = type,
                title = "Contato ${type.getDisplayName()}",
                description = content,
                result = result,
                contactChannel = type.name,
                createdAt = System.currentTimeMillis(),
                isCompleted = true,
                isSuccessful = result.isNotEmpty()
            )
            
            addInteraction(interaction)
        } catch (e: Exception) {
            Result.Error("Erro ao registrar contato: ${e.message}")
        }
    }
    
    override suspend fun scheduleFollowUp(
        leadId: String,
        date: Long,
        note: String,
        interactionType: InteractionType
    ): Result<Unit> {
        return try {
            leadDao.scheduleFollowUp(leadId, date, note)
            
            // Cria interação de follow-up
            val followUpInteraction = Interaction(
                id = UUID.randomUUID().toString(),
                leadId = leadId,
                type = interactionType,
                title = "Follow-up Agendado",
                description = note,
                scheduledAt = date,
                isFollowUp = true,
                followUpNote = note
            )
            
            addInteraction(followUpInteraction)
        } catch (e: Exception) {
            Result.Error("Erro ao agendar follow-up: ${e.message}")
        }
    }
    
    // ===== FILTROS AVANÇADOS =====
    
    override suspend fun applyFilters(
        status: LeadStatus?,
        source: LeadSource?,
        corretorId: String?,
        dateRange: Pair<Long, Long>?,
        scoreRange: Pair<Int, Int>?
    ): Flow<List<Lead>> {
        return leadDao.getFilteredLeads(
            status = status,
            source = source,
            corretorId = corretorId,
            budgetMin = null, // Pode ser implementado se necessário
            budgetMax = null,
            scoreMin = scoreRange?.first,
            scoreMax = scoreRange?.second,
            startDate = dateRange?.first,
            endDate = dateRange?.second
        ).map { entities -> entities.map { LeadEntity.toDomain(it) } }
    }
    
    override fun getLeadsSorted(
        sortBy: LeadSortBy,
        ascending: Boolean
    ): Flow<List<Lead>> {
        return leadDao.getLeadsSorted(
            sortBy = sortBy.name,
            ascending = ascending
        ).map { entities -> entities.map { LeadEntity.toDomain(it) } }
    }
    
    // ===== ESTATÍSTICAS E RELATÓRIOS =====
    
    override suspend fun getLeadStats(startDate: Long, endDate: Long): Result<com.imovel.app.domain.repository.LeadStatistics> {
        return try {
            val totalLeads = leadDao.getAllLeadsSync().count()
            val statusCounts = leadDao.getLeadsCountByStatus()
            val conversionStats = leadDao.getConversionRate()
            
            val statistics = com.imovel.app.domain.repository.LeadStatistics(
                totalLeads = totalLeads,
                newLeads = statusCounts.find { it.status == LeadStatus.NOVO }?.count ?: 0,
                contactedLeads = statusCounts.find { it.status == LeadStatus.CONTATADO }?.count ?: 0,
                qualifiedLeads = statusCounts.find { it.status == LeadStatus.QUALIFICADO }?.count ?: 0,
                convertedLeads = statusCounts.find { it.status == LeadStatus.GANHO }?.count ?: 0,
                conversionRate = conversionStats.conversionRate,
                avgResponseTime = 24, // Pode ser calculado baseado em dados reais
                topSource = null, // Implementar se necessário
                leadsByStatus = statusCounts.associate { it.status to it.count }
            )
            
            Result.Success(statistics)
        } catch (e: Exception) {
            Result.Error("Erro ao obter estatísticas: ${e.message}")
        }
    }
    
    override suspend fun getConversionRates(): Result<Map<LeadSource, Double>> {
        return try {
            val sourceCounts = leadDao.getLeadsCountBySource()
            val conversionRates = sourceCounts.associate { sourceCount ->
                sourceCount.source to if (sourceCount.count > 0) {
                    100.0 * (sourceCount.count / sourceCounts.sumOf { it.count }.toDouble())
                } else 0.0
            }
            
            Result.Success(conversionRates)
        } catch (e: Exception) {
            Result.Error("Erro ao obter taxas de conversão: ${e.message}")
        }
    }
    
    override suspend fun getLeadsNeedingFollowUp(): Flow<List<Lead>> {
        return leadDao.getLeadsNeedingFollowUp().map { entities ->
            entities.map { LeadEntity.toDomain(it) }
        }
    }
    
    // ===== SINCRONIZAÇÃO =====
    
    override suspend fun syncWithFirebase(): Result<Unit> {
        return try {
            // Sync bidirecional
            syncLocalToFirebase()
            syncFirebaseToLocal()
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Erro na sincronização: ${e.message}")
        }
    }
    
    override suspend fun forceSync(): Result<Unit> {
        return syncWithFirebase()
    }
    
    override fun observeLeadChanges(): Flow<List<Lead>> {
        // Implementar listener do Firestore se necessário
        return getAllLeads()
    }
    
    override fun observeFollowUpReminders(): Flow<List<Lead>> {
        return getLeadsNeedingFollowUp()
    }
    
    // ===== MÉTODOS AUXILIARES =====
    
    private suspend fun syncSingleLeadWithFirebase(leadEntity: LeadEntity) {
        try {
            val leadData = leadEntity.toFirebaseMap()
            leadsCollection.document(leadEntity.id).set(leadData).await()
        } catch (e: Exception) {
            // Log do erro, mas não interrompe a operação local
        }
    }
    
    private suspend fun syncSingleInteractionWithFirebase(interactionEntity: InteractionEntity) {
        try {
            val interactionData = interactionEntity.toFirebaseMap()
            interactionsCollection.document(interactionEntity.id).set(interactionData).await()
        } catch (e: Exception) {
            // Log do erro, mas não interrompe a operação local
        }
    }
    
    private suspend fun syncLocalToFirebase() = coroutineScope {
        try {
            val localLeads = leadDao.getAllLeadsSync()
            val localInteractions = leadDao.getAllInteractions()
            
            val syncJobs = localLeads.map { lead ->
                async {
                    try {
                        val leadData = lead.toFirebaseMap()
                        leadsCollection.document(lead.id).set(leadData).await()
                    } catch (e: Exception) {
                        // Log do erro
                    }
                }
            } + localInteractions.map { interaction ->
                async {
                    try {
                        val interactionData = interaction.toFirebaseMap()
                        interactionsCollection.document(interaction.id).set(interactionData).await()
                    } catch (e: Exception) {
                        // Log do erro
                    }
                }
            }
            
            syncJobs.awaitAll()
        } catch (e: Exception) {
            // Log do erro geral
        }
    }
    
    private suspend fun syncFirebaseToLocal() = coroutineScope {
        try {
            // Busca leads não sincronizados do Firebase
            val query = leadsCollection.whereEqualTo("isSynced", false).get().await()
            val firebaseLeads = query.documents.mapNotNull { doc ->
                try {
                    val leadEntity = doc.toObject<LeadEntity>()
                    leadEntity?.copy(id = doc.id)
                } catch (e: Exception) {
                    null
                }
            }
            
            // Sincroniza interações também
            val interactionQuery = interactionsCollection.whereEqualTo("isSynced", false).get().await()
            val firebaseInteractions = interactionQuery.documents.mapNotNull { doc ->
                try {
                    val interactionEntity = doc.toObject<InteractionEntity>()
                    interactionEntity?.copy(id = doc.id)
                } catch (e: Exception) {
                    null
                }
            }
            
            // Insere/atualiza no Room
            if (firebaseLeads.isNotEmpty()) {
                leadDao.insertLeads(firebaseLeads.map { it.synced() })
            }
            
            // Processar interações...
            
        } catch (e: Exception) {
            // Log do erro
        }
    }
    
    // ===== EXTENSION FUNCTIONS =====
    
    private fun Lead.toEntity(): LeadEntity = LeadEntity(
        id = this.id,
        name = this.name,
        email = this.email,
        phone = this.phone,
        whatsapp = this.whatsapp,
        address = this.address,
        city = this.city,
        state = this.state,
        zipCode = this.zipCode,
        country = this.country,
        status = this.status,
        source = this.source,
        score = this.score,
        qualificationLevel = this.qualificationLevel,
        budget = this.budget,
        budgetMin = this.budgetMin,
        budgetMax = this.budgetMax,
        propertyTypePreference = this.propertyTypePreference,
        bedroomsPreferred = this.bedroomsPreferred,
        areaMin = this.areaMin,
        areaMax = this.areaMax,
        locationPreference = this.locationPreference,
        urgencyLevel = this.urgencyLevel,
        financing = this.financing,
        existingProperty = this.existingProperty,
        propertyToSell = this.propertyToSell,
        notes = this.notes,
        corretorId = this.corretorId,
        corretorName = this.corretorName,
        assignedAt = this.assignedAt,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        lastContactAt = this.lastContactAt,
        nextFollowUpAt = this.nextFollowUpAt,
        followUpNote = this.followUpNote,
        isActive = this.isActive,
        isFavorite = this.isFavorite,
        isPriority = this.isPriority,
        isConverted = this.isConverted,
        conversionDate = this.conversionDate,
        totalInteractions = this.totalInteractions,
        lastInteractionType = this.lastInteractionType,
        lastInteractionResult = this.lastInteractionResult,
        responseTime = this.responseTime
    )
    
    private fun Interaction.toEntity(): InteractionEntity = InteractionEntity(
        id = this.id,
        leadId = this.leadId,
        corretorId = this.corretorId,
        corretorName = this.corretorName,
        type = this.type,
        title = this.title,
        description = this.description,
        result = this.result,
        contactChannel = this.contactChannel,
        contactPhone = this.contactPhone,
        contactEmail = this.contactEmail,
        contactName = this.contactName,
        callDuration = this.callDuration,
        emailSubject = this.emailSubject,
        visitAddress = this.visitAddress,
        meetingLocation = this.meetingLocation,
        documentShared = this.documentShared,
        scheduledAt = this.scheduledAt,
        startedAt = this.startedAt,
        completedAt = this.completedAt,
        createdAt = this.createdAt,
        isCompleted = this.isCompleted,
        isSuccessful = this.isSuccessful,
        isFollowUp = this.isFollowUp,
        followUpNote = this.followUpNote,
        nextAction = this.nextAction,
        priority = this.priority,
        reminderScheduled = this.reminderScheduled,
        reminderAt = this.reminderAt
    )
    
    private fun LeadEntity.toFirebaseMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "email" to email,
        "phone" to phone,
        "whatsapp" to whatsapp,
        "address" to address,
        "city" to city,
        "state" to state,
        "zipCode" to zipCode,
        "country" to country,
        "status" to status.name,
        "source" to source.name,
        "score" to score,
        "qualificationLevel" to qualificationLevel,
        "budget" to budget,
        "budgetMin" to budgetMin,
        "budgetMax" to budgetMax,
        "propertyTypePreference" to propertyTypePreference,
        "bedroomsPreferred" to bedroomsPreferred,
        "areaMin" to areaMin,
        "areaMax" to areaMax,
        "locationPreference" to locationPreference,
        "urgencyLevel" to urgencyLevel,
        "financing" to financing,
        "existingProperty" to existingProperty,
        "propertyToSell" to propertyToSell,
        "notes" to notes,
        "corretorId" to (corretorId ?: ""),
        "corretorName" to corretorName,
        "assignedAt" to (assignedAt ?: 0),
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "lastContactAt" to (lastContactAt ?: 0),
        "nextFollowUpAt" to (nextFollowUpAt ?: 0),
        "followUpNote" to followUpNote,
        "isActive" to isActive,
        "isFavorite" to isFavorite,
        "isPriority" to isPriority,
        "isConverted" to isConverted,
        "conversionDate" to (conversionDate ?: 0),
        "totalInteractions" to totalInteractions,
        "lastInteractionType" to lastInteractionType,
        "lastInteractionResult" to lastInteractionResult,
        "responseTime" to responseTime,
        "isSynced" to true,
        "lastSyncAt" to System.currentTimeMillis()
    )
    
    private fun InteractionEntity.toFirebaseMap(): Map<String, Any> = mapOf(
        "id" to id,
        "leadId" to leadId,
        "corretorId" to (corretorId ?: ""),
        "corretorName" to corretorName,
        "type" to type.name,
        "title" to title,
        "description" to description,
        "result" to result,
        "contactChannel" to contactChannel,
        "contactPhone" to contactPhone,
        "contactEmail" to contactEmail,
        "contactName" to contactName,
        "callDuration" to callDuration,
        "emailSubject" to emailSubject,
        "visitAddress" to visitAddress,
        "meetingLocation" to meetingLocation,
        "documentShared" to documentShared,
        "scheduledAt" to (scheduledAt ?: 0),
        "startedAt" to (startedAt ?: 0),
        "completedAt" to (completedAt ?: 0),
        "createdAt" to createdAt,
        "isCompleted" to isCompleted,
        "isSuccessful" to isSuccessful,
        "isFollowUp" to isFollowUp,
        "followUpNote" to followUpNote,
        "nextAction" to nextAction,
        "priority" to priority.name,
        "reminderScheduled" to reminderScheduled,
        "reminderAt" to (reminderAt ?: 0),
        "isSynced" to true,
        "lastSyncAt" to System.currentTimeMillis()
    )
    
    private fun InteractionType.getDisplayName(): String = when (this) {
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
}