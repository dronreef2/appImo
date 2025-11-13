package com.imovel.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.imovel.app.data.local.converter.Converters
import com.imovel.app.domain.model.PropertyPhoto

/**
 * Entidade Room para persistência local de fotos dos imóveis
 */
@Entity(
    tableName = "property_photos",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = PropertyEntity::class,
            parentColumns = ["id"],
            childColumns = ["property_id"],
            onDelete = androidx.room.ForeignKey.CASCADE
        )
    ]
)
@TypeConverters(Converters::class)
data class PropertyPhotoEntity(
    
    // ===== IDENTIFICAÇÃO =====
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    
    @ColumnInfo(name = "property_id")
    val propertyId: String,
    
    // ===== ARQUIVO =====
    @ColumnInfo(name = "file_name")
    val nomeArquivo: String,
    
    @ColumnInfo(name = "file_path_local")
    val caminhoArquivoLocal: String,
    
    @ColumnInfo(name = "file_path_cloud")
    val caminhoArquivoCloud: String? = null,
    
    @ColumnInfo(name = "file_size")
    val tamanhoArquivo: Long,
    
    @ColumnInfo(name = "mime_type")
    val tipoMime: String,
    
    // ===== DIMENSÕES E QUALIDADE =====
    @ColumnInfo(name = "width")
    val largura: Int,
    
    @ColumnInfo(name = "height")
    val altura: Int,
    
    @ColumnInfo(name = "quality")
    val qualidade: Int, // 0-100
    
    @ColumnInfo(name = "is_compressed")
    val comprimido: Boolean = false,
    
    // ===== THUMBNAIL =====
    @ColumnInfo(name = "thumbnail_path")
    val caminhoThumbnail: String? = null,
    
    @ColumnInfo(name = "thumbnail_size")
    val tamanhoThumbnail: Long = 0,
    
    // ===== DESCRIÇÃO E METADADOS =====
    @ColumnInfo(name = "description")
    val descricao: String? = null,
    
    @ColumnInfo(name = "order_index")
    val ordemExibicao: Int = 0,
    
    @ColumnInfo(name = "is_cover")
    val capa: Boolean = false,
    
    @ColumnInfo(name = "is_360")
    val foto360: Boolean = false,
    
    // ===== PROCESSAMENTO =====
    @ColumnInfo(name = "is_processing")
    val processando: Boolean = false,
    
    @ColumnInfo(name = "processing_status")
    val statusProcessamento: PhotoProcessingStatus = PhotoProcessingStatus.PENDING,
    
    @ColumnInfo(name = "processing_error")
    val erroProcessamento: String? = null,
    
    // ===== SINCRONIZAÇÃO =====
    @ColumnInfo(name = "uploaded_at")
    val enviadoEm: Long = 0L,
    
    @ColumnInfo(name = "synced_at")
    val sincronizadoEm: Long = 0L,
    
    @ColumnInfo(name = "sync_status")
    val statusSincronizacao: SyncStatus = SyncStatus.PENDING,
    
    @ColumnInfo(name = "cloud_url")
    val urlCloud: String? = null,
    
    // ===== METADADOS EXIF =====
    @ColumnInfo(name = "capture_date")
    val dataCaptura: Long? = null,
    
    @ColumnInfo(name = "location_lat")
    val latitudeCaptura: Double? = null,
    
    @ColumnInfo(name = "location_lng")
    val longitudeCaptura: Double? = null,
    
    @ColumnInfo(name = "camera_info")
    val infoCamera: String? = null,
    
    // ===== CONTROLE =====
    @ColumnInfo(name = "created_at")
    val dataCriacao: Long,
    
    @ColumnInfo(name = "updated_at")
    val dataAtualizacao: Long,
    
    @ColumnInfo(name = "is_deleted")
    val deletado: Boolean = false,
    
    @ColumnInfo(name = "deleted_at")
    val dataDelecao: Long? = null
    
) {
    
    /**
     * Converte de Entity para Domain Model
     */
    fun toDomain(): PropertyPhoto {
        return PropertyPhoto(
            id = id,
            propertyId = propertyId,
            nomeArquivo = nomeArquivo,
            caminhoArquivoLocal = caminhoArquivoLocal,
            caminhoArquivoCloud = caminhoArquivoCloud,
            tamanhoArquivo = tamanhoArquivo,
            tipoMime = tipoMime,
            largura = largura,
            altura = altura,
            qualidade = qualidade,
            comprimido = comprimido,
            caminhoThumbnail = caminhoThumbnail,
            tamanhoThumbnail = tamanhoThumbnail,
            descricao = descricao,
            ordemExibicao = ordemExibicao,
            capa = capa,
            foto360 = foto360,
            processando = processando,
            statusProcessamento = statusProcessamento,
            erroProcessamento = erroProcessamento,
            enviadoEm = enviadoEm,
            sincronizadoEm = sincronizadoEm,
            statusSincronizacao = statusSincronizacao,
            urlCloud = urlCloud,
            dataCaptura = dataCaptura,
            latitudeCaptura = latitudeCaptura,
            longitudeCaptura = longitudeCaptura,
            infoCamera = infoCamera,
            dataCriacao = dataCriacao,
            dataAtualizacao = dataAtualizacao,
            deletado = deletado,
            dataDelecao = dataDelecao
        )
    }
    
    companion object {
        /**
         * Converte de Domain Model para Entity
         */
        fun fromDomain(photo: PropertyPhoto): PropertyPhotoEntity {
            return PropertyPhotoEntity(
                id = photo.id,
                propertyId = photo.propertyId,
                nomeArquivo = photo.nomeArquivo,
                caminhoArquivoLocal = photo.caminhoArquivoLocal,
                caminhoArquivoCloud = photo.caminhoArquivoCloud,
                tamanhoArquivo = photo.tamanhoArquivo,
                tipoMime = photo.tipoMime,
                largura = photo.largura,
                altura = photo.altura,
                qualidade = photo.qualidade,
                comprimido = photo.comprimido,
                caminhoThumbnail = photo.caminhoThumbnail,
                tamanhoThumbnail = photo.tamanhoThumbnail,
                descricao = photo.descricao,
                ordemExibicao = photo.ordemExibicao,
                capa = photo.capa,
                foto360 = photo.foto360,
                processando = photo.processando,
                statusProcessamento = photo.statusProcessamento,
                erroProcessamento = photo.erroProcessamento,
                enviadoEm = photo.enviadoEm,
                sincronizadoEm = photo.sincronizadoEm,
                statusSincronizacao = photo.statusSincronizacao,
                urlCloud = photo.urlCloud,
                dataCaptura = photo.dataCaptura,
                latitudeCaptura = photo.latitudeCaptura,
                longitudeCaptura = photo.longitudeCaptura,
                infoCamera = photo.infoCamera,
                dataCriacao = photo.dataCriacao,
                dataAtualizacao = photo.dataAtualizacao,
                deletado = photo.deletado,
                dataDelecao = photo.dataDelecao
            )
        }
    }
}

/**
 * Status de processamento da foto
 */
enum class PhotoProcessingStatus(val displayName: String) {
    PENDING("Pendente"),
    UPLOADING("Enviando"),
    COMPRESSING("Comprimindo"),
    GENERATING_THUMBNAIL("Gerando Thumbnail"),
    SYNCING("Sincronizando"),
    COMPLETED("Concluído"),
    ERROR("Erro"),
    CANCELLED("Cancelado")
}