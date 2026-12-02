package com.example.acaieaqui.data.local

import android.content.Context
import androidx.core.content.edit
import com.example.acaieaqui.model.Usuario

/**
 * Persistência local com SharedPreferences.
 * Guarda só o necessário para o app "lembrar" do cliente ao ser reaberto:
 * quem está logado e o número do último pedido. A senha NUNCA é salva aqui.
 * Os dados do pedido em si continuam no banco do servidor.
 */
class SessaoLocal(context: Context) {

    private val prefs = context.getSharedPreferences("sessao_acai", Context.MODE_PRIVATE)

    fun salvarUsuario(usuario: Usuario) {
        prefs.edit {
            putInt(CHAVE_ID, usuario.id)
            putString(CHAVE_NOME, usuario.nome)
            putString(CHAVE_EMAIL, usuario.email)
        }
    }

    fun lerUsuario(): Usuario? {
        val id = prefs.getInt(CHAVE_ID, -1)
        if (id <= 0) return null
        return Usuario(
            id = id,
            nome = prefs.getString(CHAVE_NOME, "").orEmpty(),
            email = prefs.getString(CHAVE_EMAIL, "").orEmpty()
        )
    }

    fun salvarUltimoPedido(numero: Int) {
        prefs.edit { putInt(CHAVE_PEDIDO, numero) }
    }

    fun lerUltimoPedido(): Int? = prefs.getInt(CHAVE_PEDIDO, -1).takeIf { it > 0 }

    /** Chamado ao sair da conta. */
    fun limpar() {
        prefs.edit { clear() }
    }

    private companion object {
        const val CHAVE_ID = "usuario_id"
        const val CHAVE_NOME = "usuario_nome"
        const val CHAVE_EMAIL = "usuario_email"
        const val CHAVE_PEDIDO = "ultimo_pedido"
    }
}
