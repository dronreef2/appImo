package com.imovel.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imovel.domain.model.*
import com.imovel.presentation.viewmodel.OpportunityFormViewModel

/**
 * Tela de formulário para criação/edição de Oportunidade
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpportunityFormScreen(
    opportunityId: String? = null,
    onNavigateBack: () -> Unit,
    onNavigateSuccess: (String) -> Unit,
    viewModel: OpportunityFormViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    
    // Carregar oportunidade para edição
    LaunchedEffect(opportunityId) {
        if (opportunityId != null) {
            viewModel.loadOpportunityForEdit(opportunityId)
        }
    }
    
    // Observar navegação
    LaunchedEffect(uiState.navigationEvent) {
        when (val event = uiState.navigationEvent) {
            is NavigationEvent.SaveSuccess -> {
                onNavigateSuccess(event.opportunityId)
                viewModel.clearNavigationEvent()
            }
            is NavigationEvent.ConvertedFromLead -> {
                onNavigateSuccess(event.opportunityId)
                viewModel.clearNavigationEvent()
            }
            null -> { /* No action needed */ }
        }
    }
    
    Scaffold(
        topBar = {
            OpportunityFormTopBar(
                isEditMode = uiState.isEditMode,
                onNavigateBack = {
                    if (uiState.saveSuccess) {
                        onNavigateSuccess(uiState.currentOpportunity.id)
                    } else {
                        onNavigateBack()
                    }
                },
                onSave = { viewModel.saveOpportunity() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                OpportunityFormContent(
                    uiState = uiState,
                    onUpdateTitle = viewModel::updateTitle,
                    onUpdateDescription = viewModel::updateDescription,
                    onUpdateLeadId = viewModel::updateLeadId,
                    onUpdatePropertyId = viewModel::updatePropertyId,
                    onUpdateEstimatedValue = viewModel::updateEstimatedValue,
                    onUpdateProbability = viewModel::updateProbability,
                    onUpdateStage = viewModel::updateStage,
                    onUpdateDealType = viewModel::updateDealType,
                    onUpdatePriority = viewModel::updatePriority,
                    onUpdateCommission = viewModel::updateCommission,
                    onUpdateTax = viewModel::updateTax,
                    onUpdateExpectedCloseDate = viewModel::updateExpectedCloseDate,
                    onUpdateFinancingNeeded = viewModel::updateFinancingNeeded,
                    onUpdateFinancingAmount = viewModel::updateFinancingAmount,
                    onUpdateDocumentationReady = viewModel::updateDocumentationReady,
                    onUpdateInternalNotes = viewModel::updateInternalNotes,
                    onUpdatePublicNotes = viewModel::updatePublicNotes,
                    onClearError = viewModel::clearError
                )
            }
        }
    }
    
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
 * Top Bar do formulário
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpportunityFormTopBar(
    isEditMode: Boolean,
    onNavigateBack: () -> Unit,
    onSave: () -> Unit
) {
    TopAppBar(
        title = { 
            Text(if (isEditMode) "Editar Oportunidade" else "Nova Oportunidade") 
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
            }
        },
        actions = {
            Button(
                onClick = onSave,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(if (isEditMode) "Salvar" else "Criar")
            }
        }
    )
}

/**
 * Conteúdo principal do formulário
 */
