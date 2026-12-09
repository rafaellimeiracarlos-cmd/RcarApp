package com.example.rcarpremium

import android.graphics.Color
import android.content.Intent
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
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
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Conferência do funcionário e aprovação/ajustes auditados pelo CEO. */
class MainActivityConferenciaEstoque : AppCompatActivity() {
    private val orange = Color.rgb(255, 122, 0)
    private val white = Color.WHITE
    private val muted = Color.rgb(182, 186, 194)
    private lateinit var root: LinearLayout
    private lateinit var listArea: LinearLayout
    private lateinit var scroll: ScrollView
    private var manualLines = mutableListOf<ConferenciaLinha>()
    private var modoEntrada: String = "TODAS"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val conta = SessaoRcar.atual(this)
        val repo = UsuarioLocalRepository(this)
        if (conta == null || !(repo.isCeo(conta.email) || repo.temPermissao(conta.email, "conferir_recebimento") ||
                    repo.temPermissao(conta.email, "cadastrar_produtos") || repo.temPermissao(conta.email, "lancar_notas") ||
                    (conta.papel == UsuarioLocalRepository.PAPEL_GERENTE && repo.temPermissao(conta.email, "gerenciar_estoque")))) {
            Toast.makeText(this, "Sem permissão para conferir recebimentos.", Toast.LENGTH_LONG).show()
            finish(); return
        }
        modoEntrada = intent.getStringExtra("MODO_CONFERENCIA").orEmpty().ifBlank { "TODAS" }
        build()
    }

    override fun onResume() {
        super.onResume()
        if (::listArea.isInitialized) {
            val actor = SessaoRcar.atual(this)
            if (actor == null || !UsuarioLocalRepository(this).usuarioAtivo(actor.email)) {
                finish(); return
            }
            renderList()
        }
    }
    private fun ceo(): Boolean = SessaoRcar.atual(this)?.let { UsuarioLocalRepository(this).isCeo(it.email) } == true
    private fun supervisao(): Boolean = EstoqueConferenciaStore.podeSupervisionar(this)

    private fun build() {
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFF090909.toInt()) }
        scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(40))
        }
        root.addView(ImageView(this).apply {
            setImageResource(R.drawable.imglogo); scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "RCarPremium"
        }, LinearLayout.LayoutParams(-1, dp(73)))
        root.addView(label("CONFERÊNCIA DE RECEBIMENTOS", 22f, orange, true), lp(10))
        root.addView(label(if (ceo()) "Gestão e aprovação dos recebimentos" else if (supervisao())
            "Supervisão do gerente • reabrir e corrigir contagens" else
            "Conferência física com câmera e digitação manual", 13f, muted), lp(5))
        root.addView(button("← VOLTAR AO PAINEL", false) { finish() }, lp(12))
        root.addView(card().apply {
            addView(label(when (modoEntrada) {
                "NOTA" -> "CONFERIR COM NOTA FISCAL"
                "SEM_NOTA" -> "CONFERIR SEM NOTA FISCAL"
                else -> "ENTRADA SEGURA NO ESTOQUE"
            }, 15f, orange, true))
            addView(label("A conferência fica pendente até aprovação do CEO. Uma quantidade contada não aumenta o estoque automaticamente. Todo ajuste tem responsável e justificativa.", 12f, muted), lp(8))
            if (modoEntrada != "SEM_NOTA") {
                addView(button("▣  ABRIR / IMPORTAR NF-e PARA CONFERÊNCIA", true) {
                    startActivity(android.content.Intent(this@MainActivityConferenciaEstoque, MainActivityImportarNota::class.java))
                }, lp(12))
            }
            if (modoEntrada != "NOTA") {
                addView(button("◫  CONFERIR SEM NOTA • CÂMERA / DIGITAR", modoEntrada == "SEM_NOTA") {
                    manualForm()
                }, lp(8))
            }
        }, lp(15))
        root.addView(card().apply {
            addView(label("DOIS CAMINHOS DE CONFERÊNCIA", 14f, orange, true))
            addView(label("COM NOTA: importe XML, vincule as peças e conte cada unidade.\nSEM NOTA: escolha produtos já cadastrados e conte pela câmera ou digitação. A referência é opcional.\nFinalize para solicitar aprovação do CEO. Nenhum saldo entra no estoque até essa aprovação.", 12f, muted), lp(8))
        }, lp(12))
        root.addView(label("CONFERÊNCIAS E HISTÓRICO", 18f, white, true), lp(21))
        listArea = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listArea, lp(6))
        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        outer.addView(floatingFooter(), LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(outer)
        renderList()
        val openId = intent.getStringExtra("ABRIR_CONFERENCIA_ID").orEmpty()
        if (openId.isNotBlank()) {
            intent.removeExtra("ABRIR_CONFERENCIA_ID")
            root.post {
                val doc = EstoqueConferenciaStore.list(this).firstOrNull { it.id == openId }
                if (doc != null && EstoqueConferenciaStore.podeEditar(this, doc)) abrirContagem(doc.id)
            }
        } else {
            val entryMode = intent.getStringExtra("MODO_CONFERENCIA").orEmpty()
            val suggestedProduct = intent.getStringExtra("PRODUTO_PRESELECIONADO").orEmpty()
            intent.removeExtra("MODO_CONFERENCIA")
            intent.removeExtra("PRODUTO_PRESELECIONADO")
            if (entryMode == "SEM_NOTA") {
                root.post { manualForm(suggestedProduct) }
            } else if (entryMode == "NOTA") {
                root.post {
                    scroll.smoothScrollTo(0, 0)
                    notice("Escolha uma conferência de NF-e existente ou importe o XML da nota. Não é necessário criar recebimento manual.")
                }
            }
        }
    }

    private fun renderList() {
        listArea.removeAllViews()
        val account = SessaoRcar.atual(this)?.email.orEmpty()
        val all = EstoqueConferenciaStore.list(this)
            .filter { supervisao() || it.funcionario.equals(account, true) }
            .filter { when (modoEntrada) {
                "NOTA" -> it.origem == "NFE"
                "SEM_NOTA" -> it.origem == "MANUAL"
                else -> true
            } }
            .sortedWith(compareBy<ConferenciaEstoque> {
                when (it.situacao) {
                    EstoqueConferenciaStore.EM_CONFERENCIA, EstoqueConferenciaStore.REABERTA, EstoqueConferenciaStore.DEVOLVIDA -> 0
                    EstoqueConferenciaStore.PENDENTE -> 1
                    else -> 2
                }
            }
                .thenByDescending { it.criadoEm })
        val waiting = all.count { it.situacao == EstoqueConferenciaStore.PENDENTE }
        val inProgress = all.count { it.situacao in setOf(EstoqueConferenciaStore.EM_CONFERENCIA, EstoqueConferenciaStore.REABERTA, EstoqueConferenciaStore.DEVOLVIDA) }
        listArea.addView(label("$inProgress em conferência • $waiting aguardando CEO • ${all.size} registros", 13f, orange, true), lp(3))
        if (all.isEmpty()) listArea.addView(card().apply {
            addView(label("Nenhuma conferência neste tipo de recebimento.", 14f, white))
            addView(label(when (modoEntrada) {
                "NOTA" -> "Importe o XML da NF-e para criar uma conferência vinculada aos itens da nota."
                "SEM_NOTA" -> "Abra a conferência sem nota e escolha as peças para contagem."
                else -> "Importe o XML da nota ou crie uma conferência sem nota fiscal."
            }, 12f, muted), lp(7))
        }, lp(12))
        all.forEach { doc -> listArea.addView(conferenceCard(doc), lp(11)) }
    }

    private fun conferenceCard(doc: ConferenciaEstoque): View {
        val c = card()
        val statusColor = when (doc.situacao) {
            EstoqueConferenciaStore.APROVADA -> Color.rgb(110, 224, 160)
            EstoqueConferenciaStore.DEVOLVIDA, EstoqueConferenciaStore.REABERTA -> Color.rgb(255, 191, 105)
            EstoqueConferenciaStore.EM_CONFERENCIA -> Color.rgb(104, 180, 255)
            else -> orange
        }
        c.addView(label("${doc.situacao}  •  ${doc.origem}", 12f, statusColor, true))
        c.addView(label("${doc.documento} • ${doc.linhas.size} itens", 17f, white, true), lp(6))
        c.addView(label("Conferente: ${doc.funcionario}\n${doc.fornecedor}\n${date(doc.criadoEm)}", 11f, muted), lp(5))
        if (doc.observacao.isNotBlank()) c.addView(label("Observações: ${doc.observacao}", 12f, muted), lp(7))
        val ultimoPedidoCorrecao = doc.eventos.indexOfLast { it.acao == "CORRECAO_SOLICITADA" }
        val ultimoAjuste = doc.eventos.indexOfLast { it.acao == "AJUSTE_ESTOQUE" }
        if (doc.situacao == EstoqueConferenciaStore.APROVADA && ultimoPedidoCorrecao > ultimoAjuste) {
            c.addView(label("⚠ CORREÇÃO SOLICITADA — aguardando análise do CEO", 12f, orange, true), lp(9))
        }
        doc.linhas.forEach { line ->
            val diff = line.previsto > 0 && line.contado != line.previsto
            c.addView(label("${line.numero}. ${line.produto}", 13f, white, true), lp(11))
            c.addView(label("Previsto: ${if (doc.origem == "MANUAL" && line.previsto == 0) "não informado" else line.previsto.toString()}  •  Conferido: ${line.contado}" +
                if (doc.situacao == EstoqueConferenciaStore.APROVADA) "  •  Aprovado: ${line.aprovado}" else "",
                12f, if (diff) Color.rgb(255, 183, 65) else muted), lp(3))
            if (diff) c.addView(label("⚠ Divergência na contagem", 11f, orange, true))
        }
        if (doc.eventos.isNotEmpty()) {
            c.addView(label("HISTÓRICO", 12f, orange, true), lp(13))
            doc.eventos.takeLast(6).forEach { event ->
                c.addView(label("${date(event.data)} · ${event.autor}\n${event.acao}: ${event.detalhe}", 11f, muted), lp(5))
            }
        }
        when {
            EstoqueConferenciaStore.podeEditar(this, doc) -> {
                c.addView(button("▣  CONFERIR ITENS • CÂMERA OU DIGITAR", true) { abrirContagem(doc.id) }, lp(14))
            }
            doc.situacao == EstoqueConferenciaStore.PENDENTE -> {
                if (ceo()) {
                    c.addView(button("✓ APROVAR ENTRADA NO ESTOQUE REAL", true) { approveDialog(doc) }, lp(14))
                    c.addView(button("↶ DEVOLVER PARA CORREÇÃO", false) { returnDialog(doc) }, lp(8))
                }
                if (EstoqueConferenciaStore.podeReabrir(this, doc)) {
                    c.addView(button("↻ REABRIR CONFERÊNCIA (REGISTRA MOTIVO)", false) { reabrirDialog(doc) }, lp(8))
                }
            }
            doc.situacao == EstoqueConferenciaStore.APROVADA -> {
                if (ceo()) {
                    c.addView(button("✎ AJUSTAR ESTOQUE COM AUDITORIA", false) { adjustmentDialog(doc) }, lp(14))
                } else if (doc.funcionario.equals(SessaoRcar.atual(this)?.email, true) || supervisao()) {
                    c.addView(button("⚠ INFORMAR ERRO APÓS APROVAÇÃO", false) { reportarErroDialog(doc) }, lp(14))
                }
            }
        }
        return c
    }

    /** Nota aberta: câmera soma uma unidade por leitura, digitação serve para lotes/caixas. */
    private fun abrirContagem(conferenciaId: String) {
        val current = EstoqueConferenciaStore.list(this).firstOrNull { it.id == conferenciaId } ?: return
        if (!EstoqueConferenciaStore.podeEditar(this, current)) {
            notice("Reabra a conferência antes de alterar a contagem.")
            return
        }
        val form = formBox("CONFERÊNCIA FÍSICA • ${if (current.origem == "MANUAL") "SEM NOTA" else "COM NF-e"}")
        form.addView(label("Leia o código de barras pela câmera, digite o código ou informe a quantidade. Cada leitura válida acrescenta uma unidade e salva o progresso. Itens desconhecidos nunca são somados.", 12f, muted), lp(8))
        val counter = label("", 14f, orange, true)
        form.addView(counter, lp(12))
        val barcodeInput = field("Código de barras / SKU (opcional)").apply {
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        }
        form.addView(barcodeInput, lp(10))
        val registerTyped = button("✓  REGISTRAR CÓDIGO DIGITADO", false) { }
        form.addView(registerTyped, lp(8))
        val scannedItems = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        form.addView(scannedItems, lp(8))
        val note = field("Observações ou divergências na conferência").apply {
            setText(current.observacao)
            minLines = 2
        }
        form.addView(note, lp(12))
        val dialog = AlertDialog.Builder(this)
            .setTitle("Conferir • ${current.documento}")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("Fechar", null)
            .setNeutralButton("LER CÓDIGO", null)
            .setPositiveButton("ENVIAR AO CEO", null)
            .create()

        fun refresh() {
            val conf = EstoqueConferenciaStore.list(this).firstOrNull { it.id == conferenciaId } ?: return
            scannedItems.removeAllViews()
            val totalCount = conf.linhas.sumOf { it.contado }
            val totalExpected = conf.linhas.sumOf { it.previsto }
            val divergences = conf.linhas.count { it.previsto > 0 && it.contado != it.previsto }
            counter.text = if (totalExpected > 0) "$totalCount conferidas de $totalExpected previstas • $divergences divergência(s)" else
                "$totalCount unidade(s) conferida(s) • sem quantidade prevista (recebimento avulso)"
            conf.linhas.forEach { item ->
                val row = card()
                row.addView(label("${item.numero}. ${item.produto}", 14f, white, true))
                row.addView(label("Código de barras: ${item.ean.ifBlank { "não informado" }} • SKU: ${item.sku.ifBlank { "não informado" }}", 11f, muted), lp(5))
                val divergence = item.previsto > 0 && item.contado != item.previsto
                row.addView(label("Previsto: ${if (item.previsto == 0 && conf.origem == "MANUAL") "não informado" else item.previsto.toString()}  •  Conferido: ${item.contado}", 13f,
                    if (divergence) Color.rgb(255, 186, 75) else Color.rgb(93, 222, 151), true), lp(7))
                row.addView(button("DIGITAR QUANTIDADE / AJUSTAR LOTE", false) {
                    editarQuantidade(conferenciaId, item) { if (dialog.isShowing) refresh() }
                }, lp(8))
                row.addView(button("AJUSTAR VÍNCULO COM PRODUTO", false) {
                    editarVinculo(conferenciaId, item) { if (dialog.isShowing) refresh() }
                }, lp(5))
                scannedItems.addView(row, lp(9))
            }
        }
        dialog.setOnShowListener {
            RcarDialogUi.styleDialog(dialog)
            registerTyped.setOnClickListener {
                val barcode = barcodeInput.text.toString().trim()
                if (barcode.isBlank()) {
                    barcodeInput.error = "Digite o código da peça"
                } else {
                    runCatching { EstoqueConferenciaStore.registrarLeitura(this, conferenciaId, barcode) }
                        .onSuccess { line ->
                            barcodeInput.text.clear()
                            notice("✓ ${line.produto}: ${line.contado} unidade(s) conferida(s).")
                            refresh()
                        }.onFailure { errorMessage(it) }
                }
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                escanearCodigo(conferenciaId) { if (dialog.isShowing) refresh() }
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val latest = EstoqueConferenciaStore.list(this).firstOrNull { it.id == conferenciaId } ?: return@setOnClickListener
                val diff = latest.linhas.filter { it.previsto > 0 && it.contado != it.previsto }
                val summary = if (diff.isEmpty()) "Contagem registrada. Se não havia quantidade prevista, o CEO avaliará as unidades declaradas." else
                    "${diff.size} item(ns) apresentam divergência. A justificativa é obrigatória."
                AlertDialog.Builder(this).setTitle("Enviar contagem ao CEO?")
                    .setMessage("$summary\n\n${latest.linhas.sumOf { it.contado }} unidades contabilizadas. O estoque ainda NÃO será alterado.")
                    .setNegativeButton("Revisar", null)
                    .setPositiveButton("ENVIAR") { _, _ ->
                        runCatching { EstoqueConferenciaStore.finalizarContagem(this, conferenciaId, note.text.toString()) }
                            .onSuccess {
                                notice("Contagem enviada ao CEO. Nenhum estoque alterado.")
                                dialog.dismiss(); renderList()
                            }.onFailure { errorMessage(it) }
                    }.show()
            }
        }
        dialog.show()
        refresh()
    }

    private fun escanearCodigo(conferenciaId: String, onUpdate: () -> Unit) {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E, Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_ITF, Barcode.FORMAT_QR_CODE
            ).enableAutoZoom().build()
        runCatching { GmsBarcodeScanning.getClient(this, options).startScan() }
            .onSuccess { task ->
                task.addOnSuccessListener { scanned ->
                    val value = scanned.rawValue.orEmpty()
                    runCatching { EstoqueConferenciaStore.registrarLeitura(this, conferenciaId, value) }
                        .onSuccess { line ->
                            val original = EstoqueConferenciaStore.list(this).firstOrNull { it.id == conferenciaId }
                                ?.linhas?.firstOrNull { it.numero == line.numero }
                            notice("✓ ${line.produto}: ${line.contado} unidade(s)." +
                                if (original != null && original.previsto > 0 && line.contado > original.previsto) " Atenção: acima do previsto." else "")
                            onUpdate()
                        }.onFailure { errorMessage(it) }
                }.addOnFailureListener {
                    errorMessage(IllegalStateException("Não foi possível abrir a câmera. Verifique o Google Play Services ou use a digitação manual. ${it.message.orEmpty()}"))
                }
            }.onFailure { errorMessage(it) }
    }

    private fun editarQuantidade(conferenciaId: String, item: ConferenciaLinha, onUpdate: () -> Unit) {
        val value = numeric("Quantidade realmente conferida", item.contado.toString())
        val reason = field("Motivo do ajuste (mínimo 5 caracteres)")
        val body = formBox("REGISTRO MANUAL DE CONTAGEM")
        body.addView(label("${item.produto}\nPrevisto: ${item.previsto} • Atual: ${item.contado}", 13f, white), lp(8))
        body.addView(value, lp(10))
        body.addView(reason, lp(8))
        dialog("Alterar quantidade conferida", body, "SALVAR CONTAGEM") {
            val qty = value.text.toString().toIntOrNull() ?: error("Informe um número inteiro válido.")
            val justificativa = reason.text.toString().ifBlank {
                if (item.contado == 0) "Contagem inicial digitada pelo conferente" else ""
            }
            EstoqueConferenciaStore.definirQuantidade(this, conferenciaId, item.numero, qty, justificativa)
            onUpdate()
        }
    }

    private fun editarVinculo(conferenciaId: String, item: ConferenciaLinha, onUpdate: () -> Unit) {
        val current = EstoqueConferenciaStore.list(this).firstOrNull { it.id == conferenciaId } ?: return
        val products = AdminLocalStore.products(this)
        val canCreate = current.origem == "NFE"
        val labels = (if (canCreate) listOf("+ CRIAR PRODUTO NOVO APÓS APROVAÇÃO") else emptyList()) +
            products.map { "${it.nome}  •  ${it.codigoBarras.ifBlank { "sem EAN" }}" }
        if (labels.isEmpty()) { notice("Cadastre primeiro o produto correspondente."); return }
        AlertDialog.Builder(this).setTitle("Vincular ${item.produto}")
            .setItems(labels.toTypedArray()) { _, chosen ->
                val productName = if (canCreate && chosen == 0) null else
                    products[chosen - if (canCreate) 1 else 0].nome
                runCatching { EstoqueConferenciaStore.alterarVinculo(this, conferenciaId, item.numero, productName) }
                    .onSuccess { notice("Vínculo atualizado."); onUpdate() }
                    .onFailure { errorMessage(it) }
            }.setNegativeButton("Cancelar", null).show()
    }

    private fun reabrirDialog(doc: ConferenciaEstoque) {
        val reason = field("Ex.: divergência na conferência ou código incorreto").apply { minLines = 2 }
        val body = formBox("REABERTURA ANTES DO ESTOQUE")
        body.addView(label("A conferência voltará para contagem, retirando-a da fila de aprovação até ser reenviada. Nenhuma quantidade do estoque real é alterada.", 12f, muted))
        body.addView(reason, lp(10))
        dialog("Reabrir • ${doc.documento}", body, "REABRIR") {
            EstoqueConferenciaStore.reabrir(this, doc.id, reason.text.toString())
            renderList(); abrirContagem(doc.id)
        }
    }

    private fun reportarErroDialog(doc: ConferenciaEstoque) {
        val reason = field("Descreva o erro identificado no recebimento já aprovado").apply { minLines = 3 }
        val body = formBox("SOLICITAÇÃO DE CORREÇÃO AO CEO")
        body.addView(label("Esta entrada já foi lançada. O estoque permanece intacto até que o CEO realize um ajuste auditado.", 12f, muted))
        body.addView(reason, lp(10))
        dialog("Informar erro ao CEO", body, "REGISTRAR") {
            EstoqueConferenciaStore.reportarErroAposAprovacao(this, doc.id, reason.text.toString())
            notice("Solicitação registrada no histórico para o CEO."); renderList()
        }
    }

    private fun approveDialog(doc: ConferenciaEstoque) {
        val fields = doc.linhas.map { line -> numeric("${line.produto} • Conferido: ${line.contado}", line.contado.toString()) }
        val reason = field("Justificativa se alterar quantidade (obrigatória)")
        val box = formBox("QUANTIDADES QUE ENTRARÃO NO ESTOQUE")
        doc.linhas.forEachIndexed { index, line ->
            box.addView(label("${line.produto}  •  Previsto ${line.previsto}  •  Contado ${line.contado}", 12f, white), lp(8))
            box.addView(fields[index], lp(4))
        }
        box.addView(reason, lp(14))
        dialog("Aprovação final do CEO", box, "APROVAR E LANÇAR") {
            val approved = fields.map { it.text.toString().toIntOrNull() ?: error("Informe todas as quantidades inteiras.") }
            val result = EstoqueConferenciaStore.approve(this, doc.id, approved, reason.text.toString())
            notice(result); renderList()
        }
    }
    private fun returnDialog(doc: ConferenciaEstoque) {
        val reason = field("Ex.: NF mostra 10 unidades, chegaram 8; recontar.").apply { minLines = 2 }
        val box = formBox("JUSTIFICATIVA DA DEVOLUÇÃO")
        box.addView(reason)
        dialog("Devolver conferência", box, "DEVOLVER") {
            EstoqueConferenciaStore.returnToEmployee(this, doc.id, reason.text.toString())
            notice("Devolvida ao funcionário responsável."); renderList()
        }
    }
    private fun resubmitDialog(doc: ConferenciaEstoque) {
        val fields = doc.linhas.map { numeric("Nova contagem", it.contado.toString()) }
        val chosenTargets = doc.linhas.map { it.existente }.toMutableList()
        val targetNames = doc.linhas.map { line ->
            label("Destino: ${line.existente ?: "Criar novo: ${line.produto}"}", 11f, muted)
        }
        val note = field("Explique o que foi corrigido")
        val box = formBox("RECONTAR E REVISAR VÍNCULOS")
        doc.linhas.forEachIndexed { i, line ->
            box.addView(label("${line.produto} • Previsto: ${line.previsto}", 12f, white), lp(9))
            box.addView(fields[i], lp(4))
            box.addView(targetNames[i], lp(5))
            box.addView(button("ALTERAR PRODUTO VINCULADO", false) {
                val available = AdminLocalStore.products(this)
                val allowNew = doc.origem == "NFE"
                val labels = (if (allowNew) listOf("+ CRIAR PRODUTO NOVO") else emptyList()) + available.map { it.nome }
                AlertDialog.Builder(this).setTitle("Vincular item da linha ${line.numero}")
                    .setItems(labels.toTypedArray()) { _, selected ->
                        val dest = if (allowNew && selected == 0) null else available[selected - (if (allowNew) 1 else 0)].nome
                        chosenTargets[i] = dest
                        targetNames[i].text = "Destino: ${dest ?: "Criar novo: ${line.produto}"}"
                    }.setNegativeButton("Cancelar", null).show()
            }, lp(4))
        }
        box.addView(note, lp(13))
        dialog("Reenviar ao CEO", box, "REENVIAR") {
            val updated = doc.linhas.mapIndexed { index, original ->
                val qty = fields[index].text.toString().toIntOrNull() ?: error("Preencha as quantidades inteiras.")
                original.copy(contado = qty, aprovado = qty, existente = chosenTargets[index])
            }
            EstoqueConferenciaStore.resubmitLines(this, doc.id, updated, note.text.toString())
            notice("Conferência corrigida e reenviada para análise do CEO."); renderList()
        }
    }

    private fun adjustmentDialog(doc: ConferenciaEstoque) {
        val items = doc.linhas.map { it.produto }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Selecionar produto para ajuste")
            .setItems(items) { _, index ->
                val amount = field("Ajuste: +5 para somar ou -3 para retirar").apply {
                    inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
                }
                val reason = field("Motivo obrigatório da correção")
                val box = formBox("CORREÇÃO APÓS APROVAÇÃO")
                box.addView(label("${doc.linhas[index].produto}\nAjusta somente o saldo atual e registra a auditoria.", 12f, muted))
                box.addView(amount, lp(12)); box.addView(reason, lp(9))
                dialog("Ajuste autorizado pelo CEO", box, "CONFIRMAR AJUSTE") {
                    val delta = amount.text.toString().trim().toIntOrNull() ?: error("Informe um número inteiro com sinal.")
                    EstoqueConferenciaStore.correctStock(this, doc.id, index, delta, reason.text.toString())
                    notice("Saldo ajustado e evento registrado."); renderList()
                }
            }.setNegativeButton("Cancelar", null).show()
    }

    /** Recebimento SEM NF-e: cria rascunho em contagem, jamais lança no estoque diretamente. */
    private fun manualForm(productName: String = "") {
        manualLines.clear()
        val box = formBox("CONFERÊNCIA DE RECEBIMENTO • SEM NOTA")
        box.addView(label("Escolha a peça e, se houver, informe uma referência e a quantidade prevista. Depois use a câmera para contar ou digite as unidades. Só o CEO pode liberar a entrada no estoque real.", 12f, muted), lp(8))
        val reference = field("Referência do recebimento (opcional)")
        val note = field("Observações ou divergências (opcional)")
        val selectedName = label("Nenhuma peça selecionada", 13f, muted)
        val expected = numeric("Quantidade prevista (opcional)", "")
        val counted = numeric("Quantidade já conferida (opcional)", "")
        var chosen: AdminProduto? = null
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(reference, lp(12))
        box.addView(button("ESCOLHER PEÇA DO ESTOQUE", false) {
            val products = AdminLocalStore.products(this).filter { it.ativo }
            if (products.isEmpty()) { notice("Cadastre um produto antes de abrir conferência sem nota."); return@button }
            AlertDialog.Builder(this).setTitle("Selecione a peça recebida")
                .setItems(products.map { "${it.nome}  •  ${it.codigoBarras.ifBlank { "sem código" }}" }.toTypedArray()) { _, idx ->
                    chosen = products[idx]; selectedName.text = products[idx].nome
                }.setNegativeButton("Cancelar", null).show()
        }, lp(10))
        box.addView(selectedName, lp(6))
        box.addView(expected, lp(9))
        box.addView(counted, lp(8))
        box.addView(button("+ ADICIONAR PEÇA À CONTAGEM", false) {
            runCatching {
                val product = chosen ?: error("Selecione a peça recebida.")
                val forecast = if (expected.text.isNullOrBlank()) 0 else expected.text.toString().toIntOrNull()
                    ?: error("Quantidade prevista inválida.")
                val delivered = if (counted.text.isNullOrBlank()) 0 else counted.text.toString().toIntOrNull()
                    ?: error("Quantidade conferida inválida.")
                require(forecast in 0..1_000_000 && delivered in 0..1_000_000) { "Quantidade inválida." }
                require(manualLines.none { it.existente.equals(product.nome, true) }) { "Essa peça já foi adicionada." }
                manualLines.add(ConferenciaLinha(manualLines.size + 1, product.nome, product.nome,
                    product.categoria, product.sku, product.codigoBarras, product.precoCusto,
                    product.preco, forecast, delivered))
                rows.addView(label("✓ ${product.nome}: $delivered conferidas${if (forecast > 0) " / $forecast previstas" else ""}", 12f, white), lp(7))
                expected.text.clear()
                counted.text.clear()
                chosen = null
                selectedName.text = "Escolha outra peça ou inicie a conferência"
            }.onFailure { errorMessage(it) }
        }, lp(10))
        box.addView(rows, lp(10))
        box.addView(note, lp(13))
        val purchaseId = intent.getStringExtra("REPOSICAO_ID").orEmpty()
        val selected = productName.ifBlank { intent.getStringExtra("REPOSICAO_PRODUTO").orEmpty() }
        val requested = intent.getIntExtra("REPOSICAO_QTD", 0)
        if (purchaseId.isNotBlank()) reference.setText("REPO:$purchaseId")
        if (selected.isNotBlank()) {
            chosen = AdminLocalStore.products(this).firstOrNull { it.nome.equals(selected, true) }
            if (chosen != null) selectedName.text = "Peça selecionada: ${chosen!!.nome}"
        }
        if (requested > 0) expected.setText(requested.toString())
        dialog("Conferência sem nota fiscal", box, "COMEÇAR CONFERÊNCIA") {
            // Atalho por peça: acrescenta a seleção mesmo que o usuário não tenha tocado em ADICIONAR.
            if (manualLines.isEmpty() && chosen != null) {
                val product = chosen!!
                val forecast = if (expected.text.isNullOrBlank()) 0 else expected.text.toString().toIntOrNull()
                    ?: error("Quantidade prevista inválida.")
                val delivered = if (counted.text.isNullOrBlank()) 0 else counted.text.toString().toIntOrNull()
                    ?: error("Quantidade conferida inválida.")
                manualLines.add(ConferenciaLinha(1, product.nome, product.nome, product.categoria,
                    product.sku, product.codigoBarras, product.precoCusto, product.preco, forecast, delivered))
            }
            val saved = EstoqueConferenciaStore.iniciarConferenciaSemNota(
                this, reference.text.toString(), note.text.toString(), manualLines.toList())
            notice("Conferência ${saved.documento} iniciada. Use o scanner ou digite a quantidade.")
            renderList()
            root.post { abrirContagem(saved.id) }
        }
    }

    private fun dialog(title: String, body: View, positive: String, action: () -> Unit) {
        val scroll = ScrollView(this)
        scroll.addView(body)
        val dialog = AlertDialog.Builder(this).setTitle(title).setView(scroll)
            .setNegativeButton("Cancelar", null).setPositiveButton(positive, null).create()
        dialog.setOnShowListener {
            RcarDialogUi.styleDialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                runCatching { action() }.onSuccess { dialog.dismiss() }.onFailure { errorMessage(it) }
            }
        }
        dialog.show()
    }
    private fun formBox(title: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(12), dp(18), dp(12))
        addView(label(title, 13f, 0xFFAA5B13.toInt(), true))
    }
    private fun label(s: String, size: Float, tint: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(tint); if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    private fun field(hintText: String) = EditText(this).apply {
        hint = hintText; textSize = 13f; setSingleLine(false)
        setTextColor(white); setHintTextColor(Color.GRAY)
        setPadding(dp(10), dp(9), dp(10), dp(9)); background = shape(0xFF171717.toInt(), 0xFF444444.toInt())
    }
    private fun numeric(hint: String, value: String) = field(hint).apply {
        inputType = InputType.TYPE_CLASS_NUMBER; setSingleLine(true); setText(value)
    }
    private fun button(s: String, primary: Boolean, click: () -> Unit) = Button(this).apply {
        text = s; textSize = 12f; isAllCaps = false; setTextColor(white)
        background = shape(if (primary) orange else 0xFF252525.toInt(), orange)
        setOnClickListener { click() }
    }
    /** Barra inferior flutuante no mesmo padrão preto/laranja da loja. */
    private fun floatingFooter(): View {
        val container = LinearLayout(this).apply {
            setPadding(dp(16), dp(5), dp(16), dp(13))
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(dp(8), dp(7), dp(8), dp(7))
            background = shape(0xFF101010.toInt(), orange)
            elevation = dp(9).toFloat()
        }
        listOf("⌂  Painel", "▣  NF-e", "✓  Conferências").forEachIndexed { index, title ->
            val chip = TextView(this).apply {
                text = title; gravity = Gravity.CENTER; textSize = 12f
                typeface = if (index == 2) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (index == 2) orange else white)
                setPadding(dp(5), dp(10), dp(5), dp(10))
                setOnClickListener {
                    when (index) {
                        0 -> finish()
                        1 -> startActivity(android.content.Intent(this@MainActivityConferenciaEstoque, MainActivityImportarNota::class.java))
                        else -> scroll.smoothScrollTo(0, 0)
                    }
                }
            }
            bar.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        container.addView(bar, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))
        return container
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(14))
        background = shape(0xFF171717.toInt(), 0xFF744210.toInt())
    }
    private fun shape(fill: Int, stroke: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(16).toFloat(); setStroke(dp(1), stroke)
    }
    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun date(time: Long) = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")).format(Date(time))
    private fun notice(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun errorMessage(err: Throwable) = AlertDialog.Builder(this).setTitle("Conferência não concluída")
        .setMessage(err.message ?: "Verifique os dados e tente novamente.").setPositiveButton("OK", null).show()
}
