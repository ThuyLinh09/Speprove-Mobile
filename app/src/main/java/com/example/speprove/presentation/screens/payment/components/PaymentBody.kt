package com.example.speprove.presentation.screens.payment.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.presentation.screens.payment.PaymentUiState
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentBody(
    state: PaymentUiState,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onCreate: () -> Unit,
    onClosePayment: () -> Unit,
    onCopy: (String) -> Unit,
    onDone: () -> Unit,
    onRetryPackages: () -> Unit = {},
    onRetryPaymentStatus: () -> Unit = {},
    onPaymentMethodSelected: (PaymentMethod) -> Unit
) {
    val payment = state.payment
    val colors = MaterialTheme.colorScheme
    val creating = state.createPaymentState == UiRequestState.Loading
    val canSelectPackage = state.packagesState == UiRequestState.Success && !creating
    val canCreate = canSelectPackage && state.packages.any { it._id == state.selectedId }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (payment == null) stringResource(R.string.payment_top_up) else stringResource(R.string.payment_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (payment != null) onClosePayment() else onBack()
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (payment != null) {
            PaymentDetails(
                payment = payment,
                modifier = Modifier.padding(padding),
                onCopy = onCopy,
                onDone = onDone,
                statusState = state.paymentStatusState,
                onRetryStatus = onRetryPaymentStatus
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = 24.dp
                )
            ) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Text(
                            stringResource(R.string.payment_select_package),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onBackground
                        )

                        Text(
                            stringResource(R.string.payment_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                if (state.packagesState == UiRequestState.Loading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = colors.primary
                            )
                        }
                    }
                }

                if (state.packagesState == UiRequestState.Success && state.packages.isEmpty()) {
                    item { Text(stringResource(R.string.payment_packages_empty)) }
                }

                state.packages.forEach { pkg ->
                    item(key = pkg._id) {
                        val selected = pkg._id == state.selectedId

                        Card(
                            onClick = { onSelect(pkg._id) },
                            enabled = canSelectPackage,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    colors.primaryContainer.copy(0.1f)
                                } else {
                                    colors.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) {
                                    colors.primary
                                } else {
                                    colors.outlineVariant
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.payment_package_name, pkg.points),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface
                                    )

                                    Text(
                                        stringResource(R.string.payment_package_points, pkg.points),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                }

                                Text(
                                    money(pkg.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )

                                if (selected) {
                                    Spacer(Modifier.width(10.dp))

                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = stringResource(R.string.payment_selected),
                                        tint = colors.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                (state.packagesState as? UiRequestState.Error)?.let { error ->
                    item {
                        PaymentRequestError(error.exception, onRetryPackages)
                    }
                }
                (state.createPaymentState as? UiRequestState.Error)?.let { error ->
                    item {
                        PaymentRequestError(error.exception, onCreate, retryEnabled = canCreate)
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = colors.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                stringResource(R.string.payment_method),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )

                            PaymentMethod.entries.forEach { method ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !creating) {
                                            onPaymentMethodSelected(method)
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (state.paymentMethod == method) {
                                            colors.primaryContainer.copy(alpha = 0.4f)
                                        } else {
                                            colors.surface
                                        }
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (state.paymentMethod == method) {
                                            colors.primary
                                        } else {
                                            colors.outlineVariant
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = state.paymentMethod == method,
                                            enabled = !creating,
                                            onClick = {
                                                onPaymentMethodSelected(method)
                                            }
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = stringResource(method.displayName),
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurface
                                            )

                                        }

                                        Icon(
                                            imageVector = Icons.Outlined.AccountBalance,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = onCreate,
                        enabled = canCreate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        )
                    ) {
                        if (creating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.onPrimary
                            )
                        } else {
                            Text(
                                stringResource(R.string.payment_create_qr),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentRequestError(error: AppException, onRetry: () -> Unit, retryEnabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.errorContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(ErrorMessageProvider.get(error)),
                color = colors.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onRetry, enabled = retryEnabled) { Text(stringResource(R.string.retry)) }
        }
    }
}

private fun money(value: Int): String = NumberFormat.getNumberInstance(Locale("vi", "VN")).format(value) + " ₫"


private val previewPaymentState = PaymentUiState(
    packages = listOf(
        CreditPackage(
            _id = "1",
            amount = 10000,
            points = 100
        ),
        CreditPackage(
            _id = "2",
            amount = 30000,
            points = 350,
        ),
        CreditPackage(
            _id = "3",
            amount = 50000,
            points = 600
        ),
        CreditPackage(
            _id = "4",
            amount = 100000,
            points = 1250,
        )
    ),
    selectedId = "2",
    packagesState = UiRequestState.Success
)

private val previewPaymentResponse = PaymentResult(
    id = "payment_001",
    orderCode = 123456789,
    amount = 30000.0,
    points = 350,
    status = PaymentStatus.PENDING,
    method = PaymentMethod.BANK_TRANSFER,
    expiredAt = "2026-11-11T22:00:00",
    qrCode = "DEMO_PAYMENT_QR",
    accountHolderName = "NGUYEN VAN A",
    bankAccountNumber = "0123456789",
    bankBin = "970422",
    description = "NAP DIEM 123456789"
)

@Preview(
    showBackground = true,
    name = "Payment - Chọn gói",
    heightDp = 850
)
@Composable
private fun PaymentBodyPreview() {
    SpeproveTheme {
        PaymentBody(
            state = previewPaymentState,
            onBack = {},
            onSelect = {},
            onCreate = {},
            onClosePayment = {},
            onCopy = {},
            onDone = {},
            onPaymentMethodSelected = {}
        )
    }
}

@Preview(
    showBackground = true,
    name = "Payment - QR",
    heightDp = 850
)
@Composable
private fun PaymentBodyQrPreview() {
    SpeproveTheme {
        PaymentBody(
            state = previewPaymentState.copy(
                payment = previewPaymentResponse
            ),
            onBack = {},
            onSelect = {},
            onCreate = {},
            onClosePayment = {},
            onCopy = {},
            onDone = {},
            onPaymentMethodSelected = {}
        )
    }
}

@Preview(
    showBackground = true,
    name = "Payment - Success",
    heightDp = 850
)
@Composable
private fun PaymentBodySuccessPreview() {
    SpeproveTheme() {
        PaymentBody(
            state = previewPaymentState.copy(
                payment = previewPaymentResponse.copy(
                    status = PaymentStatus.SUCCESS
                )
            ),
            onBack = {},
            onSelect = {},
            onCreate = {},
            onClosePayment = {},
            onCopy = {},
            onDone = {},
            onPaymentMethodSelected = {}
        )
    }
}
