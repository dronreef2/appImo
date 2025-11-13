package com.imovel.app.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.imovel.app.R
import com.imovel.app.domain.model.*
import com.imovel.app.presentation.viewmodel.PropertyFilterCriteria
import com.imovel.app.presentation.viewmodel.PropertyListUiState
import com.imovel.app.presentation.viewmodel.PropertyListViewModel
import com.imovel.app.presentation.viewmodel.PropertySortType
import com.imovel.app.ui.theme.ImovelTheme

/**
 * Tela principal de listagem de imóveis
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropertyListScreen(
    navController: NavController,
    viewModel: PropertyListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    
    Scaffold(
        topBar = {
            PropertyListTopBar(
                onSearchClick = { },
                onFilterClick = { },
                onSortClick = { },
                onSyncClick = { viewModel.forceSync() }
            )
        },
        floatingActionButton = {
            PropertyListFAB(
                onClick = { 
                    navController.navigate("property_form/new") 
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            when (uiState) {
                PropertyListUiState.Initial -> {
                    InitialLoadingState()
                }
                PropertyListUiState.Loading -> {
                    PropertyListLoadingState()
                }
                is PropertyListUiState.Success -> {
                    PropertyListContent(
                        properties = uiState.properties,
                        onPropertyClick = { propertyId ->
                            navController.navigate("property_detail/$propertyId")
                        },
                        onFilterApplied = { criteria ->
                            viewModel.applyFilters(criteria)
                        },
                        onSortSelected = { sortType ->
                            viewModel.updateSortType(sortType)
                        }
                    )
                }
                is PropertyListUiState.Error -> {
                    PropertyListErrorState(
                        message = uiState.message,
                        onRetryClick = { viewModel.refresh() }
                    )
                }
                is PropertyListUiState.Empty -> {
                    PropertyListEmptyState(
                        message = uiState.message
                    )
                }
            }
        }
    }
}

/**
 * TopBar da lista de imóveis
 */
@Composable
private fun PropertyListTopBar(
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onSortClick: () -> Unit,
    onSyncClick: () -> Unit
) {
    TopAppBar(
        title = { 
            Text(
                text = "Imóveis",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            ) 
        },
        actions = {
            // Botão de busca
            IconButton(onClick = onSearchClick) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Buscar",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            
            // Botão de filtros
            IconButton(onClick = onFilterClick) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Filtrar",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            
            // Botão de ordenação
            IconButton(onClick = onSortClick) {
                Icon(
                    imageVector = Icons.Default.Sort,
                    contentDescription = "Ordenar",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            
            // Botão de sincronização
            IconButton(onClick = onSyncClick) {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = "Sincronizar",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    )
}

/**
 * FAB para adicionar novo imóvel
 */
@Composable
private fun PropertyListFAB(
    onClick: () -> Unit
) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primary
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Adicionar imóvel",
            tint = MaterialTheme.colorScheme.onPrimary
        )
    }
}

/**
 * Estado de carregamento inicial
 */
@Composable
private fun InitialLoadingState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * Estado de carregamento da lista
 */
@Composable
private fun PropertyListLoadingState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Text(
                text = "Carregando imóveis...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Conteúdo principal da lista
 */
@Composable
private fun PropertyListContent(
    properties: List<Property>,
    onPropertyClick: (String) -> Unit,
    onFilterApplied: (PropertyFilterCriteria) -> Unit,
    onSortSelected: (PropertySortType) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Filtros rápidos
        QuickFiltersSection(
            onFilterApplied = onFilterApplied
        )
        
        // Lista de imóveis
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            items(
                items = properties,
                key = { it.id }
            ) { property ->
                PropertyCard(
                    property = property,
                    onClick = { onPropertyClick(property.id) }
                )
            }
            
            // Espaçamento final
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

/**
 * Seção de filtros rápidos
 */
@Composable
private fun QuickFiltersSection(
    onFilterApplied: (PropertyFilterCriteria) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                onClick = { 
                    onFilterApplied(PropertyFilterCriteria(minPrice = 0.0, maxPrice = 500000.0))
                },
                label = { Text("Até R$ 500K") },
                selected = false,
                modifier = Modifier.height(32.dp)
            )
        }
        
        item {
            FilterChip(
                onClick = { 
                    onFilterApplied(PropertyFilterCriteria(minPrice = 500000.0, maxPrice = 1000000.0))
                },
                label = { Text("R$ 500K - 1M") },
                selected = false,
                modifier = Modifier.height(32.dp)
            )
        }
        
        item {
            FilterChip(
                onClick = { 
                    onFilterApplied(PropertyFilterCriteria(bedrooms = 3))
                },
                label = { Text("3+ quartos") },
                selected = false,
                modifier = Modifier.height(32.dp)
            )
        }
        
        item {
            FilterChip(
                onClick = { 
                    onFilterApplied(PropertyFilterCriteria(propertyType = PropertyType.CASA))
                },
                label = { Text("Casas") },
                selected = false,
                modifier = Modifier.height(32.dp)
            )
        }
        
        item {
            FilterChip(
                onClick = { 
                    onFilterApplied(PropertyFilterCriteria(propertyType = PropertyType.APARTAMENTO))
                },
                label = { Text("Apartamentos") },
                selected = false,
                modifier = Modifier.height(32.dp)
            )
        }
    }
}

