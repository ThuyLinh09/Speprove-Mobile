package com.example.speprove.presentation.screens.payment

import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.data.remote.dto.payment.PaymentResponse
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.presentation.screens.payment.components.PaymentBody
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PaymentScreen(
    onBack: () -> Unit,
    paymentVM: PaymentVM = hiltViewModel()
) {
    val state by paymentVM.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    BackHandler(enabled = true) {
        if (state.payment != null) paymentVM.closePayment() else onBack()
    }

    PaymentBody(
        state = state,
        onBack = onBack,
        onSelect = paymentVM::select,
        onCreate = paymentVM::create,
        onClosePayment = paymentVM::closePayment,
        onCopy = {
            clipboard.setText(AnnotatedString(it))
        },
        onDone = {
            paymentVM.closePayment()
            onBack()
        },
        {}
    )
}


