package com.example.rcarpremium

import android.content.Context
import org.json.JSONArray

/** Favoritos por conta ativa, guardados localmente até sincronização com o servidor. */
object FavoritosStore {
    private const val PREFS = "rcar_favoritos_v1"

    private fun key(context: Context): String? = SessaoRcar.atual(context)?.email?.trim()?.lowercase()
        ?.takeIf { it.isNotBlank() }

    fun list(context: Context): List<String> {
        val email = key(context) ?: return emptyList()
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(email, "[]") ?: "[]"
        val json = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        return (0 until json.length()).mapNotNull { i -> json.optString(i).takeIf { it.isNotBlank() } }.distinct()
    }

    fun isFavorite(context: Context, productName: String): Boolean = list(context).any { it.equals(productName.trim(), true) }

    /** Retorna null quando não há sessão; caso contrário, true se foi adicionado. */
    fun toggle(context: Context, productName: String): Boolean? {
        val email = key(context) ?: return null
        val name = productName.trim().takeIf { it.isNotBlank() } ?: return false
        val selected = list(context).toMutableList()
        val found = selected.indexOfFirst { it.equals(name, true) }
        val added = found < 0
        if (added) selected.add(name) else selected.removeAt(found)
        val array = JSONArray()
        selected.forEach { array.put(it) }
        val ok = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(email, array.toString()).commit()
        return if (ok) added else null
    }
}
