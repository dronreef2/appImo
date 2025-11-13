package com.imovel.app.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.imovel.app.domain.model.*
import com.imovel.app.presentation.viewmodel.LeadFormEvent
import com.imovel.app.presentation.viewmodel.LeadFormState
import com.imovel.app.presentation.viewmodel.LeadFormViewModel

/**
 * Tela de formulário para criação/edição de leads
 * Interface completa com validação e salvamento
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadFormScreen(
    leadId: String?,
    navController: NavController,
    viewModel: LeadFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val event by viewModel.event.collectAsState(initial = null)
    val keyboardController = LocalSoftwareKeyboardController.current
    
    // Estado local para validação
    var showValidationErrors by remember { mutableStateOf(false) }
    
    // Observa eventos de navegação
    LaunchedEffect(event) {
        event?.let { eventItem ->
            when (eventItem) {
                is LeadFormEvent.ShowMessage -> {
                    // Mostrar snackbar de sucesso
                }
                is LeadFormEvent.ShowError -> {
                    showValidationErrors = false
                }
                is LeadFormEvent.ShowValidationErrors -> {
                    showValidationErrors = true
                }
                is LeadFormEvent.LeadSaved -> {
                    navController.popBackStack()
                }
                LeadFormEvent.NavigateBack -> {
                    navController.popBackStack()
                }
            }
        }
    }
    
    Scaffold(
        topBar = {
            LeadFormTopBar(
                isEditMode = state.isEditMode,
                onNavigateBack = viewModel::navigateBack,
                onClearError = viewModel::clearError,
                isSaving = state.isSaving
            )
        }
    ) { paddingValues ->
        LeadFormContent(
            state = state,
            onFieldChanged = { field, value ->
                when (field) {
                    "name" -> viewModel.updateName(value)
                    "email" -> viewModel.updateEmail(value)
                    "phone" -> viewModel.updatePhone(value)
                    "whatsapp" -> viewModel.updateWhatsapp(value)
                    "address" -> viewModel.updateAddress(value)
                    "city" -> viewModel.updateCity(value)
                    "state" -> viewModel.updateState(value)
                    "zipCode" -> viewModel.updateZipCode(value)
                    "budget" -> viewModel.updateBudget(value)
                    "budgetMin" -> viewModel.updateBudgetMin(value)
                    "budgetMax" -> viewModel.updateBudgetMax(value)
                    "propertyTypePreference" -> viewModel.updatePropertyTypePreference(value)
                    "bedroomsPreferred" -> viewModel.updateBedroomsPreferred(value)
                    "areaMin" -> viewModel.updateAreaMin(value)
                    "areaMax" -> viewModel.updateAreaMax(value)
                    "locationPreference" -> viewModel.updateLocationPreference(value)
                    "urgencyLevel" -> viewModel.updateUrgencyLevel(value)
                    "financing" -> viewModel.updateFinancing(value)
                    "notes" -> viewModel.updateNotes(value)
                }
            },
            onStatusChanged = viewModel::updateStatus,
            onSourceChanged = viewModel::updateSource,
            onToggleExistingProperty = viewModel::toggleExistingProperty,
            onTogglePropertyToSell = viewModel::togglePropertyToSell,
            onToggleIsFavorite = viewModel::toggleIsFavorite,
            onToggleIsPriority = viewModel::toggleIsPriority,
            onCalculateScore = viewModel::calculateScore,
            onSaveLead = viewModel::saveLead,
            showValidationErrors = showValidationErrors
        )
    }
}

/**
 * TopBar do formulário
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadFormTopBar(
    isEditMode: Boolean,
    onNavigateBack: () -> Unit,
    onClearError: () -> Unit,
    isSaving: Boolean
) {
    TopAppBar(
        title = {
            Text(if (isEditMode) "Editar Lead" else "Novo Lead")
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
            }
        },
        actions = {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .size(24.dp)
                )
            }
        }
    )
}

/**
 * Conteúdo principal do formulário
 */
