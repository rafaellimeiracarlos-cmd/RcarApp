package com.example.rcarpremium

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import android.widget.LinearLayout
import android.text.InputType
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivityAcessoInterno : RcarBaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (SessaoRcar.atual(this) != null) {
            SessaoRcar.abrirDestino(this)
            return
        }
        setContentView(R.layout.activity_acesso_interno)

        val papel = intent.getStringExtra(EXTRA_PAPEL) ?: UsuarioLocalRepository.PAPEL_FUNCIONARIO
        val isCeo = papel == UsuarioLocalRepository.PAPEL_CEO
        val titulo = findViewById<TextView>(R.id.txtTituloAcesso)
        val subtitulo = findViewById<TextView>(R.id.txtSubtituloAcesso)
        val botaoEntrar = findViewById<Button>(R.id.btnEntrarInterno)
        val usuario = findViewById<EditText>(R.id.editUsuarioInterno)
        val senha = findViewById<EditText>(R.id.editSenhaInterno)

        titulo.text = if (isCeo) "Acesso administrativo" else "Acesso da equipe"
        subtitulo.text = if (isCeo)
            "CEO e Analista de TI (DEV) • acesso mediante credenciais"
        else "RH, Financeiro, Gerência, Estoque, Vendas e outros perfis"
        botaoEntrar.text = "ENTRAR"
        val repoDevSetup = UsuarioLocalRepository(this)
        val setupButton = findViewById<Button>(R.id.btnConfigurarDevTeste)
        if (isCeo && BuildConfig.ALLOW_LOCAL_ACCOUNTS &&
            !repoDevSetup.existeUsuario(UsuarioLocalRepository.DEV_EMAIL)) {
            setupButton.visibility = android.view.View.VISIBLE
            setupButton.setOnClickListener {
                val box = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    val pad = (20 * resources.displayMetrics.density).toInt()
                    setPadding(pad, pad, pad, 0)
                }
                val first = EditText(this).apply {
                    hint = "Nova senha forte (10+ caracteres)"
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                }
                val second = EditText(this).apply {
                    hint = "Confirmar senha DEV de teste"
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                }
                box.addView(first)
                box.addView(second)
                val dialog = AlertDialog.Builder(this)
                    .setTitle("Preparar DEV local para testes")
                    .setMessage("Exclusivo do build debug. Não funciona no aplicativo de produção e não cria credenciais no servidor.")
                    .setView(box)
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Configurar", null)
                    .create()
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val password = first.text.toString()
                        if (password != second.text.toString()) {
                            second.error = "As senhas não coincidem"
                        } else if (repoDevSetup.prepararDevTeste(password)) {
                            usuario.setText(UsuarioLocalRepository.DEV_EMAIL)
                            setupButton.visibility = android.view.View.GONE
                            Toast.makeText(this, "DEV local configurado; faça login com sua senha de testes.", Toast.LENGTH_LONG).show()
                            dialog.dismiss()
                        } else {
                            first.error = "Use 10+ caracteres, maiúscula, minúscula, número e símbolo"
                        }
                    }
                }
                dialog.show()
            }
        }

        botaoEntrar.setOnClickListener {
            val email = usuario.text.toString().trim()
            val password = senha.text.toString()
            when {
                email.isBlank() -> usuario.error = "Digite seu e-mail"
                password.isBlank() -> senha.error = "Digite sua senha"
                else -> {
                    val papelEsperado = if (isCeo) UsuarioLocalRepository.PAPEL_CEO
                        else UsuarioLocalRepository.PAPEL_FUNCIONARIO
                    val repo = UsuarioLocalRepository(this)
                    val valido = repo.autenticar(email, password) && (repo.papel(email) == papelEsperado ||
                        (isCeo && repo.isDev(email)) ||
                        (!isCeo && repo.papel(email) in UsuarioLocalRepository.PAPEIS_EQUIPE))
                    if (valido) {
                        if (repo.exigeTrocaSenha(email)) {
                            startActivity(Intent(this, MainActivityTrocarSenhaInicial::class.java)
                                .putExtra("CONTA_EMAIL", email))
                            finish()
                            return@setOnClickListener
                        }
                        if (!RcarLocalStore.login(this, email)) {
                            Toast.makeText(this, "Não foi possível salvar a sessão. Tente novamente.", Toast.LENGTH_LONG).show()
                            return@setOnClickListener
                        }
                        SessaoLocalStore.iniciar(this, email, repo.papel(email))
                        startActivity(Intent(this, MainActivityPainelInterno::class.java).apply {
                            putExtra(EXTRA_PAPEL, papelEsperado)
                        })
                        finish()
                    } else {
                        Toast.makeText(this, "E-mail, senha ou perfil incorreto.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        findViewById<android.widget.TextView>(R.id.btnRecuperarSenhaInterno).setOnClickListener {
            startActivity(Intent(this, MainActivityEsqueceuSenha::class.java).putExtra("CONTA_EMAIL", usuario.text.toString().trim()))
        }
        findViewById<ImageView>(R.id.btnVoltarInterno).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.imgLogoInterno).setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_PAPEL = "PAPEL"
    }
}
