package com.imovel.app.data.local.converter

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.imovel.app.domain.model.*

/**
 * Converters para Room Database
 * Converte tipos complexos (enums, listas, maps) para tipos simples do SQLite
 */
class Converters {
    
    private val gson = Gson()
    
    // ===== PROPERTY TYPE =====
    
    @TypeConverter
    fun propertyTypeToString(propertyType: PropertyType): String {
        return propertyType.name
    }
    
    @TypeConverter
    fun stringToPropertyType(string: String): PropertyType {
        return PropertyType.valueOf(string)
    }
    
    // ===== PROPERTY STATUS =====
    
    @TypeConverter
    fun propertyStatusToString(status: PropertyStatus): String {
        return status.name
    }
    
    @TypeConverter
    fun stringToPropertyStatus(string: String): PropertyStatus {
        return PropertyStatus.valueOf(string)
    }
    
    // ===== SYNC STATUS =====
    
    @TypeConverter
    fun syncStatusToString(status: SyncStatus): String {
        return status.name
    }
    
    @TypeConverter
    fun stringToSyncStatus(string: String): SyncStatus {
        return SyncStatus.valueOf(string)
    }
    
    // ===== PHOTO PROCESSING STATUS =====
    
    @TypeConverter
    fun photoProcessingStatusToString(status: PhotoProcessingStatus): String {
        return status.name
    }
    
    @TypeConverter
    fun stringToPhotoProcessingStatus(string: String): PhotoProcessingStatus {
        return PhotoProcessingStatus.valueOf(string)
    }
    
    // ===== LISTAS DE STRINGS =====
    
    @TypeConverter
    fun stringListToJson(list: List<String>): String? {
        return if (list.isEmpty()) null else gson.toJson(list)
    }
    
    @TypeConverter
    fun jsonToStringList(json: String?): List<String> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson<List<String>>(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // ===== MAP (String, Any) =====
    
    @TypeConverter
    fun mapToJson(map: Map<String, Any>): String? {
        return if (map.isEmpty()) null else gson.toJson(map)
    }
    
    @TypeConverter
    fun jsonToMap(json: String?): Map<String, Any> {
        if (json.isNullOrEmpty()) return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, Any>>() {}.type
            gson.fromJson<Map<String, Any>>(json, type)
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    // ===== LISTAS DE COORDENADAS =====
    
    @TypeConverter
    fun coordenadasListToJson(list: List<Coordenadas>): String? {
        return if (list.isEmpty()) null else gson.toJson(list)
    }
    
    @TypeConverter
    fun jsonToCoordenadasList(json: String?): List<Coordenadas> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = object : TypeToken<List<Coordenadas>>() {}.type
            gson.fromJson<List<Coordenadas>>(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // ===== HISTÓRICO DE PREÇOS =====
    
    @TypeConverter
    fun historicoPrecosToJson(historico: List<PrecoHistory>): String? {
        return if (historico.isEmpty()) null else gson.toJson(historico)
    }
    
    @TypeConverter
    fun jsonToHistoricoPrecos(json: String?): List<PrecoHistory> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = object : TypeToken<List<PrecoHistory>>() {}.type
            gson.fromJson<List<PrecoHistory>>(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // ===== AGENDAMENTOS =====
    
    @TypeConverter
    fun agendamentosToJson(agendamentos: List<AgendamentoVisita>): String? {
        return if (agendamentos.isEmpty()) null else gson.toJson(agendamentos)
    }
    
    @TypeConverter
    fun jsonToAgendamentos(json: String?): List<AgendamentoVisita> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = object : TypeToken<List<AgendamentoVisita>>() {}.type
            gson.fromJson<List<AgendamentoVisita>>(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // ===== UTILITÁRIOS PARA SERIALIZAÇÃO =====
    
    /**
     * Serializa objeto qualquer para JSON
     */
    fun anyToJson(obj: Any): String? {
        return try {
            gson.toJson(obj)
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Deserializa JSON para objeto específico
     */
    fun <T> jsonToAny(json: String?, clazz: Class<T>): T? {
        if (json.isNullOrEmpty()) return null
        return try {
            gson.fromJson(json, clazz)
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Lista genérica para JSON
     */
    fun <T> listToJson(list: List<T>): String? {
        return if (list.isEmpty()) null else gson.toJson(list)
    }
    
    /**
     * JSON para lista genérica
     */
    fun <T> jsonToList(json: String?, clazz: Class<T>): List<T> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = TypeToken.getParameterized(List::class.java, clazz).type
            gson.fromJson<List<T>>(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // ===== LEAD STATUS =====
    
    @TypeConverter
    fun leadStatusToString(status: LeadStatus): String {
        return status.name
    }
    
    @TypeConverter
    fun stringToLeadStatus(string: String): LeadStatus {
        return LeadStatus.valueOf(string)
    }
    
    // ===== LEAD SOURCE =====
    
    @TypeConverter
    fun leadSourceToString(source: LeadSource): String {
        return source.name
    }
    
    @TypeConverter
    fun stringToLeadSource(string: String): LeadSource {
        return LeadSource.valueOf(string)
    }
    
    // ===== INTERACTION TYPE =====
    
    @TypeConverter
    fun interactionTypeToString(type: InteractionType): String {
        return type.name
    }
    
    @TypeConverter
    fun stringToInteractionType(string: String): InteractionType {
        return InteractionType.valueOf(string)
    }
    
    // ===== INTERACTION PRIORITY =====
    
    @TypeConverter
    fun interactionPriorityToString(priority: InteractionPriority): String {
        return priority.name
    }
    
    @TypeConverter
    fun stringToInteractionPriority(string: String): InteractionPriority {
        return InteractionPriority.valueOf(string)
    }
    
    // ===== OPPORTUNITY STAGE =====
    
    @TypeConverter
    fun opportunityStageToString(stage: OpportunityStage): String {
        return stage.name
    }
    
    @TypeConverter
    fun stringToOpportunityStage(string: String): OpportunityStage {
        return OpportunityStage.fromString(string) ?: OpportunityStage.PROSPECTING
    }
    
    // ===== DEAL TYPE =====
    
    @TypeConverter
    fun dealTypeToString(dealType: DealType): String {
        return dealType.name
    }
    
    @TypeConverter
    fun stringToDealType(string: String): DealType {
        return DealType.values().find { it.name == string } ?: DealType.SALE
    }
    
    // ===== OPPORTUNITY PRIORITY =====
    
    @TypeConverter
    fun opportunityPriorityToString(priority: OpportunityPriority): String {
        return priority.name
    }
    
    @TypeConverter
    fun stringToOpportunityPriority(string: String): OpportunityPriority {
        return OpportunityPriority.values().find { it.name == string } ?: OpportunityPriority.MEDIUM
    }
    
    // ===== HISTORY TYPE =====
    
    @TypeConverter
    fun historyTypeToString(type: HistoryType): String {
        return type.name
    }
    
    @TypeConverter
    fun stringToHistoryType(string: String): HistoryType {
        return try {
            HistoryType.valueOf(string)
        } catch (e: Exception) {
            HistoryType.UPDATE // Default para tipos desconhecidos
        }
    }
}