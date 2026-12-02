package com.example.acaieaqui.model

import java.util.UUID

enum class Categoria(val titulo: String) {
    TODOS("Todos"),
    ACAI("Açaí"),
    COMBOS("Combos"),
    BEBIDAS("Bebidas"),
    EXTRAS("Extras")
}

data class Tamanho(
    val id: Int,           // id na tabela "tamanhos" do banco
    val nome: String,      // ex: "300ml"
    val preco: Double
)

data class Complemento(
    val id: Int,
    val nome: String,
    val preco: Double
)

data class Produto(
    val id: Int,
    val nome: String,
    val descricao: String,
    val categoria: Categoria,
    val emoji: String,                 // vem do banco; placeholder até termos imagens reais
    val tamanhos: List<Tamanho>,
    val complementosDisponiveis: List<Complemento> = emptyList()
) {
    val precoInicial: Double get() = tamanhos.minOf { it.preco }
}

// RF03 - item do carrinho
data class ItemCarrinho(
    val id: String = UUID.randomUUID().toString(),
    val produto: Produto,
    val tamanho: Tamanho,
    val complementos: List<Complemento>,
    val quantidade: Int
) {
    val precoUnitario: Double get() = tamanho.preco + complementos.sumOf { it.preco }
    val total: Double get() = precoUnitario * quantidade
}

// Login / Cadastro: devolvido pela API (a senha nunca volta para o app)
data class Usuario(
    val id: Int,
    val nome: String,
    val email: String
)

// RF04 - dados do pedido
enum class FormaPagamento(val titulo: String) {
    PIX("Pix"),
    CARTAO("Cartão na entrega"),
    DINHEIRO("Dinheiro")
}

data class DadosEntrega(
    val nome: String,
    val telefone: String,
    val rua: String,
    val numero: String,
    val bairro: String,
    val complemento: String,
    val pagamento: FormaPagamento,
    val observacao: String
)

// RF05 - status do pedido
enum class StatusPedido(val titulo: String, val descricao: String, val emoji: String) {
    RECEBIDO("Pedido recebido", "Recebemos o seu pedido.", "📥"),
    EM_PREPARO("Em preparo", "Estamos montando o seu açaí.", "🍇"),
    SAIU_PARA_ENTREGA("Saiu para entrega", "O entregador está a caminho.", "🛵"),
    ENTREGUE("Entregue", "Bom apetite!", "✅"),
    CANCELADO("Pedido cancelado", "Este pedido foi cancelado.", "❌");

    /** Etapas normais do pedido (sem o cancelamento), usadas na linha do tempo. */
    companion object {
        val etapas = listOf(RECEBIDO, EM_PREPARO, SAIU_PARA_ENTREGA, ENTREGUE)
    }

    val finalizado: Boolean get() = this == ENTREGUE || this == CANCELADO
}

// Item de um pedido já gravado no servidor (nomes e valores vêm da API)
data class ItemPedido(
    val produto: String,
    val tamanho: String,
    val quantidade: Int,
    val complementos: List<String>,
    val total: Double
)

data class Pedido(
    val numero: Int,
    val itens: List<ItemPedido>,
    val entrega: DadosEntrega,
    val subtotal: Double,
    val taxaEntrega: Double,
    val status: StatusPedido,
    val criadoEm: String          // "2026-11-30 19:53:08"
) {
    val total: Double get() = subtotal + taxaEntrega
    val podeCancelar: Boolean get() = status == StatusPedido.RECEBIDO
}
