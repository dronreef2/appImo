package com.imobiliario.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Modelo de domínio para Imóvel
 */
@Parcelize
data class Imovel(
    val id: String = "",
    val tipo: TipoImovel = TipoImovel.APARTAMENTO,
    val finalidade: Finalidade = Finalidade.VENDA,
    val endereco: Endereco = Endereco(),
    val caracteristicas: Caracteristicas = Caracteristicas(),
    val valores: Valores = Valores(),
    val descricao: String = "",
    val fotos: List<String> = emptyList(),
    val videoUrl: String? = null,
    val tour360Url: String? = null,
    val status: StatusImovel = StatusImovel.DISPONIVEL,
    val proprietarioId: String = "",
    val corretorId: String = "",
    val criadoEm: Long = System.currentTimeMillis(),
    val atualizadoEm: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class Endereco(
    val cep: String = "",
    val logradouro: String = "",
    val numero: String = "",
    val complemento: String = "",
    val bairro: String = "",
    val cidade: String = "",
    val estado: String = "",
    val pais: String = "Brasil",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
) : Parcelable

@Parcelize
data class Caracteristicas(
    val areaTotal: Double = 0.0,
    val areaUtil: Double = 0.0,
    val quartos: Int = 0,
    val suites: Int = 0,
    val banheiros: Int = 0,
    val vagas: Int = 0,
    val andar: Int? = null,
    val mobiliado: Boolean = false,
    val aceitaPet: Boolean = false
) : Parcelable

@Parcelize
data class Valores(
    val precoVenda: Double = 0.0,
    val condominio: Double = 0.0,
    val iptu: Double = 0.0
) : Parcelable

enum class TipoImovel {
    APARTAMENTO,
    CASA,
    TERRENO,
    COMERCIAL,
    RURAL,
    STUDIO,
    COBERTURA,
    KITNET
}

enum class Finalidade {
    VENDA,
    ALUGUEL,
    TEMPORADA
}

enum class StatusImovel {
    DISPONIVEL,
    RESERVADO,
    VENDIDO,
    INATIVO
}
