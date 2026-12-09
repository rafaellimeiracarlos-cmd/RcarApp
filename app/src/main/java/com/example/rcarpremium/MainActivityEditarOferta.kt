package com.example.rcarpremium

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import java.text.NumberFormat
import java.util.Locale

/** Formulário exclusivo de campanha: nenhuma ação do card fica sem destino. */
class MainActivityEditarOferta : RcarBaseActivity() {
    companion object { const val EXTRA_PRODUTO = "EXTRA_PRODUTO_OFERTA" }
    private val accent = Color.rgb(249, 139, 29)
    private val textColor = Color.WHITE
    private val secondary = Color.rgb(187, 196, 208)
    private val money = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    private lateinit var percentInput: EditText
    private lateinit var daysInput: EditText
    private lateinit var borderChoice: Spinner
    private lateinit var preview: TextView
    private lateinit var product: AdminProduto
    private val colors = listOf(
        "Laranja RCarPremium" to Color.rgb(255, 126, 0),
        "Dourado premium" to Color.rgb(218, 171, 80),
        "Verde oferta" to Color.rgb(63, 181, 121),
        "Azul destaque" to Color.rgb(60, 137, 229),
        "Grafite" to Color.rgb(111, 120, 136)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!authorized()) { Toast.makeText(this, "Acesso restrito a CEO/DEV.", Toast.LENGTH_LONG).show(); finish(); return }
        val name = intent.getStringExtra(EXTRA_PRODUTO).orEmpty()
        val found = AdminLocalStore.products(this).firstOrNull { it.nome.equals(name, true) }
        if (found == null) { Toast.makeText(this, "Produto não encontrado.", Toast.LENGTH_LONG).show(); finish(); return }
        product = found
        build()
    }
    private fun authorized(): Boolean {
        val actor = SessaoRcar.atual(this)?.email ?: return false
        val repo = UsuarioLocalRepository(this)
        return repo.isCeo(actor) && repo.usuarioAtivo(actor) && !repo.exigeTrocaSenha(actor)
    }
    private fun box(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.rgb(27, 30, 35)); cornerRadius = dp(15).toFloat(); setStroke(dp(1), Color.rgb(73, 78, 87))
    }
    private fun text(s: String, size: Float, color: Int = textColor, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun button(s: String, main: Boolean, action: () -> Unit) = Button(this).apply {
        text = s; isAllCaps = false; textSize = 14f; typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (main) Color.BLACK else Color.WHITE)
        background = GradientDrawable().apply { setColor(if (main) accent else Color.rgb(37, 42, 49)); cornerRadius = dp(15).toFloat(); setStroke(dp(1), if (main) accent else Color.rgb(89, 98, 112)) }
        stateListAnimator = null; minHeight = dp(49); setOnClickListener { action() }
    }
    private fun field(hint: String, value: String): EditText = EditText(this).apply {
        inputType = InputType.TYPE_CLASS_NUMBER; setSingleLine(true); setText(value); this.hint = hint
        setTextColor(textColor); setHintTextColor(secondary); textSize = 16f
        background = box(); setPadding(dp(14), 0, dp(14), 0); minHeight = dp(54)
    }
    private fun build() {
        val existing = AdminLocalStore.offerConfig(this, product.nome)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(9, 11, 15)) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(20), dp(18), dp(35)) }
        content.addView(button("←  Voltar", false) { finish() })
        content.addView(text("CAMPANHA DO PRODUTO", 12f, accent, true), LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(20) })
        content.addView(text(if (existing == null) "Criar promoção" else "Editar promoção", 26f, textColor, true))
        content.addView(text(product.nome, 18f, textColor, true), LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(16) })
        content.addView(text("Preço normal: ${money.format(product.preco)} • Estoque: ${product.estoque}", 13f, secondary), LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(5) })
        content.addView(text("DESCONTO (%)", 12f, accent, true), LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(24) })
        percentInput = field("1 a 90", (existing?.percent ?: 10).toString())
        content.addView(percentInput, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(8) })
        content.addView(text("DURAÇÃO (DIAS)", 12f, accent, true), LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(17) })
        daysInput = field("1 a 90", (existing?.diasRestantes()?.coerceAtLeast(1) ?: 7).toString())
        content.addView(daysInput, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(8) })
        content.addView(text("COR DA BORDA PROMOCIONAL", 12f, accent, true), LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(17) })
        borderChoice = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivityEditarOferta, android.R.layout.simple_spinner_dropdown_item, colors.map { it.first })
            background = box()
            setPadding(dp(7), 0, dp(7), 0)
            setSelection(colors.indexOfFirst { it.second == existing?.borderColor }.coerceAtLeast(0))
        }
        content.addView(borderChoice, LinearLayout.LayoutParams(-1, dp(55)).apply { topMargin = dp(8) })
        preview = text("Prévia do desconto", 16f, accent, true).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = box()
        }
        content.addView(preview, LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(18) })
        val updatePreview = {
            val value = percentInput.text.toString().toIntOrNull()?.coerceIn(0,90) ?: 0
            preview.text = "${product.nome}\n${money.format(product.preco * (100 - value) / 100.0)}  •  $value% OFF"
            // Calcula a cor antes do apply: GradientDrawable também tem uma propriedade
            // chamada `colors` (IntArray?), que ocultava nossa lista e causava
            // três erros de compilação nesta linha.
            val selectedBorderColor = colors.getOrElse(borderChoice.selectedItemPosition) { colors[0] }.second
            preview.background = GradientDrawable().apply {
                setColor(Color.rgb(25,27,31)); cornerRadius = dp(15).toFloat()
                setStroke(dp(2), selectedBorderColor)
            }
        }
        percentInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { updatePreview() }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        borderChoice.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) { updatePreview() }
        }
        content.addView(button("Salvar promoção", true) { saveOffer() }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(20) })
        if (existing != null) content.addView(button("Encerrar promoção", false) {
            AlertDialog.Builder(this).setTitle("Encerrar promoção?")
                .setMessage("O desconto de ${product.nome} será retirado da vitrine.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Encerrar") { _, _ ->
                    if (authorized()) { AdminLocalStore.removeOffer(this, product.nome); setResult(RESULT_OK); finish() }
                }.show()
        }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) })
        scroll.addView(content); root.addView(scroll, LinearLayout.LayoutParams(-1,-1)); setContentView(root)
        updatePreview()
    }
    private fun saveOffer() {
        if (!authorized()) { Toast.makeText(this, "Sessão inválida.", Toast.LENGTH_LONG).show(); return }
        val percent = percentInput.text.toString().toIntOrNull()
        val days = daysInput.text.toString().toIntOrNull()
        if (percent == null || percent !in 1..90 || days == null || days !in 1..90) {
            Toast.makeText(this, "Informe desconto e duração de 1 a 90.", Toast.LENGTH_LONG).show(); return
        }
        val color = colors.getOrElse(borderChoice.selectedItemPosition) { colors[0] }.second
        AdminLocalStore.saveOfferConfig(this, product.nome, percent, color, days)
        Toast.makeText(this, "Promoção salva e atualizada na loja.", Toast.LENGTH_LONG).show()
        setResult(RESULT_OK)
        finish()
    }
    private fun dp(n: Int) = (resources.displayMetrics.density * n).toInt()
}
