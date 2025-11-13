package com.imobiliario.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imobiliario.domain.model.*
import com.imobiliario.presentation.viewmodel.HomeViewModel
import com.imobiliario.presentation.viewmodel.BottomNavItem

/**
 * Tela principal do dashboard com métricas em tempo real
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    onNavigateToPropertyList: () -> Unit = {},
    onNavigateToLeadList: () -> Unit = {},
    onNavigateToFunnel: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val selectedBottomItem by viewModel.selectedBottomNavItem.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    )
                )
            )
    ) {
        // Header do Dashboard
        DashboardHeader(
            lastRefresh = uiState.lastRefresh,
            onRefresh = { viewModel.refreshMetrics() },
            onSettingsClick = onNavigateToSettings
        )

        // Conteúdo principal
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            when {
                uiState.isLoading -> {
                    DashboardLoadingState()
                }
                uiState.error != null -> {
                    DashboardErrorState(
                        error = uiState.error,
                        onRetry = { viewModel.refreshMetrics() }
                    )
                }
                else -> {
                    DashboardContent(
                        uiState = uiState,
                        onQuickActionClick = { viewModel.executeQuickAction(it) },
                        onNavigateToPropertyList = onNavigateToPropertyList,
                        onNavigateToLeadList = onNavigateToLeadList,
                        onNavigateToFunnel = onNavigateToFunnel,
                        onNavigateToProfile = onNavigateToProfile
                    )
                }
            }
        }

        // Bottom Navigation
        BottomNavigationBar(
            selectedItem = selectedBottomItem,
            onItemSelected = { item ->
                when (item) {
                    BottomNavItem.HOME -> { /* Already on home */ }
                    BottomNavItem.PROPERTIES -> onNavigateToPropertyList()
                    BottomNavItem.LEADS -> onNavigateToLeadList()
                    BottomNavItem.FUNNEL -> onNavigateToFunnel()
                    BottomNavItem.PROFILE -> onNavigateToProfile()
                    BottomNavItem.SETTINGS -> onNavigateToSettings()
                }
                viewModel.setSelectedBottomNavItem(item)
            }
        )
    }

    // Snackbar para feedback de ações
    if (uiState.showActionSnackbar && uiState.lastActionResult != null) {
        SnackbarHost(
            hostState = remember { SnackbarHostState() }
        )
        
        LaunchedEffect(uiState.lastActionResult) {
            val snackbarResult = snackbarHostState.showSnackbar(
                message = uiState.lastActionResult!!.message,
                duration = SnackbarDuration.Long
            )
            viewModel.dismissSnackbar()
        }
    }
}

/**
 * Header do dashboard com título e ações
 */
