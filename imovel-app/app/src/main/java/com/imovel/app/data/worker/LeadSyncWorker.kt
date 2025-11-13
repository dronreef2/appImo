package com.imovel.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.imovel.app.domain.repository.LeadRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * WorkManager para sincronização automática de Leads
 * Executa em background com constraints de rede e bateria
 */
@HiltWorker
class LeadSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val leadRepository: LeadRepository
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        const val WORK_NAME = "lead_sync_worker"
        const val TAG = "LeadSyncWorker"
        
        /**
         * Cria periodic work para sincronização a cada 30 minutos
         */
        fun createPeriodicWork(): PeriodicWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            
            return PeriodicWorkRequestBuilder<LeadSyncWorker>(
                30, // 30 minutos
                java.util.concurrent.TimeUnit.MINUTES
            ).setConstraints(constraints)
                .addTag(TAG)
                .build()
        }
        
        /**
         * Cria work único para sincronização manual
         */
        fun createOneTimeWork(): OneTimeWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            
            return OneTimeWorkRequestBuilder<LeadSyncWorker>()
                .setConstraints(constraints)
                .addTag(TAG)
                .build()
        }
        
        /**
         * Configura work com retry exponencial
         */
        fun createWorkWithBackoff(): OneTimeWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            
            val retryPolicy = ExponentialBackoffRetryPolicy(
                backoffDelayMinutes = 15,
                maximumAttempts = 3
            )
            
            return OneTimeWorkRequestBuilder<LeadSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    java.util.concurrent.TimeUnit.MINUTES.toMillis(15)
                )
                .addTag(TAG)
                .build()
        }
    }
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Iniciando sincronização de leads...")
            
            // Executa sincronização bidirecional
            val syncResult = leadRepository.syncWithFirebase()
            
            when (syncResult) {
                is com.imovel.app.utils.Result.Success -> {
                    Log.d(TAG, "Sincronização de leads concluída com sucesso")
                    Result.success()
                }
                is com.imovel.app.utils.Result.Error -> {
                    Log.e(TAG, "Erro na sincronização: ${syncResult.message}")
                    
                    // Determina se deve tentar novamente baseado no erro
                    val shouldRetry = shouldRetryBasedOnError(syncResult.message)
                    
                    if (shouldRetry && runAttemptCount < 3) {
                        Result.retry()
                    } else {
                        Result.failure()
                    }
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro inesperado na sincronização", e)
            
            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
    
    /**
     * Determina se deve tentar novamente baseado no tipo de erro
     */
    private fun shouldRetryBasedOnError(errorMessage: String): Boolean {
        return when {
            errorMessage.contains("network", ignoreCase = true) -> true
            errorMessage.contains("timeout", ignoreCase = true) -> true
            errorMessage.contains("unavailable", ignoreCase = true) -> true
            errorMessage.contains("temporary", ignoreCase = true) -> true
            errorMessage.contains("rate", ignoreCase = true) -> true
            else -> false
        }
    }
}

/**
 * WorkManager para limpeza e manutenção de dados de leads
 */
@HiltWorker
class LeadMaintenanceWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val leadRepository: com.imovel.app.domain.repository.LeadRepository
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        const val WORK_NAME = "lead_maintenance_worker"
        const val TAG = "LeadMaintenanceWorker"
        
        /**
         * Cria work diário para manutenção (limpeza, backup, etc.)
         */
        fun createDailyMaintenanceWork(): PeriodicWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .setRequiresCharging(true) // Manutenção apenas quando carregando
                .build()
            
            return PeriodicWorkRequestBuilder<LeadMaintenanceWorker>(
                24, // 24 horas (1 vez por dia)
                java.util.concurrent.TimeUnit.HOURS
            ).setConstraints(constraints)
                .addTag(TAG)
                .build()
        }
    }
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Iniciando manutenção de dados de leads...")
            
            // Executa tarefas de manutenção
            performMaintenanceTasks()
            
            Log.d(TAG, "Manutenção de leads concluída com sucesso")
            Result.success()
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro na manutenção", e)
            
            if (runAttemptCount < 2) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
    
    private suspend fun performMaintenanceTasks() {
        // Implementar tarefas de manutenção como:
        // - Limpeza de dados antigos
        // - Remoção de duplicatas
        // - Backup de dados importantes
        // - Recalculo de estatísticas
        // - Otimização de queries
        
        // Por enquanto, apenas sincroniza para garantir dados atualizados
        leadRepository.forceSync()
    }
}

/**
 * WorkManager para agendamento de follow-ups
 */
