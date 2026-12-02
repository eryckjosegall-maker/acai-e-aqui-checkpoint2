package com.example.acaieaqui.data

import com.example.acaieaqui.data.remote.AcaiApi
import com.example.acaieaqui.data.remote.CancelarRequest
import com.example.acaieaqui.data.remote.CadastroRequest
import com.example.acaieaqui.data.remote.ComplementoDto
import com.example.acaieaqui.data.remote.ErroResponse
import com.example.acaieaqui.data.remote.ItemPedidoRequest
import com.example.acaieaqui.data.remote.LoginRequest
import com.example.acaieaqui.data.remote.PedidoResponse
import com.example.acaieaqui.data.remote.PedidoRequest
import com.example.acaieaqui.data.remote.ProdutoDto
import com.example.acaieaqui.data.remote.RetrofitClient
import com.example.acaieaqui.data.remote.UsuarioDto
import com.example.acaieaqui.model.Categoria
import com.example.acaieaqui.model.Complemento
import com.example.acaieaqui.model.DadosEntrega
import com.example.acaieaqui.model.FormaPagamento
import com.example.acaieaqui.model.ItemCarrinho
import com.example.acaieaqui.model.ItemPedido
import com.example.acaieaqui.model.Pedido
import com.example.acaieaqui.model.Produto
import com.example.acaieaqui.model.StatusPedido
import com.example.acaieaqui.model.Tamanho
import com.example.acaieaqui.model.Usuario
import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.IOException
import retrofit2.HttpException

/**
 * Único ponto do app que conversa com a API.
 * As telas e o ViewModel não sabem nada de HTTP: recebem um Result
 * com o modelo pronto (sucesso) ou com uma mensagem amigável (falha).
 */
class AcaiRepository(private val api: AcaiApi = RetrofitClient.api) {

    suspend fun listarProdutos(): Result<List<Produto>> = chamar {
        api.listarProdutos().mapNotNull { it.paraModelo() }
    }

    suspend fun entrar(email: String, senha: String): Result<Usuario> = chamar {
        api.login(LoginRequest(email.trim(), senha)).paraModelo()
    }

    suspend fun cadastrar(nome: String, email: String, senha: String): Result<Usuario> = chamar {
        api.cadastrar(CadastroRequest(nome.trim(), email.trim(), senha)).paraModelo()
    }

    suspend fun enviarPedido(
        usuarioId: Int,
        itens: List<ItemCarrinho>,
        entrega: DadosEntrega
    ): Result<Pedido> = chamar {
        val corpo = PedidoRequest(
            usuarioId = usuarioId,
            nome = entrega.nome,
            telefone = entrega.telefone,
            rua = entrega.rua,
            numero = entrega.numero,
            bairro = entrega.bairro,
            complemento = entrega.complemento,
            pagamento = entrega.pagamento.name,      // "PIX", "CARTAO" ou "DINHEIRO"
            observacao = entrega.observacao,
            itens = itens.map { item ->
                ItemPedidoRequest(
                    produtoId = item.produto.id,
                    tamanhoId = item.tamanho.id,
                    quantidade = item.quantidade,
                    complementos = item.complementos.map { it.id }
                )
            }
        )
        // O servidor devolve o pedido como foi gravado (com os preços recalculados)
        api.criarPedido(corpo).paraModelo()
    }

    suspend fun consultarPedido(numeroPedido: Int): Result<Pedido> = chamar {
        api.consultarPedido(numeroPedido).paraModelo()
    }

    suspend fun listarPedidos(usuarioId: Int): Result<List<Pedido>> = chamar {
        api.listarPedidos(usuarioId).map { it.paraModelo() }
    }

    suspend fun cancelarPedido(numeroPedido: Int, usuarioId: Int): Result<Pedido> = chamar {
        api.cancelarPedido(numeroPedido, CancelarRequest(usuarioId)).paraModelo()
    }

    // ---------- Tratamento de erros ----------

    private suspend fun <T> chamar(bloco: suspend () -> T): Result<T> =
        try {
            Result.success(bloco())
        } catch (e: HttpException) {
            // O servidor respondeu, mas com erro (400, 401, 404, 409, 500...)
            Result.failure(Exception(mensagemDoServidor(e)))
        } catch (e: IOException) {
            // Sem internet, servidor desligado ou endereço errado
            Result.failure(Exception("Não foi possível conectar ao servidor. Verifique sua conexão."))
        } catch (e: JsonParseException) {
            Result.failure(Exception("O servidor enviou uma resposta inválida."))
        }

    private fun mensagemDoServidor(e: HttpException): String {
        val corpo = e.response()?.errorBody()?.string()
        val mensagem = try {
            Gson().fromJson(corpo, ErroResponse::class.java)?.erro
        } catch (e: JsonParseException) {
            null
        }
        return mensagem ?: "Erro ${e.code()} no servidor."
    }

    // ---------- Conversão DTO -> modelo ----------

    private fun ProdutoDto.paraModelo(): Produto? {
        val listaTamanhos = tamanhos.orEmpty().mapNotNull { t ->
            if (t.id == null || t.nome == null || t.preco == null) null
            else Tamanho(t.id, t.nome, t.preco)
        }
        // Produto sem id ou sem nenhum tamanho não pode ser vendido: ignoramos
        if (id == null || nome == null || listaTamanhos.isEmpty()) return null
        return Produto(
            id = id,
            nome = nome,
            descricao = descricao.orEmpty(),
            categoria = Categoria.entries.firstOrNull { it.name == categoria } ?: Categoria.EXTRAS,
            emoji = emoji ?: "🍇",
            tamanhos = listaTamanhos,
            complementosDisponiveis = complementos.orEmpty().mapNotNull { it.paraModelo() }
        )
    }

    private fun ComplementoDto.paraModelo(): Complemento? =
        if (id == null || nome == null || preco == null) null else Complemento(id, nome, preco)

    private fun UsuarioDto.paraModelo(): Usuario {
        if (id == null) throw JsonParseException("Usuário sem id")
        return Usuario(id = id, nome = nome.orEmpty(), email = email.orEmpty())
    }

    private fun PedidoResponse.paraModelo(): Pedido {
        if (id == null) throw JsonParseException("Pedido sem número")
        val e = entrega
        return Pedido(
            numero = id,
            itens = itens.orEmpty().map { item ->
                ItemPedido(
                    produto = item.produto.orEmpty(),
                    tamanho = item.tamanho.orEmpty(),
                    quantidade = item.quantidade ?: 0,
                    complementos = item.complementos.orEmpty(),
                    total = item.total ?: 0.0
                )
            },
            entrega = DadosEntrega(
                nome = e?.nome.orEmpty(),
                telefone = e?.telefone.orEmpty(),
                rua = e?.rua.orEmpty(),
                numero = e?.numero.orEmpty(),
                bairro = e?.bairro.orEmpty(),
                complemento = e?.complemento.orEmpty(),
                pagamento = FormaPagamento.entries.firstOrNull { it.name == e?.pagamento } ?: FormaPagamento.PIX,
                observacao = e?.observacao.orEmpty()
            ),
            subtotal = subtotal ?: 0.0,
            taxaEntrega = taxaEntrega ?: 0.0,
            status = statusDe(status),
            criadoEm = criadoEm.orEmpty()
        )
    }

    private fun statusDe(texto: String?): StatusPedido =
        StatusPedido.entries.firstOrNull { it.name == texto } ?: StatusPedido.RECEBIDO
}
