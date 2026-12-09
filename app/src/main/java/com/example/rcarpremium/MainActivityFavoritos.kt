package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Produtos favoritos da conta conectada. */
class MainActivityFavoritos : RcarBaseActivity() {
    private lateinit var content: LinearLayout
    private val orange = Color.rgb(255, 122, 0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(10, 11, 13))
            setPadding(dp(16), dp(14), dp(16), dp(22))
        }
        val back = TextView(this).apply {
            text = "‹  Voltar à loja"
            textSize = 17f
            setTextColor(Color.WHITE)
            setOnClickListener { finish() }
            setPadding(dp(8), dp(8), dp(8), dp(14))
        }
        root.addView(back)
        root.addView(label("♥  Meus favoritos", 26f, orange, true))
        root.addView(label("Seus produtos salvos para consultar depois.", 13f, Color.LTGRAY, false).apply { setPadding(0, dp(6), 0, dp(14)) })
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) refresh()
    }

    private fun refresh() {
        content.removeAllViews()
        if (SessaoRcar.atual(this) == null) {
            showMessage("Entre em sua conta para salvar seus produtos preferidos.")
            content.addView(action("Fazer login") { startActivity(Intent(this, MainActivity::class.java)) })
            return
        }
        val products = AdminLocalStore.products(this)
        val favorites = FavoritosStore.list(this)
        if (favorites.isEmpty()) {
            showMessage("Você ainda não adicionou nenhum produto aos favoritos.")
            content.addView(action("Explorar produtos") { startActivity(Intent(this, MainActivityListaProdutos::class.java)) })
            return
        }
        favorites.forEach { name ->
            val product = products.firstOrNull { it.nome.equals(name, true) }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(24, 25, 29))
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), Color.rgb(96, 54, 18))
                }
            }
            card.addView(label(product?.nome ?: name, 17f, Color.WHITE, true))
            val active = product != null && product.ativo && product.anuncioAtivo && product.estoque > 0
            card.addView(label(if (active) "${product!!.categoria} • R$ %.2f".format(java.util.Locale("pt", "BR"), AdminLocalStore.promotionalPrice(this, product))
                else "Indisponível no momento", 13f, if (active) orange else Color.LTGRAY, false))
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(action("Ver produto") {
                if (active) startActivity(Intent(this, MainActivityVerProdutos::class.java).putExtra("PRODUTO_NOME", name))
                else Toast.makeText(this, "Este produto não está disponível no momento.", Toast.LENGTH_SHORT).show()
            }, LinearLayout.LayoutParams(0, dp(46), 1f))
            row.addView(action("Remover ♥") { FavoritosStore.toggle(this, name); refresh() }, LinearLayout.LayoutParams(0, dp(46), 1f))
            card.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
            content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
    }

    private fun showMessage(msg: String) = content.addView(label(msg, 14f, Color.LTGRAY, false).apply { setPadding(0, dp(20), 0, dp(14)) })
    private fun action(text: String, onClick: () -> Unit): Button = Button(this).apply {
        this.text = text
        isAllCaps = false
        setTextColor(Color.WHITE)
        setOnClickListener { onClick() }
        backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(255, 122, 0))
    }
    private fun label(s: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun dp(value: Int): Int = (resources.displayMetrics.density * value).toInt()
}
