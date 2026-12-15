package com.example.speprove.data.remote.socket

import com.example.speprove.BuildConfig
import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.engineio.client.transports.WebSocket
import java.net.URI
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retryWhen
import org.json.JSONObject

class PaymentSocketClient @Inject constructor(private val api: ApiInterface) {
    enum class Signal { REFRESH, UNAVAILABLE }

    fun updates(paymentId: String): Flow<Signal> = callbackFlow<Signal> {
        val ticket = ApiRequest.requireData { api.generateSocketTicket() }.ticket
            ?.takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse
        val base = URI(BuildConfig.BASE_URL)
        val origin = URI(base.scheme, null, base.host, base.port, null, null, null)
        val options = IO.Options.builder()
            .setForceNew(true)
            .setReconnection(false)
            .setTimeout(15_000)
            .setTransports(arrayOf(WebSocket.NAME))
            .setAuth(mapOf("ticket" to ticket))
            .build()
        val socket = IO.socket(origin, options)
        socket.on(Socket.EVENT_CONNECT) { trySend(Signal.REFRESH) }
        socket.on("payment:updated") { args ->
            val event = args.firstOrNull() as? JSONObject
            if (event?.optString("paymentId") == paymentId) trySend(Signal.REFRESH)
        }
        socket.on(Socket.EVENT_CONNECT_ERROR) { close(AppException.NetworkUnavailable) }
        socket.on(Socket.EVENT_DISCONNECT) { close(AppException.NetworkUnavailable) }
        socket.connect()
        awaitClose {
            socket.off()
            socket.disconnect()
        }
    }.retryWhen { error, attempt ->
        if (error is CancellationException) throw error
        if (error is AppException && (error.endsSession() || error == AppException.TokenMissing)) {
            return@retryWhen false
        }
        val waitSeconds = (error as? AppException.TooManyRequests)?.retryAfterSeconds
            ?: (2 + attempt.coerceAtMost(7).toInt() * 4)
        emit(Signal.UNAVAILABLE)
        delay(waitSeconds * 1_000L)
        true
    }.catch {
        emit(Signal.UNAVAILABLE)
    }
}