@Composable
fun LeadFormContent(
    state: LeadFormState,
    onFieldChanged: (String, String) -> Unit,
    onStatusChanged: (LeadStatus) -> Unit,
    onSourceChanged: (LeadSource) -> Unit,
    onToggleExistingProperty: () -> Unit,
    onTogglePropertyToSell: () -> Unit,
    onToggleIsFavorite: () -> Unit,
    onToggleIsPriority: () -> Unit,
    onCalculateScore: () -> Unit,
    onSaveLead: () -> Unit,
    showValidationErrors: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Score calculado
        if (state.score > 0) {
            ScoreIndicatorCard(
                score = state.score,
                level = state.qualificationLevel
            )
        }
        
        // Dados pessoais
        PersonalInfoSection(
            state = state,
            onFieldChanged = onFieldChanged,
            showValidationErrors = showValidationErrors,
            onCalculateScore = onCalculateScore
        )
        
        // Endereço
        AddressSection(
            state = state,
            onFieldChanged = onFieldChanged,
            showValidationErrors = showValidationErrors
        )
        
        // Qualificação
        QualificationSection(
            state = state,
            onStatusChanged = onStatusChanged,
            onSourceChanged = onSourceChanged
        )
        
        // Critérios de busca
        SearchCriteriaSection(
            state = state,
            onFieldChanged = onFieldChanged,
            onToggleExistingProperty = onToggleExistingProperty,
            onTogglePropertyToSell = onTogglePropertyToSell,
            showValidationErrors = showValidationErrors
        )
        
        // Flags
        FlagsSection(
            state = state,
            onToggleIsFavorite = onToggleIsFavorite,
            onToggleIsPriority = onToggleIsPriority
        )
        
        // Notas
        NotesSection(
            state = state,
            onFieldChanged = onFieldChanged
        )
        
        // Botão salvar
        SaveButton(
            isSaving = state.isSaving,
            onSave = onSaveLead,
            hasErrors = state.errors.isNotEmpty()
        )
        
        // Espaçamento final
        Spacer(modifier = Modifier.height(32.dp))
    }
}

/**
 * Card do score calculado
 */
@Composable
fun ScoreIndicatorCard(
    score: Int,
    level: String
) {
    val (color, displayText) = when {
        score >= 80 -> Color(0xFF4CAF50) to "🔥 Lead Quente"
        score >= 60 -> Color(0xFFFF9800) to "⚡ Lead Morno"
        score >= 40 -> Color(0xFF2196F3) to "🌡️ Lead Morno"
        score >= 20 -> Color(0xFF9E9E9E) to "❄️ Lead Frio"
        else -> Color(0xFF757575) to "📋 Novo Lead"
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = color,
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = score.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.titleMedium,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Qualificação: $level",
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
        }
    }
}

/**
 * Seção de informações pessoais
 */
@Composable
fun PersonalInfoSection(
    state: LeadFormState,
    onFieldChanged: (String, String) -> Unit,
    showValidationErrors: Boolean,
    onCalculateScore: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            SectionTitle(title = "Informações Pessoais", icon = Icons.Default.Person)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Nome
            FormField(
                value = state.name,
                onValueChange = { onFieldChanged("name", it) },
                label = "Nome Completo *",
                placeholder = "Digite o nome completo",
                leadingIcon = Icons.Default.Person,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                error = state.errors["name"],
                showError = showValidationErrors
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Email
            FormField(
                value = state.email,
                onValueChange = { onFieldChanged("email", it) },
                label = "Email *",
                placeholder = "email@exemplo.com",
                leadingIcon = Icons.Default.Email,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                error = state.errors["email"],
                showError = showValidationErrors
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Telefone
            FormField(
                value = state.phone,
                onValueChange = { onFieldChanged("phone", it) },
                label = "Telefone *",
                placeholder = "(11) 99999-9999",
                leadingIcon = Icons.Default.Phone,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                error = state.errors["phone"],
                showError = showValidationErrors
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // WhatsApp
            FormField(
                value = state.whatsapp,
                onValueChange = { onFieldChanged("whatsapp", it) },
                label = "WhatsApp",
                placeholder = "(11) 99999-9999",
                leadingIcon = Icons.Default.Chat,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                )
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Botão calcular score
            Button(
                onClick = onCalculateScore,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Calculate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Calcular Score")
            }
        }
    }
}

/**
 * Seção de endereço
 */
@Composable
fun AddressSection(
    state: LeadFormState,
    onFieldChanged: (String, String) -> Unit,
    showValidationErrors: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            SectionTitle(title = "Endereço", icon = Icons.Default.LocationOn)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Endereço
            FormField(
                value = state.address,
                onValueChange = { onFieldChanged("address", it) },
                label = "Endereço",
                placeholder = "Rua, número, bairro",
                leadingIcon = Icons.Default.Home,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Cidade e Estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormField(
                    value = state.city,
                    onValueChange = { onFieldChanged("city", it) },
                    label = "Cidade",
                    placeholder = "São Paulo",
                    leadingIcon = Icons.Default.LocationCity,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.weight(2f)
                )
                
                FormField(
                    value = state.state,
                    onValueChange = { onFieldChanged("state", it) },
                    label = "UF",
                    placeholder = "SP",
                    leadingIcon = Icons.Default.Map,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // CEP
            FormField(
                value = state.zipCode,
                onValueChange = { onFieldChanged("zipCode", it) },
                label = "CEP",
                placeholder = "00000-000",
                leadingIcon = Icons.Default.LocalPostOffice,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )
            )
        }
    }
}

