package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Recursos humanos: equipe, solicitações e ponto com relatório. */
class MainActivityRh : RcarBaseActivity() {
    private val u = RcarAdminUi
    private lateinit var content: LinearLayout
    private var filtro = "TODAS"
    private val blue = Color.parseColor("#2F80ED")
    private val blueDark = Color.parseColor("#10243B")
    private val blueSoft = Color.parseColor("#DDECFF")
    private val blueSurface = Color.parseColor("#14273F")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = u.bg
        window.navigationBarColor = Color.BLACK
        if (!autorizado()) { finish(); return }
        content = u.col(this).apply {
            setPadding(u.dp(this@MainActivityRh, 16), u.dp(this@MainActivityRh, 18), u.dp(this@MainActivityRh, 16), u.dp(this@MainActivityRh, 28))
        }
        setContentView(u.page(this, content, "RH"))
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) {
            if (!autorizado()) finish() else render()
        }
    }

    private fun autorizado(): Boolean {
        if (RcarRhFinanceiroStore.permiteRh(this)) return true
        Toast.makeText(this, "Área de RH: acesso não autorizado.", Toast.LENGTH_LONG).show()
        return false
    }

    private fun render() {
        val repo = UsuarioLocalRepository(this)
        val pessoas = repo.listarUsuarios().filter { it.papel in UsuarioLocalRepository.PAPEIS_EQUIPE }
        val ativos = pessoas.count { it.ativo }
        val setores = pessoas.map { repo.setor(it.email) }.filter { it.isNotBlank() }.distinct().size
        val solicitacoes = RcarRhFinanceiroStore.rh(this)
        val pendentes = solicitacoes.count { it.situacao == RcarRhFinanceiroStore.PENDENTE }
        val totalExtrasEquipe = pessoas.sumOf { RcarRhFinanceiroStore.resumoPonto(this, it.email)["extras"] ?: 0 }

        content.removeAllViews()
        content.addView(localButton("←  Voltar ao painel", false) { finish() }, u.lp(this))

        val hero = u.card(this).apply {
            background = u.shape(this@MainActivityRh, blueDark, blue, 22)
            addView(u.text(this@MainActivityRh, "PAINEL RH", 12f, blueSoft, true))
            addView(u.text(this@MainActivityRh, "Recursos Humanos", 30f, Color.WHITE, true), u.lp(this@MainActivityRh, 6))
            addView(u.text(this@MainActivityRh, "Pessoas, solicitações, ponto com localização e relatório operacional.", 13f, blueSoft), u.lp(this@MainActivityRh, 6))
        }
        content.addView(hero, u.lp(this, 16))

        val row1 = u.row(this)
        row1.addView(metricCard("Ativos", "$ativos", "colaboradores"), LinearLayout.LayoutParams(0, -2, 1f))
        row1.addView(metricCard("Pendências", "$pendentes", "solicitações"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = u.dp(this@MainActivityRh, 10) })
        content.addView(row1, u.lp(this, 12))
        val row2 = u.row(this)
        row2.addView(metricCard("Setores", "$setores", "mapeados"), LinearLayout.LayoutParams(0, -2, 1f))
        row2.addView(metricCard("Horas extras", formatMinutes(totalExtrasEquipe), "da equipe"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = u.dp(this@MainActivityRh, 10) })
        content.addView(row2, u.lp(this, 10))

        val actions = u.row(this)
        actions.addView(localButton("+  Solicitação", true) { novoPedido() }, LinearLayout.LayoutParams(0, u.dp(this, 48), 1f))
        actions.addView(localButton("⏱  Sistema de ponto", false) {
            startActivity(Intent(this, MainActivityRhPonto::class.java))
        }, LinearLayout.LayoutParams(0, u.dp(this, 48), 1f).apply { leftMargin = u.dp(this@MainActivityRh, 8) })
        content.addView(actions, u.lp(this, 14))
        content.addView(localButton("Holerites • importar e liberar PDF", false) {
            startActivity(Intent(this, MainActivityRhHolerites::class.java))
        }, u.lp(this, 8))
        if (repo.podeDelegarFuncoesRh()) {
            content.addView(localButton("Funções de funcionários • delegações RH", false) {
                startActivity(Intent(this, MainActivityRhDelegacoes::class.java))
            }, u.lp(this, 8))
        }

        content.addView(u.text(this, "SOLICITAÇÕES DE RH", 14f, blue, true), u.lp(this, 20))
        val filtros = u.row(this)
        listOf("TODAS", "PENDENTE", "APROVADA", "RECUSADA").forEachIndexed { index, status ->
            val label = when (status) {
                "TODAS" -> "Todas"
                "PENDENTE" -> "Pendentes"
                "APROVADA" -> "Aprovadas"
                else -> "Recusadas"
            }
            val button = localButton(label, filtro == status) { filtro = status; render() }
            button.textSize = 10.5f
            filtros.addView(button, LinearLayout.LayoutParams(0, u.dp(this, 42), 1f).apply { if (index > 0) leftMargin = u.dp(this@MainActivityRh, 5) })
        }
        content.addView(filtros, u.lp(this, 8))

        val filtered = solicitacoes.filter { filtro == "TODAS" || it.situacao == filtro }
        if (filtered.isEmpty()) content.addView(u.text(this, "Nenhuma solicitação nesta seleção.", 13f, u.muted), u.lp(this, 14))
        filtered.forEach { s ->
            val card = u.card(this).apply {
                background = u.shape(this@MainActivityRh, blueSurface, Color.parseColor("#315D95"), 18)
                val personName = repo.nomeDoUsuario(s.colaborador) ?: s.colaborador
                addView(u.text(this@MainActivityRh, personName, 16f, Color.WHITE, true))
                addView(u.text(this@MainActivityRh, "${s.tipo}  •  ${s.inicio} a ${s.fim}", 12f, blueSoft), u.lp(this@MainActivityRh, 5))
                addView(u.text(this@MainActivityRh, s.situacao, 11f, when (s.situacao) {
                    RcarRhFinanceiroStore.APROVADA -> Color.parseColor("#85F2C9")
                    RcarRhFinanceiroStore.RECUSADA -> Color.parseColor("#FFB0B0")
                    else -> Color.parseColor("#FFD479")
                }, true), u.lp(this@MainActivityRh, 7))
                if (s.observacao.isNotBlank()) addView(u.text(this@MainActivityRh, s.observacao, 12f, Color.WHITE), u.lp(this@MainActivityRh, 6))
                addView(u.text(this@MainActivityRh, "Criado por ${s.criadoPor}", 10f, blueSoft), u.lp(this@MainActivityRh, 5))
                if (s.situacao == RcarRhFinanceiroStore.PENDENTE) {
                    val row = u.row(this@MainActivityRh)
                    row.addView(localButton("Aprovar", true) { decidir(s.id, true) }, LinearLayout.LayoutParams(0, u.dp(this@MainActivityRh, 44), 1f))
                    row.addView(localButton("Recusar", false) { decidir(s.id, false) }, LinearLayout.LayoutParams(0, u.dp(this@MainActivityRh, 44), 1f).apply { leftMargin = u.dp(this@MainActivityRh, 8) })
                    addView(row, u.lp(this@MainActivityRh, 12))
                }
            }
            content.addView(card, u.lp(this, 10))
        }

        content.addView(u.text(this, "COLABORADORES E RELATÓRIOS", 14f, blue, true), u.lp(this, 22))
        pessoas.forEach { person ->
            val resumoPessoa = RcarRhFinanceiroStore.resumoPonto(this, person.email)
            val card = u.card(this).apply {
                background = u.shape(this@MainActivityRh, Color.parseColor("#0E1A2A"), Color.parseColor("#294D78"), 18)
                addView(u.text(this@MainActivityRh, person.nome, 15f, Color.WHITE, true))
                addView(u.text(this@MainActivityRh, "${person.papel.replace('_', ' ')}  •  ${repo.setor(person.email)}", 12f, blueSoft), u.lp(this@MainActivityRh, 5))
                addView(u.text(this@MainActivityRh, "${if (person.ativo) "Ativo" else "Bloqueado"}  •  ${person.email}", 11f, u.muted), u.lp(this@MainActivityRh, 4))
                addView(u.text(this@MainActivityRh, "Ponto: ${resumoPessoa["dias"] ?: 0} dias  •  Extras: ${formatMinutes(resumoPessoa["extras"] ?: 0)}  •  DSR: ${resumoPessoa["dsr"] ?: 0}", 11f, Color.WHITE), u.lp(this@MainActivityRh, 7))
                addView(localButton("Ver espelho e mapa", false) {
                    startActivity(Intent(this@MainActivityRh, MainActivityRhPonto::class.java).putExtra("colaborador", person.email))
                }, u.lp(this@MainActivityRh, 10))
            }
            content.addView(card, u.lp(this, 10))
        }

        content.addView(u.text(this, "Relatórios de ponto são demonstrativos e baseados nos registros locais deste dispositivo. Para uso real em folha e banco de horas, é necessário backend com auditoria centralizada.", 11f, blueSoft), u.lp(this, 18))
    }

    private fun decidir(id: String, aprovado: Boolean) {
        val label = if (aprovado) "aprovar" else "recusar"
        AlertDialog.Builder(this)
            .setTitle("Confirmar decisão")
            .setMessage("Deseja $label esta solicitação? O histórico de responsável e data será preservado.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar") { _, _ ->
                val done = runCatching {
                    RcarRhFinanceiroStore.decidirRh(this, id, if (aprovado) RcarRhFinanceiroStore.APROVADA else RcarRhFinanceiroStore.RECUSADA)
                }.getOrDefault(false)
                Toast.makeText(this, if (done) "Situação atualizada." else "Não foi possível atualizar.", Toast.LENGTH_SHORT).show()
                render()
            }.show()
    }

    private fun novoPedido() {
        val repo = UsuarioLocalRepository(this)
        val pessoas = repo.listarUsuarios().filter { it.papel in UsuarioLocalRepository.PAPEIS_EQUIPE }
        if (pessoas.isEmpty()) {
            Toast.makeText(this, "Cadastre primeiro um colaborador.", Toast.LENGTH_LONG).show()
            return
        }
        val types = listOf("Férias", "Folga", "Afastamento", "Banco de horas")
        val form = u.col(this).apply {
            setPadding(u.dp(this@MainActivityRh, 14), u.dp(this@MainActivityRh, 12), u.dp(this@MainActivityRh, 14), u.dp(this@MainActivityRh, 10))
        }
        form.addView(u.text(this, "Colaborador", 12f, blue, true))
        val pessoaSpinner = u.spinner(this, pessoas.map { it.nome })
        form.addView(pessoaSpinner, u.lp(this, 7))
        form.addView(u.text(this, "Tipo de solicitação", 12f, blue, true), u.lp(this, 12))
        val typeSpinner = u.spinner(this, types)
        form.addView(typeSpinner, u.lp(this, 5))
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        val begin = u.field(this, "Início: AAAA-MM-DD").apply { setText(today) }
        val end = u.field(this, "Fim: AAAA-MM-DD").apply { setText(today) }
        val note = u.field(this, "Motivo / observação (opcional)")
        form.addView(begin, u.lp(this, 12))
        form.addView(end, u.lp(this, 9))
        form.addView(note, u.lp(this, 9))
        val dialog = AlertDialog.Builder(this)
            .setTitle("Nova solicitação de RH")
            .setView(form)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val result = runCatching {
                    RcarRhFinanceiroStore.solicitarRh(
                        this,
                        pessoas[pessoaSpinner.selectedItemPosition].email,
                        types[typeSpinner.selectedItemPosition],
                        begin.text.toString().trim(),
                        end.text.toString().trim(),
                        note.text.toString().trim()
                    )
                }
                val error = result.exceptionOrNull()
                if (error != null) Toast.makeText(this, error.message ?: "Dados inválidos.", Toast.LENGTH_LONG).show()
                else if (result.getOrDefault(false)) {
                    dialog.dismiss()
                    Toast.makeText(this, "Solicitação registrada.", Toast.LENGTH_SHORT).show()
                    render()
                } else Toast.makeText(this, "Não foi possível salvar a solicitação.", Toast.LENGTH_SHORT).show()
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
            setTextColor(if (filled) Color.WHITE else blueSoft)
            background = u.shape(this@MainActivityRh, if (filled) blue else blueSurface, if (filled) blue else Color.parseColor("#315D95"), 15)
            stateListAnimator = null
            setOnClickListener { action() }
        }

    private fun metricCard(title: String, value: String, subtitle: String): LinearLayout = u.card(this).apply {
        background = u.shape(this@MainActivityRh, blueSurface, Color.parseColor("#315D95"), 18)
        addView(u.text(this@MainActivityRh, title.uppercase(Locale.ROOT), 10f, blueSoft, true))
        addView(u.text(this@MainActivityRh, value, 20f, Color.WHITE, true), u.lp(this@MainActivityRh, 7))
        addView(u.text(this@MainActivityRh, subtitle, 11f, blueSoft), u.lp(this@MainActivityRh, 3))
    }

    private fun formatMinutes(total: Int): String {
        val h = total / 60
        val m = total % 60
        return String.format(Locale.getDefault(), "%02dh %02dmin", h, m)
    }
}
