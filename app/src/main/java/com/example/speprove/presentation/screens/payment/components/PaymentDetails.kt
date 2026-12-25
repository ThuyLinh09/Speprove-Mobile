package com.example.speprove.presentation.screens.payment.components

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.extendedColors
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

@Composable
fun PaymentDetails(
    payment: PaymentResult,
    remainingSeconds: Long,
    modifier: Modifier,
    onCopy: (String) -> Unit,
    onDone: () -> Unit,
    onClosePayment: () -> Unit,
    statusState: UiRequestState,
    onRetryStatus: () -> Unit
) {
    val pending = payment.status == PaymentStatus.PENDING
    val showQr = pending && remainingSeconds > 0
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = ScreenHorizontalPadding, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            12.dp,
            if (showQr) Alignment.Top else Alignment.CenterVertically
        )
    ) {
        if (showQr) {
            PaymentQr(payment, remainingSeconds, statusState, onRetryStatus)
            TransferDetails(payment, onCopy)
            return@Column
        }
        PaymentOutcome(payment)
        if (pending && (statusState == UiRequestState.Loading || statusState is UiRequestState.Error)) {
            PaymentStatusMessage(statusState, onRetryStatus)
        } else if (pending) {
            TextButton(onClick = onRetryStatus) { Text(stringResource(R.string.payment_retry_status)) }
        }
        val paid = payment.status == PaymentStatus.SUCCESS
        AppButton(
            title = stringResource(if (paid) R.string.payment_complete else R.string.payment_choose_again),
            onClick = if (paid) onDone else onClosePayment,
            enabled = true
        )
    }
}

@Composable
private fun PaymentOutcome(payment: PaymentResult) {
    val paid = payment.status == PaymentStatus.SUCCESS
    val expired = payment.status == PaymentStatus.EXPIRED || payment.status == PaymentStatus.PENDING
    val colors = MaterialTheme.extendedColors
    val icon: ImageVector = when {
        paid -> Icons.Default.CheckCircle
        expired -> Icons.Outlined.Schedule
        else -> Icons.Outlined.ErrorOutline
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceBright,
        border = cardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = CardPadding, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = when {
                    paid -> colors.completedBackground
                    expired -> colors.preparingBackground
                    else -> colors.failedBackground
                },
                contentColor = when {
                    paid -> colors.completedText
                    expired -> colors.preparingText
                    else -> colors.failedText
                }
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.padding(14.dp).size(44.dp))
            }
            Text(
                stringResource(
                    when (payment.status) {
                        PaymentStatus.SUCCESS -> R.string.payment_success_title
                        PaymentStatus.CANCELED -> R.string.payment_canceled
                        PaymentStatus.EXPIRED, PaymentStatus.PENDING -> R.string.payment_expired
                    }
                ),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                formatAmount(payment.amount),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (paid || expired) {
                Text(
                    if (paid) stringResource(R.string.payment_success_message, payment.points)
                    else stringResource(R.string.payment_qr_expired),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PaymentQr(
    payment: PaymentResult,
    remainingSeconds: Long,
    statusState: UiRequestState,
    onRetryStatus: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val qr = remember(payment.qrCode) { qrImage(payment.qrCode)?.asImageBitmap() }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright,
        border = cardBorder()
    ) {
        Column(
            Modifier.padding(horizontal = CardPadding, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    formatAmount(payment.amount),
                    modifier = Modifier.padding(end = 8.dp).align(Alignment.CenterVertically),
                    style = MaterialTheme.typography.headlineSmall
                )
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(painterResource(R.drawable.credit), null, Modifier.size(22.dp))
                    Text(
                        stringResource(R.string.payment_package_points, payment.points),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
            if (qr != null) {
                Text(
                    stringResource(R.string.payment_scan_qr_instruction),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(shape = MaterialTheme.shapes.large, color = colors.primaryContainer) {
                    Image(
                        bitmap = qr,
                        contentDescription = stringResource(R.string.payment_qr_description),
                        modifier = Modifier.padding(6.dp).size(212.dp)
                    )
                }
            } else {
                Text(
                    stringResource(R.string.payment_qr_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
            }
            PaymentCountdown(remainingSeconds)
            PaymentStatusMessage(statusState, onRetryStatus)
        }
    }
}

@Composable
private fun PaymentCountdown(remainingSeconds: Long) {
    val colors = MaterialTheme.extendedColors
    Surface(shape = CircleShape, color = colors.preparingBackground, contentColor = colors.preparingText) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
                text = stringResource(R.string.payment_expires_in, remainingSeconds / 60, remainingSeconds % 60),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun TransferDetails(payment: PaymentResult, onCopy: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceBright,
        border = cardBorder()
    ) {
        Column(Modifier.padding(vertical = 6.dp)) {
            Text(
                stringResource(R.string.payment_bank_transfer),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.titleMedium
            )
            InfoRow(stringResource(R.string.payment_bank), bankName(payment.bankBin), onCopy)
            InfoRow(stringResource(R.string.payment_account_number), payment.bankAccountNumber, onCopy)
            InfoRow(stringResource(R.string.payment_account_name), payment.accountHolderName, onCopy)
            InfoRow(stringResource(R.string.payment_transfer_description), payment.description, onCopy)
        }
    }
}

@Composable
private fun InfoRow(title: String, value: String, onCopy: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.payment_copy, title)) { onCopy(value) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall)
        }
        Icon(Icons.Outlined.ContentCopy, null, tint = colors.primary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PaymentStatusMessage(statusState: UiRequestState, onRetryStatus: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    if (statusState is UiRequestState.Error) {
        Text(
            stringResource(ErrorMessageProvider.get(statusState.exception)),
            style = MaterialTheme.typography.bodySmall,
            color = colors.error,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onRetryStatus) { Text(stringResource(R.string.payment_retry_status)) }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            Text(
                stringResource(R.string.payment_waiting_confirmation),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

private fun bankName(bin: String): String = when (bin) {
    "970422" -> "MB Bank"
    "970415" -> "Vietinbank"
    "970436" -> "Vietcombank"
    "970418" -> "BIDV"
    "970407" -> "Techcombank"
    "970432" -> "VPBank"
    "970423" -> "TPBank"
    "970431" -> "Eximbank"
    else -> bin
}

private fun qrImage(content: String): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 500, 500)
    Bitmap.createBitmap(500, 500, Bitmap.Config.ARGB_8888).apply {
        for (x in 0 until 500)
            for (y in 0 until 500)
                setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
    }
}.getOrNull()
