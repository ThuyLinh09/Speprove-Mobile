package com.example.speprove.data.remote.socket

import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import io.socket.client.Socket
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import org.json.JSONObject

@Singleton
class SessionSocketClient @Inject constructor(
    private val api: ApiInterface,
    private val tokens: TokenStorage
) {
    private val _notifications = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val notifications = _notifications.asSharedFlow()

    suspend fun observe(generation: Long) {
        callbackFlow<Unit> {
            if (tokens.accountSessionGeneration() != generation) {
                close()
                return@callbackFlow
            }
            val ticket = api.requestSocketTicket()
            ensureActive()
            val socket = createSocket(ticket)
            socket.on(Socket.EVENT_CONNECT) { trySend(Unit) }
            socket.on("notification:new") { trySend(Unit) }
            socket.on("auth:session-revoked") { args ->
                val reason = (args.firstOrNull() as? JSONObject)?.optString("reason")
                val error = when (reason) {
                    "PASSWORD_CHANGED", "PASSWORD_RESET" -> AppException.PasswordChanged
                    "ACCOUNT_LOCKED" -> AppException.AccountLocked
                    "TOKEN_REUSE_DETECTED" -> AppException.TokenReused
                    else -> AppException.SessionRevoked
                }
                tokens.invalidateSession(generation, error)
                close()
            }
            connectAndAwaitClose(socket, AppException.NetworkUnavailable)
        }.retrySocket().catch { error ->
            if (error !is AppException) throw error
            if (error.endsSession() || error == AppException.AccountLocked) {
                tokens.invalidateSession(generation, error)
            }
        }.collect {
            if (tokens.accountSessionGeneration() == generation) _notifications.tryEmit(Unit)
        }
    }
}
