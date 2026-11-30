package com.example.navy.data.remote

import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Estado da conexão com a API REST, exibido no menu lateral (RF001) e nas Configurações (RF002).
 */
sealed interface ApiConnectionState {
    data object NotTested : ApiConnectionState
    data object Testing : ApiConnectionState
    data class Online(val httpCode: Int, val latencyMs: Long) : ApiConnectionState
    data class Offline(val reason: String) : ApiConnectionState
}

/**
 * Valida o endereço base informado pelo usuário e remove espaços e barras finais.
 */
fun normalizeBaseUrl(raw: String): Result<String> {
    val candidate = raw.trim().trimEnd('/')
    val uri = runCatching { URI(candidate) }.getOrNull()
    val scheme = uri?.scheme?.lowercase()
    return when {
        scheme != "http" && scheme != "https" ->
            Result.failure(IllegalArgumentException("O endereço deve começar com http:// ou https://"))
        uri.host.isNullOrBlank() || uri.port > 65535 ->
            Result.failure(IllegalArgumentException("Host ou porta inválidos."))
        else -> Result.success(candidate)
    }
}

fun interface ConnectionTester {
    suspend fun test(baseUrl: String): ApiConnectionState
}

/**
 * Teste genérico de alcance: um GET na URL base. Qualquer resposta HTTP indica servidor acessível.
 */
class HttpConnectionTester(private val timeoutMs: Int = 4000) : ConnectionTester {

    override suspend fun test(baseUrl: String): ApiConnectionState = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val startedAt = System.nanoTime()
            connection = URI(baseUrl).toURL().openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            val code = connection.responseCode
            if (code > 0) {
                ApiConnectionState.Online(code, (System.nanoTime() - startedAt) / 1_000_000)
            } else {
                ApiConnectionState.Offline("A resposta não é HTTP")
            }
        } catch (e: UnknownHostException) {
            ApiConnectionState.Offline("Host não encontrado")
        } catch (e: ConnectException) {
            ApiConnectionState.Offline("Conexão recusada")
        } catch (e: SocketTimeoutException) {
            ApiConnectionState.Offline("Tempo esgotado")
        } catch (e: IOException) {
            ApiConnectionState.Offline("Falha na conexão: ${e.message}")
        } catch (e: SecurityException) {
            ApiConnectionState.Offline("Sem permissão de rede")
        } finally {
            connection?.disconnect()
        }
    }
}
