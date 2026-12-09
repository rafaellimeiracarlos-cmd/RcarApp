package com.example.rcarpremium

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

/** Endereços separados por cliente. Dados legados compartilhados não são migrados automaticamente. */
object EnderecoPreferences {
    private fun fileName(email: String): String {
        val hex = MessageDigest.getInstance("SHA-256")
            .digest(email.trim().lowercase().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "rcar_enderecos_cliente_${hex.take(32)}"
    }

    fun of(context: Context): SharedPreferences {
        val email = SessaoRcar.atual(context)?.email ?: RcarLocalStore.currentEmail(context)
        return context.getSharedPreferences(fileName(email ?: "SEM_SESSAO"), Context.MODE_PRIVATE)
    }

    fun excluir(context: Context, email: String): Boolean =
        context.getSharedPreferences(fileName(email), Context.MODE_PRIVATE).edit().clear().commit()
}
