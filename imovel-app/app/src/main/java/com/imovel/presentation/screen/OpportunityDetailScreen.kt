package com.imovel.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imovel.domain.model.*
import com.imovel.presentation.viewmodel.OpportunityDetailViewModel

/**
 * Tela de detalhes da Oportunidade
 * Exibe informações completas e permite ações sobre a oportunidade
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpportunityDetailScreen(
    opportunityId: String,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit,
    onNavigateToLead: (String) -> Unit,
    onNavigateToProperty: (String) -> Unit,
    viewModel: OpportunityDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    // Carregar dados ao entrar na tela
    LaunchedEffect(opportunityId) {
        viewModel.loadOpportunity(opportunityId)
    }
    
    // Observar navegação
    LaunchedEffect(uiState.navigationEvent) {
        when (val event = uiState.navigationEvent) {
            is NavigationEvent.EditOpportunity -> {
                onNavigateToEdit(event.opportunity.id)
                viewModel.clearNavigationEvent()
            }
            is NavigationEvent.LeadDetails -> {
                onNavigateToLead(event.leadId)
                viewModel.clearNavigationEvent()
            }
            is NavigationEvent.PropertyDetails -> {
                onNavigateToProperty(event.propertyId)
                viewModel.clearNavigationEvent()
            }
            null -> { /* No action needed */ }
        }
    }
    
    Scaffold(
        topBar = {
            OpportunityDetailTopBar(
                onNavigateBack = onNavigateBack,
                onEditClick = { viewModel.showEditDialog() },
                onDeleteClick = { /* TODO: Implementar delete */ }
            )
        },
        floatingActionButton = {
            OpportunityDetailFAB(
                opportunity = uiState.opportunity,
                onEditClick = { viewModel.showEditDialog() },
                onFollowUpClick = { viewModel.showFollowUpDialog() },
                onWonClick = { viewModel.showWonDialog() },
                onLostClick = { viewModel.showLostDialog() }
            )
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            uiState.opportunity?.let { opportunity ->
                OpportunityDetailContent(
                    opportunity = opportunity,
                    dealHistory = uiState.dealHistory,
                    onNavigateToLead = { viewModel.navigateToLead() },
                    onNavigateToProperty = { viewModel.navigateToProperty() },
                    onMoveToStage = { newStage, notes ->
                        viewModel.moveToStage(newStage, notes)
                    },
                    onAddVisit = { viewModel.addVisit() },
                    onAddTask = { task -> viewModel.addTask(task) },
                    onRemoveTask = { task -> viewModel.removeTask(task) }
                )
            } ?: run {
                // Estado de oportunidade não encontrada
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Oportunidade não encontrada")
                }
            }
        }
    }
    
    // Diálogos
    EditOpportunityDialog(
        show = uiState.showEditDialog,
        opportunity = uiState.opportunity,
        onDismiss = { viewModel.hideEditDialog() },
        onUpdate = { updatedOpportunity ->
            viewModel.updateOpportunity(updatedOpportunity)
        }
    )
    
    FollowUpDialog(
        show = uiState.showFollowUpDialog,
        onDismiss = { viewModel.hideFollowUpDialog() },
        onSchedule = { date, notes ->
            viewModel.scheduleFollowUp(date, notes)
        }
    )
    
    WonDialog(
        show = uiState.showWonDialog,
        onDismiss = { viewModel.hideWonDialog() },
        onConfirm = { value, notes ->
            viewModel.markAsWon(value, notes)
        }
    )
    
    LostDialog(
        show = uiState.showLostDialog,
        onDismiss = { viewModel.hideLostDialog() },
        onConfirm = { reason ->
            viewModel.markAsLost(reason)
        }
    )
    
    // Snackbar para erros
    uiState.error?.let { error ->
        Snackbar(
            modifier = Modifier.padding(16.dp),
            action = {
                TextButton(onClick = { viewModel.clearError() }) {
                    Text("Dismiss")
                }
            }
        ) {
            Text(error)
        }
    }
}

/**
 * Top Bar da tela de detalhes
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpportunityDetailTopBar(
    onNavigateBack: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    TopAppBar(
        title = { Text("Detalhes da Oportunidade") },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
            }
        },
        actions = {
            IconButton(onClick = onEditClick) {
                Icon(Icons.Default.Edit, contentDescription = "Editar")
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Default.Delete, contentDescription = "Excluir")
            }
        }
    )
}

/**
 * FAB da tela de detalhes
 */
@Composable
private fun OpportunityDetailFAB(
    opportunity: Opportunity?,
    onEditClick: () -> Unit,
    onFollowUpClick: () -> Unit,
    onWonClick: () -> Unit,
    onLostClick: () -> Unit
) {
    if (opportunity == null) return
    
    when (opportunity.stage) {
        OpportunityStage.CLOSING -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FloatingActionButton(
                    onClick = onLostClick,
                    containerColor = Color.Red
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Perder", tint = Color.White)
                }
                
                FloatingActionButton(
                    onClick = onWonClick,
                    containerColor = Color.Green
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Ganhar", tint = Color.White)
                }
            }
        }
        else -> {
            FloatingActionButton(
                onClick = onFollowUpClick,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Schedule, contentDescription = "Follow-up", tint = Color.White)
            }
        }
    }
}

