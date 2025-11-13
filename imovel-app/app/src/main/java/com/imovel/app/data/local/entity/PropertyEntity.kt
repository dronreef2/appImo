package com.imovel.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.imovel.app.data.local.converter.Converters
import com.imovel.app.domain.model.*

/**
 * Entidade Room para persistência local de imóveis
 * Referência: Imovel.kt (domain/model)
 */
@Entity(tableName = "properties")
@TypeConverters(Converters::class)
data class PropertyEntity(
    
    // ===== IDENTIFICAÇÃO =====
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    
    @ColumnInfo(name = "title")
    val titulo: String,
    
    @ColumnInfo(name = "description")
    val descricao: String,
    
    // ===== TIPO E STATUS =====
    @ColumnInfo(name = "property_type")
    val tipo: PropertyType,
    
    @ColumnInfo(name = "status")
    val status: PropertyStatus,
    
    // ===== LOCALIZAÇÃO =====
    @ColumnInfo(name = "address")
    val endereco: String,
    
    @ColumnInfo(name = "neighborhood")
    val bairro: String,
    
    @ColumnInfo(name = "city")
    val cidade: String,
    
    @ColumnInfo(name = "state")
    val estado: String,
    
    @ColumnInfo(name = "zip_code")
    val cep: String,
    
    @ColumnInfo(name = "latitude")
    val latitude: Double,
    
    @ColumnInfo(name = "longitude")
    val longitude: Double,
    
    // ===== DIMENSÕES =====
    @ColumnInfo(name = "area_total")
    val areaTotal: Double,
    
    @ColumnInfo(name = "area_built")
    val areaConstruida: Double,
    
    @ColumnInfo(name = "bedrooms")
    val quartos: Int,
    
    @ColumnInfo(name = "bathrooms")
    val banheiros: Int,
    
    @ColumnInfo(name = "suites")
    val suites: Int,
    
    @ColumnInfo(name = "garage_spaces")
    val vagasGaragem: Int,
    
    // ===== PREÇO =====
    @ColumnInfo(name = "price")
    val preco: Double,
    
    @ColumnInfo(name = "condo_fee")
    val taxaCondominio: Double = 0.0,
    
    @ColumnInfo(name = "iptu")
    val iptu: Double = 0.0,
    
    // ===== CARACTERÍSTICAS =====
    @ColumnInfo(name = "features")
    val caracteristicas: List<String> = emptyList(),
    
    @ColumnInfo(name = "amenities")
    val comodidades: List<String> = emptyList(),
    
    @ColumnInfo(name = "furnished")
    val mobiliado: Boolean = false,
    
    @ColumnInfo(name = "pet_friendly")
    val petFriendly: Boolean = false,
    
    @ColumnInfo(name = "smoking_allowed")
    val permiteFumantes: Boolean = false,
    
    // ===== METADADOS =====
    @ColumnInfo(name = "owner")
    val proprietario: String,
    
    @ColumnInfo(name = "owner_phone")
    val telefoneProprietario: String,
    
    @ColumnInfo(name = "owner_email")
    val emailProprietario: String,
    
    @ColumnInfo(name = "created_by")
    val criadoPor: String,
    
    @ColumnInfo(name = "last_updated_by")
    val atualizadoPor: String,
    
    // ===== CONTROLE =====
    @ColumnInfo(name = "created_at")
    val dataCriacao: Long,
    
    @ColumnInfo(name = "updated_at")
    val dataAtualizacao: Long,
    
    @ColumnInfo(name = "views_count")
    val visualizacoes: Int = 0,
    
    @ColumnInfo(name = "is_featured")
    val emDestaque: Boolean = false,
    
    @ColumnInfo(name = "is_active")
    val ativo: Boolean = true,
    
    // ===== SINCRONIZAÇÃO =====
    @ColumnInfo(name = "synced_at")
    val sincronizadoEm: Long = 0L,
    
    @ColumnInfo(name = "sync_status")
    val statusSincronizacao: SyncStatus = SyncStatus.PENDING,
    
    @ColumnInfo(name = "cloud_id")
    val cloudId: String? = null,
    
    // ===== MODO OFFLINE =====
    @ColumnInfo(name = "is_offline_only")
    val apenasOffline: Boolean = false,
    
    @ColumnInfo(name = "offline_changes")
    val mudancasOffline: String? = null, // JSON com mudanças não sincronizadas
    
    // ===== CONTROLE DE VISITAS =====
    @ColumnInfo(name = "last_visit_date")
    val dataUltimaVisita: Long? = null,
    
    @ColumnInfo(name = "visit_notes")
    val notasVisita: String? = null,
    
    @ColumnInfo(name = "availability_schedule")
    val horarioDisponibilidade: Map<String, Any> = emptyMap() // JSON com horários
    
) {
    
    /**
     * Converte de Entity para Domain Model
     */
    fun toDomain(): Property {
        return Property(
            id = id,
            titulo = titulo,
            descricao = descricao,
            tipo = tipo,
            status = status,
            endereco = endereco,
            bairro = bairro,
            cidade = cidade,
            estado = estado,
            cep = cep,
            coordenadas = Coordenadas(lat = latitude, lng = longitude),
            areaTotal = areaTotal,
            areaConstruida = areaConstruida,
            quartos = quartos,
            banheiros = banheiros,
            suites = suites,
            vagasGaragem = vagasGaragem,
            preco = preco,
            taxaCondominio = taxaCondominio,
            iptu = iptu,
            caracteristicas = caracteristicas,
            comodidades = comodidades,
            mobiliado = mobiliado,
            petFriendly = petFriendly,
            permiteFumantes = permiteFumantes,
            proprietario = proprietario,
            telefoneProprietario = telefoneProprietario,
            emailProprietario = emailProprietario,
            criadoPor = criadoPor,
            atualizadoPor = atualizadoPor,
            dataCriacao = dataCriacao,
            dataAtualizacao = dataAtualizacao,
            visualizacoes = visualizacoes,
            emDestaque = emDestaque,
            ativo = ativo,
            sincronizadoEm = sincronizadoEm,
            statusSincronizacao = statusSincronizacao,
            cloudId = cloudId,
            apenasOffline = apenasOffline,
            mudancasOffline = mudancasOffline,
            dataUltimaVisita = dataUltimaVisita,
            notasVisita = notasVisita,
            horarioDisponibilidade = horarioDisponibilidade
        )
    }
    
    companion object {
        /**
         * Converte de Domain Model para Entity
         */
        fun fromDomain(property: Property): PropertyEntity {
            return PropertyEntity(
                id = property.id,
                titulo = property.titulo,
                descricao = property.descricao,
                tipo = property.tipo,
                status = property.status,
                endereco = property.endereco,
                bairro = property.bairro,
                cidade = property.cidade,
                estado = property.estado,
                cep = property.cep,
                latitude = property.coordenadas.lat,
                longitude = property.coordenadas.lng,
                areaTotal = property.areaTotal,
                areaConstruida = property.areaConstruida,
                quartos = property.quartos,
                banheiros = property.banheiros,
                suites = property.suites,
                vagasGaragem = property.vagasGaragem,
                preco = property.preco,
                taxaCondominio = property.taxaCondominio,
                iptu = property.iptu,
                caracteristicas = property.caracteristicas,
                comodidades = property.comodidades,
                mobiliado = property.mobiliado,
                petFriendly = property.petFriendly,
                permiteFumantes = property.permiteFumantes,
                proprietario = property.proprietario,
                telefoneProprietario = property.telefoneProprietario,
                emailProprietario = property.emailProprietario,
                criadoPor = property.criadoPor,
                atualizadoPor = property.atualizadoPor,
                dataCriacao = property.dataCriacao,
                dataAtualizacao = property.dataAtualizacao,
                visualizacoes = property.visualizacoes,
                emDestaque = property.emDestaque,
                ativo = property.ativo,
                sincronizadoEm = property.sincronizadoEm,
                statusSincronizacao = property.statusSincronizacao,
                cloudId = property.cloudId,
                apenasOffline = property.apenasOffline,
                mudancasOffline = property.mudancasOffline,
                dataUltimaVisita = property.dataUltimaVisita,
                notasVisita = property.notasVisita,
                horarioDisponibilidade = property.horarioDisponibilidade
            )
        }
    }
}

/**
 * Status de sincronização entre local e cloud
 */
enum class SyncStatus(val displayName: String) {
    PENDING("Pendente"),
    SYNCING("Sincronizando"),
    SYNCED("Sincronizado"),
    CONFLICT("Conflito"),
    ERROR("Erro"),
    OFFLINE_ONLY("Apenas Offline")
}

/**
 * Converte Entity para Domain Model com foto
 */
fun PropertyEntity.toDomainWithPhotos(photos: List<PropertyPhotoEntity>): Property {
    val property = this.toDomain()
    return property.copy(
        fotos = photos.map { it.toDomain() }
    )
}