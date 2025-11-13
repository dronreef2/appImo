package com.imovel.app.di

import android.content.Context
import androidx.room.Room
import com.imovel.app.data.local.dao.PropertyDao
import com.imovel.app.data.local.dao.PropertyPhotoDao
import com.imovel.app.data.local.database.PropertyDatabase
import com.imovel.app.data.repository.PropertyRepositoryImpl
import com.imovel.app.domain.repository.PropertyRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

/**
 * Módulo Hilt para dependências do módulo de imóveis
 * Gerencia DI (Dependency Injection) para Room, Repository, DAOs, etc.
 */
@Module
@InstallIn(SingletonComponent::class)
object PropertyModule {
    
    /**
     * Fornece instância do Room Database
     */
    @Provides
    @Singleton
    fun providePropertyDatabase(@ApplicationContext context: Context): PropertyDatabase {
        return Room.databaseBuilder(
            context,
            PropertyDatabase::class.java,
            "imovel_property_database"
        )
        .fallbackToDestructiveMigration() // Em produção, implementar migrações adequadas
        .build()
    }
    
    /**
     * Fornece DAO de imóveis
     */
    @Provides
    fun providePropertyDao(database: PropertyDatabase): PropertyDao {
        return database.propertyDao()
    }
    
    /**
     * Fornece DAO de fotos
     */
    @Provides
    fun providePropertyPhotoDao(database: PropertyDatabase): PropertyPhotoDao {
        return database.propertyPhotoDao()
    }
    
    /**
     * Fornece Repository de imóveis
     */
    @Provides
    @Singleton
    fun providePropertyRepository(
        @ApplicationContext context: Context,
        propertyDao: PropertyDao,
        photoDao: PropertyPhotoDao,
        ioDispatcher: CoroutineDispatcher
    ): PropertyRepository {
        return PropertyRepositoryImpl(
            context = context,
            propertyDao = propertyDao,
            photoDao = photoDao,
            firebaseAuth = com.google.firebase.auth.FirebaseAuth.getInstance(),
            firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance(),
            storage = com.google.firebase.storage.FirebaseStorage.getInstance(),
            ioDispatcher = ioDispatcher
        )
    }
    
    /**
     * Fornece Coroutine Dispatcher para I/O
     */
    @Provides
    fun provideIoDispatcher(): CoroutineDispatcher {
        return Dispatchers.IO
    }
}

/**
 * Extensão para PropertyDatabase
 */
fun PropertyDatabase.propertyDao(): com.imovel.app.data.local.dao.PropertyDao {
    return this.propertyDao()
}

fun PropertyDatabase.propertyPhotoDao(): com.imovel.app.data.local.dao.PropertyPhotoDao {
    return this.propertyPhotoDao()
}