@Composable
private fun OpportunityFormContent(
    uiState: OpportunityFormUiState,
    onUpdateTitle: (String) -> Unit,
    onUpdateDescription: (String) -> Unit,
    onUpdateLeadId: (String) -> Unit,
    onUpdatePropertyId: (String) -> Unit,
    onUpdateEstimatedValue: (Double) -> Unit,
    onUpdateProbability: (Int) -> Unit,
    onUpdateStage: (OpportunityStage) -> Unit,
    onUpdateDealType: (DealType) -> Unit,
    onUpdatePriority: (OpportunityPriority) -> Unit,
    onUpdateCommission: (Double) -> Unit,
    onUpdateTax: (Double) -> Unit,
    onUpdateExpectedCloseDate: (String) -> Unit,
    onUpdateFinancingNeeded: (Boolean) -> Unit,
    onUpdateFinancingAmount: (Double) -> Unit,
    onUpdateDocumentationReady: (Boolean) -> Unit,
    onUpdateInternalNotes: (String) -> Unit,
    onUpdatePublicNotes: (String) -> Unit,
    onClearError: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Score em destaque
        OpportunityScoreCard(score = uiState.currentOpportunity.score)
        
        // Informações básicas
        BasicInfoSection(
            opportunity = uiState.currentOpportunity,
            validationErrors = uiState.validationErrors,
            onUpdateTitle = onUpdateTitle,
            onUpdateDescription = onUpdateDescription,
            onUpdateLeadId = onUpdateLeadId,
            onUpdatePropertyId = onUpdatePropertyId
        )
        
        // Valores e financeira
        ValuesSection(
            opportunity = uiState.currentOpportunity,
            validationErrors = uiState.validationErrors,
            onUpdateEstimatedValue = onUpdateEstimatedValue,
            onUpdateProbability = onUpdateProbability,
            onUpdateCommission = onUpdateCommission,
            onUpdateTax = onUpdateTax,
            onUpdateFinancingNeeded = onUpdateFinancingNeeded,
            onUpdateFinancingAmount = onUpdateFinancingAmount,
            onUpdateDocumentationReady = onUpdateDocumentationReady
        )
        
        // Configuração do funil
        FunnelConfigSection(
            opportunity = uiState.currentOpportunity,
            onUpdateStage = onUpdateStage,
            onUpdatePriority = onUpdatePriority,
            onUpdateDealType = onUpdateDealType,
            onUpdateExpectedCloseDate = onUpdateExpectedCloseDate
        )
        
        // Datas e agendamento
        DatesSection(
            opportunity = uiState.currentOpportunity,
            onUpdateExpectedCloseDate = onUpdateExpectedCloseDate
        )
        
        // Notas
        NotesSection(
            opportunity = uiState.currentOpportunity,
            onUpdateInternalNotes = onUpdateInternalNotes,
            onUpdatePublicNotes = onUpdatePublicNotes
        )
        
        Spacer(modifier = Modifier.height(80.dp)) // Espaço para botão salvar
    }
}

/**
 * Card de Score em destaque
 */
@Composable
private fun OpportunityScoreCard(score: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                score >= 80 -> Color(0xFF4CAF50) // Verde
                score >= 60 -> Color(0xFFFF9800) // Laranja
                score >= 40 -> Color(0xFFFFC107) // Amarelo
                else -> Color(0xFFF44336) // Vermelho
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Score de Qualidade",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        score >= 80 -> "Oportunidade Quente"
                        score >= 60 -> "Boa Oportunidade"
                        score >= 40 -> "Oportunidade Regular"
                        else -> "Oportunidade Fraca"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                fontWeight = FontWeight.Black
            )
        }
    }
}

/**
 * Seção de informações básicas
 */
