package com.example.acaieaqui.ui.acompanhamento

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.acaieaqui.model.Pedido
import com.example.acaieaqui.model.StatusPedido
import com.example.acaieaqui.ui.components.LinhaValor
import com.example.acaieaqui.ui.components.TelaVazia
import com.example.acaieaqui.ui.components.paraDataHora
import com.example.acaieaqui.ui.components.paraReal
import com.example.acaieaqui.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcompanhamentoScreen(
    viewModel: AppViewModel,
    onVoltar: () -> Unit,
    onVoltarInicio: () -> Unit
) {
    val pedido = viewModel.pedidoAtual
    val context = LocalContext.current
    var confirmarCancelamento by rememberSaveable { mutableStateOf(false) }
    var erroCancelamento by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (pedido != null) "Pedido #${pedido.numero}" else "Meu pedido") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        if (pedido == null) {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                TelaVazia(
                    emoji = "🧾",
                    titulo = "Nenhum pedido ainda",
                    texto = "Quando você fizer um pedido, ele aparece aqui.",
                    textoBotao = "Ver produtos",
                    onClick = onVoltarInicio
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CartaoStatus(pedido)
                if (pedido.status != StatusPedido.CANCELADO) {
                    LinhaDoTempo(pedido.status)
                }
                CartaoResumo(pedido)

                val erro = viewModel.erroAcompanhamento
                when {
                    erro != null -> Text(
                        "Não foi possível atualizar o status: $erro",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    !pedido.status.finalizado -> Text(
                        "O status é consultado no servidor a cada 5 segundos. " +
                            "Você também recebe uma notificação quando ele mudar.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (!pedido.status.finalizado) {
                    OutlinedButton(onClick = { viewModel.atualizarStatusAgora() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Atualizar agora")
                    }
                }

                // Cancelar: só enquanto a loja ainda não começou a preparar
                if (pedido.podeCancelar) {
                    erroCancelamento?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(
                        onClick = { confirmarCancelamento = true },
                        enabled = !viewModel.cancelando,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (viewModel.cancelando) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Cancelar pedido")
                        }
                    }
                }

                Button(onClick = onVoltarInicio, modifier = Modifier.fillMaxWidth()) {
                    Text("Voltar ao início")
                }
            }
        }
    }

    // Confirmação antes de uma ação que não pode ser desfeita
    if (confirmarCancelamento && pedido != null) {
        AlertDialog(
            onDismissRequest = { confirmarCancelamento = false },
            title = { Text("Cancelar o pedido #${pedido.numero}?") },
            text = { Text("Essa ação não pode ser desfeita.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarCancelamento = false
                    erroCancelamento = null
                    viewModel.cancelarPedido { erro ->
                        if (erro == null) {
                            Toast.makeText(context, "Pedido cancelado", Toast.LENGTH_SHORT).show()
                        } else {
                            erroCancelamento = erro
                        }
                    }
                }) { Text("Sim, cancelar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarCancelamento = false }) { Text("Não") }
            }
        )
    }
}

@Composable
private fun CartaoStatus(pedido: Pedido) {
    val cancelado = pedido.status == StatusPedido.CANCELADO
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (cancelado) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(pedido.status.emoji, fontSize = 40.sp)
            Text(
                pedido.status.titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(pedido.status.descricao, style = MaterialTheme.typography.bodyMedium)
            if (!cancelado) {
                val etapas = StatusPedido.etapas
                val progresso = (etapas.indexOf(pedido.status) + 1f) / etapas.size
                LinearProgressIndicator(
                    progress = { progresso },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (pedido.criadoEm.isNotBlank()) {
                Text("Feito em ${pedido.criadoEm.paraDataHora()}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun LinhaDoTempo(statusAtual: StatusPedido) {
    val etapas = StatusPedido.etapas
    val atual = etapas.indexOf(statusAtual)
    val corAtiva = MaterialTheme.colorScheme.primary
    val corInativa = MaterialTheme.colorScheme.outlineVariant

    Column {
        etapas.forEachIndexed { indice, etapa ->
            val concluida = indice <= atual
            val ultima = indice == etapas.lastIndex

            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (concluida) corAtiva else corInativa),
                        contentAlignment = Alignment.Center
                    ) {
                        if (concluida) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (!ultima) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(if (indice < atual) corAtiva else corInativa)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.padding(bottom = if (ultima) 0.dp else 20.dp)) {
                    Text(
                        etapa.titulo,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (indice == atual) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(etapa.descricao, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun CartaoResumo(pedido: Pedido) {
    val entrega = pedido.entrega
    val endereco = buildString {
        append("${entrega.rua}, ${entrega.numero} - ${entrega.bairro}")
        if (entrega.complemento.isNotBlank()) append(" (${entrega.complemento})")
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Resumo do pedido", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            pedido.itens.forEach {
                LinhaValor("${it.quantidade}x ${it.produto} (${it.tamanho})", it.total.paraReal())
                if (it.complementos.isNotEmpty()) {
                    Text(
                        "   " + it.complementos.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            LinhaValor("Subtotal", pedido.subtotal.paraReal())
            LinhaValor("Taxa de entrega", pedido.taxaEntrega.paraReal())
            LinhaValor("Total", pedido.total.paraReal(), destaque = true)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text("Entrega", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(endereco, style = MaterialTheme.typography.bodyMedium)
            Text("${entrega.nome} • ${entrega.telefone}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text("Pagamento", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(entrega.pagamento.titulo, style = MaterialTheme.typography.bodyMedium)
            if (entrega.observacao.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("Observações", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(entrega.observacao, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
