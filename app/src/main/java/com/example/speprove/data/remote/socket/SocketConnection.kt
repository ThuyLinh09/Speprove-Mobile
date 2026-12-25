package com.example.speprove.data.remote.socket

import com.example.speprove.BuildConfig
import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.engineio.client.transports.WebSocket
import java.net.URI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.retryWhen
import org.json.JSONObject

internal suspend fun ApiInterface.requestSocketTicket(): String =
    ApiRequest.requireData { generateSocketTicket() }.ticket
        ?.takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse

internal fun createSocket(ticket: String): Socket {
    val base = URI(BuildConfig.BASE_URL)
    val origin = URI(base.scheme, null, base.host, base.port, null, null, null)
    val options = IO.Options.builder()
        .setForceNew(true)
        .setReconnection(false)
        .setTimeout(15_000)
        .setTransports(arrayOf(WebSocket.NAME))
        .setAuth(mapOf("ticket" to ticket))
        .build()
    return IO.socket(origin, options)
}

internal suspend fun ProducerScope<*>.connectAndAwaitClose(
    socket: Socket,
    disconnectCause: AppException? = null,
    beforeDisconnect: () -> Unit = {}
) {
    socket.on(Socket.EVENT_CONNECT_ERROR) { close(disconnectCause) }
    socket.on(Socket.EVENT_DISCONNECT) { close(disconnectCause) }
    socket.connect()
    awaitClose {
        beforeDisconnect()
        socket.off()
        socket.disconnect()
    }
}

internal fun <T : Any> ApiInterface.socketUpdates(
    event: String,
    connected: T,
    retrySignal: T? = null,
    mapEvent: (JSONObject) -> T?
): Flow<T> = callbackFlow<T> {
    val socket = createSocket(requestSocketTicket())
    socket.on(Socket.EVENT_CONNECT) { trySend(connected) }
    socket.on(event) { args ->
        val payload = args.firstOrNull() as? JSONObject ?: return@on
        mapEvent(payload)?.let { trySend(it) }
    }
    connectAndAwaitClose(socket, AppException.NetworkUnavailable)
}.retrySocket(retrySignal)

internal fun <T : Any> Flow<T>.retrySocket(retrySignal: T? = null): Flow<T> = retryWhen { error, attempt ->
    if (error is CancellationException) throw error
    if (error is AppException &&
        (error.endsSession() || error == AppException.TokenMissing || error == AppException.AccountLocked)
    ) {
        return@retryWhen false
    }
    val waitSeconds = (error as? AppException.TooManyRequests)?.retryAfterSeconds
        ?: (2 + attempt.coerceAtMost(7).toInt() * 4)
    retrySignal?.let { emit(it) }
    delay(waitSeconds * 1_000L)
    true
}