@Composable
private fun BasicInfoSection(
    opportunity: Opportunity,
    validationErrors: Map<String, String>,
    onUpdateTitle: (String) -> Unit,
    onUpdateDescription: (String) -> Unit,
    onUpdateLeadId: (String) -> Unit,
    onUpdatePropertyId: (String) -> Unit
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
            
            // Título (obrigatório)
            OutlinedTextField(
                value = opportunity.title,
                onValueChange = onUpdateTitle,
                label = { Text("Título *") },
                isError = validationErrors["title"] != null,
                supportingText = {
                    validationErrors["title"]?.let { error ->
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                },
                leadingIcon = {
                    Icon(Icons.Default.Title, contentDescription = null)
                },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Descrição
            OutlinedTextField(
                value = opportunity.description ?: "",
                onValueChange = onUpdateDescription,
                label = { Text("Descrição") },
                leadingIcon = {
                    Icon(Icons.Default.Description, contentDescription = null)
                },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Lead ID (obrigatório)
            OutlinedTextField(
                value = opportunity.leadId,
                onValueChange = onUpdateLeadId,
                label = { Text("Lead *") },
                isError = validationErrors["leadId"] != null,
                supportingText = {
                    validationErrors["leadId"]?.let { error ->
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                },
                leadingIcon = {
                    Icon(Icons.Default.Person, contentDescription = null)
                },
                trailingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Selecionar Lead")
                },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Property ID (opcional)
            OutlinedTextField(
                value = opportunity.propertyId ?: "",
                onValueChange = onUpdatePropertyId,
                label = { Text("Propriedade") },
                leadingIcon = {
                    Icon(Icons.Default.Home, contentDescription = null)
                },
                trailingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Selecionar Propriedade")
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Seção de valores e aspectos financeiros
 */
@Composable
private fun ValuesSection(
    opportunity: Opportunity,
    validationErrors: Map<String, String>,
    onUpdateEstimatedValue: (Double) -> Unit,
    onUpdateProbability: (Int) -> Unit,
    onUpdateCommission: (Double) -> Unit,
    onUpdateTax: (Double) -> Unit,
    onUpdateFinancingNeeded: (Boolean) -> Unit,
    onUpdateFinancingAmount: (Double) -> Unit,
    onUpdateDocumentationReady: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Valores e Aspectos Financeiros",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Valor estimado (obrigatório)
            OutlinedTextField(
                value = if (opportunity.estimatedValue > 0) opportunity.estimatedValue.toString() else "",
                onValueChange = { value ->
                    value.toDoubleOrNull()?.let { onUpdateEstimatedValue(it) }
                },
                label = { Text("Valor Estimado *") },
                isError = validationErrors["estimatedValue"] != null,
                supportingText = {
                    validationErrors["estimatedValue"]?.let { error ->
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                },
                leadingIcon = {
                    Icon(Icons.Default.AttachMoney, contentDescription = null)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Probabilidade
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Probabilidade de Conversão: ${opportunity.probability}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${opportunity.getWeightedValue():.0f}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Slider(
                    value = opportunity.probability.toFloat(),
                    onValueChange = { onUpdateProbability(it.toInt()) },
                    valueRange = 0f..100f,
                    steps = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Comissão e impostos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = if (opportunity.commission != null) opportunity.commission.toString() else "",
                    onValueChange = { value ->
                        value.toDoubleOrNull()?.let { onUpdateCommission(it) }
                    },
                    label = { Text("Comissão") },
                    leadingIcon = {
                        Icon(Icons.Default.Percent, contentDescription = null)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                
                OutlinedTextField(
                    value = if (opportunity.tax != null) opportunity.tax.toString() else "",
                    onValueChange = { value ->
                        value.toDoubleOrNull()?.let { onUpdateTax(it) }
                    },
                    label = { Text("Impostos") },
                    leadingIcon = {
                        Icon(Icons.Default.AccountBalance, contentDescription = null)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Aspectos específicos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Financiamento
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Checkbox(
                        checked = opportunity.financingNeeded,
                        onCheckedChange = onUpdateFinancingNeeded
                    )
                    Text("Precisa de Financiamento")
                }
                
                // Documentação
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Checkbox(
                        checked = opportunity.documentationReady,
                        onCheckedChange = onUpdateDocumentationReady
                    )
                    Text("Documentação OK")
                }
            }
            
            // Valor do financiamento
            if (opportunity.financingNeeded) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = if (opportunity.financingAmount != null) opportunity.financingAmount.toString() else "",
                    onValueChange = { value ->
                        value.toDoubleOrNull()?.let { onUpdateFinancingAmount(it) }
                    },
                    label = { Text("Valor do Financiamento") },
                    leadingIcon = {
                        Icon(Icons.Default.CreditCard, contentDescription = null)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Seção de configuração do funil
 */
@Composable
private fun FunnelConfigSection(
    opportunity: Opportunity,
    onUpdateStage: (OpportunityStage) -> Unit,
    onUpdatePriority: (OpportunityPriority) -> Unit,
    onUpdateDealType: (DealType) -> Unit,
    onUpdateExpectedCloseDate: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Configuração do Funil",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Etapa atual
            Text(
                text = "Etapa Atual",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            StageSelector(
                selectedStage = opportunity.stage,
                onStageSelected = onUpdateStage,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Prioridade
            Text(
                text = "Prioridade",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            PrioritySelector(
                selectedPriority = opportunity.priority,
                onPrioritySelected = onUpdatePriority,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Tipo de negócio
            Text(
                text = "Tipo de Negócio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            DealTypeSelector(
                selectedDealType = opportunity.dealType,
                onDealTypeSelected = onUpdateDealType,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Seletor de etapas
 */
@Composable
private fun StageSelector(
    selectedStage: OpportunityStage,
    onStageSelected: (OpportunityStage) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStages = OpportunityStage.getActiveStages()
    
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        activeStages.forEach { stage ->
            val isSelected = stage == selectedStage
            val backgroundColor = if (isSelected) {
                Color(stage.colorCode.substring(1).toLong(16) or 0xFF000000.toLong())
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
            
            Surface(
                onClick = { onStageSelected(stage) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp)),
                color = backgroundColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "${stage.order}. ${stage.displayName}",
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * Seletor de prioridade
 */
@Composable
private fun PrioritySelector(
    selectedPriority: OpportunityPriority,
    onPrioritySelected: (OpportunityPriority) -> Unit,
    modifier: Modifier = Modifier
) {
    val priorities = OpportunityPriority.values()
    
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(priorities) { priority ->
            val isSelected = priority == selectedPriority
            val backgroundColor = when (priority) {
                OpportunityPriority.CRITICAL -> Color(0xFFB71C1C)
                OpportunityPriority.URGENT -> Color.Red
                OpportunityPriority.HIGH -> Color(0xFFFF5722)
                OpportunityPriority.MEDIUM -> Color(0xFFFF9800)
                OpportunityPriority.LOW -> Color.Gray
            }
            
            Surface(
                onClick = { onPrioritySelected(priority) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = if (isSelected) backgroundColor else backgroundColor.copy(alpha = 0.1f),
                border = if (!isSelected) {
                    BorderStroke(1.dp, backgroundColor)
                } else null
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = priority.displayName,
                        color = if (isSelected) Color.White else backgroundColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * Seletor de tipo de negócio
 */
@Composable
private fun DealTypeSelector(
    selectedDealType: DealType,
    onDealTypeSelected: (DealType) -> Unit,
    modifier: Modifier = Modifier
) {
    val dealTypes = DealType.values()
    
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        dealTypes.forEach { dealType ->
            val isSelected = dealType == selectedDealType
            val backgroundColor = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
            
            Surface(
                onClick = { onDealTypeSelected(dealType) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp)),
                color = backgroundColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = dealType.displayName,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * Seção de datas e agendamento
 */
@Composable
private fun DatesSection(
    opportunity: Opportunity,
    onUpdateExpectedCloseDate: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Datas e Agendamento",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            OutlinedTextField(
                value = opportunity.expectedCloseDate ?: "",
                onValueChange = onUpdateExpectedCloseDate,
                label = { Text("Data de Fechamento Esperada") },
                leadingIcon = {
                    Icon(Icons.Default.CalendarToday, contentDescription = null)
                },
                placeholder = { Text("dd/MM/yyyy") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Seção de notas
 */
@Composable
private fun NotesSection(
    opportunity: Opportunity,
    onUpdateInternalNotes: (String) -> Unit,
    onUpdatePublicNotes: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Notas e Observações",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            OutlinedTextField(
                value = opportunity.internalNotes ?: "",
                onValueChange = onUpdateInternalNotes,
                label = { Text("Notas Internas") },
                leadingIcon = {
                    Icon(Icons.Default.Visibility, contentDescription = null)
                },
                placeholder = { Text("Notas internas da equipe...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = opportunity.publicNotes ?: "",
                onValueChange = onUpdatePublicNotes,
                label = { Text("Notas para Cliente") },
                leadingIcon = {
                    Icon(Icons.Default.VisibilityOff, contentDescription = null)
                },
                placeholder = { Text("Notas que podem ser compartilhadas...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }
    }
}