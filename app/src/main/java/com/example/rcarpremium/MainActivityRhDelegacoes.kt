package com.example.rcarpremium

import android.graphics.Color
import android.os.Bundle
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** RH delegado por CEO/DEV só concede tarefas operacionais predeterminadas. */
class MainActivityRhDelegacoes : RcarBaseActivity() {
    private val u = RcarAdminUi
    private lateinit var content: LinearLayout
    private val blue = Color.rgb(56, 142, 231)
    private val soft = Color.rgb(222, 238, 255)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!UsuarioLocalRepository(this).podeDelegarFuncoesRh()) { finish(); return }
        content = u.col(this)
        setContentView(u.scrollRoot(this, content))
        render()
    }
    override fun onResume() { super.onResume(); if (::content.isInitialized) {
        if (!UsuarioLocalRepository(this).podeDelegarFuncoesRh()) finish() else render()
    } }
    private fun render() {
        val repo = UsuarioLocalRepository(this)
        content.removeAllViews()
        content.setPadding(u.dp(this, 16), u.dp(this, 18), u.dp(this, 16), u.dp(this, 45))
        content.addView(android.widget.Button(this).apply {
            text = "←  Voltar ao RH"; isAllCaps = false; setTextColor(Color.WHITE)
            background = u.shape(this@MainActivityRhDelegacoes, Color.rgb(18, 43, 70), blue)
            setOnClickListener { finish() }
        })
        val hero = u.card(this).apply {
            background = u.shape(this@MainActivityRhDelegacoes, Color.rgb(17, 41, 71), blue, 20)
            addView(u.text(this@MainActivityRhDelegacoes, "DELEGAÇÃO CONTROLADA", 11f, blue, true))
            addView(u.text(this@MainActivityRhDelegacoes, "Funções da equipe", 27f, Color.WHITE, true), u.lp(this@MainActivityRhDelegacoes, 7))
            addView(u.text(this@MainActivityRhDelegacoes, "Somente CEO/DEV pode autorizar o RH a usar este módulo. O RH não altera cargos, CEOs, Financeiro nem permissões estratégicas.", 12f, soft), u.lp(this@MainActivityRhDelegacoes, 7))
        }
        content.addView(hero, u.lp(this, 16))
        val employees = repo.listarUsuarios().filter { it.ativo && it.papel in UsuarioLocalRepository.PAPEIS_EQUIPE && it.papel != UsuarioLocalRepository.PAPEL_RH }
        content.addView(u.text(this, "COLABORADORES • PERMISSÕES DELEGÁVEIS", 14f, blue, true), u.lp(this, 16))
        employees.forEach { person ->
            val card = u.card(this).apply {
                background = u.shape(this@MainActivityRhDelegacoes, Color.rgb(16, 31, 51), Color.rgb(42, 77, 112), 17)
                addView(u.text(this@MainActivityRhDelegacoes, person.nome, 16f, Color.WHITE, true))
                addView(u.text(this@MainActivityRhDelegacoes, "${person.papel.replace('_', ' ')} • ${person.email}", 11f, soft), u.lp(this@MainActivityRhDelegacoes, 4))
                UsuarioLocalRepository.PERMISSOES_DELEGAVEIS_RH.forEach { (permission, label) ->
                    val cb = CheckBox(this@MainActivityRhDelegacoes).apply {
                        text = label
                        setTextColor(Color.WHITE)
                        textSize = 13f
                        buttonTintList = android.content.res.ColorStateList.valueOf(blue)
                        isChecked = repo.temPermissao(person.email, permission)
                        setOnCheckedChangeListener { control, checked ->
                            val result = repo.delegarOperacionalPeloRh(person.email, permission, checked)
                            if (!result) {
                                control.isChecked = repo.temPermissao(person.email, permission)
                                Toast.makeText(this@MainActivityRhDelegacoes, "Operação não autorizada.", Toast.LENGTH_LONG).show()
                            } else Toast.makeText(this@MainActivityRhDelegacoes, "Permissão ${if (checked) "liberada" else "revogada"}.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    addView(cb, u.lp(this@MainActivityRhDelegacoes, 5))
                }
            }
            content.addView(card, u.lp(this, 12))
        }
        content.addView(u.text(this, "HISTÓRICO DE LIBERAÇÕES", 14f, blue, true), u.lp(this, 20))
        repo.historicoDelegacoesRh().take(25).forEach { log ->
            val whenText = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(log.data))
            content.addView(u.text(this, "$whenText • ${log.actor} ${if (log.liberada) "liberou" else "revogou"} ${log.permissao} para ${log.alvo}", 11f, soft), u.lp(this, 10))
        }
    }
}
