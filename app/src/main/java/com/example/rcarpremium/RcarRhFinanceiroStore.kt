package com.example.rcarpremium

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

/**
 * Protótipo local: solicitações de RH, ponto e livro financeiro manual.
 * Em produção, estes registros exigem backend, trilha de auditoria imutável,
 * controle de acesso no servidor, backup e proteção de dados pessoais.
 */
object RcarRhFinanceiroStore {
    const val PENDENTE = "PENDENTE"
    const val APROVADA = "APROVADA"
    const val RECUSADA = "RECUSADA"
    const val LIQUIDADO = "LIQUIDADO"
    const val CANCELADO = "CANCELADO"
    const val RECEITA = "RECEITA"
    const val DESPESA = "DESPESA"

    const val PONTO_ENTRADA = "ENTRADA"
    const val PONTO_SAIDA_ALMOCO = "SAIDA_ALMOCO"
    const val PONTO_VOLTA_ALMOCO = "VOLTA_ALMOCO"
    const val PONTO_SAIDA = "SAIDA"

    data class SolicitacaoRh(
        val id: String, val colaborador: String, val tipo: String,
        val inicio: String, val fim: String, val observacao: String,
        val situacao: String, val criadoPor: String, val criadoEm: Long,
        val atualizadoPor: String, val atualizadoEm: Long
    )

    data class LancamentoFinanceiro(
        val id: String, val titulo: String, val tipo: String, val categoria: String,
        val valorCentavos: Long, val vencimento: String, val observacao: String,
        val situacao: String, val criadoPor: String, val criadoEm: Long,
        val atualizadoPor: String, val atualizadoEm: Long
    )

    data class RegistroPonto(
        val id: String,
        val colaborador: String,
        val tipo: String,
        val latitude: Double?,
        val longitude: Double?,
        val observacao: String,
        val registradoPor: String,
        val registradoEm: Long
    )

    data class DiaPonto(
        val data: String,
        val eventos: List<RegistroPonto>,
        val minutosTrabalhados: Int,
        val minutosIntervalo: Int,
        val minutosExtras: Int,
        val completo: Boolean
    )

    private const val PREF = "rcar_rh_fin_v1" // preserva dados das versões anteriores
    private const val KEY_RH = "solicitacoes_rh"
    private const val KEY_FIN = "lancamentos_financeiros"
    private const val KEY_PONTO = "registros_ponto"

    fun permiteRh(ctx: Context): Boolean {
        val actor = SessaoRcar.atual(ctx)?.email ?: return false
        val repo = UsuarioLocalRepository(ctx)
        return repo.isCeo(actor) || repo.papel(actor) == UsuarioLocalRepository.PAPEL_RH ||
            repo.temPermissao(actor, "acessar_rh")
    }

    fun permiteFinanceiro(ctx: Context): Boolean {
        val actor = SessaoRcar.atual(ctx)?.email ?: return false
        val repo = UsuarioLocalRepository(ctx)
        return repo.isCeo(actor) || repo.papel(actor) in setOf(
            UsuarioLocalRepository.PAPEL_FINANCEIRO,
            UsuarioLocalRepository.PAPEL_CONTABILIDADE,
            UsuarioLocalRepository.PAPEL_FISCAL
        ) || repo.temPermissao(actor, "acessar_financeiro")
    }

    fun permitePonto(ctx: Context): Boolean {
        val actor = SessaoRcar.atual(ctx)?.email ?: return false
        val repo = UsuarioLocalRepository(ctx)
        return repo.isCeo(actor) || repo.papel(actor) in UsuarioLocalRepository.PAPEIS_EQUIPE ||
            repo.temPermissao(actor, "acessar_rh")
    }

    private fun secureActor(ctx: Context, rh: Boolean): String {
        check(if (rh) permiteRh(ctx) else permiteFinanceiro(ctx)) { "Acesso não autorizado para este módulo" }
        return requireNotNull(SessaoRcar.atual(ctx)?.email)
    }

