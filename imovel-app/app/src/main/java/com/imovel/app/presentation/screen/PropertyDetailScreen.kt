package com.imovel.app.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.imovel.app.R
import com.imovel.app.domain.model.*
import com.imovel.app.presentation.viewmodel.PropertyDetailUiState
import com.imovel.app.presentation.viewmodel.PropertyDetailViewModel
import com.imovel.app.presentation.viewmodel.VisitNotesUiState
import com.imovel.app.presentation.viewmodel.VisitSchedulingUiState

/**
 * Tela de detalhes do imóvel
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropertyDetailScreen(
    propertyId: String,
    navController: NavController,
    viewModel: PropertyDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val visitNotesState by viewModel.visitNotesState.collectAsState()
    val schedulingState by viewModel.schedulingState.collectAsState()
    
    LaunchedEffect(propertyId) {
        viewModel.loadPropertyDetails(propertyId)
    }
    
    Scaffold(
        topBar = {
            PropertyDetailTopBar(
                onBackClick = { navController.popBackStack() },
                onShareClick = { viewModel.shareProperty() },
                onEditClick = { viewModel.navigateToEdit() }
            )
        }
    ) { paddingValues ->
        when (uiState) {
            PropertyDetailUiState.Initial -> {
                InitialLoadingState()
            }
            PropertyDetailUiState.Loading -> {
                PropertyDetailLoadingState()
            }
            is PropertyDetailUiState.Success -> {
                PropertyDetailContent(
                    property = uiState.property,
                    photos = uiState.photos,
                    isFavorite = uiState.isFavorite,
                    visitNotesState = visitNotesState,
                    schedulingState = schedulingState,
                    onFavoriteClick = { viewModel.toggleFavorite() },
                    onCallClick = { viewModel.callOwner() },
                    onWhatsAppClick = { viewModel.sendWhatsApp() },
                    onEmailClick = { viewModel.sendEmail() },
                    onMapsClick = { viewModel.openInMaps() },
                    onPhotoClick = { index -> viewModel.navigateToPhotoGallery(index) },
                    onVisitNotesClick = { viewModel.showVisitNotes() },
                    onScheduleVisitClick = { viewModel.startVisitScheduling() },
                    onSaveVisitNotes = { notes -> viewModel.updateVisitNotes(notes) },
                    onCancelVisitNotes = { viewModel.cancelVisitNotes() },
                    onConfirmVisitScheduling = { viewModel.confirmVisitScheduling() }
                )
            }
            is PropertyDetailUiState.Error -> {
                PropertyDetailErrorState(
                    message = uiState.message,
                    onRetryClick = { viewModel.loadPropertyDetails(propertyId) }
                )
            }
            PropertyDetailUiState.NotFound -> {
                PropertyNotFoundState(
                    onBackClick = { navController.popBackStack() }
                )
            }
            PropertyDetailUiState.Deleted -> {
                PropertyDeletedState(
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}

/**
 * TopBar da tela de detalhes
 */
@Composable
private fun PropertyDetailTopBar(
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit
) {
    TopAppBar(
        title = { Text("Detalhes do Imóvel") },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Voltar"
                )
            }
        },
        actions = {
            IconButton(onClick = onShareClick) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Compartilhar"
                )
            }
            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar"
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
private fun PropertyDetailLoadingState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

/**
 * Estado de erro
 */
@Composable
private fun PropertyDetailErrorState(
    message: String,
    onRetryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Erro ao carregar imóvel",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onRetryClick) {
                Text("Tentar novamente")
            }
        }
    }
}

/**
 * Estado de imóvel não encontrado
 */
@Composable
private fun PropertyNotFoundState(
    onBackClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Imóvel não encontrado",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "O imóvel que você procura não existe ou foi removido.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onBackClick) {
                Text("Voltar")
            }
        }
    }
}

/**
 * Estado de imóvel deletado
 */
@Composable
private fun PropertyDeletedState(
    onBackClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Imóvel removido",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Este imóvel foi removido e não está mais disponível.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onBackClick) {
                Text("Voltar")
            }
        }
    }
}

/**
 * Conteúdo principal dos detalhes
 */
