package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog

/** Central de Design: CEO/DEV ou equipe autorizada INDIVIDUALMENTE pelo DEV. */
class MainActivityDesignLoja : RcarBaseActivity() {
    private val colors = RcarDesignLojaStore.modelos
    private var selected = 0
    private var pendingImageSlot = "logo"
    private lateinit var root: LinearLayout
    private lateinit var preview: LinearLayout
    private val ink = Color.rgb(17, 23, 30)
    private val white = Color.WHITE
    private val muted = Color.rgb(169, 179, 192)
    private val orange = Color.rgb(244, 166, 97)
    private val panel = Color.rgb(24, 27, 32)

    private val escolherImagem = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        if (!RcarDesignLojaStore.autorizado(this)) {
            Toast.makeText(this, "Sua permissão de design foi revogada.", Toast.LENGTH_LONG).show()
            finish()
            return@registerForActivityResult
        }
        val ok = RcarDesignLojaStore.salvarImagem(this, pendingImageSlot, uri)
        Toast.makeText(this,
            if (ok) "Imagem aplicada à vitrine deste dispositivo." else "Não foi possível importar esta imagem. Use PNG/JPEG de até 6 MB.",
            Toast.LENGTH_LONG).show()
        if (ok) render()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!permitido()) return
        selected = RcarDesignLojaStore.modelo(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(18), dp(17), dp(32))
            setBackgroundColor(Color.rgb(9, 11, 14))
        }
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(9, 11, 14))
            addView(root)
        })
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized && !permitido()) finish()
    }

    private fun permitido(): Boolean {
        if (RcarDesignLojaStore.autorizado(this)) return true
        Toast.makeText(this, "Central de Design: acesso liberado apenas por CEO/DEV ou permissão expressa do DEV.", Toast.LENGTH_LONG).show()
        finish()
        return false
    }

    private fun render() {
        root.removeAllViews()
        root.addView(button("←  Voltar ao painel", false) { finish() }, lp())
        root.addView(text("CENTRAL DE PERSONALIZAÇÃO", 11f, orange, true), lp(top=22))
        root.addView(text("Design da loja", 28f, white, true), lp(top=5))
        root.addView(text("Escolha as cores da vitrine, troque a logo ou as fotos do carrossel e veja uma prévia. Acesso especial para colaboradores autorizado exclusivamente pelo Analista TI (DEV).", 13f, muted), lp(top=6))

        root.addView(text("Prévia da vitrine", 16f, white, true), lp(top=20))
        preview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        root.addView(preview, lp(top=10))
        atualizarPreview()

        root.addView(text("Paletas profissionais", 16f, white, true), lp(top=20))
        root.addView(text("O visual selecionado muda o fundo e os detalhes do topo e do banner. Os textos continuam em alto contraste.", 12f, muted), lp(top=5))
        colors.forEachIndexed { index, theme ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(8), dp(13), dp(8))
                background = rounded(if (selected == index) Color.rgb(36, 40, 47) else panel,
                    if (selected == index) theme.realce else Color.rgb(57, 63, 73), 14)
                isClickable = true
            }
            val color = View(this).apply { background = rounded(theme.realce, theme.fundo, 40) }
            item.addView(color, LinearLayout.LayoutParams(dp(34), dp(34)))
            item.addView(text(theme.nome, 14f, white, selected == index), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin=dp(12) })
            item.addView(text(if (selected == index) "✓" else "○", 21f, theme.realce, true))
            item.setOnClickListener { selected = index; render() }
            root.addView(item, lp(top=8))
        }
        root.addView(button("Salvar paleta na loja", true) {
            val result = RcarDesignLojaStore.salvarModelo(this, selected)
            Toast.makeText(this, if (result) "Paleta publicada neste dispositivo." else "Você não tem permissão para salvar.", Toast.LENGTH_LONG).show()
        }, lp(top=14))

        root.addView(text("Fotos e logotipo", 16f, white, true), lp(top=24))
        root.addView(text("Importe PNG ou JPEG da galeria. A imagem será copiada para o armazenamento do aplicativo. Cada banner conserva o toque que abre o produto correspondente.", 12f, muted), lp(top=6))
        root.addView(imageEntry("Logotipo da loja", "logo", R.drawable.imglogo), lp(top=10))
        val products = AdminLocalStore.products(this).filter { it.ativo && it.anuncioAtivo && it.estoque > 0 }.take(8)
        for (i in 0 until maxOf(products.size, 4).coerceAtMost(8)) {
            val title = if (i < products.size) "Banner ${i + 1}: ${products[i].nome}" else "Banner ${i + 1} • reserva"
            val images = intArrayOf(R.drawable.pecasautomotiva,
                R.drawable.pecas_detalhe_freios, R.drawable.pecas_detalhe_filtros, R.drawable.pecas_detalhe_pastilhas)
            root.addView(imageEntry(title, "banner_$i", images[i % images.size]), lp(top=10))
        }
        root.addView(button("Ver loja com as alterações", false) {
            startActivity(Intent(this, MainActivitycomprasonline::class.java).putExtra("MODO_PREVIA_CEO", false))
        }, lp(top=18))
        root.addView(button("Restaurar design original", false) {
            AlertDialog.Builder(this)
                .setTitle("Restaurar visual original?")
                .setMessage("As fotos personalizadas e a paleta salvas neste dispositivo serão removidas. Produtos e demais dados da loja serão preservados.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Restaurar") { _, _ ->
                    if (RcarDesignLojaStore.restaurar(this)) {
                        selected = 0; render()
                        Toast.makeText(this, "Visual original restaurado.", Toast.LENGTH_SHORT).show()
                    }
                }.show()
        }, lp(top=10))
        root.addView(text("As alterações desta versão são locais ao aparelho. Para publicar o mesmo design a todos os clientes, será necessária sincronização com um servidor.", 11f, muted), lp(top=16))
    }

    private fun imageEntry(title: String, slot: String, defaultImage: Int): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(panel, Color.rgb(60, 66, 74), 16)
        }
        card.addView(text(title, 14f, white, true))
        val image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setBackgroundColor(Color.rgb(15, 17, 20))
        }
        RcarDesignLojaStore.carregarImagem(this, slot, image, defaultImage)
        card.addView(image, LinearLayout.LayoutParams(-1, dp(120)).apply { topMargin=dp(9) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(button("Trocar imagem", true) {
            if (!permitido()) return@button
            pendingImageSlot = slot
            escolherImagem.launch("image/*")
        }, LinearLayout.LayoutParams(0, dp(44), 1f))
        row.addView(button("Padrão", false) {
            if (!permitido()) return@button
            if (RcarDesignLojaStore.removerImagem(this, slot)) {
                Toast.makeText(this, "Imagem original restaurada.", Toast.LENGTH_SHORT).show()
                render()
            }
        }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin=dp(8) })
        card.addView(row, lp(top=10))
        return card
    }

    private fun atualizarPreview() {
        preview.removeAllViews()
        val theme = colors[selected]
        preview.background = rounded(theme.fundo, theme.realce, 18)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        RcarDesignLojaStore.carregarImagem(this, "logo", logo, R.drawable.imglogo)
        row.addView(logo, LinearLayout.LayoutParams(dp(100), dp(54)))
        row.addView(text("RCarPremium", 18f, white, true), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin=dp(8) })
        preview.addView(row)
        val img = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        RcarDesignLojaStore.carregarImagem(this, "banner_0", img, R.drawable.pecasautomotiva)
        preview.addView(img, LinearLayout.LayoutParams(-1, dp(140)).apply { topMargin=dp(10) })
        preview.addView(text("Destaques automotivos e ofertas", 16f, white, true), lp(top=10))
        preview.addView(text("Confira os produtos e as novidades da loja", 12f, theme.realce, true), lp(top=5))
        val cta = TextView(this).apply {
            text = "VER PRODUTOS  →"
            gravity = Gravity.CENTER
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(theme.fundo)
            background = rounded(theme.realce, theme.realce, 12)
        }
        preview.addView(cta, LinearLayout.LayoutParams(-1, dp(43)).apply { topMargin=dp(12) })
    }

    private fun button(label: String, primary: Boolean, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            background = rounded(if (primary) Color.rgb(108, 69, 36) else Color.rgb(35, 39, 46),
                if (primary) orange else Color.rgb(76, 82, 91), 14)
            minHeight = dp(44)
            stateListAnimator = null
            setOnClickListener { onClick() }
        }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun rounded(color: Int, stroke: Int, radiusDp: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun lp(top: Int = 0): LinearLayout.LayoutParams = LinearLayout.LayoutParams(-1, -2).apply {
        if (top > 0) topMargin = dp(top)
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
