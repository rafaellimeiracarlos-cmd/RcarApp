package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import java.text.NumberFormat
import java.util.Locale

/** Gestão administrativa de catálogo. Somente uma sessão CEO/DEV pode atribuir responsáveis. */
class MainActivityProdutosCadastrados : RcarBaseActivity() {
    private enum class Filtro { TODOS, PUBLICADOS, PAUSADOS, OFERTAS, BAIXO_ESTOQUE }

    private val orange = Color.rgb(255, 122, 0)
    private val white = Color.WHITE
    private val muted = Color.rgb(161, 168, 177)
    private val panel = Color.rgb(22, 24, 27)
    private val dark = Color.rgb(10, 11, 13)
    private val divider = Color.rgb(52, 56, 63)
    private val green = Color.rgb(66, 206, 130)
    private val yellow = Color.rgb(255, 194, 85)
    private val money = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    private lateinit var repo: UsuarioLocalRepository
    private lateinit var content: LinearLayout
    private lateinit var searchField: EditText
    private lateinit var filterRow: LinearLayout
    private lateinit var summaryMetrics: LinearLayout
    private var filtro = Filtro.TODOS
    private var search = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = UsuarioLocalRepository(this)
        if (!permitido()) { acessoNegado(); return }
        montarTela()
        atualizarLista()
    }

    override fun onResume() {
        super.onResume()
        if (!::repo.isInitialized) return
        if (!permitido()) { finish(); return }
        if (::content.isInitialized) atualizarLista()
    }

    private fun permitido(): Boolean = SessaoRcar.atual(this)?.let { repo.isCeo(it.email) } == true

    private fun acessoNegado() {
        Toast.makeText(this, "Gestão de produtos exclusiva do CEO ou Analista TI (DEV).", Toast.LENGTH_LONG).show()
        finish()
    }

    private fun montarTela() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(dark)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(Color.rgb(14, 15, 18))
        }
        header.addView(text("‹", 32f, white, true).apply {
            gravity = Gravity.CENTER
            contentDescription = "Voltar ao painel"
            isClickable = true
            isFocusable = true
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(40), dp(48)))
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.imglogo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo RCarPremium"
        }, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(text(if (SessaoRcar.atual(this)?.papel == UsuarioLocalRepository.PAPEL_DEV) "ACESSO DEV" else "ACESSO CEO", 11f, orange, true))
        root.addView(header)

        val scroll = ScrollView(this).apply { clipToPadding = false }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(28))
        }
        body.addView(text("PRODUTOS CADASTRADOS", 24f, orange, true))
        body.addView(text("Controle de catálogo, anúncios, promoções e responsáveis pela operação.", 13f, muted), lp(5))
        summaryMetrics = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(summaryMetrics, lp(16))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("＋  Cadastrar produto", true).apply {
            setOnClickListener { startActivity(Intent(this@MainActivityProdutosCadastrados, MainActivityCadastroProduto::class.java)) }
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(button("▣  Importar NF-e", false).apply {
            setOnClickListener { startActivity(Intent(this@MainActivityProdutosCadastrados, MainActivityImportarNota::class.java)) }
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(9) })
        body.addView(actions, lp(16))

        searchField = EditText(this).apply {
            hint = "Buscar nome, SKU, categoria ou responsável"
            RcarDialogUi.styleInput(this)
            setText(search)
            setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search, 0, 0, 0)
            compoundDrawablePadding = dp(8)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    search = s?.toString().orEmpty()
                    atualizarLista()
                }
            })
        }
        body.addView(searchField, lp(16))

        val tabsScroll = android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tabsScroll.addView(filterRow)
        body.addView(tabsScroll, lp(12))

        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(content, lp(14))
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        atualizarFiltros()
    }

    private fun metricSection(): View {
        val produtos = AdminLocalStore.products(this)
        val ativos = produtos.count { it.ativo && it.anuncioAtivo }
        val pausados = produtos.count { !it.anuncioAtivo }
        val pendentes = produtos.count { it.estoque <= it.estoqueMinimo }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(metric("PRODUTOS", produtos.size.toString()), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(metric("PUBLICADOS", ativos.toString()), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
        row.addView(metric("PAUSADOS", pausados.toString()), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
        row.addView(metric("ESTOQUE BAIXO", pendentes.toString()), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
        return row
    }

    private fun atualizarFiltros() {
        if (!::filterRow.isInitialized) return
        filterRow.removeAllViews()
        val labels = listOf(
            Filtro.TODOS to "Todos",
            Filtro.PUBLICADOS to "Publicados",
            Filtro.PAUSADOS to "Pausados",
            Filtro.OFERTAS to "Em oferta",
            Filtro.BAIXO_ESTOQUE to "Estoque baixo"
        )
        labels.forEachIndexed { index, (value, label) ->
            val selected = filtro == value
            val tab = text(label, 12f, if (selected) Color.BLACK else white, true).apply {
                gravity = Gravity.CENTER
                background = round(if (selected) orange else panel, if (selected) orange else divider, 16)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                isClickable = true
                isFocusable = true
                setOnClickListener { filtro = value; atualizarFiltros(); atualizarLista() }
            }
            filterRow.addView(tab, LinearLayout.LayoutParams(-2, dp(42)).apply { if (index > 0) leftMargin = dp(8) })
        }
    }

    private fun atualizarLista() {
        if (!::content.isInitialized || !permitido()) return
        summaryMetrics.removeAllViews()
        summaryMetrics.addView(metricSection())
        content.removeAllViews()
        val products = AdminLocalStore.products(this)
        val filtered = products.filter { product ->
            val status = when (filtro) {
                Filtro.TODOS -> true
                Filtro.PUBLICADOS -> product.ativo && product.anuncioAtivo
                Filtro.PAUSADOS -> !product.anuncioAtivo
                Filtro.OFERTAS -> AdminLocalStore.hasActiveOffer(this, product.nome)
                Filtro.BAIXO_ESTOQUE -> product.estoque <= product.estoqueMinimo
            }
            val match = search.isBlank() || listOf(
                product.nome, product.sku, product.categoria, product.marca,
                product.responsavelEmail, product.cadastradoPor
            ).any { it.contains(search.trim(), ignoreCase = true) }
            status && match
        }
        content.addView(text("${filtered.size} produto(s) encontrado(s)", 13f, white, true), lp())
        if (filtered.isEmpty()) {
            val empty = card(divider)
            empty.addView(text("Nenhum produto encontrado", 16f, white, true))
            empty.addView(text("Altere os filtros ou o termo de busca para consultar outros produtos.", 13f, muted), lp(6))
            content.addView(empty, lp(10))
        }
        filtered.forEach { product -> content.addView(productCard(product), lp(12)) }
    }

    private fun productCard(product: AdminProduto): View {
        val offer = AdminLocalStore.offerConfig(this, product.nome)
        val border = offer?.borderColor ?: divider
        val box = card(border)
        val headline = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        left.addView(text(product.nome, 17f, white, true))
        left.addView(text("${product.categoria}  •  SKU ${product.sku.ifBlank { "não informado" }}", 12f, muted), lp(5))
        headline.addView(left, LinearLayout.LayoutParams(0, -2, 1f))
        headline.addView(text(if (product.anuncioAtivo && product.ativo) "PUBLICADO" else "PAUSADO", 10f, if (product.anuncioAtivo && product.ativo) green else yellow, true))
        box.addView(headline)
        val prices = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        prices.addView(metric("PREÇO", money.format(AdminLocalStore.promotionalPrice(this@MainActivityProdutosCadastrados, product))), LinearLayout.LayoutParams(0, -2, 1f))
        prices.addView(metric("ESTOQUE", "${product.estoque} un."), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
        prices.addView(metric("CUSTO", if (product.precoCusto > 0) money.format(product.precoCusto) else "—"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
        box.addView(prices, lp(12))
        val assigned = product.responsavelEmail
        val assignedLabel = if (assigned.isBlank()) "Não atribuído" else repo.nomeDoUsuario(assigned) ?: assigned
        val color = if (assigned.isBlank()) yellow else green
        box.addView(text("Responsável: $assignedLabel", 13f, color, true), lp(12))
        box.addView(text("Cadastrado por: ${product.cadastradoPor.ifBlank { "não informado" }}", 11f, muted), lp(3))
        if (offer != null) {
            box.addView(text("OFERTA ${offer.percent}% OFF • até ${java.text.SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(java.util.Date(offer.endsAt))}", 12f, orange, true), lp(8))
        }

        val first = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        first.addView(button("Ver", false).apply {
            setOnClickListener { startActivity(Intent(this@MainActivityProdutosCadastrados, MainActivityVerProdutos::class.java)
                .putExtra("PRODUTO_NOME", product.nome)) }
        }, LinearLayout.LayoutParams(0, dp(43), 1f))
        first.addView(button("Editar", true).apply {
            setOnClickListener { startActivity(Intent(this@MainActivityProdutosCadastrados, MainActivityCadastroProduto::class.java)
                .putExtra("EDITAR_PRODUTO_NOME", product.nome)) }
        }, LinearLayout.LayoutParams(0, dp(43), 1f).apply { leftMargin = dp(8) })
        first.addView(button("Oferta", false).apply {
            setOnClickListener { startActivity(Intent(this@MainActivityProdutosCadastrados, MainActivityOfertas::class.java)) }
        }, LinearLayout.LayoutParams(0, dp(43), 1f).apply { leftMargin = dp(8) })
        box.addView(first, lp(13))

        val second = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        second.addView(button("Atribuir responsável", false).apply { setOnClickListener { atribuir(product) } },
            LinearLayout.LayoutParams(0, dp(45), 1f))
        second.addView(button(if (product.anuncioAtivo) "Pausar anúncio" else "Ativar anúncio", false).apply {
            setOnClickListener { confirmarMudancaAnuncio(product) }
        }, LinearLayout.LayoutParams(0, dp(45), 1f).apply { leftMargin = dp(8) })
        box.addView(second, lp(9))
        box.addView(text("Histórico de responsáveis  ›", 12f, muted).apply {
            setPadding(dp(4), dp(10), dp(4), dp(4))
            isClickable = true
            setOnClickListener { mostrarHistorico(product) }
        }, lp(4))
        return box
    }

    private fun confirmarMudancaAnuncio(product: AdminProduto) {
        if (!permitido()) { acessoNegado(); return }
        val text = if (product.anuncioAtivo) "Pausar o anúncio de ${product.nome}? O produto não aparecerá para compra enquanto estiver pausado." else
            "Reativar o anúncio de ${product.nome}? Confirme estoque e informações antes de publicar."
        AlertDialog.Builder(this).setTitle(if (product.anuncioAtivo) "Pausar anúncio" else "Reativar anúncio")
            .setMessage(text).setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar") { _, _ ->
                val ok = AdminLocalStore.setAnuncioAtivo(this, product.nome, !product.anuncioAtivo)
                Toast.makeText(this, if (ok) "Anúncio atualizado." else "Não foi possível alterar o anúncio.", Toast.LENGTH_SHORT).show()
                atualizarLista()
            }.show()
    }

    private fun atribuir(product: AdminProduto) {
        if (!permitido()) { acessoNegado(); return }
        val activeUsers = repo.listarUsuarios().filter { it.ativo && it.papel in UsuarioLocalRepository.PAPEIS_EQUIPE }
            .sortedBy { it.nome.lowercase(Locale.getDefault()) }
        val choices = listOf("Sem responsável • retirar atribuição") + activeUsers.map { "${it.nome} • ${it.papel} (${it.email})" }
        val currentIndex = activeUsers.indexOfFirst { it.email.equals(product.responsavelEmail, true) } + 1
        var selected = currentIndex.coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Responsável por ${product.nome}")
            .setSingleChoiceItems(choices.toTypedArray(), selected) { _, position -> selected = position }
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar", null).create().also { dialog ->
                dialog.setOnShowListener {
                    RcarDialogUi.styleDialog(dialog)
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val email = if (selected == 0) "" else activeUsers[selected - 1].email
                        val ok = AdminLocalStore.definirResponsavel(this, product.nome, email)
                        Toast.makeText(this,
                            if (ok) "Responsável atualizado. O autor original foi preservado." else "Atribuição não autorizada ou usuário inativo.",
                            Toast.LENGTH_LONG).show()
                        if (ok) { dialog.dismiss(); atualizarLista() }
                    }
                }
                dialog.show()
            }
    }

    private fun mostrarHistorico(product: AdminProduto) {
        if (!permitido()) return
        val events = AdminLocalStore.historicoResponsaveis(this, product.nome)
        AlertDialog.Builder(this).setTitle("Histórico • ${product.nome}")
            .setMessage(if (events.isEmpty()) "Nenhuma transferência de responsabilidade registrada nesta versão." else events.joinToString("\n\n"))
            .setPositiveButton("Fechar", null).show()
    }

    private fun metric(title: String, value: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(9), dp(10), dp(9), dp(10))
        background = round(panel, divider, 14)
        addView(text(title, 9f, muted, true))
        addView(text(value, 13f, white, true), lp(7))
    }

    private fun card(stroke: Int): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(13), dp(14), dp(13), dp(14))
        background = round(panel, stroke, 18)
    }

    private fun button(title: String, primary: Boolean): Button = Button(this).apply {
        text = title
        isAllCaps = false
        textSize = 11.5f
        setTextColor(white)
        setTypeface(typeface, Typeface.BOLD)
        minHeight = dp(43)
        background = round(if (primary) orange else Color.rgb(35, 37, 41), if (primary) orange else divider, 18)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun round(fill: Int, stroke: Int, radiusDp: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(fill)
        cornerRadius = dp(radiusDp).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun lp(top: Int = 0): LinearLayout.LayoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
        if (top > 0) topMargin = dp(top)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
