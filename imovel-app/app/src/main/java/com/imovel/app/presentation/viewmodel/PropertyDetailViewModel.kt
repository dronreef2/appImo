package com.imovel.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imovel.app.domain.model.*
import com.imovel.app.domain.repository.PropertyRepository
import com.imovel.app.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

/**
 * Estados da tela de detalhes do imóvel
 */
sealed class PropertyDetailUiState {
    object Initial : PropertyDetailUiState()
    object Loading : PropertyDetailUiState()
    data class Success(
        val property: Property,
        val photos: List<PropertyPhoto>,
        val isFavorite: Boolean = false
    ) : PropertyDetailUiState()
    data class Error(val message: String) : PropertyDetailUiState()
    object NotFound : PropertyDetailUiState()
    object Deleted : PropertyDetailUiState()
}

/**
 * Estados do editor de notas de visita
 */
sealed class VisitNotesUiState {
    object Hidden : VisitNotesUiState()
    data class Editing(val notes: String) : VisitNotesUiState()
    data class Saved(val notes: String) : VisitNotesUiState()
    data class Error(val message: String) : VisitNotesUiState()
}

/**
 * Estados do agendamento de visita
 */
sealed class VisitSchedulingUiState {
    object Hidden : VisitSchedulingUiState()
    object SelectingDate : VisitSchedulingUiState()
    object SelectingTime : VisitSchedulingUiState()
    data class Confirming(val date: Long, val time: String) : VisitSchedulingUiState()
    data class Scheduled(val appointment: AgendamentoVisita) : VisitSchedulingUiState()
    data class Error(val message: String) : VisitSchedulingUiState()
}

/**
 * ViewModel para tela de detalhes do imóvel
 */
