package com.imovel.app.presentation.screen

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.imovel.app.domain.model.Interaction
import com.imovel.app.domain.model.InteractionType
import com.imovel.app.domain.model.Lead
import com.imovel.app.domain.model.LeadStatus
import com.imovel.app.presentation.viewmodel.LeadDetailEvent
import com.imovel.app.presentation.viewmodel.LeadDetailViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Tela de detalhes do lead com histórico de interações e ações rápidas
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadDetailScreen(
    leadId: String,
    navController: NavController,
    viewModel: LeadDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val event by viewModel.event.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    
    // Estado local para diálogos
    var showAddInteractionDialog by remember { mutableStateOf(false) }
    var showScheduleFollowUpDialog by remember { mutableStateOf(false) }
    var showQualificationDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showStatusChangeDialog by remember { mutableStateOf(false) }
    var selectedInteractionType by remember { mutableStateOf<InteractionType?>(null) }
    
    // Observa eventos
    LaunchedEffect(event) {
        event?.let { eventItem ->
            when (eventItem) {
                is LeadDetailEvent.ShowMessage -> {
                    scope.launch {
                        // Mostrar snackbar
                    }
                }
                is LeadDetailEvent.ShowError -> {
                    scope.launch {
                        // Mostrar erro
                    }
                }
                is LeadDetailEvent.MakePhoneCall -> {
                    // Implementar intent de chamada
                }
                is LeadDetailEvent.OpenWhatsApp -> {
                    // Implementar intent do WhatsApp
                }
                is LeadDetailEvent.ComposeEmail -> {
                    // Implementar intent de email
                }
                is LeadDetailEvent.ShareLead -> {
                    // Implementar intent de compartilhamento
                }
                is LeadDetailEvent.OpenMap -> {
                    // Implementar intent de mapa
                }
                is LeadDetailEvent.NavigateToEdit -> {
                    navController.navigate("lead_form/${eventItem.leadId}")
                }
                is LeadDetailEvent.NavigateBack -> {
                    navController.popBackStack()
                }
                is LeadDetailEvent.ConfirmDelete -> {
                    showDeleteConfirmDialog = true
                }
            }
        }
    }
    
    val lead = state.lead
    
    Scaffold(
        topBar = {
            LeadDetailTopBar(
                lead = lead,
                onNavigateBack = { navController.popBackStack() },
                onEdit = viewModel::editLead,
                onDelete = viewModel::deleteLead,
                onToggleFavorite = viewModel::toggleFavorite,
                onTogglePriority = viewModel::togglePriority,
                onRefresh = viewModel::refreshData
            )
        },
        floatingActionButton = {
            if (lead != null && !lead.isConverted) {
                FloatingActionButton(
                    onClick = { navController.navigate("lead_form/${lead.id}") }
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                }
            }
        }
    ) { paddingValues ->
        if (state.isLoading || lead == null) {
            LoadingContent()
        } else {
            LeadDetailContent(
                lead = lead,
                interactions = state.interactions,
                onCall = viewModel::callLead,
                onWhatsApp = viewModel::openWhatsApp,
                onEmail = viewModel::sendEmail,
                onShare = viewModel::shareLead,
                onMap = viewModel::openMap,
                onStatusChange = viewModel::updateStatus,
                onConvertToClient = viewModel::convertToClient,
                onMarkAsLost = viewModel::markAsLost,
                onAddQuickInteraction = viewModel::addQuickInteraction,
                onScheduleFollowUp = viewModel::scheduleFollowUp,
                onAddNote = viewModel::addNoteInteraction,
                onUpdateQualification = viewModel::updateQualification
            )
        }
    }
    
    // Diálogos
    if (showAddInteractionDialog) {
        AddInteractionDialog(
            onInteractionSelected = { interactionType ->
                selectedInteractionType = interactionType
                if (interactionType == InteractionType.NOTE) {
                    // Abrir diálogo de nota
                } else {
                    viewModel.addQuickInteraction(interactionType)
                }
                showAddInteractionDialog = false
            },
            onDismiss = { showAddInteractionDialog = false }
        )
    }
    
    if (showDeleteConfirmDialog) {
        DeleteConfirmationDialog(
            onConfirm = {
                viewModel.confirmDelete()
                showDeleteConfirmDialog = false
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }
}

/**
 * TopBar da tela de detalhes
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadDetailTopBar(
    lead: Lead?,
    onNavigateBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePriority: () -> Unit,
    onRefresh: () -> Unit
) {
    TopAppBar(
        title = {
            if (lead != null) {
                Column {
                    Text(lead.name)
                    Text(
                        text = "${lead.status.getDisplayName()} • ${lead.score}/100",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
            }
        },
        actions = {
            if (lead != null) {
                IconButton(onClick = onTogglePriority) {
                    Icon(
                        imageVector = if (lead.isPriority) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Prioridade",
                        tint = if (lead.isPriority) Color(0xFFFF5722) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (lead.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = if (lead.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
            }
            
            if (lead != null) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                }
                
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}

/**
 * Conteúdo principal da tela de detalhes
 */
@Composable
fun LeadDetailContent(
    lead: Lead,
    interactions: List<Interaction>,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onEmail: () -> Unit,
    onShare: () -> Unit,
    onMap: () -> Unit,
    onStatusChange: (LeadStatus) -> Unit,
    onConvertToClient: () -> Unit,
    onMarkAsLost: () -> Unit,
    onAddQuickInteraction: (InteractionType) -> Unit,
    onScheduleFollowUp: (Long, String, InteractionType) -> Unit,
    onAddNote: (String) -> Unit,
    onUpdateQualification: (Int, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Informações principais
        item {
            LeadMainInfoCard(lead)
        }
        
        // Informações de contato
        item {
            ContactInfoCard(
                lead = lead,
                onCall = onCall,
                onWhatsApp = onWhatsApp,
                onEmail = onEmail,
                onMap = onMap,
                onShare = onShare
            )
        }
        
        // Critérios de busca
        item {
            SearchCriteriaCard(lead)
        }
        
        // Status e ações
        item {
            StatusAndActionsCard(
                lead = lead,
                onStatusChange = onStatusChange,
                onConvertToClient = onConvertToClient,
                onMarkAsLost = onMarkAsLost,
                onAddQuickInteraction = onAddQuickInteraction,
                onScheduleFollowUp = onScheduleFollowUp
            )
        }
        
        // Notas
        item {
            NotesCard(lead = lead)
        }
        
        // Histórico de interações
        item {
            Text(
                text = "Histórico de Interações",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        
        if (interactions.isEmpty()) {
            item {
                EmptyInteractionsCard()
            }
        } else {
            items(interactions) { interaction ->
                InteractionCard(interaction = interaction)
            }
        }
    }
}

/**
 * Card com informações principais do lead
 */
@Composable
fun LeadMainInfoCard(lead: Lead) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lead.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lead.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Lead ID: ${lead.id.take(8)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                LeadScoreBadge(score = lead.score)
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Score e qualificação
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                QualificationChip(level = lead.qualificationLevel)
                
                if (lead.isPriority) {
                    PriorityChip()
                }
                
                if (lead.isFavorite) {
                    FavoriteChip()
                }
                
                if (lead.isConverted) {
                    ConvertedChip()
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Timestamps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InfoItem(
                    icon = Icons.Default.Schedule,
                    label = "Criado",
                    value = formatDate(lead.createdAt)
                )
                
                InfoItem(
                    icon = Icons.Default.Update,
                    label = "Atualizado",
                    value = formatDate(lead.updatedAt)
                )
                
                if (lead.lastContactAt != null) {
                    InfoItem(
                        icon = Icons.Default.PhoneCallback,
                        label = "Último contato",
                        value = formatDate(lead.lastContactAt!!)
                    )
                }
            }
        }
    }
}

/**
 * Badge de score
 */
@Composable
fun LeadScoreBadge(score: Int) {
    val (color, text) = when {
        score >= 80 -> Triple(Color(0xFF4CAF50), "🔥 Hot", 0.1f)
        score >= 60 -> Triple(Color(0xFFFF9800), "⚡ Warm", 0.1f)
        score >= 40 -> Triple(Color(0xFF2196F3), "🌡️", 0.1f)
        score >= 20 -> Triple(Color(0xFF9E9E9E), "❄️", 0.1f)
        else -> Triple(Color(0xFF757575), "📋", 0.1f)
    }
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = color.first.copy(alpha = color.third),
            border = androidx.compose.foundation.BorderStroke(2.dp, color.first),
            modifier = Modifier.size(48.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = color.first,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color.first,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/**
 * Chip de qualificação
 */
@Composable
fun QualificationChip(level: String) {
    val (color, displayText) = when (level) {
        "High" -> Color(0xFF4CAF50) to "Alto"
        "Medium" -> Color(0xFFFF9800) to "Médio"
        "Low" -> Color(0xFF2196F3) to "Baixo"
        "Very Low" -> Color(0xFF757575) to "Muito Baixo"
        else -> Color(0xFF9E9E9E) to "Não Avaliado"
    }
    
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Text(
            text = displayText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Chip de prioridade
 */
@Composable
fun PriorityChip() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFF5722).copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Color(0xFFFF5722)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Prioritário",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFF5722),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Chip de favorito
 */
@Composable
fun FavoriteChip() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Red.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Color.Red
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Favorito",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Red,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Chip de convertido
 */
@Composable
fun ConvertedChip() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF4CAF50).copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Color(0xFF4CAF50)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Cliente",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF4CAF50),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Item de informação com ícone
 */
@Composable
fun InfoItem(
    icon: ImageVector,
    label: String,
    value: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Card de informações de contato
 */
@Composable
fun ContactInfoCard(
    lead: Lead,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onEmail: () -> Unit,
    onMap: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Contato",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Telefone
                ContactActionButton(
                    icon = Icons.Default.Phone,
                    label = "Ligar",
                    enabled = lead.phone.isNotEmpty(),
                    onClick = onCall
                )
                
                // WhatsApp
                ContactActionButton(
                    icon = Icons.Default.Chat,
                    label = "WhatsApp",
                    enabled = lead.whatsapp.isNotEmpty() || lead.phone.isNotEmpty(),
                    onClick = onWhatsApp
                )
                
                // Email
                ContactActionButton(
                    icon = Icons.Default.Email,
                    label = "Email",
                    enabled = lead.email.isNotEmpty(),
                    onClick = onEmail
                )
                
                // Localização
                ContactActionButton(
                    icon = Icons.Default.LocationOn,
                    label = "Mapa",
                    enabled = lead.address.isNotEmpty(),
                    onClick = onMap
                )
                
                // Compartilhar
                ContactActionButton(
                    icon = Icons.Default.Share,
                    label = "Share",
                    enabled = true,
                    onClick = onShare
                )
            }
        }
    }
}

/**
 * Botão de ação de contato
 */
@Composable
fun ContactActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .size(48.dp)
                .clickable(enabled = enabled, onClick = onClick),
            elevation = if (enabled) CardDefaults.cardElevation(defaultElevation = 2.dp) else CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(20.dp),
                    tint = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Card de critérios de busca
 */
@Composable
fun SearchCriteriaCard(lead: Lead) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Critérios de Busca",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            // Orçamento
            if (lead.budget > 0 || lead.budgetMax > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Orçamento:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = when {
                            lead.budget > 0 -> "R$ ${lead.budget.formatCurrency()}"
                            lead.budgetMax > 0 -> "R$ ${lead.budgetMin.formatCurrency()} - ${lead.budgetMax.formatCurrency()}"
                            else -> "Não informado"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Tipo de propriedade
            if (lead.propertyTypePreference.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tipo:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = lead.propertyTypePreference,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Quartos e área
            if (lead.bedroomsPreferred > 0 || lead.areaMax > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Quartos:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${lead.bedroomsPreferred} quartos",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                if (lead.areaMax > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Área:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${lead.areaMin} - ${lead.areaMax} m²",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Localização preferida
            if (lead.locationPreference.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Localização:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = lead.locationPreference,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Urgência
            if (lead.urgencyLevel.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Urgência:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = lead.urgencyLevel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Card de status e ações
 */
@Composable
fun StatusAndActionsCard(
    lead: Lead,
    onStatusChange: (LeadStatus) -> Unit,
    onConvertToClient: () -> Unit,
    onMarkAsLost: () -> Unit,
    onAddQuickInteraction: (InteractionType) -> Unit,
    onScheduleFollowUp: (Long, String, InteractionType) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Status e Ações",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            // Status atual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Status:",
                    style = MaterialTheme.typography.bodyMedium
                )
                StatusChip(status = lead.status, onClick = { /* TODO: Dialog de status */ })
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Ações rápidas
            if (!lead.isConverted) {
                Text(
                    text = "Ações Rápidas:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // Primeira linha de ações
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionButton(
                        text = "Contatado",
                        onClick = { onAddQuickInteraction(InteractionType.CALL) },
                        modifier = Modifier.weight(1f)
                    )
                    
                    QuickActionButton(
                        text = "Qualificado",
                        onClick = { onStatusChange(LeadStatus.QUALIFICADO) },
                        modifier = Modifier.weight(1f)
                    )
                    
                    if (lead.status == LeadStatus.QUALIFICADO || lead.status == LeadStatus.VISITOU) {
                        QuickActionButton(
                            text = "Visitou",
                            onClick = { onStatusChange(LeadStatus.VISITOU) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Segunda linha de ações
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (lead.status == LeadStatus.VISITOU || lead.status == LeadStatus.NEGOCIANDO) {
                        QuickActionButton(
                            text = "Negociando",
                            onClick = { onStatusChange(LeadStatus.NEGOCIANDO) },
                            modifier = Modifier.weight(1f)
                        )
                        
                        QuickActionButton(
                            text = "Converter",
                            onClick = onConvertToClient,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        QuickActionButton(
                            text = "Perdido",
                            onClick = onMarkAsLost,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        QuickActionButton(
                            text = "Follow-up",
                            onClick = { /* TODO: Dialog de follow-up */ },
                            modifier = Modifier.weight(1f)
                        )
                        
                        QuickActionButton(
                            text = "Anotação",
                            onClick = { onAddQuickInteraction(InteractionType.NOTE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Botão de ação rápida
 */
@Composable
fun QuickActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = color
        )
    ) {
        Text(text)
    }
}

/**
 * Card de notas
 */
@Composable
fun NotesCard(lead: Lead) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Notas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            if (lead.notes.isNotEmpty()) {
                Text(
                    text = lead.notes,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    text = "Nenhuma nota adicionada",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Card de interação
 */
@Composable
fun InteractionCard(interaction: Interaction) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Ícone do tipo
                    Surface(
                        shape = CircleShape,
                        color = interaction.type.getColor().copy(alpha = 0.1f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = interaction.type.getIcon(),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Column {
                        Text(
                            text = interaction.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${interaction.type.getDisplayName()} • ${formatDate(interaction.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                // Status da interação
                if (interaction.isCompleted) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Concluído",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            if (interaction.description.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = interaction.description,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            
            if (interaction.result.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Resultado: ${interaction.result}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Card de interações vazias
 */
@Composable
fun EmptyInteractionsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Nenhuma interação registrada",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

// ===== DIÁLOGOS =====

/**
 * Diálogo para adicionar interação
 */
@Composable
fun AddInteractionDialog(
    onInteractionSelected: (InteractionType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar Interação") },
        text = {
            Column {
                InteractionType.values().forEach { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInteractionSelected(type) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${type.getIcon()} ${type.getDisplayName()}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 16.dp)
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
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirmar Exclusão") },
        text = { Text("Tem certeza que deseja excluir este lead? Esta ação não pode ser desfeita.") },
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

// ===== EXTENSION FUNCTIONS =====

fun InteractionType.getDisplayName(): String = when (this) {
    InteractionType.CALL -> "Ligação"
    InteractionType.WHATSAPP -> "WhatsApp"
    InteractionType.EMAIL -> "Email"
    InteractionType.VISIT -> "Visita"
    InteractionType.MEETING -> "Reunião"
    InteractionType.NOTE -> "Anotação"
    InteractionType.DOCUMENT -> "Documento"
    InteractionType.FOLLOW_UP -> "Follow-up"
    InteractionType.OTHER -> "Outros"
}

fun InteractionType.getIcon(): String = when (this) {
    InteractionType.CALL -> "📞"
    InteractionType.WHATSAPP -> "💬"
    InteractionType.EMAIL -> "✉️"
    InteractionType.VISIT -> "🏠"
    InteractionType.MEETING -> "🤝"
    InteractionType.NOTE -> "📝"
    InteractionType.DOCUMENT -> "📄"
    InteractionType.FOLLOW_UP -> "🔄"
    InteractionType.OTHER -> "📋"
}

fun InteractionType.getColor(): Color = when (this) {
    InteractionType.CALL -> Color(0xFF4CAF50)
    InteractionType.WHATSAPP -> Color(0xFF25D366)
    InteractionType.EMAIL -> Color(0xFF2196F3)
    InteractionType.VISIT -> Color(0xFFFF9800)
    InteractionType.MEETING -> Color(0xFF9C27B0)
    InteractionType.NOTE -> Color(0xFF757575)
    InteractionType.DOCUMENT -> Color(0xFFF44336)
    InteractionType.FOLLOW_UP -> Color(0xFFFF5722)
    InteractionType.OTHER -> Color(0xFF607D8B)
}

fun LeadStatus.getDisplayName(): String = when (this) {
    LeadStatus.NOVO -> "Novo"
    LeadStatus.CONTATADO -> "Contatado"
    LeadStatus.QUALIFICADO -> "Qualificado"
    LeadStatus.VISITOU -> "Visitou"
    LeadStatus.NEGOCIANDO -> "Negociando"
    LeadStatus.PERDIDO -> "Perdido"
    LeadStatus.GANHO -> "Ganho"
}

fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
}

fun Double.formatCurrency(): String {
    return java.text.NumberFormat.getCurrencyInstance(Locale("pt", "BR")).format(this)
}