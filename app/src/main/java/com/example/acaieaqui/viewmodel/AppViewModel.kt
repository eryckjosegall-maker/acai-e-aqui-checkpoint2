package com.example.acaieaqui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.acaieaqui.data.AcaiRepository
import com.example.acaieaqui.model.Complemento
import com.example.acaieaqui.model.DadosEntrega
import com.example.acaieaqui.model.ItemCarrinho
import com.example.acaieaqui.model.Pedido
import com.example.acaieaqui.model.Produto
import com.example.acaieaqui.model.StatusPedido
import com.example.acaieaqui.model.Tamanho
import com.example.acaieaqui.model.Usuario
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Estados possíveis da lista de produtos vinda da API. */
sealed interface EstadoProdutos {
    data object Carregando : EstadoProdutos
    data class Sucesso(val produtos: List<Produto>) : EstadoProdutos
    data class Erro(val mensagem: String) : EstadoProdutos
}

/**
 * Estado compartilhado do app.
 *  - Produtos, login/cadastro e pedidos: vêm da API (banco MySQL no back-end).
 *  - Carrinho: fica em memória até o pedido ser enviado.
 */
class AppViewModel(
    private val repositorio: AcaiRepository = AcaiRepository()
) : ViewModel() {

    companion object {
        /** Só para mostrar a prévia; o valor final vem do servidor. */
        const val TAXA_ENTREGA = 5.0
        private const val INTERVALO_STATUS_MS = 5_000L
    }

    // ---------- Produtos (RF01) ----------
    var estadoProdutos by mutableStateOf<EstadoProdutos>(EstadoProdutos.Carregando)
        private set

    fun carregarProdutos() {
        estadoProdutos = EstadoProdutos.Carregando
        viewModelScope.launch {
            repositorio.listarProdutos()
                .onSuccess { estadoProdutos = EstadoProdutos.Sucesso(it) }
                .onFailure { estadoProdutos = EstadoProdutos.Erro(it.message ?: "Erro ao carregar produtos.") }
        }
    }

    /** Evita buscar de novo toda vez que a Home aparece. */
    fun carregarProdutosSeNecessario() {
        if (estadoProdutos !is EstadoProdutos.Sucesso) carregarProdutos()
    }

    fun buscarProduto(id: Int): Produto? =
        (estadoProdutos as? EstadoProdutos.Sucesso)?.produtos?.firstOrNull { it.id == id }

    // ---------- Login / Cadastro ----------
    var usuarioLogado by mutableStateOf<Usuario?>(null)
        private set

    var autenticando by mutableStateOf(false)
        private set

    /** [aoTerminar] recebe null se deu certo, ou a mensagem de erro. */
    fun entrar(email: String, senha: String, aoTerminar: (String?) -> Unit) {
        autenticar(aoTerminar) { repositorio.entrar(email, senha) }
    }

    fun cadastrar(nome: String, email: String, senha: String, aoTerminar: (String?) -> Unit) {
        autenticar(aoTerminar) { repositorio.cadastrar(nome, email, senha) }
    }

    private fun autenticar(aoTerminar: (String?) -> Unit, chamada: suspend () -> Result<Usuario>) {
        if (autenticando) return
        autenticando = true
        viewModelScope.launch {
            val resultado = chamada()
            autenticando = false
            resultado
                .onSuccess {
                    usuarioLogado = it
                    aoTerminar(null)
                }
                .onFailure { aoTerminar(it.message ?: "Erro ao entrar.") }
        }
    }

    fun sair() {
        jobAcompanhamento?.cancel()
        usuarioLogado = null
        carrinho.clear()
        pedidoAtual = null
        erroAcompanhamento = null
    }

    // ---------- Carrinho (RF02 e RF03) ----------
    val carrinho = mutableStateListOf<ItemCarrinho>()

    val totalItens: Int get() = carrinho.sumOf { it.quantidade }
    val subtotal: Double get() = carrinho.sumOf { it.total }

    fun adicionarAoCarrinho(
        produto: Produto,
        tamanho: Tamanho,
        complementos: List<Complemento>,
        quantidade: Int
    ) {
        val idsNovos = complementos.map { it.id }.toSet()
        val indice = carrinho.indexOfFirst {
            it.produto.id == produto.id &&
                it.tamanho == tamanho &&
                it.complementos.map { c -> c.id }.toSet() == idsNovos
        }
        if (indice >= 0) {
            val atual = carrinho[indice]
            carrinho[indice] = atual.copy(quantidade = atual.quantidade + quantidade)
        } else {
            carrinho.add(
                ItemCarrinho(
                    produto = produto,
                    tamanho = tamanho,
                    complementos = complementos,
                    quantidade = quantidade
                )
            )
        }
    }

    fun alterarQuantidade(idItem: String, delta: Int) {
        val indice = carrinho.indexOfFirst { it.id == idItem }
        if (indice < 0) return
        val novaQuantidade = carrinho[indice].quantidade + delta
        if (novaQuantidade <= 0) {
            carrinho.removeAt(indice)
        } else {
            carrinho[indice] = carrinho[indice].copy(quantidade = novaQuantidade)
        }
    }

    fun removerDoCarrinho(idItem: String) {
        carrinho.removeAll { it.id == idItem }
    }

    // ---------- Pedido (RF04 e RF05) ----------
    var pedidoAtual by mutableStateOf<Pedido?>(null)
        private set

    var enviandoPedido by mutableStateOf(false)
        private set

    /** Mensagem quando a última consulta de status falhou (ex: servidor fora do ar). */
    var erroAcompanhamento by mutableStateOf<String?>(null)
        private set

    private var jobAcompanhamento: Job? = null

    /** Envia o pedido para a API. [aoTerminar] recebe null se deu certo, ou a mensagem de erro. */
    fun confirmarPedido(entrega: DadosEntrega, aoTerminar: (String?) -> Unit) {
        val usuario = usuarioLogado
        if (usuario == null) {
            aoTerminar("Sua sessão expirou. Faça login novamente.")
            return
        }
        if (carrinho.isEmpty()) {
            aoTerminar("Seu carrinho está vazio.")
            return
        }
        if (enviandoPedido) return

        val itens = carrinho.toList()
        enviandoPedido = true
        viewModelScope.launch {
            val resultado = repositorio.enviarPedido(usuario.id, itens, entrega)
            enviandoPedido = false
            resultado
                .onSuccess { pedido ->
                    pedidoAtual = pedido
                    carrinho.clear()
                    erroAcompanhamento = null
                    acompanharStatus()
                    aoTerminar(null)
                }
                .onFailure { aoTerminar(it.message ?: "Erro ao enviar o pedido.") }
        }
    }

    /** Consulta o status no servidor a cada 5 segundos até o pedido ser entregue. */
    private fun acompanharStatus() {
        jobAcompanhamento?.cancel()
        jobAcompanhamento = viewModelScope.launch {
            while (pedidoAtual != null && pedidoAtual?.status != StatusPedido.ENTREGUE) {
                delay(INTERVALO_STATUS_MS)
                atualizarStatus()
            }
        }
    }

    /** Também usado pelo botão "Atualizar" da tela de acompanhamento. */
    fun atualizarStatusAgora() {
        viewModelScope.launch { atualizarStatus() }
    }

    private suspend fun atualizarStatus() {
        val pedido = pedidoAtual ?: return
        repositorio.consultarStatus(pedido.numero)
            .onSuccess { status ->
                // confere se o usuário não saiu nem trocou de pedido durante a requisição
                if (pedidoAtual?.numero == pedido.numero) {
                    pedidoAtual = pedidoAtual?.copy(status = status)
                }
                erroAcompanhamento = null
            }
            .onFailure { erroAcompanhamento = it.message }
    }
}
