package com.example.rcarpremium

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Aviso de autenticação da vitrine pública. Não usa AlertDialog nem abre Activities
 * ao ser exibido: tocar em Pedidos ou Perfil sem sessão não deve fechar a loja.
 */
object RcarLoginPrompt {
    private const val TAG = "rcar_aviso_login_rodape"
    private val orange = Color.rgb(255, 122, 0)
    private val white = Color.WHITE
    private val muted = Color.rgb(180, 187, 197)

    fun mostrar(activity: Activity, destino: String) {
        if (activity.isFinishing || activity.isDestroyed) return
        val host = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (host.findViewWithTag<View>(TAG) != null) return

        val overlay = FrameLayout(activity).apply {
            tag = TAG
            setBackgroundColor(Color.argb(210, 0, 0, 0))
            isClickable = true
            isFocusable = true
            contentDescription = "Aviso: é necessário acessar sua conta"
        }
        val dismiss = { host.removeView(overlay) }
        overlay.setOnClickListener { dismiss() }

        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = shape(activity, Color.rgb(17, 19, 23), orange, 22)
            setPadding(dp(activity, 20), dp(activity, 19), dp(activity, 20), dp(activity, 20))
            isClickable = true
            elevation = dp(activity, 12).toFloat()
        }
        // Impede que toques no cartão fechem o aviso.
        card.setOnClickListener { }

        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val icon = label(activity, "♙", 25f, white, true).apply {
            gravity = Gravity.CENTER
            background = shape(activity, Color.rgb(47, 32, 21), null, 14)
        }
        header.addView(icon, LinearLayout.LayoutParams(dp(activity, 48), dp(activity, 48)))
        val titles = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label(activity, "Acesse sua conta", 19f, white, true))
        titles.addView(label(activity, "RCarPremium • Acesso seguro", 12f, muted))
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f).apply {
            leftMargin = dp(activity, 12)
        })
        val close = label(activity, "✕", 22f, muted).apply {
            gravity = Gravity.CENTER
            contentDescription = "Fechar aviso"
            isClickable = true
            setOnClickListener { dismiss() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(activity, 40), dp(activity, 44)))
        card.addView(header)

        val feature = when (destino) {
            "pedidos" -> "acompanhar suas compras e consultar seus pedidos"
            "perfil" -> "visualizar e atualizar seu perfil"
            "carrinho" -> "acessar seu carrinho de compras"
            else -> "acessar esta área"
        }
        card.addView(label(activity,
            "Para $feature, entre com sua conta. Você poderá voltar à loja a qualquer momento.",
            14f, muted).apply { setLineSpacing(dp(activity, 3).toFloat(), 1f) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(activity, 14) })

        val login = action(activity, "♙  Fazer login", false).apply {
            contentDescription = "Fazer login para acessar $destino"
            setOnClickListener {
                dismiss()
                activity.startActivity(Intent(activity, MainActivity::class.java)
                    .putExtra("DESTINO_APOS_LOGIN", destino))
            }
        }
        card.addView(login, LinearLayout.LayoutParams(-1, dp(activity, 52)).apply {
            topMargin = dp(activity, 20)
        })
        val cancel = action(activity, "Cancelar • Continuar na loja", true).apply {
            setOnClickListener { dismiss() }
        }
        card.addView(cancel, LinearLayout.LayoutParams(-1, dp(activity, 48)).apply {
            topMargin = dp(activity, 9)
        })
        val create = label(activity, "Ainda não tem conta?  Cadastre-se", 13f, orange, true).apply {
            gravity = Gravity.CENTER
            isClickable = true
            contentDescription = "Criar conta de cliente"
            setOnClickListener {
                dismiss()
                activity.startActivity(Intent(activity, MainActivityCadastro::class.java))
            }
        }
        card.addView(create, LinearLayout.LayoutParams(-1, dp(activity, 40)).apply {
            topMargin = dp(activity, 8)
        })

        overlay.addView(card, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            setMargins(dp(activity, 14), dp(activity, 18), dp(activity, 14), dp(activity, 18))
        })
        host.addView(overlay, ViewGroup.LayoutParams(-1, -1))
        overlay.bringToFront()
        close.requestFocus()
    }

    private fun label(activity: Activity, value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun action(activity: Activity, title: String, filled: Boolean) =
        TextView(activity).apply {
            text = title
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(if (filled) muted else white)
            background = shape(activity,
                if (filled) Color.rgb(35, 38, 44) else Color.rgb(28, 32, 38),
                if (filled) Color.rgb(57, 62, 70) else orange,
                15)
            isClickable = true
            isFocusable = true
        }

    private fun shape(activity: Activity, fill: Int, border: Int?, radius: Int) =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fill)
            cornerRadius = dp(activity, radius).toFloat()
            if (border != null) setStroke(dp(activity, 1), border)
        }

    private fun dp(activity: Activity, value: Int) =
        (activity.resources.displayMetrics.density * value + 0.5f).toInt()
}
