package com.example.rcarpremium

import android.content.Context
import android.graphics.Color
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.ImageView
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/** Tema e imagens da vitrine no protótipo offline. Não sincroniza com outros aparelhos. */
object RcarDesignLojaStore {
    const val PERMISSAO = "editar_design_loja"
    private const val PREFS = "rcar_design_loja_v1"
    private const val MAX_BYTES = 6 * 1024 * 1024L

    data class Tema(val nome: String, val fundo: Int, val realce: Int)
    val modelos = listOf(
        Tema("Preto & Laranja", Color.rgb(11, 12, 14), Color.rgb(255, 151, 47)),
        Tema("Grafite & Dourado", Color.rgb(17, 19, 23), Color.rgb(222, 177, 91)),
        Tema("Azul & Prata", Color.rgb(11, 18, 31), Color.rgb(104, 192, 255)),
        Tema("Verde & Preto", Color.rgb(11, 20, 17), Color.rgb(108, 213, 160))
    )

    fun autorizado(ctx: Context): Boolean {
        val conta = SessaoRcar.atual(ctx)?.email ?: return false
        val repo = UsuarioLocalRepository(ctx)
        if (!repo.usuarioAtivo(conta) || repo.exigeTrocaSenha(conta)) return false
        return repo.isCeo(conta) || (repo.papel(conta) in UsuarioLocalRepository.PAPEIS_EQUIPE &&
            repo.temPermissao(conta, PERMISSAO))
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun tema(ctx: Context): Tema {
        val index = prefs(ctx).getInt("modelo", 0).coerceIn(0, modelos.lastIndex)
        return modelos[index]
    }
    fun modelo(ctx: Context): Int = prefs(ctx).getInt("modelo", 0).coerceIn(0, modelos.lastIndex)

    fun salvarModelo(ctx: Context, index: Int): Boolean {
        if (!autorizado(ctx) || index !in modelos.indices) return false
        return prefs(ctx).edit().putInt("modelo", index).putString("editor", SessaoRcar.atual(ctx)?.email)
            .putLong("atualizadoEm", System.currentTimeMillis()).commit()
    }

    /** Caminhos nunca vêm de um Intent; apenas chaves conhecidas deste módulo. */
    private fun slotValido(slot: String): Boolean = slot == "logo" ||
        slot in (0..7).map { "banner_$it" }
    private fun arquivo(ctx: Context, slot: String): File = File(File(ctx.filesDir, "rcar_design_v1"), "$slot.jpg")

    fun salvarImagem(ctx: Context, slot: String, uri: Uri): Boolean {
        if (!autorizado(ctx) || !slotValido(slot)) return false
        val mime = ctx.contentResolver.getType(uri)
        if (mime != null && !mime.startsWith("image/")) return false
        val dst = arquivo(ctx, slot)
        dst.parentFile?.mkdirs()
        val tmp = File(dst.parentFile, "${slot}_import.tmp")
        return try {
            val input = ctx.contentResolver.openInputStream(uri) ?: return false
            input.use { source ->
                FileOutputStream(tmp).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_BYTES) throw IllegalArgumentException("Imagem excede 6 MB")
                        output.write(buffer, 0, count)
                    }
                }
            }
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tmp.absolutePath, options)
            if (options.outWidth !in 1..10000 || options.outHeight !in 1..10000) {
                tmp.delete(); return false
            }
            if (dst.exists()) dst.delete()
            if (!tmp.renameTo(dst)) { tmp.delete(); return false }
            prefs(ctx).edit().putString("editor", SessaoRcar.atual(ctx)?.email)
                .putLong("atualizadoEm", System.currentTimeMillis()).apply()
            true
        } catch (_: Exception) {
            tmp.delete()
            false
        }
    }

    fun imagemCustomizada(ctx: Context, slot: String): Boolean = slotValido(slot) && arquivo(ctx, slot).isFile

    fun carregarImagem(ctx: Context, slot: String, view: ImageView, drawablePadrao: Int) {
        view.setImageResource(drawablePadrao)
        if (!imagemCustomizada(ctx, slot)) return
        val file = arquivo(ctx, slot)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        val maior = maxOf(options.outWidth, options.outHeight)
        var sample = 1
        while (maior / sample > 1600) sample *= 2
        val bitmap = BitmapFactory.decodeFile(file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample })
        if (bitmap != null) view.setImageBitmap(bitmap)
    }

    fun removerImagem(ctx: Context, slot: String): Boolean {
        if (!autorizado(ctx) || !slotValido(slot)) return false
        return !arquivo(ctx, slot).exists() || arquivo(ctx, slot).delete()
    }

    fun restaurar(ctx: Context): Boolean {
        if (!autorizado(ctx)) return false
        (listOf("logo") + (0..7).map { "banner_$it" }).forEach { arquivo(ctx, it).delete() }
        return prefs(ctx).edit().clear().commit()
    }
}
