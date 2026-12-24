@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import com.example.speprove.data.local.PendingPaymentStore
import com.example.speprove.data.remote.socket.PaymentSocketClient
import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.PaymentUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.account.AccountVM
import com.example.speprove.presentation.screens.payment.PaymentVM
import com.example.speprove.testing.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.*

class PaymentFlowTest {
    @get:Rule val main = MainDispatcherRule()
    private val payments = mock<PaymentUseCase>()
    private val profiles = mock<AccountUseCase>()
    private val pending = mock<PendingPaymentStore>()
    private val socket = mock<PaymentSocketClient>()
    private val signals = MutableSharedFlow<PaymentSocketClient.Signal>(extraBufferCapacity = 1)
    private val vm = PaymentVM(payments, profiles, pending, socket)
    private val voices = mock<VoiceUseCase>()
    private val account by lazy { AccountVM(mock(), voices, profiles, mock(), mock()) }

    private suspend fun TestScope.openOrder(): PaymentResult {
        whenever(voices.getListVoice()).thenReturn(emptyList())
        whenever(profiles.getAccountId()).thenReturn("an")
        whenever(profiles.getProfile()).thenReturn(user())
        whenever(payments.getPackages()).thenReturn(listOf(CreditPackage("pack", 50000, 50)))
        whenever(socket.updates("order")).thenReturn(signals)
        account.loadProfile()
        vm.onScreenStarted()
        runCurrent()
        assertEquals(20, account.uiState.value.account!!.balance)
        val order = PaymentResult("order", 50000.0, 50, PaymentStatus.PENDING, System.currentTimeMillis() + 60_000,
            "qr", "Merchant", "123", "970000", "ORDER")
        whenever(payments.createPayment("pack", PaymentMethod.BANK_TRANSFER)).thenReturn(order)
        vm.select("pack")
        vm.create()
        runCurrent()
        verify(pending).save("an", "order")
        assertEquals(order, vm.uiState.value.payment)
        return order
    }

    @Test
    fun `TC-AND-INT-009 expired payment cannot credit the account`() = runTest {
        val order = openOrder()
        val expired = order.copy(status = PaymentStatus.EXPIRED)
        // Only the simulated provider shares the coroutine clock. The QR uses wall time.
        val deadline = testScheduler.currentTime + 60_000L
        whenever(payments.getPayment("order")).thenAnswer {
            if (testScheduler.currentTime < deadline) order else expired
        }
        advanceTimeBy(59_000)
        runCurrent()
        verify(payments).getPayment("order")
        assertEquals(order, vm.uiState.value.payment)
        advanceTimeBy(1_000)
        signals.emit(PaymentSocketClient.Signal.REFRESH)
        runCurrent()
        verify(payments, times(2)).getPayment("order")
        assertEquals(expired, vm.uiState.value.payment)
        assertEquals(0L, vm.uiState.value.qrRemainingSeconds)
        vm.retryPaymentStatus()
        runCurrent()
        assertEquals(PaymentStatus.EXPIRED, vm.uiState.value.payment?.status)
        vm.closePayment()
        account.loadProfile()
        runCurrent()
        assertNull(vm.uiState.value.payment)
        assertEquals(UiRequestState.Success, vm.uiState.value.packagesState)
        assertEquals(20, account.uiState.value.account!!.balance)
        vm.stopWork()
    }

    @Test
    fun `TC-AND-INT-010 socket success refreshes server balance without adding twice`() = runTest {
        val order = openOrder()
        whenever(payments.getPayment("order")).thenReturn(order.copy(status = PaymentStatus.SUCCESS))
        signals.emit(PaymentSocketClient.Signal.REFRESH)
        runCurrent()
        assertEquals(PaymentStatus.SUCCESS, vm.uiState.value.payment?.status)
        verify(pending).clear("an", "order")
        vm.onScreenStopped()
        whenever(profiles.getProfile()).thenReturn(user(balance = 70))
        repeat(2) {
            account.loadProfile()
            runCurrent()
            assertEquals(70, account.uiState.value.account!!.balance)
        }
        verify(payments).getPayment("order")
    }
}
