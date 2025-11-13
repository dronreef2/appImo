package com.imovel.domain.model

/**
 * Modelo para histórico de movimentações de oportunidades
 */
data class DealHistory(
    val id: String = "",
    val opportunityId: String,
    val previousStage: OpportunityStage?,
    val newStage: OpportunityStage,
    val movedBy: String, // Usuário que fez a movimentação
    val notes: String? = null,
    val timestamp: String,
    val type: HistoryType,
    val metadata: Map<String, Any> = emptyMap()
) {
    
    /**
     * Calcula a duração em dias desde a movimentação anterior
     */
    fun getDurationSincePrevious(): Long {
        // Esta lógica seria implementada no repositório
        return 0L
    }
    
    /**
     * Determina se foi uma movimentação para frente
     */
    fun isForwardMovement(): Boolean {
        return previousStage?.let { prev ->
            prev.order < newStage.order
        } ?: true
    }
    
    /**
     * Determina se foi uma movimentação para trás
     */
    fun isBackwardMovement(): Boolean {
        return previousStage?.let { prev ->
            prev.order > newStage.order
        } ?: false
    }
}

/**
 * Tipos de eventos no histórico
 */
enum class HistoryType(val displayName: String) {
    STAGE_CHANGE(
        displayName = "Mudança de etapa"
    ),
    CREATED(
        displayName = "Criação"
    ),
    UPDATED(
        displayName = "Atualização"
    ),
    VALUE_CHANGED(
        displayName = "Valor alterado"
    ),
    PROBABILITY_CHANGED(
        displayName = "Probabilidade alterada"
    ),
    FOLLOWUP_SCHEDULED(
        displayName = "Follow-up agendado"
    ),
    TASK_ADDED(
        displayName = "Tarefa adicionada"
    ),
    TASK_COMPLETED(
        displayName = "Tarefa concluída"
    ),
    VISIT_SCHEDULED(
        displayName = "Visita agendada"
    ),
    VISIT_COMPLETED(
        displayName = "Visita realizada"
    ),
    PROPOSAL_SENT(
        displayName = "Proposta enviada"
    ),
    PROPOSAL_ACCEPTED(
        displayName = "Proposta aceita"
    ),
    PROPOSAL_DECLINED(
        displayName = "Proposta recusada"
    ),
    NEGOTIATION_STARTED(
        displayName = "Negociação iniciada"
    ),
    CONTRACT_SENT(
        displayName = "Contrato enviado"
    ),
    CONTRACT_SIGNED(
        displayName = "Contrato assinado"
    ),
    DEAL_WON(
        displayName = "Negócio ganho"
    ),
    DEAL_LOST(
        displayName = "Negócio perdido"
    ),
    DEAL_POSTPONED(
        displayName = "Negócio adiado"
    ),
    INTERNAL_NOTE(
        displayName = "Nota interna"
    ),
    EXTERNAL_NOTE(
        displayName = "Nota para cliente"
    ),
    SYSTEM_UPDATE(
        displayName = "Atualização do sistema"
    );
    
    companion object {
        fun getMovementTypes(): List<HistoryType> {
            return listOf(
                STAGE_CHANGE, CREATED, VALUE_CHANGED, PROBABILITY_CHANGED,
                PROPOSAL_SENT, PROPOSAL_ACCEPTED, PROPOSAL_DECLINED,
                NEGOTIATION_STARTED, CONTRACT_SENT, CONTRACT_SIGNED,
                DEAL_WON, DEAL_LOST
            )
        }
        
        fun getActivityTypes(): List<HistoryType> {
            return listOf(
                FOLLOWUP_SCHEDULED, TASK_ADDED, TASK_COMPLETED,
                VISIT_SCHEDULED, VISIT_COMPLETED, INTERNAL_NOTE, EXTERNAL_NOTE
            )
        }
    }
}