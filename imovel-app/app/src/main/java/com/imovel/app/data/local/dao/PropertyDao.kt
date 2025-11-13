package com.imovel.app.data.local.dao

import androidx.room.*
import androidx.sqlite.db.SupportSQLiteQuery
import com.imovel.app.data.local.entity.PropertyEntity
import com.imovel.app.data.local.entity.SyncStatus
import com.imovel.app.data.local.entity.PropertyPhotoEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO para operações de imóveis no Room Database
 */
@Dao
interface PropertyDao {
    
    // ===== CONSULTAS BÁSICAS =====
    
    /**
     * Lista todos os imóveis ativos
     */
    @Query("SELECT * FROM properties WHERE is_active = 1 ORDER BY updated_at DESC LIMIT :limit OFFSET :offset")
    fun getAllActiveProperties(limit: Int = 50, offset: Int = 0): Flow<List<PropertyEntity>>
    
    /**
     * Obtém imóvel por ID
     */
    @Query("SELECT * FROM properties WHERE id = :propertyId AND is_active = 1")
    fun getPropertyById(propertyId: String): Flow<PropertyEntity?>
    
    /**
     * Verifica se imóvel existe
     */
    @Query("SELECT EXISTS(SELECT 1 FROM properties WHERE id = :propertyId)")
    suspend fun propertyExists(propertyId: String): Boolean
    
    // ===== BUSCA E FILTROS =====
    
    /**
     * Busca imóveis por termo de pesquisa
     */
    @Query("""
        SELECT * FROM properties 
        WHERE is_active = 1 
        AND (titulo LIKE '%' || :query || '%' 
             OR descricao LIKE '%' || :query || '%' 
             OR endereco LIKE '%' || :query || '%' 
             OR cidade LIKE '%' || :query || '%' 
             OR bairro LIKE '%' || :query || '%')
        ORDER BY updated_at DESC
        LIMIT :limit
    """)
    fun searchProperties(query: String, limit: Int = 50): Flow<List<PropertyEntity>>
    
    /**
     * Filtra imóveis por critérios
     */
    @Query("""
        SELECT * FROM properties 
        WHERE is_active = 1
        AND (:minPrice IS NULL OR preco >= :minPrice)
        AND (:maxPrice IS NULL OR preco <= :maxPrice)
        AND (:bedrooms IS NULL OR quartos >= :bedrooms)
        AND (:bathrooms IS NULL OR banheiros >= :bathrooms)
        AND (:propertyType IS NULL OR tipo = :propertyType)
        AND (:city IS NULL OR cidade = :city)
        AND (:neighborhood IS NULL OR bairro = :neighborhood)
        ORDER BY updated_at DESC
        LIMIT :limit
    """)
    fun filterProperties(
        minPrice: Double? = null,
        maxPrice: Double? = null,
        bedrooms: Int? = null,
        bathrooms: Int? = null,
        propertyType: String? = null,
        city: String? = null,
        neighborhood: String? = null,
        limit: Int = 50
    ): Flow<List<PropertyEntity>>
    
    /**
     * Filtro avançado com query personalizada
     */
    @RawQuery
    fun searchWithRawQuery(query: SupportSQLiteQuery): Flow<List<PropertyEntity>>
    
    // ===== ESTATÍSTICAS =====
    
    /**
     * Conta total de imóveis por status
     */
    @Query("""
        SELECT 
            COUNT(*) as total,
            COUNT(CASE WHEN status = 'DISPONIVEL' THEN 1 END) as disponiveis,
            COUNT(CASE WHEN status = 'RESERVADO' THEN 1 END) as reservados,
            COUNT(CASE WHEN status = 'VENDIDO' THEN 1 END) as vendidos
        FROM properties 
        WHERE is_active = 1
    """)
    suspend fun getPropertiesCountByStatus(): PropertyCountStats
    
    /**
     * Calcula preço médio por tipo de imóvel
     */
    @Query("""
        SELECT 
            tipo,
            AVG(preco) as precoMedio,
            COUNT(*) as quantidade
        FROM properties 
        WHERE is_active = 1
        GROUP BY tipo
        ORDER BY quantidade DESC
    """)
    suspend fun getAveragePriceByType(): List<PropertyPriceStats>
    