@Composable
private fun PropertyDetailContent(
    property: Property,
    photos: List<PropertyPhoto>,
    isFavorite: Boolean,
    visitNotesState: VisitNotesUiState,
    schedulingState: VisitSchedulingUiState,
    onFavoriteClick: () -> Unit,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onEmailClick: () -> Unit,
    onMapsClick: () -> Unit,
    onPhotoClick: (Int) -> Unit,
    onVisitNotesClick: () -> Unit,
    onScheduleVisitClick: () -> Unit,
    onSaveVisitNotes: (String) -> Unit,
    onCancelVisitNotes: () -> Unit,
    onConfirmVisitScheduling: () -> Unit
) {
    val scrollState = rememberScrollState()
    
    Box {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            // Galeria de fotos
            PropertyPhotoGallery(
                photos = photos,
                onPhotoClick = onPhotoClick,
                modifier = Modifier.fillMaxWidth()
            )
            
            // Informações principais
            PropertyMainInfo(
                property = property,
                isFavorite = isFavorite,
                onFavoriteClick = onFavoriteClick
            )
            
            // Detalhes do imóvel
            PropertyDetailsSection(property = property)
            
            // Localização
            PropertyLocationSection(
                property = property,
                onMapsClick = onMapsClick
            )
            
            // Proprietário
            PropertyOwnerSection(
                property = property,
                onCallClick = onCallClick,
                onWhatsAppClick = onWhatsAppClick,
                onEmailClick = onEmailClick
            )
            
            // Características
            PropertyFeaturesSection(property = property)
            
            Spacer(modifier = Modifier.height(100.dp)) // Espaço para botões fixos
        }
        
        // Ações fixas na parte inferior
        PropertyActionButtons(
            onVisitNotesClick = onVisitNotesClick,
            onScheduleVisitClick = onScheduleVisitClick
        )
        
        // Modal de notas de visita
        if (visitNotesState is VisitNotesUiState.Editing) {
            VisitNotesDialog(
                notes = visitNotesState.notes,
                onNotesChange = onSaveVisitNotes,
                onSave = { onSaveVisitNotes(visitNotesState.notes) },
                onCancel = onCancelVisitNotes
            )
        }
        
        // Modal de agendamento
        if (schedulingState !is VisitSchedulingUiState.Hidden) {
            VisitSchedulingDialog(
                state = schedulingState,
                onConfirm = onConfirmVisitScheduling,
                onCancel = { /* Implementar cancelamento */ }
            )
        }
    }
}

/**
 * Galeria de fotos
 */
