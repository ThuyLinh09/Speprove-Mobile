package com.example.speprove.presentation.screens.payment

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.payment.components.PaymentBody

@Composable
fun PaymentScreen(
    onBack: () -> Unit,
    paymentVM: PaymentVM = hiltViewModel()
) {
    val state by paymentVM.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, paymentVM) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> paymentVM.onScreenStarted()
                Lifecycle.Event.ON_STOP -> paymentVM.onScreenStopped()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            paymentVM.onScreenStarted()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            paymentVM.stopWork()
        }
    }

    val leaveScreen = {
        paymentVM.stopWork()
        onBack()
    }
    BackHandler {
        if (state.payment != null) paymentVM.closePayment() else leaveScreen()
    }

    PaymentBody(
        state = state,
        onBack = leaveScreen,
        onSelect = paymentVM::select,
        onCreate = paymentVM::create,
        onClosePayment = paymentVM::closePayment,
        onCopy = { clipboard.setText(AnnotatedString(it)) },
        onDone = {
            paymentVM.closePayment()
            leaveScreen()
        },
        onRetryPackages = paymentVM::loadPackages,
        onRetryPaymentStatus = paymentVM::retryPaymentStatus,
        onPaymentMethodSelected = {}
    )
}
