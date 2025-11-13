package com.imovel.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.imovel.domain.model.*
import java.util.Date

/**
 * Entidade Room para Oportunidade
 * Mapeia para tabela 'opportunities' no banco local
 */
@Entity(tableName = "opportunities")
@TypeConverters(OpportunityConverters::class)
data class OpportunityEntity(
    @PrimaryKey
    val id: String,
    
    // Dados básicos
    val title: String,
    val description: String?,
    
    // Relacionamentos
    val leadId: String,
    val propertyId: String?,
    val assignedRealtorId: String,
    
    // Valores e probabilidades
    val estimatedValue: Double,
    val probability: Int,
    val stage: OpportunityStage,
    
    // Tipo e valores
    val dealType: DealType,
    val commission: Double?,
    val tax: Double?,
    
    // Status e prioridades
    val priority: OpportunityPriority,
    val score: Int,
    val isActive: Boolean,
    
    // Timestamps
    val createdAt: String,
    val updatedAt: String,
    val lastActivityAt: String?,
    val expectedCloseDate: String?,
    
    // Follow-ups
    val nextFollowUp: String?,
    val followUpNotes: String?,
    
    // Tarefas (stored as JSON string)
    val tasksJson: String,
    
    // Controle
    val createdBy: String,
    val modifiedBy: String?,
    val source: String,
    
    // Dados específicos
    val financingNeeded: Boolean,
    val financingAmount: Double?,
    val documentationReady: Boolean,
    
    // Notas
    val internalNotes: String?,
    val publicNotes: String?,
    
    // Contadores
    val visitsCount: Int,
    val offersMade: Int,
    val counterOffers: Int,
    val documentsSigned: Int,
    
    // Campos de sincronização
    val isDirty: Boolean = false, // Para tracking de alterações pendentes de sync
    val lastSyncAt: String? = null,
    val syncError: String? = null
) {
    
    /**
     * Converte a entidade para modelo de domínio
     */
    fun toDomain(): Opportunity {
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
    
    /**
     * Atualiza campos de sync
     */
    fun markAsSynced(): OpportunityEntity {
        return copy(
            isDirty = false,
            syncError = null,
            lastSyncAt = System.currentTimeMillis().toString()
        )
    }
    
    fun markAsDirty(modifiedBy: String): OpportunityEntity {
        return copy(
            isDirty = true,
            modifiedBy = modifiedBy,
            updatedAt = System.currentTimeMillis().toString(),
            syncError = null
        )
    }
    
    /**
     * Atualiza estágio e marca como alterado
     */
    fun updateStage(
        newStage: OpportunityStage, 
        userId: String,
        notes: String?
    ): OpportunityEntity {
        return copy(
            stage = newStage,
            isDirty = true,
            modifiedBy = userId,
            updatedAt = System.currentTimeMillis().toString(),
            lastActivityAt = System.currentTimeMillis().toString(),
            internalNotes = notes?.let { 
                (internalNotes ?: "") + "\n[${
                    java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date())
                }] $userId: $it" 
            }
        )
    }
    
    /**
     * Adiciona visita e marca como alterado
     */
    fun addVisit(userId: String): OpportunityEntity {
        return copy(
            visitsCount = visitsCount + 1,
            isDirty = true,
            modifiedBy = userId,
            updatedAt = System.currentTimeMillis().toString(),
            lastActivityAt = System.currentTimeMillis().toString()
        )
    }
    
    /**
     * Programa follow-up
     */
    fun scheduleFollowUp(
        followUpDate: String,
        notes: String,
        userId: String
    ): OpportunityEntity {
        return copy(
            nextFollowUp = followUpDate,
            followUpNotes = notes,
            isDirty = true,
            modifiedBy = userId,
            updatedAt = System.currentTimeMillis().toString()
        )
    }
    
    /**
     * Marca como ganho
     */
    fun markAsWon(finalValue: Double, notes: String?, userId: String): OpportunityEntity {
        return copy(
            stage = OpportunityStage.WON,
            estimatedValue = finalValue,
            probability = 100,
            isDirty = true,
            modifiedBy = userId,
            updatedAt = System.currentTimeMillis().toString(),
            lastActivityAt = System.currentTimeMillis().toString(),
            internalNotes = notes?.let { 
                (internalNotes ?: "") + "\n[${
                    java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date())
                }] $userId: Negócio GANHO - $it" 
            }
        )
    }
    
    /**
     * Marca como perdido
     */
    fun markAsLost(reason: String, userId: String): OpportunityEntity {
        return copy(
            stage = OpportunityStage.LOST,
            probability = 0,
            isDirty = true,
            modifiedBy = userId,
            updatedAt = System.currentTimeMillis().toString(),
            lastActivityAt = System.currentTimeMillis().toString(),
            internalNotes = (internalNotes ?: "") + "\n[${
                java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date())
            }] $userId: Negócio PERDIDO - $reason"
        )
    }
    
    /**
     * Atualiza score
     */
    fun updateScore(newScore: Int, userId: String): OpportunityEntity {
        return copy(
            score = newScore,
            isDirty = true,
            modifiedBy = userId,
            updatedAt = System.currentTimeMillis().toString()
        )
    }
    
    /**
     * Adiciona tarefa
     */
    fun addTask(task: String, userId: String): OpportunityEntity {
        val tasks = parseTasksJson().toMutableList()
        tasks.add(task)
        return copy(
            tasksJson = gsonToJson(tasks),
            isDirty = true,
            modifiedBy = userId,
            updatedAt = System.currentTimeMillis().toString()
        )
    }
    
    /**
     * Remove tarefa
     */
    fun removeTask(task: String, userId: String): OpportunityEntity {
        val tasks = parseTasksJson().toMutableList()
        tasks.remove(task)
        return copy(
            tasksJson = gsonToJson(tasks),
            isDirty = true,
            modifiedBy = userId,
            updatedAt = System.currentTimeMillis().toString()
        )
    }
    
    private fun parseTasksJson(): List<String> {
        return try {
            gsonFromJson(tasksJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    private fun gsonToJson(data: List<String>): String {
        // Simple JSON serialization (could use Gson or Moshi for production)
        return data.joinToString(",", "\"", "\"")
    }
    
    private fun gsonFromJson(json: String): List<String>? {
        return try {
            json.trim('"').split(",")
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Type converters para OpportunityEntity
 */
class OpportunityConverters {
    
    @TypeConverter
    fun fromOpportunityStage(stage: OpportunityStage): String {
        return stage.name
    }
    
    @TypeConverter
    fun toOpportunityStage(stageString: String): OpportunityStage {
        return OpportunityStage.fromString(stageString) ?: OpportunityStage.PROSPECTING
    }
    
    @TypeConverter
    fun fromDealType(dealType: DealType): String {
        return dealType.name
    }
    
    @TypeConverter
    fun toDealType(dealTypeString: String): DealType {
        return DealType.values().find { it.name == dealTypeString } ?: DealType.SALE
    }
    
    @TypeConverter
    fun fromPriority(priority: OpportunityPriority): String {
        return priority.name
    }
    
    @TypeConverter
    fun toPriority(priorityString: String): OpportunityPriority {
        return OpportunityPriority.values().find { it.name == priorityString } ?: OpportunityPriority.MEDIUM
    }
    
    @TypeConverter
    fun fromStringList(list: List<String>): String {
        return list.joinToString(",")
    }
    
    @TypeConverter
    fun toStringList(string: String): List<String> {
        return if (string.isEmpty()) emptyList() else string.split(",")
    }
}