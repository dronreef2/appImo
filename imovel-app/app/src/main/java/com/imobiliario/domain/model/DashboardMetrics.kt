package com.imobiliario.domain.model

import java.util.Date

/**
 * Modelo de métricas consolidadas para o dashboard principal
 * Agrega estatísticas de todos os módulos: Imóveis, Leads e Oportunidades
 */
data class DashboardMetrics(
    // === MÉTRICAS DE IMÓVEIS ===
    val propertyMetrics: PropertyDashboardMetrics = PropertyDashboardMetrics(),
    
    // === MÉTRICAS DE LEADS ===
    val leadMetrics: LeadDashboardMetrics = LeadDashboardMetrics(),
    
    // === MÉTRICAS DE OPORTUNIDADES ===
    val opportunityMetrics: OpportunityDashboardMetrics = OpportunityDashboardMetrics(),
    
    // === MÉTRICAS CONSOLIDADAS ===
    val consolidatedMetrics: ConsolidatedMetrics = ConsolidatedMetrics(),
    
    // === METADATA ===
    val lastUpdated: Date = Date(),
    val dataSource: String = "local_database" // local_database, firebase, mixed
)

/**
 * Métricas específicas do módulo de Imóveis
 */
data class PropertyDashboardMetrics(
    val totalProperties: Int = 0,
    val availableProperties: Int = 0,
    val reservedProperties: Int = 0,
    val soldProperties: Int = 0,
    val monthlyPropertiesAdded: Int = 0,
    val averagePrice: Double = 0.0,
    val totalValue: Double = 0.0,
    val mostRecentProperty: Date? = null,
    val topPropertyTypes: List<PropertyTypeMetric> = emptyList(),
    val monthlyTrend: List<MonthlyMetric> = emptyList()
)

/**
 * Métricas específicas do módulo de Leads
 */
data class LeadDashboardMetrics(
    val totalLeads: Int = 0,
    val newLeads: Int = 0,
    val qualifiedLeads: Int = 0,
    val contactedLeads: Int = 0,
    val convertedLeads: Int = 0,
    val lostLeads: Int = 0,
    val conversionRate: Double = 0.0,
    val averageResponseTime: Long = 0, // em horas
    val topLeadSources: List<LeadSourceMetric> = emptyList(),
    val monthlyLeadTrend: List<MonthlyMetric> = emptyList(),
    val followUpsToday: Int = 0,
    val highPriorityLeads: Int = 0
)

/**
 * Métricas específicas do módulo de Oportunidades (Sales Funnel)
 */
data class OpportunityDashboardMetrics(
    val totalOpportunities: Int = 0,
    val opportunitiesByStage: Map<String, Int> = emptyMap(),
    val pipelineValue: Double = 0.0,
    val weightedPipelineValue: Double = 0.0,
    val averageDealValue: Double = 0.0,
    val conversionRate: Double = 0.0,
    val averageTimeInFunnel: Long = 0, // em dias
    val wonOpportunities: Int = 0,
    val lostOpportunities: Int = 0,
    val monthlyPerformance: List<MonthlyMetric> = emptyList(),
    val topPerformingStage: String = "",
    val conversionTimeByStage: Map<String, Long> = emptyMap()
)

/**
 * Métricas consolidadas de todo o sistema
 */
data class ConsolidatedMetrics(
    val totalActivities: Int = 0,
    val activeWorkflows: Int = 0,
    val pendingTasks: Int = 0,
    val systemHealth: String = "healthy", // healthy, warning, critical
    val syncStatus: SyncStatus = SyncStatus.UP_TO_DATE,
    val offlineMode: Boolean = false,
    val lastSyncTime: Date? = null,
    val totalDataSize: Long = 0L, // em bytes
    val performanceScore: Int = 0 // 0-100
)

/**
 * Métrica por tipo de propriedade
 */
data class PropertyTypeMetric(
    val type: String,
    val count: Int,
    val percentage: Double
)

/**
 * Métrica por fonte de lead
 */
data class LeadSourceMetric(
    val source: String,
    val count: Int,
    val percentage: Double,
    val conversionRate: Double
)

/**
 * Métrica mensal para tendências
 */
data class MonthlyMetric(
    val month: String, // formato: YYYY-MM
    val year: Int,
    val value: Int,
    val percentage: Double? = null
)

/**
 * Status de sincronização
 */
enum class SyncStatus(val description: String) {
    UP_TO_DATE("Sincronizado"),
    SYNCING("Sincronizando..."),
    OFFLINE("Offline"),
    ERROR("Erro de sincronização"),
    CONFLICT("Conflito detectado")
}

/**
 * Estados possíveis do dashboard
 */
sealed class DashboardUiState {
    object Loading : DashboardUiState()
    data class Success(val metrics: DashboardMetrics) : DashboardUiState()
    data class Error(val message: String, val cause: Throwable? = null) : DashboardUiState()
    object Empty : DashboardUiState()
}

/**
 * Filtros para dashboard
 */
data class DashboardFilters(
    val timeRange: TimeRange = TimeRange.LAST_30_DAYS,
    val includeArchived: Boolean = false,
    val brokerId: String? = null,
    val propertyTypes: List<String> = emptyList()
)

/**
 * Períodos de tempo para filtros
 */
enum class TimeRange(val displayName: String) {
    TODAY("Hoje"),
    LAST_7_DAYS("Últimos 7 dias"),
    LAST_30_DAYS("Últimos 30 dias"),
    LAST_90_DAYS("Últimos 90 dias"),
    THIS_YEAR("Este ano"),
    ALL_TIME("Todo o período")
}

/**
 * Tipos de ação rápida disponíveis
 */
data class QuickAction(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val type: QuickActionType,
    val priority: Int = 0,
    val enabled: Boolean = true,
    val badgeCount: Int? = null
)

/**
 * Tipos de ações rápidas
 */
enum class QuickActionType {
    ADD_PROPERTY,
    ADD_LEAD,
    ADD_OPPORTUNITY,
    VIEW_FUNNEL,
    CHECK_TASKS,
    SYNC_DATA,
    GENERATE_REPORT,
    VIEW_ANALYTICS,
    CALENDAR,
    MESSAGES,
    SETTINGS
}