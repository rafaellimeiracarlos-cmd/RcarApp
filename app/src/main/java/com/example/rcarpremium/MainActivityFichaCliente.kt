package com.example.rcarpremium

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ficha de cliente: consulta e edição de dados, sem alteração de cargo/credenciais. */
class MainActivityFichaCliente : RcarBaseActivity() {
    private lateinit var repo: UsuarioLocalRepository
    private lateinit var content: LinearLayout
    private lateinit var footer: LinearLayout
    private lateinit var email: String
    private val edits = linkedMapOf<String, EditText>()
    private var editando = false
    private val fundo = Color.rgb(9, 10, 12)
    private val superficie = Color.rgb(25, 27, 31)
    private val borda = Color.rgb(55, 59, 66)
    private val laranja = Color.rgb(240, 133, 42)
    private val branco = Color.WHITE
    private val cinza = Color.rgb(172, 179, 189)
    private val money = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = UsuarioLocalRepository(this)
        email = intent.getStringExtra("CLIENTE_EMAIL")?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (!autorizado()) { finish(); return }
        window.statusBarColor = fundo
        window.navigationBarColor = Color.BLACK
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(fundo) }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(16), dp(12))
        }
        header.addView(Button(this).apply {
            text = "‹"
            textSize = 27f
            setTextColor(branco)
            background = shape(superficie, borda, 14)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        header.addView(column().apply {
            addView(text("RCARPREMIUM  •  CLIENTES", 10f, laranja, true))
            addView(text("Ficha completa do cliente", 19f, branco, true), margin(3))
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) })
        root.addView(header)
        content = column().apply { setPadding(dp(16), dp(4), dp(16), dp(24)) }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        footer = column().apply {
            setPadding(dp(16), dp(10), dp(16), dp(12))
            setBackgroundColor(Color.rgb(15, 16, 19))
        }
        root.addView(footer)
        setContentView(root)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::repo.isInitialized && !autorizado()) finish()
    }

    private fun autorizado(): Boolean {
        val actor = SessaoRcar.atual(this)?.email ?: return false
        return repo.isCeo(actor) && repo.usuarioAtivo(actor) &&
            email.isNotBlank() && repo.existeUsuario(email) &&
            repo.papel(email) == UsuarioLocalRepository.PAPEL_CLIENTE
    }

    private fun render() {
        if (!autorizado()) { finish(); return }
        val c = repo.obterDetalhesCliente(email) ?: run { finish(); return }
        edits.clear()
        content.removeAllViews()
        footer.removeAllViews()
        val orders = PedidoLocalStore.listarDoCliente(this, email)

        val hero = card().apply {
            background = shape(Color.rgb(24, 24, 25), Color.rgb(132, 76, 26), 20)
            addView(text("CADASTRO DE CLIENTE", 11f, laranja, true))
            addView(text(c.nome, 24f, branco, true), margin(7))
            addView(text(c.email, 13f, cinza), margin(5))
            addView(text("CLIENTE  •  ${if (c.ativo) "ATIVO" else "INATIVO"}", 11f, Color.rgb(124, 222, 157), true), margin(12))
            addView(text("Nome, e-mail de login e tipo de conta são somente leitura. Nenhuma alteração desta ficha modifica o perfil Cliente.", 11f, cinza), margin(7))
        }
        content.addView(hero)

        val resumo = card().apply {
            addView(text("RESUMO DE COMPRAS", 11f, laranja, true))
            addView(text("${orders.size} pedido(s)  •  ${money.format(orders.sumOf { it.total })}", 18f, branco, true), margin(8))
            addView(text("Cliente desde ${if (c.criadoEm > 0) dateFormat.format(Date(c.criadoEm)) else "data não informada"}", 12f, cinza), margin(5))
        }
        content.addView(resumo, margin(12))

        section("Dados pessoais")
        field("cpf", "CPF", c.cpf, InputType.TYPE_CLASS_NUMBER)
        field("rg", "RG", c.rg)
        field("nascimento", "Data de nascimento (DD/MM/AAAA)", c.nascimento)
        section("Contatos")
        field("telefone", "Telefone principal", c.telefone, InputType.TYPE_CLASS_PHONE)
        field("whatsapp", "WhatsApp", c.whatsapp, InputType.TYPE_CLASS_PHONE)
        field("telefoneAlternativo", "Telefone alternativo", c.telefoneAlternativo, InputType.TYPE_CLASS_PHONE)
        field("contatoPreferido", "Canal preferido (WhatsApp, ligação, e-mail)", c.contatoPreferido)
        section("Endereço de entrega")
        field("cep", "CEP", c.cep, InputType.TYPE_CLASS_NUMBER)
        field("endereco", "Rua / avenida", c.endereco)
        field("numero", "Número", c.numero)
        field("complemento", "Complemento", c.complemento)
        field("bairro", "Bairro", c.bairro)
        field("cidade", "Cidade", c.cidade)
        field("estado", "Estado (UF)", c.estado)
        field("referenciaEndereco", "Ponto de referência", c.referenciaEndereco)
        section("Veículo do cliente (opcional)")
        field("placaVeiculo", "Placa", c.placaVeiculo)
        field("modeloVeiculo", "Marca / modelo / ano", c.modeloVeiculo)
        section("Atendimento e observações")
        field("observacoes", "Observações administrativas", c.observacoes, multiline = true)
        if (c.editadoEm > 0) {
            content.addView(text("Última atualização: ${dateFormat.format(Date(c.editadoEm))} • ${c.editadoPor}", 11f, cinza), margin(16))
        }
        section("Histórico de pedidos • somente leitura")
        if (orders.isEmpty()) content.addView(text("Nenhum pedido registrado neste aparelho.", 13f, cinza), margin(6))
        orders.take(12).forEach { order ->
            content.addView(card().apply {
                addView(text("Pedido #${order.id}   •   ${money.format(order.total)}", 14f, branco, true))
                addView(text("${order.status}  •  ${PedidoLocalStore.dataFormatada(order.criadoEm)}", 12f, cinza), margin(6))
                addView(text(order.resumoItens, 12f, cinza), margin(5))
            }, margin(8))
        }
        content.addView(text("Dados armazenados neste dispositivo. Para uso em produção, centralize os registros com controles de acesso e proteção de dados pessoais.", 11f, cinza), margin(20))

        if (!editando) {
            footer.addView(action("✎  Editar informações", true) {
                editando = true
                render()
            })
        } else {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(action("Cancelar", false) { editando = false; render() }, LinearLayout.LayoutParams(0, dp(52), 1f))
            row.addView(action("Salvar alterações", true) { save() }, LinearLayout.LayoutParams(0, dp(52), 1.5f).apply { leftMargin = dp(9) })
            footer.addView(row)
        }
    }

    private fun save() {
        if (!autorizado()) { Toast.makeText(this, "Sessão sem permissão.", Toast.LENGTH_LONG).show(); return }
        fun value(k: String) = edits[k]?.text?.toString()?.trim().orEmpty()
        fun digits(k: String) = value(k).filter { it.isDigit() }
        if (digits("cpf").isNotEmpty() && digits("cpf").length != 11) { edits["cpf"]?.error = "Informe 11 dígitos ou deixe vazio"; return }
        if (digits("cep").isNotEmpty() && digits("cep").length != 8) { edits["cep"]?.error = "Informe 8 dígitos ou deixe vazio"; return }
        if (value("estado").isNotEmpty() && value("estado").length != 2) { edits["estado"]?.error = "Informe a sigla da UF"; return }
        val birth = value("nascimento")
        if (birth.isNotBlank()) {
            val date = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).apply { isLenient = false }
            val valid = runCatching { date.parse(birth)?.let { date.format(it) == birth } ?: false }.getOrDefault(false)
            if (!valid) { edits["nascimento"]?.error = "Use DD/MM/AAAA"; return }
        }
        val ok = repo.salvarDetalhesCliente(
            email = email, cpf = value("cpf"), rg = value("rg"), telefone = value("telefone"),
            endereco = value("endereco"), numero = value("numero"), bairro = value("bairro"),
            cidade = value("cidade"), estado = value("estado"), cep = value("cep"),
            complemento = value("complemento"), observacoes = value("observacoes"),
            nascimento = birth, whatsapp = value("whatsapp"), telefoneAlternativo = value("telefoneAlternativo"),
            contatoPreferido = value("contatoPreferido"), referenciaEndereco = value("referenciaEndereco"),
            placaVeiculo = value("placaVeiculo"), modeloVeiculo = value("modeloVeiculo")
        )
        if (ok) {
            Toast.makeText(this, "Informações salvas; o perfil Cliente foi mantido.", Toast.LENGTH_LONG).show()
            editando = false
            render()
        } else Toast.makeText(this, "Não foi possível salvar. Verifique a sessão.", Toast.LENGTH_LONG).show()
    }

    private fun section(title: String) {
        content.addView(text(title.uppercase(Locale("pt", "BR")), 12f, laranja, true), margin(20))
    }

    private fun field(key: String, title: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT, multiline: Boolean = false) {
        val box = card()
        box.addView(text(title, 11f, cinza, true))
        if (editando) {
            val input = EditText(this).apply {
                inputType = if (multiline) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE else type
                setText(value)
                textSize = 14f
                setTextColor(branco)
                setHintTextColor(cinza)
                background = shape(Color.rgb(31, 34, 39), borda, 10)
                setPadding(dp(10), dp(10), dp(10), dp(10))
                if (multiline) { minLines = 3; gravity = Gravity.TOP or Gravity.START } else setSingleLine(true)
            }
            box.addView(input, margin(6))
            edits[key] = input
        } else {
            box.addView(text(value.ifBlank { "Não informado" }, 14f, if (value.isBlank()) cinza else branco), margin(6))
        }
        content.addView(box, margin(7))
    }

    private fun action(title: String, primary: Boolean, callback: () -> Unit) = Button(this).apply {
        text = title
        isAllCaps = false
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (primary) Color.rgb(20, 16, 11) else branco)
        background = shape(if (primary) laranja else superficie, if (primary) laranja else borda, 16)
        stateListAnimator = null
        minHeight = dp(52)
        setOnClickListener { callback() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun card() = column().apply {
        setPadding(dp(13), dp(12), dp(13), dp(12))
        background = shape(superficie, borda, 15)
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun margin(top: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
    private fun shape(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