    private fun securePointActor(ctx: Context): String {
        check(permitePonto(ctx)) { "Acesso não autorizado ao ponto" }
        return requireNotNull(SessaoRcar.atual(ctx)?.email)
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    private fun raw(ctx: Context, key: String): JSONArray {
        val preferences = prefs(ctx)
        val merged = runCatching { JSONArray(preferences.getString(key, "[]") ?: "[]") }.getOrDefault(JSONArray())
        val migrationKey = "v2_migrated_$key"
        if (!preferences.getBoolean(migrationKey, false)) {
            val newerPrefs = ctx.applicationContext.getSharedPreferences("rcar_rh_fin_v2", Context.MODE_PRIVATE)
            val newerData = runCatching { JSONArray(newerPrefs.getString(key, "[]") ?: "[]") }.getOrDefault(JSONArray())
            val seen = (0 until merged.length()).mapNotNull { merged.optJSONObject(it)?.optString("id") }.toMutableSet()
            for (i in 0 until newerData.length()) {
                val entry = newerData.optJSONObject(i) ?: continue
                if (seen.add(entry.optString("id"))) merged.put(entry)
            }
            preferences.edit().putString(key, merged.toString()).putBoolean(migrationKey, true).commit()
        }
        return merged
    }

    private fun persist(ctx: Context, key: String, data: JSONArray): Boolean =
        prefs(ctx).edit().putString(key, data.toString()).commit()

    private fun String.dateValid(): Boolean = try {
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        f.isLenient = false
        f.parse(this)?.let { f.format(it) == this } == true
    } catch (_: Exception) { false }

    fun valorEmCentavos(texto: String): Long? = try {
        val cleaned = texto.trim().replace("R$", "").replace(" ", "")
        val numeric = if (cleaned.contains(',')) cleaned.replace(".", "").replace(',', '.') else cleaned
        val result = BigDecimal(numeric).setScale(2, RoundingMode.UNNECESSARY)
            .multiply(BigDecimal(100)).longValueExact()
        result.takeIf { it > 0 && it < 100_000_000_000L }
    } catch (_: Exception) { null }

    fun solicitarRh(
        ctx: Context, colaborador: String, tipo: String, inicio: String, fim: String, observacao: String
    ): Boolean = synchronized(this) {
        val actor = secureActor(ctx, true)
        val repo = UsuarioLocalRepository(ctx)
        require(repo.existeUsuario(colaborador) && repo.papel(colaborador) in UsuarioLocalRepository.PAPEIS_EQUIPE) {
            "Selecione uma conta da equipe"
        }
        require(tipo in listOf("Férias", "Folga", "Afastamento", "Banco de horas")) { "Tipo inválido" }
        require(inicio.dateValid() && fim.dateValid() && inicio <= fim) { "Informe datas válidas em AAAA-MM-DD" }
        require(observacao.length <= 400) { "Observação muito longa" }
        val now = System.currentTimeMillis()
        val entry = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("colaborador", colaborador.trim().lowercase(Locale.ROOT))
            .put("tipo", tipo)
            .put("inicio", inicio)
            .put("fim", fim)
            .put("observacao", observacao.trim())
            .put("situacao", PENDENTE)
            .put("criadoPor", actor).put("criadoEm", now)
            .put("atualizadoPor", actor).put("atualizadoEm", now)
        val entries = raw(ctx, KEY_RH)
        entries.put(entry)
        persist(ctx, KEY_RH, entries)
    }

    fun rh(ctx: Context): List<SolicitacaoRh> {
        secureActor(ctx, true)
        val array = raw(ctx, KEY_RH)
        return (0 until array.length()).mapNotNull { i -> array.optJSONObject(i)?.let { o ->
            SolicitacaoRh(o.optString("id"), o.optString("colaborador"), o.optString("tipo"),
                o.optString("inicio"), o.optString("fim"), o.optString("observacao"),
                o.optString("situacao", PENDENTE), o.optString("criadoPor"), o.optLong("criadoEm"),
                o.optString("atualizadoPor"), o.optLong("atualizadoEm"))
        } }.sortedByDescending { it.criadoEm }
    }

    fun decidirRh(ctx: Context, id: String, novo: String): Boolean = synchronized(this) {
        val actor = secureActor(ctx, true)
        require(novo in setOf(APROVADA, RECUSADA)) { "Situação inválida" }
        val entries = raw(ctx, KEY_RH)
        var changed = false
        for (i in 0 until entries.length()) {
            val o = entries.optJSONObject(i) ?: continue
            if (o.optString("id") == id && o.optString("situacao") == PENDENTE) {
                o.put("situacao", novo).put("atualizadoPor", actor).put("atualizadoEm", System.currentTimeMillis())
                changed = true
                break
            }
        }
        changed && persist(ctx, KEY_RH, entries)
    }

    fun criarLancamento(
        ctx: Context, titulo: String, tipo: String, categoria: String,
        valorCentavos: Long, vencimento: String, observacao: String
    ): Boolean = synchronized(this) {
        val actor = secureActor(ctx, false)
        require(titulo.trim().length in 3..100) { "Descrição deve ter entre 3 e 100 caracteres" }
        require(tipo in setOf(RECEITA, DESPESA)) { "Tipo de lançamento inválido" }
        require(categoria.trim().length in 2..60) { "Informe uma categoria" }
        require(valorCentavos > 0 && valorCentavos < 100_000_000_000L) { "Valor inválido" }
        require(vencimento.dateValid()) { "Data inválida em AAAA-MM-DD" }
        require(observacao.length <= 400) { "Observação muito longa" }
        val now = System.currentTimeMillis()
        val entry = JSONObject().put("id", UUID.randomUUID().toString())
            .put("titulo", titulo.trim()).put("tipo", tipo).put("categoria", categoria.trim())
            .put("centavos", valorCentavos).put("vencimento", vencimento)
            .put("observacao", observacao.trim()).put("situacao", PENDENTE)
            .put("criadoPor", actor).put("criadoEm", now)
            .put("atualizadoPor", actor).put("atualizadoEm", now)
        val entries = raw(ctx, KEY_FIN)
        entries.put(entry)
        persist(ctx, KEY_FIN, entries)
    }

    fun financeiro(ctx: Context): List<LancamentoFinanceiro> {
        secureActor(ctx, false)
        val array = raw(ctx, KEY_FIN)
        return (0 until array.length()).mapNotNull { i -> array.optJSONObject(i)?.let { o ->
            LancamentoFinanceiro(o.optString("id"), o.optString("titulo"), o.optString("tipo"),
                o.optString("categoria"), o.optLong("centavos"), o.optString("vencimento"),
                o.optString("observacao"), o.optString("situacao", PENDENTE),
                o.optString("criadoPor"), o.optLong("criadoEm"),
                o.optString("atualizadoPor"), o.optLong("atualizadoEm"))
        } }.sortedWith(compareBy<LancamentoFinanceiro> { it.situacao != PENDENTE }.thenBy { it.vencimento })
    }

    fun mudarSituacaoFinanceira(ctx: Context, id: String, novo: String): Boolean = synchronized(this) {
        val actor = secureActor(ctx, false)
        require(novo in setOf(LIQUIDADO, CANCELADO)) { "Situação inválida" }
        val entries = raw(ctx, KEY_FIN)
        var changed = false
        for (i in 0 until entries.length()) {
            val o = entries.optJSONObject(i) ?: continue
            if (o.optString("id") == id && o.optString("situacao") == PENDENTE) {
                o.put("situacao", novo).put("atualizadoPor", actor).put("atualizadoEm", System.currentTimeMillis())
                changed = true
                break
            }
        }
        changed && persist(ctx, KEY_FIN, entries)
    }

    /** A batida física é sempre do próprio usuário logado; RH acompanha, mas não se passa pelo colaborador. */
    fun registrarPonto(
        ctx: Context,
        tipo: String,
        latitude: Double? = null,
        longitude: Double? = null,
        observacao: String = ""
    ): Boolean = synchronized(this) {
        val actor = securePointActor(ctx)
        require(tipo in PontoRules.sequence) { "Tipo de ponto inválido" }
        require(observacao.length <= 300) { "Observação muito longa" }
        require((latitude == null) == (longitude == null)) { "Coordenadas incompletas" }
        require(latitude == null || (latitude.isFinite() && latitude in -90.0..90.0)) { "Latitude inválida" }
        require(longitude == null || (longitude.isFinite() && longitude in -180.0..180.0)) { "Longitude inválida" }
        val entries = raw(ctx, KEY_PONTO)
        val now = System.currentTimeMillis()
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(java.util.Date(now))
        val todayTypes = (0 until entries.length()).mapNotNull { i -> entries.optJSONObject(i) }
            .filter { it.optString("colaborador") == actor &&
                SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(java.util.Date(it.optLong("registradoEm"))) == day }
            .sortedBy { it.optLong("registradoEm") }
            .map { it.optString("tipo") }
        require(PontoRules.canRegister(todayTypes, tipo)) {
            "Sequência incorreta. Próxima batida: ${PontoRules.label(PontoRules.next(todayTypes))}"
        }
        val entry = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("colaborador", actor)
            .put("tipo", tipo)
            .put("latitude", latitude)
            .put("longitude", longitude)
            .put("observacao", observacao.trim())
            .put("registradoPor", actor)
            .put("registradoEm", now)
        entries.put(entry)
        persist(ctx, KEY_PONTO, entries)
    }

    fun pontos(ctx: Context, colaborador: String? = null): List<RegistroPonto> {
        val actor = securePointActor(ctx)
        val repo = UsuarioLocalRepository(ctx)
        val canViewAll = repo.isCeo(actor) || repo.papel(actor) == UsuarioLocalRepository.PAPEL_RH || repo.temPermissao(actor, "acessar_rh")
        val target = (colaborador?.trim()?.lowercase(Locale.ROOT) ?: actor)
        require(target == actor || canViewAll) { "Sem permissão para consultar este espelho" }
        val array = raw(ctx, KEY_PONTO)
        return (0 until array.length()).mapNotNull { i -> array.optJSONObject(i)?.let { o ->
            RegistroPonto(
                id = o.optString("id"),
                colaborador = o.optString("colaborador"),
                tipo = o.optString("tipo"),
                latitude = if (o.has("latitude") && !o.isNull("latitude")) o.optDouble("latitude") else null,
                longitude = if (o.has("longitude") && !o.isNull("longitude")) o.optDouble("longitude") else null,
                observacao = o.optString("observacao"),
                registradoPor = o.optString("registradoPor"),
                registradoEm = o.optLong("registradoEm")
            )
        } }.filter { it.colaborador == target }.sortedByDescending { it.registradoEm }
    }

    fun diasPonto(ctx: Context, colaborador: String? = null): List<DiaPonto> {
        val eventos = pontos(ctx, colaborador).sortedBy { it.registradoEm }
        val daily = eventos.groupBy { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(java.util.Date(it.registradoEm)) }
        return daily.map { (dia, lista) ->
            val ordered = lista.sortedBy { it.registradoEm }
            var minutosTrabalhados = 0L
            var minutosIntervalo = 0L
            var inicioPeriodo: Long? = null
            var inicioIntervalo: Long? = null
            ordered.forEach { ev ->
                when (ev.tipo) {
                    PONTO_ENTRADA -> if (inicioPeriodo == null) inicioPeriodo = ev.registradoEm
                    PONTO_SAIDA_ALMOCO -> {
                        if (inicioPeriodo != null) {
                            minutosTrabalhados += ((ev.registradoEm - inicioPeriodo!!) / 60000L)
                            inicioPeriodo = null
                        }
                        inicioIntervalo = ev.registradoEm
                    }
                    PONTO_VOLTA_ALMOCO -> {
                        if (inicioIntervalo != null) {
                            minutosIntervalo += ((ev.registradoEm - inicioIntervalo!!) / 60000L)
                            inicioIntervalo = null
                        }
                        inicioPeriodo = ev.registradoEm
                    }
                    PONTO_SAIDA -> {
                        if (inicioPeriodo != null) {
                            minutosTrabalhados += ((ev.registradoEm - inicioPeriodo!!) / 60000L)
                            inicioPeriodo = null
                        }
                    }
                }
            }
            val extras = (minutosTrabalhados - 480L).coerceAtLeast(0L).toInt()
            DiaPonto(
                data = dia,
                eventos = ordered,
                minutosTrabalhados = minutosTrabalhados.toInt(),
                minutosIntervalo = minutosIntervalo.toInt(),
                minutosExtras = extras,
                completo = ordered.any { it.tipo == PONTO_SAIDA }
            )
        }.sortedByDescending { it.data }
    }

    fun resumoPonto(ctx: Context, colaborador: String? = null): Map<String, Int> {
        val dias = diasPonto(ctx, colaborador)
        val totalMin = dias.sumOf { it.minutosTrabalhados }
        val totalExtra = dias.sumOf { it.minutosExtras }
        val diasCompletos = dias.count { it.completo && it.minutosTrabalhados >= 480 }
        val dsr = diasCompletos / 6 // estimativa ilustrativa, não substitui apuração trabalhista
        return mapOf(
            "minutos" to totalMin,
            "extras" to totalExtra,
            "dias" to dias.size,
            "diasCompletos" to diasCompletos,
            "dsr" to dsr
        )
    }
}
