package com.example.speprove.presentation.screens.payment.components

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PaymentDetails(
    payment: PaymentResult,
    modifier: Modifier,
    onCopy: (String) -> Unit,
    onDone: () -> Unit,
    statusState: UiRequestState = UiRequestState.Idle,
    onRetryStatus: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val paid = payment.status == PaymentStatus.SUCCESS

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (paid) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = colors.tertiary,
                modifier = Modifier.size(60.dp)
            )

            Text(
                stringResource(R.string.payment_success_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )

            Text(
                stringResource(R.string.payment_success_message, payment.points),
                color = colors.onSurfaceVariant
            )

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    stringResource(R.string.payment_complete),
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Text(
                stringResource(R.string.payment_scan_qr_instruction),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground
            )

            remember(payment.qrCode) { QrImage(payment.qrCode) }?.let {
                Box(
                    modifier = Modifier
                        .background(
                            color = colors.surfaceContainerLow,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(12.dp)
                ) {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = stringResource(R.string.payment_qr_description),
                        modifier = Modifier
                            .size(220.dp)
                            .background(
                                colors.surface,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(8.dp)
                    )
                }
            }

            Text(
                stringResource(R.string.payment_amount_points,
                    money(payment.amount),
                    payment.points),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        colors.surfaceContainerLow,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InfoRow(stringResource(R.string.payment_bank), bankName(payment.bankBin), onCopy)
                HorizontalDivider(color = colors.outlineVariant)
                InfoRow(stringResource(R.string.payment_account_number), payment.bankAccountNumber, onCopy)
                HorizontalDivider(color = colors.outlineVariant)
                InfoRow(stringResource(R.string.payment_account_name), payment.accountHolderName, onCopy)
                HorizontalDivider(color = colors.outlineVariant)
                InfoRow(stringResource(R.string.payment_transfer_description), payment.description, onCopy)
            }

            if (payment.status == PaymentStatus.PENDING) {
                when (statusState) {
                    is UiRequestState.Error -> {
                        Text(
                            stringResource(ErrorMessageProvider.get(statusState.exception)),
                            color = colors.error
                        )
                        TextButton(onClick = onRetryStatus) {
                            Text(stringResource(R.string.payment_retry_status))
                        }
                    }
                    else -> {
                        Text(
                            stringResource(R.string.payment_waiting_confirmation),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        if (statusState == UiRequestState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(
                                stringResource(R.string.payment_checking_status),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (
                payment.status == PaymentStatus.FAILED ||
                payment.status == PaymentStatus.EXPIRED ||
                payment.status == PaymentStatus.CANCELED
            ) {
                Text(
                    stringResource(R.string.payment_transaction_status, payment.status.displayName),
                    color = colors.error,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun money(value: Double): String = NumberFormat.getNumberInstance(Locale("vi", "VN")).apply {
    maximumFractionDigits = 0
}.format(value) + " ₫"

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


@Composable
private fun InfoRow(
    title: String,
    value: String?,
    onCopy: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val displayValue = value.orEmpty()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onCopy(displayValue)
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )

        Spacer(Modifier.width(12.dp))

        Text(
            displayValue,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary,
            modifier = Modifier.widthIn(max = 210.dp)
        )
    }
}

private fun QrImage(content: String): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 500, 500)
    Bitmap.createBitmap(500, 500, Bitmap.Config.ARGB_8888).apply {
        for (x in 0 until 500)
            for (y in 0 until 500)
                setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
    }
}.getOrNull()
