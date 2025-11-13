package com.imobiliario.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Modelo de domínio para Usuário
 */
@Parcelize
data class Usuario(
    val id: String = "",
    val nome: String = "",
    val email: String = "",
    val telefone: String = "",
    val creci: String? = null,
    val fotoUrl: String? = null,
    val role: UserRole = UserRole.CORRETOR,
    val criadoEm: Long = System.currentTimeMillis(),
    val atualizadoEm: Long = System.currentTimeMillis()
) : Parcelable

enum class UserRole {
    CORRETOR,
    GERENTE,
    ADMIN
}
