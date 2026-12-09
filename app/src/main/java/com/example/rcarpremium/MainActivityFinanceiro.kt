package com.example.rcarpremium

import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Módulo financeiro com identidade verde clara. */
class MainActivityFinanceiro : RcarBaseActivity() {
    private val u = RcarAdminUi
    private lateinit var content: LinearLayout
    private var filtro = "TODOS"
    private val money = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    private val green = Color.parseColor("#53C58A")
    private val greenSoft = Color.parseColor("#E9FFF0")
    private val greenDark = Color.parseColor("#102317")
    private val greenSurface = Color.parseColor("#152E1F")
    private val ink = Color.parseColor("#09110D")

    private val exportCsv = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                check(RcarRhFinanceiroStore.permiteFinanceiro(this)) { "Sessão sem permissão" }
                val data = RcarRhFinanceiroStore.financeiro(this)
                fun cell(value: String) = "\"" + value.replace("\"", "\"\"").replace("\n", " ") + "\""
                contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                    writer.write("\uFEFF")
                    writer.appendLine("Titulo;Tipo;Categoria;Valor (R$);Vencimento;Situacao;Responsavel;Observacao")
                    data.forEach { item ->
                        writer.appendLine(listOf(item.titulo, item.tipo, item.categoria,
                            "${item.valorCentavos / 100},${(item.valorCentavos % 100).toString().padStart(2, '0')}",
                            item.vencimento, item.situacao, item.criadoPor, item.observacao
                        ).joinToString(";") { cell(it) })
                    }
                } ?: error("Não foi possível criar o arquivo de exportação")
            }
            Toast.makeText(this, if (result.isSuccess) "Financeiro exportado em CSV." else "Erro ao exportar: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun reais(centavos: Long): String = money.format(centavos / 100.0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = u.bg
        window.navigationBarColor = Color.BLACK
        if (!autorizado()) { finish(); return }
        content = u.col(this).apply {
            setPadding(u.dp(this@MainActivityFinanceiro, 16), u.dp(this@MainActivityFinanceiro, 18), u.dp(this@MainActivityFinanceiro, 16), u.dp(this@MainActivityFinanceiro, 28))
        }
        setContentView(u.page(this, content, "Financeiro"))
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) {
            if (!autorizado()) finish() else render()
        }
    }

    private fun autorizado(): Boolean {
        if (RcarRhFinanceiroStore.permiteFinanceiro(this)) return true
        Toast.makeText(this, "Área financeira: acesso não autorizado.", Toast.LENGTH_LONG).show()
        return false
    }

    private fun render() {
        content.removeAllViews()
        content.addView(localButton("←  Voltar ao painel", false) { finish() }, u.lp(this))

        val data = RcarRhFinanceiroStore.financeiro(this)
        val recebido = data.filter { it.tipo == RcarRhFinanceiroStore.RECEITA && it.situacao == RcarRhFinanceiroStore.LIQUIDADO }.sumOf { it.valorCentavos }
        val pago = data.filter { it.tipo == RcarRhFinanceiroStore.DESPESA && it.situacao == RcarRhFinanceiroStore.LIQUIDADO }.sumOf { it.valorCentavos }
        val receber = data.filter { it.tipo == RcarRhFinanceiroStore.RECEITA && it.situacao == RcarRhFinanceiroStore.PENDENTE }.sumOf { it.valorCentavos }
        val pagar = data.filter { it.tipo == RcarRhFinanceiroStore.DESPESA && it.situacao == RcarRhFinanceiroStore.PENDENTE }.sumOf { it.valorCentavos }

        val hero = u.card(this).apply {
            background = u.shape(this@MainActivityFinanceiro, greenSoft, green, 22)
            addView(u.text(this@MainActivityFinanceiro, "PAINEL FINANCEIRO", 12f, green, true))
            addView(u.text(this@MainActivityFinanceiro, "Gestão Financeira", 30f, ink, true), u.lp(this@MainActivityFinanceiro, 6))
            addView(u.text(this@MainActivityFinanceiro, "Contas a pagar, contas a receber, vencimentos e fluxo demonstrativo.", 13f, Color.parseColor("#355545")), u.lp(this@MainActivityFinanceiro, 6))
            addView(u.text(this@MainActivityFinanceiro, "Saldo líquido baixado: ${reais(recebido - pago)}", 16f, ink, true), u.lp(this@MainActivityFinanceiro, 12))
        }
        content.addView(hero, u.lp(this, 16))

        val row1 = u.row(this)
        row1.addView(metricCard("A receber", reais(receber), "pendente"), LinearLayout.LayoutParams(0, -2, 1f))
        row1.addView(metricCard("A pagar", reais(pagar), "pendente"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = u.dp(this@MainActivityFinanceiro, 10) })
        content.addView(row1, u.lp(this, 12))
        val row2 = u.row(this)
        row2.addView(metricCard("Recebido", reais(recebido), "liquidado"), LinearLayout.LayoutParams(0, -2, 1f))
        row2.addView(metricCard("Pago", reais(pago), "liquidado"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = u.dp(this@MainActivityFinanceiro, 10) })
        content.addView(row2, u.lp(this, 10))

        content.addView(localButton("+  Novo lançamento", true) { novoLancamento() }, u.lp(this, 14))
        content.addView(localButton("Exportar lançamentos em CSV", false) {
            exportCsv.launch("RCarPremium_Financeiro_${SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())}.csv")
        }, u.lp(this, 8))
        content.addView(u.text(this, "LANÇAMENTOS", 14f, green, true), u.lp(this, 20))

        val filters = u.row(this)
        listOf("TODOS", "RECEITA", "DESPESA", "PENDENTE").forEachIndexed { index, selection ->
            val label = when (selection) {
                "TODOS" -> "Todos"
                "RECEITA" -> "Receitas"
                "DESPESA" -> "Despesas"
                else -> "Pendentes"
            }
            val button = localButton(label, filtro == selection) { filtro = selection; render() }
            button.textSize = 10.5f
            filters.addView(button, LinearLayout.LayoutParams(0, u.dp(this, 42), 1f).apply { if (index > 0) leftMargin = u.dp(this@MainActivityFinanceiro, 5) })
        }
        content.addView(filters, u.lp(this, 8))

        val filtered = data.filter {
            filtro == "TODOS" || it.tipo == filtro || (filtro == "PENDENTE" && it.situacao == RcarRhFinanceiroStore.PENDENTE)
        }
        val hoje = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        if (filtered.isEmpty()) {
            content.addView(u.text(this, "Nenhum lançamento nesta seleção.", 13f, u.muted), u.lp(this, 16))
        }
        filtered.forEach { item ->
            val card = u.card(this).apply {
                background = u.shape(this@MainActivityFinanceiro, greenSurface, Color.parseColor("#3F7D59"), 18)
                val typeColor = if (item.tipo == RcarRhFinanceiroStore.RECEITA) Color.parseColor("#94FFD0") else Color.parseColor("#FFE39B")
                addView(u.text(this@MainActivityFinanceiro, item.titulo, 16f, Color.WHITE, true))
                addView(u.text(this@MainActivityFinanceiro, "${item.tipo}  •  ${item.categoria}", 11f, typeColor, true), u.lp(this@MainActivityFinanceiro, 5))
                addView(u.text(this@MainActivityFinanceiro, reais(item.valorCentavos), 24f, greenSoft, true), u.lp(this@MainActivityFinanceiro, 9))
                addView(u.text(this@MainActivityFinanceiro, "Vencimento: ${item.vencimento}  •  ${item.situacao}", 12f,
                    if (item.situacao == RcarRhFinanceiroStore.PENDENTE && item.vencimento < hoje) Color.parseColor("#FFB3B3") else greenSoft), u.lp(this@MainActivityFinanceiro, 5))
                if (item.observacao.isNotBlank()) addView(u.text(this@MainActivityFinanceiro, item.observacao, 12f, Color.WHITE), u.lp(this@MainActivityFinanceiro, 6))
                addView(u.text(this@MainActivityFinanceiro, "Responsável: ${item.criadoPor}", 10f, Color.parseColor("#B9D5C2")), u.lp(this@MainActivityFinanceiro, 5))
                if (item.situacao == RcarRhFinanceiroStore.PENDENTE) {
                    val row = u.row(this@MainActivityFinanceiro)
                    val settleLabel = if (item.tipo == RcarRhFinanceiroStore.RECEITA) "Registrar recebimento" else "Registrar pagamento"
                    row.addView(localButton(settleLabel, true) {
                        confirmarAlteracao(item.id, RcarRhFinanceiroStore.LIQUIDADO, settleLabel)
                    }, LinearLayout.LayoutParams(0, u.dp(this@MainActivityFinanceiro, 44), 1.6f))
                    row.addView(localButton("Cancelar", false) {
                        confirmarAlteracao(item.id, RcarRhFinanceiroStore.CANCELADO, "Cancelar lançamento")
                    }, LinearLayout.LayoutParams(0, u.dp(this@MainActivityFinanceiro, 44), 1f).apply { leftMargin = u.dp(this@MainActivityFinanceiro, 8) })
                    addView(row, u.lp(this@MainActivityFinanceiro, 12))
                }
            }
            content.addView(card, u.lp(this, 10))
        }

        content.addView(u.text(this, "Fluxo financeiro demonstrativo e local. Não há conciliação bancária, emissão fiscal ou integração com contas reais nesta versão.", 11f, Color.parseColor("#B9D5C2")), u.lp(this, 18))
    }

    private fun confirmarAlteracao(id: String, novo: String, descricao: String) {
        AlertDialog.Builder(this)
            .setTitle(descricao)
            .setMessage("Confirma esta operação? Ela ficará identificada pelo usuário e pela data.")
            .setNegativeButton("Voltar", null)
            .setPositiveButton("Confirmar") { _, _ ->
                val ok = runCatching { RcarRhFinanceiroStore.mudarSituacaoFinanceira(this, id, novo) }.getOrDefault(false)
                Toast.makeText(this, if (ok) "Lançamento atualizado." else "Não foi possível salvar.", Toast.LENGTH_SHORT).show()
                render()
            }.show()
    }

    private fun novoLancamento() {
        val types = listOf("RECEITA", "DESPESA")
        val categories = listOf("Vendas", "Fornecedor", "Folha de pagamento", "Aluguel", "Impostos", "Frete", "Serviços", "Outros")
        val form = u.col(this).apply {
            setPadding(u.dp(this@MainActivityFinanceiro, 14), u.dp(this@MainActivityFinanceiro, 12), u.dp(this@MainActivityFinanceiro, 14), u.dp(this@MainActivityFinanceiro, 10))
        }
        form.addView(u.text(this, "Tipo", 12f, green, true))
        val typeSpinner = u.spinner(this, types)
        form.addView(typeSpinner, u.lp(this, 6))
        form.addView(u.text(this, "Categoria", 12f, green, true), u.lp(this, 10))
        val categorySpinner = u.spinner(this, categories)
        form.addView(categorySpinner, u.lp(this, 6))
        val description = u.field(this, "Descrição: ex. Compra de mercadorias")
        val price = u.field(this, "Valor: 150,00", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        val due = u.field(this, "Vencimento: AAAA-MM-DD").apply { setText(today) }
        val notes = u.field(this, "Observação (opcional)")
        form.addView(description, u.lp(this, 12))
        form.addView(price, u.lp(this, 9))
        form.addView(due, u.lp(this, 9))
        form.addView(notes, u.lp(this, 9))
        val dialog = AlertDialog.Builder(this)
            .setTitle("Novo lançamento financeiro")
            .setView(form)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val cents = RcarRhFinanceiroStore.valorEmCentavos(price.text.toString())
                if (cents == null) {
                    Toast.makeText(this, "Informe um valor positivo com até duas casas decimais.", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                val result = runCatching {
                    RcarRhFinanceiroStore.criarLancamento(
                        this,
                        description.text.toString(),
                        types[typeSpinner.selectedItemPosition],
                        categories[categorySpinner.selectedItemPosition],
                        cents,
                        due.text.toString().trim(),
                        notes.text.toString().trim()
                    )
                }
                val error = result.exceptionOrNull()
                if (error != null) Toast.makeText(this, error.message ?: "Dados inválidos.", Toast.LENGTH_LONG).show()
                else if (result.getOrDefault(false)) {
                    dialog.dismiss()
                    Toast.makeText(this, "Lançamento registrado.", Toast.LENGTH_SHORT).show()
                    render()
                } else Toast.makeText(this, "Erro ao salvar registro.", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    private fun localButton(label: String, filled: Boolean, action: () -> Unit): android.widget.Button =
        android.widget.Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(if (filled) ink else greenSoft)
            background = u.shape(this@MainActivityFinanceiro, if (filled) green else greenSurface, if (filled) green else Color.parseColor("#3F7D59"), 15)
            stateListAnimator = null
            setOnClickListener { action() }
        }

    private fun metricCard(title: String, value: String, subtitle: String): LinearLayout = u.card(this).apply {
        background = u.shape(this@MainActivityFinanceiro, greenSurface, Color.parseColor("#3F7D59"), 18)
        addView(u.text(this@MainActivityFinanceiro, title.uppercase(Locale.ROOT), 10f, Color.parseColor("#B9D5C2"), true))
        addView(u.text(this@MainActivityFinanceiro, value, 20f, Color.WHITE, true), u.lp(this@MainActivityFinanceiro, 7))
        addView(u.text(this@MainActivityFinanceiro, subtitle, 11f, Color.parseColor("#B9D5C2")), u.lp(this@MainActivityFinanceiro, 3))
    }
}
