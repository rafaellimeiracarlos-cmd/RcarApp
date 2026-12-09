package com.example.rcarpremium

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Testes de regras puras; não substituem testes de interface com o Android Studio. */
class RcarRhFinanceiroParserTest {
    @Test fun converterValoresBrasileirosEmCentavos() {
        assertEquals(15000L, RcarRhFinanceiroStore.valorEmCentavos("150,00"))
        assertEquals(123456L, RcarRhFinanceiroStore.valorEmCentavos("1.234,56"))
        assertEquals(305L, RcarRhFinanceiroStore.valorEmCentavos("3,05"))
    }

    @Test fun recusarValoresInvalidos() {
        assertNull(RcarRhFinanceiroStore.valorEmCentavos(""))
        assertNull(RcarRhFinanceiroStore.valorEmCentavos("0"))
        assertNull(RcarRhFinanceiroStore.valorEmCentavos("-10,00"))
        assertNull(RcarRhFinanceiroStore.valorEmCentavos("2,999"))
    }
}
