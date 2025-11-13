package com.imovel.app.data.local.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.imovel.app.data.local.converter.Converters
import com.imovel.app.data.local.dao.LeadDao
import com.imovel.app.data.local.dao.PropertyDao
import com.imovel.app.data.local.dao.PropertyPhotoDao
import com.imovel.app.data.local.entity.InteractionEntity
import com.imovel.app.data.local.entity.LeadEntity
import com.imovel.app.data.local.entity.PropertyEntity
import com.imovel.app.data.local.entity.PropertyPhotoEntity
import com.imovel.app.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Database Room para persistência local de imóveis e CRM
 * 
 * Configurações:
 * - version: 3 (incrementado para incluir leads)
 * - exportSchema: true (para migrações)
 * - fallbackToDestructiveMigration: true (em desenvolvimento)
 * 
 * Entidades:
 * - PropertyEntity: Imóveis
 * - PropertyPhotoEntity: Fotos dos imóveis
 * - LeadEntity: Leads do CRM
 * - InteractionEntity: Histórico de interações
 */
@Database(
    entities = [
        PropertyEntity::class,
        PropertyPhotoEntity::class,
        LeadEntity::class,
        InteractionEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class PropertyDatabase : RoomDatabase() {
    
    /**
     * DAO de imóveis
     */
    abstract fun propertyDao(): PropertyDao
    
    /**
     * DAO de fotos
     */
    abstract fun propertyPhotoDao(): PropertyPhotoDao
    
    /**
     * DAO de leads
     */
    abstract fun leadDao(): LeadDao
    
    companion object {
        const val DATABASE_NAME = "imovel_property_database"
    }
}

/**
 * Callback para inicialização do database
 * Executa operações de setup quando o database é criado pela primeira vez
 */
@Singleton
class PropertyDatabaseCallback @Inject constructor() : RoomDatabase.Callback() {
    
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        
        // Popula dados iniciais se necessário
        // Em produção, isso seria feito via migration ou seed data
        populateInitialData(db)
    }
    
    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        // Executa operações quando o database é aberto
        performMaintenanceTasks(db)
    }
    
    /**
     * Popula dados iniciais para demonstração
     */
    private fun populateInitialData(db: SupportSQLiteDatabase) {
        try {
            // Exemplo de imóvel demo - removido por enquanto para evitar dados desnecessários
            // Em produção, isso seria implementado via Seed Data ou Migration
            
            println("PropertyDatabase: Database created and initialized")
        } catch (e: Exception) {
            println("PropertyDatabase: Error during initial data population: ${e.message}")
        }
    }
    
    /**
     * Executa tarefas de manutenção periódicas
     */
    private fun performMaintenanceTasks(db: SupportSQLiteDatabase) {
        try {
            // Limpeza de dados antigos (mais de 30 dias)
            val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            
            // Remove imóveis deletados há mais de 30 dias
            db.execSQL("""
                DELETE FROM properties 
                WHERE is_active = 0 
                AND updated_at < $thirtyDaysAgo
            """)
            
            // Remove leads perdidos muito antigos (mais de 1 ano)
            val oneYearAgo = System.currentTimeMillis() - (365L * 24 * 60 * 60 * 1000)
            db.execSQL("""
                DELETE FROM leads 
                WHERE status = 'PERDIDO' 
                AND updated_at < $oneYearAgo
            """)
            
            // Remove interações órfãs (sem lead correspondente)
            db.execSQL("""
                DELETE FROM interactions 
                WHERE lead_id NOT IN (
                    SELECT id FROM leads WHERE is_active = 1
                )
            """)
            
            // Otimiza o database
            db.execSQL("VACUUM")
            db.execSQL("ANALYZE")
            
            println("PropertyDatabase: Maintenance tasks completed")
        } catch (e: Exception) {
            println("PropertyDatabase: Error during maintenance tasks: ${e.message}")
        }
    }
}

/**
 * Função de extensão para obter instância do database
 */
fun getPropertyDatabase(): PropertyDatabase {
    // Esta função seria implementada com Hilt ou outro DI
    // Por enquanto é um placeholder
    throw NotImplementedError("Use Hilt dependency injection to get PropertyDatabase instance")
}