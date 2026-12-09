package com.example.rcarpremium

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object RcarLocalStore {
    private const val PREFS = "rcarpremium_app"
    private const val CART = "cart"  // chave legada usada somente na migração
    private const val CART_PREFIX = "cart_user_"

    private fun cartKey(context: Context): String? = currentEmail(context)
        ?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let { CART_PREFIX + it }

    private fun cartForCurrentUser(context: Context): String? {
        val key = cartKey(context) ?: return null
        val data = prefs(context)
        // Migra o carrinho das versões anteriores uma vez, evitando compartilhá-lo entre contas.
        if (!data.contains(key) && data.contains(CART)) {
            data.edit().putString(key, data.getString(CART, "[]")).remove(CART).apply()
        }
        return key
    }
    private const val EMAIL = "session_email"
    private const val SESSION_REVOKED = "session_revoked"

    // Controle dedicado para autenticação. Não utiliza o histórico de acessos,
    // que pode ser atualizado por telas antigas ou restaurado do backup.
    private const val AUTH_PREFS = "rcar_auth_guard"
    private const val AUTH_EMAIL = "authenticated_email"
    private const val AUTH_REVOKED = "revoked"
    private const val AUTH_INITIALIZED = "initialized"

    /**
     * Só o fluxo que verificou a senha deve chamar login().
     * A gravação ocorre de forma síncrona para que a próxima Activity veja
     * a mesma sessão; contas, pedidos e carrinhos ficam em outros campos.
     */
    @Synchronized
    fun login(context: Context, email: String): Boolean {
        if (!BuildConfig.ALLOW_LOCAL_ACCOUNTS) return false
        val normalized = email.trim().lowercase(java.util.Locale.ROOT)
        if (normalized.isBlank()) return false
        CompraTesteCeoStore.encerrar(context)
        val app = prefs(context)
        val guard = authPrefs(context)
        val oldSaved = app.edit()
            .putString(EMAIL, normalized)
            .putBoolean(SESSION_REVOKED, false)
            .commit()
        if (!oldSaved) return false
        val authSaved = guard.edit()
            .putBoolean(AUTH_INITIALIZED, true)
            .putString(AUTH_EMAIL, normalized)
            .putBoolean(AUTH_REVOKED, false)
            .commit()
        if (!authSaved) {
            app.edit().putBoolean(SESSION_REVOKED, true).remove(EMAIL).commit()
            return false
        }
        return currentEmail(context) == normalized
    }

    /**
     * Revoga a sessão ANTES de navegar para a loja. A preferência independente
     * evita que uma cópia legada de session_email faça o cabeçalho mostrar PERFIL.
     * Não apaga cadastros, compras, carrinhos ou endereços.
     */
    @Synchronized
    fun logout(context: Context): Boolean {
        val guardSaved = authPrefs(context).edit()
            .putBoolean(AUTH_INITIALIZED, true)
            .putBoolean(AUTH_REVOKED, true)
            .remove(AUTH_EMAIL)
            .commit()
        val legacySaved = prefs(context).edit()
            .putBoolean(SESSION_REVOKED, true)
            .remove(EMAIL)
            .commit()
        runCatching { CompraTesteCeoStore.encerrar(context) }
        runCatching { MarketplaceRemoteApi.limparSessao() }
        return (guardSaved || legacySaved) && currentEmail(context) == null
    }

    /**
     * Consulta SEMPRE a revogação no armazenamento independente. Assim até uma
     * tela recriada pelo Android não consegue reativar o e-mail antigo.
     * Uma sessão de versões anteriores só é aceita antes do primeiro logout.
     */
    fun currentEmail(context: Context): String? {
        if (!BuildConfig.ALLOW_LOCAL_ACCOUNTS) return null
        val guard = authPrefs(context)
        if (guard.getBoolean(AUTH_REVOKED, false)) return null
        val legacy = prefs(context)
        if (legacy.getBoolean(SESSION_REVOKED, false)) return null
        val rawEmail = if (guard.getBoolean(AUTH_INITIALIZED, false)) {
            guard.getString(AUTH_EMAIL, null)
        } else legacy.getString(EMAIL, null)
        return rawEmail?.trim()?.lowercase(java.util.Locale.ROOT)?.takeIf { it.isNotBlank() }
    }

    /** Útil para verificar, sem dados pessoais, se o logout foi efetivado. */
    fun sessaoRevogada(context: Context): Boolean =
        authPrefs(context).getBoolean(AUTH_REVOKED, false) ||
            prefs(context).getBoolean(SESSION_REVOKED, false)

    private fun authPrefs(context: Context) =
        context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE)

    fun cart(context: Context): MutableList<ProdutoItem> {
        if (CompraTesteCeoStore.ativo(context)) return CompraTesteCeoStore.carrinho(context)
        val key = cartForCurrentUser(context) ?: return mutableListOf()
        val raw = prefs(context).getString(key, null) ?: return mutableListOf()
        return try {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ProdutoItem(o.getString("nome"), o.getDouble("preco"), o.getInt("qtd"), R.drawable.pecasautomotiva)
            }
        } catch (_: Exception) { mutableListOf() }
    }

    fun saveCart(context: Context, items: List<ProdutoItem>) {
        if (CompraTesteCeoStore.ativo(context)) {
            CompraTesteCeoStore.salvarCarrinho(context, items)
            return
        }
        val arr = JSONArray()
        items.forEach { p -> arr.put(JSONObject().apply { put("nome", p.nome); put("preco", p.preco); put("qtd", p.quantidade) }) }
        cartForCurrentUser(context)?.let { key -> prefs(context).edit().putString(key, arr.toString()).apply() }
        if (items.isNotEmpty()) AnalyticsLocalStore.recordCartState(context, items)
    }

    fun addToCart(context: Context, product: ProdutoItem) {
        if (CompraTesteCeoStore.ativo(context)) {
            CompraTesteCeoStore.adicionar(context, product)
            return
        }
        val items = cart(context)
        val existing = items.firstOrNull { it.nome == product.nome }
        if (existing != null) existing.quantidade += product.quantidade else items.add(product.copy())
        saveCart(context, items)
    }

    fun clearCart(context: Context) {
        if (CompraTesteCeoStore.ativo(context)) CompraTesteCeoStore.limparCarrinho(context)
        else cartForCurrentUser(context)?.let { key -> prefs(context).edit().remove(key).apply() }
    }
    fun total(context: Context) = cart(context).sumOf { it.preco * it.quantidade }
    fun count(context: Context) = cart(context).sumOf { it.quantidade }

    val catalog = listOf(
        ProdutoItem("Pastilha de Freio RCar", 150.00, 1, R.drawable.pecasautomotiva),
        ProdutoItem("Óleo Sintético 5W30", 45.90, 1, R.drawable.pecasautomotiva),
        ProdutoItem("Amortecedor Dianteiro Premium", 159.90, 1, R.drawable.pecasautomotiva),
        ProdutoItem("Kit Suspensão RCar", 349.90, 1, R.drawable.pecasautomotiva),
        ProdutoItem("Filtro de Óleo Premium", 39.90, 1, R.drawable.pecasautomotiva)
    )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
