package com.imovel.app.presentation.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.imovel.app.domain.model.*
import com.imovel.app.domain.repository.LeadSortBy
import com.imovel.app.presentation.viewmodel.LeadFilters
import com.imovel.app.presentation.viewmodel.LeadListEvent
import com.imovel.app.presentation.viewmodel.LeadListViewModel
import com.imovel.app.presentation.viewmodel.LeadListState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Tela de listagem de leads com busca, filtros e ordenação
 * Implementa UI moderna com Material Design 3
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadListScreen(
    navController: NavController,
    viewModel: LeadListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val event by viewModel.event.collectAsState(initial = null)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Estado local para diálogos
    var showFilterDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showConversionDialog by remember { mutableStateOf(false) }
    var selectedLeadId by remember { mutableStateOf<String?>(null) }
    var selectedLeadName by remember { mutableStateOf<String?>(null) }
    
    // Observa eventos
    LaunchedEffect(event) {
        event?.let { eventItem ->
            when (eventItem) {
                is LeadListEvent.ShowMessage -> {
                    // Mostrar snackbar ou toast
                    scope.launch {
                        // Implementar SnackBar ou Toast
                    }
                }
                is LeadListEvent.ShowError -> {
                    scope.launch {
                        // Mostrar erro
                    }
                }
                is LeadListEvent.NavigateToDetail -> {
                    navController.navigate("lead_detail/${eventItem.leadId}")
                }
                is LeadListEvent.NavigateToForm -> {
                    if (eventItem.leadId != null) {
                        navController.navigate("lead_form/${eventItem.leadId}")
                    } else {
                        navController.navigate("lead_form")
                    }
                }
                is LeadListEvent.ShowFollowUpReminder -> {
                    // Mostrar notificação de follow-up
                }
                is LeadListEvent.ConfirmDelete -> {
                    selectedLeadId = eventItem.leadId
                    selectedLeadName = eventItem.leadName
                    showDeleteDialog = true
                }
                is LeadListEvent.ShowConversionDialog -> {
                    selectedLeadId = eventItem.leadId
                    selectedLeadName = eventItem.leadName
                    showConversionDialog = true
                }
                is LeadListEvent.ShowStatusChangeDialog -> {
                    selectedLeadId = eventItem.leadId
                    selectedLeadName = eventItem.leadName
                    showStatusDialog = true
                }
            }
        }
    }
    
    Scaffold(
        topBar = {
            LeadListTopBar(
                searchQuery = state.searchQuery,
                onSearchChanged = viewModel::updateSearchQuery,
                onFilterClick = { showFilterDialog = true },
                onSortClick = { showSortDialog = true },
                onSyncClick = viewModel::syncData,
                isSyncing = state.isSyncing,
                resultCount = state.filteredLeads.size,
                totalCount = state.allLeads.size
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate("lead_form") }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Novo Lead")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (state.isLoading) {
                LoadingContent()
            } else {
                LeadListContent(
                    leads = state.filteredLeads,
                    onLeadClick = { leadId ->
                        navController.navigate("lead_detail/$leadId")
                    },
                    onStatusChange = { leadId, status ->
                        viewModel.updateStatus(leadId, status)
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onConvertToClient = { leadId ->
                        viewModel.convertToClient(leadId)
                    },
                    onDelete = { leadId, name ->
                        viewModel.deleteLead(leadId)
                    }
                )
            }
        }
    }
    
    // Diálogos
    if (showFilterDialog) {
        LeadFilterDialog(
            currentFilters = state.filters,
            onFiltersChanged = viewModel::updateFilters,
            onDismiss = { showFilterDialog = false }
        )
    }
    
    if (showSortDialog) {
        LeadSortDialog(
            currentSort = state.sortOption,
            currentAscending = state.sortAscending,
            onSortChanged = viewModel::updateSorting,
            onDismiss = { showSortDialog = false }
        )
    }
    
    if (showStatusDialog && selectedLeadId != null) {
        StatusChangeDialog(
            onStatusSelected = { status ->
                viewModel.updateStatus(selectedLeadId!!, status)
                showStatusDialog = false
                selectedLeadId = null
                selectedLeadName = null
            },
            onDismiss = {
                showStatusDialog = false
                selectedLeadId = null
                selectedLeadName = null
            }
        )
    }
    
    if (showDeleteDialog && selectedLeadId != null) {
        DeleteConfirmationDialog(
            leadName = selectedLeadName ?: "",
            onConfirm = {
                viewModel.deleteLead(selectedLeadId!!)
                showDeleteDialog = false
                selectedLeadId = null
                selectedLeadName = null
            },
            onDismiss = {
                showDeleteDialog = false
                selectedLeadId = null
                selectedLeadName = null
            }
        )
    }
    
    if (showConversionDialog && selectedLeadId != null) {
        ConversionConfirmationDialog(
            leadName = selectedLeadName ?: "",
            onConfirm = {
                viewModel.convertToClient(selectedLeadId!!)
                showConversionDialog = false
                selectedLeadId = null
                selectedLeadName = null
            },
            onDismiss = {
                showConversionDialog = false
                selectedLeadId = null
                selectedLeadName = null
            }
        )
    }
}

