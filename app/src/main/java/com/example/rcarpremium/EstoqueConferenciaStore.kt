package com.example.rcarpremium

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

/**
 * Recebimento em duas etapas: nenhum produto ou saldo é alterado antes da aprovação do CEO.
 * Armazenamento LOCAL para demonstração; múltiplos aparelhos exigem backend transacional.
 */
data class ConferenciaLinha(
    val numero: Int,
    val produto: String,
    val existente: String?,
    val categoria: String,
    val sku: String,
    val ean: String,
    val custo: Double,
    val precoVenda: Double,
    val previsto: Int,
    val contado: Int,
    val aprovado: Int = contado
)

data class ConferenciaEvento(val acao: String, val autor: String, val data: Long, val detalhe: String)

data class ConferenciaEstoque(
    val id: String,
    val origem: String,
    val documento: String,
    val notaId: String,
    val notaHash: String,
    val fornecedor: String,
    val funcionario: String,
    val situacao: String,
    val criadoEm: Long,
    val linhas: List<ConferenciaLinha>,
    val observacao: String,
    val eventos: List<ConferenciaEvento>
)

object EstoqueConferenciaStore {
    const val PENDENTE = "PENDENTE"
    const val EM_CONFERENCIA = "EM_CONFERENCIA"
    const val REABERTA = "REABERTA"
    const val DEVOLVIDA = "DEVOLVIDA"
    const val APROVADA = "APROVADA"
    private const val PREF = "rcar_admin"
    private const val KEY = "inventory_conferences_v1"
    private const val LEDGER = "nfe_import_ledger_v1"
    private const val MAX = 200

