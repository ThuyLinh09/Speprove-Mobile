package com.example.speprove.data.remote

import com.example.speprove.data.local.TokenStorage
import okhttp3.Call
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.CopyOnWriteArraySet
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionCalls @Inject constructor(private val tokens: TokenStorage) {
    private val dispatchers = CopyOnWriteArraySet<Dispatcher>()

    fun bind(client: OkHttpClient): Call.Factory {
        dispatchers.add(client.dispatcher)
        return object : Call.Factory {
            override fun newCall(request: Request): Call {
                val session = request.tag(RequestSession::class.java)
                    ?: tokens.accountSessionGeneration()?.let(::RequestSession)
                    ?: return client.newCall(request)
                return client.newCall(request.newBuilder().tag(RequestSession::class.java, session).build())
            }
        }
    }

    fun cancel(generation: Long) {
        for (dispatcher in dispatchers) {
            for (call in dispatcher.queuedCalls() + dispatcher.runningCalls()) {
                if (call.request().tag(RequestSession::class.java)?.generation == generation) {
                    call.cancel()
                }
            }
        }
    }
}
