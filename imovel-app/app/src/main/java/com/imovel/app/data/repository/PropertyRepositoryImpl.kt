package com.imovel.app.data.repository

import android.content.Context
import androidx.work.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.imovel.app.data.local.dao.PropertyDao
import com.imovel.app.data.local.dao.PropertyPhotoDao
import com.imovel.app.data.local.entity.*
import com.imovel.app.domain.model.*
import com.imovel.app.domain.repository.PropertyRepository
import com.imovel.app.utils.Result
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.CoroutineContext

/**
 * Implementação do PropertyRepository
 * Integra Room (local) com Firestore (cloud) + Storage para fotos
 */
@Singleton
class PropertyRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val propertyDao: PropertyDao,
    private val photoDao: PropertyPhotoDao,
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val ioDispatcher: CoroutineContext
) : PropertyRepository {
    
    companion object {
        private const val PROPERTIES_COLLECTION = "imoveis"
        private const val PHOTOS_COLLECTION = "imoveis_fotos"
        private const val STORAGE_PATH = "imoveis"
        private const val SYNC_WORK_NAME = "property_sync"
        private const val MAX_PHOTOS_PER_PROPERTY = 20
        private const val MAX_PHOTO_SIZE_MB = 10L
    }
    
    // ===== OPERAÇÕES LOCAIS (ROOM) =====
    
    override suspend fun getCachedProperties(limit: Int, offset: Int): Flow<List<Property>> {
        return callbackFlow {
            val registration = propertyDao.getAllActiveProperties(limit, offset)
                .observe { entities ->
                    trySend(entities.map { it.toDomain() })
                }
            awaitClose { registration.remove() }
        }
    }
    
    override suspend fun getCachedProperty(id: String): Flow<Property?> {
        return callbackFlow {
            val registration = propertyDao.getPropertyById(id)
                .observe { entity ->
                    trySend(entity?.toDomain())
                }
            awaitClose { registration.remove() }
        }
    }
    
    override suspend fun searchProperties(query: String): Flow<List<Property>> {
        return callbackFlow {
            val registration = propertyDao.searchProperties(query)
                .observe { entities ->
                    trySend(entities.map { it.toDomain() })
                }
            awaitClose { registration.remove() }
        }
    }
    
    override suspend fun filterProperties(
        minPrice: Double?,
        maxPrice: Double?,
        bedrooms: Int?,
        bathrooms: Int?,
        propertyType: String?,
        city: String?,
        neighborhood: String?
    ): Flow<List<Property>> {
        return callbackFlow {
            val registration = propertyDao.filterProperties(
                minPrice = minPrice,
                maxPrice = maxPrice,
                bedrooms = bedrooms,
                bathrooms = bathrooms,
                propertyType = propertyType,
                city = city,
                neighborhood = neighborhood
            ).observe { entities ->
                trySend(entities.map { it.toDomain() })
            }
            awaitClose { registration.remove() }
        }
    }
    
    override suspend fun savePropertiesToCache(properties: List<Property>) {
        withContext(ioDispatcher) {
            val entities = properties.map { PropertyEntity.fromDomain(it) }
            propertyDao.insertProperties(entities)
        }
    }
    
    override suspend fun savePropertyToCache(property: Property) {
        withContext(ioDispatcher) {
            propertyDao.insertProperty(PropertyEntity.fromDomain(property))
        }
    }
    
    override suspend fun removePropertyFromCache(propertyId: String) {
        withContext(ioDispatcher) {
            propertyDao.softDeleteProperty(propertyId)
        }
    }
    
    // ===== OPERAÇÕES CLOUD (FIRESTORE) =====
    
    override suspend fun syncPropertiesFromCloud(): Result<List<Property>> {
        return try {
            val userId = getCurrentUserId()
            val query = firestore.collection(PROPERTIES_COLLECTION)
                .whereEqualTo("ativo", true)
                .orderBy("dataAtualizacao", Query.Direction.DESCENDING)
                .limit(100)
            
            val snapshot = query.get().await()
            val properties = mutableListOf<Property>()
            
            snapshot.documents.forEach { document ->
                val property = document.toProperty()
                properties.add(property)
            }
            
            // Salva no cache local
            savePropertiesToCache(properties)
            
            Result.Success(properties)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun syncPropertyFromCloud(propertyId: String): Result<Property> {
        return try {
            val document = firestore.collection(PROPERTIES_COLLECTION)
                .document(propertyId)
                .get()
                .await()
            
            if (document.exists()) {
                val property = document.toProperty()
                savePropertyToCache(property)
                Result.Success(property)
            } else {
                Result.Error(Exception("Imóvel não encontrado no cloud"))
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun createPropertyInCloud(property: Property): Result<String> {
        return try {
            val userId = getCurrentUserId()
            val propertyId = UUID.randomUUID().toString()
            val propertyWithId = property.copy(
                id = propertyId,
                criadoPor = userId,
                atualizadoPor = userId,
                dataCriacao = System.currentTimeMillis(),
                dataAtualizacao = System.currentTimeMillis(),
                sincronizadoEm = System.currentTimeMillis(),
                statusSincronizacao = SyncStatus.SYNCED,
                cloudId = propertyId
            )
            
            firestore.collection(PROPERTIES_COLLECTION)
                .document(propertyId)
                .set(propertyWithId.toFirestoreMap())
                .await()
            
            // Salva no cache local
            savePropertyToCache(propertyWithId)
            
            Result.Success(propertyId)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun updatePropertyInCloud(property: Property): Result<Unit> {
        return try {
            val userId = getCurrentUserId()
            val updatedProperty = property.copy(
                atualizadoPor = userId,
                dataAtualizacao = System.currentTimeMillis(),
                statusSincronizacao = SyncStatus.SYNCED,
                sincronizadoEm = System.currentTimeMillis()
            )
            
            firestore.collection(PROPERTIES_COLLECTION)
                .document(property.id)
                .set(updatedProperty.toFirestoreMap())
                .await()
            
            // Atualiza no cache local
            propertyDao.updateProperty(PropertyEntity.fromDomain(updatedProperty))
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun deletePropertyFromCloud(propertyId: String): Result<Unit> {
        return try {
            // Remove do Firestore
            firestore.collection(PROPERTIES_COLLECTION)
                .document(propertyId)
                .delete()
                .await()
            
            // Remove fotos do Storage
            deleteAllPhotosFromStorage(propertyId)
            
            // Remove do cache local
            removePropertyFromCache(propertyId)
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun getSyncStatus(propertyId: String): Result<Boolean> {
        return try {
            val entity = propertyDao.getPropertyById(propertyId).observe {}.await() as? PropertyEntity
            val synced = entity?.statusSincronizacao == SyncStatus.SYNCED
            Result.Success(synced)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    // ===== OPERAÇÕES DE FOTOS =====
    
    override suspend fun uploadPhoto(propertyId: String, photo: PropertyPhoto): Result<String> {
        return try {
            // Valida arquivo
            val file = File(photo.caminhoArquivoLocal)
            if (!file.exists()) {
                return Result.Error(Exception("Arquivo não encontrado"))
            }
            
            if (file.length() > MAX_PHOTO_SIZE_MB * 1024 * 1024) {
                return Result.Error(Exception("Arquivo muito grande (max ${MAX_PHOTO_SIZE_MB}MB)"))
            }
            
            // Comprime foto se necessário
            val compressedPhoto = if (photo.comprimido) photo else compressPhoto(photo.caminhoArquivoLocal).getOrElse { photo }
            
            // Upload para Firebase Storage
            val fileName = "${propertyId}_${System.currentTimeMillis()}.jpg"
            val storageRef = storage.reference.child("$STORAGE_PATH/$propertyId/$fileName")
            
            val uploadTask = storageRef.putFile(File(compressedPhoto.caminhoArquivoLocal)).await()
            val downloadUrl = uploadTask.storage.downloadUrl.await().toString()
            
            // Atualiza entidade da foto
            val updatedPhoto = photo.copy(
                caminhoArquivoCloud = downloadUrl,
                urlCloud = downloadUrl,
                enviadoEm = System.currentTimeMillis(),
                statusSincronizacao = SyncStatus.SYNCED
            )
            
            photoDao.insertPhoto(PropertyPhotoEntity.fromDomain(updatedPhoto))
            
            Result.Success(downloadUrl)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun deletePhoto(storageUrl: String): Result<Unit> {
        return try {
            val storageRef = storage.getReferenceFromUrl(storageUrl)
            storageRef.delete().await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun compressPhoto(originalPath: String, quality: Int): Result<ByteArray> {
        return try {
            // Implementar compressão de imagem
            // Esta é uma implementação simplificada
            val file = File(originalPath)
            val compressedData = file.readBytes()
            Result.Success(compressedData)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun generateThumbnail(originalPath: String, size: Int): Result<ByteArray> {
        return try {
            // Implementar geração de thumbnail
            val file = File(originalPath)
            val thumbnailData = file.readBytes()
            Result.Success(thumbnailData)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    // ===== SINCRONIZAÇÃO =====
    
    override suspend fun setupAutoSync(): Result<Unit> {
        return try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            val syncWorkRequest = PeriodicWorkRequestBuilder<PropertySyncWorker>(15, java.util.concurrent.TimeUnit.MINUTES)
                .setConstraints(constraints)
                .addTag(SYNC_WORK_NAME)
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                SYNC_WORK_NAME,
                ExistingPeriodicWorkPolicy.REPLACE,
                syncWorkRequest
            )
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun forceFullSync(): Result<Unit> {
        return try {
            // Primeiro sincroniza do cloud para local
            val cloudProperties = syncPropertiesFromCloud()
            
            if (cloudProperties is Result.Success) {
                // Depois sincroniza mudanças locais para cloud
                syncLocalChangesToCloud()
            }
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun resolveSyncConflicts(): Result<Unit> {
        return try {
            // Implementar resolução de conflitos
            // Esta é uma implementação simplificada
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    // ===== ESTATÍSTICAS =====
    
    override suspend fun getPropertyStatistics(): Result<PropertyStatistics> {
        return try {
            val stats = propertyDao.getPropertiesCountByStatus()
            
            Result.Success(
                PropertyStatistics(
                    total = stats.total,
                    disponiveis = stats.disponiveis,
                    reservados = stats.reservados,
                    vendidos = stats.vendidos,
                    promedioPreco = 0.0, // Implementar cálculo
                    mediaDiasVendas = 0   // Implementar cálculo
                )
            )
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun getPropertiesCountByStatus(): Result<Map<String, Int>> {
        return try {
            val stats = propertyDao.getPropertiesCountByStatus()
            val result = mapOf(
                "total" to stats.total,
                "disponiveis" to stats.disponiveis,
                "reservados" to stats.reservados,
                "vendidos" to stats.vendidos
            )
            Result.Success(result)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    // ===== MÉTODOS AUXILIARES =====
    
    private fun getCurrentUserId(): String {
        return firebaseAuth.currentUser?.uid ?: throw Exception("Usuário não autenticado")
    }
    
    private suspend fun deleteAllPhotosFromStorage(propertyId: String) {
        try {
            val storageRef = storage.reference.child("$STORAGE_PATH/$propertyId")
            val listAll = storageRef.listAll().await()
            
            listAll.items.forEach { photoRef ->
                photoRef.delete().await()
            }
        } catch (e: Exception) {
            // Log error but don't fail the property deletion
        }
    }
    
    private suspend fun syncLocalChangesToCloud() {
        // Implementar sincronização de mudanças locais para cloud
        // Esta é uma implementação simplificada
    }
    
    /**
     * Converte documento do Firestore para Property
     */
    private fun com.google.firebase.firestore.DocumentSnapshot.toProperty(): Property {
        val data = this.data ?: throw Exception("Documento vazio")
        
        return Property(
            id = this.id,
            titulo = data["titulo"] as? String ?: "",
            descricao = data["descricao"] as? String ?: "",
            tipo = PropertyType.valueOf(data["tipo"] as? String ?: PropertyType.APARTAMENTO.name),
            status = PropertyStatus.valueOf(data["status"] as? String ?: PropertyStatus.DISPONIVEL.name),
            endereco = data["endereco"] as? String ?: "",
            bairro = data["bairro"] as? String ?: "",
            cidade = data["cidade"] as? String ?: "",
            estado = data["estado"] as? String ?: "",
            cep = data["cep"] as? String ?: "",
            coordenadas = Coordenadas(
                lat = (data["latitude"] as? Double) ?: 0.0,
                lng = (data["longitude"] as? Double) ?: 0.0
            ),
            areaTotal = (data["areaTotal"] as? Double) ?: 0.0,
            areaConstruida = (data["areaConstruida"] as? Double) ?: 0.0,
            quartos = (data["quartos"] as? Int) ?: 0,
            banheiros = (data["banheiros"] as? Int) ?: 0,
            suites = (data["suites"] as? Int) ?: 0,
            vagasGaragem = (data["vagasGaragem"] as? Int) ?: 0,
            preco = (data["preco"] as? Double) ?: 0.0,
            taxaCondominio = (data["taxaCondominio"] as? Double) ?: 0.0,
            iptu = (data["iptu"] as? Double) ?: 0.0,
            caracteristicas = (data["caracteristicas"] as? List<String>) ?: emptyList(),
            comodidades = (data["comodidades"] as? List<String>) ?: emptyList(),
            mobiliado = (data["mobiliado"] as? Boolean) ?: false,
            petFriendly = (data["petFriendly"] as? Boolean) ?: false,
            permiteFumantes = (data["permiteFumantes"] as? Boolean) ?: false,
            proprietario = data["proprietario"] as? String ?: "",
            telefoneProprietario = data["telefoneProprietario"] as? String ?: "",
            emailProprietario = data["emailProprietario"] as? String ?: "",
            criadoPor = data["criadoPor"] as? String ?: "",
            atualizadoPor = data["atualizadoPor"] as? String ?: "",
            dataCriacao = (data["dataCriacao"] as? Long) ?: System.currentTimeMillis(),
            dataAtualizacao = (data["dataAtualizacao"] as? Long) ?: System.currentTimeMillis(),
            visualizacoes = (data["visualizacoes"] as? Int) ?: 0,
            emDestaque = (data["emDestaque"] as? Boolean) ?: false,
            ativo = (data["ativo"] as? Boolean) ?: true
        )
    }
    
    /**
     * Converte Property para mapa do Firestore
     */
    private fun Property.toFirestoreMap(): Map<String, Any> {
        return mapOf(
            "titulo" to titulo,
            "descricao" to descricao,
            "tipo" to tipo.name,
            "status" to status.name,
            "endereco" to endereco,
            "bairro" to bairro,
            "cidade" to cidade,
            "estado" to estado,
            "cep" to cep,
            "latitude" to coordenadas.lat,
            "longitude" to coordenadas.lng,
            "areaTotal" to areaTotal,
            "areaConstruida" to areaConstruida,
            "quartos" to quartos,
            "banheiros" to banheiros,
            "suites" to suites,
            "vagasGaragem" to vagasGaragem,
            "preco" to preco,
            "taxaCondominio" to taxaCondominio,
            "iptu" to iptu,
            "caracteristicas" to caracteristicas,
            "comodidades" to comodidades,
            "mobiliado" to mobiliado,
            "petFriendly" to petFriendly,
            "permiteFumantes" to permiteFumantes,
            "proprietario" to proprietario,
            "telefoneProprietario" to telefoneProprietario,
            "emailProprietario" to emailProprietario,
            "criadoPor" to criadoPor,
            "atualizadoPor" to atualizadoPor,
            "dataCriacao" to dataCriacao,
            "dataAtualizacao" to dataAtualizacao,
            "visualizacoes" to visualizacoes,
            "emDestaque" to emDestaque,
            "ativo" to ativo,
            "sincronizadoEm" to sincronizadoEm,
            "statusSincronizacao" to statusSincronizacao.name,
            "cloudId" to cloudId,
            "apenasOffline" to apenasOffline
        )
    }
}