package com.imovel.di

import com.imovel.data.repository.OpportunityRepositoryImpl
import com.imovel.domain.repository.OpportunityRepository
import com.imovel.data.local.dao.OpportunityDao
import com.imovel.data.worker.OpportunitySyncWorker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

/**
 * Módulo Hilt para injeção de dependências do módulo de Oportunidades
 * Define providers para Repository, Worker e outras dependências
 */
@Module
@InstallIn(ViewModelComponent::class)
object OpportunityModule {
    
    /**
     * Provider para OpportunityRepository
     */
    @Provides
    @ViewModelScoped
    fun provideOpportunityRepository(
        opportunityDao: OpportunityDao
    ): OpportunityRepository {
        return OpportunityRepositoryImpl(
            // localDataSource = ..., // Inject se necessário
            // firebaseDataSource = ..., // Inject se necessário
            opportunityDao = opportunityDao
            // firestore = ... // Inject se necessário
        )
    }
    
    /**
     * Provider para OpportunitySyncWorker
     * Factory para criar workers com dependências
     */
    @Provides
    @ViewModelScoped
    fun provideOpportunitySyncWorkerFactory(
        opportunityRepository: OpportunityRepository
    ): OpportunitySyncWorker {
        return OpportunitySyncWorker.createOneTimeWorkRequest().javaClass.getConstructor(
            android.content.Context::class.java,
            androidx.work.WorkerParameters::class.java
        )
    }
    
    // ==================== CONFIGURAÇÕES ADICIONAIS ====================
    
    /**
     * Provider para configuração do Kanban
     */
    @Provides
    @ViewModelScoped
    fun provideKanbanConfig(): KanbanConfig {
        return KanbanConfig(
            // Configurações visuais
            cardHeight = 200.dp,
            cardSpacing = 8.dp,
            columnSpacing = 16.dp,
            animationDuration = 300L,
            
            // Limites de Performance
            maxItemsPerColumn = 50,
            enableVirtualization = true,
            enablePullToRefresh = true,
            
            // Configurações de Drap & Drop
            enableDragAndDrop = true,
            snapToPosition = true,
            hapticFeedback = true,
            
            // Cores e Temas
            stageColors = mapOf(
                OpportunityStage.PROSPECTING to "6B7280",
                OpportunityStage.QUALIFICATION to "3B82F6", 
                OpportunityStage.PROPOSAL to "F59E0B",
                OpportunityStage.NEGOTIATION to "EF4444",
                OpportunityStage.CLOSING to "10B981",
                OpportunityStage.WON to "059669",
                OpportunityStage.LOST to "DC2626"
            )
        )
    }
    
    /**
     * Provider para configuração de sync
     */
    @Provides
    @ViewModelScoped
    fun provideSyncConfig(): SyncConfig {
        return SyncConfig(
            // Intervalos de sincronização
            syncIntervalMinutes = 15,
            retryIntervalMinutes = 5,
            maxRetries = 3,
            
            // Constraints
            requireNetwork = true,
            requireCharging = true,
            requireBatteryNotLow = true,
            requireStorageNotLow = true,
            
            // Limites
            maxBatchSize = 100,
            maxRetryDelayMinutes = 60
        )
    }
}

/**
 * Configuração do Kanban
 */
data class KanbanConfig(
    val cardHeight: androidx.compose.ui.unit.Dp,
    val cardSpacing: androidx.compose.ui.unit.Dp,
    val columnSpacing: androidx.compose.ui.unit.Dp,
    val animationDuration: Long,
    val maxItemsPerColumn: Int,
    val enableVirtualization: Boolean,
    val enablePullToRefresh: Boolean,
    val enableDragAndDrop: Boolean,
    val snapToPosition: Boolean,
    val hapticFeedback: Boolean,
    val stageColors: Map<com.imovel.domain.model.OpportunityStage, String>
)

/**
 * Configuração de sincronização
 */
data class SyncConfig(
    val syncIntervalMinutes: Long,
    val retryIntervalMinutes: Long,
    val maxRetries: Int,
    val requireNetwork: Boolean,
    val requireCharging: Boolean,
    val requireBatteryNotLow: Boolean,
    val requireStorageNotLow: Boolean,
    val maxBatchSize: Int,
    val maxRetryDelayMinutes: Long
)