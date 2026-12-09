package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** O RH importa, revisa, publica e revoga; o funcionário vê apenas documentos liberados em sua conta. */
class MainActivityRhHolerites : RcarBaseActivity() {
    private val u = RcarAdminUi
    private lateinit var content: LinearLayout
    private var targetEmail: String? = null
    private var competencia = SimpleDateFormat("yyyy-MM", Locale.ROOT).format(Date())
    private val navy = Color.rgb(14, 36, 64)
    private val sky = Color.rgb(72, 150, 238)
    private val pale = Color.rgb(228, 241, 255)
    private val pick = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val email = targetEmail ?: return@registerForActivityResult
            AlertDialog.Builder(this).setTitle("Importar holerite")
                .setMessage("Importar PDF referente a $competencia para $email? Ele ficará em RASCUNHO até o RH liberar.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Importar") { _, _ ->
                    val result = runCatching { RcarHoleriteStore.importarRascunho(this, email, competencia, uri) }
                    Toast.makeText(this, result.exceptionOrNull()?.message ?: if (result.getOrDefault(false)) "Rascunho criado. Revise e libere abaixo." else "Não foi possível importar.", Toast.LENGTH_LONG).show()
                    render()
                }.show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (SessaoRcar.atual(this) == null || !RcarRhFinanceiroStore.permitePonto(this)) { finish(); return }
        targetEmail = intent.getStringExtra("colaborador")
        content = u.col(this)
        setContentView(u.scrollRoot(this, content))
        render()
    }
    override fun onResume() { super.onResume(); if (::content.isInitialized) {
        if (SessaoRcar.atual(this) == null || !RcarRhFinanceiroStore.permitePonto(this)) finish() else render()
    } }
    private fun render() {
        val current = SessaoRcar.atual(this)?.email ?: return
        val admin = RcarHoleriteStore.podeGerenciar(this)
        val repo = UsuarioLocalRepository(this)
        val equipe = repo.listarUsuarios().filter { it.papel in UsuarioLocalRepository.PAPEIS_EQUIPE }
        if (!admin) targetEmail = current
        val owner = if (admin) (targetEmail ?: equipe.firstOrNull()?.email ?: current) else current
        targetEmail = owner
        content.removeAllViews()
        content.setPadding(u.dp(this, 16), u.dp(this, 18), u.dp(this, 16), u.dp(this, 42))
        content.addView(btn("←  Voltar", false) { finish() })
        val hero = u.card(this).apply {
            background = u.shape(this@MainActivityRhHolerites, navy, sky, 20)
            addView(u.text(this@MainActivityRhHolerites, "RECURSOS HUMANOS", 11f, pale, true))
            addView(u.text(this@MainActivityRhHolerites, "Holerites", 28f, Color.WHITE, true), u.lp(this@MainActivityRhHolerites, 8))
            addView(u.text(this@MainActivityRhHolerites, if (admin) "Importe, revise e libere documentos da equipe." else "Consulte os holerites disponibilizados pelo RH.", 13f, pale), u.lp(this@MainActivityRhHolerites, 4))
        }
        content.addView(hero, u.lp(this, 16))
        if (admin && equipe.isNotEmpty()) {
            content.addView(u.text(this, "COLABORADOR", 12f, sky, true), u.lp(this, 16))
            val spinner = u.spinner(this, equipe.map { "${it.nome} • ${it.email}" })
            spinner.setSelection(equipe.indexOfFirst { it.email == owner }.coerceAtLeast(0))
            spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    if (targetEmail != equipe[position].email) { targetEmail = equipe[position].email; render() }
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            }
            content.addView(spinner, u.lp(this, 8))
            val input = u.field(this, "Competência AAAA-MM").apply { setText(competencia) }
            content.addView(input, u.lp(this, 10))
            content.addView(btn("Importar PDF • Rascunho", true) {
                val text = input.text.toString().trim()
                if (!Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(text)) {
                    input.error = "Informe AAAA-MM"; return@btn
                }
                competencia = text
                pick.launch(arrayOf("application/pdf"))
            }, u.lp(this, 10))
        }
        content.addView(u.text(this, if (admin) "DOCUMENTOS DO COLABORADOR" else "MEUS HOLERITES", 14f, sky, true), u.lp(this, 22))
        val docs = RcarHoleriteStore.listar(this, owner)
        if (docs.isEmpty()) content.addView(u.text(this, "Nenhum holerite liberado para esta conta.", 13f, pale), u.lp(this, 9))
        docs.forEach { item ->
            val card = u.card(this).apply {
                background = u.shape(this@MainActivityRhHolerites, navy, Color.rgb(47, 100, 158), 17)
                addView(u.text(this@MainActivityRhHolerites, "Competência ${item.competencia}", 17f, Color.WHITE, true))
                addView(u.text(this@MainActivityRhHolerites, if (item.liberado) "LIBERADO" else "RASCUNHO • não visível ao funcionário", 11f, if (item.liberado) Color.rgb(153, 241, 191) else Color.rgb(254, 217, 135), true), u.lp(this@MainActivityRhHolerites, 5))
                addView(u.text(this@MainActivityRhHolerites, "Publicado/atualizado por: ${item.responsavel}", 11f, pale), u.lp(this@MainActivityRhHolerites, 5))
                addView(btn("Visualizar PDF", false) {
                    val link = RcarHoleriteStore.uriAcesso(this@MainActivityRhHolerites, item.id)
                    if (link == null) { Toast.makeText(this@MainActivityRhHolerites, "Documento indisponível ou acesso não permitido.", Toast.LENGTH_LONG).show(); return@btn }
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(link, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { startActivity(Intent.createChooser(intent, "Abrir holerite")) }
                        .onFailure { Toast.makeText(this@MainActivityRhHolerites, "Nenhum visualizador PDF disponível.", Toast.LENGTH_LONG).show() }
                }, u.lp(this@MainActivityRhHolerites, 10))
                if (admin) addView(btn(if (item.liberado) "Revogar acesso" else "Liberar para funcionário", !item.liberado) {
                    AlertDialog.Builder(this@MainActivityRhHolerites)
                        .setTitle(if (item.liberado) "Revogar holerite?" else "Liberar holerite?")
                        .setMessage("Competência ${item.competencia}. Esta ação será registrada no histórico local. Não realiza nenhum pagamento.")
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Confirmar") { _, _ ->
                            val ok = RcarHoleriteStore.mudarPublicacao(this@MainActivityRhHolerites, item.id, !item.liberado)
                            Toast.makeText(this@MainActivityRhHolerites, if (ok) "Status atualizado." else "Falha ao atualizar.", Toast.LENGTH_SHORT).show()
                            render()
                        }.show()
                }, u.lp(this@MainActivityRhHolerites, 8))
            }
            content.addView(card, u.lp(this, 12))
        }
        content.addView(u.text(this, "Documentos disponíveis apenas neste dispositivo. Para consulta em celulares diferentes, será necessária sincronização com servidor seguro.", 11f, pale), u.lp(this, 18))
    }
    private fun btn(title: String, filled: Boolean, onClick: () -> Unit) = android.widget.Button(this).apply {
        text = title; isAllCaps = false; textSize = 13f
        setTextColor(Color.WHITE); typeface = android.graphics.Typeface.DEFAULT_BOLD
        background = u.shape(this@MainActivityRhHolerites, if (filled) sky else navy, sky, 15)
        stateListAnimator = null; setOnClickListener { onClick() }
    }
}
