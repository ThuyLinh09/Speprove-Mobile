package com.example.speprove.data.remote.socket

import com.example.speprove.data.remote.ApiInterface
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

class PaymentSocketClient @Inject constructor(private val api: ApiInterface) {
    enum class Signal { REFRESH, UNAVAILABLE }

    fun updates(paymentId: String): Flow<Signal> = api.socketUpdates(
        event = "payment:updated",
        connected = Signal.REFRESH,
        retrySignal = Signal.UNAVAILABLE
    ) { event ->
        if (event.optString("paymentId") == paymentId) Signal.REFRESH else null
    }.catch {
        emit(Signal.UNAVAILABLE)
    }
}
