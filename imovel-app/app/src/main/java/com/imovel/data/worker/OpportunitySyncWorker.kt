package com.imovel.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.imovel.data.local.dao.OpportunityDao
import com.imovel.data.repository.OpportunityRepositoryImpl
import com.imovel.data.sync.SyncManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Worker para sincronização de Oportunidades com Firebase
 * Executa sincronização bidirecional offline-first
 */
@HiltWorker
class OpportunitySyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val opportunityRepository: OpportunityRepositoryImpl,
    private val syncManager: SyncManager
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        const val WORK_NAME = "opportunity_sync_worker"
        const val TAG = "OpportunitySyncWorker"
        
        // Constraints para execução otimizada
        fun createConstraints(): Constraints {
            return Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .setRequiresStorageNotLow(true)
                .setRequiresCharging(true)
                .build()
        }
        
        /**
         * Cria WorkRequest periódico para sincronização automática
         */
        fun createPeriodicWorkRequest(): PeriodicWorkRequest {
            val constraints = createConstraints()
            
            return PeriodicWorkRequestBuilder<OpportunitySyncWorker>(
                15, // Executar a cada 15 minutos
                java.util.concurrent.TimeUnit.MINUTES
            ).setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    java.util.concurrent.TimeUnit.MINUTES.toMillis(5)
                )
                .addTag(TAG)
                .build()
        }
        
        /**
         * Cria WorkRequest único para sincronização manual
         */
        fun createOneTimeWorkRequest(): OneTimeWorkRequest {
            val constraints = createConstraints()
            
            return OneTimeWorkRequestBuilder<OpportunitySyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    java.util.concurrent.TimeUnit.MINUTES.toMillis(2)
                )
                .addTag(TAG)
                .build()
        }
    }
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Iniciando sincronização de oportunidades")
            
            // 1. Verificar conectividade
            if (!syncManager.isConnected()) {
                Log.w(TAG, "Sem conectividade - reagendando sincronização")
                return@withContext Result.retry()
            }
            
            // 2. Executar sincronização
            val syncResult = performSync()
            
            when {
                syncResult.isSuccess -> {
                    Log.d(TAG, "Sincronização concluída com sucesso")
                    
                    // 3. Limpar operações pendentes
                    opportunityRepository.clearSyncQueue()
                    
                    return@withContext Result.success()
                }
                
                syncResult.isFailure -> {
                    Log.e(TAG, "Erro na sincronização", syncResult.exceptionOrNull())
                    
                    // 4. Se erro de rede, tentar novamente
                    if (isNetworkError(syncResult.exceptionOrNull())) {
                        return@withContext Result.retry()
                    }
                    
                    // 5. Erro persistente - marcar como falho
                    return@withContext Result.failure()
                }
                
                else -> return@withContext Result.retry()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro inesperado na sincronização", e)
            return@withContext Result.failure()
        }
    }
    
    /**
     * Executa o processo de sincronização completo
     */
    private suspend fun performSync(): Result<Unit> {
        return try {
            // 1. Push local → Firebase (enviar alterações locais)
            val pushResult = syncLocalToFirebase()
            if (pushResult.isFailure) {
                return Result.failure(pushResult.exceptionOrNull()!!)
            }
            
            // 2. Pull Firebase → local (buscar alterações remotas)
            val pullResult = syncFirebaseToLocal()
            if (pullResult.isFailure) {
                return Result.failure(pullResult.exceptionOrNull()!!)
            }
            
            // 3. Sincronizar histórico de movimentações
            val historyResult = syncDealHistory()
            if (historyResult.isFailure) {
                return Result.failure(historyResult.exceptionOrNull()!!)
            }
            
            // 4. Atualizar métricas de sincronização
            syncManager.updateSyncMetrics(
                timestamp = System.currentTimeMillis(),
                success = true,
                conflicts = 0
            )
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            syncManager.updateSyncMetrics(
                timestamp = System.currentTimeMillis(),
                success = false,
                conflicts = 0
            )
            Result.failure(e)
        }
    }
    
    /**
     * Sincroniza alterações locais para Firebase
     */
    private suspend fun syncLocalToFirebase(): Result<Unit> {
        return try {
            // 1. Buscar oportunidades que precisam ser sincronizadas
            val pendingOperations = opportunityRepository.getPendingSyncOperations()
            if (pendingOperations.isFailure) {
                return Result.failure(pendingOperations.exceptionOrNull()!!)
            }
            
            val opportunityIds = pendingOperations.getOrNull() ?: emptyList()
            Log.d(TAG, "Sincronizando ${opportunityIds.size} oportunidades")
            
            // 2. Sincronizar cada oportunidade individualmente
            opportunityIds.forEach { opportunityId ->
                val opportunityResult = opportunityRepository.getOpportunityById(opportunityId)
                if (opportunityResult.isSuccess) {
                    val opportunity = opportunityResult.getOrNull()
                    opportunity?.let {
                        // Atualizar no Firebase
                        syncOpportunityToFirebase(it)
                    }
                }
            }
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao sincronizar local → Firebase", e)
            Result.failure(e)
        }
    }
    
    /**
     * Sincroniza alterações remotas para local
     */
    private suspend fun syncFirebaseToLocal(): Result<Unit> {
        return try {
            // 1. Buscar timestamp da última sincronização
            val lastSync = syncManager.getLastSyncTimestamp()
            val query = if (lastSync > 0) {
                // Buscar apenas registros atualizados desde a última sincronização
                syncManager.firebaseFirestore
                    .collection("opportunities")
                    .whereGreaterThanOrEqualTo("updatedAt", lastSync.toString())
            } else {
                // Primeira sincronização - buscar todos os registros
                syncManager.firebaseFirestore
                    .collection("opportunities")
                    .limit(100) // Limitar para evitar sobrecarga
            }
            
            val snapshot = query.get().await()
            Log.d(TAG, "Encontrados ${snapshot.documents.size} documentos no Firebase")
            
            // 2. Processar cada documento
            snapshot.documents.forEach { document ->
                processFirebaseDocument(document)
            }
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao sincronizar Firebase → local", e)
            Result.failure(e)
        }
    }
    
    /**
     * Sincroniza histórico de movimentações
     */
    private suspend fun syncDealHistory(): Result<Unit> {
        return try {
            // 1. Buscar histórico atualizado no Firebase
            val historySnapshot = syncManager.firebaseFirestore
                .collection("deal_history")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(200)
                .get().await()
            
            Log.d(TAG, "Sincronizando ${historySnapshot.documents.size} histórico de movimentações")
            
            // 2. Processar cada entrada de histórico
            historySnapshot.documents.forEach { document ->
                processDealHistoryDocument(document)
            }
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao sincronizar histórico", e)
            Result.failure(e)
        }
    }
    
    /**
     * Processa documento do Firebase para oportunidade local
     */
    private suspend fun processFirebaseDocument(document: com.google.firebase.firestore.DocumentSnapshot) {
        try {
            val data = document.data ?: return
            val opportunityId = document.id
            
            // 1. Verificar se já existe localmente
            val localResult = opportunityRepository.getOpportunityById(opportunityId)
            val localOpportunity = localResult.getOrNull()
            
            val remoteUpdatedAt = data["updatedAt"] as? String ?: "0"
            val localUpdatedAt = localOpportunity?.updatedAt ?: "0"
            
            // 2. Se remoto é mais novo, atualizar local
            if (remoteUpdatedAt.toLong() > localUpdatedAt.toLong()) {
                updateLocalOpportunityFromFirebase(opportunityId, data)
                Log.d(TAG, "Oportunidade $opportunityId atualizada do Firebase")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao processar documento do Firebase", e)
        }
    }
    
    /**
     * Processa documento de histórico do Firebase
     */
    private suspend fun processDealHistoryDocument(document: com.google.firebase.firestore.DocumentSnapshot) {
        try {
            val data = document.data ?: return
            val historyId = document.id
            
            // Verificar se já existe localmente (implementar lógica de deduplicação)
            // Por simplicidade, apenas criar nova entrada se não existir
            
            val history = convertFirebaseToDealHistory(data)
            // saveDealHistoryLocally(history) - implementar
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao processar histórico do Firebase", e)
        }
    }
    
    /**
     * Atualiza oportunidade local com dados do Firebase
     */
    private suspend fun updateLocalOpportunityFromFirebase(id: String, data: Map<String, Any>) {
        // Implementar conversão e atualização local
        // Este método seria similar ao que existe em OpportunityRepositoryImpl
    }
    
    /**
     * Sincroniza oportunidade específica para Firebase
     */
    private suspend fun syncOpportunityToFirebase(opportunity: com.imovel.domain.model.Opportunity) {
        try {
            val opportunityData = convertOpportunityToFirebaseData(opportunity)
            
            syncManager.firebaseFirestore
                .collection("opportunities")
                .document(opportunity.id)
                .set(opportunityData)
                .await()
            
            Log.d(TAG, "Oportunidade ${opportunity.id} sincronizada com Firebase")
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao sincronizar oportunidade ${opportunity.id}", e)
            throw e
        }
    }
    
    /**
     * Converte dados do Firebase para modelo de histórico
     */
    private fun convertFirebaseToDealHistory(data: Map<String, Any>): com.imovel.domain.model.DealHistory {
        return com.imovel.domain.model.DealHistory(
            id = data["id"] as? String ?: java.util.UUID.randomUUID().toString(),
            opportunityId = data["opportunityId"] as String,
            previousStage = com.imovel.domain.model.OpportunityStage.fromString(
                data["previousStage"] as? String
            ),
            newStage = com.imovel.domain.model.OpportunityStage.fromString(
                data["newStage"] as String
            )!!,
            movedBy = data["movedBy"] as String,
            notes = data["notes"] as? String,
            timestamp = data["timestamp"] as String,
            type = com.imovel.domain.model.HistoryType.valueOf(
                data["type"] as String
            ),
            metadata = data["metadata"] as? Map<String, Any> ?: emptyMap()
        )
    }
    
    /**
     * Converte oportunidade para formato Firebase
     */
    private fun convertOpportunityToFirebaseData(opportunity: com.imovel.domain.model.Opportunity): Map<String, Any> {
        return mapOf(
            "id" to opportunity.id,
            "title" to opportunity.title,
            "description" to opportunity.description,
            "leadId" to opportunity.leadId,
            "propertyId" to opportunity.propertyId,
            "assignedRealtorId" to opportunity.assignedRealtorId,
            "estimatedValue" to opportunity.estimatedValue,
            "probability" to opportunity.probability,
            "stage" to opportunity.stage.name,
            "dealType" to opportunity.dealType.name,
            "commission" to opportunity.commission,
            "tax" to opportunity.tax,
            "priority" to opportunity.priority.name,
            "score" to opportunity.score,
            "isActive" to opportunity.isActive,
            "createdAt" to opportunity.createdAt,
            "updatedAt" to opportunity.updatedAt,
            "lastActivityAt" to opportunity.lastActivityAt,
            "expectedCloseDate" to opportunity.expectedCloseDate,
            "nextFollowUp" to opportunity.nextFollowUp,
            "followUpNotes" to opportunity.followUpNotes,
            "tasks" to opportunity.tasks,
            "createdBy" to opportunity.createdBy,
            "modifiedBy" to opportunity.modifiedBy,
            "source" to opportunity.source,
            "financingNeeded" to opportunity.financingNeeded,
            "financingAmount" to opportunity.financingAmount,
            "documentationReady" to opportunity.documentationReady,
            "internalNotes" to opportunity.internalNotes,
            "publicNotes" to opportunity.publicNotes,
            "visitsCount" to opportunity.visitsCount,
            "offersMade" to opportunity.offersMade,
            "counterOffers" to opportunity.counterOffers,
            "documentsSigned" to opportunity.documentsSigned,
            "syncTimestamp" to System.currentTimeMillis()
        )
    }
    
    /**
     * Verifica se o erro é relacionado à conectividade
     */
    private fun isNetworkError(throwable: Throwable?): Boolean {
        return throwable?.message?.contains("network", ignoreCase = true) == true ||
               throwable?.message?.contains("connection", ignoreCase = true) == true ||
               throwable is java.net.UnknownHostException ||
               throwable is java.net.SocketTimeoutException
    }
}

/**
 * Helper class para métricas de sincronização
 */
class SyncMetrics(
    val timestamp: Long,
    val success: Boolean,
    val conflicts: Int,
    val recordsSynced: Int = 0,
    val recordsCreated: Int = 0,
    val recordsUpdated: Int = 0,
    val recordsDeleted: Int = 0
)

private fun Log.d(tag: String, message: String) {
    android.util.Log.d(tag, message)
}

private fun Log.i(tag: String, message: String) {
    android.util.Log.i(tag, message)
}

private fun Log.w(tag: String, message: String) {
    android.util.Log.w(tag, message)
}

private fun Log.e(tag: String, message: String, throwable: Throwable? = null) {
    if (throwable != null) {
        android.util.Log.e(tag, message, throwable)
    } else {
        android.util.Log.e(tag, message)
    }
}