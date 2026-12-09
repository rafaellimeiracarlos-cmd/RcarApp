package com.example.rcarpremium

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Arquiva snapshots mensais do resultado comercial e permite exportar PDF/DOCX. */
class MainActivityFechamentoMensal : RcarBaseActivity() {
    private val orange = Color.rgb(246, 143, 43)
    private val bgColor = Color.rgb(10, 12, 15)
    private val surface = Color.rgb(24, 27, 32)
    private val muted = Color.rgb(170, 178, 187)
    private val money = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    private lateinit var container: LinearLayout
    private lateinit var periodSpinner: Spinner
    private var currentPeriod = ""
    private var pendingExport: RcarFechamentoMensalStore.Fechamento? = null

    private val createPdf = registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val report = pendingExport ?: return@registerForActivityResult
        if (uri != null) {
            val result = runCatching {
                contentResolver.openOutputStream(uri)?.use { RcarRelatorioMensalExportador.savePdf(report, it) }
                    ?: error("Não foi possível abrir o arquivo.")
            }
            Toast.makeText(this, if (result.isSuccess) "PDF exportado com sucesso." else "Não foi possível gerar o PDF: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
        }
    }
    private val createWord = registerForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) { uri ->
        val report = pendingExport ?: return@registerForActivityResult
        if (uri != null) {
            val result = runCatching {
                contentResolver.openOutputStream(uri)?.use { RcarRelatorioMensalExportador.saveWord(report, it) }
                    ?: error("Não foi possível abrir o arquivo.")
            }
            Toast.makeText(this, if (result.isSuccess) "Word exportado com sucesso." else "Não foi possível gerar o Word: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!RcarFechamentoMensalStore.temPermissao(this)) {
            Toast.makeText(this, "Acesso exclusivo de CEO/DEV.", Toast.LENGTH_LONG).show()
            finish(); return
        }
        build()
    }
    override fun onResume() {
        super.onResume()
        if (!RcarFechamentoMensalStore.temPermissao(this)) { finish(); return }
        if (::container.isInitialized && currentPeriod.isNotBlank()) renderPeriod()
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun shape(fill: Int = surface, stroke: Int = Color.rgb(67, 72, 81), radius: Int = 17) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }
    private fun label(value: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun button(value: String, accent: Boolean, click: () -> Unit) = Button(this).apply {
        text = value; textSize = 13f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (accent) Color.BLACK else Color.WHITE)
        background = shape(if (accent) orange else Color.rgb(32, 36, 42), if (accent) orange else Color.rgb(83, 91, 103), 15)
        minHeight = dp(49); stateListAnimator = null; setOnClickListener { click() }
    }
    private fun params(top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
    private fun box() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(15), dp(14), dp(15), dp(14)); background = shape()
    }
    private fun metric(title: String, number: String, desc: String): View = box().apply {
        addView(label(title, 11f, muted, true))
        addView(label(number, 20f, orange, true), params(6))
        addView(label(desc, 11f, muted), params(4))
    }
    private val periods: List<Pair<String, String>> by lazy {
        val now = Calendar.getInstance()
        val formatKey = SimpleDateFormat("yyyy-MM", Locale.ROOT)
        val formatLabel = SimpleDateFormat("MMMM yyyy", Locale("pt", "BR"))
        (0 until 36).map { offset ->
            val date = (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, -offset) }.time
            formatKey.format(date) to formatLabel.format(date).replaceFirstChar { it.titlecase(Locale("pt", "BR")) }
        }
    }
    private fun build() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bgColor) }
        val scroll = ScrollView(this)
        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(50))
        }
        container.addView(button("←  Voltar ao painel", false) { finish() }, params())
        container.addView(label("FECHAMENTO MENSAL", 12f, orange, true), params(20))
        container.addView(label("Arquivo de lucro e vendas", 25f, Color.WHITE, true), params(3))
        container.addView(label("Escolha a competência, confira os resultados e arquive uma cópia fixa para exportação.", 13f, muted), params(6))
        val heading = box()
        heading.addView(label("SELECIONAR MÊS", 12f, orange, true))
        periodSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivityFechamentoMensal, android.R.layout.simple_spinner_dropdown_item, periods.map { it.second })
            background = shape(Color.rgb(35, 39, 46), Color.rgb(105, 83, 59), 13)
            minimumHeight = dp(50)
        }
        heading.addView(periodSpinner, params(8))
        container.addView(heading, params(16))
        val placeholder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "month-content" }
        container.addView(placeholder, params(14))
        scroll.addView(container)
        root.addView(scroll, LinearLayout.LayoutParams(-1, -1))
        setContentView(root)
        periodSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentPeriod = periods[position].first
                renderPeriod()
            }
        }
        currentPeriod = periods.first().first
        renderPeriod()
    }
    private fun renderPeriod() {
        if (!::container.isInitialized || currentPeriod.isBlank()) return
        val holder = container.findViewWithTag<LinearLayout>("month-content") ?: return
        holder.removeAllViews()
        val saved = RcarFechamentoMensalStore.buscar(this, currentPeriod)
        val report = saved ?: RcarFechamentoMensalStore.calcular(this, currentPeriod)
        holder.addView(label(if (saved != null) "MÊS ARQUIVADO" else "PRÉVIA DO MÊS", 12f, if (saved != null) Color.rgb(127, 222, 170) else orange, true))
        if (saved != null) holder.addView(label("Arquivado em ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(saved.criadoEm))}", 12f, muted), params(5))
        else holder.addView(label("Ainda não arquivado. Os números podem mudar até o fechamento.", 12f, muted), params(5))
        holder.addView(metric("FATURAMENTO DO MÊS", money.format(report.faturamentoCentavos / 100.0), "${report.qtdVendas} vendas registradas"), params(12))
        holder.addView(metric("CUSTO DOS ITENS COM VALOR INFORMADO", money.format(report.custoConhecidoCentavos / 100.0), "Somente itens com custo de aquisição conhecido"), params(9))
        holder.addView(metric("LUCRO BRUTO ESTIMADO", if (report.receitaComCustoCentavos > 0) money.format(report.lucroBrutoConhecidoCentavos / 100.0) else "Não calculável", "Base: ${money.format(report.receitaComCustoCentavos / 100.0)} em vendas com custo • ${report.itensSemCusto} unidade(s) sem custo"), params(9))
        holder.addView(label("Atenção: não é lucro líquido. Custos fixos, frete, impostos e taxas não estão integralmente contemplados. Vendas sem custo não entram no lucro estimado.", 11f, muted), params(12))
        if (saved == null) {
            holder.addView(button("Arquivar resultados deste mês", true) {
                val msg = if (currentPeriod == periods.first().first)
                    "O mês ainda está em andamento. A cópia arquivada não será atualizada quando novas vendas ocorrerem. Deseja arquivar agora?"
                    else "Esta operação salva um retrato fixo das vendas e custos do período. Deseja arquivar?"
                AlertDialog.Builder(this)
                    .setTitle("Confirmar arquivo mensal")
                    .setMessage(msg)
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Arquivar") { _, _ ->
                        val snapshot = RcarFechamentoMensalStore.calcular(this, currentPeriod)
                        val success = RcarFechamentoMensalStore.arquivar(this, snapshot)
                        Toast.makeText(this, if (success) "Mês arquivado com sucesso." else "Este mês já foi arquivado.", Toast.LENGTH_LONG).show()
                        renderPeriod()
                    }.show()
            }, params(13))
        } else {
            holder.addView(button("Baixar relatório PDF", true) {
                pendingExport = saved; createPdf.launch("RCarPremium_Fechamento_${saved.periodo}.pdf")
            }, params(14))
            holder.addView(button("Baixar relatório Word (.docx)", false) {
                pendingExport = saved; createWord.launch("RCarPremium_Fechamento_${saved.periodo}.docx")
            }, params(9))
        }
        holder.addView(label("MATERIAIS VENDIDOS NO MÊS", 15f, orange, true), params(23))
        if (report.itens.isEmpty()) holder.addView(label("Nenhuma venda por produto registrada para este período.", 12f, muted), params(8))
        report.itens.take(80).forEach { item ->
            holder.addView(box().apply {
                addView(label(item.nome, 15f, Color.WHITE, true))
                addView(label("${item.unidades} unidade(s) • Vendas: ${money.format(item.vendaCentavos / 100.0)}", 12f, muted), params(6))
                addView(label("Custo identificado: ${money.format(item.custoConhecidoCentavos / 100.0)} • Sem custo: ${item.unidadesSemCusto}", 11f, muted), params(4))
            }, params(8))
        }
        holder.addView(label("ARQUIVOS ANTERIORES", 15f, orange, true), params(24))
        val archived = RcarFechamentoMensalStore.arquivos(this)
        if (archived.isEmpty()) holder.addView(label("Nenhum mês arquivado neste dispositivo.", 12f, muted), params(8))
        archived.forEach { item ->
            holder.addView(button("${item.periodo}  •  ${money.format(item.faturamentoCentavos / 100.0)}", false) {
                val index = periods.indexOfFirst { it.first == item.periodo }
                if (index >= 0) periodSpinner.setSelection(index)
            }, params(7))
        }
    }
}
