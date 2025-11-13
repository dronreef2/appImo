package com.imovel.app.presentation.screen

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.imovel.app.R
import com.imovel.app.domain.model.PropertyType
import com.imovel.app.presentation.viewmodel.LocationSelectionUiState
import com.imovel.app.presentation.viewmodel.PhotoUploadUiState
import com.imovel.app.presentation.viewmodel.PropertyFormData
import com.imovel.app.presentation.viewmodel.PropertyFormUiState
import com.imovel.app.presentation.viewmodel.PropertyFormViewModel

/**
 * Tela de formulário para cadastro/edição de imóveis
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropertyFormScreen(
    propertyId: String?,
    navController: NavController,
    viewModel: PropertyFormViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val locationState by viewModel.locationState.collectAsState()
    val photoState by viewModel.photoState.collectAsState()
    val formData by viewModel.formData.collectAsState()
    
    // Carrega dados se for edição
    LaunchedEffect(propertyId) {
        if (propertyId != null && propertyId != "new") {
            viewModel.loadPropertyForEdit(propertyId)
        } else {
            viewModel.startNewProperty()
        }
    }
    
    Scaffold(
        topBar = {
            PropertyFormTopBar(
                isEditing = propertyId != null && propertyId != "new",
                onBackClick = { navController.popBackStack() },
                onSaveClick = { viewModel.saveProperty() },
                isValid = formData.isValid().isEmpty()
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            when (uiState) {
                PropertyFormUiState.Initial -> {
                    PropertyFormContent(
                        formData = formData,
                        locationState = locationState,
                        photoState = photoState,
                        onDataChange = { dataUpdater ->
                            // Implementar atualização de dados
                        },
                        onLocationClick = { viewModel.showLocationSelector() },
                        onPhotosClick = { viewModel.selectPhotos() },
                        onLocationSelected = { coordinates, address ->
                            viewModel.onLocationSelected(coordinates, address)
                        },
                        hideLocationSelector = { viewModel.hideLocationSelector() },
                        clearPhotoState = { viewModel.clearPhotoState() }
                    )
                }
                PropertyFormUiState.Loading -> {
                    PropertyFormLoadingState()
                }
                PropertyFormUiState.Editing -> {
                    // State já tratado no PropertyFormContent via formData
                    PropertyFormContent(
                        formData = formData,
                        locationState = locationState,
                        photoState = photoState,
                        onDataChange = { dataUpdater ->
                            // Implementar atualização de dados
                        },
                        onLocationClick = { viewModel.showLocationSelector() },
                        onPhotosClick = { viewModel.selectPhotos() },
                        onLocationSelected = { coordinates, address ->
                            viewModel.onLocationSelected(coordinates, address)
                        },
                        hideLocationSelector = { viewModel.hideLocationSelector() },
                        clearPhotoState = { viewModel.clearPhotoState() }
                    )
                }
                PropertyFormUiState.Saving -> {
                    PropertyFormSavingState(progress = uiState.progress)
                }
                PropertyFormUiState.Success -> {
                    PropertyFormSuccessState(
                        propertyId = uiState.propertyId,
                        onBackClick = { navController.popBackStack() }
                    )
                }
                is PropertyFormUiState.Error -> {
                    PropertyFormErrorState(
                        message = uiState.message,
                        onRetry = { viewModel.saveProperty() }
                    )
                }
                PropertyFormUiState.ValidationError -> {
                    PropertyFormValidationErrorState(
                        validationErrors = formData.isValid(),
                        onDismiss = { /* State já é transient */ }
                    )
                }
            }
        }
    }
}

/**
 * TopBar do formulário
 */
@Composable
private fun PropertyFormTopBar(
    isEditing: Boolean,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    isValid: Boolean
) {
    TopAppBar(
        title = { 
            Text(
                text = if (isEditing) "Editar Imóvel" else "Novo Imóvel"
            ) 
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Voltar"
                )
            }
        },
        actions = {
            Button(
                onClick = onSaveClick,
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = if (isEditing) "Atualizar" else "Salvar"
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    )
}

/**
 * Estado de carregamento
 */
@Composable
private fun PropertyFormLoadingState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Carregando dados...",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/**
 * Estado de salvando
 */
