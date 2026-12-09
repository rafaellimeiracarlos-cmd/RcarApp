package com.example.rcarpremium

/** Política pura de rotas públicas; não modifica o estado de login. */
object RcarGuestAccessRule {
    fun precisaLogin(destino: String, possuiSessao: Boolean): Boolean =
        !possuiSessao && destino in setOf("carrinho", "pedidos", "perfil")
}
