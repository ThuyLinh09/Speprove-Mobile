package com.example.speprove.presentation.screens.payment.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.models.payment.PaymentStatus
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.screens.payment.PaymentUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentBody(
    state: PaymentUiState,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onSelectMethod: (PaymentMethod) -> Unit,
    onCreate: () -> Unit,
    onClosePayment: () -> Unit,
    onCopy: (String) -> Unit,
    onDone: () -> Unit,
    onRetryPackages: () -> Unit,
    onRetryPaymentStatus: () -> Unit
) {
    val payment = state.payment
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(if (payment == null) R.string.payment_top_up else R.string.payment_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = if (payment == null) onBack else onClosePayment) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        if (payment == null) {
            PackageSelection(state, onSelect, onSelectMethod, onCreate, onRetryPackages, Modifier.padding(padding))
        } else {
            PaymentDetails(
                payment = payment,
                qrExpired = state.qrExpired,
                modifier = Modifier.padding(padding),
                onCopy = onCopy,
                onDone = onDone,
                onClosePayment = onClosePayment,
                statusState = state.paymentStatusState,
                onRetryStatus = onRetryPaymentStatus
            )
        }
    }
}

@Composable
private fun PackageSelection(
    state: PaymentUiState,
    onSelect: (String) -> Unit,
    onSelectMethod: (PaymentMethod) -> Unit,
    onCreate: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier
) {
    val creating = state.createPaymentState == UiRequestState.Loading
    val config = LocalConfiguration.current
    val compact = config.screenWidthDp < 360 || config.screenHeightDp < 700 || config.fontScale > 1.1f
    val gap = if (compact) 8.dp else 12.dp
    val selected = state.packages.firstOrNull { it.id == state.selectedId }
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().selectableGroup(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = if (compact) 8.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            item {
                Text(
                    stringResource(R.string.payment_select_package),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium
                )
            }
            when (val request = state.packagesState) {
                UiRequestState.Idle, UiRequestState.Loading -> items(4) {
                    SkeletonCard(height = if (compact) 52.dp else 76.dp, showLeading = true)
                }
                is UiRequestState.Error -> item {
                    PackageMessage(stringResource(ErrorMessageProvider.get(request.exception)), true, onRetry)
                }
                UiRequestState.Success -> {
                    val notice = state.packageNotice
                    if (notice != null && state.packages.isNotEmpty()) {
                        item {
                            Text(
                                stringResource(notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        }
                    }
                    if (state.packages.isEmpty()) {
                        item {
                            PackageMessage(stringResource(R.string.payment_packages_empty), false, onRetry)
                        }
                    }
                    items(state.packages, key = { it.id }) { pack ->
                        PackageOption(
                            pack = pack,
                            selected = pack.id == state.selectedId,
                            enabled = !creating,
                            compact = compact,
                            onClick = { onSelect(pack.id) }
                        )
                    }
                    if (state.packages.isNotEmpty()) {
                        item {
                            PaymentMethods(state.paymentMethod, !creating, compact, onSelectMethod)
                        }
                    }
                }
            }
        }
        if (state.packagesState == UiRequestState.Success && selected != null) {
            Surface(
                color = colors.surfaceBright,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            stringResource(R.string.payment_total),
                            modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            formatAmount(selected.amount),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primary
                        )
                    }
                    val error = state.createPaymentState as? UiRequestState.Error
                    if (error != null) {
                        Text(
                            stringResource(ErrorMessageProvider.get(error.exception)),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error
                        )
                    }
                    AppButton(
                        title = when {
                            creating -> stringResource(R.string.payment_creating_qr)
                            error != null -> stringResource(R.string.retry)
                            else -> stringResource(R.string.payment_create_qr)
                        },
                        onClick = onCreate,
                        onEnabled = !creating,
                        compactShadow = true
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentMethods(
    selected: PaymentMethod,
    enabled: Boolean,
    compact: Boolean,
    onSelect: (PaymentMethod) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.payment_method),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaymentMethod.entries.forEach { method ->
                PaymentOptionRow(
                    selected = selected == method,
                    enabled = enabled,
                    compact = compact,
                    onClick = { onSelect(method) },
                    leading = {
                        val icon = when (method) {
                            PaymentMethod.BANK_TRANSFER -> Icons.Outlined.AccountBalance
                        }
                        if (compact) {
                            Icon(icon, null, tint = colors.primary)
                        } else {
                            Surface(shape = RoundedCornerShape(12.dp), color = colors.primaryContainer) {
                                Icon(icon, null, Modifier.padding(8.dp), tint = colors.onPrimaryContainer)
                            }
                        }
                    }
                ) {
                    Text(stringResource(method.displayName), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun PackageMessage(message: String, error: Boolean, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceBright) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (error) colors.error else colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}

@Composable
private fun PackageOption(
    pack: CreditPackage,
    selected: Boolean,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    PaymentOptionRow(
        selected = selected,
        enabled = enabled,
        compact = compact,
        highlight = selected,
        onClick = onClick,
        leading = {
            Image(painterResource(R.drawable.credit), null, Modifier.size(if (compact) 24.dp else 32.dp))
        }
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                stringResource(R.string.payment_package_points, pack.points),
                modifier = Modifier.padding(end = 8.dp),
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.onPrimaryContainer else colors.onSurface
            )
            Text(
                formatAmount(pack.amount),
                modifier = Modifier.align(Alignment.CenterVertically),
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) colors.primary else colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PaymentOptionRow(
    selected: Boolean,
    enabled: Boolean,
    compact: Boolean,
    highlight: Boolean = false,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val gap = if (compact) 8.dp else 12.dp
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) colors.primaryContainer else colors.surfaceBright,
        border = if (highlight) BorderStroke(1.dp, colors.primary) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = if (compact) 52.dp else 76.dp)
                .padding(horizontal = 12.dp, vertical = gap),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(if (compact) 24.dp else 40.dp), contentAlignment = Alignment.Center) { leading() }
            Box(Modifier.weight(1f)) { content() }
            RadioButton(selected = selected, onClick = null, enabled = enabled)
        }
    }
}

internal fun formatAmount(value: Number): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(value) + " ₫"

private val previewPaymentState = PaymentUiState(
    packages = listOf(
        CreditPackage("1", 10000, 100),
        CreditPackage("2", 30000, 350),
        CreditPackage("3", 50000, 600),
        CreditPackage("4", 100000, 1250)
    ),
    selectedId = "2",
    packagesState = UiRequestState.Success
)

private fun previewPayment() = PaymentResult(
    id = "payment_001",
    amount = 30000.0,
    points = 350,
    status = PaymentStatus.PENDING,
    expiresAtMillis = System.currentTimeMillis() + 600_000L,
    qrCode = "DEMO_PAYMENT_QR",
    accountHolderName = "NGUYEN VAN A",
    bankAccountNumber = "0123456789",
    bankBin = "970422",
    description = "SP123456789"
)

@Preview(name = "Light", widthDp = 393, heightDp = 852)
@Preview(name = "Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
private annotation class PaymentPreviews

@Composable
private fun PaymentPreview(state: PaymentUiState) {
    SpeproveTheme {
        PaymentBody(
            state = state,
            onBack = {},
            onSelect = {},
            onSelectMethod = {},
            onCreate = {},
            onClosePayment = {},
            onCopy = {},
            onDone = {},
            onRetryPackages = {},
            onRetryPaymentStatus = {}
        )
    }
}

@PaymentPreviews
@Preview(name = "Narrow", widthDp = 320, heightDp = 640, fontScale = 1.2f)
@Composable
private fun CreditPackagesPreview() = PaymentPreview(previewPaymentState)

@PaymentPreviews
@Preview(name = "Narrow", widthDp = 320, heightDp = 640, fontScale = 1.2f)
@Composable
private fun PaymentQrPreview() = PaymentPreview(previewPaymentState.copy(payment = previewPayment()))

@PaymentPreviews
@Composable
private fun PaymentSuccessPreview() =
    PaymentPreview(previewPaymentState.copy(payment = previewPayment().copy(status = PaymentStatus.SUCCESS)))

@PaymentPreviews
@Composable
private fun PaymentExpiredPreview() =
    PaymentPreview(previewPaymentState.copy(payment = previewPayment().copy(expiresAtMillis = 0L), qrExpired = true))
