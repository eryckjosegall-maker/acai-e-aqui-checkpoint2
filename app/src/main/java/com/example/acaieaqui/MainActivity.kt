package com.example.acaieaqui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.example.acaieaqui.navigation.AppNavHost
import com.example.acaieaqui.notificacao.NotificacaoPedido
import com.example.acaieaqui.ui.theme.AcaiTheme

class MainActivity : ComponentActivity() {

    // Pedido de permissão de notificações (Android 13+).
    // Se o usuário negar, o app funciona normalmente, só não mostra as notificações.
    private val pedirPermissaoNotificacao =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        NotificacaoPedido.criarCanal(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificacaoPedido.temPermissao(this)) {
            pedirPermissaoNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            AcaiTheme {
                AppNavHost()
            }
        }
    }
}
