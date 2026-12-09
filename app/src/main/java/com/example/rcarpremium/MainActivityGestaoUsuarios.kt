package com.example.rcarpremium

import androidx.appcompat.app.AlertDialog
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Área restrita ao CEO para criação, bloqueio, remoção e concessão de permissões.
 * Esta tela usa os dados locais do modo de demonstração/offline.
 */
class MainActivityGestaoUsuarios : RcarBaseActivity() {

    private lateinit var root: LinearLayout
    private lateinit var usersContainer: LinearLayout
    private lateinit var statsRow: LinearLayout
    private lateinit var accountCount: TextView
    private lateinit var searchField: EditText
    private lateinit var repo: UsuarioLocalRepository
    private val filterChips = mutableMapOf<String, TextView>()

    private var searchQuery = ""
    private var statusFilter = FILTER_ALL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repo = UsuarioLocalRepository(this)
        val currentEmail = SessaoRcar.atual(this)?.email.orEmpty()
        if (!repo.isCeo(currentEmail)) {
            Toast.makeText(this, "Apenas o CEO pode gerenciar contas.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(COLOR_BACKGROUND)
            isFillViewport = true
            clipToPadding = false
        }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
            setBackgroundColor(COLOR_BACKGROUND)
        }
        scroll.addView(root)
        setContentView(scroll)
        render()
    }

    private fun render() {
        root.removeAllViews()
        filterChips.clear()
        buildHeader()
        buildOverview()
        if (souDev()) buildDevGovernanceCard()
        buildCreateAccessCard()
        buildAccountDirectory()
        addSpace(18)
        addActionButton("←  Voltar ao painel", COLOR_SURFACE, COLOR_TEXT) { finish() }
    }

    private fun buildHeader() {
        val brandRow = horizontalLayout().apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        brandRow.addView(textView("RCAR", 14f, true, COLOR_ORANGE))
        brandRow.addView(textView("  /  CENTRAL DE CONTROLE", 11f, true, COLOR_MUTED))
        brandRow.addView(View(this), LinearLayout.LayoutParams(0, dp(1), 1f))
        brandRow.addView(badge(if (souDev()) "DEV • RAFAEL" else "ACESSO CEO", COLOR_ORANGE_DARK, COLOR_ORANGE_LIGHT))
        root.addView(brandRow)
        addSpace(20)
        root.addView(textView("Gestão de acessos", 27f, true, COLOR_TEXT))
        addSpace(5)
        root.addView(textView("Controle quem entra no sistema e quais áreas cada funcionário pode utilizar.", 14f, false, COLOR_MUTED))
        addSpace(14)
        val alert = horizontalLayout().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(COLOR_ORANGE_TINT, 12, COLOR_ORANGE_DARK)
        }
        alert.addView(textView("●", 12f, true, COLOR_ORANGE))
        alert.addView(textView(if (souDev())
            "  DEV autorizado: gerencia CEOs, cargos e acessos neste dispositivo"
            else "  Área CEO: criação de CEOs e alterações de cargo são exclusivas do Rafael DEV",
            11f, false, COLOR_ORANGE_LIGHT))
        root.addView(alert)
        addSpace(18)
    }

    private fun buildOverview() {
        val users = repo.listarUsuarios()
        val active = users.count { it.ativo }
        val blocked = users.size - active
        statsRow = horizontalLayout()
        statsRow.addView(statCard("CONTAS", users.size.toString(), "cadastradas", COLOR_ORANGE), weightedParams())
        statsRow.addView(spaceView(8, horizontal = true))
        statsRow.addView(statCard("ATIVAS", active.toString(), "com acesso", COLOR_GREEN), weightedParams())
        statsRow.addView(spaceView(8, horizontal = true))
        statsRow.addView(statCard("BLOQUEADAS", blocked.toString(), "sem acesso", COLOR_RED), weightedParams())
        root.addView(statsRow)
        addSpace(22)
    }

    private fun statCard(title: String, value: String, caption: String, accent: Int): LinearLayout {
        val card = verticalLayout().apply {
            setPadding(dp(12), dp(13), dp(10), dp(12))
            background = rounded(COLOR_SURFACE, 16, COLOR_BORDER)
        }
        card.addView(textView(title, 9f, true, COLOR_MUTED))
        addSpaceTo(card, 7)
        card.addView(textView(value, 25f, true, accent))
        addSpaceTo(card, 2)
        card.addView(textView(caption, 10f, false, COLOR_MUTED))
        return card
    }

    private fun souDev(): Boolean = repo.devAutorizadoNestaSessao(SessaoRcar.atual(this)?.email.orEmpty())

    /** Ações exclusivas: nem CEOs nem funcionários veem ou conseguem executar estas operações. */
    private fun buildDevGovernanceCard() {
        val box = cardLayout()
        box.addView(sectionEyebrow("GESTÃO DE CARGOS • EXCLUSIVO DEV"))
        addSpaceTo(box, 6)
        box.addView(textView("Autorização final do Rafael", 19f, true, COLOR_TEXT))
        addSpaceTo(box, 5)
        box.addView(textView("Somente a conta Analista de TI (DEV) de Rafael pode criar CEOs e alterar o cargo de qualquer CEO. Todas as decisões ficam no histórico local.", 12f, false, COLOR_MUTED))
        addSpaceTo(box, 14)
        val createCeo = actionButton("＋  ADICIONAR NOVO CEO", COLOR_PRIMARY, COLOR_TEXT)
        createCeo.setOnClickListener { dialogNovoCeo() }
        box.addView(createCeo, LinearLayout.LayoutParams(-1, dp(46)))
        addSpaceTo(box, 9)
        val history = actionButton("▤  VER HISTÓRICO DE AUTORIZAÇÕES", COLOR_SURFACE_ALT, COLOR_TEXT)
        history.setOnClickListener { verHistoricoCargos() }
        box.addView(history, LinearLayout.LayoutParams(-1, dp(44)))
        root.addView(box)
        addSpace(18)
    }

    private fun dialogNovoCeo() {
        if (!souDev()) return
        val form = verticalLayout().apply { setPadding(dp(16), dp(10), dp(16), dp(6)) }
        val nome = inputField("Nome do novo CEO", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        val email = inputField("E-mail de acesso do novo CEO", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val senha = inputField("Senha provisória forte (10+ caracteres)", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        form.addView(textView("O usuário deverá alterar a senha na primeira entrada. O CEO criado não poderá autorizar novos CEOs.", 12f, false, COLOR_MUTED))
        addSpaceTo(form, 10)
        form.addView(nome)
        addSpaceTo(form, 10)
        form.addView(email)
        addSpaceTo(form, 10)
        form.addView(senha)
        val dialog = AlertDialog.Builder(this)
            .setTitle("Novo CEO • autorização DEV")
            .setView(form)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Autorizar e criar", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(COLOR_ORANGE)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val actor = SessaoRcar.atual(this)?.email.orEmpty()
                if (nome.text.isBlank() || email.text.isBlank() || senha.text.isBlank()) {
                    Toast.makeText(this, "Preencha nome, e-mail e senha provisória forte.", Toast.LENGTH_LONG).show()
                } else {
                    pedirConfirmacaoSenhaDev {
                        val done = repo.criarCeoPeloDev(actor, nome.text.toString(), email.text.toString(), senha.text.toString())
                        if (done) {
                            Toast.makeText(this, "CEO autorizado pelo Rafael. Troca obrigatória da senha provisória.", Toast.LENGTH_LONG).show()
                            dialog.dismiss()
                            render()
                        } else {
                            Toast.makeText(this, "Não autorizado. Confira se o e-mail é novo e se a senha possui 10+ caracteres, maiúscula, minúscula, número e símbolo.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
        dialog.show()
    }

    private fun dialogAlterarCargo(
        user: UsuarioLocalRepository.UsuarioAdmin,
        aoSalvar: () -> Unit = { render() }
    ) {
        if (!souDev() || user.papel == UsuarioLocalRepository.PAPEL_DEV) return
        val cargos = RcarCargosSetores.todos
        val setores = RcarCargosSetores.setores
        val cargoAtual = user.papel
        val setorAtual = repo.setor(user.email)

        val form = verticalLayout().apply {
            setPadding(dp(18), dp(14), dp(18), dp(12))
        }
        form.addView(textView(user.nome, 17f, true, COLOR_TEXT))
        addSpaceTo(form, 3)
        form.addView(textView(user.email, 12f, false, COLOR_MUTED))
        addSpaceTo(form, 12)
        form.addView(textView("Escolha o novo cargo e o setor de atuação.", 12f, false, COLOR_MUTED))
        addSpaceTo(form, 13)
        form.addView(sectionEyebrow("CARGO / FUNÇÃO"))
        addSpaceTo(form, 7)
        val cargoSpinner = styledSpinner(cargos.map { it.nome })
        form.addView(cargoSpinner, LinearLayout.LayoutParams(-1, dp(52)))
        addSpaceTo(form, 15)
        form.addView(sectionEyebrow("SETOR / DEPARTAMENTO"))
        addSpaceTo(form, 7)
        val setorSpinner = styledSpinner(setores)
        form.addView(setorSpinner, LinearLayout.LayoutParams(-1, dp(52)))
        addSpaceTo(form, 13)
        form.addView(textView(
            "Novos cargos não recebem acesso automático. O CEO pode liberar permissões operacionais individualmente. " +
                "Somente Rafael DEV pode conceder ou retirar o cargo de CEO.",
            12f, false, COLOR_MUTED
        ))
        cargoSpinner.setSelection(cargos.indexOfFirst { it.codigo == cargoAtual }.coerceAtLeast(0))
        setorSpinner.setSelection(setores.indexOf(setorAtual).coerceAtLeast(0))

        AlertDialog.Builder(this)
            .setTitle("Alterar cargo")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Continuar") { _, _ ->
                val novoCargo = cargos[cargoSpinner.selectedItemPosition]
                val novoSetor = setores[setorSpinner.selectedItemPosition]
                if (novoCargo.codigo == cargoAtual && novoSetor == setorAtual) {
                    Toast.makeText(this, "Nenhuma alteração selecionada.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val alerta = if (novoCargo.codigo != cargoAtual)
                    "As permissões operacionais anteriores serão reiniciadas ao trocar de cargo."
                else "As permissões atuais serão preservadas, pois somente o setor está mudando."
                AlertDialog.Builder(this)
                    .setTitle("Confirmar alteração?")
                    .setMessage(
                        "Conta: ${user.email}\n" +
                            "Cargo: ${roleLabel(cargoAtual)} → ${novoCargo.nome}\n" +
                            "Setor: $setorAtual → $novoSetor\n\n" +
                            "$alerta\n\nEsta ação será registrada no histórico."
                    )
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Confirmar") { _, _ ->
                        pedirConfirmacaoSenhaDev {
                            val actor = SessaoRcar.atual(this)?.email.orEmpty()
                            if (repo.alterarCargoESetorPeloDev(actor, user.email, novoCargo.codigo, novoSetor)) {
                                SessaoLocalStore.encerrar(this, user.email)
                                Toast.makeText(this, "Cargo e setor atualizados.", Toast.LENGTH_LONG).show()
                                aoSalvar()
                            } else {
                                Toast.makeText(this, "Não foi possível alterar cargo/setor.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }.show()
            }.show()
    }

    private fun styledSpinner(opcoes: List<String>): Spinner = Spinner(this).apply {
        background = rounded(COLOR_SURFACE_ALT, 12, COLOR_BORDER)
        setPadding(dp(10), dp(4), dp(10), dp(4))
        adapter = object : ArrayAdapter<String>(this@MainActivityGestaoUsuarios,
            android.R.layout.simple_spinner_item, opcoes) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                (super.getView(position, convertView, parent) as TextView).apply {
                    text = "${getItem(position)}  ▾"
                    setTextColor(COLOR_TEXT)
                    textSize = 14f
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                }
            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
                (super.getDropDownView(position, convertView, parent) as TextView).apply {
                    setTextColor(COLOR_TEXT)
                    setBackgroundColor(COLOR_SURFACE_ALT)
                    textSize = 14f
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
        }.also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
    }

    private fun pedirConfirmacaoSenhaDev(acao: () -> Unit) {
        if (!souDev()) return
        val input = inputField("Senha atual do Rafael (DEV)", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        val form = verticalLayout().apply {
            setPadding(dp(18), dp(10), dp(18), dp(8))
            addView(textView("Confirme sua identidade para autorizar mudanças em contas CEO.", 12f, false, COLOR_MUTED))
            addSpaceTo(this, 10)
            addView(input)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Confirmar autorização DEV")
            .setView(form)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Autorizar", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val actor = SessaoRcar.atual(this)?.email.orEmpty()
                val senha = input.text.toString()
                if (repo.confirmarCredencialDev(actor, senha)) {
                    input.setText("")
                    dialog.dismiss()
                    acao()
                } else {
                    input.setText("")
                    Toast.makeText(this, "Credencial DEV incorreta. Autorização negada.", Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show()
    }

    private fun verHistoricoCargos() {
        if (!souDev()) return
        val dialog = Dialog(this)
        val wrapper = verticalLayout().apply {
            setPadding(dp(16), dp(14), dp(16), dp(10))
            setBackgroundColor(COLOR_BACKGROUND)
        }
        wrapper.addView(textView("Histórico de autorizações DEV", 19f, true, COLOR_TEXT))
        addSpaceTo(wrapper, 4)
        wrapper.addView(textView("Revise, remova registros locais ou edite novamente o cargo autorizado para cada conta.", 12f, false, COLOR_MUTED))
        addSpaceTo(wrapper, 12)

        val listScroll = ScrollView(this).apply { isFillViewport = true }
        val listBox = verticalLayout()
        val logs = repo.historicoCargos().take(100)
        if (logs.isEmpty()) {
            val empty = cardLayout()
            empty.addView(textView("Nenhuma autorização foi registrada neste dispositivo.", 13f, false, COLOR_MUTED))
            listBox.addView(empty)
        } else {
            logs.forEachIndexed { index, item ->
                listBox.addView(historyCard(item, dialog))
                if (index < logs.lastIndex) addSpaceTo(listBox, 10)
            }
        }
        listScroll.addView(listBox)
        wrapper.addView(listScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        addSpaceTo(wrapper, 10)
        val footer = horizontalLayout()
        val close = actionButton("Fechar", COLOR_SURFACE_ALT, COLOR_TEXT)
        close.setOnClickListener { dialog.dismiss() }
        footer.addView(close, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)))
        wrapper.addView(footer)
        dialog.setContentView(wrapper)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog.show()
    }

    private fun historyCard(item: UsuarioLocalRepository.HistoricoAlteracaoCargo, parentDialog: Dialog): LinearLayout {
        val card = cardLayout()
        card.addView(sectionEyebrow(if (item.acao == "CRIAR_CEO") "AUTORIZAÇÃO DE NOVO CEO" else "ALTERAÇÃO DE CARGO"))
        addSpaceTo(card, 6)
        card.addView(textView(item.alvo, 16f, true, COLOR_TEXT))
        addSpaceTo(card, 6)
        val whenStr = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale("pt", "BR"))
            .format(java.util.Date(item.dataHora))
        card.addView(textView("Registrado em $whenStr • por ${item.responsavel}", 11f, false, COLOR_MUTED))
        addSpaceTo(card, 10)
        card.addView(textView("Cargo anterior: ${item.cargoAnterior.ifBlank { "Nova conta" }}", 12f, false, COLOR_TEXT))
        addSpaceTo(card, 3)
        card.addView(textView("Cargo autorizado: ${roleLabel(item.cargoNovo)}", 12f, true, COLOR_ORANGE_LIGHT))
        if (item.setorNovo.isNotBlank()) {
            addSpaceTo(card, 4)
            card.addView(textView("Setor: ${item.setorAnterior.ifBlank { "Não informado" }} → ${item.setorNovo}", 12f, false, COLOR_MUTED))
        }
        addSpaceTo(card, 12)

        val row = horizontalLayout()
        val edit = actionButton("✎  EDITAR AUTORIZAÇÃO", COLOR_SURFACE_ALT, COLOR_TEXT)
        edit.setOnClickListener { dialogEditarAutorizacao(item, parentDialog) }
        row.addView(edit, LinearLayout.LayoutParams(0, dp(44), 1f))
        val remove = actionButton("🗑  REMOVER", COLOR_DANGER_BG, COLOR_TEXT)
        remove.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Remover registro?")
                .setMessage("Este registro sairá apenas do histórico local. As permissões e o cargo atual da conta permanecerão como estão.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Remover") { _, _ ->
                    if (repo.removerHistoricoCargo(item.dataHora, item.alvo, item.acao)) {
                        Toast.makeText(this, "Registro removido do histórico.", Toast.LENGTH_SHORT).show()
                        parentDialog.dismiss()
                        verHistoricoCargos()
                    }
                }.show()
        }
        val lp = LinearLayout.LayoutParams(0, dp(44), 1f)
        lp.marginStart = dp(8)
        row.addView(remove, lp)
        card.addView(row)
        return card
    }

    private fun dialogEditarAutorizacao(item: UsuarioLocalRepository.HistoricoAlteracaoCargo, parentDialog: Dialog) {
        val user = repo.listarUsuarios().firstOrNull { it.email.equals(item.alvo, ignoreCase = true) }
        if (user == null) {
            Toast.makeText(this, "A conta deste registro não existe mais.", Toast.LENGTH_LONG).show()
            return
        }
        dialogAlterarCargo(user) {
            parentDialog.dismiss()
            render()
            verHistoricoCargos()
        }
    }

    private fun buildCreateAccessCard() {
        val card = cardLayout()
        card.addView(sectionEyebrow("NOVO USUÁRIO"))
        addSpaceTo(card, 6)
        card.addView(textView("Criar novo acesso", 20f, true, COLOR_TEXT))
        addSpaceTo(card, 4)
        card.addView(textView("Cadastre funções de RH, Financeiro, Fiscal, Comercial, Marketing, Estoque, Supervisão, TI e outras equipes. Escolha também o setor. A senha inicial deverá ser alterada no primeiro login.", 12f, false, COLOR_MUTED))
        addSpaceTo(card, 17)

        val nameField = inputField("Nome completo", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        val emailField = inputField("E-mail de acesso", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val passwordField = inputField("Senha inicial (mínimo de 8 caracteres)", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        card.addView(nameField)
        addSpaceTo(card, 10)
        card.addView(emailField)
        addSpaceTo(card, 10)
        card.addView(passwordField)
        addSpaceTo(card, 12)
        card.addView(textView("TIPO DE CONTA  •  toque para selecionar", 10f, true, COLOR_MUTED))
        addSpaceTo(card, 6)

        val cargosCriaveis = RcarCargosSetores.equipe +
            RcarCargosSetores.Cargo(UsuarioLocalRepository.PAPEL_CLIENTE, "Cliente")
        val roleSpinner = styledSpinner(cargosCriaveis.map { it.nome })
        card.addView(roleSpinner, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
        addSpaceTo(card, 13)
        card.addView(textView("SETOR / DEPARTAMENTO  •  toque para selecionar", 10f, true, COLOR_MUTED))
        addSpaceTo(card, 6)
        val sectorSpinner = styledSpinner(RcarCargosSetores.setores)
        card.addView(sectorSpinner, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
        sectorSpinner.setSelection(RcarCargosSetores.setores.indexOf("Operações"))
        roleSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val sector = RcarCargosSetores.setorPadrao(cargosCriaveis[position].codigo)
                sectorSpinner.setSelection(RcarCargosSetores.setores.indexOf(sector).coerceAtLeast(0))
            }
        }
        addSpaceTo(card, 15)

        val createButton = actionButton("＋   CRIAR CONTA", COLOR_PRIMARY, COLOR_TEXT)
        createButton.setOnClickListener {
            val role = cargosCriaveis[roleSpinner.selectedItemPosition].codigo
            val sector = RcarCargosSetores.setores[sectorSpinner.selectedItemPosition]
            val created = repo.criarUsuarioPeloCeo(
                nameField.text.toString(),
                emailField.text.toString(),
                passwordField.text.toString(),
                role,
                sector
            )
            if (created) {
                Toast.makeText(this, "Conta criada. Senha provisória: troca obrigatória no primeiro acesso.", Toast.LENGTH_LONG).show()
                searchQuery = ""
                statusFilter = FILTER_ALL
                render()
            } else {
                Toast.makeText(
                    this,
                    "Confira nome, e-mail válido e único e senha com pelo menos 8 caracteres.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        card.addView(createButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)))
        root.addView(card)
        addSpace(22)
    }

    private fun buildAccountDirectory() {
        root.addView(textView("Diretório de contas", 21f, true, COLOR_TEXT))
        addSpace(4)
        root.addView(textView("Pesquise, controle o acesso e configure permissões individuais.", 12f, false, COLOR_MUTED))
        addSpace(14)

        searchField = inputField("Buscar nome, e-mail, cargo ou setor", InputType.TYPE_CLASS_TEXT)
        searchField.setText(searchQuery)
        root.addView(searchField)
        searchField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString().orEmpty()
                renderUserCards()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        addSpace(10)

        val filters = horizontalLayout()
        listOf(FILTER_ALL to "Todas", FILTER_ACTIVE to "Ativas", FILTER_BLOCKED to "Bloqueadas").forEachIndexed { index, pair ->
            val chip = filterChip(pair.first, pair.second)
            filterChips[pair.first] = chip
            filters.addView(chip, LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                if (index > 0) marginStart = dp(7)
            })
        }
        root.addView(filters)
        addSpace(13)

        accountCount = textView("CONTAS CADASTRADAS", 10f, true, COLOR_MUTED)
        root.addView(accountCount)
        addSpace(8)
        usersContainer = verticalLayout()
        root.addView(usersContainer)
        updateFilterChips()
        renderUserCards()
    }

    private fun filterChip(filter: String, title: String): TextView = TextView(this).apply {
        text = title
        textSize = 12f
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        isClickable = true
        isFocusable = true
        setOnClickListener {
            statusFilter = filter
            updateFilterChips()
            renderUserCards()
        }
    }

    private fun updateFilterChips() {
        filterChips.forEach { (filter, chip) ->
            val selected = filter == statusFilter
            chip.setTextColor(if (selected) Color.WHITE else COLOR_MUTED)
            chip.background = rounded(
                if (selected) COLOR_ORANGE_DARK else COLOR_SURFACE,
                12,
                if (selected) COLOR_ORANGE else COLOR_BORDER
            )
        }
    }

    private fun renderUserCards() {
        if (!::usersContainer.isInitialized) return
        usersContainer.removeAllViews()
        val query = searchQuery.trim().lowercase()
        val filteredUsers = repo.listarUsuarios().filter { user ->
            val matchesText = query.isBlank() || user.nome.lowercase().contains(query) ||
                user.email.lowercase().contains(query) || user.papel.lowercase().contains(query) ||
                RcarCargosSetores.nome(user.papel).lowercase().contains(query) ||
                repo.setor(user.email).lowercase().contains(query)
            val matchesStatus = when (statusFilter) {
                FILTER_ACTIVE -> user.ativo
                FILTER_BLOCKED -> !user.ativo
                else -> true
            }
            matchesText && matchesStatus
        }.sortedWith(compareBy<UsuarioLocalRepository.UsuarioAdmin> {
            when (it.papel) {
                UsuarioLocalRepository.PAPEL_DEV -> 0
                UsuarioLocalRepository.PAPEL_CEO -> 1
                else -> 2
            }
        }.thenBy { it.nome.lowercase() })

        accountCount.text = "CONTAS CADASTRADAS  •  ${filteredUsers.size}"
        if (filteredUsers.isEmpty()) {
            val emptyCard = cardLayout()
            emptyCard.gravity = Gravity.CENTER
            emptyCard.addView(textView("⌕", 30f, true, COLOR_ORANGE))
            emptyCard.addView(textView("Nenhuma conta encontrada", 15f, true, COLOR_TEXT))
            addSpaceTo(emptyCard, 4)
            emptyCard.addView(textView("Tente outro termo ou altere o filtro selecionado.", 12f, false, COLOR_MUTED))
            usersContainer.addView(emptyCard)
            return
        }

        filteredUsers.forEach { user ->
            usersContainer.addView(userCard(user))
            usersContainer.addView(spaceView(12))
        }
    }

    private fun userCard(user: UsuarioLocalRepository.UsuarioAdmin): LinearLayout {
        val card = cardLayout()
        val isCeo = user.papel == UsuarioLocalRepository.PAPEL_CEO
        val isDev = user.papel == UsuarioLocalRepository.PAPEL_DEV
        val isEmployee = user.papel in UsuarioLocalRepository.PAPEIS_EQUIPE

        val identityRow = horizontalLayout().apply { gravity = Gravity.CENTER_VERTICAL }
        val avatar = TextView(this).apply {
            val letter = user.nome.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
            text = letter
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(COLOR_ORANGE_LIGHT)
            background = rounded(COLOR_ORANGE_DARK, 16, COLOR_ORANGE_DARK)
        }
        identityRow.addView(avatar, LinearLayout.LayoutParams(dp(48), dp(48)))
        val identity = verticalLayout().apply { setPadding(dp(11), 0, dp(6), 0) }
        identity.addView(textView(user.nome, 15f, true, COLOR_TEXT))
        addSpaceTo(identity, 3)
        identity.addView(textView(user.email, 11f, false, COLOR_MUTED))
        identityRow.addView(identity, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        identityRow.addView(badge(if (user.ativo) "ATIVO" else "BLOQUEADO", if (user.ativo) COLOR_GREEN_BG else COLOR_RED_BG, if (user.ativo) COLOR_GREEN else COLOR_RED))
        card.addView(identityRow)
        addSpaceTo(card, 13)

        val tags = horizontalLayout().apply { gravity = Gravity.CENTER_VERTICAL }
        tags.addView(badge(roleLabel(user.papel), COLOR_SURFACE_ALT, COLOR_TEXT))
        if (isCeo || isDev) {
            tags.addView(spaceView(6, horizontal = true))
            tags.addView(badge(if (isDev) "DEV • TITULAR" else "CONTA CEO", COLOR_ORANGE_TINT, COLOR_ORANGE_LIGHT))
        } else if (repo.exigeTrocaSenha(user.email)) {
            tags.addView(spaceView(6, horizontal = true))
            tags.addView(badge("SENHA PROVISÓRIA", COLOR_ORANGE_TINT, COLOR_ORANGE_LIGHT))
        }
        card.addView(tags)
        addSpaceTo(card, 7)
        card.addView(textView("SETOR: ${repo.setor(user.email)}", 11f, false, COLOR_MUTED))
        addSpaceTo(card, 12)
        card.addView(separator())
        addSpaceTo(card, 12)

        if (isCeo || isDev) {
            val protectedRow = horizontalLayout().apply { gravity = Gravity.CENTER_VERTICAL }
            protectedRow.addView(textView("▣", 18f, true, COLOR_ORANGE))
            val protectedCopy = verticalLayout().apply { setPadding(dp(9), 0, 0, 0) }
            protectedCopy.addView(textView(if (isDev) "Analista de TI (DEV) • titular protegido" else "Conta CEO protegida", 12f, true, COLOR_TEXT))
            addSpaceTo(protectedCopy, 3)
            protectedCopy.addView(textView(if (isDev)
                "Rafael possui acesso total e exclusividade para autorizar a criação e alteração de CEOs."
                else "Somente Rafael DEV pode alterar este cargo. Bloqueio e exclusão permanecem indisponíveis.",
                11f, false, COLOR_MUTED))
            if (isCeo && repo.exigeTrocaSenha(user.email)) {
                addSpaceTo(protectedCopy, 4)
                protectedCopy.addView(textView("Senha provisória • troca obrigatória no primeiro login", 11f, true, COLOR_ORANGE_LIGHT))
            }
            protectedRow.addView(protectedCopy)
            card.addView(protectedRow)
            if (isCeo && souDev()) {
                addSpaceTo(card, 12)
                val changeRole = actionButton("✎  ALTERAR CARGO", COLOR_SURFACE_ALT, COLOR_TEXT)
                changeRole.setOnClickListener { dialogAlterarCargo(user) }
                card.addView(changeRole, LinearLayout.LayoutParams(-1, dp(45)))
                addSpaceTo(card, 8)
                val recoveryCeo = actionButton("🔑  GERAR TOKEN DO CEO", COLOR_SURFACE_ALT, COLOR_TEXT)
                recoveryCeo.setOnClickListener { confirmarGeracaoToken(user) }
                card.addView(recoveryCeo, LinearLayout.LayoutParams(-1, dp(45)))
            }
            return card
        }

        val actions = horizontalLayout()
        val toggleButton = actionButton(
            if (user.ativo) "Bloquear acesso" else "Reativar acesso",
            if (user.ativo) COLOR_SURFACE_ALT else COLOR_GREEN_BG,
            if (user.ativo) COLOR_TEXT else COLOR_GREEN
        )
        toggleButton.setOnClickListener {
            if (user.ativo) SessaoLocalStore.encerrar(this, user.email)
            repo.definirAtivo(user.email, !user.ativo)
            Toast.makeText(this, if (user.ativo) "Acesso bloqueado." else "Acesso reativado.", Toast.LENGTH_SHORT).show()
            renderUserCards()
            updateOverviewStats()
        }
        val deleteButton = actionButton("Excluir", COLOR_RED_BG, COLOR_RED)
        deleteButton.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Excluir conta?")
                .setMessage("A conta ${user.email} e suas permissões locais serão removidas deste dispositivo. Essa ação não pode ser desfeita.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir") { _, _ ->
                    repo.excluirUsuario(user.email)
                    Toast.makeText(this, "Conta removida.", Toast.LENGTH_SHORT).show()
                    render()
                }
                .show()
        }
        actions.addView(toggleButton, LinearLayout.LayoutParams(0, dp(43), 1f))
        actions.addView(spaceView(8, horizontal = true))
        actions.addView(deleteButton, LinearLayout.LayoutParams(dp(92), dp(43)))
        card.addView(actions)
        addSpaceTo(card, 10)
        val recovery = actionButton("🔑  Gerar token de recuperação • CEO", COLOR_SURFACE_ALT, COLOR_TEXT)
        recovery.setOnClickListener { confirmarGeracaoToken(user) }
        card.addView(recovery, LinearLayout.LayoutParams(-1, dp(44)))
        if (souDev()) {
            addSpaceTo(card, 9)
            val changeRole = actionButton("✎  ALTERAR CARGO", COLOR_SURFACE_ALT, COLOR_TEXT)
            changeRole.setOnClickListener { dialogAlterarCargo(user) }
            card.addView(changeRole, LinearLayout.LayoutParams(-1, dp(44)))
        }

        if (isEmployee) {
            addSpaceTo(card, 17)
            card.addView(textView("Permissões operacionais", 14f, true, COLOR_TEXT))
            addSpaceTo(card, 3)
            card.addView(textView("As alterações abaixo são salvas imediatamente.", 11f, false, COLOR_MUTED))
            addSpaceTo(card, 10)

            val permissionItems = listOf(
                PermissionItem("cadastrar_produtos", "Cadastrar produtos", "Criar e editar os próprios produtos"),
                PermissionItem("gerenciar_estoque", "Alterar estoque", "Consultar e ajustar quantidades"),
                PermissionItem("conferir_recebimento", "Conferir recebimentos", "Enviar contagem e NF-e para aprovação do CEO"),
                PermissionItem("lancar_notas", "Lançar notas fiscais", "Gerente registra XML e avisa CEO; estoque continua pendente"),
                PermissionItem("ver_vendas", "Consultar vendas", "Acessar o painel de vendas"),
                PermissionItem("gerenciar_pedidos", "Gerenciar pedidos", "Editar notas e atualizar status dos pedidos"),
                PermissionItem("pausar_anuncios", "Solicitar pausa de anúncio", "Pedir ao CEO para retirar um anúncio da loja"),
                PermissionItem("registrar_vendas", "Registrar venda", "Vender produto, baixar estoque e registrar faturamento"),
                PermissionItem("solicitar_reposicao_estoque", "Solicitar reposição", "Enviar pedidos de compra ao CEO"),
                PermissionItem("acessar_rh", "Acessar RH", "Gerenciar solicitações de pessoas"),
                PermissionItem("acessar_financeiro", "Acessar Financeiro", "Contas a pagar e receber, lançamentos"),
                PermissionItem("delegar_funcoes_rh", "Delegar funções • RH", "CEO/DEV autoriza RH a liberar apenas funções operacionais limitadas"),
                PermissionItem("editar_design_loja", "Design da loja • DEV", "Permissão especial: somente Rafael DEV pode liberar e revogar")
            )
            val grid = verticalLayout()
            permissionItems.chunked(2).forEach { rowItems ->
                val row = horizontalLayout()
                rowItems.forEachIndexed { index, item ->
                    val tile = permissionTile(user.email, item)
                    row.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                        if (index > 0) marginStart = dp(8)
                    })
                }
                if (rowItems.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, dp(1), 1f))
                grid.addView(row)
                addSpaceTo(grid, 8)
            }
            card.addView(grid)
        } else {
            addSpaceTo(card, 10)
            card.addView(textView("Conta de cliente: não possui permissões administrativas.", 11f, false, COLOR_MUTED))
        }
        return card
    }

    private fun confirmarGeracaoToken(user: UsuarioLocalRepository.UsuarioAdmin) {
        AlertDialog.Builder(this)
            .setTitle("Gerar token para ${user.nome}?")
            .setMessage("O código será mostrado uma única vez e expira em 15 minutos. Só pode ser usado neste dispositivo enquanto o sistema estiver offline. Não compartilhe por canais públicos.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Gerar token") { _, _ ->
                val currentCeo = SessaoRcar.atual(this)?.email.orEmpty()
                val token = repo.emitirTokenRecuperacao(currentCeo, user.email)
                if (token == null) {
                    Toast.makeText(this, "Somente um CEO autenticado pode emitir token para outra conta.", Toast.LENGTH_LONG).show()
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("Token gerado • ${user.nome}")
                        .setMessage("Conta: ${user.email}\n\n$token\n\nVálido por 15 minutos, uso único. A pessoa deve abrir 'Esqueci minha senha' no mesmo aparelho e informar este token. Outro token invalida o anterior.")
                        .setNegativeButton("Fechar", null)
                        .setPositiveButton("Copiar código") { _, _ ->
                            val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Token temporário RCarPremium", token))
                            Toast.makeText(this, "Token copiado. Evite compartilhar a área de transferência.", Toast.LENGTH_LONG).show()
                        }.show()
                }
            }.show()
    }

    private data class PermissionItem(val key: String, val title: String, val description: String)

    private fun permissionTile(email: String, item: PermissionItem): LinearLayout {
        val tile = verticalLayout().apply {
            setPadding(dp(9), dp(9), dp(9), dp(9))
            background = rounded(COLOR_SURFACE_ALT, 12, COLOR_BORDER)
        }
        val acessoPeloCargo = when (item.key) {
            "delegar_funcoes_rh" -> repo.papel(email) != UsuarioLocalRepository.PAPEL_RH
            "acessar_rh" -> repo.papel(email) == UsuarioLocalRepository.PAPEL_RH
            "acessar_financeiro" -> repo.papel(email) in setOf(
                UsuarioLocalRepository.PAPEL_FINANCEIRO,
                UsuarioLocalRepository.PAPEL_FISCAL,
                UsuarioLocalRepository.PAPEL_CONTABILIDADE
            )
            else -> false
        }
        val check = CheckBox(this).apply {
            text = item.title
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(COLOR_TEXT)
            buttonTintList = ColorStateList.valueOf(COLOR_ORANGE)
            isChecked = if (item.key == "delegar_funcoes_rh" && acessoPeloCargo) false else acessoPeloCargo || repo.temPermissao(email, item.key)
            isEnabled = !acessoPeloCargo && (item.key != "editar_design_loja" || souDev())
        }
        var atualizandoVisual = false
        check.setOnCheckedChangeListener { _, checked ->
            if (!check.isEnabled || atualizandoVisual) return@setOnCheckedChangeListener
            val result = runCatching { repo.definirPermissao(email, item.key, checked) }
            Toast.makeText(this,
                if (result.isSuccess) { if (checked) "Permissão concedida." else "Permissão removida." }
                else result.exceptionOrNull()?.message ?: "Alteração não autorizada.",
                Toast.LENGTH_LONG).show()
            if (result.isFailure) {
                atualizandoVisual = true
                check.isChecked = repo.temPermissao(email, item.key)
                atualizandoVisual = false
            }
        }
        tile.addView(check)
        addSpaceTo(tile, 3)
        tile.addView(textView(item.description + when {
            item.key == "delegar_funcoes_rh" && acessoPeloCargo -> " • Apenas para contas RH"
            acessoPeloCargo -> " • Concedido pelo cargo"
            else -> ""
        }, 10f, false, COLOR_MUTED))
        return tile
    }

    private fun updateOverviewStats() {
        // Atualizar contagens sem recriar o formulário em edição.
        // Os cartões estatísticos são os primeiros cartões logo após o cabeçalho.
        val users = repo.listarUsuarios()
        if (!::statsRow.isInitialized) return
        val cards = (0 until statsRow.childCount).mapNotNull { statsRow.getChildAt(it) as? LinearLayout }
        if (cards.size >= 3) {
            updateStatCard(cards[0], users.size.toString())
            updateStatCard(cards[1], users.count { it.ativo }.toString())
            updateStatCard(cards[2], users.count { !it.ativo }.toString())
        }
    }

    private fun updateStatCard(card: LinearLayout, value: String) {
        val valueView = card.getChildAt(2) as? TextView ?: return
        valueView.text = value
    }

    private fun inputField(hintText: String, type: Int): EditText = EditText(this).apply {
        hint = hintText
        inputType = type
        setSingleLine(true)
        textSize = 14f
        setTextColor(COLOR_TEXT)
        setHintTextColor(COLOR_MUTED)
        setPadding(dp(14), dp(5), dp(14), dp(5))
        background = rounded(COLOR_SURFACE_ALT, 12, COLOR_BORDER)
        minHeight = dp(52)
    }

    private fun cardLayout(): LinearLayout = verticalLayout().apply {
        setPadding(dp(15), dp(16), dp(15), dp(16))
        background = rounded(COLOR_SURFACE, 18, COLOR_BORDER)
    }

    private fun sectionEyebrow(value: String) = textView(value, 10f, true, COLOR_ORANGE)

    private fun textView(value: String, size: Float, bold: Boolean, color: Int): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        includeFontPadding = true
    }

    private fun badge(value: String, backgroundColor: Int, textColor: Int): TextView = TextView(this).apply {
        text = value
        textSize = 9f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        gravity = Gravity.CENTER
        setPadding(dp(9), dp(6), dp(9), dp(6))
        background = rounded(backgroundColor, 30, backgroundColor)
    }

    private fun actionButton(title: String, backgroundColor: Int, textColor: Int): Button = Button(this).apply {
        text = title
        textSize = 11f
        isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textColor)
        background = rounded(backgroundColor, 13,
            when (backgroundColor) {
                COLOR_PRIMARY, COLOR_PRIMARY_ALT -> COLOR_PRIMARY_STROKE
                COLOR_DANGER_BG -> COLOR_DANGER_STROKE
                else -> COLOR_BORDER
            }
        )
        stateListAnimator = null
        elevation = 0f
        setPadding(dp(6), 0, dp(6), 0)
        minHeight = dp(42)
        minimumHeight = dp(42)
    }

    private fun addActionButton(title: String, backgroundColor: Int, textColor: Int, action: () -> Unit) {
        val button = actionButton(title, backgroundColor, textColor)
        button.setOnClickListener { action() }
        root.addView(button, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
    }

    private fun verticalLayout() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun horizontalLayout() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

    private fun rounded(color: Int, radiusDp: Int, strokeColor: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        setStroke(dp(1), strokeColor)
    }

    private fun separator(): View = View(this).apply {
        setBackgroundColor(COLOR_BORDER)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
    }

    private fun addSpace(heightDp: Int) = root.addView(spaceView(heightDp))

    private fun addSpaceTo(parent: LinearLayout, heightDp: Int) {
        parent.addView(spaceView(heightDp))
    }

    private fun spaceView(sizeDp: Int, horizontal: Boolean = false): View = View(this).apply {
        layoutParams = if (horizontal) {
            LinearLayout.LayoutParams(dp(sizeDp), dp(1))
        } else {
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(sizeDp))
        }
    }

    private fun weightedParams() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun roleLabel(role: String): String = RcarCargosSetores.nome(role).uppercase(java.util.Locale("pt", "BR"))

    companion object {
        private const val FILTER_ALL = "TODAS"
        private const val FILTER_ACTIVE = "ATIVAS"
        private const val FILTER_BLOCKED = "BLOQUEADAS"

        private val COLOR_BACKGROUND = Color.rgb(10, 11, 13)
        private val COLOR_SURFACE = Color.rgb(24, 25, 28)
        private val COLOR_SURFACE_ALT = Color.rgb(34, 35, 39)
        private val COLOR_BORDER = Color.rgb(52, 53, 58)
        private val COLOR_TEXT = Color.rgb(247, 247, 249)
        private val COLOR_MUTED = Color.rgb(166, 168, 174)
        private val COLOR_ORANGE = Color.rgb(232, 133, 47)
        private val COLOR_ORANGE_DARK = Color.rgb(96, 55, 26)
        private val COLOR_ORANGE_TINT = Color.rgb(41, 31, 23)
        private val COLOR_ORANGE_LIGHT = Color.rgb(244, 191, 132)
        private val COLOR_PRIMARY = Color.rgb(186, 103, 37)
        private val COLOR_PRIMARY_ALT = Color.rgb(124, 74, 34)
        private val COLOR_PRIMARY_STROKE = Color.rgb(212, 141, 72)
        private val COLOR_GREEN = Color.rgb(107, 226, 155)
        private val COLOR_GREEN_BG = Color.rgb(22, 55, 39)
        private val COLOR_RED = Color.rgb(255, 115, 115)
        private val COLOR_RED_BG = Color.rgb(65, 28, 31)
        private val COLOR_DANGER_BG = Color.rgb(67, 35, 32)
        private val COLOR_DANGER_STROKE = Color.rgb(138, 79, 70)
    }
}