@Composable
private fun PropertyFormSavingState(progress: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                progress = progress / 100f,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Salvando imóvel...",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${progress}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Estado de sucesso
 */
@Composable
private fun PropertyFormSuccessState(
    propertyId: String,
    onBackClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Imóvel salvo com sucesso!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "O imóvel foi salvo e já está disponível.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onBackClick) {
                Text("Voltar para Lista")
            }
        }
    }
}

/**
 * Estado de erro
 */
@Composable
private fun PropertyFormErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Erro ao salvar",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onRetry) {
                Text("Tentar Novamente")
            }
        }
    }
}

/**
 * Estado de erro de validação
 */
@Composable
private fun PropertyFormValidationErrorState(
    validationErrors: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dados Inválidos") },
        text = {
            Column {
                Text(
                    text = "Por favor, corrija os seguintes campos:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                validationErrors.forEach { error ->
                    Text(
                        text = "• $error",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Entendido")
            }
        }
    )
}

/**
 * Conteúdo principal do formulário
 */
@Composable
private fun PropertyFormContent(
    formData: PropertyFormData,
    locationState: LocationSelectionUiState,
    photoState: PhotoUploadUiState,
    onDataChange: (PropertyFormData.() -> PropertyFormData) -> Unit,
    onLocationClick: () -> Unit,
    onPhotosClick: () -> Unit,
    onLocationSelected: (com.imovel.app.domain.model.Coordenadas, String) -> Unit,
    hideLocationSelector: () -> Unit,
    clearPhotoState: () -> Unit
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Tipo de imóvel
        PropertyTypeSection(
            selectedType = formData.tipo,
            onTypeChange = { onDataChange { copy(tipo = it) } }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Informações básicas
        BasicInfoSection(
            formData = formData,
            onDataChange = onDataChange
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Localização
        LocationSection(
            formData = formData,
            onLocationClick = onLocationClick
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Dimensões e características
        DimensionsSection(
            formData = formData,
            onDataChange = onDataChange
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Preço
        PriceSection(
            formData = formData,
            onDataChange = onDataChange
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Características adicionais
        AdditionalFeaturesSection(
            formData = formData,
            onDataChange = onDataChange
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Proprietário
        OwnerSection(
            formData = formData,
            onDataChange = onDataChange
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Fotos
        PhotosSection(
            photos = formData.fotos,
            photoState = photoState,
            onPhotosClick = onPhotosClick,
            onRemovePhoto = { photoId ->
                onDataChange { copy(fotos = fotos.filter { it.id != photoId }) }
            },
            onSetAsCover = { photoId ->
                onDataChange {
                    copy(fotos = fotos.map { 
                        if (it.id == photoId) it.copy(capa = true) 
                        else it.copy(capa = false) 
                    })
                }
            },
            clearPhotoState = clearPhotoState
        )
        
        Spacer(modifier = Modifier.height(100.dp)) // Espaço final
    }
    
    // Modal de seleção de localização
    if (locationState is LocationSelectionUiState.MapReady || 
        locationState is LocationSelectionUiState.LocationSelected) {
        LocationSelectionDialog(
            state = locationState,
            onLocationSelected = onLocationSelected,
            onDismiss = hideLocationSelector
        )
    }
}

/**
 * Seção de tipo de imóvel
 */
@Composable
private fun PropertyTypeSection(
    selectedType: PropertyType,
    onTypeChange: (PropertyType) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Tipo de Imóvel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PropertyType.values()) { type ->
                    FilterChip(
                        onClick = { onTypeChange(type) },
                        label = {
                            Text(
                                text = when (type) {
                                    PropertyType.APARTAMENTO -> "Apartamento"
                                    PropertyType.CASA -> "Casa"
                                    PropertyType.TERRENO -> "Terreno"
                                    PropertyType.COMERCIAL -> "Comercial"
                                    PropertyType.GALPAO -> "Galpão"
                                    PropertyType.SALA -> "Sala"
                                    PropertyType.LOJA -> "Loja"
                                    PropertyType.ANDAR -> "Andar"
                                    PropertyType.BARRACAO -> "Barracão"
                                    PropertyType.QUITINETE -> "Kitnet"
                                    PropertyType.STUDIO -> "Studio"
                                    else -> type.name
                                }
                            )
                        },
                        selected = selectedType == type,
                        modifier = Modifier.height(40.dp)
                    )
                }
            }
        }
    }
}

/**
 * Seção de informações básicas
 */
@Composable
private fun BasicInfoSection(
    formData: PropertyFormData,
    onDataChange: (PropertyFormData.() -> PropertyFormData) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Informações Básicas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.titulo,
                onValueChange = { onDataChange { copy(titulo = it) } },
                label = { Text("Título do Imóvel *") },
                placeholder = { Text("Ex: Apartamento 2 quartos - Centro") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.descricao,
                onValueChange = { onDataChange { copy(descricao = it) } },
                label = { Text("Descrição *") },
                placeholder = { Text("Descreva as características do imóvel...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                maxLines = 4
            )
        }
    }
}

/**
 * Seção de localização
 */
@Composable
private fun LocationSection(
    formData: PropertyFormData,
    onLocationClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Localização",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalButton(onClick = onLocationClick) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Selecionar no Mapa")
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.cep,
                onValueChange = { 
                    if (it.length <= 8) onDataChange { copy(cep = it) }
                },
                label = { Text("CEP *") },
                placeholder = { Text("00000-000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = VisualTransformation.None,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.endereco,
                onValueChange = { onDataChange { copy(endereco = it) } },
                label = { Text("Endereço *") },
                placeholder = { Text("Rua, número, complemento") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.bairro,
                onValueChange = { onDataChange { copy(bairro = it) } },
                label = { Text("Bairro *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = formData.cidade,
                    onValueChange = { onDataChange { copy(cidade = it) } },
                    label = { Text("Cidade *") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = formData.estado,
                    onValueChange = { onDataChange { copy(estado = it.uppercase()) } },
                    label = { Text("Estado *") },
                    modifier = Modifier.weight(0.5f),
                    singleLine = true
                )
            }
        }
    }
}

/**
 * Seção de dimensões
 */
@Composable
private fun DimensionsSection(
    formData: PropertyFormData,
    onDataChange: (PropertyFormData.() -> PropertyFormData) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Dimensões",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = formData.areaTotal,
                    onValueChange = { onDataChange { copy(areaTotal = it) } },
                    label = { Text("Área Total (m²)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = formData.areaConstruida,
                    onValueChange = { onDataChange { copy(areaConstruida = it) } },
                    label = { Text("Área Construída (m²)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = formData.quartos,
                    onValueChange = { onDataChange { copy(quartos = it) } },
                    label = { Text("Quartos") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = formData.banheiros,
                    onValueChange = { onDataChange { copy(banheiros = it) } },
                    label = { Text("Banheiros") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = formData.suites,
                    onValueChange = { onDataChange { copy(suites = it) } },
                    label = { Text("Suítes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = formData.vagasGaragem,
                    onValueChange = { onDataChange { copy(vagasGaragem = it) } },
                    label = { Text("Vagas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
        }
    }
}

/**
 * Seção de preço
 */
@Composable
private fun PriceSection(
    formData: PropertyFormData,
    onDataChange: (PropertyFormData.() -> PropertyFormData) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Preços",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.preco,
                onValueChange = { onDataChange { copy(preco = it) } },
                label = { Text("Preço *") },
                placeholder = { Text("0,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.taxaCondominio,
                onValueChange = { onDataChange { copy(taxaCondominio = it) } },
                label = { Text("Taxa de Condomínio") },
                placeholder = { Text("0,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.iptu,
                onValueChange = { onDataChange { copy(iptu = it) } },
                label = { Text("IPTU Mensal") },
                placeholder = { Text("0,00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
    }
}

/**
 * Seção de características adicionais
 */
@Composable
private fun AdditionalFeaturesSection(
    formData: PropertyFormData,
    onDataChange: (PropertyFormData.() -> PropertyFormData) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Características Adicionais",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            // Switches para características
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FeatureSwitch(
                    text = "Mobiliado",
                    checked = formData.mobiliado,
                    onCheckedChange = { onDataChange { copy(mobiliado = it) } }
                )
                
                FeatureSwitch(
                    text = "Pet Friendly",
                    checked = formData.petFriendly,
                    onCheckedChange = { onDataChange { copy(petFriendly = it) } }
                )
                
                FeatureSwitch(
                    text = "Permite Fumantes",
                    checked = formData.permiteFumantes,
                    onCheckedChange = { onDataChange { copy(permiteFumantes = it) } }
                )
            }
        }
    }
}

/**
 * Switch de característica
 */
@Composable
private fun FeatureSwitch(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

/**
 * Seção do proprietário
 */
@Composable
private fun OwnerSection(
    formData: PropertyFormData,
    onDataChange: (PropertyFormData.() -> PropertyFormData) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Proprietário",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.proprietario,
                onValueChange = { onDataChange { copy(proprietario = it) } },
                label = { Text("Nome do Proprietário *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.telefoneProprietario,
                onValueChange = { onDataChange { copy(telefoneProprietario = it) } },
                label = { Text("Telefone *") },
                placeholder = { Text("(00) 00000-0000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = formData.emailProprietario,
                onValueChange = { onDataChange { copy(emailProprietario = it) } },
                label = { Text("Email") },
                placeholder = { Text("email@exemplo.com") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
    }
}

/**
 * Seção de fotos
 */
@Composable
private fun PhotosSection(
    photos: List<com.imovel.app.domain.model.PropertyPhoto>,
    photoState: PhotoUploadUiState,
    onPhotosClick: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    onSetAsCover: (String) -> Unit,
    clearPhotoState: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Fotos do Imóvel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                
                if (photos.size < 20) {
                    FilledTonalButton(onClick = onPhotosClick) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Adicionar")
                    }
                }
            }
            
            if (photos.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Nenhuma foto adicionada",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Grid de fotos
                LazyVerticalGrid(
                    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                    modifier = Modifier.height(200.dp),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(
                        items = photos,
                        key = { it.id }
                    ) { photo ->
                        PhotoThumbnailCard(
                            photo = photo,
                            onRemoveClick = { onRemovePhoto(photo.id) },
                            onSetAsCover = { onSetAsCover(photo.id) }
                        )
                    }
                }
            }
        }
    }
    
    // Estado de upload
    when (photoState) {
        is PhotoUploadUiState.Uploading -> {
            LinearProgressIndicator(
                progress = photoState.progress / 100f,
                modifier = Modifier.fillMaxWidth()
            )
        }
        is PhotoUploadUiState.Error -> {
            AlertDialog(
                onDismissRequest = clearPhotoState,
                title = { Text("Erro no Upload") },
                text = { Text(photoState.message) },
                confirmButton = {
                    TextButton(onClick = clearPhotoState) {
                        Text("Entendido")
                    }
                }
            )
        }
        else -> { /* Outros estados não mostram nada */ }
    }
}

/**
 * Card de thumbnail de foto
 */
@Composable
private fun PhotoThumbnailCard(
    photo: com.imovel.app.domain.model.PropertyPhoto,
    onRemoveClick: () -> Unit,
    onSetAsCover: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
    ) {
        AsyncImage(
            model = photo.caminhoArquivoLocal,
            contentDescription = photo.descricao ?: "Foto do imóvel",
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        
        // Indicador de capa
        if (photo.capa) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Foto de capa",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Capa",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        // Botões de ação
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            // Botão de remover
            IconButton(
                onClick = onRemoveClick,
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.TopEnd)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remover foto",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
            
            // Botão de definir como capa
            if (!photo.capa) {
                FilledTonalIconButton(
                    onClick = onSetAsCover,
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Definir como capa",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Dialog de seleção de localização
 */
@Composable
private fun LocationSelectionDialog(
    state: LocationSelectionUiState,
    onLocationSelected: (com.imovel.app.domain.model.Coordenadas, String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Selecionar Localização") },
        text = {
            Column {
                Text(
                    text = "Toque no mapa para selecionar a localização do imóvel.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                // Placeholder para mapa
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Mapa Interativo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "(Integração com Google Maps)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Coordenadas selecionadas
                if (state is LocationSelectionUiState.LocationSelected) {
                    Text(
                        text = "Local selecionado: ${state.address}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (state is LocationSelectionUiState.MapReady || state is LocationSelectionUiState.LocationSelected) {
                Button(
                    onClick = {
                        // Simula seleção de coordenadas
                        onLocationSelected(
                            com.imovel.app.domain.model.Coordenadas(-23.5505, -46.6333),
                            "São Paulo, SP"
                        )
                    }
                ) {
                    Text("Confirmar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}