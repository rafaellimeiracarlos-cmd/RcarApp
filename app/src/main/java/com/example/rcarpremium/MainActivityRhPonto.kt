package com.example.rcarpremium

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivityRhPonto : RcarBaseActivity() {
    private val u = RcarAdminUi
    private lateinit var content: LinearLayout
    private val blue = Color.parseColor("#2F80ED")
    private val blueSoft = Color.parseColor("#DCEEFF")
    private val blueDark = Color.parseColor("#0F1D33")
    private val blueSurface = Color.parseColor("#13253C")
    private var emailSelecionado: String? = null
    private var mesSelecionado: String = SimpleDateFormat("yyyy-MM", Locale.ROOT).format(Date())
    private var pdfTargetEmail: String? = null
    private var pdfTargetMonth: String = mesSelecionado
    private val exportPdf = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val target = pdfTargetEmail
        if (uri != null && target != null) {
            val ok = runCatching {
                val dias = RcarRhFinanceiroStore.diasPonto(this, target).filter { it.data.startsWith(pdfTargetMonth) }
                val repo = UsuarioLocalRepository(this)
                contentResolver.openOutputStream(uri)?.use { output ->
                    RcarPontoPdf.write(output, repo.nomeDoUsuario(target) ?: target, target, pdfTargetMonth, dias)
                } ?: error("Não foi possível abrir o documento escolhido")
            }
            Toast.makeText(this, if (ok.isSuccess) "Espelho em PDF salvo." else "Falha ao salvar PDF: ${ok.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = u.bg
        window.navigationBarColor = Color.BLACK
        if (!RcarRhFinanceiroStore.permitePonto(this)) {
            Toast.makeText(this, "Acesso ao ponto não autorizado.", Toast.LENGTH_LONG).show()
            finish(); return
        }
        emailSelecionado = intent.getStringExtra("colaborador")
        content = u.col(this).apply {
            setPadding(u.dp(this@MainActivityRhPonto, 16), u.dp(this@MainActivityRhPonto, 18), u.dp(this@MainActivityRhPonto, 16), u.dp(this@MainActivityRhPonto, 28))
        }
        setContentView(u.scrollRoot(this, content))
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) {
            if (!RcarRhFinanceiroStore.permitePonto(this)) finish() else render()
        }
    }

    private fun render() {
        val repo = UsuarioLocalRepository(this)
        val sessao = SessaoRcar.atual(this)
        val actor = sessao?.email ?: return
        val admin = repo.isCeo(actor) || repo.papel(actor) == UsuarioLocalRepository.PAPEL_RH || repo.temPermissao(actor, "acessar_rh")
        val equipe = repo.listarUsuarios().filter { it.papel in UsuarioLocalRepository.PAPEIS_EQUIPE }
        val target = if (admin) (emailSelecionado ?: actor) else actor
        emailSelecionado = target
        val targetName = repo.nomeDoUsuario(target) ?: target
        val dias = RcarRhFinanceiroStore.diasPonto(this, target).filter { it.data.startsWith(mesSelecionado) }
        val totalMin = dias.sumOf { it.minutosTrabalhados }
        val totalExtras = dias.sumOf { it.minutosExtras }
        val completos = dias.count { it.completo }
        val referenciaDsr = completos / 6
        val hoje = dias.firstOrNull { it.data == SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()) }

        content.removeAllViews()
        content.addView(themedButton("←  Voltar", false) { finish() }, u.lp(this))

        val hero = u.card(this).apply {
            background = u.shape(this@MainActivityRhPonto, blueDark, blue, 20)
            addView(u.text(this@MainActivityRhPonto, "CONTROLE DE PONTO", 12f, blueSoft, true))
            addView(u.text(this@MainActivityRhPonto, "Ponto, mapa e relatório", 28f, Color.WHITE, true), u.lp(this@MainActivityRhPonto, 6))
            addView(u.text(this@MainActivityRhPonto, if (admin) "Visualize a equipe, confira batidas e acompanhe horas extras." else "Confira suas batidas, jornada, horas extras e DSR estimado.", 13f, blueSoft), u.lp(this@MainActivityRhPonto, 6))
            addView(u.text(this@MainActivityRhPonto, "Colaborador: $targetName", 13f, Color.WHITE, true), u.lp(this@MainActivityRhPonto, 12))
        }
        content.addView(hero, u.lp(this, 16))

        if (admin && equipe.isNotEmpty()) {
            content.addView(u.text(this, "COLABORADOR", 12f, blue, true), u.lp(this, 16))
            val spinner = u.spinner(this, equipe.map { it.nome })
            val index = equipe.indexOfFirst { it.email.equals(target, true) }.coerceAtLeast(0)
            spinner.setSelection(index)
            spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    val newEmail = equipe[position].email
                    if (!newEmail.equals(emailSelecionado, true)) {
                        emailSelecionado = newEmail
                        render()
                    }
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            }
            content.addView(spinner, u.lp(this, 7))
        }

        content.addView(u.text(this, "PERÍODO DO ESPELHO", 12f, blue, true), u.lp(this, 14))
        val meses = (0..11).map { delta ->
            val cal = java.util.Calendar.getInstance()
            cal.add(java.util.Calendar.MONTH, -delta)
            SimpleDateFormat("yyyy-MM", Locale.ROOT).format(cal.time)
        }
        val mesSpinner = u.spinner(this, meses)
        mesSpinner.setSelection(meses.indexOf(mesSelecionado).coerceAtLeast(0))
        mesSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                if (mesSelecionado != meses[position]) { mesSelecionado = meses[position]; render() }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }
        content.addView(mesSpinner, u.lp(this, 7))

        val metricRow = u.row(this)
        metricRow.addView(metricCard("Hoje", formatMinutes(hoje?.minutosTrabalhados ?: 0), "jornada"), LinearLayout.LayoutParams(0, -2, 1f))
        metricRow.addView(metricCard("Extras", formatMinutes(totalExtras), "acumuladas"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = u.dp(this@MainActivityRhPonto, 10) })
        content.addView(metricRow, u.lp(this, 12))
        val metricRow2 = u.row(this)
        metricRow2.addView(metricCard("Dias", "${dias.size}", "registros"), LinearLayout.LayoutParams(0, -2, 1f))
        metricRow2.addView(metricCard("DSR", "$referenciaDsr", "estimado"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = u.dp(this@MainActivityRhPonto, 10) })
        content.addView(metricRow2, u.lp(this, 10))

        val podeBaterProprio = target.equals(actor, true)
        content.addView(u.text(this, if (podeBaterProprio) "REGISTRAR BATIDA" else "ESPELHO DO COLABORADOR", 14f, blue, true), u.lp(this, 18))
        if (!podeBaterProprio) {
            content.addView(u.text(this, "Consulta somente leitura: cada funcionário registra o próprio ponto autenticado.", 12f, blueSoft), u.lp(this, 6))
        }
        val grid1 = u.row(this)
        grid1.addView(themedButton("Entrada", true) { bater(RcarRhFinanceiroStore.PONTO_ENTRADA) }, LinearLayout.LayoutParams(0, u.dp(this, 46), 1f))
        grid1.addView(themedButton("Saída almoço", false) { bater(RcarRhFinanceiroStore.PONTO_SAIDA_ALMOCO) }, LinearLayout.LayoutParams(0, u.dp(this, 46), 1f).apply { leftMargin = u.dp(this@MainActivityRhPonto, 8) })
        if (podeBaterProprio) content.addView(grid1, u.lp(this, 8))
        val grid2 = u.row(this)
        grid2.addView(themedButton("Volta almoço", false) { bater(RcarRhFinanceiroStore.PONTO_VOLTA_ALMOCO) }, LinearLayout.LayoutParams(0, u.dp(this, 46), 1f))
        grid2.addView(themedButton("Saída", true) { bater(RcarRhFinanceiroStore.PONTO_SAIDA) }, LinearLayout.LayoutParams(0, u.dp(this, 46), 1f).apply { leftMargin = u.dp(this@MainActivityRhPonto, 8) })
        if (podeBaterProprio) content.addView(grid2, u.lp(this, 8))

        val relatorio = u.card(this).apply {
            background = u.shape(this@MainActivityRhPonto, blueSurface, Color.parseColor("#315D95"), 18)
            addView(u.text(this@MainActivityRhPonto, "RELATÓRIO", 12f, blueSoft, true))
            addView(u.text(this@MainActivityRhPonto, "Total trabalhado: ${formatMinutes(totalMin)}", 15f, Color.WHITE, true), u.lp(this@MainActivityRhPonto, 8))
            addView(u.text(this@MainActivityRhPonto, "Horas extras estimadas: ${formatMinutes(totalExtras)}  •  Referência de DSR: $referenciaDsr", 12f, blueSoft), u.lp(this@MainActivityRhPonto, 6))
            addView(u.text(this@MainActivityRhPonto, "Cálculo demonstrativo com jornada padrão de 8 horas. DSR e horas extras oficiais dependem de escala, convenção, faltas e validação do RH.", 11f, blueSoft), u.lp(this@MainActivityRhPonto, 8))
        }
        content.addView(relatorio, u.lp(this, 18))
        content.addView(themedButton("Holerites • consultar documentos", false) {
            startActivity(Intent(this, MainActivityRhHolerites::class.java).putExtra("colaborador", target))
        }, u.lp(this, 10))
        content.addView(themedButton("Exportar espelho mensal em PDF", true) {
            pdfTargetEmail = target
            pdfTargetMonth = mesSelecionado
            exportPdf.launch("RCarPremium_Ponto_${mesSelecionado}_${target.substringBefore('@')}.pdf")
        }, u.lp(this, 10))

        content.addView(u.text(this, "ÚLTIMAS BATIDAS", 14f, blue, true), u.lp(this, 18))
        if (dias.isEmpty()) {
            content.addView(u.text(this, "Nenhuma batida registrada ainda.", 13f, u.muted), u.lp(this, 10))
        } else {
            dias.take(10).forEach { dia ->
                val card = u.card(this).apply {
                    background = u.shape(this@MainActivityRhPonto, Color.parseColor("#101B2D"), Color.parseColor("#244468"), 18)
                    addView(u.text(this@MainActivityRhPonto, dia.data, 16f, Color.WHITE, true))
                    addView(u.text(this@MainActivityRhPonto, "Trabalhado: ${formatMinutes(dia.minutosTrabalhados)}  •  Intervalo: ${formatMinutes(dia.minutosIntervalo)}", 12f, blueSoft), u.lp(this@MainActivityRhPonto, 5))
                    addView(u.text(this@MainActivityRhPonto, "Extras: ${formatMinutes(dia.minutosExtras)}  •  ${if (dia.completo) "Batida completa" else "Jornada em aberto"}", 12f, if (dia.completo) Color.WHITE else Color.parseColor("#FFDC80")), u.lp(this@MainActivityRhPonto, 5))
                }
                dia.eventos.sortedByDescending { it.registradoEm }.forEach { ev ->
                    val line = u.row(this)
                    line.addView(u.text(this, "• ${rotuloTipo(ev.tipo)}", 12f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
                    line.addView(u.text(this, SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ev.registradoEm)), 12f, blueSoft, true))
                    card.addView(line, u.lp(this, 6))
                    if (ev.latitude != null && ev.longitude != null) {
                        val mapButton = themedButton("Ver mapa", false) { abrirMapa(ev.latitude, ev.longitude) }
                        mapButton.textSize = 11f
                        card.addView(mapButton, u.lp(this, 6))
                    }
                }
                content.addView(card, u.lp(this, 10))
            }
        }
    }

    private var pendingPunch: String? = null
    private var locationRequestSequence = 0
    private val locationPermission = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) consultarPosicaoAtual() else {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Localização não autorizada")
                .setMessage("Você pode registrar o ponto sem coordenadas, com essa informação indicada no histórico.")
                .setNegativeButton("Cancelar") { _, _ -> pendingPunch = null }
                .setPositiveButton("Registrar sem mapa") { _, _ -> salvarPonto(null) }
                .show()
        }
    }

    private fun bater(tipo: String) {
        val actor = SessaoRcar.atual(this)?.email ?: return
        if (!emailSelecionado.equals(actor, true)) {
            Toast.makeText(this, "O RH consulta pontos da equipe. Cada pessoa registra sua própria batida.", Toast.LENGTH_LONG).show()
            return
        }
        val registered = RcarRhFinanceiroStore.pontos(this, actor)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        val types = registered.filter { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(it.registradoEm)) == today }
            .sortedBy { it.registradoEm }.map { it.tipo }
        if (!PontoRules.canRegister(types, tipo)) {
            Toast.makeText(this, "Próxima batida permitida: ${PontoRules.label(PontoRules.next(types))}", Toast.LENGTH_LONG).show()
            return
        }
        pendingPunch = tipo
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("${PontoRules.label(tipo)} • registrar ponto")
            .setMessage("Você autoriza usar a localização atual apenas nesta batida? O RH poderá consultá-la no mapa do registro. Não haverá rastreamento contínuo.")
            .setPositiveButton("Registrar com localização") { _, _ ->
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    consultarPosicaoAtual()
                } else {
                    locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            }
            .setNeutralButton("Sem localização") { _, _ -> salvarPonto(null) }
            .setNegativeButton("Cancelar") { _, _ -> pendingPunch = null }
            .show()
    }

    private fun consultarPosicaoAtual() {
        val sequence = ++locationRequestSequence
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            salvarPonto(null)
            return
        }
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            oferecerSemLocalizacao("Ative a localização do aparelho ou registre sem mapa.")
            return
        }
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val cancellation = android.os.CancellationSignal()
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val fallback = Runnable {
                if (sequence == locationRequestSequence && pendingPunch != null) {
                    locationRequestSequence++
                    cancellation.cancel()
                    oferecerSemLocalizacao("Não foi possível obter uma posição atual em tempo hábil.")
                }
            }
            handler.postDelayed(fallback, 12000L)
            try {
                manager.getCurrentLocation(provider, cancellation, mainExecutor) { location ->
                    handler.removeCallbacks(fallback)
                    if (sequence == locationRequestSequence && pendingPunch != null) {
                        locationRequestSequence++
                        if (location == null || location.accuracy > 150f) {
                            oferecerSemLocalizacao("A posição não estava disponível com precisão suficiente.")
                        } else salvarPonto(location.latitude to location.longitude)
                    }
                }
            } catch (e: SecurityException) {
                handler.removeCallbacks(fallback)
                oferecerSemLocalizacao("Permissão de localização indisponível.")
            }
        } else {
            // Android 7–10: não usar localização antiga ou inferida como se fosse atual.
            val listener = object : android.location.LocationListener {
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
                @Suppress("DEPRECATION")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onLocationChanged(location: android.location.Location) {
                    manager.removeUpdates(this)
                    if (sequence == locationRequestSequence && pendingPunch != null) {
                        locationRequestSequence++
                        if (location.accuracy <= 150f) salvarPonto(location.latitude to location.longitude)
                        else oferecerSemLocalizacao("A posição informada não possui precisão suficiente.")
                    }
                }
            }
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            handler.postDelayed({
                manager.removeUpdates(listener)
                if (sequence == locationRequestSequence && pendingPunch != null) {
                    locationRequestSequence++
                    oferecerSemLocalizacao("Não foi possível localizar o aparelho agora.")
                }
            }, 12000L)
            try {
                manager.requestLocationUpdates(provider, 0L, 0f, listener, android.os.Looper.getMainLooper())
            } catch (e: SecurityException) {
                manager.removeUpdates(listener)
                oferecerSemLocalizacao("Permissão de localização indisponível.")
            }
        }
    }

    private fun oferecerSemLocalizacao(message: String) {
        if (pendingPunch == null) return
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Localização não obtida")
            .setMessage("$message\n\nDeseja registrar esta batida sem mapa?")
            .setPositiveButton("Registrar sem mapa") { _, _ -> salvarPonto(null) }
            .setNegativeButton("Cancelar") { _, _ -> pendingPunch = null }
            .show()
    }

    private fun salvarPonto(position: Pair<Double, Double>?) {
        val tipo = pendingPunch ?: return
        pendingPunch = null
        val result = runCatching {
            RcarRhFinanceiroStore.registrarPonto(
                this, tipo, position?.first, position?.second,
                if (position == null) "Localização não registrada" else "Localização obtida no ato da batida"
            )
        }
        result.onFailure { Toast.makeText(this, it.message ?: "Erro ao registrar ponto.", Toast.LENGTH_LONG).show() }
        if (result.getOrDefault(false)) {
            Toast.makeText(this, "Batida de ${PontoRules.label(tipo)} registrada.", Toast.LENGTH_SHORT).show()
            render()
        }
    }

    private fun abrirMapa(lat: Double, lon: Double) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon(RCarPremium Ponto)")))
        }.recoverCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")))
        }.onFailure {
            Toast.makeText(this, "Instale um aplicativo de mapas para visualizar a localização.", Toast.LENGTH_LONG).show()
        }
    }

    private fun themedButton(label: String, filled: Boolean, action: () -> Unit): android.widget.Button =
        android.widget.Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setTextColor(if (filled) Color.WHITE else blueSoft)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = u.shape(this@MainActivityRhPonto, if (filled) blue else blueSurface, if (filled) blue else Color.parseColor("#315D95"), 15)
            stateListAnimator = null
            setOnClickListener { action() }
        }

    private fun metricCard(title: String, value: String, subtitle: String): LinearLayout = u.card(this).apply {
        background = u.shape(this@MainActivityRhPonto, blueSurface, Color.parseColor("#315D95"), 18)
        addView(u.text(this@MainActivityRhPonto, title.uppercase(Locale.ROOT), 10f, blueSoft, true))
        addView(u.text(this@MainActivityRhPonto, value, 20f, Color.WHITE, true), u.lp(this@MainActivityRhPonto, 8))
        addView(u.text(this@MainActivityRhPonto, subtitle, 11f, blueSoft), u.lp(this@MainActivityRhPonto, 3))
    }

    private fun formatMinutes(total: Int): String {
        val h = total / 60
        val m = total % 60
        return String.format(Locale.getDefault(), "%02dh %02dmin", h, m)
    }

    private fun rotuloTipo(tipo: String): String = when (tipo) {
        RcarRhFinanceiroStore.PONTO_ENTRADA -> "Entrada"
        RcarRhFinanceiroStore.PONTO_SAIDA_ALMOCO -> "Saída almoço"
        RcarRhFinanceiroStore.PONTO_VOLTA_ALMOCO -> "Volta almoço"
        RcarRhFinanceiroStore.PONTO_SAIDA -> "Saída"
        else -> tipo
    }
}