/**
 * TopBar da lista de leads
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadListTopBar(
    searchQuery: String,
    onSearchChanged: (String) -> Unit,
    onFilterClick: () -> Unit,
    onSortClick: () -> Unit,
    onSyncClick: () -> Unit,
    isSyncing: Boolean,
    resultCount: Int,
    totalCount: Int
) {
    TopAppBar(
        title = {
            Column {
                Text("CRM - Leads")
                if (resultCount != totalCount) {
                    Text(
                        text = "$resultCount de $totalCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = { /* TODO: Menu */ }) {
                Icon(Icons.Default.Menu, contentDescription = "Menu")
            }
        },
        actions = {
            // Busca
            var expandedSearch by remember { mutableStateOf(false) }
            
            if (expandedSearch) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchChanged,
                    placeholder = { Text("Buscar leads...") },
                    modifier = Modifier
                        .width(250.dp)
                        .padding(vertical = 8.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { 
                            onSearchChanged("")
                            expandedSearch = false
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpar")
                        }
                    },
                    singleLine = true
                )
            } else {
                IconButton(onClick = { expandedSearch = true }) {
                    Icon(Icons.Default.Search, contentDescription = "Buscar")
                }
            }
            
            // Filtros
            IconButton(onClick = onFilterClick) {
                Icon(Icons.Default.FilterList, contentDescription = "Filtros")
            }
            
            // Ordenação
            IconButton(onClick = onSortClick) {
                Icon(Icons.Default.Sort, contentDescription = "Ordenar")
            }
            
            // Sync
            IconButton(onClick = onSyncClick, enabled = !isSyncing) {
                if (isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Default.Sync, contentDescription = "Sincronizar")
                }
            }
        }
    )
}

/**
 * Conteúdo principal da lista
 */
@Composable
fun LeadListContent(
    leads: List<Lead>,
    onLeadClick: (String) -> Unit,
    onStatusChange: (String, LeadStatus) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onConvertToClient: (String) -> Unit,
    onDelete: (String, String) -> Unit
) {
    if (leads.isEmpty()) {
        EmptyState()
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(
                items = leads,
                key = { it.id }
            ) { lead ->
                LeadCard(
                    lead = lead,
                    onClick = { onLeadClick(lead.id) },
                    onStatusChange = { status -> onStatusChange(lead.id, status) },
                    onToggleFavorite = { onToggleFavorite(lead.id) },
                    onConvertToClient = { onConvertToClient(lead.id) },
                    onDelete = { onDelete(lead.id, lead.name) }
                )
            }
        }
    }
}

/**
 * Card individual do lead
 */
