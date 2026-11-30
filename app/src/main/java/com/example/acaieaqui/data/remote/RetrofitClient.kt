package com.example.acaieaqui.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Configuração única do Retrofit.
 *
 * BASE_URL:
 *  - Emulador do Android Studio: 10.0.2.2 é o "localhost" do computador.
 *  - Celular físico: troque pelo IP do computador na rede Wi-Fi
 *    (ex: "http://192.168.0.15/acai-api/"). Os dois precisam estar na mesma rede.
 *  - MAMP usa a porta 8888: "http://10.0.2.2:8888/acai-api/".
 */
object RetrofitClient {

    private const val BASE_URL = "http://10.0.2.2/acai-api/"

    // Mostra no Logcat (filtro "okhttp") cada requisição e a resposta do servidor
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val cliente = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val api: AcaiApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AcaiApi::class.java)
    }
}
