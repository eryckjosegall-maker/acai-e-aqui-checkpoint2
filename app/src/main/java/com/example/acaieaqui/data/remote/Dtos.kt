package com.example.acaieaqui.data.remote

import com.google.gson.annotations.SerializedName

/*
 * DTOs = formato exato do JSON trocado com a API.
 * Os campos de resposta são anuláveis porque o Gson não garante que venham
 * preenchidos; a conversão para os modelos do app fica no AcaiRepository.
 */

// ---------- Respostas ----------
data class ProdutoDto(
    val id: Int?,
    val nome: String?,
    val descricao: String?,
    val categoria: String?,
    val emoji: String?,
    val tamanhos: List<TamanhoDto>?,
    val complementos: List<ComplementoDto>?
)

data class TamanhoDto(val id: Int?, val nome: String?, val preco: Double?)

data class ComplementoDto(val id: Int?, val nome: String?, val preco: Double?)

data class UsuarioDto(val id: Int?, val nome: String?, val email: String?)

/** Pedido completo, devolvido pelo POST, pelo GET por id e pelo histórico. */
data class PedidoResponse(
    val id: Int?,
    val status: String?,
    val subtotal: Double?,
    @SerializedName("taxa_entrega") val taxaEntrega: Double?,
    val total: Double?,
    @SerializedName("criado_em") val criadoEm: String?,
    val entrega: EntregaDto?,
    val itens: List<ItemPedidoDto>?
)

data class EntregaDto(
    val nome: String?,
    val telefone: String?,
    val rua: String?,
    val numero: String?,
    val bairro: String?,
    val complemento: String?,
    val pagamento: String?,
    val observacao: String?
)

data class ItemPedidoDto(
    val produto: String?,
    val tamanho: String?,
    val quantidade: Int?,
    val total: Double?,
    val complementos: List<String>?
)

/** Formato de todos os erros da API: {"erro": "mensagem"} */
data class ErroResponse(val erro: String?)

// ---------- Requisições ----------
data class LoginRequest(val email: String, val senha: String)

data class CadastroRequest(val nome: String, val email: String, val senha: String)

data class PedidoRequest(
    @SerializedName("usuario_id") val usuarioId: Int,
    val nome: String,
    val telefone: String,
    val rua: String,
    val numero: String,
    val bairro: String,
    val complemento: String,
    val pagamento: String,
    val observacao: String,
    val itens: List<ItemPedidoRequest>
)

data class ItemPedidoRequest(
    @SerializedName("produto_id") val produtoId: Int,
    @SerializedName("tamanho_id") val tamanhoId: Int,
    val quantidade: Int,
    val complementos: List<Int>
)

/** Única alteração que o cliente pode fazer no pedido: cancelar. */
data class CancelarRequest(
    @SerializedName("usuario_id") val usuarioId: Int,
    val status: String = "CANCELADO"
)
