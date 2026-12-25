package com.example.speprove.presentation.screens.payment.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.screens.payment.PaymentUiState
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors
import java.text.NumberFormat
import java.util.Locale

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
            ToolBarComponent(
                title = stringResource(if (payment == null) R.string.payment_top_up else R.string.payment_title),
                onBackPress = if (payment == null) onBack else onClosePayment
            )
        }
    ) { padding ->
        if (payment == null) {
            PackageSelection(state, onSelect, onSelectMethod, onCreate, onRetryPackages, Modifier.padding(padding))
        } else {
            PaymentDetails(
                payment = payment,
                remainingSeconds = state.qrRemainingSeconds,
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
            contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding, vertical = if (compact) 8.dp else 16.dp),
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
                    SkeletonCard(height = if (compact) 64.dp else 80.dp, showLeading = true)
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
                    if (selected != null) {
                        item { PackageSummary(selected) }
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
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                border = cardBorder()
            ) {
                Column(Modifier.padding(CardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        enabled = !creating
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
                val (icon, labelRes) = when (method) {
                    PaymentMethod.BANK_TRANSFER -> Icons.Outlined.AccountBalance to R.string.payment_bank_transfer
                }
                PaymentOptionRow(
                    selected = selected == method,
                    enabled = enabled,
                    compact = compact,
                    onClick = { onSelect(method) },
                    leading = {
                        if (compact) {
                            Icon(icon, null, tint = colors.primary)
                        } else {
                            Surface(shape = MaterialTheme.shapes.medium, color = colors.primaryContainer) {
                                Icon(icon, null, Modifier.padding(8.dp), tint = colors.onPrimaryContainer)
                            }
                        }
                    }
                ) {
                    Text(stringResource(labelRes), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun PackageMessage(message: String, error: Boolean, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, color = colors.surfaceBright, border = cardBorder()) {
        Column(Modifier.padding(CardPadding), horizontalAlignment = Alignment.CenterHorizontally) {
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
    val hasBonus = pack.bonusPercent > 0
    val gap = if (compact) 6.dp else 10.dp
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selected) colors.primaryContainer else colors.surfaceBright,
        border = if (selected) BorderStroke(2.dp, colors.primary) else cardBorder()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = if (compact) 64.dp else 80.dp),
            verticalArrangement = if (hasBonus) Arrangement.Top else Arrangement.Center
        ) {
            if (hasBonus) {
                val palette = MaterialTheme.extendedColors
                Text(
                    text = stringResource(R.string.payment_package_bonus, pack.bonusPercent),
                    modifier = Modifier.align(Alignment.End)
                        .background(palette.completedText, RoundedCornerShape(bottomStart = 12.dp))
                        .widthIn(min = 60.dp)
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    color = palette.completedBackground,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = CardPadding)
                    .padding(top = if (hasBonus) 4.dp else gap, bottom = gap)
                    .heightIn(min = if (compact) 26.dp else 38.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selected, onClick = null, enabled = enabled)
                Image(
                    painterResource(R.drawable.credit),
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 20.dp else 24.dp)
                )
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        stringResource(R.string.payment_package_points, pack.points),
                        modifier = Modifier.padding(end = 6.dp),
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurface
                    )
                    Text(
                        formatAmount(pack.amount),
                        modifier = Modifier.align(Alignment.CenterVertically),
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PackageSummary(pack: CreditPackage) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, color = colors.surfaceBright, border = cardBorder()) {
        Column(
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(R.string.payment_total_received),
                    modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    stringResource(R.string.payment_package_points, pack.points),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary
                )
            }
            Text(
                if (pack.bonusPoints > 0) stringResource(R.string.payment_bonus_included, pack.bonusPoints)
                else stringResource(R.string.payment_no_bonus),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PaymentOptionRow(
    selected: Boolean,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val gap = if (compact) 8.dp else 12.dp
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright,
        border = cardBorder()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = if (compact) 52.dp else 76.dp)
                .padding(horizontal = CardPadding, vertical = gap),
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
        CreditPackage("2", 30000, 330, bonusPercent = 10),
        CreditPackage("3", 50000, 575, bonusPercent = 15),
        CreditPackage("4", 100000, 1200, bonusPercent = 20)
    ),
    selectedId = "3",
    packagesState = UiRequestState.Success
)

private fun previewPayment() = PaymentResult(
    id = "payment_001",
    amount = 50000.0,
    points = 575,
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
    val selectedId = remember(state.selectedId) { mutableStateOf(state.selectedId) }
    SpeproveTheme {
        PaymentBody(
            state = state.copy(selectedId = selectedId.value),
            onBack = {},
            onSelect = { selectedId.value = it },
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
private fun PaymentQrPreview() =
    PaymentPreview(previewPaymentState.copy(payment = previewPayment(), qrRemainingSeconds = 599))

@PaymentPreviews
@Composable
private fun PaymentSuccessPreview() =
    PaymentPreview(previewPaymentState.copy(payment = previewPayment().copy(status = PaymentStatus.SUCCESS)))

@PaymentPreviews
@Composable
private fun PaymentExpiredPreview() =
    PaymentPreview(previewPaymentState.copy(payment = previewPayment().copy(expiresAtMillis = 0L)))
