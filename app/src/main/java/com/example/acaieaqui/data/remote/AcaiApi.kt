package com.example.acaieaqui.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

/**
 * Endpoints da API PHP (pasta backend/ do repositório).
 * Se o servidor responder com erro (4xx/5xx), o Retrofit lança HttpException,
 * que é tratada no AcaiRepository.
 */
interface AcaiApi {

    // RF01 - cardápio
    @GET("produtos.php")
    suspend fun listarProdutos(): List<ProdutoDto>

    @POST("login.php")
    suspend fun login(@Body corpo: LoginRequest): UsuarioDto

    @POST("cadastro.php")
    suspend fun cadastrar(@Body corpo: CadastroRequest): UsuarioDto

    // RF04 - registrar pedido
    @POST("pedidos.php")
    suspend fun criarPedido(@Body corpo: PedidoRequest): PedidoResponse

    // RF05 - acompanhar status (pedido completo)
    @GET("pedidos.php")
    suspend fun consultarPedido(@Query("id") id: Int): PedidoResponse

    // Histórico de pedidos do cliente
    @GET("pedidos.php")
    suspend fun listarPedidos(@Query("usuario_id") usuarioId: Int): List<PedidoResponse>

    // Cancelamento (altera o status no banco para CANCELADO)
    @PUT("pedidos.php")
    suspend fun cancelarPedido(@Query("id") id: Int, @Body corpo: CancelarRequest): PedidoResponse
}