/**
 * Card do imóvel
 */
@Composable
private fun PropertyCard(
    property: Property,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Imagem de capa
            PropertyCardImage(
                photos = property.fotos,
                title = property.titulo
            )
            
            // Informações do imóvel
            PropertyCardInfo(
                property = property
            )
        }
    }
}

/**
 * Imagem de capa do card
 */
@Composable
private fun PropertyCardImage(
    photos: List<PropertyPhoto>,
    title: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        if (photos.isNotEmpty()) {
            val coverPhoto = photos.firstOrNull { it.capa } ?: photos.first()
            
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(coverPhoto.caminhoArquivoLocal)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Placeholder quando não há fotos
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = "Sem foto",
                    modifier = Modifier.align(Alignment.Center),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        // Status do imóvel
        PropertyStatusChip(
            status = photos.firstOrNull()?.propertyId?.let { "DISPONIVEL" } ?: "DISPONIVEL",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        )
        
        // Indicador de favorito
        FavoriteIconButton(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        )
    }
}

/**
 * Chip de status do imóvel
 */
@Composable
private fun PropertyStatusChip(
    status: String,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, textColor) = when (status) {
        "DISPONIVEL" -> Pair(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
        "RESERVADO" -> Pair(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary)
        "VENDIDO" -> Pair(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
        else -> Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    
    AssistChip(
        onClick = { },
        label = {
            Text(
                text = when (status) {
                    "DISPONIVEL" -> "Disponível"
                    "RESERVADO" -> "Reservado"
                    "VENDIDO" -> "Vendido"
                    else -> status
                },
                style = MaterialTheme.typography.labelSmall,
                color = textColor
            )
        },
        leadingIcon = {
            Icon(
                imageVector = when (status) {
                    "DISPONIVEL" -> Icons.Default.CheckCircle
                    "RESERVADO" -> Icons.Default.Schedule
                    "VENDIDO" -> Icons.Default.Check
                    else -> Icons.Default.Circle
                },
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = textColor
            )
        },
        containerColor = backgroundColor,
        border = null,
        modifier = modifier
    )
}

/**
 * Botão de favorito
 */
@Composable
private fun FavoriteIconButton(
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false
) {
    IconButton(
        onClick = { /* Implementar toggle favorito */ },
        modifier = modifier
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = "Favorito",
            tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Informações do imóvel no card
 */
@Composable
private fun PropertyCardInfo(
    property: Property
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Título e tipo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = property.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            
            Text(
                text = when (property.tipo) {
                    PropertyType.APARTAMENTO -> "AP"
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
                    else -> property.tipo.name
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Preço
        Text(
            text = "R$ ${String.format("%.0f", property.preco)}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Localização
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "${property.bairro}, ${property.cidade}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Características
        PropertyCharacteristicsRow(
            bedrooms = property.quartos,
            bathrooms = property.banheiros,
            area = property.areaTotal,
            garage = property.vagasGaragem
        )
    }
}

/**
 * Linha de características
 */
@Composable
private fun PropertyCharacteristicsRow(
    bedrooms: Int,
    bathrooms: Int,
    area: Double,
    garage: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CharacteristicItem(
            icon = Icons.Default.Bed,
            text = "${bedrooms} ${if (bedrooms == 1) "quarto" else "quartos"}",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        CharacteristicItem(
            icon = Icons.Default.Bathroom,
            text = "${bathrooms} ${if (bathrooms == 1) "banheiro" else "banheiros"}",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        CharacteristicItem(
            icon = Icons.Default.Straighten,
            text = "${area.toInt()}m²",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        CharacteristicItem(
            icon = Icons.Default.DirectionsCar,
            text = "${garage} ${if (garage == 1) "vaga" else "vagas"}",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Item de característica
 */
@Composable
private fun CharacteristicItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = color
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
    }
}

/**
 * Estado de erro
 */
@Composable
private fun PropertyListErrorState(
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
                text = "Ops! Algo deu errado",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetryClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Tentar novamente")
            }
        }
    }
}

/**
 * Estado vazio
 */
@Composable
private fun PropertyListEmptyState(
    message: String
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
                imageVector = Icons.Default.Home,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Nenhum imóvel encontrado",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}