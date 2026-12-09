package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivityListaProdutos : RcarBaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_produtos)

        val categoria = intent.getStringExtra("CATEGORIA")
        val busca = intent.getStringExtra("BUSCA_PRODUTO")?.trim().orEmpty()
        val modoOfertas = intent.getBooleanExtra("MODO_OFERTAS", false)

        val titulo = findViewById<TextView>(R.id.txtTituloLista)
        val subtitulo = findViewById<TextView>(R.id.txtSubtituloLista)
        val mensagem = findViewById<TextView>(R.id.txtMensagemCatalogo)
        val resumo = findViewById<TextView>(R.id.txtResumoCatalogo)
        val legenda = findViewById<TextView>(R.id.txtLegendaLista)
        val container = findViewById<LinearLayout>(R.id.listaProdutos)
        val metricTotal = findViewById<TextView>(R.id.txtMetricTotalProdutos)
        val metricOfertas = findViewById<TextView>(R.id.txtMetricOfertas)
        val metricCategorias = findViewById<TextView>(R.id.txtMetricCategorias)

        titulo.text = when {
            modoOfertas -> "Ofertas da semana"
            busca.isNotBlank() -> "Resultados da busca"
            categoria.isNullOrBlank() -> "Catálogo RCarPremium"
            else -> categoria
        }
        subtitulo.text = when {
            modoOfertas -> "Produtos em destaque com desconto e prazo de promoção"
            busca.isNotBlank() -> "Resultados para: $busca"
            categoria.isNullOrBlank() -> "Catálogo completo com visual profissional"
            else -> "Selecione um produto para ver os detalhes"
        }

        if (CompraTesteCeoStore.ativo(this)) {
            subtitulo.text = "🧪 MODO TESTE CEO — ${subtitulo.text}"
            subtitulo.setTextColor(Color.rgb(255, 156, 35))
        }

        findViewById<TextView>(R.id.btnVoltarLista).setOnClickListener { finish() }

        val todos = AdminLocalStore.products(this).filter { it.ativo && it.anuncioAtivo }
        val categoriaConhecida = CategoryCatalog.categories.any {
            it.name.equals(categoria, ignoreCase = true)
        }
        val filtrados = when {
            modoOfertas -> todos.filter { AdminLocalStore.offerPercent(this, it.nome) > 0 }
            busca.isNotBlank() -> todos.filter {
                it.nome.contains(busca, ignoreCase = true) ||
                    it.categoria.contains(busca, ignoreCase = true) ||
                    it.marca.contains(busca, ignoreCase = true)
            }
            categoriaConhecida -> CategoryCatalog.matchingProducts(categoria.orEmpty(), todos)
            else -> todos.filter {
                categoria.isNullOrBlank() ||
                    categoria == "Todos" ||
                    it.categoria.equals(categoria, ignoreCase = true) ||
                    categoria.contains(it.categoria, ignoreCase = true) ||
                    it.nome.contains(categoria, ignoreCase = true)
            }
        }
        val lista = if (filtrados.isEmpty() && busca.isBlank() && !modoOfertas && !categoriaConhecida) todos else filtrados

        val categoriasAtivas = lista.map { it.categoria.trim().ifBlank { "Automotivo" } }.distinct().size
        val ofertasAtivas = lista.count { AdminLocalStore.offerPercent(this, it.nome) > 0 }
        metricTotal.text = lista.size.toString()
        metricOfertas.text = ofertasAtivas.toString()
        metricCategorias.text = categoriasAtivas.toString()

        mensagem.text = when {
            modoOfertas -> "Ofertas ativas com preço promocional e destaque visual."
            busca.isNotBlank() -> "Encontramos ${lista.size} resultado(s) para sua pesquisa."
            categoriaConhecida -> "Veja os principais itens da categoria ${categoria.orEmpty()}."
            else -> "Catálogo organizado para consulta rápida de peças e acessórios."
        }
        resumo.text = when {
            lista.isEmpty() -> "Nenhum item foi localizado no catálogo. Tente outro termo ou explore as categorias."
            busca.isNotBlank() -> "Os cards exibem estoque, preço e a situação comercial de cada item."
            modoOfertas -> "Os produtos com promoção mostram o desconto e o prazo configurado pela loja."
            else -> "Toque em qualquer card para abrir a tela de venda e visualizar a ficha completa do produto."
        }
        legenda.text = when {
            modoOfertas -> "Produtos promocionais disponíveis"
            busca.isNotBlank() -> "Produtos encontrados"
            else -> "Produtos disponíveis no catálogo"
        }

        if (lista.isEmpty()) {
            container.addView(
                TextView(this).apply {
                    text = "Nenhum produto encontrado.\nTente outra palavra ou explore as categorias."
                    textSize = 15f
                    setTextColor(Color.LTGRAY)
                    setPadding(18, 26, 18, 26)
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(22, 24, 28))
                        cornerRadius = 18f * resources.displayMetrics.density
                        setStroke((1 * resources.displayMetrics.density).toInt(), Color.rgb(45, 49, 55))
                    }
                },
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
            return
        }

        val formatoData = SimpleDateFormat("dd/MM", Locale("pt", "BR"))
        lista.forEach { produto ->
            val card = layoutInflater.inflate(R.layout.item_produto_catalogo, container, false)
            val desconto = AdminLocalStore.offerPercent(this, produto.nome)
            val precoExibido = AdminLocalStore.promotionalPrice(this, produto)
            val offerConfig = AdminLocalStore.offerConfig(this, produto.nome)
            val statusText = when {
                produto.estoque <= 0 -> "Indisponível no momento"
                produto.estoque <= produto.estoqueMinimo -> "Estoque baixo • últimas unidades"
                desconto > 0 -> "Oferta ativa para este produto"
                else -> "Disponível para compra"
            }

            card.findViewById<TextView>(R.id.itemBadge).text = when {
                desconto > 0 -> "OFERTA $desconto% OFF"
                produto.estoque <= produto.estoqueMinimo -> "ESTOQUE BAIXO"
                else -> "CATÁLOGO"
            }
            card.findViewById<TextView>(R.id.itemNome).text = produto.nome
            card.findViewById<TextView>(R.id.itemCategoria).text =
                "${produto.categoria.ifBlank { "Automotivo" }} • ${produto.estoque} em estoque"
            card.findViewById<TextView>(R.id.itemStatus).apply {
                text = statusText
                setTextColor(
                    when {
                        produto.estoque <= 0 -> Color.rgb(255, 126, 126)
                        produto.estoque <= produto.estoqueMinimo -> Color.rgb(255, 190, 92)
                        else -> Color.rgb(124, 233, 162)
                    }
                )
            }
            card.findViewById<TextView>(R.id.itemPreco).text = if (desconto > 0) {
                String.format(Locale("pt", "BR"), "R$ %.2f", precoExibido)
            } else String.format(Locale("pt", "BR"), "R$ %.2f", produto.preco)
            card.findViewById<TextView>(R.id.itemInfoExtra).text = when {
                offerConfig != null -> "Promoção até ${formatoData.format(Date(offerConfig.endsAt))} • toque para abrir"
                produto.marca.isNotBlank() -> "Marca ${produto.marca} • toque para abrir"
                else -> "Toque para abrir a ficha completa"
            }

            if (offerConfig != null) {
                card.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(Color.rgb(24, 24, 24))
                    cornerRadius = 18 * resources.displayMetrics.density
                    setStroke((2 * resources.displayMetrics.density).toInt(), offerConfig.borderColor)
                }
            }

            val openDetail = View.OnClickListener {
                startActivity(Intent(this, MainActivityVerProdutos::class.java).apply {
                    putExtra("PRODUTO_NOME", produto.nome)
                    putExtra("PRODUTO_PRECO", precoExibido)
                })
            }
            card.setOnClickListener(openDetail)
            card.findViewById<Button>(R.id.itemAcao).setOnClickListener(openDetail)

            container.addView(
                card,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
        }
    }
}