    private fun pref(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    private fun session(ctx: Context) = SessaoRcar.atual(ctx) ?: error("É necessário entrar na conta.")
    private fun isCeo(ctx: Context): Boolean {
        val email = session(ctx).email
        return UsuarioLocalRepository(ctx).isCeo(email)
    }
    private fun canCount(ctx: Context): String {
        val conta = session(ctx)
        val repo = UsuarioLocalRepository(ctx)
        require(repo.usuarioAtivo(conta.email) &&
            (repo.isCeo(conta.email) || repo.temPermissao(conta.email, "conferir_recebimento") ||
                repo.temPermissao(conta.email, "cadastrar_produtos") || repo.temPermissao(conta.email, "lancar_notas") ||
                (conta.papel == UsuarioLocalRepository.PAPEL_GERENTE && repo.temPermissao(conta.email, "gerenciar_estoque")))) {
            "O CEO precisa habilitar a permissão Conferir recebimentos para este funcionário."
        }
        return conta.email
    }
    /** Gerência autorizada pode revisar trabalhos da equipe; não aprova entrada física. */
    private fun canSupervise(ctx: Context): Boolean {
        val conta = session(ctx)
        val repo = UsuarioLocalRepository(ctx)
        return repo.isCeo(conta.email) ||
            (conta.papel == UsuarioLocalRepository.PAPEL_GERENTE && repo.usuarioAtivo(conta.email) &&
                (repo.temPermissao(conta.email, "conferir_recebimento") ||
                    repo.temPermissao(conta.email, "gerenciar_estoque")))
    }

    fun podeSupervisionar(ctx: Context): Boolean =
        runCatching { canSupervise(ctx) }.getOrDefault(false)

    fun podeEditar(ctx: Context, item: ConferenciaEstoque): Boolean = runCatching {
        val actor = canCount(ctx)
        (item.funcionario.equals(actor, true) || canSupervise(ctx)) &&
            item.situacao in setOf(EM_CONFERENCIA, REABERTA, DEVOLVIDA)
    }.getOrDefault(false)

    fun podeReabrir(ctx: Context, item: ConferenciaEstoque): Boolean = runCatching {
        val actor = canCount(ctx)
        item.situacao == PENDENTE && (item.funcionario.equals(actor, true) || canSupervise(ctx))
    }.getOrDefault(false)

    private fun requireEditor(ctx: Context, conf: ConferenciaEstoque): String {
        val actor = canCount(ctx)
        require(conf.funcionario.equals(actor, true) || canSupervise(ctx)) {
            "Somente quem conferiu ou gerente autorizado pode revisar este recebimento."
        }
        return actor
    }

    private fun requireCeo(ctx: Context): String {
        val conta = session(ctx)
        require(isCeo(ctx) && UsuarioLocalRepository(ctx).usuarioAtivo(conta.email)) { "Apenas o CEO pode aprovar ou corrigir estoque." }
        return conta.email
    }
    private fun event(acao: String, actor: String, detalhe: String) =
        ConferenciaEvento(acao, actor, System.currentTimeMillis(), detalhe.trim().take(500))

    private fun parseLine(line: JSONObject) = ConferenciaLinha(
        numero = line.getInt("numero"), produto = line.getString("produto"),
        existente = line.optString("existente").takeIf { it.isNotBlank() },
        categoria = line.optString("categoria"), sku = line.optString("sku"), ean = line.optString("ean"),
        custo = line.optDouble("custo"), precoVenda = line.optDouble("precoVenda"),
        previsto = line.optInt("previsto"), contado = line.optInt("contado"),
        aprovado = line.optInt("aprovado", line.optInt("contado"))
    )
    private fun pack(line: ConferenciaLinha) = JSONObject().apply {
        put("numero", line.numero); put("produto", line.produto); put("existente", line.existente ?: "")
        put("categoria", line.categoria); put("sku", line.sku); put("ean", line.ean)
        put("custo", line.custo); put("precoVenda", line.precoVenda)
        put("previsto", line.previsto); put("contado", line.contado); put("aprovado", line.aprovado)
    }
    private fun parseConference(row: JSONObject): ConferenciaEstoque {
        val rows = row.getJSONArray("linhas")
        val history = row.optJSONArray("eventos") ?: JSONArray()
        return ConferenciaEstoque(
            id = row.getString("id"), origem = row.getString("origem"),
            documento = row.optString("documento"), notaId = row.optString("notaId"),
            notaHash = row.optString("notaHash"), fornecedor = row.optString("fornecedor"),
            funcionario = row.optString("funcionario"), situacao = row.optString("situacao", PENDENTE),
            criadoEm = row.optLong("criadoEm"),
            linhas = (0 until rows.length()).map { parseLine(rows.getJSONObject(it)) },
            observacao = row.optString("observacao"),
            eventos = (0 until history.length()).map {
                val e = history.getJSONObject(it)
                ConferenciaEvento(e.optString("acao"), e.optString("autor"), e.optLong("data"), e.optString("detalhe"))
            }
        )
    }
    private fun pack(item: ConferenciaEstoque) = JSONObject().apply {
        put("id", item.id); put("origem", item.origem); put("documento", item.documento)
        put("notaId", item.notaId); put("notaHash", item.notaHash); put("fornecedor", item.fornecedor)
        put("funcionario", item.funcionario); put("situacao", item.situacao); put("criadoEm", item.criadoEm)
        put("observacao", item.observacao)
        put("linhas", JSONArray().apply { item.linhas.forEach { put(pack(it)) } })
        put("eventos", JSONArray().apply { item.eventos.forEach { event -> put(JSONObject().apply {
            put("acao", event.acao); put("autor", event.autor); put("data", event.data); put("detalhe", event.detalhe)
        }) } })
    }
    private fun encode(list: List<ConferenciaEstoque>): String = JSONArray().apply { list.forEach { put(pack(it)) } }.toString()

    fun list(ctx: Context): List<ConferenciaEstoque> = try {
        val rows = JSONArray(pref(ctx).getString(KEY, "[]") ?: "[]")
        (0 until rows.length()).map { parseConference(rows.getJSONObject(it)) }.sortedByDescending { it.criadoEm }
    } catch (_: Exception) { emptyList() }

    private fun save(ctx: Context, items: List<ConferenciaEstoque>): Boolean =
        pref(ctx).edit().putString(KEY, encode(items.take(MAX))).commit()

    private fun validateLine(line: ConferenciaLinha) {
        require(line.produto.isNotBlank() && line.categoria.isNotBlank()) { "Nome e categoria são obrigatórios." }
        require(line.previsto in 0..1_000_000 && line.contado in 0..1_000_000 && line.aprovado in 0..1_000_000) {
            "Quantidade inválida para ${line.produto}."
        }
        require(line.custo.isFinite() && line.custo >= 0.0 && line.custo < 1e9 &&
            line.precoVenda.isFinite() && line.precoVenda > 0.0 && line.precoVenda < 1e9) {
            "Custo ou preço de venda inválido para ${line.produto}."
        }
    }
    private fun validateAll(lines: List<ConferenciaLinha>) {
        require(lines.isNotEmpty() && lines.size <= 400) { "Informe de 1 a 400 linhas." }
        lines.forEach(::validateLine)
        require(lines.map { it.numero }.distinct().size == lines.size) { "Linha duplicada na conferência." }
    }

    @Synchronized fun hasInvoice(ctx: Context, id: String, hash: String): Boolean =
        list(ctx).any { it.notaId.isNotBlank() && (it.notaId == id || it.notaHash == hash) }

    /** Registra a contagem da nota, sem criar produtos nem movimentar quantidades. */
    @Synchronized fun submitInvoice(ctx: Context, invoice: NfeInvoice, choices: List<NfeChoice>, observation: String): ConferenciaEstoque {
        val actor = canCount(ctx)
        require(!NfeImportStore.alreadyImported(ctx, invoice) && !hasInvoice(ctx, invoice.importId, invoice.hash)) {
            "Esta NF-e já está em conferência ou foi lançada no estoque."
        }
        val rows = choices.filter { it.selected }.map { choice ->
            val expected = runCatching { choice.item.quantity.intValueExact() }.getOrDefault(0).coerceAtLeast(0)
            ConferenciaLinha(choice.item.line, choice.productName, choice.existingOriginalName, choice.category,
                NfeImportStore.suggestedSku(invoice, choice.item), choice.item.gtin,
                choice.item.unitCost.toDouble(), choice.salePrice, expected, 0)
        }
        validateAll(rows)
        return append(ctx, ConferenciaEstoque(UUID.randomUUID().toString(), "NFE", invoice.number, invoice.importId,
            invoice.hash, invoice.supplier, actor, EM_CONFERENCIA, System.currentTimeMillis(), rows, observation,
            listOf(event("ABERTA", actor, "NF-e ${invoice.number} • ${rows.size} linhas disponíveis para contagem por código ou quantidade"))))
    }

    /** Recebimento avulso de produto existente, igualmente sujeito à aprovação. */
    @Synchronized fun submitManual(ctx: Context, document: String, observations: String, lines: List<ConferenciaLinha>): ConferenciaEstoque {
        val actor = canCount(ctx)
        require(document.isNotBlank()) { "Informe a referência da entrega, compra ou remessa." }
        require(lines.all { !it.existente.isNullOrBlank() }) { "Recebimento manual só pode usar produtos cadastrados." }
        validateAll(lines)
        val reference = document.trim().take(90)
        if (reference.startsWith("REPO:")) {
            val request = SolicitacaoEquipeStore.todas(ctx).firstOrNull { it.id == reference.removePrefix("REPO:") }
                ?: error("A solicitação de compra não foi encontrada.")
            require(request.tipo == SolicitacaoEquipeStore.REPOSICAO_ESTOQUE &&
                request.status == SolicitacaoEquipeStore.STATUS_APROVADO &&
                lines.all { it.existente.equals(request.produto, true) }) {
                "A conferência deve corresponder à compra aprovada e ao mesmo produto."
            }
        }
        if (reference.startsWith("REPO:") || reference.startsWith("CADASTRO-")) {
            require(list(ctx).none { it.documento.equals(reference, true) }) {
                "Esta entrega já possui uma conferência. Abra o registro existente."
            }
        }
        return append(ctx, ConferenciaEstoque(UUID.randomUUID().toString(), "MANUAL", reference,
            "", "", "Recebimento manual", actor, PENDENTE, System.currentTimeMillis(), lines,
            observations, listOf(event("ENVIADA", actor, "Entrada manual aguardando aprovação do CEO"))))
    }

    /** Abre recebimento SEM NF-e para contagem por scanner ou quantidade digitada.
     *  Esta operação NÃO movimenta estoque e NÃO envia diretamente para aprovação. */
    @Synchronized fun iniciarConferenciaSemNota(
        ctx: Context,
        referencia: String,
        observacoes: String,
        linhas: List<ConferenciaLinha>
    ): ConferenciaEstoque {
        val actor = canCount(ctx)
        require(linhas.all { !it.existente.isNullOrBlank() }) {
            "Sem nota fiscal, somente peças já cadastradas podem ser conferidas."
        }
        validateAll(linhas)
        val ref = referencia.trim().take(90).ifBlank { "AVULSO-${UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)}" }
        require(!ref.startsWith("CADASTRO-")) { "Use o fluxo do cadastro original para essa referência." }
        if (ref.startsWith("REPO:")) {
            val request = SolicitacaoEquipeStore.todas(ctx).firstOrNull { it.id == ref.removePrefix("REPO:") }
                ?: error("A solicitação de reposição não foi encontrada.")
            require(request.tipo == SolicitacaoEquipeStore.REPOSICAO_ESTOQUE &&
                request.status == SolicitacaoEquipeStore.STATUS_APROVADO &&
                linhas.all { it.existente.equals(request.produto, true) }) {
                "A conferência deve corresponder à compra aprovada e ao mesmo produto."
            }
        }
        require(list(ctx).none { it.origem == "MANUAL" && it.documento.equals(ref, true) }) {
            "Já existe uma conferência com essa referência. Abra o registro anterior."
        }
        val ajustadas = linhas.map { it.copy(aprovado = it.contado) }
        return append(ctx, ConferenciaEstoque(
            UUID.randomUUID().toString(), "MANUAL", ref, "", "", "Sem nota fiscal",
            actor, EM_CONFERENCIA, System.currentTimeMillis(), ajustadas, observacoes.trim().take(500),
            listOf(event("ABERTA_SEM_NOTA", actor,
                "Recebimento sem NF-e • ${ajustadas.size} item(ns) • contagem por câmera ou digitação"))
        ))
    }

    private fun append(ctx: Context, item: ConferenciaEstoque): ConferenciaEstoque {
        require(save(ctx, listOf(item) + list(ctx))) { "Não foi possível salvar a conferência." }
        return item
    }

    /** Quem conferiu ou a gerência autorizada reabre antes da aprovação, com motivo auditado. */
    @Synchronized fun reabrir(ctx: Context, id: String, motivo: String) {
        val rows = list(ctx).toMutableList()
        val at = rows.indexOfFirst { it.id == id }
        require(at >= 0) { "Conferência não encontrada." }
        val original = rows[at]
        val actor = requireEditor(ctx, original)
        require(original.situacao == PENDENTE) {
            "Somente conferências pendentes podem ser reabertas. Após a aprovação, solicite ajuste auditado ao CEO."
        }
        require(motivo.trim().length >= 5) { "Informe o motivo da reabertura (mínimo 5 caracteres)." }
        rows[at] = original.copy(situacao = REABERTA,
            eventos = original.eventos + event("REABERTA", actor, motivo))
        require(save(ctx, rows)) { "Não foi possível reabrir a conferência." }
    }

    /** Encontra a linha pelo EAN/GTIN, SKU ou código de barras do produto vinculado. */
    fun localizarCodigo(ctx: Context, conferencia: ConferenciaEstoque, codigo: String): List<Int> {
        val input = codigo.trim().uppercase(Locale.ROOT)
        if (input.isBlank()) return emptyList()
        val products = AdminLocalStore.products(ctx)
        return conferencia.linhas.indices.filter { index ->
            val line = conferencia.linhas[index]
            val linked = products.firstOrNull { p ->
                line.existente != null && p.nome.equals(line.existente, true)
            }
            listOf(line.ean, line.sku, linked?.codigoBarras.orEmpty(), linked?.sku.orEmpty())
                .any { it.isNotBlank() && normalizarCodigo(it) == normalizarCodigo(input) }
        }
    }

    /** UPC-A às vezes é lido como EAN-13 com zero à esquerda. Não inferir produto por nome. */
    private fun normalizarCodigo(code: String): String {
        val trimmed = code.trim().uppercase(Locale.ROOT)
        return if (trimmed.all { it.isDigit() } && trimmed.length in 12..13) trimmed.padStart(13, '0') else trimmed
    }

    /** Cada leitura soma 1 unidade e já persiste o progresso no aparelho. */
    @Synchronized fun registrarLeitura(ctx: Context, id: String, codigo: String): ConferenciaLinha {
        val rows = list(ctx).toMutableList()
        val at = rows.indexOfFirst { it.id == id }
        require(at >= 0) { "Conferência não encontrada." }
        val conf = rows[at]
        val actor = requireEditor(ctx, conf)
        require(conf.situacao in setOf(EM_CONFERENCIA, REABERTA, DEVOLVIDA)) { "Reabra a conferência antes de escanear." }
        val matches = localizarCodigo(ctx, conf, codigo)
        require(matches.isNotEmpty()) { "Código não encontrado nesta nota. Confira o código da peça ou vincule-a manualmente." }
        require(matches.size == 1) { "Código associado a mais de uma linha. Selecione e confira a peça manualmente." }
        val index = matches.single()
        val original = conf.linhas[index]
        require(original.contado < 1_000_000) { "Limite de contagem atingido." }
        val newCount = original.contado + 1
        val newLine = original.copy(contado = newCount, aprovado = newCount)
        val update = conf.linhas.toMutableList().apply { set(index, newLine) }
        val history = if (newCount <= 5 || newCount % 10 == 0) conf.eventos + event(
            "LEITURA", actor, "${original.produto} • código conferido • $newCount unidade(s)"
        ) else conf.eventos
        rows[at] = conf.copy(linhas = update, eventos = history.takeLast(250))
        require(save(ctx, rows)) { "Não foi possível salvar a leitura do produto." }
        return newLine
    }

    /** Ajuste manual para caixas/lotes. Mantém o registro do responsável e valores anteriores. */
    @Synchronized fun definirQuantidade(ctx: Context, id: String, numero: Int, quantidade: Int, motivo: String) {
        val rows = list(ctx).toMutableList()
        val at = rows.indexOfFirst { it.id == id }
        require(at >= 0) { "Conferência não encontrada." }
        val conf = rows[at]
        val actor = requireEditor(ctx, conf)
        require(conf.situacao in setOf(EM_CONFERENCIA, REABERTA, DEVOLVIDA)) { "Reabra antes de alterar quantidades." }
        require(quantidade in 0..1_000_000) { "Informe quantidade de 0 a 1.000.000." }
        val index = conf.linhas.indexOfFirst { it.numero == numero }
        require(index >= 0) { "Item não encontrado nesta nota." }
        val original = conf.linhas[index]
        if (original.contado == quantidade) return
        require(motivo.trim().length >= 5) { "Explique o ajuste da contagem (mínimo 5 caracteres)." }
        val updated = conf.linhas.toMutableList().apply {
            set(index, original.copy(contado = quantidade, aprovado = quantidade))
        }
        rows[at] = conf.copy(linhas = updated, eventos = (conf.eventos + event(
            "CONTAGEM_MANUAL", actor, "${original.produto}: ${original.contado} → $quantidade • ${motivo.trim()}"
        )).takeLast(250))
        require(save(ctx, rows)) { "Não foi possível salvar a quantidade." }
    }

    /** Atualiza o produto interno vinculado à linha, sem mexer no saldo ou no estado. */
    @Synchronized fun alterarVinculo(ctx: Context, id: String, numero: Int, novoProduto: String?) {
        val rows = list(ctx).toMutableList()
        val at = rows.indexOfFirst { it.id == id }
        require(at >= 0) { "Conferência não encontrada." }
        val conf = rows[at]
        val actor = requireEditor(ctx, conf)
        require(conf.situacao in setOf(EM_CONFERENCIA, REABERTA, DEVOLVIDA)) { "Reabra a conferência antes de trocar o produto vinculado." }
        require(novoProduto != null || conf.origem == "NFE") { "Recebimentos manuais precisam de produto cadastrado." }
        if (novoProduto != null) require(AdminLocalStore.products(ctx).any { it.nome.equals(novoProduto, true) }) {
            "Produto do estoque não encontrado."
        }
        val lineIndex = conf.linhas.indexOfFirst { it.numero == numero }
        require(lineIndex >= 0) { "Item da nota não encontrado." }
        val original = conf.linhas[lineIndex]
        if (original.existente == novoProduto) return
        val update = conf.linhas.toMutableList().apply { set(lineIndex, original.copy(existente = novoProduto)) }
        rows[at] = conf.copy(linhas = update, eventos = (conf.eventos + event(
            "VINCULO_CORRIGIDO", actor, "${original.produto}: ${original.existente ?: "novo produto"} → ${novoProduto ?: "novo produto"}"
        )).takeLast(250))
        require(save(ctx, rows)) { "Não foi possível vincular o produto." }
    }

    /** Envia os valores físicos conferidos ao CEO. É a única transição para PENDENTE. */
    @Synchronized fun finalizarContagem(ctx: Context, id: String, observacao: String) {
        val rows = list(ctx).toMutableList()
        val at = rows.indexOfFirst { it.id == id }
        require(at >= 0) { "Conferência não encontrada." }
        val conf = rows[at]
        val actor = requireEditor(ctx, conf)
        require(conf.situacao in setOf(EM_CONFERENCIA, REABERTA, DEVOLVIDA)) { "Conferência não está aberta para contagem." }
        validateAll(conf.linhas)
        require(conf.linhas.sumOf { it.contado.toLong() } > 0L) { "Confira pelo menos uma unidade antes de enviar." }
        if (conf.linhas.any { it.previsto > 0 && it.previsto != it.contado }) {
            require(observacao.trim().length >= 5) { "Descreva a divergência de quantidades antes de enviar." }
        }
        rows[at] = conf.copy(situacao = PENDENTE, observacao = observacao.trim().take(500),
            linhas = conf.linhas.map { it.copy(aprovado = it.contado) }, eventos = (conf.eventos +
                event("ENVIADA_AO_CEO", actor, "${conf.linhas.sumOf { it.contado }} unidades conferidas. ${observacao.trim()}"))
                .takeLast(250))
        require(save(ctx, rows)) { "Não foi possível encaminhar ao CEO." }
    }

    @Synchronized fun returnToEmployee(ctx: Context, id: String, reason: String) {
        val ceo = requireCeo(ctx)
        require(reason.trim().length >= 5) { "Descreva a divergência para o funcionário (mínimo 5 caracteres)." }
        val rows = list(ctx).toMutableList()
        val at = rows.indexOfFirst { it.id == id }
        require(at >= 0 && rows[at].situacao == PENDENTE) { "A conferência não está pendente." }
        val original = rows[at]
        rows[at] = original.copy(situacao = DEVOLVIDA,
            eventos = original.eventos + event("DEVOLVIDA", ceo, reason))
        require(save(ctx, rows)) { "Falha ao devolver a conferência." }
    }

    /** Recontagem de quantidades e revisão do vínculo de cada peça devolvida. */
    @Synchronized fun resubmitLines(ctx: Context, id: String, amended: List<ConferenciaLinha>, note: String) {
        val actor = canCount(ctx)
        val rows = list(ctx).toMutableList()
        val at = rows.indexOfFirst { it.id == id }
        require(at >= 0 && rows[at].situacao in setOf(DEVOLVIDA, REABERTA, EM_CONFERENCIA)) { "A conferência não está em revisão." }
        val original = rows[at]
        require(original.funcionario.equals(actor, true) || canSupervise(ctx)) { "Somente conferente ou gerente autorizado pode reenviar." }
        require(amended.size == original.linhas.size && amended.indices.all {
            amended[it].numero == original.linhas[it].numero
        }) { "As linhas originais da nota devem ser preservadas." }
        require(original.origem != "MANUAL" || amended.all { !it.existente.isNullOrBlank() }) {
            "Recebimento manual precisa estar vinculado a um produto já cadastrado."
        }
        validateAll(amended)
        val currentProducts = AdminLocalStore.products(ctx)
        amended.forEach { line ->
            if (line.existente != null) require(currentProducts.any { it.nome.equals(line.existente, true) }) {
                "Produto ${line.existente} não foi encontrado no catálogo."
            }
        }
        rows[at] = original.copy(situacao = PENDENTE, linhas = amended.map { it.copy(aprovado = it.contado) },
            observacao = note.trim().take(500),
            eventos = original.eventos + event("REENVIADA", actor, "Recontagem e vínculos revisados. ${note.trim()}"))
        require(save(ctx, rows)) { "Falha ao reenviar a conferência." }
    }

    /** Aprovação e lançamento em operação local única: catálogo, nota lançada e fila de conferências. */
    @Synchronized fun approve(ctx: Context, id: String, approvedQty: List<Int>, reason: String): String {
        val actor = requireCeo(ctx)
        val rows = list(ctx).toMutableList()
        val index = rows.indexOfFirst { it.id == id }
        require(index >= 0 && rows[index].situacao == PENDENTE) { "A conferência não está aguardando aprovação." }
        val original = rows[index]
        require(approvedQty.size == original.linhas.size) { "Quantidade de linhas divergente." }
        val edited = original.linhas.mapIndexed { i, line -> line.copy(aprovado = approvedQty[i]) }
        validateAll(edited)
        val changes = edited.filter { it.contado != it.aprovado }
        require(changes.isEmpty() || reason.trim().length >= 5) {
            "Explique o motivo dos ajustes de quantidade do CEO."
        }
        if (original.documento.startsWith("REPO:")) {
            val request = SolicitacaoEquipeStore.todas(ctx).firstOrNull { it.id == original.documento.removePrefix("REPO:") }
                ?: error("A compra vinculada não existe mais.")
            require(request.tipo == SolicitacaoEquipeStore.REPOSICAO_ESTOQUE &&
                request.status == SolicitacaoEquipeStore.STATUS_APROVADO &&
                edited.all { it.existente.equals(request.produto, true) }) {
                "A solicitação vinculada já mudou de status ou contém outro produto."
            }
        }
        if (original.notaId.isNotBlank()) {
            val log = JSONArray(pref(ctx).getString(LEDGER, "[]") ?: "[]")
            require((0 until log.length()).none { i ->
                val entry = log.getJSONObject(i)
                entry.optString("id") == original.notaId || entry.optString("hash") == original.notaHash
            }) { "A NF-e já foi lançada ao estoque." }
        }
        val products = AdminLocalStore.products(ctx)
        var total = 0L
        var created = 0
        edited.forEach { line ->
            val qty = line.aprovado
            total += qty.toLong()
            if (qty == 0) return@forEach
            val existingIndex = line.existente?.let { name -> products.indexOfFirst { it.nome.equals(name, true) } } ?: -1
            if (line.existente != null) require(existingIndex >= 0) { "Produto ${line.existente} não encontrado; devolva a conferência." }
            if (existingIndex >= 0) {
                val originalProduct = products[existingIndex]
                require(originalProduct.estoque <= Int.MAX_VALUE - qty) { "Estoque excederia o limite: ${originalProduct.nome}." }
                products[existingIndex] = originalProduct.copy(estoque = originalProduct.estoque + qty,
                    precoCusto = if (line.custo > 0.0) line.custo else originalProduct.precoCusto)
            } else {
                require(products.none { it.nome.equals(line.produto, true) || (line.sku.isNotBlank() && it.sku.equals(line.sku, true)) }) {
                    "Produto ou SKU já existe: ${line.produto}. Vincule corretamente antes de aprovar."
                }
                products.add(AdminProduto(nome = line.produto.trim(), categoria = line.categoria.trim(),
                    preco = line.precoVenda, estoque = qty, sku = line.sku, codigoBarras = line.ean,
                    precoCusto = line.custo, fornecedor = original.fornecedor,
                    cadastradoPor = original.funcionario, anuncioAtivo = false,
                    descricao = "Recebido na conferência ${original.documento} • aprovação CEO"))
                created++
            }
        }
        require(total > 0) { "Nenhuma unidade aprovada. Devolva a conferência ou informe os itens recebidos." }
        rows[index] = original.copy(situacao = APROVADA, linhas = edited, eventos = original.eventos +
            event("APROVADA", actor, "${total} unidades lançadas, $created produto(s) novo(s). ${reason.trim()}"))
        val ledger = JSONArray(pref(ctx).getString(LEDGER, "[]") ?: "[]")
        if (original.notaId.isNotBlank()) ledger.put(JSONObject().apply {
            put("id", original.notaId); put("hash", original.notaHash); put("number", original.documento)
            put("supplier", original.fornecedor); put("lines", edited.size); put("units", total)
            put("actor", actor); put("timestamp", System.currentTimeMillis()); put("conferenceId", id)
        })
        require(AdminLocalStore.saveConferenceApprovalAtomically(ctx, products, encode(rows), ledger.toString())) {
            "Falha ao salvar a aprovação e o estoque juntos."
        }
        if (original.documento.startsWith("REPO:")) {
            // A fila de compras é local e separada do estoque; somente após aprovação física.
            val purchaseId = original.documento.removePrefix("REPO:")
            SolicitacaoEquipeStore.atualizarStatus(ctx, purchaseId, SolicitacaoEquipeStore.STATUS_RECEBIDO)
        }
        return "$total unidades lançadas no estoque; $created produto(s) novo(s)."
    }

    /** Sinaliza um erro detectado após lançamento; não movimenta estoque nem reaplica a nota. */
    @Synchronized fun reportarErroAposAprovacao(ctx: Context, id: String, motivo: String) {
        val rows = list(ctx).toMutableList()
        val at = rows.indexOfFirst { it.id == id }
        require(at >= 0) { "Conferência não encontrada." }
        val original = rows[at]
        val actor = requireEditor(ctx, original)
        require(original.situacao == APROVADA) { "A conferência ainda não foi aprovada." }
        require(motivo.trim().length >= 5) { "Descreva o erro encontrado (mínimo 5 caracteres)." }
        rows[at] = original.copy(eventos = (original.eventos + event(
            "CORRECAO_SOLICITADA", actor, "Ajuste após aprovação deve ser autorizado pelo CEO: ${motivo.trim()}"
        )).takeLast(250))
        require(save(ctx, rows)) { "Não foi possível registrar o pedido de correção." }
    }

    /** Correções posteriores à aprovação exigem justificativa e deixam trilha de auditoria. */
    @Synchronized fun correctStock(ctx: Context, id: String, itemIndex: Int, delta: Int, reason: String) {
        val actor = requireCeo(ctx)
        require(delta != 0 && delta in -1_000_000..1_000_000) { "Informe uma correção válida." }
        require(reason.trim().length >= 5) { "Informe o motivo da correção (mínimo 5 caracteres)." }
        val rows = list(ctx).toMutableList()
        val pos = rows.indexOfFirst { it.id == id }
        require(pos >= 0 && rows[pos].situacao == APROVADA) { "Somente conferências aprovadas podem ter ajuste posterior." }
        val conf = rows[pos]
        require(itemIndex in conf.linhas.indices) { "Item não encontrado." }
        val line = conf.linhas[itemIndex]
        val name = line.existente ?: line.produto
        val products = AdminLocalStore.products(ctx)
        val productIndex = products.indexOfFirst { it.nome.equals(name, true) }
        require(productIndex >= 0) { "Produto não encontrado. Ajuste pelo cadastro e registre a auditoria." }
        val product = products[productIndex]
        val newQty = product.estoque.toLong() + delta.toLong()
        require(newQty in 0..Int.MAX_VALUE.toLong()) { "A correção deixaria estoque negativo ou fora do limite." }
        products[productIndex] = product.copy(estoque = newQty.toInt())
        rows[pos] = conf.copy(eventos = conf.eventos + event("AJUSTE_ESTOQUE", actor,
            "$name: ${if (delta > 0) "+" else ""}$delta unidades • $reason"))
        require(AdminLocalStore.saveConferenceApprovalAtomically(ctx, products, encode(rows),
            pref(ctx).getString(LEDGER, "[]") ?: "[]")) { "Falha ao salvar ajuste e auditoria." }
    }
}
