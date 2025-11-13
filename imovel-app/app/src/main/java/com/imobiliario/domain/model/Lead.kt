package com.imobiliario.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Modelo de domínio para Lead
 */
@Parcelize
data class Lead(
    val id: String = "",
    val nome: String = "",
    val email: String = "",
    val telefone: String = "",
    val orcamento: Double = 0.0,
    val preferencias: Preferencias = Preferencias(),
    val origem: OrigemLead = OrigemLead.MANUAL,
    val status: StatusLead = StatusLead.NOVO,
    val score: Int = 0,
    val imoveisInteresse: List<String> = emptyList(),
    val observacoes: String = "",
    val corretorId: String = "",
    val proximoFollowUp: Long? = null,
    val criadoEm: Long = System.currentTimeMillis(),
    val atualizadoEm: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class Preferencias(
    val tipoImovel: List<TipoImovel> = emptyList(),
    val finalidade: Finalidade = Finalidade.VENDA,
    val minQuartos: Int = 0,
    val minVagas: Int = 0,
    val cidades: List<String> = emptyList(),
    val bairros: List<String> = emptyList()
) : Parcelable

enum class OrigemLead {
    MANUAL,
    SITE,
    PORTAL_VIVAREAL,
    PORTAL_ZAP,
    PORTAL_OLX,
    FACEBOOK,
    INSTAGRAM,
    INDICACAO,
    OUTROS
}

enum class StatusLead {
    NOVO,
    CONTATO,
    QUALIFICADO,
    VISITA_AGENDADA,
    VISITA_REALIZADA,
    PROPOSTA,
    NEGOCIACAO,
    FECHADO,
    PERDIDO
}

/**
 * Interação com o lead (histórico)
 */
@Parcelize
data class Interacao(
    val id: String = "",
    val leadId: String = "",
    val tipo: TipoInteracao = TipoInteracao.LIGACAO,
    val descricao: String = "",
    val usuarioId: String = "",
    val dataHora: Long = System.currentTimeMillis()
) : Parcelable

enum class TipoInteracao {
    LIGACAO,
    EMAIL,
    WHATSAPP,
    VISITA,
    PROPOSTA,
    REUNIAO,
    OUTROS
}
