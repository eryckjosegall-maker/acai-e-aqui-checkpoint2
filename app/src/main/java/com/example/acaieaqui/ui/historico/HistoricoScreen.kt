package com.example.acaieaqui.ui.historico

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.acaieaqui.model.Pedido
import com.example.acaieaqui.ui.components.TelaVazia
import com.example.acaieaqui.ui.components.paraDataHora
import com.example.acaieaqui.ui.components.paraReal
import com.example.acaieaqui.viewmodel.AppViewModel
import com.example.acaieaqui.viewmodel.EstadoHistorico

/** Lista os pedidos do cliente gravados no servidor (GET pedidos.php?usuario_id=N). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoricoScreen(
    viewModel: AppViewModel,
    onVoltar: () -> Unit,
    onPedidoClick: (Pedido) -> Unit
) {
    // Sempre busca de novo ao abrir, para mostrar o status mais recente
    LaunchedEffect(Unit) { viewModel.carregarHistorico() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Meus pedidos") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.carregarHistorico() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Atualizar lista")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val estado = viewModel.estadoHistorico) {
                is EstadoHistorico.Carregando -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Text("Carregando pedidos...", modifier = Modifier.padding(top = 12.dp))
                }

                is EstadoHistorico.Erro -> TelaVazia(
                    emoji = "😕",
                    titulo = "Não foi possível carregar",
                    texto = estado.mensagem,
                    textoBotao = "Tentar novamente",
                    onClick = { viewModel.carregarHistorico() }
                )

                is EstadoHistorico.Sucesso -> if (estado.pedidos.isEmpty()) {
                    TelaVazia(
                        emoji = "🧾",
                        titulo = "Nenhum pedido ainda",
                        texto = "Os pedidos que você fizer vão aparecer aqui.",
                        textoBotao = "Ver produtos",
                        onClick = onVoltar
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(estado.pedidos, key = { it.numero }) { pedido ->
                            CartaoPedido(pedido, onClick = { onPedidoClick(pedido) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaoPedido(pedido: Pedido, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(pedido.status.emoji, fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Pedido #${pedido.numero}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(pedido.status.titulo, style = MaterialTheme.typography.bodyMedium)
                Text(
                    pedido.itens.joinToString(", ") { "${it.quantidade}x ${it.produto}" },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(pedido.criadoEm.paraDataHora(), style = MaterialTheme.typography.bodySmall)
            }
            Text(
                pedido.total.paraReal(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
