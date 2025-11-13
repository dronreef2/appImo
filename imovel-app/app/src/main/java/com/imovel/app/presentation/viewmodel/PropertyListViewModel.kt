package com.imovel.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imovel.app.domain.model.*
import com.imovel.app.domain.repository.PropertyRepository
import com.imovel.app.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * Estados da tela de lista de imóveis
 */
sealed class PropertyListUiState {
    object Initial : PropertyListUiState()
    object Loading : PropertyListUiState()
    data class Success(
        val properties: List<Property>,
        val searchQuery: String = "",
        val filterCriteria: PropertyFilterCriteria? = null
    ) : PropertyListUiState()
    data class Error(val message: String) : PropertyListUiState()
    data class Empty(val message: String = "Nenhum imóvel encontrado") : PropertyListUiState()
}

/**
 * Critérios de filtro para propriedades
 */
data class PropertyFilterCriteria(
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val bedrooms: Int? = null,
    val bathrooms: Int? = null,
    val propertyType: PropertyType? = null,
    val city: String? = null,
    val neighborhood: String? = null
)

/**
 * Tipos de ordenação disponíveis
 */
enum class PropertySortType {
    RECENT,        // Mais recentes
    PRICE_ASC,     // Menor preço
    PRICE_DESC,    // Maior preço
    AREA_ASC,      // Menor área
    AREA_DESC,     // Maior área
    POPULAR        // Mais populares (visualizações)
}

/**
 * ViewModel para tela de lista de imóveis
 */
