package com.example.speprove.cases

import android.content.ClipboardManager
import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.data.remote.socket.PaymentSocketClient
import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.CreditUseCase
import com.example.speprove.domain.useCases.PaymentUseCase
import com.example.speprove.presentation.screens.balanceHistory.BalanceHistoryScreen
import com.example.speprove.presentation.screens.balanceHistory.BalanceHistoryVM
import com.example.speprove.presentation.screens.payment.PaymentScreen
import com.example.speprove.presentation.screens.payment.PaymentVM
import com.example.speprove.testing.pageOf
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.*
import org.robolectric.RuntimeEnvironment

class TransactionScreenTest : ComposeCase() {
    private val order = PaymentResult("order", 50000.0, 50, PaymentStatus.PENDING,
        System.currentTimeMillis() + 600_000, "PAY-AN-50", "Merchant", "001230045", "970436", "PAY AN 001")
    private val payments = mock<PaymentUseCase>()

    private fun payment() {
        val profiles = mock<AccountUseCase>()
        val socket = mock<PaymentSocketClient>()
        runBlocking {
            whenever(profiles.getAccountId()).thenReturn("an")
            whenever(payments.getPackages()).thenReturn(listOf(CreditPackage("pack", 50000, 50)))
            whenever(payments.createPayment("pack", PaymentMethod.BANK_TRANSFER)).thenReturn(order)
            whenever(payments.getPayment("order")).thenReturn(order)
            whenever(socket.updates("order")).thenReturn(emptyFlow())
        }
        val vm = track(PaymentVM(payments, profiles, mock(), socket))
        render { PaymentScreen({}, vm) }
        val pack = hasText(label(R.string.payment_package_points, 50)) and hasClickAction()
        ui.onNode(pack).performClick()
        ui.onNode(pack).assertIsSelected()
        node(R.string.payment_bank_transfer).assertExists()
        click(R.string.payment_create_qr)
        settle()
    }

    @Test
    fun `TC-AND-UI-016 selected package creates a matching bank QR order`() {
        payment()
        runBlocking { verify(payments).createPayment("pack", PaymentMethod.BANK_TRANSFER) }
        icon(R.string.payment_qr_description).assertExists()
        text(order.bankAccountNumber).assertExists()
        text(order.description).assertExists()
        ui.onNodeWithText("50.000 ₫", substring = true).assertExists()
        val seconds = (order.expiresAtMillis - System.currentTimeMillis() + 999) / 1_000
        fun countdown(time: Long) = hasText(label(R.string.payment_expires_in, time / 60, time % 60))
        ui.onNode(countdown(seconds) or countdown(seconds - 1) or countdown(seconds + 1)).assertExists()
    }

    @Test
    fun `TC-AND-UI-017 copying a transfer field preserves the exact value`() {
        payment()
        val clipboard = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)
        for (value in listOf(order.bankAccountNumber, order.description)) {
            text(value).performScrollTo().performClick()
            ui.runOnIdle { assertEquals(value, clipboard.primaryClip!!.getItemAt(0).text.toString()) }
        }
    }

    @Test
    fun `TC-AND-UI-026 filter transactions then restore signed amounts and balances`() {
        val logs = listOf(
            CreditLog("1", "Deposit", 50, 70, "2026-01-01T12:00:00Z", 20, "payment"),
            CreditLog("2", "Travel", -10, 60, "2026-01-01T12:01:00Z", 70, "usage"),
            CreditLog("3", "Returned", 5, 65, "2026-01-01T12:02:00Z", 60, "refund")
        )
        val credits = mock<CreditUseCase>()
        runBlocking {
            whenever(credits.getCreditLogs(any(), any(), any(), any())).thenAnswer { call ->
                val type = call.getArgument<CreditLogFilter>(2).apiValue
                pageOf(*logs.filter { type == null || it.refType == type }.toTypedArray())
            }
        }
        val vm = track(BalanceHistoryVM(credits))
        render { BalanceHistoryScreen(vm, {}) }
        val filters = listOf(R.string.balance_history_payment, R.string.balance_history_usage, R.string.balance_history_refund)
        filters.forEachIndexed { index, id ->
            icon(R.string.filter).performClick()
            ui.onNode(hasText(label(id)) and hasClickAction()).performClick()
            settle()
            logs.forEachIndexed { n, log ->
                if (n == index) text(log.label).assertExists() else text(log.label).assertDoesNotExist()
            }
        }
        icon(R.string.balance_history_clear_filter).performClick()
        settle()
        logs.forEach {
            text(if (it.amount > 0) "+${it.amount}" else it.amount.toString()).assertExists()
            text(label(R.string.balance_history_change, it.balanceBefore.toString(), it.balanceAfter.toString())).assertExists()
        }
    }
}
