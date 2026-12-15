package com.example.speprove.presentation.screens.payment

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.presentation.screens.payment.components.PaymentBody

@Composable
fun PaymentScreen(
    onBack: () -> Unit,
    paymentVM: PaymentVM = hiltViewModel()
) {
    val state by paymentVM.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LifecycleStartEffect(paymentVM) {
        paymentVM.onScreenStarted()
        onStopOrDispose { paymentVM.onScreenStopped() }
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
        onSelectMethod = paymentVM::selectPaymentMethod,
        onCreate = paymentVM::create,
        onClosePayment = paymentVM::closePayment,
        onCopy = {
            clipboard.setText(AnnotatedString(it))
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Toast.makeText(context, R.string.payment_copied, Toast.LENGTH_SHORT).show()
            }
        },
        onDone = leaveScreen,
        onRetryPackages = paymentVM::loadPackages,
        onRetryPaymentStatus = paymentVM::retryPaymentStatus
    )
}
