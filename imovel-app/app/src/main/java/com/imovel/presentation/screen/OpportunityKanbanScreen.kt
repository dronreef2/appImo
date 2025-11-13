package com.imovel.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imovel.domain.model.*
import com.imovel.presentation.viewmodel.OpportunityKanbanViewModel

/**
 * Tela principal do Funil de Vendas (Kanban)
 * Exibe oportunidades organizadas por etapa com drag & drop
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpportunityKanbanScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToForm: () -> Unit,
    onNavigateToReports: () -> Unit,
    viewModel: OpportunityKanbanViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    // Estados locais
    var showFilterDialog by remember { mutableStateOf(false) }
    var showReportsDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            OpportunityKanbanTopBar(
                onFilterClick = { showFilterDialog = true },
                onReportsClick = { showReportsDialog = true },
                onSyncClick = { viewModel.syncWithFirebase() }
            )
        },
        floatingActionButton = {
            OpportunityKanbanFAB(onNavigateToForm)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Cabeçalho com métricas
            OpportunityMetricsHeader(
                metrics = uiState.realTimeMetrics,
                isLoading = uiState.isLoading
            )
            
            // Conteúdo principal - Kanban
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                OpportunityKanbanContent(
                    opportunitiesByStage = uiState.opportunitiesByStage,
                    onOpportunityClick = onNavigateToDetail,
                    onMoveOpportunity = { opportunityId, newStage ->
                        viewModel.moveOpportunityToStage(opportunityId, newStage)
                    },
                    onMarkAsWon = { opportunityId ->
                        viewModel.markAsWon(opportunityId, 100000.0) // TODO: Pegar valor real
                    },
                    onMarkAsLost = { opportunityId ->
                        viewModel.markAsLost(opportunityId, "Cliente desistiu")
                    }
                )
            }
            
            // Mensagem de erro
            uiState.error?.let { error ->
                ErrorSnackbar(
                    message = error,
                    onDismiss = { viewModel.clearError() }
                )
            }
            
            // Indicador de sincronização
            if (uiState.isSyncing) {
                SyncIndicator()
            }
        }
    }
    
    // Diálogos
    if (showFilterDialog) {
        OpportunityFilterDialog(
            currentFilters = uiState,
            onFilterApplied = { filters ->
                viewModel.updateFilters(
                    searchQuery = filters.searchQuery,
                    stages = filters.filterStages,
                    realtorId = filters.selectedRealtorId,
                    minValue = filters.minValueFilter,
                    maxValue = filters.maxValueFilter
                )
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }
    
    if (showReportsDialog) {
        OpportunityReportsDialog(
            metrics = uiState.reportMetrics,
            conversionRates = uiState.conversionRates,
            stageTimeAnalytics = uiState.stageTimeAnalytics,
            onPeriodChanged = { period ->
                viewModel.updateReportPeriod(period)
            },
            onDismiss = { showReportsDialog = false }
        )
    }
}

/**
 * Top Bar da tela do Kanban
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpportunityKanbanTopBar(
    onFilterClick: () -> Unit,
    onReportsClick: () -> Unit,
    onSyncClick: () -> Unit
) {
    TopAppBar(
        title = { Text("Funil de Vendas") },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        actions = {
            IconButton(onClick = onFilterClick) {
                Icon(
                    Icons.Default.FilterList,
                    contentDescription = "Filtrar",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            
            IconButton(onClick = onReportsClick) {
                Icon(
                    Icons.Default.Analytics,
                    contentDescription = "Relatórios",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            
            IconButton(onClick = onSyncClick) {
                Icon(
                    Icons.Default.Sync,
                    contentDescription = "Sincronizar",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    )
}

/**
 * FAB para criar nova oportunidade
 */
@Composable
private fun OpportunityKanbanFAB(onNavigateToForm: () -> Unit) {
    FloatingActionButton(
        onClick = onNavigateToForm,
        containerColor = MaterialTheme.colorScheme.primary
    ) {
        Icon(
            Icons.Default.Add,
            contentDescription = "Nova Oportunidade",
            tint = MaterialTheme.colorScheme.onPrimary
        )
    }
}

/**
 * Cabeçalho com métricas resumidas
 */