@HiltViewModel
class PropertyDetailViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository
) : ViewModel() {
    
    private val _propertyId = MutableStateFlow("")
    private val _uiState = MutableStateFlow<PropertyDetailUiState>(PropertyDetailUiState.Initial)
    val uiState: StateFlow<PropertyDetailUiState> = _uiState.asStateFlow()
    
    private val _visitNotesState = MutableStateFlow<VisitNotesUiState>(VisitNotesUiState.Hidden)
    val visitNotesState: StateFlow<VisitNotesUiState> = _visitNotesState.asStateFlow()
    
    private val _schedulingState = MutableStateFlow<VisitSchedulingUiState>(VisitSchedulingUiState.Hidden)
    val schedulingState: StateFlow<VisitSchedulingUiState> = _schedulingState.asStateFlow()
    
    private var currentProperty: Property? = null
    private var currentPhotos: List<PropertyPhoto> = emptyList()
    
    /**
     * Carrega detalhes do imóvel
     */
    fun loadPropertyDetails(propertyId: String) {
        _propertyId.value = propertyId
        _uiState.value = PropertyDetailUiState.Loading
        
        viewModelScope.launch {
            try {
                // Incrementa visualização imediatamente para feedback visual
                incrementViewCount(propertyId)
                
                // Carrega dados do cache local primeiro
                loadFromCache(propertyId)
                
                // Depois sincroniza com cloud em background
                syncWithCloud(propertyId)
            } catch (e: Exception) {
                _uiState.value = PropertyDetailUiState.Error(
                    "Erro ao carregar detalhes do imóvel: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Carrega dados do cache local
     */
    private fun loadFromCache(propertyId: String) {
        viewModelScope.launch {
            try {
                propertyRepository.getCachedProperty(propertyId).collect { property ->
                    property?.let { prop ->
                        currentProperty = prop
                        
                        // Se já tem photos, carrega elas
                        if (prop.fotos.isNotEmpty()) {
                            loadPhotosFromProperty(prop)
                        } else {
                            // Carrega photos separadamente
                            loadPhotos(propertyId)
                        }
                        
                        // Verifica se é favorito
                        val isFavorite = checkIfFavorite(propertyId)
                        
                        _uiState.value = PropertyDetailUiState.Success(
                            property = prop,
                            photos = currentPhotos,
                            isFavorite = isFavorite
                        )
                    } ?: run {
                        _uiState.value = PropertyDetailUiState.NotFound
                    }
                }
            } catch (e: Exception) {
                _uiState.value = PropertyDetailUiState.Error(
                    "Erro ao carregar do cache: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Sincroniza com cloud
     */
    private fun syncWithCloud(propertyId: String) {
        viewModelScope.launch {
            try {
                val syncResult = propertyRepository.syncPropertyFromCloud(propertyId)
                when (syncResult) {
                    is Result.Success -> {
                        // Sync bem-sucedido - dados atualizados no cache
                    }
                    is Result.Error -> {
                        // Falha na sincronização - mantém dados locais
                    }
                }
            } catch (e: Exception) {
                // Erro silencioso se já tem dados locais
            }
        }
    }
    
    /**
     * Carrega fotos do imóvel
     */
    private fun loadPhotos(propertyId: String) {
        viewModelScope.launch {
            try {
                // Implementar carregamento de fotos do DAO
                // Esta é uma implementação simplificada
                currentPhotos = currentProperty?.fotos ?: emptyList()
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Carrega fotos do objeto Property
     */
    private fun loadPhotosFromProperty(property: Property) {
        currentPhotos = property.fotos.sortedBy { it.ordemExibicao }
    }
    
    /**
     * Incrementa contador de visualizações
     */
    private fun incrementViewCount(propertyId: String) {
        viewModelScope.launch {
            try {
                propertyRepository.getCachedProperty(propertyId).collect { property ->
                    property?.let {
                        val updatedProperty = it.copy(
                            visualizacoes = it.visualizacoes + 1
                        )
                        propertyRepository.savePropertyToCache(updatedProperty)
                    }
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Verifica se imóvel é favorito
     */
    private suspend fun checkIfFavorite(propertyId: String): Boolean {
        // Implementar verificação de favoritos
        // Esta é uma implementação simplificada
        return false
    }
    
    // ===== AÇÕES DO IMÓVEL =====
    
    /**
     * Alterna status de favorito
     */
    fun toggleFavorite() {
        viewModelScope.launch {
            try {
                currentProperty?.let { property ->
                    val isFavorite = !_uiState.value.let {
                        it is PropertyDetailUiState.Success && it.isFavorite
                    }
                    
                    // Implementar lógica de favorito
                    // saveFavoriteStatus(property.id, isFavorite)
                    
                    _uiState.value = (_uiState.value as? PropertyDetailUiState.Success)?.copy(
                        isFavorite = isFavorite
                    ) ?: _uiState.value
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Compartilha imóvel
     */
    fun shareProperty() {
        viewModelScope.launch {
            try {
                currentProperty?.let { property ->
                    val shareText = """
                        📍 ${property.titulo}
                        
                        💰 R$ ${String.format("%.2f", property.preco)}
                        
                        📍 ${property.endereco}, ${property.bairro}
                        ${property.cidade} - ${property.estado}
                        
                        📐 ${property.quartos} quartos • ${property.banheiros} banheiros
                        🏠 ${property.areaTotal}m² área total
                        
                        📱 App Imóvel - Sistema Imobiliário
                    """.trimIndent()
                    
                    // Implementar compartilhamento nativo
                    // ShareCompat.IntentBuilder.from(activity)
                    //     .setText(shareText)
                    //     .setType("text/plain")
                    //     .startChooser()
                    
                    // Por enquanto, apenas log
                    println("SHARE: $shareText")
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Abre localização no Google Maps
     */
    fun openInMaps() {
        viewModelScope.launch {
            try {
                currentProperty?.let { property ->
                    val coords = property.coordenadas
                    val mapsUrl = "https://maps.google.com/maps?q=${coords.lat},${coords.lng}"
                    
                    // Implementar abertura do Google Maps
                    // Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl))
                    
                    println("MAPS: $mapsUrl")
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Liga para proprietário
     */
    fun callOwner() {
        viewModelScope.launch {
            try {
                currentProperty?.let { property ->
                    val phone = property.telefoneProprietario
                    if (phone.isNotBlank()) {
                        // Implementar ligação nativa
                        // Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        
                        println("CALL: $phone")
                    }
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Envia WhatsApp para proprietário
     */
    fun sendWhatsApp() {
        viewModelScope.launch {
            try {
                currentProperty?.let { property ->
                    val phone = property.telefoneProprietario
                    if (phone.isNotBlank()) {
                        val message = """
                            Olá! Tenho interesse no imóvel:
                            
                            ${property.titulo}
                            ${property.endereco}, ${property.bairro}
                            ${property.cidade} - ${property.estado}
                            
                            💰 R$ ${String.format("%.2f", property.preco)}
                            
                            Poderia me fornecer mais informações?
                        """.trimIndent()
                        
                        // Implementar abertura do WhatsApp
                        val whatsappUrl = "https://wa.me/55$phone?text=${message}"
                        // Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))
                        
                        println("WHATSAPP: $whatsappUrl")
                    }
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    /**
     * Envia email para proprietário
     */
    fun sendEmail() {
        viewModelScope.launch {
            try {
                currentProperty?.let { property ->
                    val email = property.emailProprietario
                    if (email.isNotBlank()) {
                        val subject = "Interesse no imóvel: ${property.titulo}"
                        val body = """
                            Olá!
                            
                            Tenho interesse no imóvel:
                            
                            ${property.titulo}
                            ${property.endereco}, ${property.bairro}
                            ${property.cidade} - ${property.estado}
                            
                            💰 R$ ${String.format("%.2f", property.preco)}
                            
                            Gostaria de mais informações sobre este imóvel.
                            
                            Obrigado!
                        """.trimIndent()
                        
                        // Implementar envio de email
                        // Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                        //     .putExtra(Intent.EXTRA_SUBJECT, subject)
                        //     .putExtra(Intent.EXTRA_TEXT, body)
                        
                        println("EMAIL: $email - $subject")
                    }
                }
            } catch (e: Exception) {
                // Erro silencioso
            }
        }
    }
    
    // ===== NOTES DE VISITA =====
    
    /**
     * Mostra editor de notas
     */
    fun showVisitNotes() {
        val currentNotes = currentProperty?.notasVisita ?: ""
        _visitNotesState.value = VisitNotesUiState.Editing(currentNotes)
    }
    
    /**
     * Atualiza notas de visita
     */
    fun updateVisitNotes(notes: String) {
        _visitNotesState.value = VisitNotesUiState.Editing(notes)
    }
    
    /**
     * Salva notas de visita
     */
    fun saveVisitNotes() {
        viewModelScope.launch {
            try {
                val currentState = _visitNotesState.value
                if (currentState is VisitNotesUiState.Editing) {
                    val propertyId = _propertyId.value
                    val notes = currentState.notes
                    
                    // Salva no repository
                    // propertyRepository.saveVisitNotes(propertyId, notes)
                    
                    _visitNotesState.value = VisitNotesUiState.Saved(notes)
                    
                    // Atualiza property atual
                    currentProperty = currentProperty?.copy(
                        notasVisita = notes,
                        dataUltimaVisita = System.currentTimeMillis()
                    )
                    
                    // Atualiza UI
                    val uiState = _uiState.value
                    if (uiState is PropertyDetailUiState.Success) {
                        _uiState.value = uiState.copy(property = currentProperty!!)
                    }
                }
            } catch (e: Exception) {
                _visitNotesState.value = VisitNotesUiState.Error(
                    "Erro ao salvar notas: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Cancela edição de notas
     */
    fun cancelVisitNotes() {
        _visitNotesState.value = VisitNotesUiState.Hidden
    }
    
    // ===== AGENDAMENTO DE VISITA =====
    
    /**
     * Inicia agendamento de visita
     */
    fun startVisitScheduling() {
        _schedulingState.value = VisitSchedulingUiState.SelectingDate
    }
    
    /**
     * Seleciona data para visita
     */
    fun selectVisitDate(date: Long) {
        _schedulingState.value = VisitSchedulingUiState.SelectingTime
        // Implementar seleção de horário
    }
    
    /**
     * Seleciona horário para visita
     */
    fun selectVisitTime(time: String) {
        val currentDate = System.currentTimeMillis() // Implementar captura da data selecionada
        _schedulingState.value = VisitSchedulingUiState.Confirming(currentDate, time)
    }
    
    /**
     * Confirma agendamento
     */
    fun confirmVisitScheduling() {
        viewModelScope.launch {
            try {
                val currentState = _schedulingState.value
                if (currentState is VisitSchedulingUiState.Confirming) {
                    val appointment = AgendamentoVisita(
                        id = UUID.randomUUID().toString(),
                        propertyId = _propertyId.value,
                        data = currentState.date,
                        horario = currentState.time,
                        tipo = TipoAgendamento.VISITA,
                        status = StatusAgendamento.CONFIRMADO,
                        observacoes = "",
                        dataCriacao = System.currentTimeMillis()
                    )
                    
                    // Salva agendamento
                    // propertyRepository.scheduleVisit(appointment)
                    
                    _schedulingState.value = VisitSchedulingUiState.Scheduled(appointment)
                }
            } catch (e: Exception) {
                _schedulingState.value = VisitSchedulingUiState.Error(
                    "Erro ao agendar visita: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Cancela agendamento
     */
    fun cancelScheduling() {
        _schedulingState.value = VisitSchedulingUiState.Hidden
    }
    
    // ===== NAVEGAÇÃO =====
    
    /**
     * Navega para tela de edição
     */
    fun navigateToEdit() {
        // Implementar navegação para PropertyFormScreen
    }
    
    /**
     * Navega para galeria de fotos
     */
    fun navigateToPhotoGallery(startPosition: Int = 0) {
        // Implementar navegação para PhotoGalleryScreen
        println("NAVIGATE: Photo gallery from position $startPosition")
    }
    
    /**
     * Volta para lista
     */
    fun navigateBack() {
        // Implementar navegação de volta
    }
}