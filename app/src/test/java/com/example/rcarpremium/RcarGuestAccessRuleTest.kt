package com.example.rcarpremium

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RcarGuestAccessRuleTest {
    @Test fun visitantePrecisaLoginParaPedidosPerfilECarrinho() {
        for (tela in listOf("pedidos", "perfil", "carrinho")) {
            assertTrue(RcarGuestAccessRule.precisaLogin(tela, false))
        }
    }

    @Test fun inicioECategoriasContinuamPublicos() {
        for (tela in listOf("inicio", "categorias")) {
            assertFalse(RcarGuestAccessRule.precisaLogin(tela, false))
        }
    }

    @Test fun contaConectadaPodeSeguir() {
        for (tela in listOf("pedidos", "perfil", "carrinho")) {
            assertFalse(RcarGuestAccessRule.precisaLogin(tela, true))
        }
    }
}
