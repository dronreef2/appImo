package com.imobiliario.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imobiliario.domain.model.*
import com.imobiliario.domain.repository.AppMetricsRepository
import com.imobiliario.core.utils.Result
import com.imobiliario.core.utils.onSuccess
import com.imobiliario.core.utils.onError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

/**
 * ViewModel principal do dashboard com métricas em tempo real
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val appMetricsRepository: AppMetricsRepository
) : ViewModel() {

    private val _dashboardState = MutableStateFlow(HomeUiState())
    val dashboardState: StateFlow<HomeUiState> = _dashboardState.asStateFlow()

    private val _selectedBottomNavItem = MutableStateFlow(BottomNavItem.HOME)
    val selectedBottomNavItem: StateFlow<BottomNavItem> = _selectedBottomNavItem.asStateFlow()

    init {
        loadInitialData()
    }

    /**
     * Estado principal do dashboard
     */
    fun loadInitialData() {
        viewModelScope.launch {
            _dashboardState.update { it.copy(isLoading = true) }

            // Carregar métricas em tempo real
            getDashboardMetrics()

            // Carregar ações rápidas
            loadQuickActions()

            // Carregar insights automáticos
            loadAutomaticInsights()
        }
    }

    /**
     * Obter métricas consolidadas do dashboard
     */
    fun getDashboardMetrics() {
        viewModelScope.launch {
            appMetricsRepository.getDashboardMetrics().collect { state ->
                when (state) {
                    is DashboardUiState.Loading -> {
                        _dashboardState.update { it.copy(isLoading = true) }
                    }
                    is DashboardUiState.Success -> {
                        _dashboardState.update { 
                            it.copy(
                                isLoading = false,
                                metrics = state.metrics,
                                error = null
                            )
                        }
                    }
                    is DashboardUiState.Error -> {
                        _dashboardState.update { 
                            it.copy(
                                isLoading = false,
                                error = state.message
                            )
                        }
                    }
                    is DashboardUiState.Empty -> {
                        _dashboardState.update { it.copy(isLoading = false) }
                    }
                }
            }
        }
    }

    /**
     * Atualizar filtros do dashboard
     */
    fun updateFilters(filters: DashboardFilters) {
        viewModelScope.launch {
            appMetricsRepository.updateDashboardFilters(filters).onSuccess {
                getDashboardMetrics()
            }.onError { error ->
                _dashboardState.update { 
                    it.copy(
                        error = "Erro ao atualizar filtros: ${error.message}"
                    )
                }
            }
        }
    }

    /**
     * Carregar ações rápidas
     */
    private suspend fun loadQuickActions() {
        appMetricsRepository.getQuickActions().onSuccess { actions ->
            _dashboardState.update { 
                it.copy(quickActions = actions)
            }
        }.onError { error ->
            // Log error but don't block UI
        }
    }

    /**
     * Carregar insights automáticos
     */
    private suspend fun loadAutomaticInsights() {
        appMetricsRepository.getAutomaticInsights().onSuccess { insights ->
            _dashboardState.update { 
                it.copy(insights = insights)
            }
        }.onError { error ->
            // Log error but don't block UI
        }
    }

    /**
     * Executar ação rápida
     */
    fun executeQuickAction(action: QuickAction) {
        viewModelScope.launch {
            appMetricsRepository.executeQuickAction(
                actionId = action.id,
                parameters = emptyMap()
            ).onSuccess { result ->
                _dashboardState.update { 
                    it.copy(
                        lastActionResult = result,
                        showActionSnackbar = true
                    )
                }
                
                // Reset snackbar state after showing
                kotlinx.coroutines.delay(3000)
                _dashboardState.update { 
                    it.copy(showActionSnackbar = false)
                }
            }.onError { error ->
                _dashboardState.update { 
                    it.copy(
                        error = "Erro ao executar ação: ${error.message}"
                    )
                }
            }
        }
    }

    /**
     * Forçar atualização de todas as métricas
     */
    fun refreshMetrics() {
        viewModelScope.launch {
            _dashboardState.update { it.copy(isRefreshing = true) }
            
            appMetricsRepository.refreshMetrics().onSuccess { metrics ->
                _dashboardState.update { 
                    it.copy(
                        isRefreshing = false,
                        metrics = metrics,
                        lastRefresh = Date()
                    )
                }
            }.onError { error ->
                _dashboardState.update { 
                    it.copy(
                        isRefreshing = false,
                        error = "Erro ao atualizar métricas: ${error.message}"
                    )
                }
            }
        }
    }

    /**
     * Rastrear evento de analytics
     */
    fun trackAnalyticsEvent(event: String, parameters: Map<String, Any> = emptyMap()) {
        viewModelScope.launch {
            appMetricsRepository.trackAnalyticsEvent(event, parameters)
        }
    }

    /**
     * Navegação para telas específicas
     */
    fun navigateToPropertyList() {
        _selectedBottomNavItem.value = BottomNavItem.PROPERTIES
        trackAnalyticsEvent("navigation", mapOf("target" to "property_list"))
    }

    fun navigateToLeadList() {
        _selectedBottomNavItem.value = BottomNavItem.LEADS
        trackAnalyticsEvent("navigation", mapOf("target" to "lead_list"))
    }

    fun navigateToFunnel() {
        _selectedBottomNavItem.value = BottomNavItem.FUNNEL
        trackAnalyticsEvent("navigation", mapOf("target" to "opportunity_kanban"))
    }

    fun navigateToProfile() {
        _selectedBottomNavItem.value = BottomNavItem.PROFILE
        trackAnalyticsEvent("navigation", mapOf("target" to "profile"))
    }

    fun navigateToSettings() {
        _selectedBottomNavItem.value = BottomNavItem.SETTINGS
        trackAnalyticsEvent("navigation", mapOf("target" to "settings"))
    }

    /**
     * Limpar erro
     */
    fun clearError() {
        _dashboardState.update { it.copy(error = null) }
    }

    /**
     * Atualizar item selecionado da bottom navigation
     */
    fun setSelectedBottomNavItem(item: BottomNavItem) {
        _selectedBottomNavItem.value = item
    }

    /**
     * Dismiss snackbar
     */
    fun dismissSnackbar() {
        _dashboardState.update { it.copy(showActionSnackbar = false) }
    }
}

