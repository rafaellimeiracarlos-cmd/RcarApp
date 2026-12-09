package com.example.rcarpremium

import android.os.Bundle
import android.widget.TextView
import android.content.Intent
import android.net.Uri
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class MainActivityTermos : RcarBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_termos)

        if (BuildConfig.PRIVACY_POLICY_URL.startsWith("https://")) {
            findViewById<TextView>(R.id.btnPoliticaPublica).apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL)))
                }
            }
        }

        findViewById<TextView>(R.id.btnVoltar).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.btnAceitar).setOnClickListener {
            getPreferences(0)
                .edit()
                .putBoolean("accepted", true)
                .apply()
            finish()
        }
    }
}
