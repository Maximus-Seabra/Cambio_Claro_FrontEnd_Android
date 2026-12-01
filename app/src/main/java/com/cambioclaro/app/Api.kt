package com.cambioclaro.app

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Endereço da API Spring Boot.
 *  - Emulador Android: 10.0.2.2 aponta para o "localhost" do computador.
 *  - Celular físico: troque pelo IP do computador na rede Wi-Fi (ex.: http://192.168.0.10:8080/).
 * Precisa terminar com "/".
 */
const val API_BASE_URL = "http://10.0.2.2:8080/"

/** Erro já traduzido para o usuário. [campos] traz os erros de validação por campo. */
class ApiException(message: String, val campos: Map<String, String> = emptyMap()) : Exception(message)

/** Rotas REST genéricas: /api/{recurso} e /api/{recurso}/{id}. */
interface ApiService {
    @GET("api/{recurso}")
    suspend fun listar(@Path("recurso") recurso: String): List<JsonObject>

    @GET("api/{recurso}/{id}")
    suspend fun buscar(@Path("recurso") recurso: String, @Path("id") id: Long): JsonObject

    @POST("api/{recurso}")
    suspend fun criar(@Path("recurso") recurso: String, @Body corpo: JsonObject): JsonObject

    @PUT("api/{recurso}/{id}")
    suspend fun atualizar(
        @Path("recurso") recurso: String,
        @Path("id") id: Long,
        @Body corpo: JsonObject
    ): JsonObject

    @DELETE("api/{recurso}/{id}")
    suspend fun excluir(@Path("recurso") recurso: String, @Path("id") id: Long): Response<Unit>
}

object ApiClient {

    private val service: ApiService by lazy {
        val http = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(API_BASE_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    suspend fun list(recurso: String): List<JsonObject> = call { service.listar(recurso) }

    suspend fun get(recurso: String, id: Long): JsonObject = call { service.buscar(recurso, id) }

    suspend fun create(recurso: String, corpo: JsonObject): JsonObject =
        call { service.criar(recurso, corpo) }

    suspend fun update(recurso: String, id: Long, corpo: JsonObject): JsonObject =
        call { service.atualizar(recurso, id, corpo) }

    suspend fun delete(recurso: String, id: Long) {
        call {
            val resposta = service.excluir(recurso, id)
            if (!resposta.isSuccessful) throw HttpException(resposta)
        }
    }

    /** Executa a chamada e converte qualquer falha em [ApiException] com texto amigável. */
    private suspend fun <T> call(bloco: suspend () -> T): T =
        try {
            bloco()
        } catch (e: HttpException) {
            throw traduzir(e)
        } catch (e: IOException) {
            throw ApiException("Não foi possível conectar à API. Verifique a conexão e o endereço do servidor.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ApiException("Resposta inesperada da API.")
        }

    private fun traduzir(e: HttpException): ApiException {
        val corpo = try {
            e.response()?.errorBody()?.string()
        } catch (ex: Exception) {
            null
        }
        val json = try {
            JsonParser.parseString(corpo).asJsonObject
        } catch (ex: Exception) {
            null
        }
        val mensagem = json?.get("mensagem")?.takeIf { !it.isJsonNull }?.asString
            ?: "Erro inesperado (código ${e.code()})."
        val campos = json?.getAsJsonObject("campos")
            ?.entrySet()
            ?.associate { it.key to it.value.asString }
            ?: emptyMap()
        return ApiException(mensagem, campos)
    }
}
