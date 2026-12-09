package com.example.rcarpremium

import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivityEditarEnderecoEntrega : RcarBaseActivity() {
    private val prefsName = "rcarpremium_enderecos"
    private var editIndex: Int? = null
    private var enderecos = mutableListOf<Endereco>()

    data class Endereco(
        var titulo: String,
        var rua: String,
        var numero: String,
        var bairro: String,
        var cidade: String,
        var estado: String,
        var cep: String,
        var complemento: String,
        var padrao: Boolean
    )

    private lateinit var inputTitulo: EditText
    private lateinit var inputRua: EditText
    private lateinit var inputNumero: EditText
    private lateinit var inputBairro: EditText
    private lateinit var inputCidade: EditText
    private lateinit var inputEstado: EditText
    private lateinit var inputCep: EditText
    private lateinit var inputComplemento: EditText
    private lateinit var checkPadrao: CheckBox
    private lateinit var btnSalvar: Button
    private lateinit var btnCancelar: Button
    private lateinit var txtTituloTela: TextView
    private lateinit var txtSubtituloTela: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editar_endereco_entrega)

        editIndex = intent.getIntExtra("edit_index", -1).takeIf { it >= 0 }

        txtTituloTela = findViewById(R.id.txtTituloTelaEndereco)
        txtSubtituloTela = findViewById(R.id.txtSubtituloTelaEndereco)
        inputTitulo = findViewById(R.id.edtTituloEndereco)
        inputRua = findViewById(R.id.edtRuaEndereco)
        inputNumero = findViewById(R.id.edtNumeroEndereco)
        inputBairro = findViewById(R.id.edtBairroEndereco)
        inputCidade = findViewById(R.id.edtCidadeEndereco)
        inputEstado = findViewById(R.id.edtEstadoEndereco)
        inputCep = findViewById(R.id.edtCepEndereco)
        inputComplemento = findViewById(R.id.edtComplementoEndereco)
        checkPadrao = findViewById(R.id.checkEnderecoPadrao)
        btnSalvar = findViewById(R.id.btnSalvarEnderecoCompleto)
        btnCancelar = findViewById(R.id.btnCancelarEnderecoCompleto)

        findViewById<TextView>(R.id.btnVoltarEditarEndereco).setOnClickListener { finish() }
        btnCancelar.setOnClickListener { finish() }
        btnSalvar.setOnClickListener { salvar() }

        load()
        configureMode()
    }

    private fun configureMode() {
        if (editIndex == null) {
            txtTituloTela.text = "Novo endereço"
            txtSubtituloTela.text = "Adicione um endereço completo para receber pedidos com mais rapidez e segurança."
            checkPadrao.isChecked = enderecos.isEmpty()
        } else {
            txtTituloTela.text = "Editar endereço"
            txtSubtituloTela.text = "Atualize os dados do endereço para manter suas entregas sempre corretas."
            val e = enderecos[editIndex!!]
            inputTitulo.setText(e.titulo)
            inputRua.setText(e.rua)
            inputNumero.setText(e.numero)
            inputBairro.setText(e.bairro)
            inputCidade.setText(e.cidade)
            inputEstado.setText(e.estado)
            inputCep.setText(e.cep)
            inputComplemento.setText(e.complemento)
            checkPadrao.isChecked = e.padrao
        }
    }

    private fun salvar() {
        val titulo = inputTitulo.text.toString().trim()
        val rua = inputRua.text.toString().trim()
        val numero = inputNumero.text.toString().trim()
        val bairro = inputBairro.text.toString().trim()
        val cidade = inputCidade.text.toString().trim()
        val estado = inputEstado.text.toString().trim().uppercase()
        val cep = inputCep.text.toString().trim()
        val complemento = inputComplemento.text.toString().trim()
        val padrao = checkPadrao.isChecked

        if (titulo.isBlank() || rua.isBlank() || numero.isBlank() || bairro.isBlank() || cidade.isBlank() || estado.isBlank() || cep.isBlank()) {
            Toast.makeText(this, "Preencha os campos obrigatórios do endereço.", Toast.LENGTH_SHORT).show()
            return
        }

        val novo = Endereco(
            titulo = titulo,
            rua = rua,
            numero = numero,
            bairro = bairro,
            cidade = cidade,
            estado = estado,
            cep = cep,
            complemento = complemento,
            padrao = padrao || enderecos.isEmpty()
        )

        if (novo.padrao) {
            enderecos.forEach { it.padrao = false }
        }

        if (editIndex == null) {
            enderecos.add(novo)
        } else {
            if (!novo.padrao && enderecos[editIndex!!].padrao) {
                // evita ficar sem endereço principal
                novo.padrao = true
            }
            if (novo.padrao) enderecos.forEach { it.padrao = false }
            enderecos[editIndex!!] = novo
        }

        if (enderecos.none { it.padrao } && enderecos.isNotEmpty()) {
            enderecos.first().padrao = true
        }

        save()
        Toast.makeText(this, "Endereço salvo com sucesso!", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun load() {
        val raw = EnderecoPreferences.of(this).getString("lista", null)
        if (raw.isNullOrBlank()) {
            enderecos = mutableListOf()
            return
        }
        try {
            val arr = JSONArray(raw)
            enderecos = MutableList(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Endereco(
                    o.getString("titulo"),
                    o.getString("rua"),
                    o.getString("numero"),
                    o.getString("bairro"),
                    o.getString("cidade"),
                    o.getString("estado"),
                    o.getString("cep"),
                    o.optString("complemento"),
                    o.optBoolean("padrao")
                )
            }.toMutableList()
        } catch (_: Exception) {
            enderecos = mutableListOf()
        }
    }

    private fun save() {
        val arr = JSONArray()
        enderecos.forEach { e ->
            arr.put(JSONObject().apply {
                put("titulo", e.titulo)
                put("rua", e.rua)
                put("numero", e.numero)
                put("bairro", e.bairro)
                put("cidade", e.cidade)
                put("estado", e.estado)
                put("cep", e.cep)
                put("complemento", e.complemento)
                put("padrao", e.padrao)
            })
        }
        EnderecoPreferences.of(this).edit().putString("lista", arr.toString()).apply()
    }
}
