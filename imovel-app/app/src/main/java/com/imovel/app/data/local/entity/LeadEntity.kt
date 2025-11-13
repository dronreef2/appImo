package com.imovel.app.data.local.entity

import androidx.room.*
import com.google.firebase.firestore.ListenerRegistration
import com.imovel.app.data.local.converter.Converters
import com.imovel.app.domain.model.LeadSource
import com.imovel.app.domain.model.LeadStatus

/**
 * Entidade Room para Lead - Representa um cliente potencial no CRM
 * Armazena informações completas do lead com qualificação e atribuição
 */
@Entity(
    tableName = "leads",
    indices = [
        Index("status"),
        Index("source"),
        Index("corretorId"),
        Index("phone"),
        Index("email"),
        Index("createdAt"),
        Index("updatedAt")
    ],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["corretorId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
@TypeConverters(Converters::class)
data class LeadEntity(
    @PrimaryKey
    val id: String = "",
    
    // ===== DADOS PESSOAIS =====
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    
    // ===== ENDEREÇO E LOCALIZAÇÃO =====
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val zipCode: String = "",
    val country: String = "Brasil",
    
    // ===== QUALIFICAÇÃO DO LEAD =====
    val status: LeadStatus = LeadStatus.NOVO,
    val source: LeadSource = LeadSource.MANUAL,
    val score: Int = 0, // 0-100, automatic score calculation
    val qualificationLevel: String = "", // "High", "Medium", "Low"
    
    // ===== CRITÉRIOS DE BUSCA =====
    val budget: Double = 0.0,
    val budgetMin: Double = 0.0,
    val budgetMax: Double = 0.0,
    val propertyTypePreference: String = "", // "Apartamento", "Casa", "Terreno"
    val bedroomsPreferred: Int = 0,
    val areaMin: Double = 0.0,
    val areaMax: Double = 0.0,
    val locationPreference: String = "", // "Zona Sul", "Centro", "Barra da Tijuca"
    
    // ===== NECESSIDADE E INTERESSE =====
    val urgencyLevel: String = "", // "Urgente", "1-3 meses", "3-6 meses", "Mais de 6 meses"
    val financing: String = "", // "À vista", "Financiamento", "Consórcio"
    val existingProperty: Boolean = false,
    val propertyToSell: Boolean = false,
    val notes: String = "", // Notas gerais do lead
    
    // ===== ATRIBUIÇÃO =====
    val corretorId: String? = null, // Corretor responsável
    val corretorName: String = "",
    val assignedAt: Long? = null,
    
    // ===== TIMESTAMPS =====
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastContactAt: Long? = null,
    val nextFollowUpAt: Long? = null,
    val followUpNote: String = "",
    
    // ===== FLAGS E STATUS =====
    val isActive: Boolean = true,
    val isFavorite: Boolean = false,
    val isPriority: Boolean = false, // Lead VIP
    val isConverted: Boolean = false, // Já se tornou cliente
    val conversionDate: Long? = null,
    
    // ===== INTERAÇÕES RESUMIDAS =====
    val totalInteractions: Int = 0,
    val lastInteractionType: String = "", // "CALL", "EMAIL", "WHATSAPP", "VISIT"
    val lastInteractionResult: String = "",
    val responseTime: Long = 0, // Tempo de resposta em horas
    
    // ===== CAMPO PARA SINCRONIZAÇÃO =====
    val isSynced: Boolean = false,
    val lastSyncAt: Long? = null
) {
    
    companion object {
        /**
         * Converte Entity para Domain Model
         */
        fun toDomain(leadEntity: LeadEntity): com.imovel.app.domain.model.Lead {
            return com.imovel.app.domain.model.Lead(
                id = leadEntity.id,
                name = leadEntity.name,
                email = leadEntity.email,
                phone = leadEntity.phone,
                whatsapp = leadEntity.whatsapp,
                address = leadEntity.address,
                city = leadEntity.city,
                state = leadEntity.state,
                zipCode = leadEntity.zipCode,
                country = leadEntity.country,
                status = leadEntity.status,
                source = leadEntity.source,
                score = leadEntity.score,
                qualificationLevel = leadEntity.qualificationLevel,
                budget = leadEntity.budget,
                budgetMin = leadEntity.budgetMin,
                budgetMax = leadEntity.budgetMax,
                propertyTypePreference = leadEntity.propertyTypePreference,
                bedroomsPreferred = leadEntity.bedroomsPreferred,
                areaMin = leadEntity.areaMin,
                areaMax = leadEntity.areaMax,
                locationPreference = leadEntity.locationPreference,
                urgencyLevel = leadEntity.urgencyLevel,
                financing = leadEntity.financing,
                existingProperty = leadEntity.existingProperty,
                propertyToSell = leadEntity.propertyToSell,
                notes = leadEntity.notes,
                corretorId = leadEntity.corretorId,
                corretorName = leadEntity.corretorName,
                assignedAt = leadEntity.assignedAt,
                createdAt = leadEntity.createdAt,
                updatedAt = leadEntity.updatedAt,
                lastContactAt = leadEntity.lastContactAt,
                nextFollowUpAt = leadEntity.nextFollowUpAt,
                followUpNote = leadEntity.followUpNote,
                isActive = leadEntity.isActive,
                isFavorite = leadEntity.isFavorite,
                isPriority = leadEntity.isPriority,
                isConverted = leadEntity.isConverted,
                conversionDate = leadEntity.conversionDate,
                totalInteractions = leadEntity.totalInteractions,
                lastInteractionType = leadEntity.lastInteractionType,
                lastInteractionResult = leadEntity.lastInteractionResult,
                responseTime = leadEntity.responseTime,
                isSynced = leadEntity.isSynced,
                lastSyncAt = leadEntity.lastSyncAt
            )
        }
    }
    
    /**
     * Atualiza timestamp de modificação
     */
    fun updated(): LeadEntity = copy(updatedAt = System.currentTimeMillis())
    
    /**
     * Marca como sincronizado
     */
    fun synced(): LeadEntity = copy(
        isSynced = true,
        lastSyncAt = System.currentTimeMillis()
    )
    
    /**
     * Atualiza último contato
     */
    fun withLastContact(type: String, result: String): LeadEntity = copy(
        lastContactAt = System.currentTimeMillis(),
        lastInteractionType = type,
        lastInteractionResult = result,
        updatedAt = System.currentTimeMillis()
    )
    
    /**
     * Agenda próximo follow-up
     */
    fun withFollowUp(date: Long, note: String): LeadEntity = copy(
        nextFollowUpAt = date,
        followUpNote = note,
        updatedAt = System.currentTimeMillis()
    )
    
    /**
     * Atualiza score
     */
    fun withScore(score: Int, level: String): LeadEntity = copy(
        score = score,
        qualificationLevel = level,
        updatedAt = System.currentTimeMillis()
    )
    
    /**
     * Converte para cliente
     */
    fun converted(): LeadEntity = copy(
        status = LeadStatus.GANHO,
        isConverted = true,
        conversionDate = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis()
    )
    
    /**
     * Converte para perdido
     */
    fun lost(reason: String = ""): LeadEntity = copy(
        status = LeadStatus.PERDIDO,
        updatedAt = System.currentTimeMillis()
    )
    
    /**
     * Retorna nome do status em português
     */
    fun getStatusDisplayName(): String = when (status) {
        LeadStatus.NOVO -> "Novo"
        LeadStatus.CONTATADO -> "Contatado"
        LeadStatus.QUALIFICADO -> "Qualificado"
        LeadStatus.VISITOU -> "Visitou"
        LeadStatus.NEGOCIANDO -> "Negociando"
        LeadStatus.PERDIDO -> "Perdido"
        LeadStatus.GANHO -> "Ganho"
    }
    
    /**
     * Retorna cor do status para UI
     */
    fun getStatusColor(): String = when (status) {
        LeadStatus.NOVO -> "#2196F3" // Azul
        LeadStatus.CONTATADO -> "#FF9800" // Laranja
        LeadStatus.QUALIFICADO -> "#4CAF50" // Verde
        LeadStatus.VISITOU -> "#9C27B0" // Roxo
        LeadStatus.NEGOCIANDO -> "#F44336" // Vermelho
        LeadStatus.PERDIDO -> "#757575" // Cinza
        LeadStatus.GANHO -> "#4CAF50" // Verde
    }
    
    /**
     * Retorna nome da fonte em português
     */
    fun getSourceDisplayName(): String = when (source) {
        LeadSource.MANUAL -> "Manual"
        LeadSource.WEBSITE -> "Site"
        LeadSource.PORTAL -> "Portal"
        LeadSource.REFERRAL -> "Indicação"
        LeadSource.SOCIAL -> "Redes Sociais"
        LeadSource.PHONE -> "Ligação"
        LeadSource.EMAIL -> "Email"
        LeadSource.EVENT -> "Evento"
        LeadSource.OTHER -> "Outros"
    }
    
    /**
     * Calcula urgência baseada em critérios
     */
    fun calculateUrgency(): String {
        val factors = mutableListOf<String>()
        
        if (urgencyLevel == "Urgente") return "Urgente"
        if (score >= 80) factors.add("Alto Score")
        if (budget > 1000000) factors.add("Alto Budget")
        if (existingProperty) factors.add("Troca")
        if (nextFollowUpAt != null && System.currentTimeMillis() > nextFollowUpAt!!) factors.add("Follow-up Pendente")
        
        return when {
            factors.size >= 2 -> "Alta"
            factors.size == 1 -> "Média"
            else -> "Baixa"
        }
    }
    
    /**
     * Retorna badge de qualificação para UI
     */
    fun getQualificationBadge(): String {
        return when {
            score >= 80 -> "🔥 Hot Lead"
            score >= 60 -> "⚡ Warm Lead"
            score >= 40 -> "🌡️ Qualified"
            score >= 20 -> "❄️ Cold Lead"
            else -> "📋 New Lead"
        }
    }
}