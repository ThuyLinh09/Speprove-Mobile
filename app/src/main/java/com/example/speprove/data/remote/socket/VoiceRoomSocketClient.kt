package com.example.speprove.data.remote.socket

import android.util.Log
import com.example.speprove.BuildConfig
import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.voiceRoom.PinnedQuestionMapper
import com.example.speprove.data.mapper.voiceRoom.VoiceRoomChatMessageMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.voiceRoom.PinnedQuestionResponse
import com.example.speprove.data.remote.dto.voiceRoom.VoiceRoomChatMessageResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoomHost
import com.example.speprove.domain.models.voiceRoom.VoiceRoomRealtimeEvent
import com.example.speprove.domain.params.voiceRoom.SendVoiceRoomMessageParams
import com.google.gson.Gson
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.engineio.client.transports.WebSocket
import io.socket.thread.EventThread
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class VoiceRoomSocketClient @Inject constructor(private val api: ApiInterface) {
    private class RoomSocket(val socket: Socket, val active: () -> Boolean)
    private val roomSockets = ConcurrentHashMap<String, RoomSocket>()
    private val gson = Gson()

    suspend fun sendMessage(roomId: String, params: SendVoiceRoomMessageParams) {
        val target = roomSockets[roomId] ?: throw AppException.NetworkUnavailable
        val message = JSONObject().put("id", params.id).put("text", params.text)
            .put("senderName", params.senderName).put("senderAvatar", params.senderAvatar ?: JSONObject.NULL)
        val data = JSONObject().put("roomId", roomId).put("message", message)
        suspendCancellableCoroutine<Unit> { continuation ->
            // Check and emit on the same event loop to avoid Socket.IO buffering a message while offline.
            EventThread.exec {
                if (!continuation.isActive) return@exec
                if (roomSockets[roomId] !== target || !target.active() || !target.socket.connected()) {
                    continuation.resumeWithException(AppException.NetworkUnavailable)
                    return@exec
                }
                try {
                    target.socket.emit(VoiceRoomSocketEvents.CHAT_SEND, data)
                    continuation.resume(Unit)
                } catch (error: Exception) {
                    continuation.resumeWithException(AppException.ExternalService)
                }
            }
        }
    }

    fun observeLobby(): Flow<VoiceRoomRealtimeEvent> = observe(roomId = null)

    fun observeRoom(roomId: String): Flow<VoiceRoomRealtimeEvent> = observe(roomId)

    private fun observe(roomId: String?): Flow<VoiceRoomRealtimeEvent> = flow {
        var retryDelay = 1_000L
        while (currentCoroutineContext().isActive) {
            emit(VoiceRoomRealtimeEvent.Connecting)
            var failure: AppException = AppException.NetworkUnavailable
            flow {
                // Tickets expire after 30 seconds and are consumed by each successful handshake.
                val ticket = withTimeout(15_000) {
                    ApiRequest.requireData { api.generateSocketTicket() }.ticket
                        ?.takeIf { it.isNotBlank() } ?: throw AppException.InvalidServerResponse
                }
                currentCoroutineContext().ensureActive()
                emitAll(session(ticket, roomId))
            }.catch { error ->
                if (error is CancellationException && error !is TimeoutCancellationException) throw error
                currentCoroutineContext().ensureActive()
                failure = when (error) {
                    is TimeoutCancellationException -> AppException.ServiceTimeout
                    is AppException -> error
                    else -> AppException.NetworkUnavailable
                }
                Log.w("VoiceRoomSocketClient", "Realtime connection failed: ${error.javaClass.simpleName}")
            }.collect { event ->
                if (event == VoiceRoomRealtimeEvent.Connected) retryDelay = 1_000L
                emit(event)
            }
            emit(VoiceRoomRealtimeEvent.Disconnected(failure))
            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(30_000L)
        }
    }

    private fun session(ticket: String, roomId: String?): Flow<VoiceRoomRealtimeEvent> = callbackFlow {
        val base = URI(BuildConfig.BASE_URL)
        // The REST path is not a Socket.IO namespace; the backend socket server uses the root namespace.
        val origin = URI(base.scheme, null, base.host, base.port, null, null, null)
        val options = IO.Options.builder()
            .setForceNew(true)
            .setReconnection(false)
            .setTimeout(15_000)
            .setTransports(arrayOf(WebSocket.NAME))
            .setAuth(mapOf<String, String>("ticket" to ticket))
            .build()
        val socket = IO.socket(origin, options)
        val roomSocket = RoomSocket(socket) { this@callbackFlow.isActive }
        fun relevant(id: String) = id.isNotBlank() && (roomId == null || roomId == id)
        fun payload(args: Array<out Any?>): JSONObject? = args.firstOrNull() as? JSONObject

        socket.on(Socket.EVENT_CONNECT) {
            socket.emit(VoiceRoomSocketEvents.LOBBY_JOIN)
            roomId?.let {
                socket.emit(VoiceRoomSocketEvents.ROOM_JOIN, it)
                roomSockets[it] = roomSocket
            }
            trySend(VoiceRoomRealtimeEvent.Connected)
        }
        socket.on(Socket.EVENT_CONNECT_ERROR) { close() }
        socket.on(Socket.EVENT_DISCONNECT) { close() }
        socket.on(VoiceRoomSocketEvents.ROOM_CREATED) { args ->
            val id = payload(args)?.optString("id").orEmpty()
            if (relevant(id)) trySend(VoiceRoomRealtimeEvent.RoomChanged(id))
        }
        socket.on(VoiceRoomSocketEvents.ROOM_UPDATED) { args ->
            val data = payload(args) ?: return@on
            val id = data.optString("id")
            if (!relevant(id)) return@on
            val count = (data.opt("currentParticipants") as? Number)?.toInt()
            if (data.length() == 2 && count != null && count >= 0) {
                trySend(VoiceRoomRealtimeEvent.ParticipantCountChanged(id, count))
            } else {
                trySend(VoiceRoomRealtimeEvent.RoomChanged(id))
            }
        }
        socket.on(VoiceRoomSocketEvents.ROOM_CLOSED) { args ->
            val id = payload(args)?.optString("id").orEmpty()
            if (relevant(id)) trySend(VoiceRoomRealtimeEvent.RoomClosed(id))
        }
        if (roomId != null) {
            socket.on(VoiceRoomSocketEvents.CHAT_MESSAGE) { args ->
                val data = payload(args) ?: return@on
                try {
                    val response = gson.fromJson(data.toString(), VoiceRoomChatMessageResponse::class.java)
                    trySend(VoiceRoomRealtimeEvent.ChatMessageReceived(VoiceRoomChatMessageMapper.toDomain(response)))
                } catch (error: Exception) {
                    Log.w("VoiceRoomSocketClient", "Ignored invalid chat message: ${error.javaClass.simpleName}")
                }
            }
            socket.on(VoiceRoomSocketEvents.QUESTION_PINNED) { args ->
                try {
                    val data = payload(args) ?: throw AppException.InvalidServerResponse
                    val response = gson.fromJson(data.toString(),
                        PinnedQuestionResponse::class.java)
                    val question = PinnedQuestionMapper.toDomain(response)
                    trySend(VoiceRoomRealtimeEvent.QuestionPinned(roomId, question))
                } catch (error: Exception) {
                    trySend(VoiceRoomRealtimeEvent.RoomChanged(roomId))
                }
            }
            socket.on(VoiceRoomSocketEvents.QUESTION_UNPINNED) { args ->
                if (payload(args)?.optString("roomId") == roomId)
                    trySend(VoiceRoomRealtimeEvent.QuestionUnpinned(roomId))
            }
            listOf(
                VoiceRoomSocketEvents.DETAILS_UPDATED,
                VoiceRoomSocketEvents.MEMBER_JOINED,
                VoiceRoomSocketEvents.MEMBER_LEFT
            ).forEach { event ->
                socket.on(event) { trySend(VoiceRoomRealtimeEvent.RoomChanged(roomId)) }
            }
            socket.on(VoiceRoomSocketEvents.HOST_TRANSFERRED) { args ->
                val host = payload(args)?.optJSONObject("host")
                val id = host?.optString("id").orEmpty()
                if (id.isBlank()) trySend(VoiceRoomRealtimeEvent.RoomChanged(roomId))
                else trySend(VoiceRoomRealtimeEvent.HostTransferred(roomId,
                    VoiceRoomHost(id, host?.optString("name").orEmpty(),
                        host?.opt("avatar") as? String)))
            }
            socket.on(VoiceRoomSocketEvents.MEMBER_MUTED) { args ->
                val data = payload(args) ?: return@on
                val id = data.optString("targetUserId")
                val allowed = data.opt("canPublish") as? Boolean ?: return@on
                if (id.isNotBlank()) trySend(VoiceRoomRealtimeEvent.SpeakingPermissionChanged(id, allowed))
            }
            socket.on(VoiceRoomSocketEvents.MEMBER_KICKED) { args ->
                val id = payload(args)?.optString("targetUserId").orEmpty()
                if (id.isNotBlank()) trySend(VoiceRoomRealtimeEvent.MemberKicked(id))
            }
        }
        socket.connect()
        awaitClose {
            roomId?.let { roomSockets.remove(it, roomSocket) }
            if (socket.connected()) {
                roomId?.let { socket.emit(VoiceRoomSocketEvents.ROOM_LEAVE, it) }
                socket.emit(VoiceRoomSocketEvents.LOBBY_LEAVE)
            }
            socket.off()
            socket.disconnect()
        }
    }
}
