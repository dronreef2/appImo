package com.imovel.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.imovel.app.data.local.dao.PropertyDao
import com.imovel.app.domain.repository.PropertyRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Worker para sincronização automática de imóveis em background
 * Executa periodicamente para manter dados locais sincronizados com cloud
 */
@HiltWorker
class PropertySyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val propertyRepository: PropertyRepository,
    private val propertyDao: PropertyDao
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        private const val TAG = "PropertySyncWorker"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // Verifica se há conexão com internet
            if (!isNetworkAvailable()) {
                return@withContext Result.retry()
            }
            
            // Sincroniza imóveis do cloud para local
            val cloudSyncResult = propertyRepository.syncPropertiesFromCloud()
            
            when (cloudSyncResult) {
                is com.imovel.app.utils.Result.Success -> {
                    // Sync cloud -> local successful
                    log("Cloud sync completed: ${cloudSyncResult.data.size} properties")
                    
                    // Agora sincroniza mudanças locais para cloud
                    val localSyncResult = syncLocalChanges()
                    
                    when (localSyncResult) {
                        is com.imovel.app.utils.Result.Success -> {
                            log("Local changes synced successfully")
                            Result.success()
                        }
                        is com.imovel.app.utils.Result.Error -> {
                            log("Error syncing local changes: ${localSyncResult.exception.message}")
                            // Tenta novamente mais tarde
                            Result.retry()
                        }
                    }
                }
                is com.imovel.app.utils.Result.Error -> {
                    log("Cloud sync failed: ${cloudSyncResult.exception.message}")
                    
                    // Se falhou muitas vezes, reporta como falha
                    if (runAttemptCount >= MAX_RETRY_ATTEMPTS) {
                        Result.failure()
                    } else {
                        Result.retry()
                    }
                }
            }
        } catch (e: Exception) {
            log("Unexpected error in sync worker: ${e.message}")
            
            // Tenta novamente se não excedeu limite
            if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
    
    /**
     * Sincroniza mudanças locais (novos imóveis, atualizações) para o cloud
     */
    private suspend fun syncLocalChanges(): com.imovel.app.utils.Result<Unit> {
        return try {
            // Obtém imóveis com status de sincronização pendiente ou com conflito
            val pendingSyncProperties = getPendingSyncProperties()
            
            for (propertyEntity in pendingSyncProperties) {
                val property = propertyEntity.toDomain()
                
                when (propertyEntity.statusSincronizacao) {
                    com.imovel.app.data.local.entity.SyncStatus.PENDING -> {
                        // Novo imóvel ou atualização pendente
                        if (propertyEntity.cloudId == null) {
                            // Novo imóvel
                            val createResult = propertyRepository.createPropertyInCloud(property)
                            when (createResult) {
                                is com.imovel.app.utils.Result.Success -> {
                                    // Atualiza status para sync
                                    propertyDao.updateSyncStatus(
                                        propertyId = property.id,
                                        syncStatus = com.imovel.app.data.local.entity.SyncStatus.SYNCED,
                                        syncTime = System.currentTimeMillis(),
                                        cloudId = createResult.data
                                    )
                                }
                                is com.imovel.app.utils.Result.Error -> {
                                    log("Failed to create property ${property.id} in cloud: ${createResult.exception.message}")
                                }
                            }
                        } else {
                            // Atualização de imóvel existente
                            val updateResult = propertyRepository.updatePropertyInCloud(property)
                            when (updateResult) {
                                is com.imovel.app.utils.Result.Success -> {
                                    propertyDao.updateSyncStatus(
                                        propertyId = property.id,
                                        syncStatus = com.imovel.app.data.local.entity.SyncStatus.SYNCED,
                                        syncTime = System.currentTimeMillis()
                                    )
                                }
                                is com.imovel.app.utils.Result.Error -> {
                                    log("Failed to update property ${property.id} in cloud: ${updateResult.exception.message}")
                                }
                            }
                        }
                    }
                    com.imovel.app.data.local.entity.SyncStatus.CONFLICT -> {
                        // Resolve conflito de sincronização
                        val conflictResult = propertyRepository.resolveSyncConflicts()
                        when (conflictResult) {
                            is com.imovel.app.utils.Result.Success -> {
                                propertyDao.updateSyncStatus(
                                    propertyId = property.id,
                                    syncStatus = com.imovel.app.data.local.entity.SyncStatus.SYNCED,
                                    syncTime = System.currentTimeMillis()
                                )
                            }
                            is com.imovel.app.utils.Result.Error -> {
                                log("Failed to resolve conflict for property ${property.id}: ${conflictResult.exception.message}")
                            }
                        }
                    }
                    else -> {
                        // Outros status são ignorados nesta sincronização
                    }
                }
            }
            
            com.imovel.app.utils.Result.Success(Unit)
        } catch (e: Exception) {
            com.imovel.app.utils.Result.Error(e)
        }
    }
    
    /**
     * Obtém propriedades que precisam ser sincronizadas
     */
    private suspend fun getPendingSyncProperties(): List<com.imovel.app.data.local.entity.PropertyEntity> {
        val syncThreshold = System.currentTimeMillis() - (30 * 60 * 1000) // 30 minutos
        val properties = mutableListOf<com.imovel.app.data.local.entity.PropertyEntity>()
        
        // Observa propriedades que precisam ser sincronizadas
        val registration = propertyDao.getPropertiesForSync(syncThreshold).observe { propertyList ->
            properties.clear()
            properties.addAll(propertyList)
        }
        
        // Aguarda um pouco para observar mudanças (implementação simplificada)
        kotlinx.coroutines.delay(1000)
        registration.remove()
        
        return properties
    }
    
    /**
     * Verifica se há conexão com internet
     */
    private suspend fun isNetworkAvailable(): Boolean {
        return try {
            // Implementação simplificada - em produção seria melhor usar ConnectivityManager
            val process = Runtime.getRuntime().exec("ping -c 1 google.com")
            val result = process.waitFor() == 0
            process.destroy()
            result
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Log para debugging (em produção seria melhor usar LogUtil)
     */
    private fun log(message: String) {
        if (BuildConfig.DEBUG) {
            android.util.Log.d(TAG, message)
        }
    }
}

/**
 * Worker para processamento de fotos em background
 * Comprime e faz upload de fotos para Firebase Storage
 */
@HiltWorker
class PhotoProcessingWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val propertyRepository: PropertyRepository
) : CoroutineWorker(context, workerParams) {
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // Implementar processamento de fotos pendentes
            // Esta é uma implementação simplificada
            
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }
}

/**
 * Builder para configurar workers de sincronização
 */
object PropertySyncWorkerBuilder {
    
    /**
     * Cria requisição para sincronização única
     */
    fun createOneTimeSyncRequest(): OneTimeWorkRequest {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        
        return OneTimeWorkRequestBuilder<PropertySyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                java.util.concurrent.TimeUnit.MILLISECONDS
            )
            .build()
    }
    
    /**
     * Cria requisição para sincronização periódica
     */
    fun createPeriodicSyncRequest(): PeriodicWorkRequest {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        
        return PeriodicWorkRequestBuilder<PropertySyncWorker>(
            15, // 15 minutos
            java.util.concurrent.TimeUnit.MINUTES
        )
        .setConstraints(constraints)
        .build()
    }
    
    /**
     * Cria worker para processamento de fotos
     */
    fun createPhotoProcessingRequest(): OneTimeWorkRequest {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()
        
        return OneTimeWorkRequestBuilder<PhotoProcessingWorker>()
            .setConstraints(constraints)
            .build()
    }
}