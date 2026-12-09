package com.example.rcarpremium

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Snapshot financeiro local: uma vez arquivado, o mês não é reescrito. */
object RcarFechamentoMensalStore {
    data class Item(val nome: String, val unidades: Int, val vendaCentavos: Long,
                    val custoConhecidoCentavos: Long, val unidadesSemCusto: Int)
    data class Fechamento(
        val periodo: String, val criadoEm: Long, val criadoPor: String,
        val qtdVendas: Int, val faturamentoCentavos: Long,
        val receitaDetalhadaCentavos: Long, val receitaComCustoCentavos: Long,
        val custoConhecidoCentavos: Long, val lucroBrutoConhecidoCentavos: Long,
        val itensSemCusto: Int, val itens: List<Item>
    )
    private const val PREF = "rcar_fechamentos_mensais_v1"
    private const val KEY = "arquivos"

    fun temPermissao(ctx: Context): Boolean {
        val actor = SessaoRcar.atual(ctx)?.email ?: return false
        val repo = UsuarioLocalRepository(ctx)
        return repo.isCeo(actor) && repo.usuarioAtivo(actor) && !repo.exigeTrocaSenha(actor)
    }
    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    private fun cents(n: Double): Long = BigDecimal.valueOf(n)
        .multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()

    fun intervalo(periodo: String): Pair<Long, Long> {
        require(Regex("\\d{4}-(0[1-9]|1[0-2])").matches(periodo)) { "Mês inválido" }
        val calendar = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, periodo.substring(0, 4).toInt())
            set(Calendar.MONTH, periodo.substring(5, 7).toInt() - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val from = calendar.timeInMillis
        calendar.add(Calendar.MONTH, 1)
        return from to calendar.timeInMillis
    }

    fun calcular(ctx: Context, periodo: String): Fechamento {
        check(temPermissao(ctx)) { "Somente CEO ou DEV pode ver resultados" }
        val (start, end) = intervalo(periodo)
        val vendas = AdminLocalStore.vendasNoPeriodo(ctx, start, end)
        val detalhes = AdminLocalStore.vendasDetalhadas(ctx, 5000)
            .filter { it.timestamp >= start && it.timestamp < end }
        val grouped = detalhes.groupBy { it.nomeProduto }
        val itens = grouped.map { (nome, registros) ->
            Item(nome, registros.sumOf { it.quantidade },
                registros.sumOf { cents(it.precoUnitario * it.quantidade) },
                registros.filter { it.custoUnitario > 0 }.sumOf { cents(it.custoUnitario * it.quantidade) },
                registros.filter { it.custoUnitario <= 0 }.sumOf { it.quantidade })
        }.sortedByDescending { it.vendaCentavos }
        val conhecidos = detalhes.filter { it.custoUnitario > 0 }
        val receitaConhecida = conhecidos.sumOf { cents(it.precoUnitario * it.quantidade) }
        val custoConhecido = conhecidos.sumOf { cents(it.custoUnitario * it.quantidade) }
        return Fechamento(
            periodo = periodo,
            criadoEm = System.currentTimeMillis(),
            criadoPor = requireNotNull(SessaoRcar.atual(ctx)?.email),
            qtdVendas = vendas.size,
            faturamentoCentavos = vendas.sumOf { cents(it.total) },
            receitaDetalhadaCentavos = detalhes.sumOf { cents(it.precoUnitario * it.quantidade) },
            receitaComCustoCentavos = receitaConhecida,
            custoConhecidoCentavos = custoConhecido,
            lucroBrutoConhecidoCentavos = receitaConhecida - custoConhecido,
            itensSemCusto = detalhes.filter { it.custoUnitario <= 0 }.sumOf { it.quantidade },
            itens = itens
        )
    }
    fun arquivos(ctx: Context): List<Fechamento> {
        if (!temPermissao(ctx)) return emptyList()
        val json = runCatching { JSONObject(prefs(ctx).getString(KEY, "{}") ?: "{}") }.getOrDefault(JSONObject())
        return json.keys().asSequence().mapNotNull { key -> json.optJSONObject(key)?.let(::decode) }
            .sortedByDescending { it.periodo }.toList()
    }
    fun buscar(ctx: Context, periodo: String): Fechamento? = arquivos(ctx).firstOrNull { it.periodo == periodo }
    fun arquivar(ctx: Context, fechamento: Fechamento): Boolean = synchronized(this) {
        if (!temPermissao(ctx)) return@synchronized false
        val json = runCatching { JSONObject(prefs(ctx).getString(KEY, "{}") ?: "{}") }.getOrDefault(JSONObject())
        if (json.has(fechamento.periodo)) return@synchronized false
        json.put(fechamento.periodo, encode(fechamento))
        prefs(ctx).edit().putString(KEY, json.toString()).commit()
    }
    private fun encode(f: Fechamento) = JSONObject().apply {
        put("periodo", f.periodo).put("criadoEm", f.criadoEm).put("criadoPor", f.criadoPor)
        put("qtdVendas", f.qtdVendas).put("faturamento", f.faturamentoCentavos)
        put("receitaDetalhada", f.receitaDetalhadaCentavos).put("receitaConhecida", f.receitaComCustoCentavos)
        put("custoConhecido", f.custoConhecidoCentavos).put("lucroConhecido", f.lucroBrutoConhecidoCentavos)
        put("semCusto", f.itensSemCusto)
        put("itens", JSONArray().apply { f.itens.forEach { item ->
            put(JSONObject().put("nome", item.nome).put("unidades", item.unidades)
                .put("venda", item.vendaCentavos).put("custo", item.custoConhecidoCentavos)
                .put("semCusto", item.unidadesSemCusto))
        } })
    }
    private fun decode(o: JSONObject): Fechamento? = runCatching {
        val list = o.optJSONArray("itens") ?: JSONArray()
        Fechamento(o.getString("periodo"), o.optLong("criadoEm"), o.optString("criadoPor"),
            o.optInt("qtdVendas"), o.optLong("faturamento"), o.optLong("receitaDetalhada"),
            o.optLong("receitaConhecida"), o.optLong("custoConhecido"), o.optLong("lucroConhecido"),
            o.optInt("semCusto"), (0 until list.length()).mapNotNull { idx ->
                list.optJSONObject(idx)?.let { line -> Item(line.optString("nome"),
                    line.optInt("unidades"), line.optLong("venda"), line.optLong("custo"), line.optInt("semCusto")) }
            })
    }.getOrNull()
}