    /**
     * Imóveis mais visitados (por visualizações)
     */
    @Query("""
        SELECT * FROM properties 
        WHERE is_active = 1
        ORDER BY visualizacoes DESC
        LIMIT 10
    """)
    suspend fun getMostViewedProperties(): List<PropertyEntity>
    
    // ===== MODO OFFLINE =====
    
    /**
     * Imóveis para sincronização (com mudanças locais)
     */
    @Query("""
        SELECT * FROM properties 
        WHERE is_active = 1 
        AND (sync_status != 'SYNCED' OR sincronizadoEm < :syncThreshold)
        ORDER BY updated_at DESC
    """)
    fun getPropertiesForSync(syncThreshold: Long): Flow<List<PropertyEntity>>
    
    /**
     * Imóveis apenas offline
     */
    @Query("""
        SELECT * FROM properties 
        WHERE is_active = 1 AND apenas_offline = 1
        ORDER BY updated_at DESC
    """)
    fun getOfflineOnlyProperties(): Flow<List<PropertyEntity>>
    
    /**
     * Imóveis com conflitos de sincronização
     */
    @Query("""
        SELECT * FROM properties 
        WHERE is_active = 1 AND sync_status = 'CONFLICT'
        ORDER BY updated_at DESC
    """)
    fun getSyncConflictProperties(): Flow<List<PropertyEntity>>
    
    // ===== INSERÇÕES =====
    
    /**
     * Insere múltiplos imóveis
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProperties(properties: List<PropertyEntity>)
    
    /**
     * Insere um único imóvel
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProperty(property: PropertyEntity)
    
    // ===== ATUALIZAÇÕES =====
    
    /**
     * Atualiza status de sincronização
     */
    @Query("""
        UPDATE properties 
        SET sync_status = :syncStatus, 
            sincronizadoEm = :syncTime,
            cloud_id = :cloudId
        WHERE id = :propertyId
    """)
    suspend fun updateSyncStatus(
        propertyId: String, 
        syncStatus: SyncStatus, 
        syncTime: Long,
        cloudId: String? = null
    )
    
    /**
     * Atualiza último acesso para estatísticas
     */
    @Query("""
        UPDATE properties 
        SET visualizacoes = visualizacoes + 1,
            dataUltimaVisita = :visitTime
        WHERE id = :propertyId
    """)
    suspend fun incrementViewCount(propertyId: String, visitTime: Long = System.currentTimeMillis())
    
    /**
     * Atualiza notas de visita
     */
    @Query("""
        UPDATE properties 
        SET notasVisita = :notes,
            dataUltimaVisita = :visitTime
        WHERE id = :propertyId
    """)
    suspend fun updateVisitNotes(propertyId: String, notes: String?, visitTime: Long = System.currentTimeMillis())
    
    /**
     * Atualiza dados do imóvel
     */
    @Update
    suspend fun updateProperty(property: PropertyEntity)
    
    // ===== REMOÇÕES =====
    
    /**
     * Remove imóvel por ID (soft delete)
     */
    @Query("""
        UPDATE properties 
        SET is_active = 0, 
            dataDelecao = :deleteTime,
            sync_status = :syncStatus
        WHERE id = :propertyId
    """)
    suspend fun softDeleteProperty(propertyId: String, deleteTime: Long = System.currentTimeMillis(), syncStatus: SyncStatus = SyncStatus.PENDING)
    
    /**
     * Remove múltiplos imóveis
     */
    @Query("DELETE FROM properties WHERE id IN (:propertyIds)")
    suspend fun deleteProperties(propertyIds: List<String>)
    
    /**
     * Remove todos os imóveis (uso interno)
     */
    @Query("DELETE FROM properties")
    suspend fun deleteAllProperties()
    
    // ===== LIMPEZA E MANUTENÇÃO =====
    
