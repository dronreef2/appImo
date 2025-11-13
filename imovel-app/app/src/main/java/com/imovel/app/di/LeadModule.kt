package com.imovel.app.di

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.imovel.app.data.local.dao.LeadDao
import com.imovel.app.data.local.database.PropertyDatabase
import com.imovel.app.data.repository.LeadRepositoryImpl
import com.imovel.app.domain.repository.LeadRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo Hilt para Dependency Injection dos Leads
 * Fornece todas as dependências necessárias para o módulo de CRM
 */
@Module
@InstallIn(SingletonComponent::class)
object LeadModule {
    
    /**
     * Fornece LeadDao do database
     */
    @Provides
    @Singleton
    fun provideLeadDao(database: PropertyDatabase): LeadDao {
        return database.leadDao()
    }
    
    /**
     * Fornece LeadRepository implementation
     */
    @Provides
    @Singleton
    fun provideLeadRepository(
        leadDao: LeadDao,
        firestore: FirebaseFirestore,
        storage: FirebaseStorage? = null // Opcional para documentos
    ): LeadRepository {
        return LeadRepositoryImpl(
            leadDao = leadDao,
            firestore = firestore,
            storage = storage
        )
    }
    
    /**
     * Fornece instância do Firebase Firestore
     */
    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance()
    }
    
    /**
     * Fornece instância do Firebase Storage
     * Opcional para este módulo, pois não usamos upload de arquivos nos leads
     */
    @Provides
    @Singleton
    fun provideStorage(): FirebaseStorage? {
        return try {
            FirebaseStorage.getInstance()
        } catch (e: Exception) {
            null // Retorna null se Firebase Storage não estiver configurado
        }
    }
}