@Composable
fun LeadCard(
    lead: Lead,
    onClick: () -> Unit,
    onStatusChange: (LeadStatus) -> Unit,
    onToggleFavorite: () -> Unit,
    onConvertToClient: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header com nome, status e favoritos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lead.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lead.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Row {
                    // Score badge
                    LeadScoreBadge(score = lead.score)
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    // Favorito
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (lead.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorito",
                            tint = if (lead.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Informações principais
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LeadInfoItem(
                    icon = Icons.Default.Phone,
                    text = lead.phone
                )
                
                LeadInfoItem(
                    icon = Icons.Default.LocationOn,
                    text = "${lead.city}/${lead.state}"
                )
                
                if (lead.budget > 0) {
                    LeadInfoItem(
                        icon = Icons.Default.AttachMoney,
                        text = "R$ ${lead.budget.formatCurrency()}"
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Status e ações
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status chip
                StatusChip(
                    status = lead.status,
                    onClick = { onStatusChange(lead.status.nextStatus()) }
                )
                
                // Ações
                Row {
                    if (!lead.isConverted) {
                        TextButton(onClick = onConvertToClient) {
                            Text("Converter")
                        }
                    }
                    
                    TextButton(onClick = onDelete) {
                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            
            // Urgência e follow-up
            if (lead.nextFollowUpAt != null) {
                Spacer(modifier = Modifier.height(4.dp))
                FollowUpIndicator(
                    nextFollowUpAt = lead.nextFollowUpAt,
                    note = lead.followUpNote
                )
            }
        }
    }
}

/**
 * Badge de score do lead
 */
@Composable
fun LeadScoreBadge(score: Int) {
    val (color, text) = when {
        score >= 80 -> Pair(Color(0xFF4CAF50), "🔥 Hot")
        score >= 60 -> Pair(Color(0xFFFF9800), "⚡ Warm")
        score >= 40 -> Pair(Color(0xFF2196F3), "🌡️")
        score >= 20 -> Pair(Color(0xFF9E9E9E), "❄️")
        else -> Pair(Color(0xFF757575), "📋")
    }
    
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.1f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color)
    ) {
        Text(
            text = "$score $text",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Item de informação do lead
 */
@Composable
fun LeadInfoItem(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Chip de status do lead
 */
@Composable
fun StatusChip(
    status: LeadStatus,
    onClick: () -> Unit
) {
    val (color, displayName) = when (status) {
        LeadStatus.NOVO -> Pair(Color(0xFF2196F3), "Novo")
        LeadStatus.CONTATADO -> Pair(Color(0xFFFF9800), "Contatado")
        LeadStatus.QUALIFICADO -> Pair(Color(0xFF4CAF50), "Qualificado")
        LeadStatus.VISITOU -> Pair(Color(0xFF9C27B0), "Visitou")
        LeadStatus.NEGOCIANDO -> Pair(Color(0xFFF44336), "Negociando")
        LeadStatus.PERDIDO -> Pair(Color(0xFF757575), "Perdido")
        LeadStatus.GANHO -> Pair(Color(0xFF4CAF50), "Ganho")
    }
    
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.1f),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = displayName,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Indicador de follow-up
 */
@Composable
fun FollowUpIndicator(
    nextFollowUpAt: Long,
    note: String
) {
    val timeUntilFollowUp = nextFollowUpAt - System.currentTimeMillis()
    val isOverdue = timeUntilFollowUp < 0
    val daysUntil = (timeUntilFollowUp / (24 * 60 * 60 * 1000)).toInt()
    
    val (color, text) = when {
        isOverdue -> Pair(Color(0xFFF44336), "Atrasado ${abs(daysUntil)} dias")
        daysUntil <= 1 -> Pair(Color(0xFFFF9800), "Hoje")
        daysUntil <= 3 -> Pair(Color(0xFFFF9800), "$daysUntil dias")
        else -> Pair(Color(0xFF2196F3), "${SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(nextFollowUpAt))}")
    }
    
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOverdue) Icons.Default.Warning else Icons.Default.Schedule,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = color
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = color,
                    fontWeight = FontWeight.Medium
                )
                if (note.isNotEmpty()) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Estado de carregamento
 */
@Composable
fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

/**
 * Estado vazio
 */
@Composable
fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.PersonSearch,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Nenhum lead encontrado",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Tente ajustar os filtros ou criar um novo lead",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ===== DIÁLOGOS =====

/**
 * Diálogo de filtros
 */
@Composable
fun LeadFilterDialog(
    currentFilters: LeadFilters,
    onFiltersChanged: (LeadFilters) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filtros") },
        text = {
            Column {
                // Implementar filtros aqui
                Text("Filtros serão implementados")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

/**
 * Diálogo de ordenação
 */
@Composable
fun LeadSortDialog(
    currentSort: LeadSortBy,
    currentAscending: Boolean,
    onSortChanged: (LeadSortBy, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ordenar por") },
        text = {
            Column {
                LeadSortBy.values().forEach { sortOption ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newAscending = if (currentSort == sortOption) !currentAscending else false
                                onSortChanged(sortOption, newAscending)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentSort == sortOption,
                            onClick = {
                                val newAscending = if (currentSort == sortOption) !currentAscending else false
                                onSortChanged(sortOption, newAscending)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = sortOption.getDisplayName(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

/**
 * Diálogo de mudança de status
 */
@Composable
fun StatusChangeDialog(
    onStatusSelected: (LeadStatus) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alterar Status") },
        text = {
            Column {
                LeadStatus.values().forEach { status ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onStatusSelected(status)
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = status.getDisplayName(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

/**
 * Diálogo de confirmação de exclusão
 */
@Composable
fun DeleteConfirmationDialog(
    leadName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirmar Exclusão") },
        text = { Text("Tem certeza que deseja excluir o lead \"$leadName\"?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Excluir", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

/**
 * Diálogo de confirmação de conversão
 */
@Composable
fun ConversionConfirmationDialog(
    leadName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Converter para Cliente") },
        text = { Text("Tem certeza que deseja converter o lead \"$leadName\" para cliente?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Converter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

// ===== EXTENSION FUNCTIONS =====

fun LeadStatus.getDisplayName(): String = when (this) {
    LeadStatus.NOVO -> "Novo"
    LeadStatus.CONTATADO -> "Contatado"
    LeadStatus.QUALIFICADO -> "Qualificado"
    LeadStatus.VISITOU -> "Visitou"
    LeadStatus.NEGOCIANDO -> "Negociando"
    LeadStatus.PERDIDO -> "Perdido"
    LeadStatus.GANHO -> "Ganho"
}

fun LeadSortBy.getDisplayName(): String = when (this) {
    LeadSortBy.DATE_CREATED -> "Data de Criação"
    LeadSortBy.DATE_UPDATED -> "Data de Atualização"
    LeadSortBy.NAME -> "Nome"
    LeadSortBy.SCORE -> "Score"
    LeadSortBy.STATUS -> "Status"
    LeadSortBy.SOURCE -> "Fonte"
    LeadSortBy.CORRETOR -> "Corretor"
}

fun LeadStatus.nextStatus(): LeadStatus = when (this) {
    LeadStatus.NOVO -> LeadStatus.CONTATADO
    LeadStatus.CONTATADO -> LeadStatus.QUALIFICADO
    LeadStatus.QUALIFICADO -> LeadStatus.VISITOU
    LeadStatus.VISITOU -> LeadStatus.NEGOCIANDO
    LeadStatus.NEGOCIANDO -> LeadStatus.GANHO
    LeadStatus.PERDIDO -> LeadStatus.NOVO
    LeadStatus.GANHO -> LeadStatus.GANHO
}

fun Double.formatCurrency(): String {
    return java.text.NumberFormat.getCurrencyInstance(Locale("pt", "BR")).format(this)
}