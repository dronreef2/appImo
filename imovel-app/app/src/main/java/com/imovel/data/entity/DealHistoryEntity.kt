package com.imovel.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.imovel.domain.model.DealHistory
import com.imovel.domain.model.HistoryType
import com.imovel.domain.model.OpportunityStage
import com.google.firebase.firestore.GeoPoint
import java.util.Date

/**
 * Entidade Room para Histórico de Movimentações
 * Armazena todas as mudanças de status e atividades de oportunidades
 */
@Entity(
    tableName = "deal_history",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = OpportunityEntity::class,
            parentColumns = ["id"],
            childColumns = ["opportunityId"],
            onDelete = androidx.room.ForeignKey.CASCADE
        )
    ],
    indices = [
        androidx.room.Index("opportunityId"),
        androidx.room.Index("timestamp"),
        androidx.room.Index("type"),
        androidx.room.Index("movedBy")
    ]
)
@TypeConverters(DealHistoryConverters::class)
data class DealHistoryEntity(
    @PrimaryKey
    val id: String,
    
    // Relacionamento
    val opportunityId: String,
    
    // Mudanças de estágio
    val previousStage: OpportunityStage?,
    val newStage: OpportunityStage,
    
    // Controle
    val movedBy: String,
    val timestamp: String,
    val type: HistoryType,
    
    // Detalhes
    val notes: String?,
    
    // Metadados (stored as JSON string)
    val metadataJson: String,
    
    // Campos de sincronização
    val isSynced: Boolean = false,
    val syncTimestamp: String? = null
) {
    
    /**
     * Converte para modelo de domínio
     */
    fun toDomain(): DealHistory {
        return DealHistory(
            id = id,
            opportunityId = opportunityId,
            previousStage = previousStage,
            newStage = newStage,
            movedBy = movedBy,
            notes = notes,
            timestamp = timestamp,
            type = type,
            metadata = parseMetadataJson()
        )
    }
    
    /**
     * Cria histórico para mudança de estágio
     */
    companion object {
        fun createStageChangeHistory(
            opportunityId: String,
            previousStage: OpportunityStage?,
            newStage: OpportunityStage,
            userId: String,
            notes: String? = null
        ): DealHistoryEntity {
            return DealHistoryEntity(
                id = java.util.UUID.randomUUID().toString(),
                opportunityId = opportunityId,
                previousStage = previousStage,
                newStage = newStage,
                movedBy = userId,
                timestamp = System.currentTimeMillis().toString(),
                type = HistoryType.STAGE_CHANGE,
                notes = notes,
                metadataJson = gsonToJson(mapOf(
                    "stageFrom" to (previousStage?.displayName ?: "N/A"),
                    "stageTo" to newStage.displayName,
                    "isForward" to (previousStage?.let { it.order < newStage.order } ?: true)
                ))
            )
        }
        
        fun createActivityHistory(
            opportunityId: String,
            type: HistoryType,
            userId: String,
            notes: String?,
            metadata: Map<String, Any> = emptyMap()
        ): DealHistoryEntity {
            return DealHistoryEntity(
                id = java.util.UUID.randomUUID().toString(),
                opportunityId = opportunityId,
                previousStage = null,
                newStage = OpportunityStage.PROSPECTING, // Stage não se aplica para atividades
                movedBy = userId,
                timestamp = System.currentTimeMillis().toString(),
                type = type,
                notes = notes,
                metadataJson = gsonToJson(metadata)
            )
        }
        
        /**
         * Cria histórico para criação de oportunidade
         */
        fun createCreationHistory(
            opportunityId: String,
            userId: String,
            stage: OpportunityStage = OpportunityStage.PROSPECTING
        ): DealHistoryEntity {
            return DealHistoryEntity(
                id = java.util.UUID.randomUUID().toString(),
                opportunityId = opportunityId,
                previousStage = null,
                newStage = stage,
                movedBy = userId,
                timestamp = System.currentTimeMillis().toString(),
                type = HistoryType.CREATED,
                notes = "Oportunidade criada",
                metadataJson = gsonToJson(mapOf("initialStage" to stage.displayName))
            )
        }
        
        /**
         * Cria histórico para negócio ganho/perdido
         */
        fun createDealClosedHistory(
            opportunityId: String,
            type: HistoryType,
            userId: String,
            finalValue: Double? = null,
            reason: String? = null
        ): DealHistoryEntity {
            val metadata = mutableMapOf<String, Any>()
            finalValue?.let { metadata["finalValue"] = it }
            reason?.let { metadata["reason"] = it }
            
            return DealHistoryEntity(
                id = java.util.UUID.randomUUID().toString(),
                opportunityId = opportunityId,
                previousStage = OpportunityStage.CLOSING,
                newStage = if (type == HistoryType.DEAL_WON) OpportunityStage.WON else OpportunityStage.LOST,
                movedBy = userId,
                timestamp = System.currentTimeMillis().toString(),
                type = type,
                notes = reason ?: if (type == HistoryType.DEAL_WON) "Negócio ganho" else "Negócio perdido",
                metadataJson = gsonToJson(metadata)
            )
        }
    }
    
    /**
     * Marca como sincronizado
     */
    fun markAsSynced(): DealHistoryEntity {
        return copy(
            isSynced = true,
            syncTimestamp = System.currentTimeMillis().toString()
        )
    }
    
    /**
     * Adiciona metadado
     */
    fun addMetadata(key: String, value: Any): DealHistoryEntity {
        val metadata = parseMetadataJson().toMutableMap()
        metadata[key] = value
        return copy(metadataJson = gsonToJson(metadata))
    }
    
    private fun parseMetadataJson(): Map<String, Any> {
        return try {
            gsonFromJson(metadataJson) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    private fun gsonToJson(data: Map<String, Any>): String {
        // Simple JSON serialization (could use Gson or Moshi for production)
        return data.entries.joinToString(",", "{", "}") { (key, value) ->
            "\"$key\":\"$value\""
        }
    }
    
    private fun gsonFromJson(json: String): Map<String, Any>? {
        return try {
            val cleanJson = json.trim('{', '}')
            if (cleanJson.isEmpty()) return emptyMap()
            
            cleanJson.split(",").associate { pair ->
                val (key, value) = pair.split(":", limit = 2)
                key.trim('"') to value.trim('"')
            }
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Type converters para DealHistoryEntity
 */
class DealHistoryConverters {
    
    @TypeConverter
    fun fromOpportunityStage(stage: OpportunityStage?): String? {
        return stage?.name
    }
    
    @TypeConverter
    fun toOpportunityStage(stageString: String?): OpportunityStage? {
        return stageString?.let { OpportunityStage.fromString(it) }
    }
    
    @TypeConverter
    fun fromHistoryType(type: HistoryType): String {
        return type.name
    }
    
    @TypeConverter
    fun toHistoryType(typeString: String): HistoryType {
        return try {
            HistoryType.valueOf(typeString)
        } catch (e: Exception) {
            HistoryType.UPDATE // Default para tipos desconhecidos
        }
    }
    
    @TypeConverter
    fun fromMap(map: Map<String, Any>): String {
        return map.entries.joinToString(",", "{", "}") { (key, value) ->
            "\"$key\":\"$value\""
        }
    }
    
    @TypeConverter
    fun toMap(json: String): Map<String, Any> {
        return try {
            val cleanJson = json.trim('{', '}')
            if (cleanJson.isEmpty()) return emptyMap()
            
            cleanJson.split(",").associate { pair ->
                val (key, value) = pair.split(":", limit = 2)
                key.trim('"') to value.trim('"')
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }
}