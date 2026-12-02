package com.example.acaieaqui.notificacao

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.acaieaqui.MainActivity
import com.example.acaieaqui.R
import com.example.acaieaqui.model.Pedido

/**
 * Recurso móvel do projeto: notificação no celular quando o status do pedido muda
 * (ex.: "Saiu para entrega"), para o cliente não precisar ficar com o app aberto.
 */
object NotificacaoPedido {

    private const val CANAL_ID = "status_pedido"

    /** No Android 8+ toda notificação precisa de um canal. Chamado ao abrir o app. */
    fun criarCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                "Status do pedido",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Avisa quando o seu pedido muda de etapa." }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    /** No Android 13+ o usuário precisa permitir notificações. */
    fun temPermissao(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // a permissão é verificada em temPermissao()
    fun mostrar(context: Context, pedido: Pedido) {
        if (!temPermissao(context)) return   // sem permissão: o app só atualiza a tela

        // Tocar na notificação abre o app
        val abrirApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notificacao = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Pedido #${pedido.numero}: ${pedido.status.titulo} ${pedido.status.emoji}")
            .setContentText(pedido.status.descricao)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .build()

        try {
            // um id por pedido: a notificação nova substitui a anterior do mesmo pedido
            NotificationManagerCompat.from(context).notify(pedido.numero, notificacao)
        } catch (e: SecurityException) {
            // permissão retirada nas configurações enquanto o app estava aberto
        }
    }
}
