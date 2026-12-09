package com.example.rcarpremium

import java.text.Normalizer
import java.util.Locale

/** Motor de busca independente de Android: tolera acentos, espaços e códigos. */
object OfertasBusca {
    private fun normalizar(texto: String): String = Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .trim()

    fun corresponde(termo: String, campos: List<String>): Boolean {
        val tokens = normalizar(termo).split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        val indice = campos.joinToString(" ") { normalizar(it) }
        return tokens.all { indice.contains(it) }
    }
}
