package com.imovel.app.data.local.entity

import androidx.room.*
import com.imovel.app.data.local.converter.Converters

/**
 * Entidade Room para Interaction - Representa interação com o lead
 * Histórico completo de contatos, ligações, emails, visitas, notas
 */
@Entity(
    tableName = "interactions",
    indices = [
        Index("leadId"),
        Index("type"),
        Index("createdAt"),
        Index("isFollowUp")
    ],
    foreignKeys = [
        ForeignKey(
            entity = LeadEntity::class,
            parentColumns = ["id"],
            childColumns = ["leadId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["corretorId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
@TypeConverters(Converters::class)
data class InteractionEntity(
    @PrimaryKey
    val id: String = "",
    
    // ===== RELACIONAMENTOS =====
    val leadId: String = "",
    val corretorId: String? = null,
    val corretorName: String = "",
    
    // ===== TIPO DE INTERAÇÃO =====
    val type: InteractionType = InteractionType.NOTE,
    
    // ===== CONTEÚDO =====
    val title: String = "",
    val description: String = "",
    val result: String = "", // Resultado da interação
    
    // ===== CONTATOS =====
    val contactChannel: String = "", // "Phone", "WhatsApp", "Email", "InPerson"
    val contactPhone: String = "",
    val contactEmail: String = "",
    val contactName: String = "", // Nome da pessoa contatada
    
    // ===== DADOS ESPECÍFICOS POR TIPO =====
    val callDuration: Long = 0, // Para chamadas (em segundos)
    val emailSubject: String = "", // Para emails
    val visitAddress: String = "", // Para visitas
    val meetingLocation: String = "", // Para reuniões
    val documentShared: String = "", // Documento compartilhado
    
    // ===== TIMING =====
    val scheduledAt: Long? = null, // Se foi agendada
    val startedAt: Long? = null, // Início real
    val completedAt: Long? = null, // Final real
    val createdAt: Long = System.currentTimeMillis(),
    
    // ===== FLAGS E STATUS =====
    val isCompleted: Boolean = false,
    val isSuccessful: Boolean = false, // Interação teve resultado positivo
    val isFollowUp: Boolean = false, // É um follow-up
    val followUpNote: String = "", // Nota para próximo contato
    val nextAction: String = "", // Próxima ação sugerida
    
    // ===== PRIORIDADE =====
    val priority: InteractionPriority = InteractionPriority.NORMAL,
    
    // ===== NOTIFICAÇÕES =====
    val reminderScheduled: Boolean = false,
    val reminderAt: Long? = null,
    
    // ===== SINCRONIZAÇÃO =====
    val isSynced: Boolean = false,
    val lastSyncAt: Long? = null
) {
    
    companion object {
        /**
         * Converte Entity para Domain Model
         */
        fun toDomain(interactionEntity: InteractionEntity): com.imovel.app.domain.model.Interaction {
            return com.imovel.app.domain.model.Interaction(
                id = interactionEntity.id,
                leadId = interactionEntity.leadId,
                corretorId = interactionEntity.corretorId,
                corretorName = interactionEntity.corretorName,
                type = interactionEntity.type,
                title = interactionEntity.title,
                description = interactionEntity.description,
                result = interactionEntity.result,
                contactChannel = interactionEntity.contactChannel,
                contactPhone = interactionEntity.contactPhone,
                contactEmail = interactionEntity.contactEmail,
                contactName = interactionEntity.contactName,
                callDuration = interactionEntity.callDuration,
                emailSubject = interactionEntity.emailSubject,
                visitAddress = interactionEntity.visitAddress,
                meetingLocation = interactionEntity.meetingLocation,
                documentShared = interactionEntity.documentShared,
                scheduledAt = interactionEntity.scheduledAt,
                startedAt = interactionEntity.startedAt,
                completedAt = interactionEntity.completedAt,
                createdAt = interactionEntity.createdAt,
                isCompleted = interactionEntity.isCompleted,
                isSuccessful = interactionEntity.isSuccessful,
                isFollowUp = interactionEntity.isFollowUp,
                followUpNote = interactionEntity.followUpNote,
                nextAction = interactionEntity.nextAction,
                priority = interactionEntity.priority,
                reminderScheduled = interactionEntity.reminderScheduled,
                reminderAt = interactionEntity.reminderAt,
                isSynced = interactionEntity.isSynced,
                lastSyncAt = interactionEntity.lastSyncAt
            )
        }
    }
    
    /**
     * Atualiza timestamp de modificação
     */
    fun updated(): InteractionEntity = copy(
        createdAt = System.currentTimeMillis()
    )
    
    /**
     * Marca como sincronizado
     */
    fun synced(): InteractionEntity = copy(
        isSynced = true,
        lastSyncAt = System.currentTimeMillis()
    )
    
    /**
     * Marca como completa
     */
    fun completed(successful: Boolean = true, result: String = ""): InteractionEntity = copy(
        isCompleted = true,
        isSuccessful = successful,
        result = result.ifEmpty { this.result },
        completedAt = System.currentTimeMillis()
    )
    
    /**
     * Agenda reminder
     */
    fun withReminder(at: Long, note: String = ""): InteractionEntity = copy(
        reminderScheduled = true,
        reminderAt = at,
        followUpNote = note
    )
    
    /**
     * Retorna nome do tipo em português
     */
    fun getTypeDisplayName(): String = when (type) {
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
    
    /**
     * Retorna ícone do tipo para UI
     */
    fun getTypeIcon(): String = when (type) {
        InteractionType.CALL -> "📞"
        InteractionType.WHATSAPP -> "💬"
        InteractionType.EMAIL -> "✉️"
        InteractionType.VISIT -> "🏠"
        InteractionType.MEETING -> "🤝"
        InteractionType.NOTE -> "📝"
        InteractionType.DOCUMENT -> "📄"
        InteractionType.FOLLOW_UP -> "🔄"
        InteractionType.OTHER -> "📋"
    }
    
    /**
     * Retorna cor do tipo para UI
     */
    fun getTypeColor(): String = when (type) {
        InteractionType.CALL -> "#4CAF50"      // Verde
        InteractionType.WHATSAPP -> "#25D366"  // Verde WhatsApp
        InteractionType.EMAIL -> "#2196F3"     // Azul
        InteractionType.VISIT -> "#FF9800"     // Laranja
        InteractionType.MEETING -> "#9C27B0"   // Roxo
        InteractionType.NOTE -> "#757575"      // Cinza
        InteractionType.DOCUMENT -> "#F44336"  // Vermelho
        InteractionType.FOLLOW_UP -> "#FF5722" // Laranja escuro
        InteractionType.OTHER -> "#607D8B"     // Azul cinza
    }
    
    /**
     * Retorna prioridade display
     */
    fun getPriorityDisplayName(): String = when (priority) {
        InteractionPriority.LOW -> "Baixa"
        InteractionPriority.NORMAL -> "Normal"
        InteractionPriority.HIGH -> "Alta"
        InteractionPriority.URGENT -> "Urgente"
    }
    
    /**
     * Retorna cor da prioridade
     */
    fun getPriorityColor(): String = when (priority) {
        InteractionPriority.LOW -> "#4CAF50"      // Verde
        InteractionPriority.NORMAL -> "#2196F3"   // Azul
        InteractionPriority.HIGH -> "#FF9800"     // Laranja
        InteractionPriority.URGENT -> "#F44336"   // Vermelho
    }
    
    /**
     * Formata duração da chamada
     */
    fun getFormattedCallDuration(): String {
        if (type != InteractionType.CALL || callDuration == 0L) return ""
        
        val minutes = callDuration / 60
        val seconds = callDuration % 60
        return if (minutes > 0) {
            "${minutes}:${seconds.toString().padStart(2, '0')}"
        } else {
            "${seconds}s"
        }
    }
    
    /**
     * Verifica se é interação recente (últimas 24h)
     */
    fun isRecent(): Boolean {
        return System.currentTimeMillis() - createdAt < 24 * 60 * 60 * 1000
    }
    
    /**
     * Verifica se precisa de follow-up
     */
    fun needsFollowUp(): Boolean {
        return !isCompleted && (nextAction.isNotEmpty() || followUpNote.isNotEmpty())
    }
}

// ===== ENUMS =====

enum class InteractionType {
    CALL,           // Ligação telefônica
    WHATSAPP,       // Conversa WhatsApp
    EMAIL,          // Email
    VISIT,          // Visita presencial
    MEETING,        // Reunião
    NOTE,           // Anotação manual
    DOCUMENT,       // Envio de documento
    FOLLOW_UP,      // Follow-up programado
    OTHER           // Outros
}

enum class InteractionPriority {
    LOW,            // Baixa prioridade
    NORMAL,         // Prioridade normal
    HIGH,           // Alta prioridade
    URGENT          // Urgente
}