@Composable
private fun OpportunityMetricsHeader(
    metrics: SalesMetrics?,
    isLoading: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Pipeline Overview",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            
            if (isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .height(60.dp)
                                .weight(1f)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
                }
            } else {
                metrics?.let { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MetricItem(
                            label = "Oportunidades",
                            value = m.totalOpportunities.toString(),
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        MetricItem(
                            label = "Valor Pipeline",
                            value = "R$ ${"%.0f".format(m.totalPipelineValue / 1000)}K",
                            color = MaterialTheme.colorScheme.secondary
                        )
                        
                        MetricItem(
                            label = "Taxa Conversão",
                            value = "${"%.1f".format(m.conversionRate * 100)}%",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Item de métrica individual
 */
@Composable
private fun MetricItem(
    label: String,
    value: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/**
 * Conteúdo principal do Kanban
 */
@Composable
private fun OpportunityKanbanContent(
    opportunitiesByStage: Map<OpportunityStage, List<Opportunity>>,
    onOpportunityClick: (String) -> Unit,
    onMoveOpportunity: (String, OpportunityStage) -> Unit,
    onMarkAsWon: (String) -> Unit,
    onMarkAsLost: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OpportunityStage.PROSPECTING.displayName.displayName
    }
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(
            items = OpportunityStage.values().filter { it != OpportunityStage.LOST }, // Excluir LOST do Kanban
            key = { it.name }
        ) { stage ->
            OpportunityKanbanColumn(
                stage = stage,
                opportunities = opportunitiesByStage[stage] ?: emptyList(),
                onOpportunityClick = onOpportunityClick,
                onMoveOpportunity = onMoveOpportunity,
                onMarkAsWon = onMarkAsWon,
                onMarkAsLost = onMarkAsLost
            )
        }
    }
}

/**
 * Coluna individual do Kanban
 */
@Composable
private fun OpportunityKanbanColumn(
    stage: OpportunityStage,
    opportunities: List<Opportunity>,
    onOpportunityClick: (String) -> Unit,
    onMoveOpportunity: (String, OpportunityStage) -> Unit,
    onMarkAsWon: (String) -> Unit,
    onMarkAsLost: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Color(stage.colorCode.substring(1).toLong(16) or 0xFF000000.toLong()),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(8.dp)
    ) {
        Text(
            text = stage.displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        if (opportunities.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhuma oportunidade",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        } else {
            opportunities.forEach { opportunity ->
                OpportunityKanbanCard(
                    opportunity = opportunity,
                    onClick = { onOpportunityClick(opportunity.id) },
                    onMoveForward = {
                        stage.getNextStage()?.let { nextStage ->
                            onMoveOpportunity(opportunity.id, nextStage)
                        }
                    },
                    onMoveBackward = {
                        stage.getPreviousStage()?.let { prevStage ->
                            onMoveOpportunity(opportunity.id, prevStage)
                        }
                    },
                    onMarkAsWon = { onMarkAsWon(opportunity.id) },
                    onMarkAsLost = { onMarkAsLost(opportunity.id) }
                )
                
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Card de oportunidade no Kanban
 */
@Composable
private fun OpportunityKanbanCard(
    opportunity: Opportunity,
    onClick: () -> Unit,
    onMoveForward: () -> Unit,
    onMoveBackward: () -> Unit,
    onMarkAsWon: () -> Unit,
    onMarkAsLost: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = opportunity.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Text(
                        text = "R$ ${"%.0f".format(opportunity.estimatedValue)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "${opportunity.probability}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            opportunity.probability >= 80 -> Color.Green
                            opportunity.probability >= 50 -> Color(0xFFFF9800) // Orange
                            else -> Color.Red
                        },
                        fontWeight = FontWeight.Bold
                    )
                    
                    Text(
                        text = "Score: ${opportunity.score}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Ações rápidas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Botões de movimentação
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onMoveBackward,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Voltar",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    
                    IconButton(
                        onClick = onMoveForward,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Avançar",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                
                // Ações especiais para etapas finais
                if (opportunity.stage == OpportunityStage.CLOSING) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onMarkAsWon,
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    Color.Green.copy(alpha = 0.1f),
                                    RoundedCornerShape(4.dp)
                                )
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Ganhar",
                                tint = Color.Green,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        
                        IconButton(
                            onClick = onMarkAsLost,
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    Color.Red.copy(alpha = 0.1f),
                                    RoundedCornerShape(4.dp)
                                )
                        ) {
                            Icon(
                                Icons.Default.Cancel,
                                contentDescription = "Perder",
                                tint = Color.Red,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            
            // Indicadores visuais
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Indicador de prioridade
                PriorityIndicator(priority = opportunity.priority)
                
                // Indicador de valor
                ValueIndicator(value = opportunity.estimatedValue)
                
                // Indicador de follow-up
                if (opportunity.nextFollowUp != null) {
                    FollowUpIndicator(date = opportunity.nextFollowUp!!)
                }
            }
        }
    }
}

/**
 * Indicador de prioridade
 */
@Composable
private fun PriorityIndicator(priority: OpportunityPriority) {
    val color = when (priority) {
        OpportunityPriority.LOW -> Color.Gray
        OpportunityPriority.MEDIUM -> Color(0xFFFF9800) // Orange
        OpportunityPriority.HIGH -> Color(0xFFFF5722) // Deep Orange
        OpportunityPriority.URGENT -> Color.Red
        OpportunityPriority.CRITICAL -> Color(0xFFB71C1C) // Dark Red
    }
    
    Box(
        modifier = Modifier
            .width(4.dp)
            .height(20.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
    )
}

/**
 * Indicador de valor
 */
@Composable
private fun ValueIndicator(value: Double) {
    val color = when {
        value >= 1000000 -> Color.Green
        value >= 500000 -> Color(0xFFFF9800) // Orange
        else -> Color.Gray
    }
    
    Text(
        text = when {
            value >= 1000000 -> "$$$$"
            value >= 500000 -> "$$$"
            value >= 200000 -> "$$"
            else -> "$"
        },
        style = MaterialTheme.typography.bodySmall,
        color = color,
        fontWeight = FontWeight.Bold
    )
}

/**
 * Indicador de follow-up
 */
@Composable
private fun FollowUpIndicator(date: String) {
    Icon(
        Icons.Default.Schedule,
        contentDescription = "Follow-up",
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(16.dp)
    )
}

/**
 * Snackbar para erros
 */
@Composable
private fun ErrorSnackbar(
    message: String,
    onDismiss: () -> Unit
) {
    Snackbar(
        modifier = Modifier.padding(16.dp),
        action = {
            TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    ) {
        Text(message)
    }
}

/**
 * Indicador de sincronização
 */
@Composable
private fun SyncIndicator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Sincronizando...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/**
 * Extensão para obter displayName das OpportunityStage
 */
private val OpportunityStage.displayName: String
    get() = this.displayName