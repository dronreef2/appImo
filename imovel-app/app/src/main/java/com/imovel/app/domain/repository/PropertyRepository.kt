package com.imovel.app.domain.repository

import com.imovel.app.data.local.entity.PropertyEntity
import com.imovel.app.data.local.entity.PropertyPhotoEntity
import com.imovel.app.domain.model.Property
import com.imovel.app.domain.model.PropertyPhoto
import com.imovel.app.utils.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface para operações de imóveis
 * Combina persistência local (Room) com sincronização cloud (Firestore)
 */
interface PropertyRepository {
    
    // ===== OPERAÇÕES LOCAIS (ROOM) =====
    
    /**
     * Obtém lista de imóveis do cache local com paginação
     */
    suspend fun getCachedProperties(limit: Int = 50, offset: Int = 0): Flow<List<Property>>
    
    /**
     * Obtém imóvel específico do cache local
     */
    suspend fun getCachedProperty(id: String): Flow<Property?>
    
    /**
     * Busca imóveis por termo de pesquisa
     */
    suspend fun searchProperties(query: String): Flow<List<Property>>
    
    /**
     * Filtra imóveis por critérios específicos
     */
    suspend fun filterProperties(
        minPrice: Double? = null,
        maxPrice: Double? = null,
        bedrooms: Int? = null,
        bathrooms: Int? = null,
        propertyType: String? = null,
        city: String? = null,
        neighborhood: String? = null
    ): Flow<List<Property>>
    
    /**
     * Salva imóveis no cache local para modo offline
     */
    suspend fun savePropertiesToCache(properties: List<Property>)
    
    /**
     * Salva imóvel específico no cache local
     */
    suspend fun savePropertyToCache(property: Property)
    
    /**
     * Remove imóvel do cache local
     */
    suspend fun removePropertyFromCache(propertyId: String)
    
    // ===== OPERAÇÕES CLOUD (FIRESTORE) =====
    
    /**
     * Sincroniza todos os imóveis do cloud para local
     */
    suspend fun syncPropertiesFromCloud(): Result<List<Property>>
    
    /**
     * Sincroniza imóveis específicos do cloud para local
     */
    suspend fun syncPropertyFromCloud(propertyId: String): Result<Property>
    
    /**
     * Cria novo imóvel no cloud
     */
    suspend fun createPropertyInCloud(property: Property): Result<String>
    
    /**
     * Atualiza imóvel existente no cloud
     */
    suspend fun updatePropertyInCloud(property: Property): Result<Unit>
    
    /**
     * Remove imóvel do cloud
     */
    suspend fun deletePropertyFromCloud(propertyId: String): Result<Unit>
    
    /**
     * Verifica status de sincronização do imóvel
     */
    suspend fun getSyncStatus(propertyId: String): Result<Boolean>
    
    // ===== OPERAÇÕES DE FOTOS =====
    
    /**
     * Upload foto do imóvel para Firebase Storage
     */
    suspend fun uploadPhoto(propertyId: String, photo: PropertyPhoto): Result<String>
    
    /**
     * Remove foto do Firebase Storage
     */
    suspend fun deletePhoto(storageUrl: String): Result<Unit>
    
    /**
     * Comprime foto para otimização de armazenamento
     */
    suspend fun compressPhoto(originalPath: String, quality: Int = 80): Result<ByteArray>
    
    /**
     * Gera thumbnails para galeria rápida
     */
    suspend fun generateThumbnail(originalPath: String, size: Int = 300): Result<ByteArray>
    
    // ===== SINCRONIZAÇÃO =====
    
    /**
     * Configura sincronização automática em background
     */
    suspend fun setupAutoSync(): Result<Unit>
    
    /**
     * Força sincronização imediata de todos os dados
     */
    suspend fun forceFullSync(): Result<Unit>
    
    /**
     * Resolve conflitos entre local e cloud
     */
    suspend fun resolveSyncConflicts(): Result<Unit>
    
    // ===== ESTATÍSTICAS =====
    
    /**
     * Obtém estatísticas dos imóveis para dashboard
     */
    suspend fun getPropertyStatistics(): Result<PropertyStatistics>
    
    /**
     * Conta imóveis por status
     */
    suspend fun getPropertiesCountByStatus(): Result<Map<String, Int>>
}

/**
 * Classe de estatísticas de imóveis para dashboard
 */
data class PropertyStatistics(
    val total: Int = 0,
    val disponiveis: Int = 0,
    val reservados: Int = 0,
    val vendidos: Int = 0,
    val promedioPreco: Double = 0.0,
    val mediaDiasVendas: Int = 0
)