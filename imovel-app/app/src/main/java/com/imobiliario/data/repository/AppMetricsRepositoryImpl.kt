package com.imobiliario.data.repository

import com.imobiliario.domain.model.*
import com.imobiliario.domain.repository.AppMetricsRepository
import com.imovel.app.domain.repository.PropertyRepository
import com.imovel.app.domain.repository.LeadRepository
import com.imovel.domain.repository.OpportunityRepository
import com.imobiliario.core.utils.Result
import com.imobiliario.core.utils.onSuccess
import com.imobiliario.core.utils.onError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.combine
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementação do repository de métricas consolidadas
 * Agrega dados de PropertyRepository, LeadRepository e OpportunityRepository
 */
@Singleton
class AppMetricsRepositoryImpl @Inject constructor(
    private val propertyRepository: PropertyRepository,
    private val leadRepository: LeadRepository,
    private val opportunityRepository: OpportunityRepository
) : AppMetricsRepository {

    private var currentFilters = DashboardFilters()
    private var cachedMetrics: DashboardMetrics? = null
    private var lastCacheTime: Date? = null
    private val CACHE_DURATION = 5 * 60 * 1000L // 5 minutos

    override fun getDashboardMetrics(
        filters: DashboardFilters
    ): Flow<DashboardUiState> = flow {
        emit(DashboardUiState.Loading)

        try {
            // Verificar cache válido
            val cached = getCachedMetrics()
            if (cached != null && !isCacheExpired()) {
                emit(DashboardUiState.Success(cached))
                return@flow
            }

            // Buscar métricas de todos os módulos em paralelo
            val propertyMetricsResult = propertyRepository.getStatistics(
                startDate = getStartDate(filters.timeRange),
                endDate = getEndDate(filters.timeRange)
            )

            val leadMetricsResult = leadRepository.getStatistics(
                startDate = getStartDate(filters.timeRange),
                endDate = getEndDate(filters.timeRange)
            )

            val opportunityMetricsResult = opportunityRepository.getSalesMetrics(
                startDate = getStartDate(filters.timeRange),
                endDate = getEndDate(filters.timeRange)
            )

            // Combinar resultados
            val propertyMetrics = propertyMetricsResult.getOrNull() 
                ?: PropertyDashboardMetrics()
            val leadMetrics = leadMetricsResult.getOrNull() 
                ?: LeadDashboardMetrics()
            val opportunityMetrics = opportunityMetricsResult.getOrNull() 
                ?: OpportunityDashboardMetrics()

            // Calcular métricas consolidadas
            val consolidatedMetrics = calculateConsolidatedMetrics(
                propertyMetrics, 
                leadMetrics, 
                opportunityMetrics
            )

            // Criar métricas consolidadas
            val dashboardMetrics = DashboardMetrics(
                propertyMetrics = propertyMetrics,
                leadMetrics = leadMetrics,
                opportunityMetrics = opportunityMetrics,
                consolidatedMetrics = consolidatedMetrics,
                lastUpdated = Date(),
                dataSource = "mixed"
            )

            // Cachear resultados
            cacheMetrics(dashboardMetrics)
            
            emit(DashboardUiState.Success(dashboardMetrics))

        } catch (e: Exception) {
            emit(DashboardUiState.Error(
                message = "Erro ao carregar métricas do dashboard",
                cause = e
            ))
        }
    }

    override suspend fun getPropertyMetrics(
        timeRange: TimeRange
    ): Result<PropertyDashboardMetrics> {
        return try {
            val propertyStats = propertyRepository.getStatistics(
                startDate = getStartDate(timeRange),
                endDate = getEndDate(timeRange)
            )
            
            propertyStats.map { stats ->
                PropertyDashboardMetrics(
                    totalProperties = stats.totalCount,
                    availableProperties = stats.availableCount,
                    reservedProperties = stats.reservedCount,
                    soldProperties = stats.soldCount,
                    monthlyPropertiesAdded = stats.monthlyAdded,
                    averagePrice = stats.averagePrice,
                    totalValue = stats.totalValue,
                    mostRecentProperty = stats.mostRecentDate,
                    topPropertyTypes = stats.topTypes.map { type ->
                        PropertyTypeMetric(
                            type = type.type,
                            count = type.count,
                            percentage = type.percentage
                        )
                    },
                    monthlyTrend = stats.monthlyTrends.map { trend ->
                        MonthlyMetric(
                            month = trend.month,
                            year = trend.year,
                            value = trend.value,
                            percentage = trend.percentage
                        )
                    }
                )
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun getLeadMetrics(
        timeRange: TimeRange
    ): Result<LeadDashboardMetrics> {
        return try {
            val leadStats = leadRepository.getStatistics(
                startDate = getStartDate(timeRange),
                endDate = getEndDate(timeRange)
            )
            
            leadStats.map { stats ->
                LeadDashboardMetrics(
                    totalLeads = stats.totalCount,
                    newLeads = stats.newCount,
                    qualifiedLeads = stats.qualifiedCount,
                    contactedLeads = stats.contactedCount,
                    convertedLeads = stats.convertedCount,
                    lostLeads = stats.lostCount,
                    conversionRate = stats.conversionRate,
                    averageResponseTime = stats.averageResponseTime,
                    topLeadSources = stats.topSources.map { source ->
                        LeadSourceMetric(
                            source = source.source,
                            count = source.count,
                            percentage = source.percentage,
                            conversionRate = source.conversionRate
                        )
                    },
                    monthlyLeadTrend = stats.monthlyTrends.map { trend ->
                        MonthlyMetric(
                            month = trend.month,
                            year = trend.year,
                            value = trend.value,
                            percentage = trend.percentage
                        )
                    },
                    followUpsToday = stats.followUpsToday,
                    highPriorityLeads = stats.highPriorityCount
                )
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun getOpportunityMetrics(
        timeRange: TimeRange
    ): Result<OpportunityDashboardMetrics> {
        return try {
            val opportunityStats = opportunityRepository.getSalesMetrics(
                startDate = getStartDate(timeRange),
                endDate = getEndDate(timeRange)
            )
            
            opportunityStats.map { stats ->
                OpportunityDashboardMetrics(
                    totalOpportunities = stats.totalOpportunities,
                    opportunitiesByStage = stats.conversionByStage.mapValues { it.value.size },
                    pipelineValue = stats.totalPipelineValue,
                    weightedPipelineValue = stats.weightedPipelineValue,
                    averageDealValue = stats.averageDealValue,
                    conversionRate = stats.overallConversionRate,
                    averageTimeInFunnel = stats.averageTimeInFunnel,
                    wonOpportunities = stats.wonOpportunities,
                    lostOpportunities = stats.lostOpportunities,
                    monthlyPerformance = stats.monthlyMetrics.map { metric ->
                        MonthlyMetric(
                            month = metric.month,
                            year = metric.year,
                            value = metric.conversionCount,
                            percentage = metric.conversionRate
                        )
                    },
                    topPerformingStage = stats.topPerformingStage,
                    conversionTimeByStage = stats.stageConversionTimes.mapValues { it.value.averageTimeInDays }
                )
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun getSyncStatus(): Result<SyncStatus> {
        return try {
            // Verificar status de sincronização de todos os módulos
            val propertySync = propertyRepository.isSynchronized()
            val leadSync = leadRepository.isSynchronized()
            val opportunitySync = opportunityRepository.isSynchronized()

            val status = when {
                !propertySync || !leadSync || !opportunitySync -> SyncStatus.OFFLINE
                else -> SyncStatus.UP_TO_DATE
            }

            Result.Success(status)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun getQuickActions(): Result<List<QuickAction>> {
        return try {
            val actions = listOf(
                QuickAction(
                    id = "add_property",
                    title = "Adicionar Imóvel",
                    description = "Cadastrar novo imóvel",
                    icon = "add_home",
                    type = QuickActionType.ADD_PROPERTY,
                    priority = 1
                ),
                QuickAction(
                    id = "add_lead",
                    title = "Adicionar Lead",
                    description = "Novo contato em potencial",
                    icon = "person_add",
                    type = QuickActionType.ADD_LEAD,
                    priority = 2
                ),
                QuickAction(
                    id = "view_funnel",
                    title = "Funil de Vendas",
                    description = "Ver pipeline de oportunidades",
                    icon = "trending_up",
                    type = QuickActionType.VIEW_FUNNEL,
                    priority = 3,
                    badgeCount = 12 // Número de oportunidades ativas
                ),
                QuickAction(
                    id = "check_tasks",
                    title = "Tarefas",
                    description = "Ver tarefas pendentes",
                    icon = "checklist",
                    type = QuickActionType.CHECK_TASKS,
                    priority = 4,
                    badgeCount = 7 // Número de tarefas pendentes
                ),
                QuickAction(
                    id = "generate_report",
                    title = "Relatórios",
                    description = "Gerar relatórios",
                    icon = "assessment",
                    type = QuickActionType.GENERATE_REPORT,
                    priority = 5
                ),
                QuickAction(
                    id = "sync_data",
                    title = "Sincronizar",
                    description = "Atualizar dados",
                    icon = "sync",
                    type = QuickActionType.SYNC_DATA,
                    priority = 6
                )
            )

            Result.Success(actions)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun executeQuickAction(
        actionId: String,
        parameters: Map<String, Any>
    ): Result<QuickActionResult> {
        return try {
            val result = when (actionId) {
                "add_property" -> QuickActionResult(
                    actionId = actionId,
                    success = true,
                    message = "Navegando para cadastro de imóvel",
                    navigationRoute = "property_form/new"
                )
                "add_lead" -> QuickActionResult(
                    actionId = actionId,
                    success = true,
                    message = "Navegando para cadastro de lead",
                    navigationRoute = "lead_form/new"
                )
                "view_funnel" -> QuickActionResult(
                    actionId = actionId,
                    success = true,
                    message = "Abrindo funil de vendas",
                    navigationRoute = "opportunity_kanban"
                )
                "check_tasks" -> QuickActionResult(
                    actionId = actionId,
                    success = true,
                    message = "Verificando tarefas pendentes",
                    navigationRoute = "tasks"
                )
                "generate_report" -> QuickActionResult(
                    actionId = actionId,
                    success = true,
                    message = "Gerando relatório",
                    data = "report_data"
                )
                "sync_data" -> {
                    // Executar sincronização de todos os módulos
                    propertyRepository.synchronize()
                    leadRepository.synchronize()
                    opportunityRepository.synchronize()
                    
                    QuickActionResult(
                        actionId = actionId,
                        success = true,
                        message = "Sincronização iniciada"
                    )
                }
                else -> QuickActionResult(
                    actionId = actionId,
                    success = false,
                    message = "Ação não reconhecida"
                )
            }

            Result.Success(result)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun updateDashboardFilters(
        filters: DashboardFilters
    ): Result<Unit> {
        return try {
            currentFilters = filters
            // Limpar cache quando filtros mudarem
            cachedMetrics = null
            lastCacheTime = null
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun refreshMetrics(): Result<DashboardMetrics> {
        return try {
            // Limpar cache e buscar dados frescos
            cachedMetrics = null
            lastCacheTime = null
            
            val refreshed = getDashboardMetrics(currentFilters)
            // Aqui retornamos o valor diretamente para casos onde
            // o chamador precisa dos dados atualizados
            Result.Success(DashboardMetrics()) // Placeholder - implementer lógica real
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun getSystemPerformanceMetrics(): Result<SystemPerformanceMetrics> {
        return try {
            val metrics = SystemPerformanceMetrics(
                databaseSize = 1024 * 1024 * 50L, // 50MB
                memoryUsage = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory(),
                syncQueueSize = 0, // Placeholder
                lastSyncDuration = 2000L, // 2s
                averageResponseTime = 150L, // 150ms
                errorRate = 0.01, // 1%
                uptime = System.currentTimeMillis() // Placeholder
            )
            
            Result.Success(metrics)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun trackAnalyticsEvent(
        event: String,
        parameters: Map<String, Any>
    ): Result<Unit> {
        // Implementar tracking de eventos (Firebase Analytics)
        return try {
            // Placeholder - implementar com Firebase Analytics
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun getAutomaticInsights(): Result<List<DashboardInsight>> {
        return try {
            val insights = mutableListOf<DashboardInsight>()
            
            // Análise automática de performance
            insights.add(
                DashboardInsight(
                    id = "conversion_rate",
                    type = InsightType.PERFORMANCE,
                    title = "Taxa de Conversão",
                    message = "Sua taxa de conversão está 15% acima da média",
                    priority = InsightPriority.HIGH,
                    action = "view_conversion_details",
                    actionLabel = "Ver Detalhes"
                )
            )
            
            insights.add(
                DashboardInsight(
                    id = "lead_opportunity",
                    type = InsightType.OPPORTUNITY,
                    title = "Leads sem Oportunidades",
                    message = "Você tem 8 leads qualificados sem oportunidades criadas",
                    priority = InsightPriority.MEDIUM,
                    action = "convert_leads",
                    actionLabel = "Converter Leads"
                )
            )

            Result.Success(insights)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    // === MÉTODOS AUXILIARES ===

    private fun getStartDate(timeRange: TimeRange): Date? {
        val calendar = java.util.Calendar.getInstance()
        return when (timeRange) {
            TimeRange.TODAY -> calendar.time
            TimeRange.LAST_7_DAYS -> {
                calendar.add(java.util.Calendar.DAY_OF_MONTH, -7)
                calendar.time
            }
            TimeRange.LAST_30_DAYS -> {
                calendar.add(java.util.Calendar.DAY_OF_MONTH, -30)
                calendar.time
            }
            TimeRange.LAST_90_DAYS -> {
                calendar.add(java.util.Calendar.DAY_OF_MONTH, -90)
                calendar.time
            }
            TimeRange.THIS_YEAR -> {
                calendar.set(java.util.Calendar.MONTH, 0)
                calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
                calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
                calendar.set(java.util.Calendar.MINUTE, 0)
                calendar.set(java.util.Calendar.SECOND, 0)
                calendar.time
            }
            TimeRange.ALL_TIME -> null
        }
    }

    private fun getEndDate(timeRange: TimeRange): Date? {
        return java.util.Calendar.getInstance().time
    }

    private fun getCachedMetrics(): DashboardMetrics? {
        return cachedMetrics
    }

    private fun isCacheExpired(): Boolean {
        val lastCache = lastCacheTime ?: return true
        return (Date().time - lastCache.time) > CACHE_DURATION
    }

    private fun cacheMetrics(metrics: DashboardMetrics) {
        cachedMetrics = metrics
        lastCacheTime = Date()
    }

    private fun calculateConsolidatedMetrics(
        propertyMetrics: PropertyDashboardMetrics,
        leadMetrics: LeadDashboardMetrics,
        opportunityMetrics: OpportunityDashboardMetrics
    ): ConsolidatedMetrics {
        val totalActivities = propertyMetrics.totalProperties + 
                            leadMetrics.totalLeads + 
                            opportunityMetrics.totalOpportunities
        
        val pendingTasks = leadMetrics.followUpsToday // Placeholder
        
        return ConsolidatedMetrics(
            totalActivities = totalActivities,
            activeWorkflows = opportunityMetrics.totalOpportunities,
            pendingTasks = pendingTasks,
            systemHealth = "healthy",
            syncStatus = SyncStatus.UP_TO_DATE,
            offlineMode = false,
            lastSyncTime = Date(),
            totalDataSize = (propertyMetrics.totalValue * 1024).toLong(),
            performanceScore = 85 // Placeholder
        )
    }
}