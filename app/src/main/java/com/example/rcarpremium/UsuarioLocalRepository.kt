package com.example.rcarpremium

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Repositório local de usuários para modo demonstração/offline.
 * Senhas novas são armazenadas com PBKDF2; senhas antigas em texto puro são
 * migradas no primeiro login válido. Para produção, use autenticação no backend.
 */
class UsuarioLocalRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var autorizadoDevAte: Long = 0L
    private var autorDaAutorizacaoDev: String? = null

    init {
        // NENHUMA conta recebe automaticamente papel administrativo a partir de e-mail.
        // Não criar usuários com senhas fixas: credenciais são impossíveis de proteger no APK.
        // No build público a autenticação local está bloqueada até integração remota.
    }

    /** Apenas no build debug: habilita DEV local com senha escolhida pelo dono, nunca fixa no APK. */
    fun prepararDevTeste(senha: String): Boolean {
        if (!BuildConfig.ALLOW_LOCAL_ACCOUNTS || existeUsuario(DEV_EMAIL) || !senhaForte(senha)) return false
        return prefs.edit()
            .putString(keyNome(DEV_EMAIL), "Analista de TI (DEV) — teste")
            .putString(keyEmail(DEV_EMAIL), DEV_EMAIL)
            .putString(keySenha(DEV_EMAIL), hashSenha(senha))
            .putString(keyPapel(DEV_EMAIL), PAPEL_DEV)
            .putBoolean(keyAtivo(DEV_EMAIL), true)
            .putLong(keyCriadoEm(DEV_EMAIL), System.currentTimeMillis())
            .commit()
    }

    /** Cadastro público: usuários criados pela tela de cadastro sempre são clientes. */
    fun cadastrar(nome: String, email: String, senha: String): Boolean {
        if (!BuildConfig.ALLOW_LOCAL_ACCOUNTS) return false
        val emailNormalizado = normalizarEmail(email)
        if (nome.trim().isEmpty() || !emailValido(emailNormalizado) || senha.length < 8 ||
            prefs.contains(keySenha(emailNormalizado))) return false

        prefs.edit()
            .putString(keyNome(emailNormalizado), nome.trim())
            .putString(keyEmail(emailNormalizado), emailNormalizado)
            .putString(keySenha(emailNormalizado), hashSenha(senha))
            .putString(keyPapel(emailNormalizado), PAPEL_CLIENTE)
            .putLong(keyCriadoEm(emailNormalizado), System.currentTimeMillis())
            .apply()
        return true
    }

    fun autenticar(email: String, senha: String): Boolean {
        if (!BuildConfig.ALLOW_LOCAL_ACCOUNTS) return false
        val emailNormalizado = normalizarEmail(email)
        val senhaArmazenada = prefs.getString(keySenha(emailNormalizado), null) ?: return false
        if (!usuarioAtivo(emailNormalizado)) return false
        if (verificarSenha(senha, senhaArmazenada)) {
            // Migra registros antigos que guardavam a senha em texto puro.
            if (!senhaArmazenada.startsWith(PASSWORD_PREFIX)) {
                prefs.edit().putString(keySenha(emailNormalizado), hashSenha(senha)).apply()
            }
            return true
        }
        return false
    }

    fun autenticarInterno(email: String, senha: String, papelEsperado: String): Boolean {
        val emailNormalizado = normalizarEmail(email)
        if (!autenticar(emailNormalizado, senha)) return false
        return papel(emailNormalizado) == papelEsperado
    }

    fun existeUsuario(email: String): Boolean = prefs.contains(keySenha(normalizarEmail(email)))

    fun nomeDoUsuario(email: String): String? = prefs.getString(keyNome(normalizarEmail(email)), null)

    fun papel(email: String): String = prefs.getString(keyPapel(normalizarEmail(email)), PAPEL_CLIENTE)
        ?: PAPEL_CLIENTE

    /** Acesso completo operacional: CEOs e Rafael DEV. A concessão do cargo CEO
     * continua separada e reservada exclusivamente à conta DEV autenticada.
     */
    fun isCeo(email: String): Boolean = BuildConfig.ALLOW_LOCAL_ACCOUNTS && (papel(email) == PAPEL_CEO || isDev(email))

    fun isDev(email: String): Boolean {
        val normalized = normalizarEmail(email)
        return BuildConfig.ALLOW_LOCAL_ACCOUNTS && normalized == DEV_EMAIL && existeUsuario(normalized) &&
            papel(normalized) == PAPEL_DEV && usuarioAtivo(normalized) && !exigeTrocaSenha(normalized)
    }

    /** Além da verificação de cargo, exige a sessão local corrente de Rafael. */
    fun devAutorizadoNestaSessao(email: String): Boolean {
        val normalized = normalizarEmail(email)
        return isDev(normalized) && SessaoRcar.atual(appContext)?.email == normalized
    }

    /** Exige a senha atual de Rafael para operações que mudam o quadro de CEOs. */
    fun confirmarCredencialDev(emailDev: String, senhaAtual: String): Boolean {
        val authorized = devAutorizadoNestaSessao(emailDev) && autenticar(emailDev, senhaAtual)
        if (!authorized) {
            autorizadoDevAte = 0L
            autorDaAutorizacaoDev = null
            return false
        }
        autorDaAutorizacaoDev = normalizarEmail(emailDev)
        autorizadoDevAte = System.currentTimeMillis() + 60_000L
        return true
    }

    /** A credencial DEV precisa ser confirmada novamente para cada operação sensível. */
    private fun consumirConfirmacaoDev(emailDev: String): Boolean {
        val autorizado = autorDaAutorizacaoDev == normalizarEmail(emailDev) &&
            System.currentTimeMillis() < autorizadoDevAte
        autorizadoDevAte = 0L
        autorDaAutorizacaoDev = null
        return autorizado
    }

    data class HistoricoAlteracaoCargo(
        val responsavel: String, val alvo: String, val cargoAnterior: String,
        val cargoNovo: String, val dataHora: Long, val acao: String,
        val setorAnterior: String = "", val setorNovo: String = ""
    )

    fun historicoCargos(): List<HistoricoAlteracaoCargo> {
        val arr = runCatching { JSONArray(prefs.getString(KEY_CARGOS_AUDITORIA, "[]")) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { index ->
            arr.optJSONObject(index)?.let { o ->
                HistoricoAlteracaoCargo(o.optString("responsavel"), o.optString("alvo"),
                    o.optString("anterior"), o.optString("novo"), o.optLong("data"), o.optString("acao"),
                    o.optString("setorAnterior"), o.optString("setorNovo"))
            }
        }.sortedByDescending { it.dataHora }
    }

    fun removerHistoricoCargo(dataHora: Long, alvo: String, acao: String): Boolean {
        val source = runCatching { JSONArray(prefs.getString(KEY_CARGOS_AUDITORIA, "[]")) }.getOrDefault(JSONArray())
        val target = JSONArray()
        var removed = false
        for (index in 0 until source.length()) {
            val obj = source.optJSONObject(index) ?: continue
            val same = obj.optLong("data") == dataHora &&
                obj.optString("alvo").equals(alvo, true) &&
                obj.optString("acao") == acao
            if (same && !removed) {
                removed = true
            } else {
                target.put(obj)
            }
        }
        if (removed) prefs.edit().putString(KEY_CARGOS_AUDITORIA, target.toString()).apply()
        return removed
    }

    private fun registrarCargo(actor: String, target: String, previous: String, next: String, action: String,
                              previousSector: String = "", nextSector: String = "") {
        val arr = runCatching { JSONArray(prefs.getString(KEY_CARGOS_AUDITORIA, "[]")) }.getOrDefault(JSONArray())
        arr.put(JSONObject().put("responsavel", actor).put("alvo", target)
            .put("anterior", previous).put("novo", next)
            .put("acao", action).put("data", System.currentTimeMillis())
            .put("setorAnterior", previousSector).put("setorNovo", nextSector))
        val trimmed = JSONArray()
        for (index in (arr.length() - 150).coerceAtLeast(0) until arr.length()) {
            trimmed.put(arr.getJSONObject(index))
        }
        prefs.edit().putString(KEY_CARGOS_AUDITORIA, trimmed.toString()).apply()
    }

    /** Nenhum CEO convencional pode cadastrar outro CEO. */
    fun criarCeoPeloDev(emailDev: String, nome: String, emailNovo: String, senhaTemporaria: String): Boolean {
        if (!devAutorizadoNestaSessao(emailDev) || !consumirConfirmacaoDev(emailDev)) return false
        val target = normalizarEmail(emailNovo)
        if (target == DEV_EMAIL || nome.isBlank() || !emailValido(target) ||
            existeUsuario(target) || !senhaForte(senhaTemporaria)) return false
        val ok = prefs.edit()
            .putString(keyNome(target), nome.trim())
            .putString(keyEmail(target), target)
            .putString(keySenha(target), hashSenha(senhaTemporaria))
            .putString(keyPapel(target), PAPEL_CEO)
            .putBoolean(keyAtivo(target), true)
            .putBoolean(keyTrocaSenha(target), true)
            .putLong(keyCriadoEm(target), System.currentTimeMillis()).commit()
        if (ok) registrarCargo(normalizarEmail(emailDev), target, "", PAPEL_CEO, "CRIAR_CEO")
        return ok
    }

    fun setor(email: String): String {
        val normalized = normalizarEmail(email)
        val atual = papel(normalized)
        return prefs.getString(keySetor(normalized), null)?.takeIf { it.isNotBlank() }
            ?: RcarCargosSetores.setorPadrao(atual)
    }

    /** Uma confirmação de senha autoriza uma única mudança de cargo/setor. */
    fun alterarCargoESetorPeloDev(emailDev: String, emailAlvo: String, novoPapel: String, novoSetor: String): Boolean {
        if (!devAutorizadoNestaSessao(emailDev) || !consumirConfirmacaoDev(emailDev)) return false
        val target = normalizarEmail(emailAlvo)
        if (target == DEV_EMAIL || !existeUsuario(target) ||
            novoPapel !in PAPEIS_CRIAVEIS + PAPEL_CEO || novoSetor !in RcarCargosSetores.setores) return false
        val anterior = papel(target)
        val setorAnterior = setor(target)
        if (anterior == PAPEL_DEV || (anterior == novoPapel && setorAnterior == novoSetor)) return false
        val editor = prefs.edit().putString(keyPapel(target), novoPapel)
            .putString(keySetor(target), novoSetor).putBoolean(keyAtivo(target), true)
        if (novoPapel == PAPEL_CEO && anterior != PAPEL_CEO) {
            editor.putBoolean(keyTrocaSenha(target), true)
        }
        if (anterior != novoPapel) {
            PERMISSOES.forEach { editor.remove(keyPermissao(target, it)) }
        }
        val ok = editor.commit()
        if (ok) {
            registrarCargo(normalizarEmail(emailDev), target, anterior, novoPapel,
                if (anterior == novoPapel) "ALTERAR_SETOR" else "ALTERAR_CARGO",
                setorAnterior, novoSetor)
        }
        return ok
    }

    fun alterarCargoPeloDev(emailDev: String, emailAlvo: String, novoPapel: String): Boolean =
        alterarCargoESetorPeloDev(emailDev, emailAlvo, novoPapel, RcarCargosSetores.setorPadrao(novoPapel))


    data class UsuarioAdmin(val nome: String, val email: String, val papel: String, val ativo: Boolean)

    data class ClienteDetalhes(
        val nome: String,
        val email: String,
        val papel: String,
        val ativo: Boolean,
        val cpf: String,
        val rg: String,
        val telefone: String,
        val endereco: String,
        val numero: String,
        val bairro: String,
        val cidade: String,
        val estado: String,
        val cep: String,
        val complemento: String,
        val observacoes: String,
        val criadoEm: Long,
        val nascimento: String = "",
        val whatsapp: String = "",
        val telefoneAlternativo: String = "",
        val contatoPreferido: String = "",
        val referenciaEndereco: String = "",
        val placaVeiculo: String = "",
        val modeloVeiculo: String = "",
        val editadoPor: String = "",
        val editadoEm: Long = 0L
    )

    fun listarUsuarios(): List<UsuarioAdmin> {
        val emails = prefs.all.keys.filter { it.startsWith("usuario_email_") }
            .mapNotNull { prefs.getString(it, null) }.distinct()
        return emails.map { email ->
            UsuarioAdmin(
                nome = nomeDoUsuario(email) ?: email,
                email = email,
                papel = papel(email),
                ativo = prefs.getBoolean(keyAtivo(email), true)
            )
        }.sortedWith(compareBy<UsuarioAdmin> { it.papel }.thenBy { it.nome.lowercase() })
    }

    /** Criado somente a partir da área interna do CEO. */
    fun criarUsuarioPeloCeo(nome: String, email: String, senha: String, papel: String,
                           setor: String = RcarCargosSetores.setorPadrao(papel)): Boolean {
        val actor = SessaoRcar.atual(appContext)?.email ?: return false
        if (!isCeo(actor)) return false
        val normalized = normalizarEmail(email)
        if (nome.isBlank() || !emailValido(normalized) || senha.length < 8 ||
            existeUsuario(normalized) || papel !in PAPEIS_CRIAVEIS ||
            setor !in RcarCargosSetores.setores) return false
        prefs.edit()
            .putString(keyNome(normalized), nome.trim())
            .putString(keyEmail(normalized), normalized)
            .putString(keySenha(normalized), hashSenha(senha))
            .putString(keyPapel(normalized), papel)
            .putString(keySetor(normalized), setor)
            .putBoolean(keyAtivo(normalized), true)
            .putBoolean(keyTrocaSenha(normalized), true)
            .putLong(keyCriadoEm(normalized), prefs.getLong(keyCriadoEm(normalized), System.currentTimeMillis()))
            .apply()
        return true
    }

    fun usuarioAtivo(email: String): Boolean = prefs.getBoolean(keyAtivo(normalizarEmail(email)), true)

    fun definirAtivo(email: String, ativo: Boolean): Boolean {
        val actor = SessaoRcar.atual(appContext)?.email ?: return false
        if (!isCeo(actor)) return false
        val normalized = normalizarEmail(email)
        if (isCeo(normalized) || !existeUsuario(normalized)) return false
        prefs.edit().putBoolean(keyAtivo(normalized), ativo).apply()
        return true
    }

    fun definirPermissao(email: String, permissao: String, permitido: Boolean) {
        val actor = SessaoRcar.atual(appContext)?.email
        require(actor != null && isCeo(actor)) { "Somente CEO/DEV pode definir permissões principais." }
        val normalized = normalizarEmail(email)
        require(papel(normalized) in PAPEIS_EQUIPE) { "Permissões apenas para contas de equipe." }
        require(permissao in PERMISSOES) { "Permissão desconhecida." }
        require(permissao != "editar_design_loja" || devAutorizadoNestaSessao(actor)) {
            "Somente o Analista TI (DEV) autenticado pode liberar ou revogar a Central de Design."
        }
        require(permissao != "delegar_funcoes_rh" || papel(normalized) == PAPEL_RH) {
            "A delegação operacional só pode ser atribuída a uma conta RH."
        }
        prefs.edit().putBoolean(keyPermissao(normalized, permissao), permitido).commit()
        registrarDelegacao(actor, normalized, permissao, permitido, "CEO_DEV")
    }

    fun podeDelegarFuncoesRh(): Boolean {
        val actor = SessaoRcar.atual(appContext)?.email ?: return false
        return isCeo(actor) || (papel(actor) == PAPEL_RH &&
            temPermissao(actor, "delegar_funcoes_rh"))
    }

    /** RH só pode conceder a lista operacional aprovada no código; nunca cargos ou acessos estratégicos. */
    fun delegarOperacionalPeloRh(alvoEmail: String, permissao: String, liberar: Boolean): Boolean {
        val actor = SessaoRcar.atual(appContext)?.email ?: return false
        if (!podeDelegarFuncoesRh() || permissao !in PERMISSOES_DELEGAVEIS_RH) return false
        val alvo = normalizarEmail(alvoEmail)
        if (actor == alvo || !existeUsuario(alvo) || !usuarioAtivo(alvo) ||
            papel(alvo) !in PAPEIS_EQUIPE || papel(alvo) == PAPEL_RH ||
            isCeo(alvo) || isDev(alvo)) return false
        val saved = prefs.edit().putBoolean(keyPermissao(alvo, permissao), liberar).commit()
        if (saved) registrarDelegacao(actor, alvo, permissao, liberar, "DELEGACAO_RH")
        return saved
    }

    data class DelegacaoRhLog(val actor: String, val alvo: String, val permissao: String,
                               val liberada: Boolean, val origem: String, val data: Long)

    private fun registrarDelegacao(actor: String, alvo: String, perm: String, enable: Boolean, origem: String) {
        val arr = runCatching { JSONArray(prefs.getString("auditoria_permissoes_v1", "[]")) }.getOrDefault(JSONArray())
        arr.put(JSONObject().put("actor", actor).put("alvo", alvo).put("permissao", perm)
            .put("liberada", enable).put("origem", origem).put("data", System.currentTimeMillis()))
        // Mantém últimos 500 eventos no histórico local; em produção usar auditoria central imutável.
        val last = JSONArray()
        for (i in (arr.length() - 500).coerceAtLeast(0) until arr.length()) last.put(arr.optJSONObject(i))
        prefs.edit().putString("auditoria_permissoes_v1", last.toString()).commit()
    }

    fun historicoDelegacoesRh(): List<DelegacaoRhLog> {
        require(podeDelegarFuncoesRh()) { "Acesso negado ao histórico de permissões." }
        val arr = runCatching { JSONArray(prefs.getString("auditoria_permissoes_v1", "[]")) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { idx -> arr.optJSONObject(idx)?.let {
            DelegacaoRhLog(it.optString("actor"), it.optString("alvo"), it.optString("permissao"),
                it.optBoolean("liberada"), it.optString("origem"), it.optLong("data"))
        }}.sortedByDescending { it.data }
    }

    fun temPermissao(email: String?, permissao: String): Boolean {
        if (email.isNullOrBlank()) return false
        if (isCeo(email) && usuarioAtivo(email) && !exigeTrocaSenha(email)) return true
        if (papel(email) !in PAPEIS_EQUIPE || !usuarioAtivo(email) || exigeTrocaSenha(email)) return false
        return prefs.getBoolean(keyPermissao(email, permissao), false)
    }

    /** Exclusão local de cliente, autenticada por senha. Não substitui a exclusão remota. */
    fun excluirPropriaContaCliente(email: String, senhaAtual: String): Boolean {
        if (!BuildConfig.ALLOW_LOCAL_ACCOUNTS) return false
        val normalized = normalizarEmail(email)
        if (papel(normalized) != PAPEL_CLIENTE ||
            SessaoRcar.atual(appContext)?.email != normalized ||
            !autenticar(normalized, senhaAtual)) return false
        val editor = prefs.edit()
        val suffix = "_$normalized"
        // Todas as propriedades deste cadastro usam a convenção *_<email>.
        prefs.all.keys.filter { key ->
            key.endsWith(suffix) && (key.startsWith("usuario_") || key.startsWith("permissao_"))
        }.forEach(editor::remove)
        return editor.commit()
    }

    fun excluirUsuario(email: String): Boolean {
        val actor = SessaoRcar.atual(appContext)?.email ?: return false
        if (!isCeo(actor)) return false
        val normalized = normalizarEmail(email)
        if (isCeo(normalized) || !existeUsuario(normalized)) return false
        val editor = prefs.edit()
        listOf(
            keyNome(normalized), keyEmail(normalized), keySenha(normalized), keyPapel(normalized), keyAtivo(normalized), keySetor(normalized),
            keyCpf(normalized), keyRg(normalized), keyTelefone(normalized), keyEndereco(normalized), keyNumero(normalized),
            keyBairro(normalized), keyCidade(normalized), keyEstado(normalized), keyCep(normalized), keyComplemento(normalized),
            keyObservacoes(normalized), keyCriadoEm(normalized), keyTrocaSenha(normalized),
            keyTokenHash(normalized), keyTokenExpira(normalized), keyTokenTentativas(normalized)
        ).forEach { editor.remove(it) }
        listOf("nascimento", "whatsapp", "telefone_alternativo", "contato_preferido", "referencia_endereco",
            "placa_veiculo", "modelo_veiculo", "editado_por", "editado_em").forEach {
            editor.remove(keyExtraCliente(normalized, it))
        }
        PERMISSOES.forEach { editor.remove(keyPermissao(normalized, it)) }
        editor.apply()
        return true
    }

    fun listarClientesDetalhados(): List<ClienteDetalhes> = listarUsuarios()
        .filter { it.papel == PAPEL_CLIENTE }
        .mapNotNull { obterDetalhesCliente(it.email) }
        .sortedBy { it.nome.lowercase() }

    fun obterDetalhesCliente(email: String): ClienteDetalhes? {
        val normalized = normalizarEmail(email)
        if (!existeUsuario(normalized)) return null
        garantirPerfilBasico(normalized)
        return ClienteDetalhes(
            nome = nomeDoUsuario(normalized) ?: normalized,
            email = normalized,
            papel = papel(normalized),
            ativo = usuarioAtivo(normalized),
            cpf = prefs.getString(keyCpf(normalized), "") ?: "",
            rg = prefs.getString(keyRg(normalized), "") ?: "",
            telefone = prefs.getString(keyTelefone(normalized), "") ?: "",
            endereco = prefs.getString(keyEndereco(normalized), "") ?: "",
            numero = prefs.getString(keyNumero(normalized), "") ?: "",
            bairro = prefs.getString(keyBairro(normalized), "") ?: "",
            cidade = prefs.getString(keyCidade(normalized), "") ?: "",
            estado = prefs.getString(keyEstado(normalized), "") ?: "",
            cep = prefs.getString(keyCep(normalized), "") ?: "",
            complemento = prefs.getString(keyComplemento(normalized), "") ?: "",
            observacoes = prefs.getString(keyObservacoes(normalized), "") ?: "",
            criadoEm = prefs.getLong(keyCriadoEm(normalized), 0L),
            nascimento = prefs.getString(keyExtraCliente(normalized, "nascimento"), "") ?: "",
            whatsapp = prefs.getString(keyExtraCliente(normalized, "whatsapp"), "") ?: "",
            telefoneAlternativo = prefs.getString(keyExtraCliente(normalized, "telefone_alternativo"), "") ?: "",
            contatoPreferido = prefs.getString(keyExtraCliente(normalized, "contato_preferido"), "") ?: "",
            referenciaEndereco = prefs.getString(keyExtraCliente(normalized, "referencia_endereco"), "") ?: "",
            placaVeiculo = prefs.getString(keyExtraCliente(normalized, "placa_veiculo"), "") ?: "",
            modeloVeiculo = prefs.getString(keyExtraCliente(normalized, "modelo_veiculo"), "") ?: "",
            editadoPor = prefs.getString(keyExtraCliente(normalized, "editado_por"), "") ?: "",
            editadoEm = prefs.getLong(keyExtraCliente(normalized, "editado_em"), 0L)
        )
    }

    fun salvarDetalhesCliente(
        email: String,
        cpf: String,
        rg: String,
        telefone: String,
        endereco: String,
        numero: String,
        bairro: String,
        cidade: String,
        estado: String,
        cep: String,
        complemento: String,
        observacoes: String,
        nascimento: String = "",
        whatsapp: String = "",
        telefoneAlternativo: String = "",
        contatoPreferido: String = "",
        referenciaEndereco: String = "",
        placaVeiculo: String = "",
        modeloVeiculo: String = ""
    ): Boolean {
        val normalized = normalizarEmail(email)
        val actor = SessaoRcar.atual(appContext)?.email ?: return false
        // Ficha administrativa: somente CEO/DEV pode editar, e o perfil permanece CLIENTE.
        if (!isCeo(actor) || !usuarioAtivo(actor) || !existeUsuario(normalized) || papel(normalized) != PAPEL_CLIENTE) return false
        garantirPerfilBasico(normalized)
        return prefs.edit()
            .putString(keyCpf(normalized), cpf.trim())
            .putString(keyRg(normalized), rg.trim())
            .putString(keyTelefone(normalized), telefone.trim())
            .putString(keyEndereco(normalized), endereco.trim())
            .putString(keyNumero(normalized), numero.trim())
            .putString(keyBairro(normalized), bairro.trim())
            .putString(keyCidade(normalized), cidade.trim())
            .putString(keyEstado(normalized), estado.trim().uppercase())
            .putString(keyCep(normalized), cep.trim())
            .putString(keyComplemento(normalized), complemento.trim())
            .putString(keyObservacoes(normalized), observacoes.trim())
            .putString(keyExtraCliente(normalized, "nascimento"), nascimento.trim())
            .putString(keyExtraCliente(normalized, "whatsapp"), whatsapp.trim())
            .putString(keyExtraCliente(normalized, "telefone_alternativo"), telefoneAlternativo.trim())
            .putString(keyExtraCliente(normalized, "contato_preferido"), contatoPreferido.trim())
            .putString(keyExtraCliente(normalized, "referencia_endereco"), referenciaEndereco.trim())
            .putString(keyExtraCliente(normalized, "placa_veiculo"), placaVeiculo.trim().uppercase(Locale.ROOT))
            .putString(keyExtraCliente(normalized, "modelo_veiculo"), modeloVeiculo.trim())
            .putString(keyExtraCliente(normalized, "editado_por"), actor)
            .putLong(keyExtraCliente(normalized, "editado_em"), System.currentTimeMillis())
            .commit()
    }

    private fun garantirPerfilBasico(email: String) {
        val editor = prefs.edit()
        if (!prefs.contains(keyCriadoEm(email))) editor.putLong(keyCriadoEm(email), System.currentTimeMillis())
        if (!prefs.contains(keyCpf(email))) editor.putString(keyCpf(email), "")
        if (!prefs.contains(keyRg(email))) editor.putString(keyRg(email), "")
        if (!prefs.contains(keyTelefone(email))) editor.putString(keyTelefone(email), "")
        if (!prefs.contains(keyEndereco(email))) editor.putString(keyEndereco(email), "")
        if (!prefs.contains(keyNumero(email))) editor.putString(keyNumero(email), "")
        if (!prefs.contains(keyBairro(email))) editor.putString(keyBairro(email), "")
        if (!prefs.contains(keyCidade(email))) editor.putString(keyCidade(email), "")
        if (!prefs.contains(keyEstado(email))) editor.putString(keyEstado(email), "")
        if (!prefs.contains(keyCep(email))) editor.putString(keyCep(email), "")
        if (!prefs.contains(keyComplemento(email))) editor.putString(keyComplemento(email), "")
        if (!prefs.contains(keyObservacoes(email))) editor.putString(keyObservacoes(email), "")
        editor.apply()
    }

    /** Contas criadas pelo CEO precisam substituir a senha inicial antes de iniciar sessão. */
    fun exigeTrocaSenha(email: String): Boolean =
        prefs.getBoolean(keyTrocaSenha(normalizarEmail(email)), false)

    fun trocarSenhaInicial(email: String, senhaAtual: String, novaSenha: String): Boolean {
        val normalized = normalizarEmail(email)
        if (!exigeTrocaSenha(normalized) || !autenticar(normalized, senhaAtual) ||
            !senhaForte(novaSenha) || senhaAtual == novaSenha) return false
        return prefs.edit()
            .putString(keySenha(normalized), hashSenha(novaSenha))
            .putBoolean(keyTrocaSenha(normalized), false)
            .remove(keyTokenHash(normalized)).remove(keyTokenExpira(normalized))
            .remove(keyTokenTentativas(normalized)).commit()
    }

    /** Apenas o CEO logado no próprio aparelho pode emitir tokens de recuperação. */
    fun emitirTokenRecuperacao(emailCeo: String, emailAlvo: String): String? {
        val ceo = normalizarEmail(emailCeo)
        val alvo = normalizarEmail(emailAlvo)
        if (SessaoRcar.atual(appContext)?.email != ceo ||
            !existeUsuario(ceo) || !usuarioAtivo(ceo) || !isCeo(ceo) ||
            exigeTrocaSenha(ceo) || !existeUsuario(alvo) || isDev(alvo) ||
            (papel(alvo) == PAPEL_CEO && !devAutorizadoNestaSessao(ceo))) return null
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val token = bytes.joinToString("") { "%02X".format(it.toInt() and 255) }
        val hash = hashToken(alvo, token)
        val expiration = System.currentTimeMillis() + 15L * 60 * 1000
        val saved = prefs.edit().putString(keyTokenHash(alvo), hash)
            .putLong(keyTokenExpira(alvo), expiration)
            .putInt(keyTokenTentativas(alvo), 0).commit()
        return if (saved) token.chunked(4).joinToString("-") else null
    }

    /** Token de 128 bits: utilização única, no máximo cinco tentativas, validade de 15 minutos. */
    fun redefinirSenhaComToken(email: String, token: String, novaSenha: String): Boolean {
        val normalized = normalizarEmail(email)
        val cleanToken = token.filter { it.isLetterOrDigit() }.uppercase(java.util.Locale.ROOT)
        if (!existeUsuario(normalized) || isDev(normalized) || !senhaForte(novaSenha) ||
            cleanToken.length != 32) return false
        val savedHash = prefs.getString(keyTokenHash(normalized), null) ?: return false
        val expiration = prefs.getLong(keyTokenExpira(normalized), 0L)
        val attempts = prefs.getInt(keyTokenTentativas(normalized), 0)
        if (System.currentTimeMillis() >= expiration || attempts >= 5) {
            invalidarToken(normalized)
            return false
        }
        if (!MessageDigest.isEqual(savedHash.toByteArray(Charsets.UTF_8),
                hashToken(normalized, cleanToken).toByteArray(Charsets.UTF_8))) {
            prefs.edit().putInt(keyTokenTentativas(normalized), attempts + 1).apply()
            if (attempts + 1 >= 5) invalidarToken(normalized)
            return false
        }
        return prefs.edit().putString(keySenha(normalized), hashSenha(novaSenha))
            .putBoolean(keyTrocaSenha(normalized), false)
            .remove(keyTokenHash(normalized)).remove(keyTokenExpira(normalized))
            .remove(keyTokenTentativas(normalized)).commit()
    }

    private fun invalidarToken(email: String) {
        prefs.edit().remove(keyTokenHash(email)).remove(keyTokenExpira(email))
            .remove(keyTokenTentativas(email)).apply()
    }

    private fun hashToken(email: String, token: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((email + ":" + token).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }

    private fun senhaForte(senha: String): Boolean =
        senha.length >= 10 && senha.any { it.isUpperCase() } &&
        senha.any { it.isLowerCase() } && senha.any { it.isDigit() } &&
        senha.any { !it.isLetterOrDigit() }

    private fun verificarSenha(senha: String, armazenada: String): Boolean {
        if (!armazenada.startsWith(PASSWORD_PREFIX)) return armazenada == senha
        return try {
            val partes = armazenada.split('$')
            if (partes.size != 4) return false
            val iterations = partes[1].toInt()
            val salt = Base64.decode(partes[2], Base64.NO_WRAP)
            val hashSalvo = Base64.decode(partes[3], Base64.NO_WRAP)
            MessageDigest.isEqual(hashSalvo, derivar(senha, salt, iterations, hashSalvo.size))
        } catch (_: Exception) {
            false
        }
    }

    private fun hashSenha(senha: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = derivar(senha, salt, ITERATIONS, HASH_BYTES)
        return listOf(PASSWORD_PREFIX, ITERATIONS.toString(), Base64.encodeToString(salt, Base64.NO_WRAP), Base64.encodeToString(hash, Base64.NO_WRAP)).joinToString("\$")
    }

    private fun derivar(senha: String, salt: ByteArray, iterations: Int, tamanho: Int): ByteArray {
        val spec = PBEKeySpec(senha.toCharArray(), salt, iterations, tamanho * 8)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun normalizarEmail(email: String) = email.trim().lowercase()
    private fun emailValido(email: String) = android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()

    private fun keyNome(email: String) = "usuario_nome_$email"
    private fun keyEmail(email: String) = "usuario_email_$email"
    private fun keySenha(email: String) = "usuario_senha_$email"
    private fun keyPapel(email: String) = "usuario_papel_$email"
    private fun keySetor(email: String) = "usuario_setor_$email"
    private fun keyAtivo(email: String) = "usuario_ativo_$email"
    private fun keyCpf(email: String) = "usuario_cpf_$email"
    private fun keyRg(email: String) = "usuario_rg_$email"
    private fun keyTelefone(email: String) = "usuario_telefone_$email"
    private fun keyEndereco(email: String) = "usuario_endereco_$email"
    private fun keyNumero(email: String) = "usuario_numero_$email"
    private fun keyBairro(email: String) = "usuario_bairro_$email"
    private fun keyCidade(email: String) = "usuario_cidade_$email"
    private fun keyEstado(email: String) = "usuario_estado_$email"
    private fun keyCep(email: String) = "usuario_cep_$email"
    private fun keyComplemento(email: String) = "usuario_complemento_$email"
    private fun keyObservacoes(email: String) = "usuario_observacoes_$email"
    private fun keyExtraCliente(email: String, campo: String) = "usuario_cliente_${campo}_$email"
    private fun keyCriadoEm(email: String) = "usuario_criado_em_$email"
    private fun keyTrocaSenha(email: String) = "usuario_troca_senha_$email"
    private fun keyTokenHash(email: String) = "usuario_token_hash_$email"
    private fun keyTokenExpira(email: String) = "usuario_token_expira_$email"
    private fun keyTokenTentativas(email: String) = "usuario_token_tentativas_$email"
    private fun keyPermissao(email: String, permissao: String) = "permissao_${permissao}_$email"

    companion object {
        private const val PREFS_NAME = "rcarpremium_usuarios"
        private const val KEY_MIGRACAO_CEO = "migracao_credenciais_ceo_v1"
        private const val PASSWORD_PREFIX = "pbkdf2"
        private const val ITERATIONS = 120_000
        private const val SALT_BYTES = 16
        private const val HASH_BYTES = 32

        const val PAPEL_CEO = "CEO"
        const val PAPEL_DEV = "DEV"
        const val DEV_EMAIL = "rafaellimeiracarlos@gmail.com"
        private const val KEY_CARGOS_AUDITORIA = "rcar_historico_autorizacoes_ceo_v1"
        const val PAPEL_FUNCIONARIO = "FUNCIONARIO"
        const val PAPEL_GERENTE = "GERENTE"
        const val PAPEL_CLIENTE = "CLIENTE"
        const val PAPEL_RH = "RH"
        const val PAPEL_FINANCEIRO = "FINANCEIRO"
        const val PAPEL_ESTOQUE = "ESTOQUE"
        const val PAPEL_VENDAS = "VENDAS"
        const val PAPEL_LOGISTICA = "LOGISTICA"
        const val PAPEL_SUPORTE = "SUPORTE"
        const val PAPEL_COMPRAS = "COMPRAS"
        const val PAPEL_SUPERVISOR = "SUPERVISOR"
        const val PAPEL_COORDENADOR = "COORDENADOR"
        const val PAPEL_ADMINISTRATIVO = "ADMINISTRATIVO"
        const val PAPEL_COMERCIAL = "COMERCIAL"
        const val PAPEL_MARKETING = "MARKETING"
        const val PAPEL_FISCAL = "FISCAL"
        const val PAPEL_CONTABILIDADE = "CONTABILIDADE"
        const val PAPEL_EXPEDICAO = "EXPEDICAO"
        const val PAPEL_TRANSPORTE = "TRANSPORTE"
        const val PAPEL_TI_SUPORTE = "TI_SUPORTE"
        const val PAPEL_QUALIDADE = "QUALIDADE"
        const val PAPEL_AUDITORIA = "AUDITORIA"
        const val PAPEL_ATENDIMENTO = "ATENDIMENTO"
        const val PAPEL_POS_VENDAS = "POS_VENDAS"
        val PAPEIS_EQUIPE = setOf(
            PAPEL_FUNCIONARIO, PAPEL_GERENTE, PAPEL_RH, PAPEL_FINANCEIRO,
            PAPEL_ESTOQUE, PAPEL_VENDAS, PAPEL_LOGISTICA, PAPEL_SUPORTE, PAPEL_COMPRAS,
            PAPEL_SUPERVISOR, PAPEL_COORDENADOR, PAPEL_ADMINISTRATIVO, PAPEL_COMERCIAL,
            PAPEL_MARKETING, PAPEL_FISCAL, PAPEL_CONTABILIDADE, PAPEL_EXPEDICAO,
            PAPEL_TRANSPORTE, PAPEL_TI_SUPORTE, PAPEL_QUALIDADE, PAPEL_AUDITORIA,
            PAPEL_ATENDIMENTO, PAPEL_POS_VENDAS
        )
        val PAPEIS_CRIAVEIS = PAPEIS_EQUIPE + PAPEL_CLIENTE
        val PERMISSOES = listOf(
            "cadastrar_produtos",
            "gerenciar_estoque",
            "conferir_recebimento",
            "lancar_notas",
            "ver_vendas",
            "gerenciar_pedidos",
            "pausar_anuncios",
            "registrar_vendas",
            "solicitar_reposicao_estoque",
            "acessar_rh",
            "acessar_financeiro",
            "delegar_funcoes_rh",
            "editar_design_loja"
        )

        /** Somente estas funções operacionais podem ser delegadas pelo RH autorizado. */
        val PERMISSOES_DELEGAVEIS_RH = linkedMapOf(
            "cadastrar_produtos" to "Cadastrar produtos",
            "conferir_recebimento" to "Conferir recebimentos",
            "ver_vendas" to "Consultar vendas",
            "solicitar_reposicao_estoque" to "Solicitar reposição"
        )

        const val CEO_EMAIL = "rafaellimeiracarlos@gmail.com"
        const val CEO_EMAIL_SECUNDARIO = "renancarlos888@gmail.com"
        const val FUNCIONARIO_EMAIL = "funcionario@rcarpremium.com"
    }
}
