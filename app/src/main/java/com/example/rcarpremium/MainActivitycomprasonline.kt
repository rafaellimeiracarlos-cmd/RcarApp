package com.example.rcarpremium

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Button
import java.text.NumberFormat
import java.util.Locale
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivitycomprasonline : RcarBaseActivity() {
    private val bannerHandler = Handler(Looper.getMainLooper())
    private val moeda = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    private val imagens = intArrayOf(R.drawable.pecasautomotiva, R.drawable.pecas_detalhe_freios,
        R.drawable.pecas_detalhe_filtros, R.drawable.pecas_detalhe_pastilhas)
    private var bannerProdutos: List<AdminProduto> = emptyList()
    private var bannerAtual = 0
    private var drawerOverlay: FrameLayout? = null
    private var drawerPanel: View? = null
    private val proximoBanner = object : Runnable {
        override fun run() {
            if (bannerProdutos.size > 1 && !isFinishing) {
                mostrarBanner(bannerAtual + 1)
                bannerHandler.postDelayed(this, 4800L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Reforça o logout ANTES de montar o cabeçalho, mesmo se o Android restaurar
        // uma Activity anterior. Não apaga as contas, pedidos ou carrinhos.
        if (intent.getBooleanExtra("SESSAO_ENCERRADA", false)) {
            RcarLocalStore.logout(this)
            intent.removeExtra("SESSAO_ENCERRADA")
            Toast.makeText(this, "Você saiu da conta. Faça login para continuar.", Toast.LENGTH_LONG).show()
        }
        setContentView(R.layout.activity_main_activitycomprasonline)
        aplicarDesignLoja()
        if (CompraTesteCeoStore.ativo(this)) {
            mostrarFaixaCompraTeste()
        } else if (intent.getBooleanExtra("MODO_PREVIA_CEO", false)) {
            Toast.makeText(this, "Pré-visualização da loja: navegue como um cliente.", Toast.LENGTH_LONG).show()
        }

        configurarBannerRotativo()
        BottomNav.setup(this, "inicio")
        instalarVoltarAoTopo()
        configurarRodapeComercial()

        val btnIrLogin = findViewById<Button>(R.id.btnIrLogin)
        val editPesquisa = findViewById<EditText>(R.id.editPesquisa)
        val btnLupaPesquisa = findViewById<ImageButton>(R.id.btnLupaPesquisa)
        val btnMenuCategorias = findViewById<ImageButton>(R.id.btnMenuCategorias)
        atualizarCabecalhoSessao()
        btnIrLogin.setOnClickListener {
            if (CompraTesteCeoStore.ativo(this)) {
                // Encerrar a simulação não encerra o login administrativo.
                CompraTesteCeoStore.encerrar(this)
                startActivity(Intent(this, MainActivityPerfilInterno::class.java))
                finish()
            } else if (SessaoRcar.atual(this) != null) {
                SessaoRcar.abrirPerfil(this)
            } else startActivity(Intent(this, MainActivity::class.java))
        }

        // O menu do topo fica reservado para navegação e acessos internos.
        // O banner de ofertas possui um ID separado e nunca chama o login.
        btnMenuCategorias.setOnClickListener { abrirMenuLateral() }

        findViewById<View>(R.id.cardOfertasSemana).setOnClickListener { abrirOfertas() }
        findViewById<View>(R.id.btnVerCategorias).setOnClickListener {
            startActivity(Intent(this, MainActivityCategorias::class.java))
        }
        findViewById<View>(R.id.btnVerTodosProdutos).setOnClickListener {
            startActivity(Intent(this, MainActivityListaProdutos::class.java))
        }

        btnLupaPesquisa.setOnClickListener { executarBusca(editPesquisa) }
        editPesquisa.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                executarBusca(editPesquisa)
                true
            } else false
        }


        findViewById<View>(R.id.cardFreios).setOnClickListener { abrirCategoria("Freios") }
        findViewById<View>(R.id.cardSuspensao).setOnClickListener { abrirCategoria("Suspensão") }
        findViewById<View>(R.id.cardOleo).setOnClickListener { abrirCategoria("Óleos e lubrificantes") }
        findViewById<View>(R.id.cardPneus).setOnClickListener { abrirCategoria("Pneus e rodas") }
        findViewById<View>(R.id.cardFerramentas).setOnClickListener { abrirCategoria("Ferramentas") }

        findViewById<View>(R.id.btncomprar).setOnClickListener {
            adicionarAoCarrinho(RcarLocalStore.catalog[0])
        }
        findViewById<View>(R.id.btnComprarOleo).setOnClickListener {
            adicionarAoCarrinho(RcarLocalStore.catalog[1])
        }
        findViewById<View>(R.id.imgDestaqueFreio).setOnClickListener {
            abrirProdutoEmDestaque(RcarLocalStore.catalog[0].nome)
        }
        findViewById<View>(R.id.imgDestaqueOleo).setOnClickListener {
            abrirProdutoEmDestaque(RcarLocalStore.catalog[1].nome)
        }

        // Anúncios aprovados como pausados pelo CEO deixam de aparecer também nos destaques da home.
        ocultarDestaqueSeIndisponivel(RcarLocalStore.catalog[0].nome, R.id.btncomprar)
        ocultarDestaqueSeIndisponivel(RcarLocalStore.catalog[1].nome, R.id.btnComprarOleo)
    }


    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("SESSAO_ENCERRADA", false)) {
            RcarLocalStore.logout(applicationContext)
            intent.removeExtra("SESSAO_ENCERRADA")
        }
        if (findViewById<View>(R.id.btnIrLogin) != null) atualizarCabecalhoSessao()
    }

    override fun onResume() {
        super.onResume()
        if (findViewById<View>(R.id.btnIrLogin) != null) {
            atualizarCabecalhoSessao()
            atualizarConfiguracaoInstagramRodape()
            aplicarDesignLoja()
            atualizarProdutosBanner()
            iniciarBanner()
        }
    }

    override fun onPause() {
        bannerHandler.removeCallbacks(proximoBanner)
        super.onPause()
    }

    override fun onDestroy() {
        bannerHandler.removeCallbacks(proximoBanner)
        super.onDestroy()
    }

    @Deprecated("Use OnBackPressedDispatcher")
    override fun onBackPressed() {
        if (drawerOverlay?.visibility == View.VISIBLE) fecharMenuLateral() else super.onBackPressed()
    }

    /** Um único botão discreto no topo; cadastro fica exclusivamente no menu lateral. */
    private fun atualizarCabecalhoSessao() {
        val acesso = findViewById<Button>(R.id.btnIrLogin)
        // Não usar valores em cache: logout e troca de conta sempre atualizam o botão.
        val conta = if (RcarLocalStore.sessaoRevogada(this)) null else SessaoRcar.atual(this)
        acesso.setBackgroundResource(R.drawable.bg_home_login_outline)
        acesso.backgroundTintList = null
        acesso.setCompoundDrawablePadding(dp(8))
        if (conta != null && CompraTesteCeoStore.ativo(this)) {
            acesso.text = "Teste CEO"
            acesso.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_rcar_profile, 0, 0, 0)
            acesso.contentDescription = "Abrir perfil administrativo e encerrar simulação"
        } else if (conta != null) {
            acesso.text = "Perfil"
            acesso.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_rcar_profile, 0, 0, 0)
            acesso.contentDescription = "Abrir perfil de ${conta.nome}, ${conta.papel}"
        } else {
            acesso.text = "Entrar"
            acesso.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_rcar_sign_in, 0, 0, 0)
            acesso.contentDescription = "Entrar na sua conta RCarPremium"
        }
    }

    private fun mostrarFaixaCompraTeste() {
        val scroll = findViewById<ScrollView>(R.id.scrollLoja)
        val container = scroll.getChildAt(0) as? LinearLayout ?: return
        val aviso = TextView(this).apply {
            text = "🧪 MODO TESTE DO CEO — NENHUMA COBRANÇA OU VENDA REAL"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(148, 75, 0))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(13), dp(12), dp(13))
            contentDescription = "Ambiente de simulação de compra do CEO"
        }
        container.addView(aviso, 0, LinearLayout.LayoutParams(-1, -2))
    }

    private fun ocultarDestaqueSeIndisponivel(nomeProduto: String, buttonId: Int) {
        val product = AdminLocalStore.products(this).firstOrNull { it.nome.equals(nomeProduto, true) } ?: return
        val button = findViewById<View>(buttonId)
        val card = button.parent?.parent as? View ?: button
        card.visibility = if (product.ativo && product.anuncioAtivo && product.estoque > 0) View.VISIBLE else View.GONE
    }

    private fun abrirOfertas() {
        startActivity(Intent(this, MainActivityListaProdutos::class.java).apply {
            putExtra("MODO_OFERTAS", true)
        })
    }

    private fun abrirProdutoEmDestaque(nome: String) {
        val item = AdminLocalStore.products(this).firstOrNull { it.nome.equals(nome, true) }
        if (item == null || !item.ativo || !item.anuncioAtivo || item.estoque <= 0) {
            Toast.makeText(this, "Produto indisponível no momento.", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(this, MainActivityVerProdutos::class.java).apply {
            putExtra("PRODUTO_NOME", item.nome)
            putExtra("PRODUTO_PRECO", AdminLocalStore.promotionalPrice(this@MainActivitycomprasonline, item))
        })
    }

    private fun adicionarAoCarrinho(produto: ProdutoItem) {
        val cadastroAdmin = AdminLocalStore.products(this).firstOrNull { it.nome.equals(produto.nome, true) }
        if (cadastroAdmin != null && (!cadastroAdmin.ativo || !cadastroAdmin.anuncioAtivo || cadastroAdmin.estoque <= 0)) {
            Toast.makeText(this, "Este produto está temporariamente indisponível na loja.", Toast.LENGTH_LONG).show()
            return
        }
        if (!CompraTesteCeoStore.ativo(this) && SessaoRcar.atual(this) == null) {
            AlertDialog.Builder(this).setTitle("Entre para comprar")
                .setMessage("Faça login ou crie uma conta de cliente antes de adicionar produtos ao carrinho.")
                .setNegativeButton("Agora não", null)
                .setPositiveButton("Fazer login") { _, _ -> startActivity(Intent(this, MainActivity::class.java).putExtra("IR_CHECKOUT", true)) }
                .show()
            return
        }
        // Registra o item primeiro para que o carrinho já abra com os dados atualizados.
        RcarLocalStore.addToCart(this, produto.copy(
            quantidade = 1,
            preco = cadastroAdmin?.let { AdminLocalStore.promotionalPrice(this, it) } ?: produto.preco
        ))
        startActivity(Intent(this, MainActivityItemCarrinho::class.java))
    }

    /** O atalho existe apenas ao final do conteúdo rolável, nunca sobre os produtos. */
    private fun instalarVoltarAoTopo() {
        val rolagem = findViewById<ScrollView>(R.id.scrollLoja)
        findViewById<View>(R.id.btnVoltarAoTopoLoja).setOnClickListener {
            rolagem.smoothScrollTo(0, 0)
        }
    }

    /** Rodapé comercial dentro da rolagem da loja, sem interferir na navegação flutuante. */
    private fun configurarRodapeComercial() {
        findViewById<View>(R.id.rodapeAtalhoProdutos).setOnClickListener {
            startActivity(Intent(this, MainActivityListaProdutos::class.java))
        }
        findViewById<View>(R.id.rodapeAtalhoCategorias).setOnClickListener {
            startActivity(Intent(this, MainActivityCategorias::class.java))
        }
        findViewById<View>(R.id.rodapeAtalhoOfertas).setOnClickListener { abrirOfertas() }
        findViewById<View>(R.id.rodapeAtalhoMarketplace).setOnClickListener {
            startActivity(Intent(this, MainActivityMarketplace::class.java))
        }
        findViewById<View>(R.id.rodapeAtalhoPlaca).setOnClickListener {
            startActivity(Intent(this, MainActivityBuscaPlaca::class.java))
        }
        findViewById<View>(R.id.rodapeAtalhoPedidos).setOnClickListener { BottomNav.abrir(this, "pedidos") }
        findViewById<View>(R.id.rodapeAtendimento).setOnClickListener {
            startActivity(Intent(this, MainActivitySuporte::class.java))
        }
        findViewById<View>(R.id.rodapeSobre).setOnClickListener {
            startActivity(Intent(this, MainActivitySobre::class.java))
        }
        findViewById<View>(R.id.rodapeTermos).setOnClickListener {
            startActivity(Intent(this, MainActivityTermos::class.java))
        }
        findViewById<View>(R.id.rodapeWhatsapp).setOnClickListener {
            abrirWhatsappCriador("Olá! Encontrei o contato no site RCarPremium e gostaria de informações.")
        }
        findViewById<View>(R.id.rodapeCriadorWhatsApp).setOnClickListener {
            abrirWhatsappCriador("Olá Rafael! Vim pelo rodapé do app RCarPremium.")
        }
        findViewById<View>(R.id.rodapeInstagram).setOnClickListener {
            val perfil = getSharedPreferences("rcar_loja_social", MODE_PRIVATE)
                .getString("instagram_url", "")?.trim().orEmpty()
            if (perfil.isBlank()) {
                Toast.makeText(this, "Instagram oficial ainda não cadastrado pela administração.", Toast.LENGTH_LONG).show()
            } else abrirLinkExterno(perfil)
        }
        findViewById<View>(R.id.rodapeConfigInstagram).setOnClickListener { configurarInstagramOficial() }
        atualizarConfiguracaoInstagramRodape()
    }

    private fun abrirWhatsappCriador(mensagem: String) {
        val url = Uri.parse("https://wa.me/5511999660038").buildUpon()
            .appendQueryParameter("text", mensagem).build().toString()
        abrirLinkExterno(url)
    }

    private fun abrirLinkExterno(url: String) {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
        if (uri.scheme != "https") return
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
        }.onFailure {
            Toast.makeText(this, "Não foi possível abrir o link neste aparelho.", Toast.LENGTH_LONG).show()
        }
    }

    private fun adminPodeConfigurarLinks(): Boolean {
        val sessao = SessaoRcar.atual(this)?.email ?: return false
        val repo = UsuarioLocalRepository(this)
        return repo.isCeo(sessao) && repo.usuarioAtivo(sessao) && !repo.exigeTrocaSenha(sessao)
    }

    private fun atualizarConfiguracaoInstagramRodape() {
        val botao = findViewById<View>(R.id.rodapeConfigInstagram) ?: return
        botao.visibility = if (adminPodeConfigurarLinks()) View.VISIBLE else View.GONE
    }

    /** A rede social é configurável porque ainda não foi fornecido o perfil oficial. */
    private fun configurarInstagramOficial() {
        if (!adminPodeConfigurarLinks()) return
        val prefs = getSharedPreferences("rcar_loja_social", MODE_PRIVATE)
        val campo = EditText(this).apply {
            hint = "https://www.instagram.com/seu_perfil/"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(true)
            setText(prefs.getString("instagram_url", ""))
            setSelectAllOnFocus(true)
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Instagram oficial da loja")
            .setMessage("Cole o link completo do perfil RCarPremium. Visitantes poderão abri-lo pelo rodapé da loja.")
            .setView(campo)
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Retirar link") { _, _ ->
                prefs.edit().remove("instagram_url").apply()
                Toast.makeText(this, "Instagram retirado da vitrine.", Toast.LENGTH_SHORT).show()
            }
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val link = campo.text.toString().trim()
                val url = runCatching { Uri.parse(link) }.getOrNull()
                val host = url?.host?.lowercase(Locale.ROOT).orEmpty()
                val valid = url?.scheme == "https" && (host == "instagram.com" || host == "www.instagram.com") &&
                    !url.path.isNullOrBlank() && url.path != "/" && link.length <= 250
                if (!valid) {
                    campo.error = "Use o link HTTPS completo do seu perfil no Instagram."
                } else {
                    prefs.edit().putString("instagram_url", link).apply()
                    dialog.dismiss()
                    Toast.makeText(this, "Instagram configurado no rodapé.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        dialog.show()
    }

    /** Carrossel de anúncios: usa apenas produtos publicados e disponíveis do catálogo real. */
    /** Aplica somente cores escuras com textos em contraste; a navegação permanece inalterada. */
    private fun aplicarDesignLoja() {
        val tema = RcarDesignLojaStore.tema(this)
        findViewById<View>(R.id.rootLoja)?.setBackgroundColor(tema.fundo)
        findViewById<ImageView>(R.id.imgLogoTop)?.let {
            RcarDesignLojaStore.carregarImagem(this, "logo", it, R.drawable.imglogo)
        }
        listOf(R.id.txtBannerPreco, R.id.txtBannerSelo, R.id.txtBannerPaginacao).forEach { id ->
            findViewById<TextView>(id)?.setTextColor(tema.realce)
        }
        findViewById<Button>(R.id.btnBannerVerProduto)?.apply {
            setTextColor(tema.fundo)
            backgroundTintList = android.content.res.ColorStateList.valueOf(tema.realce)
        }
    }

    private fun configurarBannerRotativo() {
        findViewById<View>(R.id.btnBannerAnterior).setOnClickListener { mudarBanner(-1) }
        findViewById<View>(R.id.btnBannerProximo).setOnClickListener { mudarBanner(1) }
        findViewById<View>(R.id.homeBanner).setOnClickListener { abrirBannerProduto() }
        findViewById<View>(R.id.btnBannerVerProduto).setOnClickListener { abrirBannerProduto() }
        atualizarProdutosBanner()
    }

    private fun atualizarProdutosBanner() {
        bannerProdutos = AdminLocalStore.products(this)
            .filter { it.ativo && it.anuncioAtivo && it.estoque > 0 }
            .take(8)
        if (bannerAtual >= bannerProdutos.size) bannerAtual = 0
        mostrarBanner(bannerAtual)
    }

    private fun mostrarBanner(index: Int) {
        val img = findViewById<ImageView>(R.id.imgBannerProduto) ?: return
        val title = findViewById<TextView>(R.id.txtBannerNome) ?: return
        val price = findViewById<TextView>(R.id.txtBannerPreco) ?: return
        val label = findViewById<TextView>(R.id.txtBannerSelo) ?: return
        val dots = findViewById<TextView>(R.id.txtBannerPaginacao) ?: return
        val cta = findViewById<Button>(R.id.btnBannerVerProduto) ?: return
        if (bannerProdutos.isEmpty()) {
            title.text = "RCarPremium • Qualidade para seu carro"
            price.text = "Conheça todo o catálogo"
            label.text = "VITRINE AUTOMOTIVA"
            dots.text = "•"
            RcarDesignLojaStore.carregarImagem(this, "banner_0", img, R.drawable.pecasautomotiva)
            cta.text = "EXPLORAR PEÇAS  →"
            return
        }
        bannerAtual = (index % bannerProdutos.size + bannerProdutos.size) % bannerProdutos.size
        val product = bannerProdutos[bannerAtual]
        RcarDesignLojaStore.carregarImagem(this, "banner_$bannerAtual", img,
            imagens[bannerAtual % imagens.size])
        img.contentDescription = "Imagem ilustrativa do anúncio ${product.nome}"
        label.text = if (AdminLocalStore.offerPercent(this, product.nome) > 0) "OFERTA ESPECIAL • ${product.categoria.uppercase()}" else "DESTAQUE • ${product.categoria.uppercase()}"
        title.text = product.nome
        price.text = moeda.format(AdminLocalStore.promotionalPrice(this, product))
        cta.text = "VER PRODUTO  →"
        dots.text = bannerProdutos.indices.joinToString("  ") { if (it == bannerAtual) "●" else "○" }
        findViewById<View>(R.id.homeBanner).contentDescription = "Anúncio ${bannerAtual + 1} de ${bannerProdutos.size}: ${product.nome}. Toque para abrir"
    }

    private fun mudarBanner(delta: Int) {
        bannerHandler.removeCallbacks(proximoBanner)
        mostrarBanner(bannerAtual + delta)
        iniciarBanner()
    }

    private fun iniciarBanner() {
        bannerHandler.removeCallbacks(proximoBanner)
        if (bannerProdutos.size > 1) bannerHandler.postDelayed(proximoBanner, 4800L)
    }

    private fun abrirBannerProduto() {
        val product = bannerProdutos.getOrNull(bannerAtual)
        if (product == null) {
            startActivity(Intent(this, MainActivityListaProdutos::class.java))
        } else {
            startActivity(Intent(this, MainActivityVerProdutos::class.java).apply {
                putExtra("PRODUTO_NOME", product.nome)
                putExtra("PRODUTO_PRECO", AdminLocalStore.promotionalPrice(this@MainActivitycomprasonline, product))
            })
        }
    }

    /** Menu lateral sob demanda, organizado para reduzir ruído visual na vitrine. */
    private fun abrirMenuLateral() {
        val root = findViewById<FrameLayout>(R.id.rootLoja) ?: return
        if (drawerOverlay == null) {
            val overlay = FrameLayout(this).apply { visibility = View.GONE }
            val dim = View(this).apply {
                setBackgroundColor(Color.argb(205, 0, 0, 0))
                setOnClickListener { fecharMenuLateral() }
            }
            overlay.addView(dim, FrameLayout.LayoutParams(-1, -1))
            val largura = minOf(dp(340), resources.displayMetrics.widthPixels - dp(40))
            val scroll = ScrollView(this).apply {
                setBackgroundColor(Color.rgb(14, 16, 20))
                isFillViewport = false
                elevation = dp(14).toFloat()
                isVerticalScrollBarEnabled = false
            }
            drawerPanel = scroll
            overlay.addView(scroll, FrameLayout.LayoutParams(largura, -1, Gravity.START))
            root.addView(overlay, FrameLayout.LayoutParams(-1, -1))
            drawerOverlay = overlay
        }
        val scroll = drawerPanel as? ScrollView ?: return
        scroll.removeAllViews()
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(30))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.imglogo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "RCarPremium"
        }, LinearLayout.LayoutParams(0, dp(60), 1f))
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_rcar_close)
            setColorFilter(Color.WHITE)
            contentDescription = "Fechar menu lateral"
            setPadding(dp(12), dp(12), dp(12), dp(12))
            isClickable = true
            isFocusable = true
            setOnClickListener { fecharMenuLateral() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        panel.addView(header)

        // Revalida a sessão, pois este menu pode ser aberto após um logout.
        val conta = if (RcarLocalStore.sessaoRevogada(this)) null else SessaoRcar.atual(this)
        val headerConta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = getDrawable(R.drawable.bg_drawer_account_card)
        }
        headerConta.addView(drawerText(
            if (conta == null) "Bem-vindo à RCarPremium" else "Olá, ${conta.nome}",
            17f, Color.WHITE, true
        ))
        headerConta.addView(drawerText(
            if (conta == null) "Acesse suas compras e listas salvas" else "Conta conectada • ${conta.papel}",
            12f, Color.rgb(178, 185, 194)
        ), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        panel.addView(headerConta, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10); bottomMargin = dp(12) })

        drawerSection(panel, "EXPLORE A LOJA")
        drawerItem(panel, R.drawable.ic_rcar_home, "Início da loja", "Vitrine e promoções") {
            findViewById<ScrollView>(R.id.scrollLoja).smoothScrollTo(0, 0)
        }
        drawerItem(panel, R.drawable.ic_rcar_categories, "Categorias", "Peças, placa e marketplace") {
            startActivity(Intent(this, MainActivityCategorias::class.java))
        }
        drawerItem(panel, R.drawable.ic_rcar_heart, "Meus favoritos", "Produtos que você salvou") {
            startActivity(Intent(this, MainActivityFavoritos::class.java))
        }
        drawerItem(panel, R.drawable.ic_rcar_cart, "Carrinho", "Confira os produtos selecionados") {
            abrirAreaDaConta("carrinho")
        }
        drawerItem(panel, R.drawable.ic_rcar_orders, "Meus pedidos", "Compras e rastreamento") {
            abrirAreaDaConta("pedidos")
        }

        drawerSection(panel, "MINHA CONTA")
        if (conta == null) {
            drawerItem(panel, R.drawable.ic_rcar_sign_in, "Fazer login", "Acessar minha conta") {
                startActivity(Intent(this, MainActivity::class.java))
            }
            drawerItem(panel, R.drawable.ic_rcar_register, "Criar conta", "Cadastro de novo cliente") {
                startActivity(Intent(this, MainActivityCadastro::class.java))
            }
        } else {
            drawerItem(panel, R.drawable.ic_rcar_profile, "Meu perfil", "Dados e configurações da conta") {
                SessaoRcar.abrirPerfil(this)
            }
            if (SessaoRcar.interno(this)) {
                drawerItem(panel, R.drawable.ic_rcar_categories, "Painel administrativo", "Acessar minhas funções") {
                    startActivity(Intent(this, MainActivityPainelInterno::class.java))
                }
            }
            if (CompraTesteCeoStore.ativo(this)) {
                drawerItem(panel, R.drawable.ic_rcar_exit, "Encerrar simulação", "Voltar ao painel sem perder a conta") {
                    CompraTesteCeoStore.encerrar(this)
                    startActivity(Intent(this, MainActivityPainelInterno::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
                    finish()
                }
            }
        }

        drawerSection(panel, "AJUDA E EQUIPE")
        if (conta == null) {
            // Acesso administrativo separado do login dos funcionários.
            // A própria tela de autenticação exige o cargo CEO ou a conta DEV autorizada.
            drawerItem(panel, R.drawable.ic_rcar_admin, "Acesso CEO / Analista TI (DEV)", "Direção e desenvolvimento • área restrita") {
                abrirLoginInterno(UsuarioLocalRepository.PAPEL_CEO)
            }
            drawerItem(panel, R.drawable.ic_rcar_employees, "Acesso de funcionários", "RH, Financeiro, Gerência e demais equipes") {
                abrirLoginInterno(UsuarioLocalRepository.PAPEL_FUNCIONARIO)
            }
        }
        drawerItem(panel, R.drawable.ic_rcar_support, "Atendimento e suporte", "Central de ajuda") {
            startActivity(Intent(this, MainActivitySuporte::class.java))
        }
        drawerItem(panel, R.drawable.ic_rcar_info, "Sobre a RCarPremium", "Informações da loja") {
            startActivity(Intent(this, MainActivitySobre::class.java))
        }
        panel.addView(drawerText(
            "RCarPremium v3.5.14  •  ${if (conta == null) "Desconectado" else "Sessão ativa"}",
            11f, Color.rgb(135, 142, 154)
        ), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18); bottomMargin = dp(10) })
        scroll.addView(panel)
        drawerOverlay?.visibility = View.VISIBLE
        val drawer = drawerPanel ?: return
        drawer.translationX = -minOf(dp(340), resources.displayMetrics.widthPixels - dp(40)).toFloat()
        drawer.animate().translationX(0f).setInterpolator(DecelerateInterpolator()).setDuration(220).start()
    }

    private fun drawerSection(panel: LinearLayout, title: String) {
        panel.addView(drawerText(title, 11f, Color.rgb(255, 168, 81), true),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(17); bottomMargin = dp(8); leftMargin = dp(4) })
    }

    private fun drawerItem(panel: LinearLayout, icon: Int, title: String, subtitle: String, action: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = getDrawable(R.drawable.bg_drawer_menu_item)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            isClickable = true
            isFocusable = true
            contentDescription = "$title. $subtitle"
            setOnClickListener { fecharMenuLateral(); action() }
        }
        row.addView(ImageView(this).apply {
            setImageResource(icon)
            setColorFilter(Color.rgb(212, 218, 227))
            contentDescription = null
        }, LinearLayout.LayoutParams(dp(22), dp(22)).apply { rightMargin = dp(12) })
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(drawerText(title, 14f, Color.WHITE, true))
        labels.addView(drawerText(subtitle, 11f, Color.rgb(163, 171, 183)),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(this).apply {
            text = "›"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(116, 126, 138))
        }, LinearLayout.LayoutParams(dp(14), -2))
        panel.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
    }

    private fun drawerText(value: String, size: Float, color: Int, bold: Boolean = false): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun fecharMenuLateral() {
        val overlay = drawerOverlay ?: return
        val drawer = drawerPanel
        if (overlay.visibility == View.VISIBLE && drawer != null) {
            drawer.animate().translationX(-drawer.width.toFloat()).setDuration(160)
                .withEndAction { overlay.visibility = View.GONE }.start()
        } else overlay.visibility = View.GONE
    }

    /** Os atalhos do menu lateral seguem a mesma proteção do rodapé flutuante. */
    private fun abrirAreaDaConta(destino: String) {
        BottomNav.abrir(this, destino)
    }

    private fun abrirLoginInterno(papel: String) {
        if (SessaoRcar.atual(this) != null) {
            SessaoRcar.abrirPerfil(this)
            return
        }
        startActivity(Intent(this, MainActivityAcessoInterno::class.java).apply {
            putExtra(MainActivityAcessoInterno.EXTRA_PAPEL, papel)
        })
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()

    private fun abrirCategoria(nome: String) {
        startActivity(Intent(this, MainActivityListaProdutos::class.java).apply {
            putExtra("CATEGORIA", nome)
        })
    }

    private fun executarBusca(editPesquisa: EditText) {
        val texto = editPesquisa.text.toString().trim()
        if (texto.isEmpty()) {
            editPesquisa.error = "Digite o nome de um produto"
            editPesquisa.requestFocus()
        } else {
            startActivity(Intent(this, MainActivityListaProdutos::class.java).apply {
                putExtra("BUSCA_PRODUTO", texto)
            })
        }
    }
}
