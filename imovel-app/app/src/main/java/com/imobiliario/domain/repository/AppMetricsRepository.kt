package com.imobiliario.domain.repository

import com.imobiliario.domain.model.*
import kotlinx.coroutines.flow.Flow

/**
 * Repository para métricas consolidadas do dashboard
 * Agrega dados de todos os módulos: Imóveis, Leads e Oportunidades
 */
interface AppMetricsRepository {
    
    /**
     * Fluxo de métricas consolidadas em tempo real
     */
    fun getDashboardMetrics(
        filters: DashboardFilters = DashboardFilters()
    ): Flow<DashboardUiState>
    
    /**
     * Métricas específicas do módulo de Imóveis
     */
    suspend fun getPropertyMetrics(
        timeRange: TimeRange = TimeRange.LAST_30_DAYS
    ): Result<PropertyDashboardMetrics>
    
    /**
     * Métricas específicas do módulo de Leads
     */
    suspend fun getLeadMetrics(
        timeRange: TimeRange = TimeRange.LAST_30_DAYS
    ): Result<LeadDashboardMetrics>
    
    /**
     * Métricas específicas do módulo de Oportunidades
     */
    suspend fun getOpportunityMetrics(
        timeRange: TimeRange = TimeRange.LAST_30_DAYS
    ): Result<OpportunityDashboardMetrics>
    
    /**
     * Status consolidado de sincronização
     */
    suspend fun getSyncStatus(): Result<SyncStatus>
    
    /**
     * Ações rápidas disponíveis para o usuário
     */
    suspend fun getQuickActions(): Result<List<QuickAction>>
    
    /**
     * Executar ação rápida
     */
    suspend fun executeQuickAction(
        actionId: String,
        parameters: Map<String, Any> = emptyMap()
    ): Result<QuickActionResult>
    
    /**
     * Atualizar filtros do dashboard
     */
    suspend fun updateDashboardFilters(
        filters: DashboardFilters
    ): Result<Unit>
    
    /**
     * Forçar atualização de todas as métricas
     */
    suspend fun refreshMetrics(): Result<DashboardMetrics>
    
    /**
     * Obter métricas de performance do sistema
     */
    suspend fun getSystemPerformanceMetrics(): Result<SystemPerformanceMetrics>
    
    /**
     * Registrar evento de analytics
     */
    suspend fun trackAnalyticsEvent(
        event: String,
        parameters: Map<String, Any> = emptyMap()
    ): Result<Unit>
    
    /**
     * Obter insights automáticos baseados nas métricas
     */
    suspend fun getAutomaticInsights(): Result<List<DashboardInsight>>
}

/**
 * Resultado da execução de ação rápida
 */
data class QuickActionResult(
    val actionId: String,
    val success: Boolean,
    val message: String,
    val navigationRoute: String? = null,
    val data: Any? = null
)

/**
 * Métricas de performance do sistema
 */
data class SystemPerformanceMetrics(
    val databaseSize: Long,
    val memoryUsage: Long,
    val syncQueueSize: Int,
    val lastSyncDuration: Long,
    val averageResponseTime: Long,
    val errorRate: Double,
    val uptime: Long
)

/**
 * Insights automáticos do dashboard
 */
data class DashboardInsight(
    val id: String,
    val type: InsightType,
    val title: String,
    val message: String,
    val priority: InsightPriority,
    val action: String? = null,
    val actionLabel: String? = null,
    val data: Any? = null,
    val createdAt: java.util.Date = java.util.Date()
)

/**
 * Tipos de insights
 */
enum class InsightType {
    PERFORMANCE,     // Performance metrics
    TREND,          // Trends and patterns
    OPPORTUNITY,    // Business opportunities
    WARNING,        // Warnings and alerts
    RECOMMENDATION  // System recommendations
}

/**
 * Prioridade do insight
 */
enum class InsightPriority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}