@Composable
fun DashboardHeader(
    lastRefresh: java.util.Date?,
    onRefresh: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Dashboard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (lastRefresh != null) {
                        "Atualizado ${android.text.format.DateFormat.format("dd/MM HH:mm", lastRefresh)}"
                    } else {
                        "Carregando..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            
            Row {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Atualizar",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Configurações",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Conteúdo principal do dashboard
 */
@Composable
fun DashboardContent(
    uiState: HomeUiState,
    onQuickActionClick: (QuickAction) -> Unit,
    onNavigateToPropertyList: () -> Unit,
    onNavigateToLeadList: () -> Unit,
    onNavigateToFunnel: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 80.dp) // espaço para bottom nav
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        
        // Cards de métricas principais
        MetricsCards(
            metrics = uiState.metrics,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Ações rápidas
        QuickActionsSection(
            actions = uiState.quickActions,
            onActionClick = onQuickActionClick,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Insights automáticos
        InsightsSection(
            insights = uiState.insights,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Navegação rápida para módulos
        QuickNavigationSection(
            onNavigateToPropertyList = onNavigateToPropertyList,
            onNavigateToLeadList = onNavigateToLeadList,
            onNavigateToFunnel = onNavigateToFunnel,
            onNavigateToProfile = onNavigateToProfile,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Cards de métricas principais
 */
@Composable
fun MetricsCards(
    metrics: DashboardMetrics?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = "Visão Geral",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card de Imóveis
            MetricCard(
                title = "Imóveis",
                value = "${metrics?.propertyMetrics?.totalProperties ?: 0}",
                change = if ((metrics?.propertyMetrics?.monthlyPropertiesAdded ?: 0) > 0) {
                    "+${metrics?.propertyMetrics?.monthlyPropertiesAdded} este mês"
                } else {
                    "Sem novas adições"
                },
                icon = Icons.Default.Home,
                color = Color(0xFF4CAF50),
                modifier = Modifier.weight(1f)
            )
            
            // Card de Leads
            MetricCard(
                title = "Leads",
                value = "${metrics?.leadMetrics?.totalLeads ?: 0}",
                change = "${metrics?.leadMetrics?.conversionRate ?: 0.0}% conversão",
                icon = Icons.Default People,
                color = Color(0xFF2196F3),
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card de Pipeline
            MetricCard(
                title = "Pipeline",
                value = "R$ ${String.format("%.0f", metrics?.opportunityMetrics?.pipelineValue ?: 0.0)}",
                change = "${metrics?.opportunityMetrics?.conversionRate ?: 0.0}% conversão",
                icon = Icons.Default TrendingUp,
                color = Color(0xFFFF9800),
                modifier = Modifier.weight(1f)
            )
            
            // Card de Atividades
            MetricCard(
                title = "Atividades",
                value = "${metrics?.consolidatedMetrics?.pendingTasks ?: 0}",
                change = "tarefas pendentes",
                icon = Icons.Default Checklist,
                color = Color(0xFF9C27B0),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Card individual de métrica
 */
@Composable
fun MetricCard(
    title: String,
    value: String,
    change: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = change,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

/**
 * Seção de ações rápidas
 */
@Composable
fun QuickActionsSection(
    actions: List<QuickAction>,
    onActionClick: (QuickAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = "Ações Rápidas",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(actions) { action ->
                QuickActionCard(
                    action = action,
                    onClick = { onActionClick(action) }
                )
            }
        }
    }
}

/**
 * Card de ação rápida
 */
@Composable
fun QuickActionCard(
    action: QuickAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = action.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                
                if (action.badgeCount != null) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.error
                    ) {
                        Text(
                            text = action.badgeCount.toString(),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = action.description,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

/**
 * Seção de insights
 */
@Composable
fun InsightsSection(
    insights: List<DashboardInsight>,
    modifier: Modifier = Modifier
) {
    if (insights.isEmpty()) return
    
    Column(
        modifier = modifier
    ) {
        Text(
            text = "Insights",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        insights.forEach { insight ->
            InsightCard(
                insight = insight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }
    }
}

/**
 * Card de insight
 */
@Composable
fun InsightCard(
    insight: DashboardInsight,
    modifier: Modifier = Modifier
) {
    val priorityColor = when (insight.priority) {
        InsightPriority.LOW -> Color.Gray
        InsightPriority.MEDIUM -> Color(0xFFFF9800)
        InsightPriority.HIGH -> Color(0xFFFF5722)
        InsightPriority.CRITICAL -> Color(0xFFF44336)
    }
    
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(priorityColor)
                        .padding(end = 12.dp)
                )
                
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = insight.message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

/**
 * Seção de navegação rápida
 */
@Composable
fun QuickNavigationSection(
    onNavigateToPropertyList: () -> Unit,
    onNavigateToLeadList: () -> Unit,
    onNavigateToFunnel: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = "Navegação",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NavigationCard(
                title = "Imóveis",
                icon = Icons.Default.Home,
                onClick = onNavigateToPropertyList,
                modifier = Modifier.weight(1f)
            )
            
            NavigationCard(
                title = "Leads",
                icon = Icons.Default People,
                onClick = onNavigateToLeadList,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NavigationCard(
                title = "Funil",
                icon = Icons.Default.TrendingUp,
                onClick = onNavigateToFunnel,
                modifier = Modifier.weight(1f)
            )
            
            NavigationCard(
                title = "Perfil",
                icon = Icons.Default.Person,
                onClick = onNavigateToProfile,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Card de navegação
 */
@Composable
fun NavigationCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Estado de carregamento
 */
@Composable
fun DashboardLoadingState(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Carregando métricas...",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White
        )
    }
}

/**
 * Estado de erro
 */
@Composable
fun DashboardErrorState(
    error: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = "Erro",
            tint = Color.White,
            modifier = Modifier.size(64.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = error,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White.copy(alpha = 0.2f)
            )
        ) {
            Text(
                text = "Tentar Novamente",
                color = Color.White
            )
        }
    }
}

/**
 * Bottom Navigation Bar
 */
@Composable
fun BottomNavigationBar(
    selectedItem: BottomNavItem,
    onItemSelected: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        modifier = modifier
    ) {
        BottomNavItem.values().forEach { item ->
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = when (item) {
                            BottomNavItem.HOME -> Icons.Default.Home
                            BottomNavItem.PROPERTIES -> Icons.Default.HomeWork
                            BottomNavItem.LEADS -> Icons.Default People
                            BottomNavItem.FUNNEL -> Icons.Default.TrendingUp
                            BottomNavItem.PROFILE -> Icons.Default.Person
                            BottomNavItem.SETTINGS -> Icons.Default.Settings
                        },
                        contentDescription = item.title
                    )
                },
                label = { Text(item.title) },
                selected = selectedItem == item,
                onClick = { onItemSelected(item) }
            )
        }
    }
}