@HiltViewModel
class PropertyListViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<PropertyListUiState>(PropertyListUiState.Initial)
    val uiState: StateFlow<PropertyListUiState> = _uiState.asStateFlow()
    
    // Filtros e busca
    private val _searchQuery = MutableStateFlow("")
    private val _filterCriteria = MutableStateFlow<PropertyFilterCriteria?>(null)
    private val _sortType = MutableStateFlow(PropertySortType.RECENT)
    
    // Propriedades cacheadas para otimização
    private var allProperties = emptyList<Property>()
    private var lastSyncTime = 0L
    
    init {
        setupDataFlow()
        loadInitialData()
    }
    
    /**
     * Configura o fluxo de dados observável
     */
    private fun setupDataFlow() {
        combine(
            _searchQuery,
            _filterCriteria,
            _sortType
        ) { query, filters, sortType ->
            processFilters(query, filters, sortType)
        }.debounce(300) // Debounce para evitar muitas consultas
        .distinctUntilChanged()
        .onEach { properties ->
            if (properties.isEmpty()) {
                _uiState.value = PropertyListUiState.Empty("Nenhum imóvel encontrado para os filtros aplicados")
            } else {
                _uiState.value = PropertyListUiState.Success(
                    properties = properties,
                    searchQuery = _searchQuery.value,
                    filterCriteria = _filterCriteria.value
                )
            }
        }
        .catch { error ->
            _uiState.value = PropertyListUiState.Error("Erro ao carregar imóveis: ${error.message}")
        }
        .launchIn(viewModelScope)
    }
    
    /**
     * Carrega dados iniciais
     */
    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.value = PropertyListUiState.Loading
            
            // Primeiro tenta carregar do cache local
            loadCachedProperties()
            
            // Depois sincroniza com cloud em background
            syncWithCloud()
        }
    }
    
    /**
     * Carrega propriedades do cache local
     */
    private fun loadCachedProperties() {
        viewModelScope.launch {
            try {
                propertyRepository.getCachedProperties().collect { properties ->
                    allProperties = properties
                    lastSyncTime = System.currentTimeMillis()
                }
            } catch (e: Exception) {
                // Erro silencioso - tentará carregar do cloud
            }
        }
    }
    
    /**
     * Sincroniza com cloud
     */
    private fun syncWithCloud() {
        viewModelScope.launch {
            try {
                val syncResult = propertyRepository.syncPropertiesFromCloud()
                when (syncResult) {
                    is Result.Success -> {
                        // Sync bem-sucedido
                    }
                    is Result.Error -> {
                        // Falha na sincronização - mantém dados locais
                        if (allProperties.isEmpty()) {
                            _uiState.value = PropertyListUiState.Error(
                                "Erro ao carregar imóveis. Verifique sua conexão com a internet."
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                // Erro silencioso se já tem dados locais
                if (allProperties.isEmpty()) {
                    _uiState.value = PropertyListUiState.Error(
                        "Erro ao conectar com servidor. Verifique sua internet."
                    )
                }
            }
        }
    }
    
    /**
     * Processa filtros e busca
     */
    private suspend fun processFilters(
        query: String,
        criteria: PropertyFilterCriteria?,
        sortType: PropertySortType
    ): List<Property> {
        var filteredProperties = allProperties
        
        // Aplicar busca por texto
        if (query.isNotBlank()) {
            filteredProperties = searchProperties(query)
        }
        
        // Aplicar filtros específicos
        if (criteria != null) {
            filteredProperties = filterProperties(filteredProperties, criteria)
        }
        
        // Aplicar ordenação
        return sortProperties(filteredProperties, sortType)
    }
    
    /**
     * Busca propriedades por texto
     */
    private fun searchProperties(query: String): List<Property> {
        val lowercaseQuery = query.lowercase()
        return allProperties.filter { property ->
            property.titulo.contains(lowercaseQuery, ignoreCase = true) ||
            property.descricao.contains(lowercaseQuery, ignoreCase = true) ||
            property.endereco.contains(lowercaseQuery, ignoreCase = true) ||
            property.bairro.contains(lowercaseQuery, ignoreCase = true) ||
            property.cidade.contains(lowercaseQuery, ignoreCase = true)
        }
    }
    
    /**
     * Filtra propriedades por critérios
     */
    private fun filterProperties(properties: List<Property>, criteria: PropertyFilterCriteria): List<Property> {
        return properties.filter { property ->
            // Preço
            (criteria.minPrice == null || property.preco >= criteria.minPrice) &&
            (criteria.maxPrice == null || property.preco <= criteria.maxPrice) &&
            
            // Quartos
            (criteria.bedrooms == null || property.quartos >= criteria.bedrooms) &&
            
            // Banheiros
            (criteria.bathrooms == null || property.banheiros >= criteria.bathrooms) &&
            
            // Tipo
            (criteria.propertyType == null || property.tipo == criteria.propertyType) &&
            
            // Cidade
            (criteria.city == null || property.cidade.equals(criteria.city, ignoreCase = true)) &&
            
            // Bairro
            (criteria.neighborhood == null || property.bairro.equals(criteria.neighborhood, ignoreCase = true))
        }
    }
    
    /**
     * Ordena propriedades
     */
    private fun sortProperties(properties: List<Property>, sortType: PropertySortType): List<Property> {
        return when (sortType) {
            PropertySortType.RECENT -> properties.sortedByDescending { it.dataAtualizacao }
            PropertySortType.PRICE_ASC -> properties.sortedBy { it.preco }
            PropertySortType.PRICE_DESC -> properties.sortedByDescending { it.preco }
            PropertySortType.AREA_ASC -> properties.sortedBy { it.areaTotal }
            PropertySortType.AREA_DESC -> properties.sortedByDescending { it.areaTotal }
            PropertySortType.POPULAR -> properties.sortedByDescending { it.visualizacoes }
        }
    }
    
    // ===== AÇÕES PÚBLICAS =====
    
    /**
     * Atualiza termo de busca
     */
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }
    
    /**
     * Aplica filtros
     */
    fun applyFilters(criteria: PropertyFilterCriteria) {
        _filterCriteria.value = criteria
    }
    
    /**
     * Remove todos os filtros
     */
    fun clearFilters() {
        _filterCriteria.value = null
        _searchQuery.value = ""
    }
    
    /**
     * Atualiza tipo de ordenação
     */
    fun updateSortType(sortType: PropertySortType) {
        _sortType.value = sortType
    }
    
    /**
     * Força sincronização manual
     */
    fun forceSync() {
        viewModelScope.launch {
            _uiState.value = PropertyListUiState.Loading
            syncWithCloud()
        }
    }
    
    /**
     * Recarrega dados
     */
    fun refresh() {
        loadInitialData()
    }
    
    /**
     * Obtém estatísticas para dashboard
     */
    fun getStatistics() {
        viewModelScope.launch {
            try {
                val statsResult = propertyRepository.getPropertyStatistics()
                when (statsResult) {
                    is Result.Success -> {
                        // Estatísticas obtidas com sucesso
                        // Pode ser usado para mostrar no dashboard
                    }
                    is Result.Error -> {
                        // Erro ao obter estatísticas
                    }
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Cria novo imóvel
     */
    fun createNewProperty(): String {
        return UUID.randomUUID().toString()
    }
    
    /**
     * Incrementa visualização do imóvel
     */
    fun incrementPropertyView(propertyId: String) {
        viewModelScope.launch {
            try {
                // Incrementa contador localmente e agenda sync
                propertyRepository.getCachedProperty(propertyId).collect { property ->
                    property?.let {
                        val updatedProperty = it.copy(
                            visualizacoes = it.visualizacoes + 1
                        )
                        propertyRepository.savePropertyToCache(updatedProperty)
                        
                        // Agenda sincronização com cloud
                        propertyRepository.updatePropertyInCloud(updatedProperty)
                    }
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Verifica se há filtros ativos
     */
    fun hasActiveFilters(): Boolean {
        return _filterCriteria.value != null || _searchQuery.value.isNotBlank()
    }
}