    /**
     * Remove imóveis deletados há mais de 30 dias
     */
    @Query("""
        DELETE FROM properties 
        WHERE is_active = 0 
        AND dataDelecao IS NOT NULL 
        AND dataDelecao < :cleanupThreshold
    """)
    suspend fun cleanupDeletedProperties(cleanupThreshold: Long = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000))
    
    /**
     * Limpa cache de sincronização antiga
     */
    @Query("""
        DELETE FROM properties 
        WHERE sync_status = 'SYNCED' 
        AND sincronizadoEm < :oldSyncThreshold
        AND sincronizadoEm < :lastSyncTime
    """)
    suspend fun cleanupOldSyncData(oldSyncThreshold: Long = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000), lastSyncTime: Long)
}

/**
 * DAO para operações de fotos dos imóveis
 */
@Dao
interface PropertyPhotoDao {
    
    // ===== CONSULTAS =====
    
    /**
     * Lista todas as fotos de um imóvel
     */
    @Query("SELECT * FROM property_photos WHERE property_id = :propertyId AND is_deleted = 0 ORDER BY ordem_exibicao ASC")
    fun getPhotosByPropertyId(propertyId: String): Flow<List<PropertyPhotoEntity>>
    
    /**
     * Obtém foto por ID
     */
    @Query("SELECT * FROM property_photos WHERE id = :photoId AND is_deleted = 0")
    fun getPhotoById(photoId: String): Flow<PropertyPhotoEntity?>
    
    /**
     * Foto de capa do imóvel
     */
    @Query("SELECT * FROM property_photos WHERE property_id = :propertyId AND capa = 1 AND is_deleted = 0 LIMIT 1")
    fun getCoverPhoto(propertyId: String): Flow<PropertyPhotoEntity?>
    
    /**
     * Próxima ordem de exibição para novo arquivo
     */
    @Query("SELECT MAX(ordem_exibicao) + 1 FROM property_photos WHERE property_id = :propertyId AND is_deleted = 0")
    suspend fun getNextOrderIndex(propertyId: String): Int
    
    // ===== INSERÇÕES =====
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PropertyPhotoEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<PropertyPhotoEntity>)
    
    // ===== ATUALIZAÇÕES =====
    
    @Update
    suspend fun updatePhoto(photo: PropertyPhotoEntity)
    
    /**
     * Define foto como capa
     */
    @Query("""
        UPDATE property_photos 
        SET capa = 0 
        WHERE property_id = :propertyId
    """)
    suspend fun clearCoverPhotos(propertyId: String)
    
    /**
     * Marca foto como capa
     */
    @Query("""
        UPDATE property_photos 
        SET capa = 1 
        WHERE id = :photoId
    """)
    suspend fun setAsCover(photoId: String)
    
    // ===== REMOÇÕES =====
    
    @Query("""
        UPDATE property_photos 
        SET is_deleted = 1, 
            data_delecao = :deleteTime
        WHERE id = :photoId
    """)
    suspend fun softDeletePhoto(photoId: String, deleteTime: Long = System.currentTimeMillis())
    
    @Query("DELETE FROM property_photos WHERE property_id = :propertyId")
    suspend fun deletePhotosByPropertyId(propertyId: String)
    
    // ===== UTILITÁRIOS =====
    
    /**
     * Verifica se foto existe
     */
    @Query("SELECT EXISTS(SELECT 1 FROM property_photos WHERE id = :photoId AND is_deleted = 0)")
    suspend fun photoExists(photoId: String): Boolean
    
    /**
     * Conta fotos do imóvel
     */
    @Query("SELECT COUNT(*) FROM property_photos WHERE property_id = :propertyId AND is_deleted = 0")
    suspend fun getPhotoCount(propertyId: String): Int
}

// ===== CLASSES PARA RESULTADOS DE ESTATÍSTICAS =====
/**
 * Resultados de contagem por status
 */
data class PropertyCountStats(
    val total: Int,
    val disponiveis: Int,
    val reservados: Int,
    val vendidos: Int
)

/**
 * Estatísticas de preço por tipo
 */
data class PropertyPriceStats(
    val tipo: String,
    val precoMedio: Double,
    val quantidade: Int
)