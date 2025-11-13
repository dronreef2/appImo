package com.imobiliario.di

import com.imobiliario.domain.repository.AppMetricsRepository
import com.imobiliario.data.repository.AppMetricsRepositoryImpl
import com.imovel.app.domain.repository.PropertyRepository
import com.imovel.app.domain.repository.LeadRepository
import com.imovel.domain.repository.OpportunityRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo Hilt para dependency injection das métricas do app
 */
@Module
@InstallIn(SingletonComponent::class)
object AppMetricsModule {

    @Provides
    @Singleton
    fun provideAppMetricsRepository(
        propertyRepository: PropertyRepository,
        leadRepository: LeadRepository,
        opportunityRepository: OpportunityRepository
    ): AppMetricsRepository {
        return AppMetricsRepositoryImpl(
            propertyRepository = propertyRepository,
            leadRepository = leadRepository,
            opportunityRepository = opportunityRepository
        )
    }
}