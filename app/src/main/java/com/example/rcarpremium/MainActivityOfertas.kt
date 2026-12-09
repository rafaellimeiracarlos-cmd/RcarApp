package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Central de promoções com busca instantânea e ações ligadas ao cadastro real. */
class MainActivityOfertas : RcarBaseActivity() {
    private val orange = Color.rgb(255, 130, 13)
    private val white = Color.WHITE
    private val muted = Color.rgb(175, 181, 191)
    private val graphite = Color.rgb(27, 30, 35)
    private val dark = Color.rgb(10, 11, 14)
    private val border = Color.rgb(57, 62, 69)
    private val green = Color.rgb(89, 207, 146)
    private val fmtMoney = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    private val fmtDate = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))

    private var termo = ""
    private var filtro = "TODOS"
    private lateinit var busca: EditText
    private lateinit var botaoLimpar: TextView
    private lateinit var legenda: TextView
    private lateinit var areaProdutos: LinearLayout
    private lateinit var areaFiltros: LinearLayout

    private fun autorizado(): Boolean {
        val email = SessaoRcar.atual(this)?.email ?: return false
        val repo = UsuarioLocalRepository(this)
        return repo.isCeo(email) && repo.usuarioAtivo(email) && !repo.exigeTrocaSenha(email)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!autorizado()) {
            Toast.makeText(this, "Somente CEO/DEV pode gerenciar promoções.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        montarTela()
    }

    override fun onResume() {
        super.onResume()
        if (!autorizado()) {
            finish()
            return
        }
        if (::areaProdutos.isInitialized) atualizarLista()
    }

    private fun montarTela() {
        val main = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(dark)
        }
        val scroller = ScrollView(this).apply {
            clipToPadding = false
            isFillViewport = true
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(32))
        }
        body.addView(header())
        body.addView(label("PRODUTOS EM OFERTA", 24f, orange, true), params(top = 18))
        body.addView(label("Gerencie descontos, prazos e destaques da vitrine em um único lugar.", 13f, muted), params(top = 5))
        body.addView(estatisticas(), params(top = 14))

        body.addView(label("PESQUISAR MATERIAIS", 12f, orange, true), params(top = 23))
        val searchBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(9), 0)
            background = bg(graphite, border, 15)
        }
        searchBox.addView(label("⌕", 25f, muted), LinearLayout.LayoutParams(dp(28), -2))
        busca = EditText(this).apply {
            hint = "Nome, marca, SKU ou código de barras"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            textSize = 14f
            setTextColor(white)
            setHintTextColor(Color.rgb(156, 161, 171))
            background = null
            setPadding(dp(3), 0, dp(3), 0)
            setText(termo)
            setSelection(text.length)
        }
        searchBox.addView(busca, LinearLayout.LayoutParams(0, dp(54), 1f))
        botaoLimpar = label("✕", 19f, white, true).apply {
            gravity = Gravity.CENTER
            contentDescription = "Limpar pesquisa"
            setOnClickListener { busca.setText("") }
        }
        searchBox.addView(botaoLimpar, LinearLayout.LayoutParams(dp(38), dp(46)))
        body.addView(searchBox, params(top = 9))

        areaFiltros = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val filterScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(areaFiltros)
        }
        body.addView(filterScroll, params(top = 11))
        legenda = label("", 12f, muted)
        body.addView(legenda, params(top = 13))
        areaProdutos = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(areaProdutos, params(top = 6))
        scroller.addView(body)
        main.addView(scroller, LinearLayout.LayoutParams(-1, -1))
        setContentView(main)

        busca.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                termo = s?.toString().orEmpty()
                atualizarLista()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        atualizarLista()
    }

    private fun header(): View = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        orientation = LinearLayout.HORIZONTAL
        addView(botao("‹  Voltar", false) { finish() }, LinearLayout.LayoutParams(dp(116), dp(44)))
        addView(label("Gestão de promoções", 17f, white, true).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = dp(8) })
    }

    private fun estatisticas(): View {
        val validos = AdminLocalStore.products(this).filter { it.ativo && it.anuncioAtivo }
        val offers = validos.mapNotNull { AdminLocalStore.offerConfig(this, it.nome) }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val medio = if (offers.isEmpty()) 0 else offers.map { it.percent }.average().toInt()
        val tiles = listOf(
            Triple("OFERTAS ATIVAS", offers.size.toString(), "Na loja"),
            Triple("DESCONTO MÉDIO", "$medio%", "Ofertas"),
            Triple("EXPIRAM LOGO", offers.count { it.endsAt - System.currentTimeMillis() <= 2L * 86400000 }.toString(), "Em 2 dias")
        )
        tiles.forEachIndexed { i, tile ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = bg(graphite, border, 15)
                setPadding(dp(10), dp(12), dp(8), dp(12))
                addView(label(tile.first, 9f, muted, true))
                addView(label(tile.second, 23f, orange, true), params(top = 6))
                addView(label(tile.third, 10f, muted), params(top = 3))
            }
            row.addView(card, LinearLayout.LayoutParams(0, dp(94), 1f).apply { if (i > 0) leftMargin = dp(7) })
        }
        return row
    }

    private fun atualizarFiltros() {
        areaFiltros.removeAllViews()
        val options = listOf(
            "TODOS" to "Todos",
            "COM" to "Com promoção",
            "SEM" to "Sem promoção",
            "PAUSADO" to "Não publicados"
        )
        options.forEachIndexed { i, option ->
            val selecionado = option.first == filtro
            val button = TextView(this).apply {
                text = option.second
                textSize = 12f
                setTypeface(typeface, if (selecionado) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (selecionado) Color.BLACK else white)
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = bg(if (selecionado) orange else graphite, if (selecionado) orange else border, 22)
                setOnClickListener { filtro = option.first; atualizarLista() }
            }
            areaFiltros.addView(button, LinearLayout.LayoutParams(-2, dp(39)).apply { if (i > 0) leftMargin = dp(8) })
        }
    }

    private fun atualizarLista() {
        if (!::areaProdutos.isInitialized) return
        atualizarFiltros()
        botaoLimpar.visibility = if (termo.isBlank()) View.GONE else View.VISIBLE
        val produtos = AdminLocalStore.products(this)
        val encontrados = produtos.filter { produto ->
            val corresponde = OfertasBusca.corresponde(termo,
                listOf(produto.nome, produto.categoria, produto.marca, produto.sku, produto.codigoBarras, produto.fornecedor, produto.descricao))
            val oferta = AdminLocalStore.offerConfig(this, produto.nome)
            val publicado = produto.ativo && produto.anuncioAtivo
            corresponde && when (filtro) {
                "COM" -> oferta != null && publicado
                "SEM" -> oferta == null && publicado
                "PAUSADO" -> !publicado
                else -> true
            }
        }
        legenda.text = "${encontrados.size} material(is) encontrado(s) • ${produtos.size} cadastrado(s)"
        areaProdutos.removeAllViews()
        if (encontrados.isEmpty()) {
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(22), dp(18), dp(22))
                background = bg(graphite, border, 17)
                addView(label("Nenhum material encontrado", 17f, white, true))
                addView(label("Experimente buscar por nome, código, marca ou escolha outro filtro.", 13f, muted), params(top = 8))
                addView(botao("Limpar pesquisa e filtros", true) {
                    filtro = "TODOS"
                    busca.setText("")
                    atualizarLista()
                }, params(top = 12))
            }
            areaProdutos.addView(empty, params(top = 9))
            return
        }
        encontrados.forEach { produto -> areaProdutos.addView(cartaoProduto(produto), params(top = 12)) }
    }

    private fun cartaoProduto(p: AdminProduto): View {
        val offer = AdminLocalStore.offerConfig(this, p.nome)
        val publicado = p.ativo && p.anuncioAtivo
        val cor = if (offer != null && publicado) offer.borderColor else border
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(13))
            background = bg(graphite, cor, 17)
            val titleRow = LinearLayout(this@MainActivityOfertas).apply { gravity = Gravity.CENTER_VERTICAL }
            val titles = LinearLayout(this@MainActivityOfertas).apply {
                orientation = LinearLayout.VERTICAL
                addView(label(p.nome, 17f, white, true))
                addView(label("${p.categoria} • SKU: ${p.sku.ifBlank { "não informado" }}", 11f, muted), params(top = 3))
            }
            titleRow.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
            val status = when {
                !publicado -> "NÃO PUBLICADO"
                offer != null -> "${offer.percent}% OFF"
                else -> "SEM OFERTA"
            }
            titleRow.addView(label(status, 10f, if (offer != null && publicado) green else muted, true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = bg(dark, border, 12)
            }, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) })
            addView(titleRow)
            addView(label("Estoque: ${p.estoque} un.  •  Marca: ${p.marca.ifBlank { "não informada" }}", 12f, muted), params(top = 10))
            val preços = LinearLayout(this@MainActivityOfertas).apply {
                gravity = Gravity.CENTER_VERTICAL
                orientation = LinearLayout.HORIZONTAL
            }
            val v1 = LinearLayout(this@MainActivityOfertas).apply {
                orientation = LinearLayout.VERTICAL
                addView(label("PREÇO NORMAL", 10f, muted, true))
                addView(label(fmtMoney.format(p.preco), 16f, white, true), params(top = 5))
            }
            val v2 = LinearLayout(this@MainActivityOfertas).apply {
                orientation = LinearLayout.VERTICAL
                addView(label("PREÇO OFERTA", 10f, muted, true))
                addView(label(if (offer != null) fmtMoney.format(AdminLocalStore.promotionalPrice(this@MainActivityOfertas, p)) else "—", 16f, if (offer != null) orange else white, true), params(top = 5))
            }
            preços.addView(v1, LinearLayout.LayoutParams(0, -2, 1f))
            preços.addView(v2, LinearLayout.LayoutParams(0, -2, 1f))
            addView(preços, params(top = 12))
            addView(label(when {
                offer != null && publicado -> "Até ${fmtDate.format(Date(offer.endsAt))} • destaque ativo na loja"
                offer != null && !publicado -> "Promoção configurada, mas o anúncio não está publicado"
                !publicado -> "Anúncio desativado. Edite o cadastro para publicá-lo."
                else -> "Sem promoção ativa • configure uma campanha"
            }, 12f, if (offer != null && publicado) orange else muted), params(top = 9))

            val row1 = LinearLayout(this@MainActivityOfertas).apply { orientation = LinearLayout.HORIZONTAL }
            row1.addView(botao("Ver na loja", false) { verProduto(p) }, LinearLayout.LayoutParams(0, dp(46), 1f))
            row1.addView(botao(if (offer == null) "Criar promoção" else "Editar promoção", true) {
                startActivity(Intent(this@MainActivityOfertas, MainActivityEditarOferta::class.java)
                    .putExtra(MainActivityEditarOferta.EXTRA_PRODUTO, p.nome))
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { leftMargin = dp(8) })
            addView(row1, params(top = 14))

            val row2 = LinearLayout(this@MainActivityOfertas).apply { orientation = LinearLayout.HORIZONTAL }
            row2.addView(botao("Editar cadastro", false) {
                startActivity(Intent(this@MainActivityOfertas, MainActivityCadastroProduto::class.java)
                    .putExtra("EDITAR_PRODUTO_NOME", p.nome))
            }, LinearLayout.LayoutParams(0, dp(43), 1f))
            row2.addView(botao(if (offer != null) "Encerrar oferta" else "Ver detalhes", false) {
                if (offer != null) encerrarOferta(p) else verProduto(p)
            }, LinearLayout.LayoutParams(0, dp(43), 1f).apply { leftMargin = dp(8) })
            addView(row2, params(top = 8))
        }
    }

    private fun verProduto(p: AdminProduto) {
        startActivity(Intent(this, MainActivityVerProdutos::class.java).apply {
            putExtra("PRODUTO_NOME", p.nome)
            putExtra("PRODUTO_PRECO", AdminLocalStore.promotionalPrice(this@MainActivityOfertas, p))
        })
    }

    private fun encerrarOferta(p: AdminProduto) {
        AlertDialog.Builder(this)
            .setTitle("Encerrar promoção?")
            .setMessage("O desconto de ${p.nome} será removido e a loja voltará a exibir o preço normal.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Encerrar oferta") { _, _ ->
                if (!autorizado()) {
                    Toast.makeText(this, "Sessão expirada. Faça login novamente.", Toast.LENGTH_SHORT).show()
                    finish()
                    return@setPositiveButton
                }
                AdminLocalStore.removeOffer(this, p.nome)
                Toast.makeText(this, "Promoção encerrada.", Toast.LENGTH_SHORT).show()
                atualizarLista()
            }
            .show()
    }

    private fun botao(titulo: String, destaque: Boolean, click: () -> Unit): Button = Button(this).apply {
        text = titulo
        isAllCaps = false
        textSize = 12.5f
        setTextColor(if (destaque) Color.BLACK else white)
        setTypeface(typeface, Typeface.BOLD)
        minHeight = dp(42)
        stateListAnimator = null
        background = bg(if (destaque) orange else dark, if (destaque) orange else Color.rgb(113, 78, 43), 16)
        setOnClickListener { click() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun bg(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun params(top: Int = 0): LinearLayout.LayoutParams = LinearLayout.LayoutParams(-1, -2).apply {
        topMargin = dp(top)
    }

    private fun dp(value: Int): Int = (resources.displayMetrics.density * value).toInt()
}
