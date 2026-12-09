package com.example.rcarpremium

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView

/** Apresentação visual breve, sem solicitar dados, rede ou permissões. */
class MainActivityApresentacao : RcarBaseActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private var abriuLoja = false
    private val abrirLojaRunnable = Runnable { abrirPaginaPrincipal() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(252, 251, 250)
        window.navigationBarColor = Color.rgb(252, 251, 250)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContentView(R.layout.activity_apresentacao)

        val logo = findViewById<ImageView>(R.id.imgLogoApresentacao)
        val texto = findViewById<TextView>(R.id.txtApresentacao)
        val linha = findViewById<View>(R.id.linhaApresentacao)
        logo.alpha = 0f
        logo.scaleX = 0.92f
        logo.scaleY = 0.92f
        texto.alpha = 0f
        linha.alpha = 0f
        linha.scaleX = 0.1f

        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(600)
            .setInterpolator(DecelerateInterpolator()).start()
        texto.animate().alpha(1f).setStartDelay(300).setDuration(450).start()
        linha.animate().alpha(1f).scaleX(1f).setStartDelay(370).setDuration(600)
            .setInterpolator(DecelerateInterpolator()).start()
        handler.postDelayed(abrirLojaRunnable, 1550L)
    }

    private fun abrirPaginaPrincipal() {
        if (abriuLoja || isFinishing || isDestroyed) return
        abriuLoja = true
        startActivity(Intent(this, MainActivitycomprasonline::class.java))
        finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    override fun onDestroy() {
        handler.removeCallbacks(abrirLojaRunnable)
        super.onDestroy()
    }
}