/**
 * Seção de qualificação
 */
@Composable
fun QualificationSection(
    state: LeadFormState,
    onStatusChanged: (LeadStatus) -> Unit,
    onSourceChanged: (LeadSource) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            SectionTitle(title = "Qualificação", icon = Icons.Default.Star)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Status
            DropdownField(
                value = state.status.name,
                onValueChange = { status ->
                    onStatusChanged(LeadStatus.valueOf(status))
                },
                label = "Status Inicial",
                options = LeadStatus.values().map { it.name to it.getDisplayName() },
                leadingIcon = Icons.Default.SupervisedUserCircle
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Fonte
            DropdownField(
                value = state.source.name,
                onValueChanged = { source ->
                    onSourceChanged(LeadSource.valueOf(source))
                },
                label = "Fonte de Origem",
                options = LeadSource.values().map { it.name to it.getDisplayName() },
                leadingIcon = Icons.Default.Source
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Nível de urgência
            DropdownField(
                value = state.urgencyLevel,
                onValueChange = { onFieldChanged("urgencyLevel", it) },
                label = "Urgência",
                options = listOf(
                    "Urgente" to "Urgente",
                    "1-3 meses" to "1-3 meses",
                    "3-6 meses" to "3-6 meses",
                    "Mais de 6 meses" to "Mais de 6 meses",
                    "" to "Não informado"
                ),
                leadingIcon = Icons.Default.Schedule
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Financiamento
            DropdownField(
                value = state.financing,
                onValueChange = { onFieldChanged("financing", it) },
                label = "Forma de Pagamento",
                options = listOf(
                    "À vista" to "À vista",
                    "Financiamento" to "Financiamento",
                    "Consórcio" to "Consórcio",
                    " mixture" to " mixture",
                    "" to "Não informado"
                ),
                leadingIcon = Icons.Default.AccountBalance
            )
        }
    }
}

/**
 * Seção de critérios de busca
 */
@Composable
fun SearchCriteriaSection(
    state: LeadFormState,
    onFieldChanged: (String, String) -> Unit,
    onToggleExistingProperty: () -> Unit,
    onTogglePropertyToSell: () -> Unit,
    showValidationErrors: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            SectionTitle(title = "Critérios de Busca", icon = Icons.Default.Search)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Orçamento único
            FormField(
                value = state.budget,
                onValueChange = { onFieldChanged("budget", it) },
                label = "Orçamento",
                placeholder = "500000",
                leadingIcon = Icons.Default.AttachMoney,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                error = state.errors["budget"],
                showError = showValidationErrors
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Intervalo de orçamento
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormField(
                    value = state.budgetMin,
                    onValueChange = { onFieldChanged("budgetMin", it) },
                    label = "Mínimo",
                    placeholder = "300000",
                    leadingIcon = Icons.Default.TrendingDown,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    error = state.errors["budgetRange"],
                    showError = showValidationErrors,
                    modifier = Modifier.weight(1f)
                )
                
                FormField(
                    value = state.budgetMax,
                    onValueChange = { onFieldChanged("budgetMax", it) },
                    label = "Máximo",
                    placeholder = "700000",
                    leadingIcon = Icons.Default.TrendingUp,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    error = state.errors["budgetRange"],
                    showError = showValidationErrors,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Tipo de propriedade
            DropdownField(
                value = state.propertyTypePreference,
                onValueChange = { onFieldChanged("propertyTypePreference", it) },
                label = "Tipo de Propriedade",
                options = listOf(
                    "Apartamento" to "Apartamento",
                    "Casa" to "Casa",
                    "Sobrado" to "Sobrado",
                    "Cobertura" to "Cobertura",
                    "Kitnet" to "Kitnet",
                    "Studio" to "Studio",
                    "Loft" to "Loft",
                    "Casa de Condomínio" to "Casa de Condomínio",
                    "Terreno" to "Terreno",
                    "Comercial" to "Comercial",
                    "Industrial" to "Industrial"
                ),
                leadingIcon = Icons.Default.Home
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Quartos preferidos
            FormField(
                value = state.bedroomsPreferred,
                onValueChange = { onFieldChanged("bedroomsPreferred", it) },
                label = "Quartos Preferidos",
                placeholder = "2",
                leadingIcon = Icons.Default.SingleBed,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                )
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Intervalo de área
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormField(
                    value = state.areaMin,
                    onValueChange = { onFieldChanged("areaMin", it) },
                    label = "Área Mín (m²)",
                    placeholder = "50",
                    leadingIcon = Icons.Default.ViewCompact,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    error = state.errors["areaRange"],
                    showError = showValidationErrors,
                    modifier = Modifier.weight(1f)
                )
                
                FormField(
                    value = state.areaMax,
                    onValueChange = { onFieldChanged("areaMax", it) },
                    label = "Área Máx (m²)",
                    placeholder = "150",
                    leadingIcon = Icons.Default.ViewCompact,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    error = state.errors["areaRange"],
                    showError = showValidationErrors,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Localização preferida
            FormField(
                value = state.locationPreference,
                onValueChange = { onFieldChanged("locationPreference", it) },
                label = "Localização Preferida",
                placeholder = "Zona Sul, Centro, Barra da Tijuca...",
                leadingIcon = Icons.Default.Place,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Propriedades existentes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SwitchItem(
                    checked = state.existingProperty,
                    onCheckedChange = { onToggleExistingProperty() },
                    label = "Já possui propriedade"
                )
                
                SwitchItem(
                    checked = state.propertyToSell,
                    onCheckedChange = { onTogglePropertyToSell() },
                    label = "Tem propriedade para vender"
                )
            }
        }
    }
}

/**
 * Seção de flags
 */
@Composable
fun FlagsSection(
    state: LeadFormState,
    onToggleIsFavorite: () -> Unit,
    onToggleIsPriority: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            SectionTitle(title = "Configurações", icon = Icons.Default.Settings)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SwitchItem(
                    checked = state.isFavorite,
                    onCheckedChange = { onToggleIsFavorite() },
                    label = "Adicionar aos favoritos",
                    icon = if (state.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SwitchItem(
                    checked = state.isPriority,
                    onCheckedChange = { onToggleIsPriority() },
                    label = "Marcar como prioritário",
                    icon = if (state.isPriority) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown
                )
            }
        }
    }
}

/**
 * Seção de notas
 */
@Composable
fun NotesSection(
    state: LeadFormState,
    onFieldChanged: (String, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            SectionTitle(title = "Observações", icon = Icons.Default.Notes)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = state.notes,
                onValueChange = { onFieldChanged("notes", it) },
                label = { Text("Notas e observações") },
                placeholder = { Text("Adicione informações importantes sobre este lead...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                maxLines = 5
            )
        }
    }
}

/**
 * Botão de salvar
 */
@Composable
fun SaveButton(
    isSaving: Boolean,
    onSave: () -> Unit,
    hasErrors: Boolean
) {
    Button(
        onClick = onSave,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        enabled = !isSaving && !hasErrors
    ) {
        if (isSaving) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Salvando...")
        } else {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Salvar Lead")
        }
    }
    
    if (hasErrors) {
        Text(
            text = "Corrija os erros antes de salvar",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

// ===== COMPONENTES REUTILIZÁVEIS =====

/**
 * Título de seção
 */
@Composable
fun SectionTitle(
    title: String,
    icon: ImageVector
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Campo de formulário
 */
@Composable
fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    error: String? = null,
    showError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (showError && error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            keyboardOptions = keyboardOptions,
            isError = showError && error != null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        
        if (showError && error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

/**
 * Campo dropdown
 */
@Composable
fun DropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    options: List<Pair<String, String>>,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    
    Column(modifier = modifier) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = options.find { it.first == value }?.second ?: value,
                onValueChange = { },
                label = { Text(label) },
                leadingIcon = {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                readOnly = true,
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.second) },
                        onClick = {
                            onValueChange(option.first)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * Item switch
 */
@Composable
fun SwitchItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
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

fun LeadSource.getDisplayName(): String = when (this) {
    LeadSource.MANUAL -> "Manual"
    LeadSource.WEBSITE -> "Site"
    LeadSource.PORTAL -> "Portal"
    LeadSource.REFERRAL -> "Indicação"
    LeadSource.SOCIAL -> "Redes Sociais"
    LeadSource.PHONE -> "Ligação"
    LeadSource.EMAIL -> "Email"
    LeadSource.EVENT -> "Evento"
    LeadSource.OTHER -> "Outros"
}