/**
 * Estado principal do dashboard
 */
data class HomeUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val metrics: DashboardMetrics? = null,
    val quickActions: List<QuickAction> = emptyList(),
    val insights: List<DashboardInsight> = emptyList(),
    val filters: DashboardFilters = DashboardFilters(),
    val error: String? = null,
    val showActionSnackbar: Boolean = false,
    val lastActionResult: QuickActionResult? = null,
    val lastRefresh: Date? = null
)

/**
 * Itens da navegação inferior
 */
enum class BottomNavItem(val route: String, val icon: String, val title: String) {
    HOME("home", "home", "Início"),
    PROPERTIES("property_list", "home_work", "Imóveis"),
    LEADS("lead_list", "people", "Leads"),
    FUNNEL("opportunity_kanban", "trending_up", "Funil"),
    PROFILE("profile", "person", "Perfil")
}

/**
 * Métricas específicas para cards do dashboard
 */
data class DashboardCardData(
    val title: String,
    val value: String,
    val change: String,
    val changeType: ChangeType,
    val icon: String,
    val color: String
)

/**
 * Tipo de mudança (positivo/negativo)
 */
enum class ChangeType {
    INCREASE,
    DECREASE,
    NEUTRAL
}

/**
 * Tipo de seção no dashboard
 */
sealed class DashboardSection {
    object Metrics : DashboardSection()
    object QuickActions : DashboardSection()
    object Insights : DashboardSection()
    object RecentActivity : DashboardSection()
    object Performance : DashboardSection()
}