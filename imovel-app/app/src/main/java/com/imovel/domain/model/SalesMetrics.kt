package com.imovel.domain.model

/**
 * Modelo para métricas e relatórios de vendas
 */
data class SalesMetrics(
    // Métricas gerais
    val totalOpportunities: Int = 0,
    val totalPipelineValue: Double = 0.0,
    val totalWeightedValue: Double = 0.0,
    val averageDealSize: Double = 0.0,
    val averageProbability: Double = 0.0,
    
    // Métricas por etapa
    val opportunitiesByStage: Map<OpportunityStage, Int> = emptyMap(),
    val valueByStage: Map<OpportunityStage, Double> = emptyMap(),
    
    // Conversão e performance
    val conversionRate: Double = 0.0, // Taxa de conversão geral
    val stageConversionRates: Map<OpportunityStage, Double> = emptyMap(),
    val winRate: Double = 0.0, // Taxa de sucesso
    
    // Tempo médio
    val averageCycleTime: Double = 0.0, // Tempo médio do ciclo de vendas em dias
    val stageAverageTime: Map<OpportunityStage, Double> = emptyMap(), // Tempo médio por etapa
    
    // Período da análise
    val period: String,
    val dateFrom: String,
    val dateTo: String,
    
    // Métricas de atividade
    val totalActivities: Int = 0,
    val activitiesThisWeek: Int = 0,
    val activitiesToday: Int = 0,
    
    // Follow-ups
    val pendingFollowUps: Int = 0,
    val overdueFollowUps: Int = 0,
    val followUpsToday: Int = 0,
    
    // Oportunidades quentes
    val hotOpportunities: Int = 0,
    val highValueOpportunities: Int = 0,
    val overdueOpportunities: Int = 0,
    
    // Performance por corretor (se disponível)
    val realtorPerformance: Map<String, RealtorPerformance> = emptyMap()
) {
    
    /**
     * Calcula a eficiência do pipeline (valor/tempo)
     */
    fun getPipelineEfficiency(): Double {
        return if (averageCycleTime > 0) {
            totalWeightedValue / averageCycleTime
        } else {
            0.0
        }
    }
    
    /**
     * Determina a saúde do pipeline
     */
    fun getPipelineHealth(): PipelineHealth {
        val score = when {
            conversionRate >= 0.3 && winRate >= 0.7 -> PipelineHealth.EXCELLENT
            conversionRate >= 0.2 && winRate >= 0.5 -> PipelineHealth.GOOD
            conversionRate >= 0.1 && winRate >= 0.3 -> PipelineHealth.FAIR
            else -> PipelineHealth.POOR
        }
        return score
    }
    
    /**
     * Identifica gargalos no pipeline
     */
    fun getBottlenecks(): List<OpportunityStage> {
        val bottlenecks = mutableListOf<OpportunityStage>()
        
        // Identifica etapas com baixa conversão
        stageConversionRates.forEach { (stage, rate) ->
            if (rate < 0.1 && stage != OpportunityStage.WON && stage != OpportunityStage.LOST) {
                bottlenecks.add(stage)
            }
        }
        
        // Identifica etapas com tempo excessivo
        stageAverageTime.forEach { (stage, time) ->
            if (time > averageCycleTime * 0.3 && stage != OpportunityStage.WON && stage != OpportunityStage.LOST) {
                if (stage !in bottlenecks) {
                    bottlenecks.add(stage)
                }
            }
        }
        
        return bottlenecks
    }
    
    /**
     * Calcula o valor em risco (oportunidades com baixa probabilidade)
     */
    fun getAtRiskValue(): Double {
        return opportunitiesByStage.entries.sumOf { (stage, count) ->
            if (stage !in listOf(OpportunityStage.WON, OpportunityStage.LOST)) {
                val stageValue = valueByStage[stage] ?: 0.0
                val avgProbability = when (stage) {
                    OpportunityStage.PROSPECTING -> 0.1
                    OpportunityStage.QUALIFICATION -> 0.3
                    OpportunityStage.PROPOSAL -> 0.6
                    OpportunityStage.NEGOTIATION -> 0.8
                    OpportunityStage.CLOSING -> 0.9
                    else -> 0.0
                }
                stageValue * (1.0 - avgProbability)
            } else {
                0.0
            }
        }
    }
}

/**
 * Performance detalhada por corretor
 */
data class RealtorPerformance(
    val realtorId: String,
    val realtorName: String,
    val totalOpportunities: Int = 0,
    val wonDeals: Int = 0,
    val lostDeals: Int = 0,
    val totalValue: Double = 0.0,
    val wonValue: Double = 0.0,
    val winRate: Double = 0.0,
    val averageCycleTime: Double = 0.0,
    val totalActivities: Int = 0,
    val conversionRate: Double = 0.0,
    val score: Double = 0.0 // Score geral de performance
) {
    
    /**
     * Calcula a eficiência do corretor
     */
    fun getEfficiencyScore(): Double {
        return when {
            wonDeals > 0 -> (wonValue / totalValue) * (1.0 / (averageCycleTime / 30.0)) // Normaliza por 30 dias
            else -> 0.0
        }
    }
    
    /**
     * Determina o nível de performance
     */
    fun getPerformanceLevel(): RealtorLevel {
        return when {
            winRate >= 0.8 && totalOpportunities >= 10 -> RealtorLevel.EXPERT
            winRate >= 0.6 && totalOpportunities >= 5 -> RealtorLevel.SENIOR
            winRate >= 0.4 && totalOpportunities >= 3 -> RealtorLevel.JUNIOR
            else -> RealtorLevel.BEGINNER
        }
    }
}

/**
 * Níveis de saúde do pipeline
 */
enum class PipelineHealth(val displayName: String, val colorCode: String, val description: String) {
    EXCELLENT(
        displayName = "Excelente",
        colorCode = "#10B981",
        description = "Pipeline muito saudável com alta conversão e taxa de sucesso"
    ),
    GOOD(
        displayName = "Boa",
        colorCode = "#059669", 
        description = "Pipeline saudável com boa performance geral"
    ),
    FAIR(
        displayName = "Regular",
        colorCode = "#F59E0B",
        description = "Pipeline precisa de melhorias em conversão ou eficiência"
    ),
    POOR(
        displayName = "Ruim",
        colorCode = "#EF4444",
        description = "Pipeline com problemas significativos que requerem ação imediata"
    )
}

/**
 * Níveis de performance do corretor
 */
enum class RealtorLevel(val displayName: String, val description: String) {
    EXPERT(
        displayName = "Especialista",
        description = "Corretor experiente com alta performance comprovada"
    ),
    SENIOR(
        displayName = "Sênior", 
        description = "Corretor experiente com boa performance"
    ),
    JUNIOR(
        displayName = "Júnior",
        description = "Corretor em desenvolvimento com performance moderada"
    ),
    BEGINNER(
        displayName = "Iniciante",
        description = "Corretor iniciante ou em treinamento"
    )
}