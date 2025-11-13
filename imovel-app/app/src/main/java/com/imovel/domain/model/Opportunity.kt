package com.imovel.domain.model

import java.util.Date

/**
 * Modelo de dados para Oportunidade (Deal)
 * Representa uma oportunidade de venda no funil comercial
 */
data class Opportunity(
    val id: String = "",
    val title: String,
    val description: String? = null,
    
    // Relacionamentos
    val leadId: String,
    val propertyId: String?,
    val assignedRealtorId: String,
    
    // Dados comerciais
    val estimatedValue: Double,
    val probability: Int, // 0-100%
    val stage: OpportunityStage,
    
    // Informações de negócio
    val dealType: DealType,
    val commission: Double? = null, // Valor da comissão
    val tax: Double? = null, // Impostos aplicáveis
    
    // Status e qualidade
    val priority: OpportunityPriority = OpportunityPriority.MEDIUM,
    val score: Int = 0, // Score de qualidade da oportunidade
    val isActive: Boolean = true,
    
    // Controle de tempo
    val createdAt: String,
    val updatedAt: String,
    val lastActivityAt: String? = null,
    val expectedCloseDate: String? = null,
    
    // Planejamento de atividades
    val nextFollowUp: String? = null,
    val followUpNotes: String? = null,
    val tasks: List<String> = emptyList(), // Lista de tarefas pendentes
    
    // Campos de controle
    val createdBy: String,
    val modifiedBy: String? = null,
    val source: String = "MANUAL", // LEAD_CONVERSION, MANUAL, API, etc.
    
    // Dados específicos do Brasil
    val financingNeeded: Boolean = false,
    val financingAmount: Double? = null,
    val documentationReady: Boolean = false,
    
    // Observações internas
    val internalNotes: String? = null,
    val publicNotes: String? = null,
    
    // KPIs de conversão
    val visitsCount: Int = 0,
    val offersMade: Int = 0,
    val counterOffers: Int = 0,
    val documentsSigned: Int = 0
) {
    
    /**
     * Verifica se a oportunidade está em uma etapa final
     */
    fun isFinalStage(): Boolean {
        return stage == OpportunityStage.WON || stage == OpportunityStage.LOST
    }
    
    /**
     * Calcula o valor esperado da comissão
     */
    fun getExpectedCommission(): Double {
        return if (commission != null) {
            commission!! * (probability / 100.0)
        } else {
            estimatedValue * 0.03 * (probability / 100.0) // 3% padrão
        }
    }
    
    /**
     * Calcula o valor ponderado pelo risco
     */
    fun getWeightedValue(): Double {
        return estimatedValue * (probability / 100.0)
    }
    
    /**
     * Determina se está vencida
     */
    fun isOverdue(): Boolean {
        return expectedCloseDate?.let { expected ->
            val now = System.currentTimeMillis()
            expected.toLong() < now && !isFinalStage()
        } ?: false
    }
    
    /**
     * Determina se está quente (alta probabilidade e valor)
     */
    fun isHot(): Boolean {
        return probability >= 80 && estimatedValue >= 500000 && !isFinalStage()
    }
    
    /**
     * Determina se é uma oportunidade de alto valor
     */
    fun isHighValue(): Boolean {
        return estimatedValue >= 1000000
    }
    
    /**
     * Calcula a urgência baseada na data de fechamento esperada
     */
    fun getUrgencyLevel(): UrgencyLevel {
        return expectedCloseDate?.let { expected ->
            val now = System.currentTimeMillis()
            val daysDiff = (expected.toLong() - now) / (1000 * 60 * 60 * 24)
            
            when {
                daysDiff < 0 -> UrgencyLevel.OVERDUE
                daysDiff <= 3 -> UrgencyLevel.URGENT
                daysDiff <= 7 -> UrgencyLevel.HIGH
                daysDiff <= 30 -> UrgencyLevel.MEDIUM
                else -> UrgencyLevel.LOW
            }
        } ?: UrgencyLevel.LOW
    }
}

/**
 * Enum para as etapas do funil de vendas
 */
enum class OpportunityStage(val displayName: String, val order: Int, val colorCode: String) {
    PROSPECTING(
        displayName = "Prospecção",
        order = 1,
        colorCode = "#6B7280" // Cinza
    ),
    QUALIFICATION(
        displayName = "Qualificação", 
        order = 2,
        colorCode = "#3B82F6" // Azul
    ),
    PROPOSAL(
        displayName = "Proposta",
        order = 3,
        colorCode = "#F59E0B" // Amarelo
    ),
    NEGOTIATION(
        displayName = "Negociação",
        order = 4,
        colorCode = "#EF4444" // Vermelho
    ),
    CLOSING(
        displayName = "Fechamento",
        order = 5,
        colorCode = "#10B981" // Verde
    ),
    WON(
        displayName = "Ganho",
        order = 6,
        colorCode = "#059669" // Verde escuro
    ),
    LOST(
        displayName = "Perdido",
        order = 7,
        colorCode = "#DC2626" // Vermelho escuro
    );
    
    companion object {
        fun fromString(value: String): OpportunityStage? {
            return values().find { it.name.equals(value, ignoreCase = true) }
        }
        
        fun getActiveStages(): List<OpportunityStage> {
            return values().filter { it !in listOf(WON, LOST) }
        }
        
        fun getFinalStages(): List<OpportunityStage> {
            return listOf(WON, LOST)
        }
    }
    
    /**
     * Move para a próxima etapa lógica
     */
    fun getNextStage(): OpportunityStage? {
        return when (this) {
            PROSPECTING -> QUALIFICATION
            QUALIFICATION -> PROPOSAL
            PROPOSAL -> NEGOTIATION
            NEGOTIATION -> CLOSING
            CLOSING -> WON
            WON, LOST -> null
        }
    }
    
    /**
     * Move para a etapa anterior lógica
     */
    fun getPreviousStage(): OpportunityStage? {
        return when (this) {
            PROSPECTING -> null
            QUALIFICATION -> PROSPECTING
            PROPOSAL -> QUALIFICATION
            NEGOTIATION -> PROPOSAL
            CLOSING -> NEGOTIATION
            WON, LOST -> CLOSING
        }
    }
}

/**
 * Tipos de negócio
 */
enum class DealType(val displayName: String) {
    SALE("Venda"),
    RENTAL("Locação"),
    VACATION_RENTAL("Temporada"),
    LEASE_TO_BUY("Aluguel com opção de compra"),
    COMMERCIAL_LEASE("Locação comercial")
}

/**
 * Prioridade da oportunidade
 */
enum class OpportunityPriority(val displayName: String, val level: Int) {
    LOW("Baixa", 1),
    MEDIUM("Média", 2),
    HIGH("Alta", 3),
    URGENT("Urgente", 4),
    CRITICAL("Crítica", 5)
}

/**
 * Níveis de urgência
 */
enum class UrgencyLevel(val displayName: String, val priority: Int) {
    LOW("Baixa", 1),
    MEDIUM("Média", 2),
    HIGH("Alta", 3),
    URGENT("Urgente", 4),
    OVERDUE("Vencida", 5)
}