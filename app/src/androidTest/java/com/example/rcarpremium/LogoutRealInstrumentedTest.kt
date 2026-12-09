package com.example.rcarpremium

import android.content.Context
import android.content.Intent
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Executar em emulador de testes. Restaura a sessão que existia antes da prova. */
@RunWith(AndroidJUnit4::class)
class LogoutRealInstrumentedTest {

    @Test
    fun logoutDoPerfilDeveAbrirLojaComFacaLogin() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val original = RcarLocalStore.currentEmail(context)
        try {
            UsuarioLocalRepository(context) // inicializa a conta de demonstração no emulador
            assertTrue(RcarLocalStore.login(context, UsuarioLocalRepository.DEV_EMAIL))
            assertNotNull(SessaoRcar.atual(context))

            val intent = Intent(context, MainActivityPerfilInterno::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            instrumentation.startActivitySync(intent)
            instrumentation.waitForIdleSync()
            onView(withText("Sair da conta")).perform(click())
            onView(withId(R.id.btnIrLogin)).check(matches(withText("FAÇA LOGIN")))
            onView(withId(R.id.btnIrCadastro)).check(matches(withText("CADASTRO")))
            assertNull(RcarLocalStore.currentEmail(context))
            assertNull(SessaoRcar.atual(context))
            assertTrue(RcarLocalStore.sessaoRevogada(context))
        } finally {
            restaurar(context, original)
        }
    }

    @Test
    fun emailAntigoNaoPodeReativarSessaoRevogada() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val original = RcarLocalStore.currentEmail(context)
        val emailTeste = "teste.logout.rcarpremium@example.invalid"
        try {
            assertTrue(RcarLocalStore.login(context, emailTeste))
            assertEquals(emailTeste, RcarLocalStore.currentEmail(context))
            assertTrue(RcarLocalStore.logout(context))
            // Simula armazenamento legado desatualizado tentando voltar com sessão antiga.
            context.getSharedPreferences("rcarpremium_app", Context.MODE_PRIVATE).edit()
                .putString("session_email", emailTeste)
                .putBoolean("session_revoked", false)
                .commit()
            assertNull(RcarLocalStore.currentEmail(context))
            assertTrue(RcarLocalStore.sessaoRevogada(context))
            assertTrue(RcarLocalStore.login(context, "outra.conta@example.invalid"))
            assertEquals("outra.conta@example.invalid", RcarLocalStore.currentEmail(context))
        } finally {
            restaurar(context, original)
        }
    }

    private fun restaurar(context: Context, email: String?) {
        if (email == null) RcarLocalStore.logout(context)
        else RcarLocalStore.login(context, email)
    }
}