/**
 * Conteúdo principal da tela de detalhes
 */
@Composable
private fun OpportunityDetailContent(
    opportunity: Opportunity,
    dealHistory: List<DealHistory>,
    onNavigateToLead: () -> Unit,
    onNavigateToProperty: () -> Unit,
    onMoveToStage: (OpportunityStage, String?) -> Unit,
    onAddVisit: () -> Unit,
    onAddTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header com informações principais
        OpportunityHeaderCard(opportunity)
        
        // Informações básicas
        OpportunityBasicInfoCard(
            opportunity = opportunity,
            onNavigateToLead = onNavigateToLead,
            onNavigateToProperty = onNavigateToProperty
        )
        
        // Valores e métricas
        OpportunityValuesCard(opportunity)
        
        // Controle de etapas
        OpportunityStageControlCard(
            opportunity = opportunity,
            onMoveToStage = onMoveToStage
        )
        
        // Atividades e follow-ups
        OpportunityActivitiesCard(
            opportunity = opportunity,
            onAddVisit = onAddVisit,
            onAddTask = onAddTask,
            onRemoveTask = onRemoveTask
        )
        
        // Histórico de movimentações
        OpportunityHistoryCard(dealHistory)
        
        Spacer(modifier = Modifier.height(80.dp)) // Espaço para FAB
    }
}

/**
 * Card do cabeçalho
 */
@Composable
private fun OpportunityHeaderCard(opportunity: Opportunity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(opportunity.stage.colorCode.substring(1).toLong(16) or 0xFF000000.toLong())
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = opportunity.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = opportunity.stage.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.9f)
            )
            
            Text(
                text = "Score: ${opportunity.score} | Probabilidade: ${opportunity.probability}%",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

/**
 * Card de informações básicas
 */
@Composable
private fun OpportunityBasicInfoCard(
    opportunity: Opportunity,
    onNavigateToLead: () -> Unit,
    onNavigateToProperty: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Informações Básicas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            InfoRow(
                label = "Lead",
                value = opportunity.leadId,
                onClick = onNavigateToLead,
                showArrow = true
            )
            
            if (opportunity.propertyId != null) {
                InfoRow(
                    label = "Propriedade",
                    value = opportunity.propertyId,
                    onClick = onNavigateToProperty,
                    showArrow = true
                )
            }
            
            InfoRow(
                label = "Tipo de Negócio",
                value = opportunity.dealType.displayName
            )
            
            InfoRow(
                label = "Prioridade",
                value = opportunity.priority.displayName
            )
            
            InfoRow(
                label = "Data de Criação",
                value = formatDate(opportunity.createdAt)
            )
            
            if (opportunity.expectedCloseDate != null) {
                InfoRow(
                    label = "Fechamento Esperado",
                    value = formatDate(opportunity.expectedCloseDate!!)
                )
            }
        }
    }
}

/**
 * Card de valores e métricas
 */
@Composable
private fun OpportunityValuesCard(opportunity: Opportunity) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Valores e Métricas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Valor Estimado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "R$ ${"%.0f".format(opportunity.estimatedValue)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Valor Ponderado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "R$ ${"%.0f".format(opportunity.getWeightedValue())}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            InfoRow(
                label = "Comissão Esperada",
                value = "R$ ${"%.0f".format(opportunity.getExpectedCommission())}"
            )
            
            InfoRow(
                label = "Probabilidade",
                value = "${opportunity.probability}%"
            )
            
            InfoRow(
                label = "Score de Qualidade",
                value = opportunity.score.toString()
            )
        }
    }
}

/**
 * Card de controle de etapas
 */
