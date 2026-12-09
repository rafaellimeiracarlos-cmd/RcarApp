package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

/** Exclusão local verificável e acesso à solicitação externa de exclusão. */
class MainActivityExcluirConta : RcarBaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val current = SessaoRcar.atual(this)
        if (current?.papel != UsuarioLocalRepository.PAPEL_CLIENTE) { finish(); return }
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.rgb(9, 12, 16)) }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = px(20)
            setPadding(p, px(36), p, px(30))
        }
        scroll.addView(body)
        setContentView(scroll)

        fun info(value: String, size: Float, color: Int, bold: Boolean = false) {
            body.addView(TextView(this).apply {
                text = value; textSize = size; setTextColor(color)
                if (bold) typeface = Typeface.DEFAULT_BOLD
                setPadding(px(2), px(8), px(2), px(8))
            })
        }
        fun button(label: String, danger: Boolean, click: () -> Unit) {
            body.addView(Button(this).apply {
                text = label; isAllCaps = false; textSize = 15f
                setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(if (danger) Color.rgb(139, 42, 45) else Color.rgb(37, 49, 62))
                    cornerRadius = px(14).toFloat()
                }
                setOnClickListener { click() }
            }, LinearLayout.LayoutParams(-1, px(54)).apply { topMargin = px(12) })
        }
        info("RCarPremium • Privacidade", 13f, Color.rgb(255, 156, 70), true)
        info("Excluir minha conta", 27f, Color.WHITE, true)
        info("Conta: ${current.email}", 13f, Color.LTGRAY)
        info("Nesta versão de desenvolvimento, a exclusão abaixo elimina o cadastro e os dados relacionados guardados NESTE aparelho. Não apaga informações em outros aparelhos ou serviços externos.", 13f, Color.LTGRAY)
        info("Para uma exclusão permanente em produção, a solicitação deverá alcançar o servidor da loja e respeitar as obrigações legais de retenção. A página pública de solicitação precisa estar publicada antes do lançamento.", 13f, Color.LTGRAY)
        val password = EditText(this).apply {
            hint = "Confirme sua senha atual"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = GradientDrawable().apply {
                setColor(Color.rgb(31, 39, 49)); cornerRadius = px(12).toFloat()
            }
            setPadding(px(14), px(12), px(14), px(12))
        }
        body.addView(password, LinearLayout.LayoutParams(-1, px(54)).apply { topMargin = px(18) })
        button("Excluir meus dados locais", true) {
            if (password.text.isNullOrEmpty()) { password.error = "Informe a senha"; return@button }
            AlertDialog.Builder(this).setTitle("Confirmar exclusão")
                .setMessage("Esta ação remove a conta deste aparelho, pedidos locais, favoritos, carrinho, endereços e dados cadastrais locais. Não é possível desfazer.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir") { _, _ ->
                    val repo = UsuarioLocalRepository(this)
                    if (!repo.autenticar(current.email, password.text.toString())) {
                        Toast.makeText(this, "Senha incorreta.", Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    val orders = PedidoLocalStore.excluirDadosCliente(this, current.email)
                    val addresses = EnderecoPreferences.excluir(this, current.email)
                    // Apaga também o arquivo legado global (inseguro e sem separação por conta).
                    val legacyAddresses = getSharedPreferences("rcarpremium_enderecos", MODE_PRIVATE).edit().clear().commit()
                    val email = current.email.trim().lowercase()
                    val personal = getSharedPreferences("rcarpremium_dados", MODE_PRIVATE)
                    val editor = personal.edit()
                    personal.all.keys.filter { it.endsWith("_$email") }.forEach(editor::remove)
                    val details = editor.commit()
                    val favorites = getSharedPreferences("rcar_favoritos_v1", MODE_PRIVATE).edit().remove(email).commit()
                    val app = getSharedPreferences("rcarpremium_app", MODE_PRIVATE).edit().remove("cart_user_$email").commit()
                    if (!orders || !addresses || !legacyAddresses || !details || !favorites || !app) {
                        Toast.makeText(this, "Falha ao limpar todos os dados. Tente novamente.", Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    if (!repo.excluirPropriaContaCliente(email, password.text.toString())) {
                        Toast.makeText(this, "Não foi possível concluir a exclusão da conta.", Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    RcarLocalStore.logout(this)
                    Toast.makeText(this, "Dados locais da conta excluídos.", Toast.LENGTH_LONG).show()
                    startActivity(Intent(this, MainActivitycomprasonline::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    finish()
                }.show()
        }
        if (BuildConfig.ACCOUNT_DELETION_URL.isNotBlank()) {
            button("Solicitar exclusão no site da loja", false) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.ACCOUNT_DELETION_URL)))
            }
        }
        button("Voltar ao perfil", false) { finish() }
    }

    private fun px(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()
}