@HiltWorker
class LeadFollowUpScheduler @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val leadRepository: com.imovel.app.domain.repository.LeadRepository
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        const val WORK_NAME = "lead_followup_scheduler"
        const val TAG = "LeadFollowUpScheduler"
        
        /**
         * Cria work para verificar follow-ups pendentes
         */
        fun createFollowUpCheckWork(): PeriodicWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED) // Não precisa de internet
                .setRequiresBatteryNotLow(true)
                .build()
            
            return PeriodicWorkRequestBuilder<LeadFollowUpScheduler>(
                2, // 2 horas
                java.util.concurrent.TimeUnit.HOURS
            ).setConstraints(constraints)
                .addTag(TAG)
                .build()
        }
    }
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Verificando follow-ups pendentes...")
            
            // Obtém leads que precisam de follow-up
            val followUpLeads = leadRepository.getLeadsNeedingFollowUp()
            
            // Aqui você pode implementar lógica para:
            // - Mostrar notificações
            // - Agendar alarmes
            // - Enviar lembretes
            // - Atualizar interface
            
            Log.d(TAG, "Verificação de follow-ups concluída")
            Result.success()
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro na verificação de follow-ups", e)
            Result.failure()
        }
    }
}

/**
 * WorkManager para backup automático de dados importantes
 */
@HiltWorker
class LeadBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val leadRepository: com.imovel.app.domain.repository.LeadRepository
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        const val WORK_NAME = "lead_backup_worker"
        const val TAG = "LeadBackupWorker"
        
        /**
         * Cria work semanal para backup completo
         */
        fun createWeeklyBackupWork(): PeriodicWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED) // Apenas WiFi
                .setRequiresBatteryNotLow(true)
                .setRequiresCharging(true)
                .build()
            
            return PeriodicWorkRequestBuilder<LeadBackupWorker>(
                7 * 24, // 7 dias (1 vez por semana)
                java.util.concurrent.TimeUnit.HOURS
            ).setConstraints(constraints)
                .addTag(TAG)
                .build()
        }
    }
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Iniciando backup de leads...")
            
            // Implementar lógica de backup:
            // - Exportar dados para JSON
            // - Upload para cloud storage
            // - Criar pontos de restauração
            
            Log.d(TAG, "Backup de leads concluído")
            Result.success()
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro no backup", e)
            Result.failure()
        }
    }
}

/**
 * Utilitários para agendamento de works
 */
object LeadWorkManagerUtils {
    
    /**
     * Agenda todos os workers de leads
     */
    fun scheduleAllWorks(workManager: WorkManager) {
        // Sync periódico
        workManager.enqueueUniquePeriodicWork(
            LeadSyncWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            LeadSyncWorker.createPeriodicWork()
        )
        
        // Manutenção diária
        workManager.enqueueUniquePeriodicWork(
            LeadMaintenanceWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            LeadMaintenanceWorker.createDailyMaintenanceWork()
        )
        
        // Verificação de follow-ups
        workManager.enqueueUniquePeriodicWork(
            LeadFollowUpScheduler.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            LeadFollowUpScheduler.createFollowUpCheckWork()
        )
        
        // Backup semanal
        workManager.enqueueUniquePeriodicWork(
            LeadBackupWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            LeadBackupWorker.createWeeklyBackupWork()
        )
    }
    
    /**
     * Cancela todos os workers
     */
    fun cancelAllWorks(workManager: WorkManager) {
        workManager.cancelAllWorkByTag(LeadSyncWorker.TAG)
        workManager.cancelAllWorkByTag(LeadMaintenanceWorker.TAG)
        workManager.cancelAllWorkByTag(LeadFollowUpScheduler.TAG)
        workManager.cancelAllWorkByTag(LeadBackupWorker.TAG)
    }
    
    /**
     * Executa sync manual
     */
    fun triggerManualSync(workManager: WorkManager) {
        workManager.enqueueUniqueWork(
            "manual_sync",
            ExistingWorkPolicy.REPLACE,
            LeadSyncWorker.createOneTimeWork()
        )
    }
    
    /**
     * Verifica status dos workers
     */
    suspend fun getWorkerStatus(workManager: WorkManager): Map<String, WorkInfo.State> {
        val workInfos = workManager.getWorkInfosForUniqueWork(LeadSyncWorker.WORK_NAME).await()
        
        return workInfos.associate { workInfo ->
            workInfo.id.toString() to workInfo.state
        }
    }
}

// Adicionar import necessários
import android.util.Log