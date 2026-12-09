package com.example.rcarpremium

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/** Documentos PDF locais em diretório privado. Não substitui portal de folha/contracheque oficial. */
object RcarHoleriteStore {
    data class Holerite(val id: String, val email: String, val competencia: String, val nomeArquivo: String,
                         val liberado: Boolean, val responsavel: String, val criadoEm: Long, val atualizadoEm: Long)
    private const val PREF = "rcar_holerites_privados_v1"
    private const val KEY = "documentos"
    private const val AUDIT = "eventos"
    private const val MAX_BYTES = 10L * 1024L * 1024L

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    private fun array(ctx: Context, key: String): JSONArray = runCatching {
        JSONArray(prefs(ctx).getString(key, "[]"))
    }.getOrDefault(JSONArray())
    private fun current(ctx: Context) = SessaoRcar.atual(ctx)?.email
    private fun manager(ctx: Context): Boolean {
        val email = current(ctx) ?: return false
        val repo = UsuarioLocalRepository(ctx)
        return repo.isCeo(email) || repo.papel(email) == UsuarioLocalRepository.PAPEL_RH
    }
    fun podeGerenciar(ctx: Context) = manager(ctx)
    private fun canRead(ctx: Context, owner: String) = manager(ctx) || current(ctx) == owner

    private fun log(ctx: Context, action: String, id: String, target: String) {
        val records = array(ctx, AUDIT)
        records.put(JSONObject().put("action", action).put("id", id).put("colaborador", target)
            .put("autor", current(ctx)).put("hora", System.currentTimeMillis()))
        prefs(ctx).edit().putString(AUDIT, records.toString()).commit()
    }
    private fun decode(j: JSONObject) = Holerite(j.optString("id"), j.optString("email"),
        j.optString("competencia"), j.optString("nomeArquivo"), j.optBoolean("liberado"),
        j.optString("responsavel"), j.optLong("criadoEm"), j.optLong("atualizadoEm"))

    fun listar(ctx: Context, email: String? = null): List<Holerite> {
        val session = current(ctx) ?: return emptyList()
        val admin = manager(ctx)
        val target = if (admin) email?.trim()?.lowercase(Locale.ROOT) else session
        if (!admin && email != null && email.lowercase(Locale.ROOT) != session) return emptyList()
        return (0 until array(ctx, KEY).length()).mapNotNull { idx -> array(ctx, KEY).optJSONObject(idx)?.let(::decode) }
            .filter { (target == null || it.email == target) && (admin || it.liberado) }
            .sortedWith(compareByDescending<Holerite> { it.competencia }.thenByDescending { it.criadoEm })
    }

    fun importarRascunho(ctx: Context, email: String, competencia: String, uri: Uri): Boolean = synchronized(this) {
        require(manager(ctx)) { "Somente RH ou CEO/DEV podem importar holerites." }
        val repo = UsuarioLocalRepository(ctx)
        val owner = email.trim().lowercase(Locale.ROOT)
        require(repo.existeUsuario(owner) && repo.papel(owner) in UsuarioLocalRepository.PAPEIS_EQUIPE) { "Selecione colaborador da equipe." }
        require(Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(competencia)) { "Competência inválida: use AAAA-MM." }
        val id = UUID.randomUUID().toString()
        val dir = File(ctx.filesDir, "holerites").apply { mkdirs() }
        val output = File(dir, "$id.pdf")
        var copied = 0L
        try {
            val stream = ctx.contentResolver.openInputStream(uri) ?: error("Não foi possível ler o documento.")
            stream.use { input ->
                FileOutputStream(output).use { dest ->
                    val buf = ByteArray(8192)
                    val header = ByteArray(5)
                    val readHeader = input.read(header)
                    require(readHeader == 5 && String(header, Charsets.US_ASCII) == "%PDF-") { "Somente documentos PDF válidos." }
                    dest.write(header)
                    copied += 5
                    while (true) {
                        val count = input.read(buf)
                        if (count < 0) break
                        copied += count
                        require(copied <= MAX_BYTES) { "O PDF deve ter no máximo 10 MB." }
                        dest.write(buf, 0, count)
                    }
                }
            }
            val now = System.currentTimeMillis()
            val entries = array(ctx, KEY)
            entries.put(JSONObject().put("id", id).put("email", owner)
                .put("competencia", competencia).put("nomeArquivo", "Holerite $competencia")
                .put("liberado", false).put("responsavel", current(ctx))
                .put("criadoEm", now).put("atualizadoEm", now))
            val ok = prefs(ctx).edit().putString(KEY, entries.toString()).commit()
            if (ok) log(ctx, "RASCUNHO_IMPORTADO", id, owner) else output.delete()
            ok
        } catch (e: Exception) {
            output.delete()
            throw e
        }
    }

    fun mudarPublicacao(ctx: Context, id: String, liberar: Boolean): Boolean = synchronized(this) {
        if (!manager(ctx)) return false
        val records = array(ctx, KEY)
        var owner: String? = null
        for (index in 0 until records.length()) {
            val item = records.optJSONObject(index) ?: continue
            if (item.optString("id") == id) {
                owner = item.optString("email")
                item.put("liberado", liberar).put("atualizadoEm", System.currentTimeMillis())
                item.put("responsavel", current(ctx))
                break
            }
        }
        if (owner == null) return false
        val ok = prefs(ctx).edit().putString(KEY, records.toString()).commit()
        if (ok) log(ctx, if (liberar) "HOLERITE_LIBERADO" else "HOLERITE_REVOGADO", id, owner)
        ok
    }

    fun uriAcesso(ctx: Context, id: String): Uri? {
        val item = (0 until array(ctx, KEY).length()).mapNotNull { array(ctx, KEY).optJSONObject(it) }
            .firstOrNull { it.optString("id") == id } ?: return null
        val owner = item.optString("email")
        if (!canRead(ctx, owner) || (!manager(ctx) && !item.optBoolean("liberado"))) return null
        if (!Regex("^[a-f0-9-]{36}$").matches(id)) return null
        val file = File(ctx.filesDir, "holerites/$id.pdf")
        if (!file.isFile) return null
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.notas", file)
    }
}