@Composable
private fun OpportunityStageControlCard(
    opportunity: Opportunity,
    onMoveToStage: (OpportunityStage, String?) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Controle de Etapa",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Próxima etapa sugerida
            val nextStage = opportunity.stage.getNextStage()
            if (nextStage != null) {
                Button(
                    onClick = { onMoveToStage(nextStage, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Icon(Icons.Default.ArrowForward, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Avançar para ${nextStage.displayName}")
                }
            }
            
            // Botões de movimento manual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mostrar apenas se não estiver na primeira etapa
                if (opportunity.stage.getPreviousStage() != null) {
                    OutlinedButton(
                        onClick = {
                            opportunity.stage.getPreviousStage()?.let { prevStage ->
                                onMoveToStage(prevStage, "Retrocesso manual")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retroceder")
                    }
                }
                
                // Mostrar apenas se não estiver na última etapa
                if (opportunity.stage.getNextStage() != null) {
                    OutlinedButton(
                        onClick = {
                            opportunity.stage.getNextStage()?.let { nextStage ->
                                onMoveToStage(nextStage, "Avanço manual")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ArrowForward, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Avançar")
                    }
                }
            }
        }
    }
}

/**
 * Card de atividades e tarefas
 */
@Composable
private fun OpportunityActivitiesCard(
    opportunity: Opportunity,
    onAddVisit: () -> Unit,
    onAddTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Atividades e Tarefas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Contadores de atividades
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ActivityCounter(
                    icon = Icons.Default.Visibility,
                    count = opportunity.visitsCount,
                    label = "Visitas"
                )
                ActivityCounter(
                    icon = Icons.Default.Description,
                    count = opportunity.offersMade,
                    label = "Propostas"
                )
                ActivityCounter(
                    icon = Icons.Default.Create,
                    count = opportunity.counterOffers,
                    label = "Contra-ofertas"
                )
                ActivityCounter(
                    icon = Icons.Default.Assignment,
                    count = opportunity.documentsSigned,
                    label = "Documentos"
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Follow-up
            if (opportunity.nextFollowUp != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Próximo Follow-up",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = formatDate(opportunity.nextFollowUp!!),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Lista de tarefas
            Text(
                text = "Tarefas (${opportunity.tasks.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            if (opportunity.tasks.isEmpty()) {
                Text(
                    text = "Nenhuma tarefa adicionada",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            } else {
                opportunity.tasks.forEach { task ->
                    TaskItem(
                        task = task,
                        onRemove = { onRemoveTask(task) }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Botões de ação
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddVisit,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Adicionar Visita")
                }
                
                OutlinedButton(
                    onClick = { 
                        // TODO: Implementar adicionar tarefa
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Adicionar Tarefa")
                }
            }
        }
    }
}

/**
 * Card de histórico
 */
@Composable
private fun OpportunityHistoryCard(dealHistory: List<DealHistory>) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Histórico de Movimentações (${dealHistory.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            if (dealHistory.isEmpty()) {
                Text(
                    text = "Nenhuma movimentação registrada",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                dealHistory.take(10).forEach { history -> // Mostrar apenas as 10 mais recentes
                    HistoryItem(history)
                    if (history != dealHistory.take(10).last()) {
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
                
                if (dealHistory.size > 10) {
                    Text(
                        text = "e mais ${dealHistory.size - 10} movimentações...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

// ==================== COMPONENTES AUXILIARES ====================

/**
 * Linha de informação
 */
@Composable
private fun InfoRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
    showArrow: Boolean = false
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                if (showArrow) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Contador de atividade
 */
@Composable
private fun ActivityCounter(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Item de tarefa
 */
@Composable
private fun TaskItem(
    task: String,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.CheckBox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = task,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remover",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Item de histórico
 */
@Composable
private fun HistoryItem(history: DealHistory) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = history.type.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                
                if (history.previousStage != null && history.newStage != history.previousStage) {
                    Text(
                        text = "${history.previousStage.displayName} → ${history.newStage.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                if (history.notes != null) {
                    Text(
                        text = history.notes!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Text(
                    text = "${formatDate(history.timestamp)} por ${history.movedBy}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            
            // Indicador de direção
            if (history.isForwardMovement()) {
                Icon(
                    Icons.Default.TrendingUp,
                    contentDescription = "Avanço",
                    tint = Color.Green,
                    modifier = Modifier.size(16.dp)
                )
            } else if (history.isBackwardMovement()) {
                Icon(
                    Icons.Default.TrendingDown,
                    contentDescription = "Retrocesso",
                    tint = Color.Red,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ==================== DIÁLOGOS ====================

// Os diálogos são implementados como composables separados
// seguindo o padrão estabelecido nas fases anteriores

/**
 * Dialog de edição de oportunidade
 */
@Composable
private fun EditOpportunityDialog(
    show: Boolean,
    opportunity: Opportunity?,
    onDismiss: () -> Unit,
    onUpdate: (Opportunity) -> Unit
) {
    // TODO: Implementar diálogo completo
    if (show && opportunity != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Editar Oportunidade") },
            text = { Text("Implementar formulário de edição") },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/**
 * Dialog de follow-up
 */
@Composable
private fun FollowUpDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onSchedule: (String, String) -> Unit
) {
    if (show) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Agendar Follow-up") },
            text = { Text("Implementar agendamento de follow-up") },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/**
 * Dialog de marcar como ganho
 */
@Composable
private fun WonDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, String?) -> Unit
) {
    if (show) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Marcar como Ganho") },
            text = { Text("Confirmar que a oportunidade foi ganha?") },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            },
            dismissButton = {
                TextButton(onClick = { onConfirm(100000.0, null) }) {
                    Text("Confirmar")
                }
            }
        )
    }
}

/**
 * Dialog de marcar como perdido
 */
@Composable
private fun LostDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    if (show) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Marcar como Perdido") },
            text = { Text("Confirmar que a oportunidade foi perdida?") },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            },
            dismissButton = {
                TextButton(onClick = { onConfirm("Cliente desistiu") }) {
                    Text("Confirmar")
                }
            }
        )
    }
}

// ==================== FUNÇÕES AUXILIARES ====================

private fun formatDate(timestamp: String): String {
    return try {
        val date = java.util.Date(timestamp.toLong())
        java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
            .format(date)
    } catch (e: Exception) {
        "Data inválida"
    }
}