@Composable
private fun PropertyPhotoGallery(
    photos: List<PropertyPhoto>,
    onPhotoClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (photos.isNotEmpty()) {
        LazyRow(
            modifier = modifier.height(300.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = photos,
                key = { it.id }
            ) { photo ->
                PhotoThumbnail(
                    photo = photo,
                    onClick = { 
                        val index = photos.indexOf(photo)
                        onPhotoClick(index)
                    }
                )
            }
        }
    } else {
        // Placeholder quando não há fotos
        Box(
            modifier = modifier
                .height(300.dp)
                .padding(16.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Nenhuma foto disponível",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Thumbnail de foto
 */
@Composable
private fun PhotoThumbnail(
    photo: PropertyPhoto,
    onClick: () -> Unit
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(photo.caminhoArquivoLocal)
            .crossfade(true)
            .build(),
        contentDescription = photo.descricao ?: "Foto do imóvel",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .width(250.dp)
            .height(280.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    )
}

/**
 * Informações principais do imóvel
 */
@Composable
private fun PropertyMainInfo(
    property: Property,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = property.titulo,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${property.bairro}, ${property.cidade} - ${property.estado}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                IconButton(onClick = onFavoriteClick) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Preço
            Text(
                text = "R$ ${String.format("%.2f", property.preco)}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            // Status
            Row(
                modifier = Modifier.padding(top = 8.dp)
            ) {
                AssistChip(
                    onClick = { },
                    label = {
                        Text(
                            text = when (property.status) {
                                PropertyStatus.DISPONIVEL -> "Disponível"
                                PropertyStatus.RESERVADO -> "Reservado"
                                PropertyStatus.VENDIDO -> "Vendido"
                                PropertyStatus.INDISPONIVEL -> "Indisponível"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = when (property.status) {
                                PropertyStatus.DISPONIVEL -> Icons.Default.CheckCircle
                                PropertyStatus.RESERVADO -> Icons.Default.Schedule
                                PropertyStatus.VENDIDO -> Icons.Default.Check
                                PropertyStatus.INDISPONIVEL -> Icons.Default.Cancel
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    containerColor = when (property.status) {
                        PropertyStatus.DISPONIVEL -> MaterialTheme.colorScheme.primary
                        PropertyStatus.RESERVADO -> MaterialTheme.colorScheme.secondary
                        PropertyStatus.VENDIDO -> MaterialTheme.colorScheme.error
                        PropertyStatus.INDISPONIVEL -> MaterialTheme.colorScheme.surfaceVariant
                    }.copy(alpha = 0.2f)
                )
            }
        }
    }
}

/**
 * Seção de detalhes do imóvel
 */
@Composable
private fun PropertyDetailsSection(property: Property) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Detalhes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            PropertyDetailGrid(
                property = property
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Descrição
            if (property.descricao.isNotBlank()) {
                Text(
                    text = "Descrição",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = property.descricao,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

/**
 * Grid de detalhes do imóvel
 */
@Composable
private fun PropertyDetailGrid(property: Property) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PropertyDetailRow(
            icon = Icons.Default.Straighten,
            label = "Área Total",
            value = "${property.areaTotal.toInt()}m²"
        )
        PropertyDetailRow(
            icon = Icons.Default.HomeWork,
            label = "Área Construída",
            value = "${property.areaConstruida.toInt()}m²"
        )
        PropertyDetailRow(
            icon = Icons.Default.Bed,
            label = "Quartos",
            value = "${property.quartos}"
        )
        PropertyDetailRow(
            icon = Icons.Default.Bathroom,
            label = "Banheiros",
            value = "${property.banheiros}"
        )
        if (property.suites > 0) {
            PropertyDetailRow(
                icon = Icons.Default.Bed,
                label = "Suítes",
                value = "${property.suites}"
            )
        }
        if (property.vagasGaragem > 0) {
            PropertyDetailRow(
                icon = Icons.Default.DirectionsCar,
                label = "Vagas de Garagem",
                value = "${property.vagasGaragem}"
            )
        }
        if (property.taxaCondominio > 0) {
            PropertyDetailRow(
                icon = Icons.Default.AccountBalance,
                label = "Taxa Condomínio",
                value = "R$ ${String.format("%.2f", property.taxaCondominio)}"
            )
        }
        if (property.iptu > 0) {
            PropertyDetailRow(
                icon = Icons.Default.Receipt,
                label = "IPTU",
                value = "R$ ${String.format("%.2f", property.iptu)}"
            )
        }
    }
}

/**
 * Linha de detalhe
 */
@Composable
private fun PropertyDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Seção de localização
 */
@Composable
private fun PropertyLocationSection(
    property: Property,
    onMapsClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Localização",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                
                TextButton(onClick = onMapsClick) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ver no mapa")
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            PropertyDetailRow(
                icon = Icons.Default.LocationOn,
                label = "Endereço",
                value = property.endereco
            )
            
            if (property.bairro.isNotBlank()) {
                PropertyDetailRow(
                    icon = Icons.Default.LocationCity,
                    label = "Bairro",
                    value = property.bairro
                )
            }
            
            PropertyDetailRow(
                icon = Icons.Default.Map,
                label = "Cidade",
                value = "${property.cidade} - ${property.estado}"
            )
            
            if (property.cep.isNotBlank()) {
                PropertyDetailRow(
                    icon = Icons.Default.LocalPostOffice,
                    label = "CEP",
                    value = property.cep
                )
            }
        }
    }
}

/**
 * Seção do proprietário
 */
@Composable
private fun PropertyOwnerSection(
    property: Property,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onEmailClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Proprietário",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Nome do proprietário
            PropertyDetailRow(
                icon = Icons.Default.Person,
                label = "Nome",
                value = property.proprietario
            )
            
            // Contato
            if (property.telefoneProprietario.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FilledTonalButton(
                        onClick = onCallClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ligar")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    FilledTonalButton(
                        onClick = onWhatsAppClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Message,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("WhatsApp")
                    }
                }
            }
            
            if (property.emailProprietario.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onEmailClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enviar Email")
                }
            }
        }
    }
}

/**
 * Seção de características
 */
@Composable
private fun PropertyFeaturesSection(property: Property) {
    if (property.caracteristicas.isNotEmpty() || property.comodidades.isNotEmpty()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Características",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Características personalizadas
                if (property.caracteristicas.isNotEmpty()) {
                    Text(
                        text = "Características",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    property.caracteristicas.forEach { caracteristica ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = caracteristica,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                // Comodidades
                if (property.comodidades.isNotEmpty()) {
                    Text(
                        text = "Comodidades",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    property.comodidades.forEach { comodidade ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = comodidade,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Botões de ação fixos
 */
@Composable
private fun PropertyActionButtons(
    onVisitNotesClick: () -> Unit,
    onScheduleVisitClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column {
            // Secondary action
            TextButton(
                onClick = onVisitNotesClick,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.Default.Note,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Adicionar Notas de Visita")
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Primary action
            Button(
                onClick = onScheduleVisitClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Agendar Visita",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

/**
 * Dialog para notas de visita
 */
@Composable
private fun VisitNotesDialog(
    notes: String,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Notas de Visita") },
        text = {
            Column {
                Text(
                    text = "Adicione suas observações sobre o imóvel:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    label = { Text("Observações") },
                    placeholder = { Text("Digite suas notas sobre o imóvel...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancelar")
            }
        }
    )
}

/**
 * Dialog para agendamento de visita
 */
@Composable
private fun VisitSchedulingDialog(
    state: VisitSchedulingUiState,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Agendar Visita") },
        text = {
            Text(
                text = "Funcionalidade de agendamento será implementada em breve.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onCancel) {
                Text("Entendido")
            }
        }
    )
}