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
 * Estados do formulário de imóveis
 */
sealed class PropertyFormUiState {
    object Initial : PropertyFormUiState()
    object Loading : PropertyFormUiState()
    data class Editing(val property: Property) : PropertyFormUiState()
    data class Saving(val progress: Int) : PropertyFormUiState()
    data class Success(val propertyId: String) : PropertyFormUiState()
    data class Error(val message: String) : PropertyFormUiState()
    object ValidationError : PropertyFormUiState()
}

/**
 * Estados do seletor de localização
 */
sealed class LocationSelectionUiState {
    object Hidden : LocationSelectionUiState()
    object LoadingMap : LocationSelectionUiState()
    data class MapReady(val coordinates: Coordenadas) : LocationSelectionUiState()
    data class LocationSelected(val coordinates: Coordenadas, val address: String) : LocationSelectionUiState()
    data class Error(val message: String) : LocationSelectionUiState()
}

/**
 * Estados do upload de fotos
 */
sealed class PhotoUploadUiState {
    object Idle : PhotoUploadUiState()
    object Selecting : PhotoUploadUiState()
    data class Uploading(val progress: Int, val fileName: String) : PhotoUploadUiState()
    data class Uploaded(val photos: List<PropertyPhoto>) : PhotoUploadUiState()
    data class Error(val message: String) : PhotoUploadUiState()
}

/**
 * Dados do formulário
 */
data class PropertyFormData(
    // Identificação
    val titulo: String = "",
    val descricao: String = "",
    
    // Localização
    val endereco: String = "",
    val bairro: String = "",
    val cidade: String = "",
    val estado: String = "",
    val cep: String = "",
    val coordenadas: Coordenadas = Coordenadas(0.0, 0.0),
    
    // Dimensões
    val areaTotal: String = "",
    val areaConstruida: String = "",
    val quartos: String = "",
    val banheiros: String = "",
    val suites: String = "",
    val vagasGaragem: String = "",
    
    // Preço
    val preco: String = "",
    val taxaCondominio: String = "",
    val iptu: String = "",
    
    // Características
    val caracteristicas: List<String> = emptyList(),
    val comodidades: List<String> = emptyList(),
    val mobiliado: Boolean = false,
    val petFriendly: Boolean = false,
    val permiteFumantes: Boolean = false,
    
    // Proprietário
    val proprietario: String = "",
    val telefoneProprietario: String = "",
    val emailProprietario: String = "",
    
    // Fotos
    val fotos: List<PropertyPhoto> = emptyList()
) {
    /**
     * Valida se os dados do formulário estão válidos
     */
    fun isValid(): List<String> {
        val errors = mutableListOf<String>()
        
        // Campos obrigatórios
        if (titulo.isBlank()) errors.add("Título é obrigatório")
        if (descricao.isBlank()) errors.add("Descrição é obrigatória")
        if (endereco.isBlank()) errors.add("Endereço é obrigatório")
        if (bairro.isBlank()) errors.add("Bairro é obrigatório")
        if (cidade.isBlank()) errors.add("Cidade é obrigatória")
        if (estado.isBlank()) errors.add("Estado é obrigatório")
        if (cep.isBlank()) errors.add("CEP é obrigatório")
        if (proprietario.isBlank()) errors.add("Nome do proprietário é obrigatório")
        if (telefoneProprietario.isBlank()) errors.add("Telefone do proprietário é obrigatório")
        
        // Valores numéricos
        if (preco.isNotBlank()) {
            try {
                preco.toDouble()
            } catch (e: Exception) {
                errors.add("Preço deve ser um número válido")
            }
        }
        
        if (areaTotal.isNotBlank()) {
            try {
                areaTotal.toDouble()
            } catch (e: Exception) {
                errors.add("Área total deve ser um número válido")
            }
        }
        
        if (quartos.isNotBlank()) {
            try {
                quartos.toInt()
            } catch (e: Exception) {
                errors.add("Número de quartos deve ser um número inteiro")
            }
        }
        
        if (banheiros.isNotBlank()) {
            try {
                banheiros.toInt()
            } catch (e: Exception) {
                errors.add("Número de banheiros deve ser um número inteiro")
            }
        }
        
        // Email do proprietário
        if (emailProprietario.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(emailProprietario).matches()) {
            errors.add("Email do proprietário não é válido")
        }
        
        // Coordenadas
        if (coordenadas.lat == 0.0 && coordenadas.lng == 0.0) {
            errors.add("Localização é obrigatória")
        }
        
        return errors
    }
    
    /**
     * Converte para objeto Property
     */
    fun toProperty(propertyId: String = UUID.randomUUID().toString(), tipo: PropertyType): Property {
        return Property(
            id = propertyId,
            titulo = titulo,
            descricao = descricao,
            tipo = tipo,
            status = PropertyStatus.DISPONIVEL,
            endereco = endereco,
            bairro = bairro,
            cidade = cidade,
            estado = estado,
            cep = cep,
            coordenadas = coordenadas,
            areaTotal = areaTotal.toDoubleOrNull() ?: 0.0,
            areaConstruida = areaConstruida.toDoubleOrNull() ?: 0.0,
            quartos = quartos.toIntOrNull() ?: 0,
            banheiros = banheiros.toIntOrNull() ?: 0,
            suites = suites.toIntOrNull() ?: 0,
            vagasGaragem = vagasGaragem.toIntOrNull() ?: 0,
            preco = preco.toDoubleOrNull() ?: 0.0,
            taxaCondominio = taxaCondominio.toDoubleOrNull() ?: 0.0,
            iptu = iptu.toDoubleOrNull() ?: 0.0,
            caracteristicas = caracteristicas,
            comodidades = comodidades,
            mobiliado = mobiliado,
            petFriendly = petFriendly,
            permiteFumantes = permiteFumantes,
            proprietario = proprietario,
            telefoneProprietario = telefoneProprietario,
            emailProprietario = emailProprietario,
            fotos = fotos,
            criadoPor = "", // Será preenchido pelo repository
            atualizadoPor = "", // Será preenchido pelo repository
            dataCriacao = System.currentTimeMillis(),
            dataAtualizacao = System.currentTimeMillis()
        )
    }
}

