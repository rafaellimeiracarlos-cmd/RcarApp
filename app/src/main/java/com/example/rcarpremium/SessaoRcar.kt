package com.example.rcarpremium

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast

/** Sessão local persistente para o protótipo offline.
 * Não é um token seguro de backend; autenticação remota deve ser feita no servidor.
 * Navegar, fechar ou reabrir o app não encerra a conta.
 */
object SessaoRcar {
    data class Conta(val email: String, val nome: String, val papel: String)

    fun atual(context: Context): Conta? {
        if (!BuildConfig.ALLOW_LOCAL_ACCOUNTS) return null
        val email = RcarLocalStore.currentEmail(context)?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            ?: return null
        val repo = UsuarioLocalRepository(context)
        if (!repo.existeUsuario(email) || !repo.usuarioAtivo(email) || repo.exigeTrocaSenha(email)) return null
        return Conta(email, repo.nomeDoUsuario(email) ?: email, repo.papel(email))
    }

    fun cliente(context: Context) = atual(context)?.papel == UsuarioLocalRepository.PAPEL_CLIENTE
    fun interno(context: Context): Boolean {
        val conta = atual(context) ?: return false
        val repo = UsuarioLocalRepository(context)
        return conta.papel == UsuarioLocalRepository.PAPEL_CEO ||
            (conta.papel == UsuarioLocalRepository.PAPEL_DEV && repo.isDev(conta.email)) ||
            conta.papel in UsuarioLocalRepository.PAPEIS_EQUIPE
    }

    fun telaPerfil(context: Context): Class<out Activity> =
        if (interno(context)) MainActivityPerfilInterno::class.java else MainActivityHome::class.java

    fun abrirPerfil(activity: Activity) {
        activity.startActivity(Intent(activity, telaPerfil(activity)))
    }

    fun abrirDestino(activity: Activity, destino: String? = null, checkout: Boolean = false) {
        val conta = atual(activity) ?: return
        val tela = when {
            conta.papel != UsuarioLocalRepository.PAPEL_CLIENTE -> MainActivityPainelInterno::class.java
            checkout || destino == "carrinho" -> MainActivityItemCarrinho::class.java
            destino == "pedidos" -> MainActivityPedidos::class.java
            destino == "inicio" -> MainActivitycomprasonline::class.java
            else -> MainActivityHome::class.java
        }
        activity.startActivity(Intent(activity, tela).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        activity.finish()
    }

    /**
     * Abre a loja como raiz da navegação, sem encerrar o processo do app.
     * CLEAR_TASK elimina o painel/perfil protegido. Nunca chame finish() logo após
     * este startActivity: a própria flag já substitui a pilha e mantém a nova
     * Activity pública como raiz, inclusive quando a saída parte da tela launcher.
     */
    fun abrirLojaPublica(activity: Activity, saidaConfirmada: Boolean = false) {
        if (activity.isFinishing || activity.isDestroyed) return
        // Após logout, SEMPRE abre a vitrine como nova raiz para atualizar a interface.
        // Em navegação comum, evita recriar uma loja pública já aberta.
        if (activity is MainActivitycomprasonline && !saidaConfirmada) return
        val destino = Intent(activity, MainActivitycomprasonline::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            if (saidaConfirmada) putExtra("SESSAO_ENCERRADA", true)
        }
        try {
            activity.startActivity(destino)
            // NÃO dar finish() aqui: FLAG_ACTIVITY_CLEAR_TASK já descarta o histórico.
        } catch (e: android.content.ActivityNotFoundException) {
            Toast.makeText(activity, "Não foi possível abrir a loja. Confira a instalação do aplicativo.", Toast.LENGTH_LONG).show()
            android.util.Log.e("RCarPremiumSessao", "Falha ao abrir a loja após logout", e)
        } catch (e: SecurityException) {
            Toast.makeText(activity, "Não foi possível retornar à loja.", Toast.LENGTH_LONG).show()
            android.util.Log.e("RCarPremiumSessao", "Bloqueio ao abrir loja pública", e)
        }
    }

    /**
     * Logout em um único toque. Quem escolheu Sair não deve depender de uma
     * segunda confirmação que possa deixar a sessão viva sem perceber.
     */
    fun sairDaConta(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        val emailAnterior = RcarLocalStore.currentEmail(activity)
        val desconectou = RcarLocalStore.logout(activity.applicationContext)
        if (!desconectou || atual(activity) != null) {
            Toast.makeText(activity, "Não foi possível sair. A sessão foi mantida para sua segurança.", Toast.LENGTH_LONG).show()
            return
        }
        runCatching { SessaoLocalStore.encerrar(activity.applicationContext, emailAnterior) }
            .onFailure { android.util.Log.w("RCarPremiumSessao", "Falha ao fechar histórico local", it) }
        android.util.Log.i("RCarPremiumSessao", "Logout confirmado: sessão revogada e email removido")
        abrirLojaPublica(activity, saidaConfirmada = true)
    }
}