/**
 * ViewModel para formulário de imóveis
 */
@HiltViewModel
class PropertyFormViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository
) : ViewModel() {
    
    private val _propertyId = MutableStateFlow("")
    private val _isEditing = MutableStateFlow(false)
    private val _selectedType = MutableStateFlow(PropertyType.APARTAMENTO)
    
    private val _uiState = MutableStateFlow<PropertyFormUiState>(PropertyFormUiState.Initial)
    val uiState: StateFlow<PropertyFormUiState> = _uiState.asStateFlow()
    
    private val _locationState = MutableStateFlow<LocationSelectionUiState>(LocationSelectionUiState.Hidden)
    val locationState: StateFlow<LocationSelectionUiState> = _locationState.asStateFlow()
    
    private val _photoState = MutableStateFlow<PhotoUploadUiState>(PhotoUploadUiState.Idle)
    val photoState: StateFlow<PhotoUploadUiState> = _photoState.asStateFlow()
    
    private val _formData = MutableStateFlow(PropertyFormData())
    val formData: StateFlow<PropertyFormData> = _formData.asStateFlow()
    
    /**
     * Carrega imóvel para edição
     */
    fun loadPropertyForEdit(propertyId: String) {
        _propertyId.value = propertyId
        _isEditing.value = true
        _uiState.value = PropertyFormUiState.Loading
        
        viewModelScope.launch {
            try {
                propertyRepository.getCachedProperty(propertyId).collect { property ->
                    property?.let { prop ->
                        val formData = PropertyFormData(
                            titulo = prop.titulo,
                            descricao = prop.descricao,
                            endereco = prop.endereco,
                            bairro = prop.bairro,
                            cidade = prop.cidade,
                            estado = prop.estado,
                            cep = prop.cep,
                            coordenadas = prop.coordenadas,
                            areaTotal = prop.areaTotal.toString(),
                            areaConstruida = prop.areaConstruida.toString(),
                            quartos = prop.quartos.toString(),
                            banheiros = prop.banheiros.toString(),
                            suites = prop.suites.toString(),
                            vagasGaragem = prop.vagasGaragem.toString(),
                            preco = prop.preco.toString(),
                            taxaCondominio = prop.taxaCondominio.toString(),
                            iptu = prop.iptu.toString(),
                            caracteristicas = prop.caracteristicas,
                            comodidades = prop.comodidades,
                            mobiliado = prop.mobiliado,
                            petFriendly = prop.petFriendly,
                            permiteFumantes = prop.permiteFumantes,
                            proprietario = prop.proprietario,
                            telefoneProprietario = prop.telefoneProprietario,
                            emailProprietario = prop.emailProprietario,
                            fotos = prop.fotos
                        )
                        
                        _selectedType.value = prop.tipo
                        _formData.value = formData
                        _uiState.value = PropertyFormUiState.Editing(prop)
                    } ?: run {
                        _uiState.value = PropertyFormUiState.Error("Imóvel não encontrado")
                    }
                }
            } catch (e: Exception) {
                _uiState.value = PropertyFormUiState.Error(
                    "Erro ao carregar imóvel: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Inicia novo imóvel
     */
    fun startNewProperty() {
        _isEditing.value = false
        _propertyId.value = ""
        _uiState.value = PropertyFormUiState.Initial
        _formData.value = PropertyFormData()
    }
    
    // ===== ATUALIZAÇÃO DE DADOS DO FORMULÁRIO =====
    
    fun updateTitulo(titulo: String) {
        _formData.value = _formData.value.copy(titulo = titulo)
    }
    
    fun updateDescricao(descricao: String) {
        _formData.value = _formData.value.copy(descricao = descricao)
    }
    
    fun updateEndereco(endereco: String) {
        _formData.value = _formData.value.copy(endereco = endereco)
    }
    
    fun updateBairro(bairro: String) {
        _formData.value = _formData.value.copy(bairro = bairro)
    }
    
    fun updateCidade(cidade: String) {
        _formData.value = _formData.value.copy(cidade = cidade)
    }
    
    fun updateEstado(estado: String) {
        _formData.value = _formData.value.copy(estado = estado)
    }
    
    fun updateCep(cep: String) {
        _formData.value = _formData.value.copy(cep = cep)
    }
    
    fun updateAreaTotal(area: String) {
        _formData.value = _formData.value.copy(areaTotal = area)
    }
    
    fun updateAreaConstruida(area: String) {
        _formData.value = _formData.value.copy(areaConstruida = area)
    }
    
    fun updateQuartos(quartos: String) {
        _formData.value = _formData.value.copy(quartos = quartos)
    }
    
    fun updateBanheiros(banheiros: String) {
        _formData.value = _formData.value.copy(banheiros = banheiros)
    }
    
    fun updateSuites(suites: String) {
        _formData.value = _formData.value.copy(suites = suites)
    }
    
    fun updateVagasGaragem(vagas: String) {
        _formData.value = _formData.value.copy(vagasGaragem = vagas)
    }
    
    fun updatePreco(preco: String) {
        _formData.value = _formData.value.copy(preco = preco)
    }
    
    fun updateTaxaCondominio(taxa: String) {
        _formData.value = _formData.value.copy(taxaCondominio = taxa)
    }
    
    fun updateIptu(iptu: String) {
        _formData.value = _formData.value.copy(iptu = iptu)
    }
    
    fun updateProprietario(nome: String) {
        _formData.value = _formData.value.copy(proprietario = nome)
    }
    
    fun updateTelefoneProprietario(telefone: String) {
        _formData.value = _formData.value.copy(telefoneProprietario = telefone)
    }
    
    fun updateEmailProprietario(email: String) {
        _formData.value = _formData.value.copy(emailProprietario = email)
    }
    
    fun updateTipo(tipo: PropertyType) {
        _selectedType.value = tipo
    }
    
    fun updateCaracteristicas(caracteristicas: List<String>) {
        _formData.value = _formData.value.copy(caracteristicas = caracteristicas)
    }
    
    fun updateComodidades(comodidades: List<String>) {
        _formData.value = _formData.value.copy(comodidades = comodidades)
    }
    
    fun updateMobiliado(mobiliado: Boolean) {
        _formData.value = _formData.value.copy(mobiliado = mobiliado)
    }
    
    fun updatePetFriendly(petFriendly: Boolean) {
        _formData.value = _formData.value.copy(petFriendly = petFriendly)
    }
    
    fun updatePermiteFumantes(permiteFumantes: Boolean) {
        _formData.value = _formData.value.copy(permiteFumantes = permiteFumantes)
    }
    
    // ===== SELEÇÃO DE LOCALIZAÇÃO =====
    
    /**
     * Abre seletor de localização
     */
    fun showLocationSelector() {
        _locationState.value = LocationSelectionUiState.LoadingMap
        _locationState.value = LocationSelectionUiState.MapReady(
            _formData.value.coordenadas
        )
    }
    
    /**
     * Localização selecionada no mapa
     */
    fun onLocationSelected(coordinates: Coordenadas, address: String) {
        _locationState.value = LocationSelectionUiState.LocationSelected(coordinates, address)
        
        // Atualiza endereço se ainda não foi preenchido
        val currentData = _formData.value
        if (currentData.endereco.isBlank()) {
            _formData.value = currentData.copy(
                endereco = address,
                coordenadas = coordinates
            )
        } else {
            _formData.value = currentData.copy(coordenadas = coordinates)
        }
    }
    
    /**
     * Esconde seletor de localização
     */
    fun hideLocationSelector() {
        _locationState.value = LocationSelectionUiState.Hidden
    }
    
    /**
     * Busca endereço por CEP
     */
    fun searchAddressByCep(cep: String) {
        if (cep.length == 8) {
            viewModelScope.launch {
                try {
                    // Implementar busca de CEP via API
                    // ViaCEP API ou similar
                    val address = searchCepApi(cep)
                    address?.let { addr ->
                        _formData.value = _formData.value.copy(
                            endereco = addr.endereco,
                            bairro = addr.bairro,
                            cidade = addr.cidade,
                            estado = addr.estado,
                            cep = cep
                        )
                    }
                } catch (e: Exception) {
                    _locationState.value = LocationSelectionUiState.Error(
                        "Erro ao buscar endereço por CEP"
                    )
                }
            }
        }
    }
    
    // ===== UPLOAD DE FOTOS =====
    
    /**
     * Abre seletor de fotos
     */
    fun selectPhotos() {
        _photoState.value = PhotoUploadUiState.Selecting
    }
    
    /**
     * Foto selecionada para upload
     */
    fun onPhotoSelected(photoPath: String) {
        uploadSinglePhoto(photoPath)
    }
    
    /**
     * Múltiplas fotos selecionadas
     */
    fun onPhotosSelected(photoPaths: List<String>) {
        uploadMultiplePhotos(photoPaths)
    }
    
    /**
     * Remove foto
     */
    fun removePhoto(photoId: String) {
        val currentPhotos = _formData.value.fotos
        val updatedPhotos = currentPhotos.filter { it.id != photoId }
        _formData.value = _formData.value.copy(fotos = updatedPhotos)
    }
    
    /**
     * Define foto como capa
     */
    fun setAsCoverPhoto(photoId: String) {
        val currentPhotos = _formData.value.fotos.map { photo ->
            photo.copy(capa = photo.id == photoId)
        }
        _formData.value = _formData.value.copy(fotos = currentPhotos)
    }
    
    /**
     * Reorganiza ordem das fotos
     */
    fun reorderPhotos(fromPosition: Int, toPosition: Int) {
        val currentPhotos = _formData.value.fotos.toMutableList()
        val photo = currentPhotos.removeAt(fromPosition)
        currentPhotos.add(toPosition, photo)
        
        // Atualiza ordem de exibição
        val reorderedPhotos = currentPhotos.mapIndexed { index, photo ->
            photo.copy(ordemExibicao = index)
        }
        
        _formData.value = _formData.value.copy(fotos = reorderedPhotos)
    }
    
    /**
     * Upload de foto individual
     */
    private fun uploadSinglePhoto(photoPath: String) {
        viewModelScope.launch {
            try {
                _photoState.value = PhotoUploadUiState.Uploading(0, "processando...")
                
                val photoId = UUID.randomUUID().toString()
                val photo = PropertyPhoto(
                    id = photoId,
                    propertyId = _propertyId.value,
                    nomeArquivo = photoPath.substringAfterLast("/"),
                    caminhoArquivoLocal = photoPath,
                    tamanhoArquivo = 0, // Implementar
                    tipoMime = "image/jpeg",
                    largura = 0, // Implementar
                    altura = 0, // Implementar
                    qualidade = 80,
                    ordemExibicao = _formData.value.fotos.size,
                    capa = _formData.value.fotos.isEmpty(),
                    dataCriacao = System.currentTimeMillis(),
                    dataAtualizacao = System.currentTimeMillis()
                )
                
                // Simula upload
                kotlinx.coroutines.delay(1000)
                
                _photoState.value = PhotoUploadUiState.Uploaded(
                    listOf(photo)
                )
                
                val currentPhotos = _formData.value.fotos + photo
                _formData.value = _formData.value.copy(fotos = currentPhotos)
                
            } catch (e: Exception) {
                _photoState.value = PhotoUploadUiState.Error(
                    "Erro ao fazer upload da foto: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Upload de múltiplas fotos
     */
    private fun uploadMultiplePhotos(photoPaths: List<String>) {
        viewModelScope.launch {
            try {
                val uploadedPhotos = mutableListOf<PropertyPhoto>()
                
                photoPaths.forEachIndexed { index, path ->
                    val progress = ((index + 1) * 100) / photoPaths.size
                    _photoState.value = PhotoUploadUiState.Uploading(
                        progress,
                        "Enviando foto ${index + 1} de ${photoPaths.size}"
                    )
                    
                    val photoId = UUID.randomUUID().toString()
                    val photo = PropertyPhoto(
                        id = photoId,
                        propertyId = _propertyId.value,
                        nomeArquivo = path.substringAfterLast("/"),
                        caminhoArquivoLocal = path,
                        tamanhoArquivo = 0,
                        tipoMime = "image/jpeg",
                        largura = 0,
                        altura = 0,
                        qualidade = 80,
                        ordemExibicao = _formData.value.fotos.size + index,
                        capa = _formData.value.fotos.isEmpty() && index == 0,
                        dataCriacao = System.currentTimeMillis(),
                        dataAtualizacao = System.currentTimeMillis()
                    )
                    
                    uploadedPhotos.add(photo)
                    kotlinx.coroutines.delay(500) // Simula tempo de upload
                }
                
                _photoState.value = PhotoUploadUiState.Uploaded(uploadedPhotos)
                
                val currentPhotos = _formData.value.fotos + uploadedPhotos
                _formData.value = _formData.value.copy(fotos = currentPhotos)
                
            } catch (e: Exception) {
                _photoState.value = PhotoUploadUiState.Error(
                    "Erro ao fazer upload das fotos: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Limpa estado de upload
     */
    fun clearPhotoState() {
        _photoState.value = PhotoUploadUiState.Idle
    }
    
    // ===== SALVAR IMÓVEL =====
    
    /**
     * Salva imóvel
     */
    fun saveProperty() {
        val validationErrors = _formData.value.isValid()
        if (validationErrors.isNotEmpty()) {
            _uiState.value = PropertyFormUiState.ValidationError
            return
        }
        
        _uiState.value = PropertyFormUiState.Saving(0)
        
        viewModelScope.launch {
            try {
                val propertyId = if (_isEditing.value) {
                    _propertyId.value
                } else {
                    UUID.randomUUID().toString()
                }
                
                val property = _formData.value.toProperty(propertyId, _selectedType.value)
                
                // Atualiza progresso
                _uiState.value = PropertyFormUiState.Saving(50)
                
                val saveResult = if (_isEditing.value) {
                    propertyRepository.updatePropertyInCloud(property)
                } else {
                    val result = propertyRepository.createPropertyInCloud(property)
                    when (result) {
                        is Result.Success -> Result.Success(Unit)
                        is Result.Error -> Result.Error(result.exception)
                    }
                }
                
                when (saveResult) {
                    is Result.Success -> {
                        _uiState.value = PropertyFormUiState.Success(propertyId)
                    }
                    is Result.Error -> {
                        _uiState.value = PropertyFormUiState.Error(
                            "Erro ao salvar imóvel: ${saveResult.exception.message}"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = PropertyFormUiState.Error(
                    "Erro inesperado ao salvar imóvel: ${e.message}"
                )
            }
        }
    }
    
    /**
     * Cancela edição
     */
    fun cancel() {
        _uiState.value = PropertyFormUiState.Initial
    }
    
    // ===== MÉTODOS AUXILIARES =====
    
    /**
     * Busca CEP via API (implementação mock)
     */
    private suspend fun searchCepApi(cep: String): CepAddress? {
        // Implementar chamada real para API de CEP
        kotlinx.coroutines.delay(500) // Simula delay de rede
        return null
    }
    
    /**
     * Dados de endereço retornado por API de CEP
     */
    data class CepAddress(
        val cep: String,
        val endereco: String,
        val bairro: String,
        val cidade: String,
        val estado: String
    )
}